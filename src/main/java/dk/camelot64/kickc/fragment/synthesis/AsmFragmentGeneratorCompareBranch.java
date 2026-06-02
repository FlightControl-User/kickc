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
    EQ, NEQ, LT, GE, GT, LE;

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
}
