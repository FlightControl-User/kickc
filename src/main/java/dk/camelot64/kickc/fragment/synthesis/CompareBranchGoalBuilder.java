package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.model.TargetCpu;

/**
 * Builds compare/branch goals directly from signature structure.
 */
final class CompareBranchGoalBuilder {

    private final TargetCpu targetCpu;

    CompareBranchGoalBuilder(TargetCpu targetCpu) {
        this.targetCpu = targetCpu;
    }

    FragmentGoal buildByteCompareBranchGoal(
            boolean isSigned,
            String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        if (leftName == null) return null;
        return buildByteCompareBranchGoal(
                isSigned,
                new AsmFragmentSignatureExpr.Variable(leftName, null),
                cmpBranch,
                rightExpr);
    }

    FragmentGoal buildByteCompareBranchGoal(
            boolean isSigned,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        if (rightExpr == null || leftExpr == null || cmpBranch == null) return null;
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT) {
            return buildByteCompareBranchGoal(isSigned, rightExpr, AsmFragmentGeneratorCompareBranch.LT, leftExpr);
        }
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE) {
            return buildByteCompareBranchGoal(isSigned, rightExpr, AsmFragmentGeneratorCompareBranch.GE, leftExpr);
        }
        BranchCond goalBranchCond = goalBranchCond(isSigned, cmpBranch, rightExpr);
        if (goalBranchCond == null) return null;
        return FragmentGoal.byteCompareBranch(
                leftExpr,
                rightExpr,
                cmpBranch.name(),
                isSigned,
                goalBranchCond,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
    }

    private static BranchCond goalBranchCond(
            boolean isSigned,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        if (!isSigned && cmpBranch == AsmFragmentGeneratorCompareBranch.GE && isZeroExpr(rightExpr)) {
            return BranchCond.JUMP;
        }
        return switch (cmpBranch) {
            case EQ -> BranchCond.EQ;
            case NEQ -> BranchCond.NEQ;
            case LT -> isSigned ? BranchCond.MINUS : BranchCond.LT_U;
            case GE -> isSigned ? BranchCond.PLUS : BranchCond.GE_U;
            default -> null;
        };
    }

    private static boolean isZeroExpr(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Number number && "0".equals(number.getName());
    }
}

