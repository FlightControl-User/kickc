package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests for P3 nesting gaps:
 * <ul>
 *   <li>Extended indirect indexed compare (all ops: EQ/NEQ/LT/GE, unsigned + signed)</li>
 *   <li>Nested deref compare (q-pointer staging to scratch)</li>
 * </ul>
 */
public class TestNestedDerefNesting {

    // --- Extended indirect indexed compare: unsigned LT/GE ---

    @Test
    public void indirectIndexedUnsignedLtSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pbuz1", null));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal, "Goal should build for unsigned LT indirect indexed");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Unsigned LT indirect indexed should solve");
    }

    @Test
    public void indirectIndexedUnsignedGeSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pbuz1", null));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.GE, right);
        assertNotNull(goal, "Goal should build for unsigned GE indirect indexed");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Unsigned GE indirect indexed should solve");
    }

    // --- Extended indirect indexed compare: signed LT/GE ---

    @Test
    public void indirectIndexedSignedLtSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pbsz1", null));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal, "Goal should build for signed LT indirect indexed");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed LT indirect indexed should solve");
    }

    @Test
    public void indirectIndexedSignedGeSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pbsz1", null));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.GE, right);
        assertNotNull(goal, "Goal should build for signed GE indirect indexed");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Signed GE indirect indexed should solve");
    }

    // --- Nested deref compare: q-pointer ---

    @Test
    public void nestedDerefCompareEqSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        // if(aval == **qptr) — left is accumulator, right is double-deref through q-pointer
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.DerefSimple(
                        new AsmFragmentSignatureExpr.Variable("qbuz1", null)));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertNotNull(goal, "Goal should build for nested deref compare EQ");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Nested deref compare EQ should solve");
    }

    @Test
    public void nestedDerefCompareNeqSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.DerefSimple(
                        new AsmFragmentSignatureExpr.Variable("qbuz1", null)));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.NEQ, right);
        assertNotNull(goal, "Goal should build for nested deref compare NEQ");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Nested deref compare NEQ should solve");
    }

    @Test
    public void nestedDerefCompareLtSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.DerefSimple(
                        new AsmFragmentSignatureExpr.Variable("qbuz1", null)));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal, "Goal should build for nested deref compare LT");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Nested deref compare LT should solve");
    }

    @Test
    public void nestedDerefCompareSignedLtSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbsaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.DerefSimple(
                        new AsmFragmentSignatureExpr.Variable("qbsz1", null)));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(true, left, AsmFragmentGeneratorCompareBranch.LT, right);
        assertNotNull(goal, "Goal should build for nested deref signed compare LT");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Nested deref signed compare LT should solve");
    }
}
