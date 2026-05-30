package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;

/**
 * AST-first goal builder for conditional jumps.
 */
final class JumpGoalBuilder {

    private final CompareBranchGoalBuilder compareBranchGoalBuilder;

    JumpGoalBuilder(TargetCpu targetCpu) {
        this.compareBranchGoalBuilder = new CompareBranchGoalBuilder(targetCpu);
    }

    FragmentGoal buildByteCompareJumpGoal(
            boolean isSigned,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        return compareBranchGoalBuilder.buildByteCompareBranchGoal(isSigned, leftExpr, cmpBranch, rightExpr);
    }
}



