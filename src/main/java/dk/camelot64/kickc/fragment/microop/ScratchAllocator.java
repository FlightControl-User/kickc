package dk.camelot64.kickc.fragment.microop;

/**
 * Vends {@link ScratchSlot} handles during fragment edge generation.
 * <p>
 * One {@code ScratchAllocator} instance is passed into each
 * {@link dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdgeProvider#outgoing}
 * call. Edges that need temporary ZP scratch space call {@link #alloc(int)} to
 * obtain an abstract slot handle and embed it in their {@link Addr.ZpScratch} /
 * {@link Addr.ZpScratchIndIdx} operands.
 * <p>
 * <strong>No concrete ZP address is assigned here.</strong> Addresses are resolved
 * by {@link ScratchLayout} after the A* solver picks the winning path.
 * <p>
 * See [FRAG-SCRATCH] in fragment.md for the full lifecycle.
 */
public final class ScratchAllocator {

    private int nextIndex = 0;

    /**
     * Vend a new scratch slot of the given byte size.
     *
     * @param byteSize number of consecutive ZP bytes this slot requires (≥ 1)
     * @return a fresh {@link ScratchSlot} with a unique index within this allocator
     */
    public ScratchSlot alloc(int byteSize) {
        return new ScratchSlot(nextIndex++, byteSize);
    }

    /**
     * Convenience: vend a 1-byte scratch slot.
     */
    public ScratchSlot alloc1() {
        return alloc(1);
    }

    /**
     * Convenience: vend a 2-byte scratch slot (pointer-sized, for {@code (zp),y} use).
     */
    public ScratchSlot alloc2() {
        return alloc(2);
    }

    /** Number of slots vended so far. */
    public int size() {
        return nextIndex;
    }
}

