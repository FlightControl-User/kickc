package dk.camelot64.kickc.fragment.synthesis.graph;

import java.util.Map;
import java.util.Objects;

/**
 * Immutable proof inputs for one fragment instantiation. For m/z slots the
 * address is the location of the variable, never the pointer value stored there.
 * The scalar byte-index contract governs stepping through an element. Only
 * independently proven ranges can establish containment. Whole words are
 * identical or disjoint, even when their addresses are unknown.
 */
public record FragmentAddresses(Map<String, Integer> bases, Map<String, Symbolic> symbols,
                                Map<String, IndexRange> ranges, Map<String, IndexRange> scalarOffsets) {
    public static final FragmentAddresses UNKNOWN = new FragmentAddresses(Map.of());

    public FragmentAddresses(Map<String, Integer> bases) {
        this(bases, Map.of(), Map.of());
    }

    public FragmentAddresses(Map<String, Integer> bases, Map<String, Symbolic> symbols, Map<String, IndexRange> ranges) {
        this(bases, symbols, ranges, Map.of());
    }

    public FragmentAddresses {
        bases = Map.copyOf(bases);
        symbols = Map.copyOf(symbols);
        ranges = Map.copyOf(ranges);
        scalarOffsets = Map.copyOf(scalarOffsets);
        for (int base : bases.values())
            if (base < 0 || base > 0xffff) throw new IllegalArgumentException("Invalid 16-bit address " + base);
    }

    /** Displacement and extent are in bytes. Zero extent means unknown. Only
     * independent allocations may claim separation from other such allocations. */
    public record Symbolic(String object, int displacement, int extent, boolean separate) {
        public Symbolic {
            if (object.isBlank() || extent < 0 || extent > 0x10000)
                throw new IllegalArgumentException("Invalid storage object " + object + " of size " + extent);
        }
    }

    /** Inclusive range of the original unsigned byte index. */
    public record IndexRange(int min, int max) {
        static final IndexRange ZERO = new IndexRange(0, 0);
        static final IndexRange BYTE = new IndexRange(0, 255);

        public IndexRange {
            if (min < 0 || max < min || max > 255) throw new IllegalArgumentException("Invalid byte index range");
        }

        int span() { return max - min; }
    }

    /** One byte of a load or store. The index is retained to correlate equal expressions. */
    private record Lane(String slot, int offset, ValueSlot index, IndexRange range,
                        boolean direct, Integer base, Symbolic symbol) {
        boolean contained() {
            if (symbol == null || !symbol.separate()) return false;
            long start = (long) symbol.displacement() + offset;
            return start + range.min() >= 0 && start + range.max() < symbol.extent();
        }
    }

    /** Predicates and address arithmetic shared by the ordered alias table. */
    record Comparison(Lane store, Lane read) {
        boolean sameSlot() { return store.slot().equals(read.slot()); }
        boolean numeric() { return store.base() != null && read.base() != null; }
        boolean sameObject() {
            return store.symbol() != null && read.symbol() != null
                    && store.symbol().object().equals(read.symbol().object());
        }
        boolean separateObjects() { return store.contained() && read.contained() && !sameObject(); }
        boolean directSlots() { return store.direct() && read.direct(); }
        boolean withinSlot() { return intersect(0); }
        boolean absolute() { return intersect(read.base() - store.base()); }
        boolean relative() { return intersect(read.symbol().displacement() - store.symbol().displacement()); }

        private boolean intersect(int baseDelta) {
            // The common index cancels, even across a page or the end of RAM.
            int delta = baseDelta + read.offset() - store.offset();
            if (Objects.equals(store.index(), read.index())) return (delta & 0xffff) == 0;
            // Each interval may wrap. Test whether either start is within the other's span.
            int distance = delta + read.range().min() - store.range().min();
            return (distance & 0xffff) <= store.range().span() || (-distance & 0xffff) <= read.range().span();
        }

        boolean mayOverlap() {
            for (var rule : ProducerRegistry.ALIAS_RULES)
                if (rule.applies().test(this)) return rule.overlaps().test(this);
            return true;
        }
    }

    private Lane lane(String slot, int offset, ValueSlot index, boolean direct) {
        IndexRange range = index instanceof ValueSlot.Binding b ? ranges.getOrDefault(b.name(), IndexRange.BYTE)
                : index == null ? IndexRange.ZERO : IndexRange.BYTE;
        return new Lane(slot, offset, index, range, direct, bases.get(slot), symbols.get(slot));
    }

    private Lane lane(WideOperand operand, int byteIndex) {
        int offset = operand.offset() + byteIndex;
        if (!operand.indexed()) return lane(operand.binding(), offset, null, true);
        if (operand.storage() != WideOperand.Storage.ABSOLUTE_INDEXED) return null;
        var access = (ValueSlot.IndexedLoad) operand.value();
        String slot = ((ValueSlot.Binding) access.ptr()).name();
        if (access.idx() instanceof ValueSlot.Const fixed) return lane(slot, offset + fixed.value(), null, false);
        return lane(slot, offset, access.idx(), false);
    }

    /** Every possible byte must lie in an ordinary compiler-owned allocation.
     * A literal address or an arbitrary pointer cannot establish this property. */
    public boolean ordinary(WideOperand operand) {
        if (symbols.isEmpty() || operand.independent()) return false;
        for (int i = 0; i < operand.width(); i++) {
            Lane access = lane(operand, i);
            if (access == null || access.base() != null || !access.contained()) return false;
        }
        return true;
    }

    /** A zero-page slot has both a concrete address and an allocation identity.
     * The address alone says nothing about volatile or memory-mapped storage. */
    private boolean allocatedZeroPage(String slot, int end) {
        Symbolic symbol = symbols.get(slot);
        Integer base = bases.get(slot);
        return symbol != null && symbol.separate() && symbol.displacement() == 0
                && end <= symbol.extent() && base != null && symbol.extent() <= 256 - base;
    }

    public boolean canReorderReads(WideOperand operand) {
        return operand.storage() == WideOperand.Storage.ZERO_PAGE
                ? allocatedZeroPage(operand.binding(), operand.offset() + operand.width())
                : ordinary(operand);
    }

    /** The last byte must still be addressable by incrementing an eight-bit index. */
    boolean indexFits(ValueSlot index, int end) {
        if (index instanceof ValueSlot.Const fixed) return fixed.value() >= 0 && fixed.value() <= 256 - end;
        if (!(index instanceof ValueSlot.Binding binding)) return false;
        IndexRange known = ranges.getOrDefault(binding.name(), IndexRange.BYTE);
        if (known.max() <= 256 - end) return true;
        IndexRange legal = scalarOffsets.get(binding.name());
        // A known out-of-range constant takes precedence over the signature.
        return legal != null && known.min() <= legal.max() && legal.max() <= 256 - end;
    }

    /** Re-reading a pointer requires an ordinary two-byte slot. Its target
     * remains unknown, even when the slot itself has a known numeric address. */
    boolean canStepY(String pointer, ValueSlot index, int end) {
        return indexFits(index, end) && allocatedZeroPage(pointer, 2);
    }

    /** Reordering stores also requires the address of every later load to remain valid. */
    boolean overlaps(WideOperand dst, int store, WideOperand src, int read) {
        if (read >= src.width() || src.independent()) return false;
        // A shared effective pointer is pinned once by WideAccess.
        if (dst.value().equals(src.value())) return dst.offset() + store == src.offset() + read;
        Lane output = lane(dst, store);
        Lane input = lane(src, read);
        if (input != null && overwritesIndex(output, input.index())
                || output != null && overwritesIndex(output, output.index())) return true;

        // A low byte can never replace a high byte of another whole word, or vice versa.
        // A live (zp),Y read still needs both bytes of the pointer itself.
        if (dst.width() == 2 && src.width() == 2 && dst.offset() == 0 && src.offset() == 0 && store != read) {
            if (src.storage() != WideOperand.Storage.ZP_POINTER) return false;
            var load = (ValueSlot.IndexedLoad) src.value();
            String pointer = ((ValueSlot.Binding) load.ptr()).name();
            boolean live = load.idx() instanceof ValueSlot.Const || canStepY(pointer, load.idx(), 2);
            return live && overwritesPointer(output, pointer);
        }
        return output == null || input == null || new Comparison(output, input).mayOverlap();
    }

    private boolean overwritesPointer(Lane store, String pointer) {
        return store == null || new Comparison(store, lane(pointer, 0, null, true)).mayOverlap()
                || new Comparison(store, lane(pointer, 1, null, true)).mayOverlap();
    }

    boolean overwritesPointer(String slot, int offset, String pointer) {
        return overwritesPointer(lane(slot, offset, null, true), pointer);
    }

    private boolean overwritesIndex(Lane store, ValueSlot index) {
        if (!(index instanceof ValueSlot.Binding binding) || WideAccess.reg(index) != null
                || BindingRules.isConstantBinding(binding.name())) return false;
        return store == null || new Comparison(store, lane(binding.name(), 0, null, true)).mayOverlap();
    }
}
