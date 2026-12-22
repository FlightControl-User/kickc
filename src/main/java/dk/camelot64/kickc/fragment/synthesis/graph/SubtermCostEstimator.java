package dk.camelot64.kickc.fragment.synthesis.graph;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Lower bounds in emitted bytes for the current graph producers. A single
 * instruction or macro may satisfy several constraints. Only independent
 * direct writes and distinct indexed reads are additive within their groups.
 * Take the maximum across groups so a fused instruction is never charged twice.
 */
final class SubtermCostEstimator {
    private static final ResourceNode[] REGISTERS = ResourceNode.values();

    private record Destination(ResourceNode reg, MemKey key, ValueSlot value, int writeBytes, int[] shiftBounds) {
        Destination(ResourceNode reg, MemKey key, ValueSlot value, int writeBytes, FragmentGoal goal) {
            this(reg, key, value, writeBytes, value instanceof ValueSlot.Shifted shift
                    ? ShiftRules.lowerBounds(shift, goal.cpu()) : null);
        }

        boolean satisfied(MachineState state) {
            return (reg == null ? state.getMem(key) : state.get(reg)).matches(value);
        }
    }

    private final Destination[] destinations;
    private final ValueSlot.IndexedLoad[] reads;
    private final int quadCopyBytes;

    SubtermCostEstimator(FragmentGoal goal) {
        // LDQ/STQ can replace four independent byte stores. This remains a
        // lower bound when a register-protection policy excludes that edge.
        quadCopyBytes = WideRules.qCopyBytes(goal);
        // These goals have terminal schedules. Its symbolic effects can
        // include unchanged bytes, so counting destination writes is unsound.
        boolean wideMacro = switch (goal.kind()) {
            case MULTI_BYTE_COMPOSE, MULTI_BYTE_ALU, MULTI_BYTE_SHIFT, MULTI_BYTE_INC_DEC, MULTI_BYTE_COMPARE_BRANCH -> true;
            default -> false;
        };
        var targets = new ArrayList<Destination>();
        Set<ValueSlot.IndexedLoad> indexed = new LinkedHashSet<>();
        if (!wideMacro) {
            MachineState target = goal.goalState();
            for (ResourceNode reg : REGISTERS) {
                ValueSlot value = target.get(reg);
                if (value instanceof ValueSlot.Unknown) continue;
                targets.add(new Destination(reg, null, value, 0, goal));
                collectReads(value, indexed);
            }
            for (MemKey key : target.memKeys()) {
                ValueSlot value = target.getMem(key);
                if (value instanceof ValueSlot.Unknown) continue;
                // The destination selects the addressing mode, even when the
                // source binding lives outside zero page or is an immediate.
                int writeBytes = Boolean.FALSE.equals(goal.bindings().get(key)) ? 3 : 2;
                targets.add(new Destination(null, key, value, writeBytes, goal));
                collectReads(value, indexed);
            }
        }
        destinations = targets.toArray(Destination[]::new);
        reads = indexed.toArray(ValueSlot.IndexedLoad[]::new);
    }

    int h(MachineState state) {
        int writes = 0;
        int bound = 0;
        for (Destination target : destinations) {
            if (target.satisfied(state)) continue;
            writes += target.writeBytes();
            // Even a complex result might be one TAX or TAY away.
            int remaining = target.value() instanceof ValueSlot.Shifted shift
                    ? remainingShift(state, shift, target.shiftBounds()) : 1;
            bound = Math.max(bound, remaining);
        }
        if (bound == 0) return 0;

        int readBytes = 0;
        for (ValueSlot.IndexedLoad read : reads) {
            // A subterm already contained in a larger result might never
            // need to be read again. Count only outstanding dependencies.
            if (state.containsSubterm(read)) continue;
            readBytes += 2;
            if (read.ptr() instanceof ValueSlot.WordValue pointer
                    && pointer.lo() instanceof ValueSlot.IndexedLoad
                    && pointer.hi() instanceof ValueSlot.IndexedLoad
                    && !state.containsSubterm(pointer)) {
                // A fetched pointer requires two zero-page stores before
                // the indirect access. Discount any available pointer bytes.
                int prep = 4;
                if (!state.containsSubterm(pointer.lo())) prep += 2;
                if (!state.containsSubterm(pointer.hi())) prep += 2;
                bound = Math.max(bound, prep + 2);
            }
        }
        return Math.max(Math.min(writes, quadCopyBytes), Math.max(bound, readBytes));
    }

    /** Stop at pointer words. A macro can fetch both bytes with one shared address setup. */
    private static void collectReads(ValueSlot value, Set<ValueSlot.IndexedLoad> out) {
        if (value instanceof ValueSlot.IndexedLoad read) {
            if (out.add(read)) collectReads(read.idx(), out);
        } else if (value instanceof ValueSlot.Result result) {
            collectReads(result.left(), out);
            collectReads(result.right(), out);
        } else if (value instanceof ValueSlot.Shifted shift) {
            collectReads(shift.operand(), out);
        }
    }

    private static int remainingShift(MachineState state, ValueSlot.Shifted goal, int[] bounds) {
        int done = 0;
        for (ResourceNode reg : REGISTERS)
            done = Math.max(done, matchingCount(state.get(reg), goal));
        for (MemKey key : state.memKeys())
            done = Math.max(done, matchingCount(state.getMem(key), goal));
        int remaining = Math.max(0, goal.count() - done);
        return Math.max(1, bounds[Math.min(remaining, bounds.length - 1)]);
    }

    private static int matchingCount(ValueSlot value, ValueSlot.Shifted goal) {
        return value instanceof ValueSlot.Shifted shift && shift.op() == goal.op()
                && shift.operand().matches(goal.operand()) ? shift.count() : 0;
    }
}
