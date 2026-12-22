package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.ScratchAllocator;

import java.util.List;
import java.util.Set;

/** Translate the current unsatisfied goal into a reusable producer demand for A*. */
public final class FragmentEdgeProvider {

    /** All state-dependent inputs to candidate construction. Preconditions still run per state. */
    record Demand(Set<ValueProducerTable.ProducerRequest> requests, MemKey activeKey, boolean preferY, CarryState carry) {
        static Demand from(MachineState state, FragmentGoal goal) {
            MemKey active = goal.kind() == FragmentGoal.Kind.MULTI_BYTE_ASSIGN
                    ? firstUnsatisfiedGoalMemKey(state, goal.goalState()) : null;
            return new Demand(ValueProducerTable.collectRequests(state, goal), active, shouldPreferYComputedIndex(state), state.carry());
        }
    }

    public List<FragmentEdge> outgoing(MachineState state, FragmentGoal goal, ScratchAllocator allocator) {
        return candidates(Demand.from(state, goal), goal, allocator);
    }

    List<FragmentEdge> candidates(Demand demand, FragmentGoal goal, ScratchAllocator allocator) {
        return ProducerRegistry.candidates(demand, goal, allocator);
    }

    private static boolean shouldPreferYComputedIndex(MachineState state) {
        ValueSlot aVal = state.get(ResourceNode.A);
        ValueSlot yVal = state.get(ResourceNode.Y);
        return aVal instanceof ValueSlot.IndexedLoad indexedLoad
                && !(yVal instanceof ValueSlot.Unknown)
                && indexedLoad.idx().equals(yVal);
    }

    private static MemKey firstUnsatisfiedGoalMemKey(MachineState state, MachineState goalState) {
        for (MemKey key : goalState.memKeys()) {
            if (!state.getMem(key).matches(goalState.getMem(key))) {
                return key;
            }
        }
        return null;
    }
}
