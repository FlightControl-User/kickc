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

    PLUS("adc", "clc", true),
    MINUS("sbc", "sec", false),
    BAND("and", null, true),
    BOR("ora", null, true),
    BXOR("eor", null, true);

    /** The 6502 ALU mnemonic (e.g. "adc", "sbc", "and", "ora", "eor"). */
    private final String instruction;

    /** Carry/flag setup instruction before the ALU op, or null if none needed. */
    private final String carrySetup;

    /** Whether the operands can be swapped (commutative). */
    private final boolean commutative;

    AsmFragmentGeneratorAluOp(String instruction, String carrySetup, boolean commutative) {
        this.instruction = instruction;
        this.carrySetup = carrySetup;
        this.commutative = commutative;
    }

    public String getInstruction() { return instruction; }
    public String getCarrySetup() { return carrySetup; }
    public boolean isCommutative() { return commutative; }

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
        if (operator == Operators.BOOL_AND || operator == Operators.LOGIC_AND) return BAND;
        if (operator == Operators.BOOL_OR || operator == Operators.LOGIC_OR) return BOR;
        if (operator == Operators.BOOL_XOR) return BXOR;
        return null;
    }
}
