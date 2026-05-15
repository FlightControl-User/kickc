package dk.camelot64.kickc.fragment.microop;

/**
 * An opaque handle for a dynamically-allocated scratch zero-page region.
 * <p>
 * {@code ScratchSlot} instances are vended by {@link ScratchAllocator} during
 * {@link dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdgeProvider edge generation}.
 * No concrete ZP address is assigned at vending time — the actual address is determined
 * only after the A* solver selects the optimal path, via {@link ScratchLayout}.
 * <p>
 * Addr variants that carry a slot: {@link Addr.ZpScratch}, {@link Addr.ZpScratchOff},
 * {@link Addr.ZpScratchIndIdx}.
 * <p>
 * See [FRAG-SCRATCH] in fragment.md for the full lifecycle.
 *
 * @param index    sequential index within the allocator that created this slot (0-based)
 * @param byteSize number of consecutive ZP bytes reserved for this slot (1 for a plain byte,
 *                 2 for a pointer that will be used with (zp),y addressing)
 */
public record ScratchSlot(int index, int byteSize) {

    public ScratchSlot {
        if (byteSize < 1) throw new IllegalArgumentException("byteSize must be >= 1, got " + byteSize);
    }

    @Override
    public String toString() {
        return "scratch[" + index + "," + byteSize + "]";
    }
}

