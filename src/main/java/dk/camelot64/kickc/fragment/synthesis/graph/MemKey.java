package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.ScratchSlot;

/**
 * Typed key for memory slots tracked inside {@link MachineState}.
 */
public sealed interface MemKey permits MemKey.Binding, MemKey.BindingOff, MemKey.Scratch, MemKey.ScratchOff {

    /**
     * Canonical string name for this key, used to correlate {@link ValueSlot.Binding} names
     * with MemKey identities (e.g. when checking producer-table demand).
     *
     * <ul>
     *   <li>{@link Binding}    → binding name, e.g. {@code "m1"}</li>
     *   <li>{@link BindingOff} → {@code "name+offset"}, e.g. {@code "m1+0"}, {@code "m1+1"}</li>
     *   <li>{@link Scratch}    → {@code "$s<index>"}</li>
     *   <li>{@link ScratchOff} → {@code "$s<index>+<offset>"}</li>
     * </ul>
     */
    String slotName();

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
}

