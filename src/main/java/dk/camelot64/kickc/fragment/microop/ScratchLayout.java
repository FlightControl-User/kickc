package dk.camelot64.kickc.fragment.microop;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
/**
 * Maps each {@link ScratchSlot} used by a winning A* path to a concrete ZP address.
 * <p>
 * Created once per FragmentSolution by
 * {@link #fromSequence(MicroOps, int)}. The layout is then passed to
 * {@code CpuTarget.lower(MicroOps, ScratchLayout)} so that
 * {@link Addr.ZpScratch}, {@link Addr.ZpScratchOff}, and
 * {@link Addr.ZpScratchIndIdx} operands can be resolved to concrete ZP addresses.
 * <p>
 * ZP addresses are assigned in slot-index order starting from {@code baseAddr};
 * multi-byte slots ({@link ScratchSlot#byteSize()} &gt; 1) consume consecutive bytes.
 * <p>
 * See [FRAG-SCRATCH] in fragment.md for the full lifecycle.
 */
public final class ScratchLayout {

    /** Shared empty layout for fragments that need no scratch ZP space. */
    public static final ScratchLayout EMPTY = new ScratchLayout(Map.of());

    /** slot -> base ZP address */
    private final Map<ScratchSlot, Integer> addresses;

    private ScratchLayout(Map<ScratchSlot, Integer> addresses) {
        this.addresses = Map.copyOf(addresses);
    }

    // -------------------------------------------------------------------------
    // Factory
    // -------------------------------------------------------------------------

    /**
     * Walk {@code sequence} and collect all {@link ScratchSlot}s referenced by
     * {@link Addr.ZpScratch}, {@link Addr.ZpScratchOff}, or
     * {@link Addr.ZpScratchIndIdx} operands. Assign consecutive ZP addresses
     * starting from {@code baseAddr} in slot-index order.
     *
     * @param sequence the winning MicroOps from the solver
     * @param baseAddr first ZP byte available for scratch (e.g. {@code 0xfc})
     * @return a fully resolved layout, or {@link #EMPTY} if no scratch slots appear
     */
    public static ScratchLayout fromSequence(MicroOps sequence, int baseAddr) {
        // Collect slots in slot-index order (TreeMap sorts by index key)
        Map<Integer, ScratchSlot> byIndex = new TreeMap<>();
        for (MicroOp op : sequence.getOps()) {
            collectSlots(op, byIndex);
        }
        if (byIndex.isEmpty()) return EMPTY;

        LinkedHashMap<ScratchSlot, Integer> addresses = new LinkedHashMap<>();
        int nextAddr = baseAddr;
        for (ScratchSlot slot : byIndex.values()) {
            addresses.put(slot, nextAddr);
            nextAddr += slot.byteSize();
        }
        return new ScratchLayout(addresses);
    }

    /**
     * Like {@link #fromSequence(MicroOps, int)} but allocates slots in <em>descending</em>
     * index order so that higher-indexed slots get lower addresses, and all used bytes fit
     * contiguously ending at {@code topAddr}.
     * <p>
     * This satisfies the project's canonical scratch-address convention:
     * <ul>
     *   <li>SCRATCH_TEMP_0 (index 0, 1 byte) always maps to {@code topAddr} when used alone.</li>
     *   <li>SCRATCH_PTR_0  (index 1, 2 bytes) maps to {@code topAddr-1 .. topAddr} when used alone.</li>
     *   <li>SCRATCH_SAVED_Y(index 2, 1 byte) maps to the byte just below SCRATCH_PTR_0.</li>
     * </ul>
     * With {@code topAddr = 0xff} this gives the canonical {@code $ff}, {@code $fe/$ff},
     * {@code $fd..$ff} address ranges used throughout the fragment generator.
     *
     * @param sequence the winning MicroOps from the solver
     * @param topAddr  highest ZP address available for scratch (e.g. {@code 0xff})
     * @return a fully resolved layout, or {@link #EMPTY} if no scratch slots appear
     */
    public static ScratchLayout fromSequenceTopAddr(MicroOps sequence, int topAddr) {
        // Collect slots in DESCENDING index order (highest index = lowest address)
        Map<Integer, ScratchSlot> byIndexDesc = new TreeMap<>(Comparator.reverseOrder());
        for (MicroOp op : sequence.getOps()) {
            collectSlots(op, byIndexDesc);
        }
        if (byIndexDesc.isEmpty()) return EMPTY;

        // Compute total bytes and derive base address
        int totalBytes = 0;
        for (ScratchSlot slot : byIndexDesc.values()) totalBytes += slot.byteSize();
        int baseAddr = topAddr - totalBytes + 1;

        LinkedHashMap<ScratchSlot, Integer> addresses = new LinkedHashMap<>();
        int nextAddr = baseAddr;
        for (ScratchSlot slot : byIndexDesc.values()) {
            addresses.put(slot, nextAddr);
            nextAddr += slot.byteSize();
        }
        return new ScratchLayout(addresses);
    }

    // -------------------------------------------------------------------------
    // Addr resolution
    // -------------------------------------------------------------------------

    /**
     * Base ZP address of the given slot.
     *
     * @throws IllegalArgumentException if the slot is not in this layout
     */
    public int addressOf(ScratchSlot slot) {
        Integer addr = addresses.get(slot);
        if (addr == null) {
            throw new IllegalArgumentException("ScratchSlot " + slot + " not in layout");
        }
        return addr;
    }

    /**
     * ZP address of byte {@code offset} within the given slot.
     * {@code offset} must satisfy {@code 0 <= offset < slot.byteSize()}.
     *
     * @throws IllegalArgumentException if the slot is not in this layout or offset is out of range
     */
    public int addressOf(ScratchSlot slot, int offset) {
        if (offset < 0 || offset >= slot.byteSize()) {
            throw new IllegalArgumentException(
                    "Offset " + offset + " out of range for " + slot);
        }
        return addressOf(slot) + offset;
    }

    /** {@code true} if no scratch slots are used. */
    public boolean isEmpty() {
        return addresses.isEmpty();
    }

    @Override
    public String toString() {
        return "ScratchLayout" + addresses;
    }

    // -------------------------------------------------------------------------
    // Internal: extract ScratchSlots from a MicroOp (Java 17 instanceof patterns)
    // -------------------------------------------------------------------------

    private static void collectSlots(MicroOp op, Map<Integer, ScratchSlot> byIndex) {
        if      (op instanceof MicroOp.Load    o) collectFromAddr(o.addr(),   byIndex);
        else if (op instanceof MicroOp.Store   o) collectFromAddr(o.addr(),   byIndex);
        else if (op instanceof MicroOp.StoreZero o) collectFromAddr(o.addr(), byIndex);
        else if (op instanceof MicroOp.Adc     o) collectFromAddr(o.addr(),   byIndex);
        else if (op instanceof MicroOp.Sbc     o) collectFromAddr(o.addr(),   byIndex);
        else if (op instanceof MicroOp.And     o) collectFromAddr(o.addr(),   byIndex);
        else if (op instanceof MicroOp.Ora     o) collectFromAddr(o.addr(),   byIndex);
        else if (op instanceof MicroOp.Eor     o) collectFromAddr(o.addr(),   byIndex);
        else if (op instanceof MicroOp.Asl     o) collectFromAddr(o.target(), byIndex);
        else if (op instanceof MicroOp.Lsr     o) collectFromAddr(o.target(), byIndex);
        else if (op instanceof MicroOp.Rol     o) collectFromAddr(o.target(), byIndex);
        else if (op instanceof MicroOp.Ror     o) collectFromAddr(o.target(), byIndex);
        else if (op instanceof MicroOp.Cmp     o) collectFromAddr(o.addr(),   byIndex);
        else if (op instanceof MicroOp.Inc     o) collectFromAddr(o.target(), byIndex);
        else if (op instanceof MicroOp.Dec     o) collectFromAddr(o.target(), byIndex);
        // Branch, Label, Transfer, Push, Pull, flag ops carry no Addr operands
    }

    private static void collectFromAddr(Addr addr, Map<Integer, ScratchSlot> byIndex) {
        if      (addr instanceof Addr.ZpScratch      a) byIndex.putIfAbsent(a.slot().index(), a.slot());
        else if (addr instanceof Addr.ZpScratchOff   a) byIndex.putIfAbsent(a.slot().index(), a.slot());
        else if (addr instanceof Addr.ZpScratchIndIdx a) byIndex.putIfAbsent(a.slot().index(), a.slot());
    }
}







