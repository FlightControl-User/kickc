package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.ConstantNotLiteral;
import dk.camelot64.kickc.model.Graph;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.statements.*;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Scope;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.*;
import dk.camelot64.kickc.model.values.*;
import dk.camelot64.kickc.passes.utils.ProcedureUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Closed-world prerequisite for tracking non-escaping, allocated zero-page variables.
 * Mutable pointers require a separate invariant covering the entire byte index domain. */
final class FragmentStorageOrigins {
    private enum Root { OBJECT, NUMERIC, PROCEDURE }
    private final Program program;
    private final Predicate<VariableRef> boundedRoot;
    private final Set<VariableRef> path = new HashSet<>();
    private int budget;
    private boolean anchored;

    private FragmentStorageOrigins(Program program, Predicate<VariableRef> boundedRoot) {
        this.program = program;
        this.boundedRoot = boundedRoot;
    }

    static boolean closed(Program program, Predicate<VariableRef> boundedRoot) {
        var proof = new FragmentStorageOrigins(program, boundedRoot);
        for (var stmt : program.getGraph().getAllStatements())
            if (!proof.accepts(stmt)) return false;
        return true;
    }

    private boolean accepts(Statement stmt) {
        if (stmt instanceof StatementAsm || stmt instanceof StatementKickAsm || stmt instanceof StatementCallPointer)
            return false;
        if (stmt instanceof StatementExprSideEffect side) return side.getExpression() instanceof StackPullPadding;
        if (stmt instanceof StatementCalling call) {
            if (call.getProcedure() != null) {
                if (!internal(call.getProcedure(), null)) return false;
            } else if (!(stmt instanceof StatementCallExecute invoke)
                    || !(invoke.getProcedureRVal() instanceof PointerDereferenceSimple pointer)
                    || invoke.getProcedureType() == null
                    || !check(pointer.getPointer(), Root.PROCEDURE, 0, invoke.getProcedureType())) return false;
        }
        if (!(stmt instanceof StatementLValue write) || write.getlValue() == null
                || write.getlValue() instanceof VariableRef || write.getlValue() instanceof StackPushValue) return true;
        if (!(write.getlValue() instanceof PointerDereference dst)
                || !(type(dst.getPointer()) instanceof SymbolTypePointer ptr)
                || ptr.getElementType().getSizeBytes() != 1) return false;
        if (dst instanceof PointerDereferenceIndexed i && !SymbolType.BYTE.equals(type(i.getIndex()))) return false;
        var base = dst.getPointer();
        if (base instanceof VariableRef v && program.getScope().getVariable(v).isKindLoadStore())
            return boundedRoot.test(v);
        return check(base, Root.OBJECT, 0, null)
                || check(base, Root.NUMERIC, dst instanceof PointerDereferenceIndexed ? 255 : 0, null);
    }

    private boolean internal(ProcedureRef ref, SymbolTypeProcedure signature) {
        var proc = program.getScope().getProcedure(ref);
        return proc != null && !proc.isDeclaredExtern() && !proc.isAsmLibraryProcedure()
                && (signature == null || signature.equals(proc.getType()))
                && program.getGraph().getBlock(ref.getLabelRef()) != null;
    }

    private boolean check(RValue value, Root root, long reach, SymbolTypeProcedure target) {
        budget = 128;
        anchored = false;
        return trace(value, root, reach, target) && anchored;
    }

    /** Named objects retain their storage identity through typed, in-object C traversal.
     * Raw addresses require a finite, non-wrapping bound, including the final index. */
    private boolean trace(RValue value, Root root, long reach, SymbolTypeProcedure target) {
        if (--budget < 0 || reach < 0 || reach > 0xffff) return false;
        if (value instanceof ConstantValue c && root == Root.NUMERIC) {
            long base = literal(c);
            return anchored = base >= 256 && base + reach <= 0xffff;
        }
        if (value instanceof ConstantRef c) {
            Variable var = program.getScope().getVariable(c);
            if (var == null || var.isDeclarationOnly() || var.isAsmLibraryImport()) return false;
            if (var.getInitValue() instanceof ConstantArray data)
                return anchored = root == Root.OBJECT
                        && FragmentBindingAddresses.contains(program.getScope(), var, data, reach);
            return trace(var.getInitValue(), root, reach, target);
        }
        if (value instanceof ConstantSymbolPointer address) {
            var symbol = program.getScope().getSymbol(address.getToSymbol());
            return anchored = root == Root.PROCEDURE ? symbol instanceof Procedure p && internal(p.getRef(), target)
                    : symbol instanceof Variable var && ordinary(var) && reach < var.getType().getSizeBytes();
        }
        if (value instanceof ConstantBinary b && root == Root.OBJECT && b.getOperator() == Operators.PLUS) {
            long offset = literal(b.getRight());
            return offset >= 0 && trace(b.getLeft(), root, reach + offset, target);
        }
        if (value instanceof CastValue cast && cast.getToType() instanceof SymbolTypePointer)
            return trace(cast.getValue(), root, reach, target);
        if (value instanceof ConstantCastValue cast && cast.getToType() instanceof SymbolTypePointer)
            return trace(cast.getValue(), root, reach, target);
        if (!(value instanceof VariableRef ref) || !(type(ref) instanceof SymbolTypePointer)) return false;
        if (!path.add(ref)) return root == Root.OBJECT;
        try {
            var def = definition(ref);
            if (def instanceof StatementAssignment a)
                return (a.getOperator() == null || root == Root.OBJECT && a.getOperator() == Operators.INCREMENT)
                        && trace(a.getrValue2(), root, reach + (a.getOperator() == null ? 0 : 1), target);
            if (!(def instanceof StatementPhiBlock phi) || phi.getPhiVariable(ref) == null) return false;
            var header = program.getStatementInfos().getBlock(phi);
            var inputs = phi.getPhiVariable(ref).getValues();
            var incoming = new HashSet<>(program.getGraph().getPredecessors(header).stream().map(Graph.Block::getLabel).toList());
            if (incoming.isEmpty() || incoming.size() != inputs.size()) return false;
            for (var input : inputs) if (!incoming.remove(input.getPredecessor())) return false;
            if (program.isProcedureEntry(header) && ProcedureUtils.isEntrypoint(program.getProcedure(header).getRef(), program))
                return false;
            if (root == Root.NUMERIC && inputs.size() == 2 && !program.isProcedureEntry(header)
                    && counted(ref, header, phi, inputs, reach)) return true;
            for (var input : inputs) if (!trace(input.getrValue(), root, reach, target)) return false;
            return true;
        } finally {
            path.remove(ref);
        }
    }

    private boolean ordinary(Variable variable) {
        return !variable.isDeclarationOnly() && !variable.isAsmLibraryImport() && variable.getMemoryAddress() == null
                && Scope.SEGMENT_DATA_DEFAULT.equals(variable.getDataSegment())
                && (variable.getAllocation() instanceof Registers.RegisterMainMem mem && !mem.isAddressHardcoded()
                    || variable.isArray() && variable.getAllocation() == null);
    }

    private SymbolType type(RValue value) { return SymbolTypeInference.inferType(program.getScope(), value); }

    private long literal(RValue value) {
        try {
            if (value instanceof ConstantValue c && c.calculateLiteral(program.getScope()) instanceof ConstantEnumerable<?> n)
                return n.getInteger();
        } catch (ConstantNotLiteral ignored) { }
        return -1;
    }

    private Statement definition(RValue value) {
        if (!(value instanceof VariableRef ref)) return null;
        var v = program.getScope().getVariable(ref);
        if (v == null || v.isVolatile() || !(v.isKindPhiVersion() || v.isKindIntermediate())) return null;
        var id = program.getVariableReferenceInfos().getVarDefineStatement(ref);
        return id == null ? null : program.getStatementInfos().getStatement(id);
    }

    /** Paired header phis must advance on the same latch. The untaken edge must
     * return, so every pointer advancement consumes a successful guard. */
    private boolean counted(VariableRef ref, Graph.Block header, StatementPhiBlock phi,
                            List<StatementPhiBlock.PhiRValue> inputs, long reach) {
        var statements = header.getStatements();
        if (!(statements.get(statements.size() - 1) instanceof StatementConditionalJump test)
                || !(test.getrValue1() instanceof VariableRef counter) || phi.getPhiVariable(counter) == null) return false;
        var exit = program.getGraph().getDefaultSuccessor(header);
        while (exit != null && exit.getConditionalSuccessor() == null && exit.getCallSuccessor() == null && --budget > 0) {
            if (exit.getStatements().stream().anyMatch(StatementReturn.class::isInstance)) break;
            exit = program.getGraph().getDefaultSuccessor(exit);
        }
        if (exit == null || exit.getStatements().stream().noneMatch(StatementReturn.class::isInstance)) return false;
        for (int i = 0; i < 2; i++) {
            var latch = inputs.get(i);
            var seed = inputs.get(1 - i);
            long stride = step(ref, latch.getrValue());
            if (stride <= 0 || stride > 65535 || step(counter, phi.getrValue(latch.getPredecessor(), counter)) != 1) continue;
            var start = phi.getrValue(seed.getPredecessor(), counter);
            long count = -1;
            if (test.getOperator() == Operators.LT && SymbolType.BYTE.equals(type(counter)) && literal(start) == 0) {
                count = literal(test.getrValue2());
                if (count > 255) return false;
            } else if (test.getOperator() == Operators.NEQ && type(counter) instanceof SymbolTypePointer
                    && definition(start) instanceof StatementAssignment init && init.getOperator() == null
                    && definition(test.getrValue2()) instanceof StatementAssignment limit && limit.getOperator() == Operators.PLUS
                    && sameBase(init.getrValue2(), limit.getrValue1())) count = literal(limit.getrValue2());
            return count >= 0 && count <= 65535 && trace(seed.getrValue(), Root.NUMERIC, reach + stride * count, null);
        }
        return false;
    }

    /** Compare the value feeding both ends of a counted walk. Repeated reads
     * from a mutable variable need not have the same value. */
    private boolean sameBase(RValue start, RValue end) {
        while (start instanceof CastValue cast && cast.getToType() instanceof SymbolTypePointer) start = cast.getValue();
        while (end instanceof CastValue cast && cast.getToType() instanceof SymbolTypePointer) end = cast.getValue();
        return start.equals(end) && (start instanceof ConstantValue || definition(start) != null);
    }

    private long step(VariableRef ref, RValue next) {
        if (!(definition(next) instanceof StatementAssignment a)) return -1;
        if (a.getOperator() == Operators.INCREMENT && ref.equals(a.getrValue2())) return 1;
        return a.getOperator() == Operators.PLUS && ref.equals(a.getrValue1()) ? literal(a.getrValue2()) : -1;
    }
}
