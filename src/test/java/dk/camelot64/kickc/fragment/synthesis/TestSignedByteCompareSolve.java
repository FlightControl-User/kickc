package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests for signed byte-level compare/branch goal solving.
 * Covers the gaps in emitSignedMemoryZeroCompare (EQ, NEQ, GE)
 * and the new emitSignedDirectMemoryCompare (memory-vs-nonzero-memory).
 */
public class TestSignedByteCompareSolve {

    @Test
    public void signedMemoryZeroLtSolves() {
        // Existing: signed LT against zero — should still work
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vbsc1", null);
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal, "Goal should build for signed memory LT zero");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed memory LT zero should solve");
    }

    @Test
    public void signedMemoryZeroGeSolves() {
        // New: signed GE against zero — uses bpl
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vbsc1", null);
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.GE, right);
        assertNotNull(goal, "Goal should build for signed memory GE zero");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed memory GE zero should solve");
    }

    @Test
    public void signedMemoryZeroEqSolves() {
        // New: signed EQ against zero — uses lda + beq
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vbsc1", null);
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(goal, "Goal should build for signed memory EQ zero");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed memory EQ zero should solve");
    }

    @Test
    public void signedMemoryZeroNeqSolves() {
        // New: signed NEQ against zero — uses lda + bne
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vbsc1", null);
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.NEQ, right);
        assertNotNull(goal, "Goal should build for signed memory NEQ zero");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed memory NEQ zero should solve");
    }

    @Test
    public void signedMemoryVsMemoryLtSolves() {
        // New: signed LT between two memory bindings (non-zero right)
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vbsz2", null);
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal, "Goal should build for signed memory LT memory");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed memory LT memory should solve");
    }

    @Test
    public void signedMemoryVsMemoryGeSolves() {
        // New: signed GE between two memory bindings (non-zero right)
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vbsz2", null);
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.GE, right);
        assertNotNull(goal, "Goal should build for signed memory GE memory");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed memory GE memory should solve");
    }

    @Test
    public void signedMemoryVsMemoryEqSolves() {
        // New: signed EQ between two memory bindings
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsz1", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.Variable("vbsz2", null);
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(goal, "Goal should build for signed memory EQ memory");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed memory EQ memory should solve");
    }
}
