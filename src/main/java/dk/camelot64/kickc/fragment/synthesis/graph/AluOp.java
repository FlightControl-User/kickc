package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;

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

    /**
     * Returns the carry state that must be established immediately before performing this operation,
     * or {@code null} for ALU operations that have no carry-setup step.
     */
    public CarryState requiredCarry() {
        switch (this) {
            case PLUS:  return CarryState.CLEAR;
            case MINUS: return CarryState.SET;
            default:    return null;
        }
    }

    /**
     * Returns the canonical carry-setup mnemonic for this operation, or {@code null} if none required.
     * In graph/A*-solved byte ALU fragments this setup is fused into the consuming ALU edge so it
     * cannot float earlier than unrelated load or pointer/index preamble work.
     */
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

    /** Returns the {@link MicroOp} for this ALU operation applied to the given addressing mode. */
    public MicroOp toMicroOp(Addr addr) {
        return switch (this) {
            case PLUS  -> new MicroOp.Adc(addr);
            case MINUS -> new MicroOp.Sbc(addr);
            case AND   -> new MicroOp.And(addr);
            case OR    -> new MicroOp.Ora(addr);
            case XOR   -> new MicroOp.Eor(addr);
        };
    }
}
