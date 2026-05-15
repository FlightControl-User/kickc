package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu65CE02;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502;
import dk.camelot64.kickc.fragment.microop.CpuTargetWdc65c02;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;


/**
 * Tests for {@link FragmentAStarSolver} covering byte assignment / data movement and byte-ALU
 * fragment goals.
 */
public class TestFragmentAStarSolver {

    // ===========================================================================
    // Byte assignment / data movement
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

    @Test
    public void byteAssign_a_from_idxConstY_usesLdaAbsY() {
        FragmentSolution sol = solveAssignSpecial(FragmentEdgeProvider.bindIdxConstY("c1"), ResourceNode.A, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY("c1")));
    }

    @Test
    public void byteAssign_x_from_idxConstY_usesLdxAbsY() {
        FragmentSolution sol = solveAssignSpecial(FragmentEdgeProvider.bindIdxConstY("c1"), ResourceNode.X, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Load(RegisterId.X, new Addr.AbsIdxY("c1")));
    }

    @Test
    public void byteAssign_y_from_idxConstX_usesLdyAbsX() {
        FragmentSolution sol = solveAssignSpecial(FragmentEdgeProvider.bindIdxConstX("c1"), ResourceNode.Y, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX("c1")));
    }

    @Test
    public void byteAssign_a_from_derefZp_insertsLdy0ThenLdaIndirectY() {
        FragmentSolution sol = solveAssignSpecial(FragmentEdgeProvider.bindDerefZp("z1"), ResourceNode.A, null);
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.LoadImm(RegisterId.Y, "#0"),
                new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z1")));
    }

    @Test
    public void byteAssign_mem_from_derefMemY_loadsViaAThenStores() {
        FragmentSolution sol = solveAssignSpecial(FragmentEdgeProvider.bindDerefMemY("m1"), ResourceNode.M, "m2");
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.RawAsm("sty $fd"),
                new MicroOp.Load(RegisterId.Y, Addr.abs("m1")),
                new MicroOp.RawAsm("sty $fe"),
                new MicroOp.Load(RegisterId.Y, Addr.absOff("m1", 1)),
                new MicroOp.RawAsm("sty $ff"),
                new MicroOp.RawAsm("ldy $fd"),
                new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")),
                new MicroOp.Store(RegisterId.A, Addr.abs("m2")));
    }

    // ===========================================================================
    // Byte ALU synthesis (A ← A OP right)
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
    public void byteAlu_aaa_plus_const_insertsCLCandADCImm() {
        FragmentSolution sol = solveAlu(AluOp.PLUS, ResourceNode.A, null, ResourceNode.C, "c1");
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Clc(),
                new MicroOp.Adc(Addr.imm("#{c1}")));
    }

    @Test
    public void byteAlu_aaa_minus_const_insertsSECandSBCImm() {
        FragmentSolution sol = solveAlu(AluOp.MINUS, ResourceNode.A, null, ResourceNode.C, "c1");
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Sec(),
                new MicroOp.Sbc(Addr.imm("#{c1}")));
    }

    @Test
    public void byteAlu_aaa_plus_literal_insertsCLCandADCImm() {
        FragmentSolution sol = solveAlu(AluOp.PLUS, ResourceNode.A, null, ResourceNode.C, "1");
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Clc(),
                new MicroOp.Adc(Addr.imm("#1")));
    }

    @Test
    public void byteAlu_aaa_minus_literal_insertsSECandSBCImm() {
        FragmentSolution sol = solveAlu(AluOp.MINUS, ResourceNode.A, null, ResourceNode.C, "1");
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Sec(),
                new MicroOp.Sbc(Addr.imm("#1")));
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
    public void byteAlu_aaa_plus_x_usesScratchTemp() {
        FragmentSolution sol = solveAlu(AluOp.PLUS, ResourceNode.A, null, ResourceNode.X, null);
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.RawAsm("stx $ff"),
                new MicroOp.Clc(),
                new MicroOp.RawAsm("adc $ff"));
    }

    @Test
    public void byteAlu_aaa_minus_y_usesScratchTemp() {
        FragmentSolution sol = solveAlu(AluOp.MINUS, ResourceNode.A, null, ResourceNode.Y, null);
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.RawAsm("sty $ff"),
                new MicroOp.Sec(),
                new MicroOp.RawAsm("sbc $ff"));
    }

    @Test
    public void byteAlu_aaa_plus_idxConstX_insertsCLCandADCAbsX() {
        FragmentSolution sol = solveAluSpecial(AluOp.PLUS, FragmentEdgeProvider.bindIdxConstX("c1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Clc(),
                new MicroOp.Adc(new Addr.AbsIdxX("c1")));
    }

    @Test
    public void byteAlu_aaa_minus_idxConstY_insertsSECandSBCAbsY() {
        FragmentSolution sol = solveAluSpecial(AluOp.MINUS, FragmentEdgeProvider.bindIdxConstY("c1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Sec(),
                new MicroOp.Sbc(new Addr.AbsIdxY("c1")));
    }

    @Test
    public void byteAlu_aaa_and_idxZpY_insertsANDIndirectY() {
        FragmentSolution sol = solveAluSpecial(AluOp.AND, FragmentEdgeProvider.bindIdxZpY("z1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.And(new Addr.ZpIndY("z1")));
    }

    @Test
    public void byteAlu_aaa_or_idxZpX_usesScratchXtoYThenOraIndirectY() {
        FragmentSolution sol = solveAluSpecial(AluOp.OR, FragmentEdgeProvider.bindIdxZpX("z1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.RawAsm("stx $ff"),
                new MicroOp.RawAsm("ldy $ff"),
                new MicroOp.Ora(new Addr.ZpIndY("z1")));
    }

    @Test
    public void byteAlu_aaa_plus_derefZp_insertsLdy0ClcAndAdcIndirectY() {
        FragmentSolution sol = solveAluSpecial(AluOp.PLUS, FragmentEdgeProvider.bindDerefZp("z1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.LoadImm(RegisterId.Y, "#0"),
                new MicroOp.Clc(),
                new MicroOp.Adc(new Addr.ZpIndY("z1")));
    }

    @Test
    public void byteAlu_aaa_plus_derefMem_buildsScratchPtrThenClcThenAdc() {
        FragmentSolution sol = solveAluSpecial(AluOp.PLUS, FragmentEdgeProvider.bindDerefMem("m1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Load(RegisterId.Y, Addr.abs("m1")),
                new MicroOp.RawAsm("sty $fe"),
                new MicroOp.Load(RegisterId.Y, Addr.absOff("m1", 1)),
                new MicroOp.RawAsm("sty $ff"),
                new MicroOp.LoadImm(RegisterId.Y, "#0"),
                new MicroOp.Clc(),
                new MicroOp.Adc(new Addr.ZpIndYLit("$fe")));
    }

    @Test
    public void byteAlu_aaa_minus_derefMemY_preservesYThenSecThenSbc() {
        FragmentSolution sol = solveAluSpecial(AluOp.MINUS, FragmentEdgeProvider.bindDerefMemY("m1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.RawAsm("sty $fd"),
                new MicroOp.Load(RegisterId.Y, Addr.abs("m1")),
                new MicroOp.RawAsm("sty $fe"),
                new MicroOp.Load(RegisterId.Y, Addr.absOff("m1", 1)),
                new MicroOp.RawAsm("sty $ff"),
                new MicroOp.RawAsm("ldy $fd"),
                new MicroOp.Sec(),
                new MicroOp.Sbc(new Addr.ZpIndYLit("$fe")));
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
        assertOps(sol,
                new MicroOp.Load(RegisterId.A, Addr.abs("m1")),
                new MicroOp.Clc(),
                new MicroOp.Adc(Addr.abs("m2")),
                new MicroOp.Store(RegisterId.A, Addr.abs("m1")));
    }

    @Test
    public void byteAlu_mem_equals_mem_minus_mem_fullSequence() {
        // vbum1 = vbum1 - vbum2  →  LDA {m1}; SEC; SBC {m2}; STA {m1}
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAlu(
                ResourceNode.M, "m1",
                AluOp.MINUS,
                ResourceNode.M, "m1",
                ResourceNode.M, "m2",
                resources, Cpu6502Official.INSTANCE);
        FragmentSolution sol = new FragmentAStarSolver().solve(goal);
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Load(RegisterId.A, Addr.abs("m1")),
                new MicroOp.Sec(),
                new MicroOp.Sbc(Addr.abs("m2")),
                new MicroOp.Store(RegisterId.A, Addr.abs("m1")));
    }

    // ===========================================================================
    // Phase 5a: multi-byte assignment via the unified solver
    // ===========================================================================

    @Test
    public void multiByteAssign_wordToDword_sharesSingleZeroLoadOn6502() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.multiByteAssign(
                "m1", false, 4,
                "m2", false, false, 2,
                resources, Cpu6502Official.INSTANCE);
        FragmentSolution sol = new FragmentAStarSolver().solve(goal);
        assertNotNull(sol);
        String asm = CpuTargetMos6502.INSTANCE.lowerAll(sol.sequence()).toAsmBody();
        assertEquals(
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda #0\nsta {m1}+2\nsta {m1}+3",
                asm);
    }

    @Test
    public void multiByteAssign_wordToDword_usesStoreZeroOn65c02() {
        ResourceSet resources = ResourceSetFactory.from(dk.camelot64.cpufamily6502.cpus.Cpu65C02.INSTANCE);
        FragmentGoal goal = FragmentGoal.multiByteAssign(
                "m1", false, 4,
                "m2", false, false, 2,
                resources, dk.camelot64.cpufamily6502.cpus.Cpu65C02.INSTANCE);
        FragmentSolution sol = new FragmentAStarSolver().solve(goal);
        assertNotNull(sol);
        String asm = CpuTargetWdc65c02.INSTANCE.lowerAll(sol.sequence()).toAsmBody();
        assertEquals(
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nstz {m1}+2\nstz {m1}+3",
                asm);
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

    private static FragmentSolution solveAssignSpecial(String encodedBinding, ResourceNode dst, String dstBinding) {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAssign(ResourceNode.M, encodedBinding, dst, dstBinding,
                resources, Cpu6502Official.INSTANCE);
        return new FragmentAStarSolver().solve(goal);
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

    private static FragmentSolution solveAluSpecial(AluOp op, String encodedBinding) {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAlu(
                ResourceNode.A, null,
                op,
                ResourceNode.A, null,
                ResourceNode.M, encodedBinding,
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

    private static FragmentSolution solveShift(
            ResourceNode src, String srcBinding,
            ShiftOp shiftOp, int count,
            ResourceNode dst, String dstBinding) {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteShift(
                src, srcBinding, shiftOp, count, dst, dstBinding,
                resources, Cpu6502Official.INSTANCE);
        return new FragmentAStarSolver().solve(goal);
    }

    private static FragmentSolution solveIndexedLoad(
            ValueSlot goalValue, Map<String, Boolean> bindings,
            boolean yIsSource, boolean xIsSource) {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteIndexedLoad(
                goalValue, bindings, yIsSource, xIsSource,
                ResourceNode.A, null, resources, Cpu6502Official.INSTANCE);
        return new FragmentAStarSolver().solve(goal);
    }
}


