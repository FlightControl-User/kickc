package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests for the CopiedMemory macro-edge (memcpy loop).
 */
public class TestCopiedMemorySolve {

    @Test
    public void memcpyGoalBuilds() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        // *dst = memcpy(*src, count)
        AsmFragmentSignatureExpr dst = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pptz1", null));
        AsmFragmentSignatureExpr src = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pptz2", null));
        AsmFragmentSignatureExpr size = new AsmFragmentSignatureExpr.Variable("vbuz3", null);
        AsmFragmentSignatureExpr.Memcpy memcpy = new AsmFragmentSignatureExpr.Memcpy(src, size);
        FragmentGoal goal = builder.buildMemcpyGoal(dst, memcpy);
        assertNotNull(goal, "Memcpy goal should build");
    }

    @Test
    public void memcpyGoalSolves() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        // *dst = memcpy(*src, count)
        AsmFragmentSignatureExpr dst = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pptz1", null));
        AsmFragmentSignatureExpr src = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pptz2", null));
        AsmFragmentSignatureExpr size = new AsmFragmentSignatureExpr.Variable("vbuz3", null);
        AsmFragmentSignatureExpr.Memcpy memcpy = new AsmFragmentSignatureExpr.Memcpy(src, size);
        FragmentGoal goal = builder.buildMemcpyGoal(dst, memcpy);
        assertNotNull(goal, "Memcpy goal should build");
        assertNotNull(FragmentAStarSolver.solveGoal(goal), "Memcpy goal should solve via CopiedMemory macro-edge");
    }
}
