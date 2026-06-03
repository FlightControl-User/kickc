package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;

/**
 * Goal-first conditional-jump generator.
 *
 * <p>Legacy direct MicroOps/template fallback routes were removed. Missing shapes must be regenerated as exact
 * {@link FragmentGoal} construction plus producer-table coverage.
 */
final class AsmFragmentConditionalJumpGenerator {

    private AsmFragmentConditionalJumpGenerator() {
    }

    static AsmFragmentTemplate generate(AsmFragmentSignature.ConditionalJump condJump, TargetCpu targetCpu) {
        if (condJump == null || targetCpu == null) return null;
        AsmFragmentSignatureExpr condExpr = condJump.getCondition();
        if (!(condExpr instanceof AsmFragmentSignatureExpr.Binary binary)) return null;

        OperatorBinary operator = binary.getOperator();
        AsmFragmentGeneratorCompareBranch cmpBranch = AsmFragmentGeneratorCompareBranch.fromOperator(operator);
        if (cmpBranch == null) return null;

        boolean isSigned = isSignedCompareOperand(binary.getLeft()) || isSignedWideOperand(binary.getLeft());
        FragmentGoalBuilder builder = new FragmentGoalBuilder(targetCpu);

        // Try multi-byte compare first if either operand is wide
        if (isWideCompareOperand(binary.getLeft()) || isWideCompareOperand(binary.getRight())) {
            FragmentGoal wideGoal = builder.buildMultiByteCompareJumpGoal(
                    isSigned,
                    binary.getLeft(),
                    cmpBranch,
                    binary.getRight());
            if (wideGoal != null) {
                AsmFragmentTemplate result = AsmFragmentSolutionLowerer.solveToTemplate(condJump.getName(), wideGoal, targetCpu);
                if (result != null) return result;
            }
        }

        // Fall back to byte compare
        FragmentGoal goal = builder.buildByteCompareJumpGoal(
                isSigned,
                binary.getLeft(),
                cmpBranch,
                binary.getRight());
        return goal == null ? null : AsmFragmentSolutionLowerer.solveToTemplate(condJump.getName(), goal, targetCpu);
    }

    private static boolean isSignedCompareOperand(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Variable var
                && var.getName() != null
                && var.getName().startsWith("vbs");
    }

    private static boolean isSignedWideOperand(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.Variable var)) return false;
        String name = var.getName();
        return name != null && name.length() >= 3
                && (name.startsWith("vws") || name.startsWith("vts") || name.startsWith("vds"));
    }

    private static boolean isWideCompareOperand(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.Variable var)) return false;
        String name = var.getName();
        if (name == null || name.length() < 3) return false;
        String tp = name.substring(1, 3);
        return "wu".equals(tp) || "ws".equals(tp)
                || "tu".equals(tp) || "ts".equals(tp)
                || "du".equals(tp) || "ds".equals(tp);
    }
}

