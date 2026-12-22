package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.Graph;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.operators.Operator;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.statements.*;
import dk.camelot64.kickc.model.values.*;
import dk.camelot64.kickc.passes.utils.ProcedureUtils;

import java.util.*;
import java.util.function.IntPredicate;

/** A context-insensitive call graph for a finite set of pointer/counter states.
 * A return propagates to every continuation of the callee. This can only add
 * possibilities. Unknown callbacks and incomplete graphs give no proof. */
final class FragmentCounterFlow {
    /** Guards that refine a path using the unsigned companion byte. Other
     * branches keep both successors. The predicate receives counter - literal. */
    private static final Map<Operator, IntPredicate> GUARDS = Map.of(
            Operators.EQ, difference -> difference == 0,
            Operators.NEQ, difference -> difference != 0);

    private final Map<LabelRef, List<LabelRef>> next = new HashMap<>();
    private final Map<LabelRef, StatementConditionalJump> tests = new HashMap<>();
    private final Set<LabelRef> empty = new HashSet<>();
    private final LabelRef start;

    private FragmentCounterFlow(LabelRef start) {
        this.start = start;
    }

    static FragmentCounterFlow build(Program program, List<Graph.Block> blocks) {
        if (program.getStartProcedure() == null) return null;
        var flow = new FragmentCounterFlow(program.getStartProcedure().getLabelRef());
        var callbacks = new ArrayList<ProcedureRef>();
        for (var block : blocks) {
            flow.next.put(block.getLabel(), new ArrayList<>());
            if (!program.isProcedureEntry(block)) continue;
            var proc = program.getProcedure(block);
            if (proc == null || proc.getInterruptType() != null || proc.isAsmExportLibraryProcedure()) return null;
            if (!proc.getRef().equals(program.getStartProcedure()) && ProcedureUtils.isEntrypoint(proc.getRef(), program))
                callbacks.add(proc.getRef());
        }
        if (!flow.next.containsKey(flow.start)) return null;
        for (var block : blocks) {
            var label = block.getLabel();
            var out = flow.next.get(label);
            var continuation = block.getDefaultSuccessor();
            if (block.getStatements().stream().allMatch(s -> s instanceof StatementPhiBlock))
                flow.empty.add(label);
            List<ProcedureRef> callees = null;
            boolean returns = false;
            for (var statement : block.getStatements()) {
                if (statement instanceof StatementReturn) returns = true;
                if (statement instanceof StatementConditionalJump jump
                        && jump.getDestination().equals(block.getConditionalSuccessor())
                        && !jump.getDestination().equals(continuation))
                    flow.tests.put(label, jump);
                if (statement instanceof StatementCall || statement instanceof StatementCallExecute) {
                    if (callees != null) return null;
                    var ref = statement instanceof StatementCall call ? call.getProcedure()
                            : ((StatementCallExecute) statement).getProcedure();
                    callees = ref == null ? callbacks : List.of(ref);
                }
            }
            if (returns) {
                var procedure = program.getProcedure(block);
                if (procedure == null || callees != null || block.getConditionalSuccessor() != null
                        || !label.equals(procedure.getRef().getReturnBlock())) return null;
                continue;
            }
            if (!flow.next.containsKey(continuation)) return null;
            if (callees == null) {
                out.add(continuation);
                if (block.getConditionalSuccessor() != null) {
                    if (!flow.next.containsKey(block.getConditionalSuccessor())) return null;
                    out.add(block.getConditionalSuccessor());
                }
            } else {
                if (callees.isEmpty() || block.getConditionalSuccessor() != null) return null;
                for (var ref : callees) {
                    if (!flow.next.containsKey(ref.getLabelRef()) || !flow.next.containsKey(ref.getReturnBlock()))
                        return null;
                    out.add(ref.getLabelRef());
                    flow.next.get(ref.getReturnBlock()).add(continuation);
                }
            }
        }
        return flow;
    }

    private static Boolean outcome(StatementConditionalJump test, VariableRef counter, int value) {
        if (test == null || test.getOperator() == null || counter == null || !counter.equals(test.getrValue1())
                || !(test.getrValue2() instanceof ConstantInteger n) || n.getInteger() < 0 || n.getInteger() > 255)
            return null;
        var guard = GUARDS.get(test.getOperator());
        return guard == null ? null : guard.test(value - n.getInteger().intValue());
    }

    private record Visit(LabelRef label, FragmentPointerBounds.Position position) {}

    /** Keep the two coordinates correlated at joins. Exceeding the work
     * limit rejects the optimization, never a path within the proof. */
    boolean check(VariableRef counter, Map<LabelRef, FragmentPointerBounds.Step> steps) {
        var seen = new HashSet<Visit>();
        var pending = new ArrayDeque<Visit>();
        pending.push(new Visit(start, new FragmentPointerBounds.Position(-1, -1)));
        while (!pending.isEmpty()) {
            var visit = pending.pop();
            if (!seen.add(visit)) continue;
            if (seen.size() > 32768) return false;
            var step = steps.get(visit.label);
            var positions = step == null ? List.of(visit.position) : step.apply(visit.position);
            for (var pos : positions) {
                if (!pos.safe() && !(pos.address() == -1 && step == null && empty.contains(visit.label))) return false;
                var test = tests.get(visit.label);
                Boolean taken = outcome(test, counter, pos.counter());
                for (var target : next.get(visit.label))
                    if (taken == null || taken == target.equals(test.getDestination()))
                        pending.push(new Visit(target, pos));
            }
        }
        return true;
    }
}
