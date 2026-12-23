package kickc.fragment.synthesis;

import kickc.fragment.signature.AsmFragmentSignatureExpr;
import kickc.fragment.synthesis.graph.FragmentAStarSolver;
import kickc.fragment.synthesis.graph.FragmentGoal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class TestCompareBranchSolve {

    @Test
    public void indirectIndexedCompareGoalSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(kickc.model.TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pbuz1", null));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(FragmentAStarSolver.solveGoal(goal));
    }
}

