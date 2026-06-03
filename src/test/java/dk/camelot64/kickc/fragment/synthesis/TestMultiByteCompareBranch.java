package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for multi-byte compare/branch goal construction and solving.
 */
public class TestMultiByteCompareBranch {

    private final FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);

    @Test
    public void wordUnsignedEqGoalBuilds() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwuz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwuz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(goal, "Word unsigned EQ goal should be constructed");
        assertNotNull(goal.goalSpec(), "Goal spec should be present");
        assert goal.kind() == FragmentGoal.Kind.MULTI_BYTE_COMPARE_BRANCH;
    }

    @Test
    public void wordUnsignedEqGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwuz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwuz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word unsigned EQ goal should solve");
    }

    @Test
    public void wordUnsignedNeqGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwuz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwuz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.NEQ, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word unsigned NEQ goal should solve");
    }

    @Test
    public void wordUnsignedLtGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwuz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwuz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word unsigned LT goal should solve");
    }

    @Test
    public void wordUnsignedGeGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwuz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwuz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.GE, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word unsigned GE goal should solve");
    }

    @Test
    public void wordUnsignedGtNormalizesToLt() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwuz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwuz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.GT, right);
        assertNotNull(goal, "GT should normalize to LT with swapped operands");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word unsigned GT goal should solve");
    }

    @Test
    public void wordUnsignedLeNormalizesToGe() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwuz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwuz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.LE, right);
        assertNotNull(goal, "LE should normalize to GE with swapped operands");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word unsigned LE goal should solve");
    }

    @Test
    public void wordSignedLtGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwsz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word signed LT goal should solve");
    }

    @Test
    public void wordSignedGeGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwsz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.GE, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word signed GE goal should solve");
    }

    @Test
    public void wordSignedEqGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwsz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word signed EQ goal should solve (same as unsigned)");
    }

    @Test
    public void dwordUnsignedLtGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vduz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vduz2", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "DWord unsigned LT goal should solve");
    }

    @Test
    public void wordVsConstantEqGoalSolves() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vwuz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vwuc1", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(goal);
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Word vs constant EQ goal should solve");
    }

    @Test
    public void byteOperandsReturnNull() {
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vbuz1", null);
        FragmentGoal goal = builder.buildMultiByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNull(goal, "Byte operands should not produce a multi-byte compare goal");
    }
}
