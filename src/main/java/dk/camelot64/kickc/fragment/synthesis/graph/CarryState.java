package dk.camelot64.kickc.fragment.synthesis.graph;

/**
 * Carry-flag state in a {@link MachineState}.
 */
public enum CarryState {
    /** Carry is known to be clear (after {@code CLC}). */
    CLEAR,
    /** Carry is known to be set (after {@code SEC}). */
    SET,
    /** Carry state is not constrained / unknown. */
    UNKNOWN;

    /**
     * Returns {@code true} if this state satisfies the given goal state.
     * {@link #UNKNOWN} as goal matches any current state.
     */
    public boolean matches(CarryState goal) {
        if (goal == UNKNOWN) return true;
        return this == goal;
    }
}
