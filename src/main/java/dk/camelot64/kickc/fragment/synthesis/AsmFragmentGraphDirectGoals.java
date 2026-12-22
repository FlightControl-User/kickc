package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;

/**
 * Shared canonical direct-goal helpers for graph-backed byte generators.
 */
final class AsmFragmentGraphDirectGoals {

    private AsmFragmentGraphDirectGoals() {
    }

    /** Canonical first 2-byte scratch-pointer slot allocated by {@link dk.camelot64.kickc.fragment.microop.ScratchAllocator}. */
    static final ScratchSlot SOLVER_SCRATCH_PTR_0 = new ScratchSlot(2, 2);

    /** Canonical second 2-byte scratch-pointer slot allocated by {@link dk.camelot64.kickc.fragment.microop.ScratchAllocator}. */
    static final ScratchSlot SOLVER_SCRATCH_PTR_1 = new ScratchSlot(3, 2);

    static ResourceNode toByteAssignTargetNode(AsmFragmentGeneratorLocation loc) {
        return loc == null ? null : loc.destination();
    }
}
