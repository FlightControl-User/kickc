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
        AsmFragmentSignatureExpr condExpr = AsmFragmentSignatureExpr.unwrapPar(condJump.getCondition());
        if (condExpr == null) return null;
        if (!(condExpr instanceof AsmFragmentSignatureExpr.Binary binary)) {
            var goal = new FragmentGoalBuilder(targetCpu).buildTruthJumpGoal(condExpr);
            return goal == null ? null : AsmFragmentSolutionLowerer.solveToTemplate(condJump.getName(), goal, targetCpu);
        }

        OperatorBinary operator = binary.getOperator();
        AsmFragmentGeneratorCompareBranch cmpBranch = AsmFragmentGeneratorCompareBranch.fromOperator(operator);
        if (cmpBranch == null) return null;

        boolean isSigned = FragmentGoalBuilder.isSignedComparison(binary.getLeft(), binary.getRight());
        FragmentGoalBuilder builder = new FragmentGoalBuilder(targetCpu);

        // An unsupported wide comparison must never degrade to a low-byte comparison.
        boolean wide = FragmentGoalBuilder.isWideOperand(binary.getLeft()) || FragmentGoalBuilder.isWideOperand(binary.getRight());
        FragmentGoal goal = wide
                ? builder.buildMultiByteCompareJumpGoal(isSigned, binary.getLeft(), cmpBranch, binary.getRight())
                : builder.buildByteCompareJumpGoal(isSigned, binary.getLeft(), cmpBranch, binary.getRight());
        return goal == null ? null : AsmFragmentSolutionLowerer.solveToTemplate(condJump.getName(), goal, targetCpu);
    }

}

