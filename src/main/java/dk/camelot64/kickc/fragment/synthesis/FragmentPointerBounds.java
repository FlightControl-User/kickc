package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.ConstantNotLiteral;
import dk.camelot64.kickc.model.Graph;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.operators.Operator;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.statements.*;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypePointer;
import dk.camelot64.kickc.model.values.*;

import java.util.*;
import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;

/** Prove that a mutable global pointer always leaves space for every byte
 * index without touching zero page, including across 16-bit address wrap.
 * A pointer may reset from a bounded SSA expression or advance in lockstep
 * with a byte counter. The counter need not be the index of the store. */
final class FragmentPointerBounds {
    private static final Map<Operator, Integer> COUNT = Map.of(Operators.INCREMENT, 1, Operators.DECREMENT, -1);
    private static final Map<Operator, IntBinaryOperator> EXPRESSIONS = Map.of(
            Operators.PLUS, Integer::sum, Operators.MINUS, (a, b) -> a - b,
            Operators.SHIFT_LEFT, (a, b) -> a << b, Operators.CAST_WORD, (a, b) -> b);

    record Position(int counter, int address) {
        boolean safe() {
            return counter >= 0 && counter <= 255 && address >= 256 && address <= 0xff00;
        }
    }

    /** A reset replaces both facts. An advance has no reset positions. */
    record Step(List<Position> resets, int countDelta, int displacement) {
        List<Position> apply(Position before) {
            if (!resets.isEmpty()) return resets;
            if (!before.safe()) return List.of(before);
            return List.of(new Position(before.counter + countDelta, before.address + displacement));
        }
    }

    private final Program program;
    private final Map<VariableRef, Map<LabelRef, StatementAssignment>> writes = new HashMap<>();
    private final Set<VariableRef> unsupported = new HashSet<>();
    private final FragmentCounterFlow flow;

    FragmentPointerBounds(Program program) {
        this.program = program;
        var blocks = program.getGraph().getAllBlocks();
        this.flow = FragmentCounterFlow.build(program, blocks);
        for (var block : blocks) {
            boolean called = false;
            boolean wroteIndirectly = false;
            for (var statement : block.getStatements()) {
                if (statement instanceof StatementCall || statement instanceof StatementCallExecute) called = true;
                if (!(statement instanceof StatementLValue def)) continue;
                if (def.getlValue() instanceof PointerDereference) wroteIndirectly = true;
                if (!(def.getlValue() instanceof VariableRef ref)) continue;
                if (called || wroteIndirectly || !(statement instanceof StatementAssignment assignment)
                        || writes.computeIfAbsent(ref, key -> new LinkedHashMap<>()).put(block.getLabel(), assignment) != null)
                    unsupported.add(ref);
            }
        }
    }

    boolean bounded(VariableRef pointer) {
        var variable = program.getScope().getVariable(pointer);
        var assignments = writes.get(pointer);
        if (flow == null || assignments == null || unsupported.contains(pointer)
                || !exclusive(variable) || !(variable.getType() instanceof SymbolTypePointer type)
                || type.getElementType().getSizeBytes() != 1) return false;
        if (check(pointer, null)) return true;
        // Discover a companion from its definitions, independent of symbol names.
        for (var entry : writes.entrySet()) {
            var counter = entry.getKey();
            if (unsupported.contains(counter) || !assignments.keySet().equals(entry.getValue().keySet())) continue;
            var count = program.getScope().getVariable(counter);
            if (exclusive(count) && SymbolType.BYTE.equals(count.getType())
                    && check(pointer, counter)) return true;
        }
        return false;
    }

    /** A write through a coalesced direct name would bypass the definition list. */
    private boolean exclusive(Variable variable) {
        if (!FragmentGlobalAliases.ordinary(variable)) return false;
        var slot = (Registers.RegisterZpMem) variable.getAllocation();
        if (slot.getBytes() != variable.getType().getSizeBytes() || slot.getZp() < 0
                || slot.getZp() + slot.getBytes() > 256) return false;
        for (var other : program.getScope().getAllVariables(true)) {
            if (other == variable || !(other.getAllocation() instanceof Registers.RegisterZpMem candidate)) continue;
            if (candidate.getZp() < slot.getZp() + slot.getBytes()
                    && slot.getZp() < candidate.getZp() + candidate.getBytes()) return false;
        }
        return true;
    }

    private boolean check(VariableRef pointer, VariableRef counter) {
        var steps = new HashMap<LabelRef, Step>();
        for (var entry : writes.get(pointer).entrySet()) {
            var count = counter == null ? null : writes.get(counter).get(entry.getKey());
            var step = step(entry.getValue(), count);
            if (step == null) return false;
            steps.put(entry.getKey(), step);
        }
        return flow.check(counter, steps);
    }

    private Step step(StatementAssignment ptr, StatementAssignment count) {
        var op = ptr.getOperator();
        if (op != null && ptr.getlValue().equals(ptr.getrValue1())) {
            var offset = literal(ptr.getrValue2());
            var delta = count == null || count.getOperator() == null ? null : COUNT.get(count.getOperator());
            if (offset == null || delta == null || !count.getlValue().equals(count.getrValue2())
                    || op != Operators.PLUS && op != Operators.MINUS) return null;
            return new Step(List.of(), delta, op == Operators.PLUS ? offset : -offset);
        }
        if (count != null && count.getOperator() != null) return null;
        RValue input = count == null ? null : count.getrValue2();
        VariableRef parameter = input instanceof VariableRef ref ? ref : null;
        int first, last;
        if (parameter == null) {
            Integer value = count == null ? Integer.valueOf(0) : literal(input);
            if (value == null || value < 0 || value > 255) return null;
            first = last = value;
        } else {
            var range = FragmentIndexRanges.infer(program, program.getScope().getVariable(parameter));
            if (range == null) return null;
            first = range.min();
            last = range.max();
        }
        remaining = 32;
        var address = expression(ptr, parameter);
        if (address == null) return null;
        var resets = new ArrayList<Position>();
        for (int i = first; i <= last; i++) resets.add(new Position(i, address.applyAsInt(i) & 0xffff));
        return new Step(resets, 0, 0);
    }

    private int remaining;

    private IntUnaryOperator expression(StatementAssignment stmt, VariableRef parameter) {
        var right = term(stmt.getrValue2(), parameter);
        if (right == null || stmt.getOperator() == null) return right;
        var op = EXPRESSIONS.get(stmt.getOperator());
        if (op == null) return null;
        if (stmt.getOperator() == Operators.SHIFT_LEFT) {
            Integer shift = literal(stmt.getrValue2());
            if (shift == null || shift < 0 || shift >= 16) return null;
        }
        IntUnaryOperator left = stmt.getrValue1() == null ? i -> 0 : term(stmt.getrValue1(), parameter);
        return left == null ? null : i -> op.applyAsInt(left.applyAsInt(i), right.applyAsInt(i));
    }

    private IntUnaryOperator term(RValue value, VariableRef parameter) {
        if (--remaining < 0) return null;
        Integer n = literal(value);
        if (n != null) return i -> n;
        if (value instanceof CastValue cast && SymbolType.WORD.equals(cast.getToType())
                && parameter != null && parameter.equals(cast.getValue())) return IntUnaryOperator.identity();
        if (!(value instanceof VariableRef ref)) return null;
        if (ref.equals(parameter)) return IntUnaryOperator.identity();
        Variable variable = program.getScope().getVariable(ref);
        var defs = writes.get(ref);
        if (variable == null || variable.isVolatile() || unsupported.contains(ref)
                || !(variable.isKindIntermediate() || variable.isKindPhiVersion())
                || variable.getType().getSizeBytes() != 2 || defs == null || defs.size() != 1) return null;
        return expression(defs.values().iterator().next(), parameter);
    }

    private Integer literal(RValue value) {
        try {
            if (value instanceof ConstantValue c && c.calculateLiteral(program.getScope()) instanceof ConstantEnumerable<?> n)
                return n.getInteger().intValue();
        } catch (ConstantNotLiteral ignored) {
            // An unplaced symbol has no numeric interval.
        }
        return null;
    }
}
