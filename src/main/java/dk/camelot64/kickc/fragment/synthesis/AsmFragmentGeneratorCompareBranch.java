package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.Operators;

/**
 * Enum modelling comparison/branch operations for the MOS 6502 CPU.
 * Each entry maps an IR comparison operator to the branch instruction(s)
 * needed for unsigned and signed byte comparisons.
 * <p>
 * See [FRAG-TABLE-DESIGN] Table 4: Compare/Branch Operations.
 */
public enum AsmFragmentGeneratorCompareBranch {

    /**
     * Equal: cmp; beq
     */
    EQ("_eq_", "beq {la1}", "beq {la1}", false),

    /**
     * Not equal: cmp; bne
     */
    NEQ("_neq_", "bne {la1}", "bne {la1}", false),

    /**
     * Less than (unsigned): cmp; bcc
     */
    LT("_lt_", "bcc {la1}", null, false),

    /**
     * Greater than or equal (unsigned): cmp; bcs
     */
    GE("_ge_", "bcs {la1}", null, false),

    /**
     * Greater than (unsigned): cmp; beq !+; bcs; !:
     */
    GT("_gt_", "beq !+\nbcs {la1}\n!:", null, true),

    /**
     * Less than or equal (unsigned): cmp; bcc + beq
     */
    LE("_le_", "bcc {la1}\nbeq {la1}", null, true);

    /** The IR operation token as it appears in signatures (e.g. "_eq_"). */
    private final String irOp;

    /** The unsigned branch instruction(s) after a CMP. */
    private final String unsignedBranch;

    /** The signed branch instruction(s) for zero test, or null if not directly applicable. */
    private final String signedZeroBranch;

    /** Whether this is a multi-instruction branch (gt, le). */
    private final boolean isComplex;

    AsmFragmentGeneratorCompareBranch(String irOp, String unsignedBranch, String signedZeroBranch, boolean isComplex) {
        this.irOp = irOp;
        this.unsignedBranch = unsignedBranch;
        this.signedZeroBranch = signedZeroBranch;
        this.isComplex = isComplex;
    }

    public String getIrOp() { return irOp; }
    public String getUnsignedBranch() { return unsignedBranch; }
    public boolean isComplex() { return isComplex; }

    /**
     * Look up a comparison from an OperatorBinary instance.
     *
     * @param operator The binary operator
     * @return The matching comparison, or null if not a comparison operator
     */
    public static AsmFragmentGeneratorCompareBranch fromOperator(OperatorBinary operator) {
        if (operator == null) return null;
        if (operator == Operators.EQ) return EQ;
        if (operator == Operators.NEQ) return NEQ;
        if (operator == Operators.LT) return LT;
        if (operator == Operators.GE) return GE;
        if (operator == Operators.GT) return GT;
        if (operator == Operators.LE) return LE;
        return null;
    }

    /**
     * Generate the unsigned branch sequence for a comparison of value in A/X/Y.
     * <p>
     * For simple branches (eq, neq, lt, ge): just one branch instruction.
     * For complex branches (gt, le): multi-instruction sequences.
     *
     * @return The branch instruction(s) with {la1} placeholder
     */
    public String getUnsignedBranchSequence() {
        return unsignedBranch;
    }

    /**
     * Generate the signed comparison sequence for A vs zero.
     * <p>
     * Signed zero comparisons use BMI/BPL directly after CMP #0.
     *
     * @return The branch instructions, or null if not a simple signed-zero pattern
     */
    public String getSignedZeroBranchSequence() {
        switch (this) {
            case EQ: return "beq {la1}";
            case NEQ: return "bne {la1}";
            case LT: return "bmi {la1}";     // N=1 means negative
            case GE: return "bpl {la1}";     // N=0 means positive or zero
            case GT: return "beq !+\nbpl {la1}\n!:"; // not zero AND positive
            case LE: return "bmi {la1}";     // CMP #1; BMI covers <=0 (value 0 or negative)
            default: return null;
        }
    }

    /**
     * Get the special CMP operand for signed LE zero test.
     * LE 0 is implemented as CMP #1; BMI (since 0 < 1 sets carry=0 and for signed, checking < 1 is same as <= 0).
     *
     * @return true if this comparison needs CMP #1 instead of CMP #0 for the zero test
     */
    public boolean needsCmpOneForSignedZero() {
        return this == LE;
    }

    /**
     * Generate the signed comparison body for signed byte A vs non-zero operand.
     * Uses: SEC; SBC operand; BVC !+; EOR #$80; !:; branch
     *
     * @param cmpBranch The branch to use after the signed overflow correction
     * @return "bpl {la1}" for GE/GT, "bmi {la1}" for LT/LE
     */
    public String getSignedNonZeroBranch() {
        switch (this) {
            case GE: return "bpl {la1}";
            case LT: return "bmi {la1}";
            case GT: return "bpl {la1}"; // with extra beq skip
            case LE: return "bmi {la1}"; // with extra beq
            default: return null; // EQ/NEQ use unsigned path
        }
    }

    /**
     * Whether this signed comparison needs an equality pre-check.
     * GT needs: beq !e+; (signed compare); bpl; !e:
     * LE needs: beq {la1}; (signed compare); bmi; {la1}
     */
    public boolean signedNeedsEqualityCheck() {
        return this == GT || this == LE;
    }
}

