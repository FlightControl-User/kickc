package dk.camelot64.kickc.fragment.synthesis.graph;

/**
 * Shift and rotate operations representable as {@link ValueSlot.Shifted} nodes in the
 * fragment graph.
 *
 * <p>Maps directly to 6502 accumulator / memory instructions:
 * {@link #ASL} → {@code ASL}, {@link #LSR} → {@code LSR},
 * {@link #ROL} → {@code ROL}, {@link #ROR} → {@code ROR}.
 */
public enum ShiftOp {
    ASL,
    LSR,
    ROL,
    ROR;

    /** Returns the 6502 mnemonic for this shift/rotate operation. */
    public String instruction() {
        switch (this) {
            case ASL: return "asl";
            case LSR: return "lsr";
            case ROL: return "rol";
            case ROR: return "ror";
            default: throw new IllegalStateException("Unknown ShiftOp: " + this);
        }
    }

    /**
     * Returns {@code true} if this operation threads the carry flag
     * (ROL / ROR read carry-in and write carry-out; ASL / LSR only write carry-out).
     */
    public boolean usesCarryIn() {
        return this == ROL || this == ROR;
    }
}

