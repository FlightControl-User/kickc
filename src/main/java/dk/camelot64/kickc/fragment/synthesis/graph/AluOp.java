package dk.camelot64.kickc.fragment.synthesis.graph;

/**
 * ALU operations representable as {@link ValueSlot.Result} nodes in the fragment graph.
 *
 * <p>Maps directly to 6502 accumulator instructions:
 * {@link #PLUS} → {@code ADC}, {@link #MINUS} → {@code SBC},
 * {@link #AND} → {@code AND}, {@link #OR} → {@code ORA}, {@link #XOR} → {@code EOR}.
 */
public enum AluOp {
    PLUS,
    MINUS,
    AND,
    OR,
    XOR;

    /** Returns the carry state required before performing this operation, or {@code null} if none. */
    public CarryState requiredCarry() {
        switch (this) {
            case PLUS:  return CarryState.CLEAR;
            case MINUS: return CarryState.SET;
            default:    return null;
        }
    }

    /** Returns the carry-setup mnemonic for this operation, or {@code null} if none required. */
    public String carrySetupMnemonic() {
        switch (this) {
            case PLUS:  return "clc";
            case MINUS: return "sec";
            default:    return null;
        }
    }

    /** Returns the 6502 mnemonic for this ALU operation on the accumulator. */
    public String instruction() {
        switch (this) {
            case PLUS:  return "adc";
            case MINUS: return "sbc";
            case AND:   return "and";
            case OR:    return "ora";
            case XOR:   return "eor";
            default: throw new IllegalStateException("Unknown AluOp: " + this);
        }
    }
}
