package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.microop.RegisterId;

/**
 * Typed key for memory slots tracked inside {@link MachineState}.
 */
public sealed interface MemKey permits MemKey.Binding, MemKey.BindingOff, MemKey.Scratch, MemKey.ScratchOff,
        MemKey.ScratchPtr, MemKey.ScratchPtrIndexed, MemKey.Indirect, MemKey.StackFrame {

    /**
     * Canonical string name for this key, used to correlate {@link ValueSlot.Binding} names
     * with MemKey identities (e.g. when checking producer-table demand).
     *
     * <ul>
     *   <li>{@link Binding}    → binding name, e.g. {@code "m1"}</li>
     *   <li>{@link BindingOff} → {@code "name+offset"}, e.g. {@code "m1+0"}, {@code "m1+1"}</li>
     *   <li>{@link Scratch}    → {@code "$s<index>"}</li>
     *   <li>{@link ScratchOff} → {@code "$s<index>+<offset>"}</li>
     *   <li>{@link ScratchPtr} → {@code "$p<index>"}</li>
     *   <li>{@link ScratchPtrIndexed} → {@code "$p<index>,<reg>"}</li>
     * </ul>
     */
    String slotName();

    /** A completed ABI transfer, including its effect on SP. */
    enum StackFrame implements MemKey {
        INSTANCE;
        @Override public String slotName() { return "stack"; }
    }

    /** A byte at a logical destination address, independent of temporary register allocation. */
    record Indirect(ValueSlot.IndexedLoad address, int offset) implements MemKey {
        @Override public String slotName() { return address + "+" + offset; }
    }

    record Binding(String name) implements MemKey {
        public Binding {
            if (name == null || name.isEmpty()) throw new IllegalArgumentException("binding name must not be empty");
        }

        @Override
        public String slotName() {
            return name;
        }
    }

    record BindingOff(String name, int offset) implements MemKey {
        public BindingOff {
            if (name == null || name.isEmpty()) throw new IllegalArgumentException("binding name must not be empty");
            if (offset < 0) throw new IllegalArgumentException("offset must be >= 0");
        }

        @Override
        public String slotName() {
            return name + "+" + offset;
        }
    }

    record Scratch(ScratchSlot slot) implements MemKey {
        public Scratch {
            if (slot == null) throw new IllegalArgumentException("scratch slot must not be null");
        }

        @Override
        public String slotName() {
            return "$s" + slot.index();
        }
    }

    record ScratchOff(ScratchSlot slot, int offset) implements MemKey {
        public ScratchOff {
            if (slot == null) throw new IllegalArgumentException("scratch slot must not be null");
            if (offset < 0) throw new IllegalArgumentException("offset must be >= 0");
        }

        @Override
        public String slotName() {
            return "$s" + slot.index() + "+" + offset;
        }
    }

    record ScratchPtr(ScratchSlot slot) implements MemKey {
        public ScratchPtr {
            if (slot == null) throw new IllegalArgumentException("scratch slot must not be null");
            if (slot.byteSize() < 2) throw new IllegalArgumentException("scratch pointer slot must reserve at least 2 bytes");
        }

        @Override
        public String slotName() {
            return "$p" + slot.index();
        }
    }

    record ScratchPtrIndexed(ScratchSlot slot, RegisterId indexReg) implements MemKey {
        public ScratchPtrIndexed {
            if (slot == null) throw new IllegalArgumentException("scratch slot must not be null");
            if (slot.byteSize() < 2) throw new IllegalArgumentException("scratch pointer slot must reserve at least 2 bytes");
            if (indexReg == null) throw new IllegalArgumentException("index register must not be null");
        }

        @Override
        public String slotName() {
            return "$p" + slot.index() + "," + indexReg.name().toLowerCase();
        }
    }
}

