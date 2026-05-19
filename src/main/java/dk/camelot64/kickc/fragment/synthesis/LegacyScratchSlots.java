package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.ScratchSlot;

/**
 * Shared scratch-slot identities for legacy direct-generator sequences.
 *
 * <p>These sequences are still lowered outside the graph solver, but Stage 6 requires
 * them to carry typed {@link ScratchSlot} handles all the way to {@code ScratchLayout}.
 * Centralizing the slot identities removes the duplicated per-class constants that were
 * keeping the old $fa..$ff convention alive as ad-hoc literals.
 */
final class LegacyScratchSlots {

    static final ScratchSlot TMP_0 = new ScratchSlot(0, 1);
    static final ScratchSlot TMP_1 = new ScratchSlot(1, 1);
    static final ScratchSlot TMP_2 = new ScratchSlot(2, 1);
    static final ScratchSlot PTR_0 = new ScratchSlot(3, 2);
    static final ScratchSlot PTR_1 = new ScratchSlot(4, 2);

    private LegacyScratchSlots() {
    }
}


