package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpec;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.synthesis.graph.AluOp;
import dk.camelot64.kickc.fragment.synthesis.graph.ConsumerRequirement;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.model.operators.AssignmentField;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.values.ConstantValue;
import dk.camelot64.kickc.model.values.PointerDereferenceIndexed;
import dk.camelot64.kickc.model.values.RValue;
import dk.camelot64.kickc.model.values.VariableRef;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.statements.StatementAssignment;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.Set;

import static dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.*;
import static dk.camelot64.kickc.model.Registers.RegisterType.*;

/** Reuse the allocator's live-through information during ordinary assignments.
 * Phi transitions and calls have their own substatement rules in the compiler. */
final class FragmentRegisterPressure {
    private static final Map<Registers.RegisterType, ResourceNode> INDEXES = Map.of(REG_X, X, REG_Y, Y);

    private static final Map<Registers.RegisterType, RegisterId> LOADS = Map.of(
            REG_A, RegisterId.A, REG_X, RegisterId.X, REG_Y, RegisterId.Y, REG_Z, RegisterId.Z);

    private FragmentRegisterPressure() {}

    private record Read(StatementAssignment next, VariableRef result, int width, RegisterId target,
                        AssignmentField field) {
        boolean source() { return result.equals(next.getrValue2()); }
        boolean left() { return result.equals(next.getrValue1()); }
        RValue indexBase() {
            if (width != 1) return null;
            if (next.getlValue() instanceof PointerDereferenceIndexed store && result.equals(store.getIndex()))
                return store.getPointer();
            if (next.getrValue2() instanceof PointerDereferenceIndexed load && result.equals(load.getIndex()))
                return load.getPointer();
            return null;
        }
    }

    private record Rule(Predicate<Read> matches, Function<Read, ConsumerRequirement> preference) {}

    private static final ConsumerRequirement LOW_A = new ConsumerRequirement(0, RegisterId.A);

    /** Predict a single first use. These are cost preferences, never live-in facts.
     * Direct moves prefer the allocated register. Wide copies, arithmetic and left
     * shifts normally start with the low byte. Indirect addressing needs Y. */
    private static final List<Rule> CONSUMERS = List.of(
            new Rule(r -> r.source() && r.field != null && r.field.fits(r.width),
                    r -> new ConsumerRequirement(r.field.offset(), r.target)),
            new Rule(r -> r.source() && (r.next.getOperator() == null
                    || r.next.getOperator() == Operators.CAST_BYTE || r.next.getOperator() == Operators.CAST_SBYTE),
                    r -> new ConsumerRequirement(0, r.target)),
            new Rule(r -> r.left() && r.next.getOperator() instanceof OperatorBinary op
                    && (AluOp.fromOperator(op) != null || op == Operators.SHIFT_LEFT), r -> LOW_A),
            new Rule(r -> r.indexBase() instanceof VariableRef, r -> ConsumerRequirement.index(false, r.target)),
            new Rule(r -> r.indexBase() instanceof ConstantValue, r -> ConsumerRequirement.index(true, r.target)));

    /** Only the very next assignment in this block can consume a retained byte. */
    static ConsumerRequirement consumer(AsmFragmentInstanceSpec spec, Integer index) {
        if (index == null || spec == null || spec.getProgram() == null) return null;
        var program = spec.getProgram();
        var statements = program.getStatementInfos();
        if (!(statements.getStatement(index) instanceof StatementAssignment producer)
                || !(producer.getlValue() instanceof VariableRef result)) return null;
        var output = program.getScope().getVariable(result);
        if (output == null || output.isVolatile()
                || output.getAllocation() == null || !output.getAllocation().isMem()
                || output.getAllocation().isAddressHardcoded()) return null;
        var block = statements.getBlock(producer);
        if (block == null) return null;
        var list = block.getStatements();
        int i = list.indexOf(producer);
        if (i < 0 || i + 1 >= list.size() || !(list.get(i + 1) instanceof StatementAssignment next))
            return null;
        RegisterId target = RegisterId.A;
        if (next.getlValue() instanceof VariableRef ref) {
            var variable = program.getScope().getVariable(ref);
            if (variable == null || variable.getAllocation() == null) return null;
            target = LOADS.getOrDefault(variable.getAllocation().getType(), RegisterId.A);
        }
        var read = new Read(next, result, output.getType().getSizeBytes(), target,
                AssignmentField.forRead(next.getOperator()));
        for (var rule : CONSUMERS)
            if (rule.matches.test(read)) return rule.preference.apply(read);
        return null;
    }

    static Set<ResourceNode> conflicts(AsmFragmentInstanceSpec spec, Integer statementIndex,
                                       AsmFragmentTemplate candidate) {
        var program = spec.getProgram();
        if (statementIndex == null || program == null || !program.hasLiveRangeVariablesEffective()
                || !(program.getStatementInfos().getStatement(statementIndex) instanceof StatementAssignment stmt))
            return Set.of();

        var live = EnumSet.noneOf(ResourceNode.class);
        for (var ref : program.getLiveRangeVariablesEffective().getAliveEffective(stmt)) {
            if (ref.equals(stmt.getlValue())) continue;
            var variable = program.getScope().getVariable(ref);
            var allocation = variable == null ? null : variable.getAllocation();
            if (allocation == null) continue;
            var index = INDEXES.get(allocation.getType());
            if (index != null) live.add(index);
        }
        if (live.isEmpty()) return Set.of();
        var effects = candidate.getClobber();
        // Protect the complete live set so choosing an alternative cannot simply
        // move the conflict from one live index register to the other.
        return live.contains(X) && effects.isClobberX() || live.contains(Y) && effects.isClobberY()
                ? Set.copyOf(live) : Set.of();
    }
}
