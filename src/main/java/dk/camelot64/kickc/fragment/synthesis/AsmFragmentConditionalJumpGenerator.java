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

        boolean isSigned = isSignedCompareOperand(binary.getLeft());
        FragmentGoal goal = new FragmentGoalBuilder(targetCpu).buildByteCompareJumpGoal(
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
}

