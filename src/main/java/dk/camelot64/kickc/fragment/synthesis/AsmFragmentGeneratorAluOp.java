package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.Operators;

/**
 * Enum modelling ALU operations for the MOS 6502 CPU.
 * Each entry maps an IR binary operator to a 6502 instruction,
 * carry setup, and commutativity.
 * <p>
 * See [FRAG-TABLE-DESIGN] Table 2: ALU Operations.
 */
public enum AsmFragmentGeneratorAluOp {

    PLUS("_plus_", "adc", "clc", true),
    MINUS("_minus_", "sbc", "sec", false),
    BAND("_band_", "and", null, true),
    BOR("_bor_", "ora", null, true),
    BXOR("_bxor_", "eor", null, true);

    /** The IR operation token as it appears in signatures (e.g. "_plus_"). */
    private final String irOp;

    /** The 6502 ALU mnemonic (e.g. "adc", "sbc", "and", "ora", "eor"). */
    private final String instruction;

    /** Carry/flag setup instruction before the ALU op, or null if none needed. */
    private final String carrySetup;

    /** Whether the operands can be swapped (commutative). */
    private final boolean commutative;

    AsmFragmentGeneratorAluOp(String irOp, String instruction, String carrySetup, boolean commutative) {
        this.irOp = irOp;
        this.instruction = instruction;
        this.carrySetup = carrySetup;
        this.commutative = commutative;
    }

    public String getIrOp() { return irOp; }
    public String getInstruction() { return instruction; }
    public String getCarrySetup() { return carrySetup; }
    public boolean isCommutative() { return commutative; }

    /**
     * Check if this ALU operation uses a carry chain for multi-byte operations.
     * <p>
     * Operations with carry setup (PLUS → clc, MINUS → sec) propagate carry through
     * subsequent bytes automatically via adc/sbc. Bitwise operations (AND, OR, XOR)
     * do not use carry and can be applied independently to each byte.
     * <p>
     * See [FRAG-MULTIBYTE-TABLES] Table D in fragment.md.
     *
     * @return true if this operation uses carry chain (has non-null carrySetup)
     */
    public boolean usesCarryChain() { return carrySetup != null; }

    /**
     * Look up an ALU op from the IR operator token string (e.g. "_plus_").
     *
     * @param irOp The IR operation token
     * @return The matching ALU op, or null if not an ALU operation
     */
    public static AsmFragmentGeneratorAluOp fromIrOp(String irOp) {
        for (AsmFragmentGeneratorAluOp op : values()) {
            if (op.irOp.equals(irOp)) return op;
        }
        return null;
    }

    /**
     * Look up an ALU op from an OperatorBinary instance.
     *
     * @param operator The binary operator
     * @return The matching ALU op, or null if not an ALU operation
     */
    public static AsmFragmentGeneratorAluOp fromOperator(OperatorBinary operator) {
        if (operator == null) return null;
        if (operator == Operators.PLUS) return PLUS;
        if (operator == Operators.MINUS) return MINUS;
        if (operator == Operators.BOOL_AND) return BAND;
        if (operator == Operators.BOOL_OR) return BOR;
        if (operator == Operators.BOOL_XOR) return BXOR;
        return null;
    }

    /**
     * Format the ALU instruction with the appropriate addressing mode for the given operand.
     * Does NOT include carry setup — the caller must prepend it.
     * For register operands (X/Y), emits the temp store + ALU instruction.
     *
     * @param srcLoc     The source operand location
     * @param srcBinding The source binding placeholder (e.g. "z1", "m1", "c1")
     * @return The ALU instruction string (e.g. "adc #{c1}", "and {m1}"), or null if unsupported
     */
    public String formatInstruction(AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        switch (srcLoc) {
            case CONSTANT:
                return instruction + " #{" + srcBinding + "}";
            case ZEROPAGE:
            case MEMORY:
                return instruction + " {" + srcBinding + "}";
            case REG_X:
                return instruction + " $ff";
            case REG_Y:
                return instruction + " $ff";
            case IDX_CONST_X:
                return instruction + " {" + srcBinding + "},x";
            case IDX_CONST_Y:
                return instruction + " {" + srcBinding + "},y";
            case IDX_ZP_X:
                // X was already stored to $ff by getRegTempStore(); load into Y then use (zp),y
                return "ldy $ff\n" + instruction + " ({" + srcBinding + "}),y";
            case IDX_ZP_Y:
                return instruction + " ({" + srcBinding + "}),y";
            case DEREF_ZP:
                return "ldy #0\n" + instruction + " ({" + srcBinding + "}),y";
            default:
                return null;
        }
    }

    /**
     * Get the register temp-store prefix needed before the ALU instruction.
     * Returns "stx $ff" for REG_X, "sty $ff" for REG_Y, or null otherwise.
     */
    public static String getRegTempStore(AsmFragmentGeneratorLocation srcLoc) {
        switch (srcLoc) {
            case REG_X:
            case IDX_ZP_X: return "stx $ff";
            case REG_Y: return "sty $ff";
            default: return null;
        }
    }
}


