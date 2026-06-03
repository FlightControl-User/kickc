package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class TestCompareBranchSolve {

    @Test
    public void indirectIndexedCompareGoalSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(dk.camelot64.kickc.model.TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pbuz1", null));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(FragmentAStarSolver.solveGoal(goal));
    }
}

