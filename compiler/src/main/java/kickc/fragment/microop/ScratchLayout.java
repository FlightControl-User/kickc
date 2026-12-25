package kickc.fragment.microop;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
/**
 * Dense, ordered slot names for the winning path. Cached templates keep these
 * names until statement placement. Standalone tools can request explicit addresses.
 */
public final class ScratchLayout {

    /** Shared empty layout for fragments that need no scratch ZP space. */
    public static final ScratchLayout EMPTY = new ScratchLayout(List.of(), Map.of());

    /** slot -> base ZP address */
    private final Map<ScratchSlot, Integer> addresses;

    private final List<ScratchSlot> slots;

    private ScratchLayout(List<ScratchSlot> slots, Map<ScratchSlot, Integer> addresses) {
        this.slots = List.copyOf(slots);
        this.addresses = Map.copyOf(addresses);
    }

    public List<ScratchSlot> slots() {
        return slots;
    }

    public static ScratchLayout symbolic(int... widths) {
        var slots = new java.util.ArrayList<ScratchSlot>();
        for (int width : widths) slots.add(new ScratchSlot(slots.size(), width));
        return new ScratchLayout(slots, Map.of());
    }

    public static ScratchLayout symbolic(MicroOps sequence) {
        Map<Integer, ScratchSlot> byIndex = new TreeMap<>();
        for (MicroOp op : sequence.getOps()) collectFromAddr(op.addr(), byIndex);
        return byIndex.isEmpty() ? EMPTY : new ScratchLayout(List.copyOf(byIndex.values()), Map.of());
    }

    public String placeholder(ScratchSlot slot) {
        int index = slots.indexOf(slot);
        if (index < 0) throw new IllegalArgumentException("Unknown scratch slot " + slot);
        return "{s" + (index + 1) + "}";
    }

    String operand(ScratchSlot slot, int offset) {
        if (offset < 0 || offset >= slot.byteSize()) throw new IllegalArgumentException("Invalid offset " + offset);
        if (!addresses.isEmpty()) return String.format("$%02x", addressOf(slot, offset));
        return placeholder(slot) + (offset == 0 ? "" : "+" + offset);
    }

    // -------------------------------------------------------------------------
    // Factory
    // -------------------------------------------------------------------------

    /**
     * Standalone rendering with a caller-provided contiguous region. Production
     * templates use {@link #symbolic(MicroOps)} for per-statement placement.
     *
     * @param sequence the winning MicroOps from the solver
     * @param topAddr highest ZP byte available for scratch (e.g. {@code 0xff})
     * @return a fully resolved layout, or {@link #EMPTY} if no scratch slots appear
     */
    public static ScratchLayout fromSolution(MicroOps sequence, int topAddr) {
        return symbolic(sequence).endingAt(topAddr);
    }

    public ScratchLayout endingAt(int topAddr) {
        if (isEmpty()) return EMPTY;

        int totalBytes = 0;
        for (ScratchSlot slot : slots) totalBytes += slot.byteSize();
        int baseAddr = topAddr - totalBytes + 1;
        if (baseAddr < 0 || topAddr > 255) throw new IllegalArgumentException("Scratch outside zero page");

        LinkedHashMap<ScratchSlot, Integer> addresses = new LinkedHashMap<>();
        int nextAddr = baseAddr;
        for (ScratchSlot slot : slots) {
            addresses.put(slot, nextAddr);
            nextAddr += slot.byteSize();
        }
        return new ScratchLayout(slots, addresses);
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
        return slots.isEmpty();
    }

    @Override
    public String toString() {
        return "ScratchLayout" + addresses;
    }

    // -------------------------------------------------------------------------
    // Internal: extract ScratchSlots from a MicroOp (Java 17 instanceof patterns)
    // -------------------------------------------------------------------------

    private static void collectFromAddr(Addr addr, Map<Integer, ScratchSlot> byIndex) {
        if      (addr instanceof Addr.ZpScratch      a) byIndex.putIfAbsent(a.slot().index(), a.slot());
        else if (addr instanceof Addr.ZpScratchOff   a) byIndex.putIfAbsent(a.slot().index(), a.slot());
        else if (addr instanceof Addr.ZpScratchIndIdx a) byIndex.putIfAbsent(a.slot().index(), a.slot());
    }
}







