package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu65CE02;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link FragmentAStarSolver} covering byte-assign (Phase 1) and byte-ALU (Phase 2)
 * fragment goals.
 */
public class TestFragmentAStarSolver {

    // ===========================================================================
    // Phase 1: byte-assign  (data movement)
    // ===========================================================================

    @Test
    public void byteAssign_memToA_usesLoad() {
        FragmentSolution sol = solveAssign(ResourceNode.M, "m1", ResourceNode.A, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Load(RegisterId.A, Addr.abs("m1")));
    }

    @Test
    public void byteAssign_constToX_usesImmediateLoad() {
        FragmentSolution sol = solveAssign(ResourceNode.C, "c1", ResourceNode.X, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.LoadImm(RegisterId.X, "#{c1}"));
    }

    @Test
    public void byteAssign_memToMem_twoHops() {
        FragmentSolution sol = solveAssign(ResourceNode.M, "m2", ResourceNode.M, "m1");
        assertNotNull(sol);
        assertEquals(2, sol.sequence().getOps().size());
        assertInstanceOf(MicroOp.Load.class,  sol.sequence().getOps().get(0));
        assertInstanceOf(MicroOp.Store.class, sol.sequence().getOps().get(1));
    }

    @Test
    public void byteAssign_aToA_isNoOp() {
        FragmentSolution sol = solveAssign(ResourceNode.A, null, ResourceNode.A, null);
        assertNotNull(sol);
        assertEquals(0, sol.sequence().getOps().size(), "A→A should be empty (no-op)");
    }

    @Test
    public void byteAssign_aToX_usesTax() {
        FragmentSolution sol = solveAssign(ResourceNode.A, null, ResourceNode.X, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Transfer(RegisterId.A, RegisterId.X));
    }

    @Test
    public void byteAssign_yToX_unconstrained_viaA() {
        // Without clobber constraint A* picks cheaper Y→A→X (2 ops, 4 bytes)
        // over Y→$ff→X (2 raw ops, 4 bytes) — same bytes; tie-break by cycles/clobber
        FragmentSolution sol = solveAssignWithPolicy(ResourceNode.Y, null, ResourceNode.X, null,
                FragmentGraphPolicy.defaultPolicy());
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(2, ops.size(), "Y→X unconstrained should take 2-op path");
        assertEquals(new MicroOp.Transfer(RegisterId.Y, RegisterId.A), ops.get(0));
        assertEquals(new MicroOp.Transfer(RegisterId.A, RegisterId.X), ops.get(1));
    }

    @Test
    public void byteAssign_yToX_aProtected_usesScratch() {
        FragmentSolution sol = solveAssignWithPolicy(ResourceNode.Y, null, ResourceNode.X, null,
                FragmentGraphPolicy.withProtected(ResourceNode.A));
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(2, ops.size(), "Y→X with A-protected should use scratch (2 raw ops)");
        assertEquals(new MicroOp.RawAsm("sty $ff"), ops.get(0));
        assertEquals(new MicroOp.RawAsm("ldx $ff"), ops.get(1));
    }

    @Test
    public void byteAssign_xToY_unconstrained_viaA() {
        FragmentSolution sol = solveAssignWithPolicy(ResourceNode.X, null, ResourceNode.Y, null,
                FragmentGraphPolicy.defaultPolicy());
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(2, ops.size(), "X→Y unconstrained should take 2-op path");
        assertEquals(new MicroOp.Transfer(RegisterId.X, RegisterId.A), ops.get(0));
        assertEquals(new MicroOp.Transfer(RegisterId.A, RegisterId.Y), ops.get(1));
    }

    @Test
    public void byteAssign_xToY_aProtected_usesScratch() {
        FragmentSolution sol = solveAssignWithPolicy(ResourceNode.X, null, ResourceNode.Y, null,
                FragmentGraphPolicy.withProtected(ResourceNode.A));
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(2, ops.size(), "X→Y with A-protected should use scratch (2 raw ops)");
        assertEquals(new MicroOp.RawAsm("stx $ff"), ops.get(0));
        assertEquals(new MicroOp.RawAsm("ldy $ff"), ops.get(1));
    }

    @Test
    public void byteAssign_c65ce02_aToZ_usesTaz() {
        // 65CE02 has TAZ
        ResourceSet res = ResourceSetFactory.from(Cpu65CE02.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAssign(ResourceNode.A, null, ResourceNode.Z, null, res, Cpu65CE02.INSTANCE);
        FragmentSolution sol = new FragmentAStarSolver().solve(goal);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.RawAsm("taz"));
    }

    // ===========================================================================
    // Phase 2: byte ALU  (A ← A OP right)
    // ===========================================================================

    @Test
    public void byteAlu_aaa_plus_mem_insertsCLCandADC() {
        // vbuaa = vbuaa + vbum1  →  CLC; ADC {m1}
        FragmentSolution sol = solveAlu(AluOp.PLUS, ResourceNode.A, null, ResourceNode.M, "m1");
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(2, ops.size());
        assertEquals(new MicroOp.Clc(), ops.get(0));
        assertInstanceOf(MicroOp.Adc.class, ops.get(1));
    }

    @Test
    public void byteAlu_aaa_minus_mem_insertsSECandSBC() {
        // vbuaa = vbuaa - vbum1  →  SEC; SBC {m1}
        FragmentSolution sol = solveAlu(AluOp.MINUS, ResourceNode.A, null, ResourceNode.M, "m1");
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(2, ops.size());
        assertEquals(new MicroOp.Sec(), ops.get(0));
        assertInstanceOf(MicroOp.Sbc.class, ops.get(1));
    }

    @Test
    public void byteAlu_aaa_and_const_insertsANDImm() {
        // vbuaa = vbuaa & vbuc1  →  AND #{c1}  (no carry setup needed)
        FragmentSolution sol = solveAlu(AluOp.AND, ResourceNode.A, null, ResourceNode.C, "c1");
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(1, ops.size());
        assertInstanceOf(MicroOp.And.class, ops.get(0));
    }

    @Test
    public void byteAlu_aaa_or_mem_insertsORA() {
        FragmentSolution sol = solveAlu(AluOp.OR, ResourceNode.A, null, ResourceNode.M, "m1");
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(1, ops.size());
        assertInstanceOf(MicroOp.Ora.class, ops.get(0));
    }

    @Test
    public void byteAlu_aaa_xor_mem_insertsEOR() {
        FragmentSolution sol = solveAlu(AluOp.XOR, ResourceNode.A, null, ResourceNode.M, "m1");
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(1, ops.size());
        assertInstanceOf(MicroOp.Eor.class, ops.get(0));
    }

    @Test
    public void byteAlu_mem_equals_mem_plus_mem_fullSequence() {
        // vbum1 = vbum1 + vbum2  →  LDA {m1}; CLC; ADC {m2}; STA {m1}
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAlu(
                ResourceNode.M, "m1",
                AluOp.PLUS,
                ResourceNode.M, "m1",
                ResourceNode.M, "m2",
                resources, Cpu6502Official.INSTANCE);
        FragmentSolution sol = new FragmentAStarSolver().solve(goal);
        assertNotNull(sol);
        List<MicroOp> ops = sol.sequence().getOps();
        // Expected 4-op sequence
        assertEquals(4, ops.size(), "expected LDA, CLC, ADC, STA");
        boolean loadThenClc = ops.get(0) instanceof MicroOp.Load && ops.get(1).equals(new MicroOp.Clc());
        boolean clcThenLoad = ops.get(0).equals(new MicroOp.Clc()) && ops.get(1) instanceof MicroOp.Load;
        assertTrue(loadThenClc || clcThenLoad, "first two ops must be LDA/CLC in either order");
        assertInstanceOf(MicroOp.Adc.class, ops.get(2), "op2 should be ADC");
        assertInstanceOf(MicroOp.Store.class, ops.get(3), "op3 should be STA");
    }

    // ===========================================================================
    // Helpers
    // ===========================================================================

    private static FragmentSolution solveAssign(
            ResourceNode src, String srcBinding, ResourceNode dst, String dstBinding) {
        return solveAssignWithPolicy(src, srcBinding, dst, dstBinding, FragmentGraphPolicy.defaultPolicy());
    }

    private static FragmentSolution solveAssignWithPolicy(
            ResourceNode src, String srcBinding, ResourceNode dst, String dstBinding,
            FragmentGraphPolicy policy) {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAssign(src, srcBinding, dst, dstBinding,
                resources, Cpu6502Official.INSTANCE);
        return new FragmentAStarSolver(new FragmentEdgeProvider(), policy).solve(goal);
    }

    private static FragmentSolution solveAlu(
            AluOp op,
            ResourceNode leftNode, String leftBinding,
            ResourceNode rightNode, String rightBinding) {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAlu(
                ResourceNode.A, null,
                op,
                leftNode, leftBinding,
                rightNode, rightBinding,
                resources, Cpu6502Official.INSTANCE);
        return new FragmentAStarSolver().solve(goal);
    }

    private static void assertOps(FragmentSolution sol, MicroOp... expected) {
        List<MicroOp> ops = sol.sequence().getOps();
        assertEquals(expected.length, ops.size(),
                "op count mismatch; actual: " + ops);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], ops.get(i), "op[" + i + "] mismatch");
        }
    }
}


