package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.RegisterId;

/** A typed value before promotion, including the first byte of a projection. */
public record WideOperand(ValueSlot value, int width, boolean signed, int offset, Storage storage) {
    public enum Storage {
        IMMEDIATE, ZERO_PAGE, MEMORY, REGISTER, ABSOLUTE_INDEXED, ZP_POINTER, MEMORY_POINTER, NESTED
    }

    public WideOperand {
        if (width < 1 || width > 4 || offset < 0 || offset + width > 4
                || !(value instanceof ValueSlot.Binding || value instanceof ValueSlot.IndexedLoad)
                || storage == null || storage == Storage.REGISTER && width != 1)
            throw new IllegalArgumentException("Invalid wide operand");
    }

    public WideOperand(ValueSlot value, int width, boolean signed, int offset) {
        this(value, width, signed, offset, classify(value));
    }

    private static Storage classify(ValueSlot value) {
        if (value instanceof ValueSlot.IndexedLoad load) {
            if (!(load.ptr() instanceof ValueSlot.Binding base)) return Storage.NESTED;
            return ProducerRegistry.WIDE_POINTERS.get(base.name().charAt(0));
        }
        if (!(value instanceof ValueSlot.Binding b)) return null;
        if (ProducerRegistry.INPUT_REGISTERS.containsKey(b.name())) return Storage.REGISTER;
        if (BindingRules.isConstantBinding(b.name())) return Storage.IMMEDIATE;
        return b.name().startsWith("z") ? Storage.ZERO_PAGE : Storage.MEMORY;
    }

    public static WideOperand binding(String name, int width, boolean signed) {
        return new WideOperand(new ValueSlot.Binding(name), width, signed, 0);
    }

    static WideOperand named(String name, boolean zp, boolean immediate, int width, boolean signed) {
        Storage storage = immediate ? Storage.IMMEDIATE : zp ? Storage.ZERO_PAGE : Storage.MEMORY;
        return new WideOperand(new ValueSlot.Binding(name), width, signed, 0, storage);
    }

    public String binding() { return value instanceof ValueSlot.Binding b ? b.name() : null; }
    public boolean zp() { return storage == Storage.ZERO_PAGE; }
    /** Immediate bytes and captured register inputs cannot alias a destination write. */
    boolean independent() { return storage == Storage.IMMEDIATE || storage == Storage.REGISTER; }
    /** Byte order and address determine overlap, independent of arithmetic promotion. */
    boolean sameStart(WideOperand other) {
        return storage == other.storage && value.equals(other.value) && offset == other.offset;
    }
    boolean indexed() { return value instanceof ValueSlot.IndexedLoad; }
    RegisterId register() {
        return storage == Storage.REGISTER ? ProducerRegistry.INPUT_REGISTERS.get(binding()) : null;
    }
}
