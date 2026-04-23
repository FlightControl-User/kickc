package dk.camelot64.kickc.fragment.synthesis.graph;

/**
 * The semantic value held by a resource (register or memory slot) in a {@link MachineState}.
 *
 * <ul>
 *   <li>{@link Unknown} – don't-care / wildcard; matches any slot when used as a goal.</li>
 *   <li>{@link Binding} – slot holds the value of a named fragment binding (e.g. {@code "m1"}, {@code "c1"}).</li>
 *   <li>{@link Result} – slot holds the result of an ALU operation on two sub-values.</li>
 * </ul>
 */
public sealed interface ValueSlot permits ValueSlot.Unknown, ValueSlot.Binding, ValueSlot.Result {

    /** Singleton unknown / wildcard slot. */
    Unknown UNKNOWN = new Unknown();

    /**
     * Returns {@code true} if this slot satisfies the given goal slot.
     * An {@link Unknown} goal matches any current slot; otherwise requires {@link #equals}.
     */
    default boolean matches(ValueSlot goal) {
        if (goal instanceof Unknown) return true;
        return this.equals(goal);
    }

    // ------------------------------------------------------------------
    // Permits
    // ------------------------------------------------------------------

    /** Don't-care slot; when used as goal, matches anything. */
    record Unknown() implements ValueSlot {
        @Override
        public String toString() { return "?"; }
    }

    /**
     * Slot holds the value associated with a named fragment binding (e.g. the value read from
     * memory location {@code m1}, or the constant {@code c1}).
     */
    record Binding(String name) implements ValueSlot {
        public Binding {
            if (name == null || name.isEmpty()) throw new IllegalArgumentException("binding name must not be empty");
        }

        @Override
        public String toString() { return "Binding(" + name + ")"; }
    }

    /**
     * Slot holds the result of an ALU operation applied to two sub-slots.
     * Used to represent the goal value after e.g. {@code ADC} / {@code AND}.
     */
    record Result(AluOp op, ValueSlot left, ValueSlot right) implements ValueSlot {
        @Override
        public String toString() { return "Result(" + op + ", " + left + ", " + right + ")"; }
    }
}
