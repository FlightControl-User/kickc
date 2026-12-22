package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu65CE02;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502;
import dk.camelot64.kickc.fragment.microop.CpuTargetWdc65c02;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


/**
 * Tests for {@link FragmentAStarSolver} covering byte assignment / data movement and byte-ALU
 * fragment goals.
 */
public class TestFragmentAStarSolver {

    private static final ScratchSlot SCRATCH_TEMP_0 = new ScratchSlot(0, 1);
    private static final ScratchSlot SCRATCH_SAVED_Y = new ScratchSlot(1, 1);
    private static final ScratchSlot SCRATCH_PTR_0 = new ScratchSlot(2, 2);

    // ===========================================================================
    // Byte assignment / data movement
    // ===========================================================================

    @Test
    void expansionLimitCountsWorkAndStillAcceptsAQueuedGoal() {
        FragmentAStarSolver.resetThreadDiagnostics();
        FragmentAStarSolver.withExpansionLimit(0, () -> {
            assertNotNull(solveAssign(ResourceNode.A, null, ResourceNode.A, null));
            assertFalse(FragmentAStarSolver.lastStats().budgetExhausted());
        });
        FragmentAStarSolver.withExpansionLimit(1, () -> {
            assertNull(solveAssign(ResourceNode.M, "m2", ResourceNode.M, "m1"));
            var stopped = FragmentAStarSolver.lastStats();
            assertTrue(stopped.budgetExhausted());
            assertEquals(1, stopped.expanded());
            assertTrue(stopped.openRemaining() > 0);

            assertNotNull(solveAssign(ResourceNode.M, "m1", ResourceNode.A, null));
            assertEquals(1, FragmentAStarSolver.lastStats().expanded());
            assertFalse(FragmentAStarSolver.lastStats().budgetExhausted());
            assertTrue(FragmentAStarSolver.generationStats().budgetExhausted());
        });
        FragmentAStarSolver.resetThreadDiagnostics();
    }

    @Test
    void emptyFrontierIsNotBudgetExhaustion() {
        var policy = FragmentGraphPolicy.withProtected(ResourceNode.A, ResourceNode.X, ResourceNode.Y);
        assertNull(solveAssignWithPolicy(ResourceNode.M, "m1", ResourceNode.A, null, policy));
        assertEquals(0, FragmentAStarSolver.lastStats().openRemaining());
        assertFalse(FragmentAStarSolver.lastStats().budgetExhausted());
    }

    @Test
    public void stateUpdatesShareUnchangedValuesAndPreserveSnapshots() {
        MachineState empty = MachineState.empty();
        var first = new MemKey.Binding("m2");
        var second = new MemKey.Binding("m1");
        var value = new ValueSlot.Const(3);
        var state = empty.withMem(first, value).withMem(second, value);
        int originalHash = state.hashCode();
        var changed = state.withRegister(ResourceNode.A, value).withCarry(CarryState.SET);
        assertSame(state, state.withMem(first, new ValueSlot.Const(3)));
        assertSame(changed, changed.withRegister(ResourceNode.A, value).withCarry(CarryState.SET));
        assertSame(state.memKeys(), changed.memKeys());
        assertThrows(UnsupportedOperationException.class, () -> changed.memKeys().remove(first));
        assertEquals(List.of(first, second), changed.memKeys().stream().filter(MemKey.Binding.class::isInstance).toList());
        assertEquals(ValueSlot.UNKNOWN, state.get(ResourceNode.A));
        assertEquals(CarryState.UNKNOWN, state.carry());
        assertEquals(originalHash, state.hashCode());
        var restored = changed.withCarry(CarryState.UNKNOWN).withRegister(ResourceNode.A, ValueSlot.UNKNOWN)
                .withMem(first, ValueSlot.UNKNOWN).withMem(second, ValueSlot.UNKNOWN);
        assertEquals(empty, restored);
        assertEquals(empty.hashCode(), restored.hashCode());
    }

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
        assertEquals(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(SCRATCH_TEMP_0)), ops.get(0));
        assertEquals(new MicroOp.Load(RegisterId.X, new Addr.ZpScratch(SCRATCH_TEMP_0)), ops.get(1));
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
        assertEquals(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(SCRATCH_TEMP_0)), ops.get(0));
        assertEquals(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(SCRATCH_TEMP_0)), ops.get(1));
    }

    @Test
    public void byteAssign_c65ce02_aToZ_usesTaz() {
        // 65CE02 has TAZ
        ResourceSet res = ResourceSetFactory.from(Cpu65CE02.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAssign(ResourceNode.A, null, ResourceNode.Z, null, res, Cpu65CE02.INSTANCE);
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(ResourceNode.X));
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Transfer(RegisterId.A, RegisterId.Z));
    }

    @Test
    public void byteAssign_a_from_idxConstY_usesLdaAbsY() {
        FragmentSolution sol = solveAssignValueSpecial(indexedConstY("c1"), ResourceNode.A, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY("c1")));
    }

    @Test
    public void byteAssign_x_from_idxConstY_usesLdxAbsY() {
        FragmentSolution sol = solveAssignValueSpecial(indexedConstY("c1"), ResourceNode.X, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Load(RegisterId.X, new Addr.AbsIdxY("c1")));
    }

    @Test
    public void byteAssign_y_from_idxConstX_usesLdyAbsX() {
        FragmentSolution sol = solveAssignValueSpecial(indexedConstX("c1"), ResourceNode.Y, null);
        assertNotNull(sol);
        assertOps(sol, new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX("c1")));
    }

    @Test
    public void byteAssign_a_from_derefZp_insertsLdy0ThenLdaIndirectY() {
        FragmentSolution sol = solveAssignValueSpecial(derefZp("z1"), ResourceNode.A, null);
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.LoadImm(RegisterId.Y, "#0"),
                new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z1")));
    }

    @Test
    public void byteAssign_mem_from_derefMemY_loadsViaAThenStores() {
        FragmentSolution sol = solveAssignValueSpecial(derefMemY("m1"), ResourceNode.M, "m2");
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Load(RegisterId.A, Addr.abs("m1")),
                new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(SCRATCH_PTR_0)),
                new MicroOp.Load(RegisterId.A, Addr.absOff("m1", 1)),
                new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(SCRATCH_PTR_0, 1)),
                new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(SCRATCH_PTR_0, RegisterId.Y)),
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
    public void byteAlu_signatureShape_vbuaa_eq_vbuxx_plus_1_isSolverBounded() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.PLUS,
                new ValueSlot.Binding("xval"),
                new ValueSlot.Const(1),
                resources,
                Cpu6502Official.INSTANCE);

        MachineState start = goal.startState();
        List<FragmentEdge> edges = new FragmentEdgeProvider().outgoing(start, goal, new ScratchAllocator());
        FragmentEdge inxEdge = null;
        FragmentEdge txaEdge = null;
        for (FragmentEdge edge : edges) {
            if (edge.canTake(start)
                    && edge.ops().equals(List.of(new MicroOp.IncReg(RegisterId.X)))) {
                inxEdge = edge;
            }
            if (edge.canTake(start)
                    && edge.ops().equals(List.of(new MicroOp.Transfer(RegisterId.X, RegisterId.A)))) {
                txaEdge = edge;
            }
        }
        assertNotNull(inxEdge, "Expected primitive INX edge to be emitted for vbuaa=vbuxx_plus_1");
        assertNotNull(txaEdge, "Expected primitive TXA edge to be emitted for vbuaa=vbuxx_plus_1");

        FragmentAStarSolver.resetThreadDiagnostics();
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal);
        FragmentAStarSolver.SolveStats stats = FragmentAStarSolver.lastStats();

        assertNotNull(sol);
        assertNotNull(stats, "Expected solve stats for vbuaa=vbuxx_plus_1 shape");
        assertFalse(stats.budgetExhausted(), "Expansion budget exhausted for vbuaa=vbuxx_plus_1 shape");
        assertTrue(stats.expanded() <= 200,
                "Unexpectedly high expansion for vbuaa=vbuxx_plus_1 shape: " + stats.expanded());

        List<MicroOp> ops = sol.sequence().getOps();
        boolean usesInxTxa = ops.equals(List.of(
                new MicroOp.IncReg(RegisterId.X),
                new MicroOp.Transfer(RegisterId.X, RegisterId.A)));
        assertTrue(usesInxTxa,
                "Expected primitive INX then TXA composition; actual: " + ops);
    }

    @Test
    public void byteAlu_signatureShape_vbuaa_eq_vbuyy_plus_2_isSolverBounded() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.PLUS,
                new ValueSlot.Binding("yval"),
                new ValueSlot.Const(2),
                resources,
                Cpu6502Official.INSTANCE);

        FragmentAStarSolver.resetThreadDiagnostics();
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal);
        FragmentAStarSolver.SolveStats stats = FragmentAStarSolver.lastStats();

        assertNotNull(sol);
        assertNotNull(stats, "Expected solve stats for vbuaa=vbuyy_plus_2 shape");
        assertFalse(stats.budgetExhausted(), "Expansion budget exhausted for vbuaa=vbuyy_plus_2 shape");
        assertTrue(stats.expanded() <= 250,
                "Unexpectedly high expansion for vbuaa=vbuyy_plus_2 shape: " + stats.expanded());
        assertOps(sol,
                new MicroOp.IncReg(RegisterId.Y),
                new MicroOp.IncReg(RegisterId.Y),
                new MicroOp.Transfer(RegisterId.Y, RegisterId.A));
    }

    @Test
    public void byteAlu_signatureShape_vbuyy_eq_vbuxx_plus_1_usesPrimitiveComposition() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.Y,
                null,
                AluOp.PLUS,
                new ValueSlot.Binding("xval"),
                new ValueSlot.Const(1),
                resources,
                Cpu6502Official.INSTANCE);

        FragmentAStarSolver.resetThreadDiagnostics();
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal);
        FragmentAStarSolver.SolveStats stats = FragmentAStarSolver.lastStats();

        assertNotNull(sol);
        assertNotNull(stats, "Expected solve stats for vbuyy=vbuxx_plus_1 shape");
        assertFalse(stats.budgetExhausted(), "Expansion budget exhausted for vbuyy=vbuxx_plus_1 shape");
        assertTrue(stats.expanded() <= 250,
                "Unexpectedly high expansion for vbuyy=vbuxx_plus_1 shape: " + stats.expanded());
        assertOps(sol,
                new MicroOp.Transfer(RegisterId.X, RegisterId.A),
                new MicroOp.Transfer(RegisterId.A, RegisterId.Y),
                new MicroOp.IncReg(RegisterId.Y));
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
                new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(SCRATCH_TEMP_0)),
                new MicroOp.Clc(),
                new MicroOp.Adc(new Addr.ZpScratch(SCRATCH_TEMP_0)));
    }

    @Test
    public void byteAlu_aaa_minus_y_usesScratchTemp() {
        FragmentSolution sol = solveAlu(AluOp.MINUS, ResourceNode.A, null, ResourceNode.Y, null);
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(SCRATCH_TEMP_0)),
                new MicroOp.Sec(),
                new MicroOp.Sbc(new Addr.ZpScratch(SCRATCH_TEMP_0)));
    }

    @Test
    public void byteAlu_aaa_plus_idxConstX_insertsCLCandADCAbsX() {
        FragmentSolution sol = solveAluValueSpecial(AluOp.PLUS, indexedConstX("c1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Clc(),
                new MicroOp.Adc(new Addr.AbsIdxX("c1")));
    }

    @Test
    public void byteAlu_aaa_minus_idxConstY_insertsSECandSBCAbsY() {
        FragmentSolution sol = solveAluValueSpecial(AluOp.MINUS, indexedConstY("c1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Sec(),
                new MicroOp.Sbc(new Addr.AbsIdxY("c1")));
    }

    @Test
    public void byteAlu_aaa_and_idxZpY_insertsANDIndirectY() {
        FragmentSolution sol = solveAluValueSpecial(AluOp.AND, indexedZpY("z1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.And(new Addr.ZpIndY("z1")));
    }

    @Test
    public void byteAlu_aaa_or_idxZpX_usesScratchXtoYThenOraIndirectY() {
        FragmentSolution sol = solveAluValueSpecial(AluOp.OR, indexedZpX("z1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(SCRATCH_TEMP_0)),
                new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(SCRATCH_TEMP_0)),
                new MicroOp.Ora(new Addr.ZpIndY("z1")));
    }

    @Test
    public void byteAlu_aaa_plus_derefZp_insertsLdy0ClcAndAdcIndirectY() {
        FragmentSolution sol = solveAluValueSpecial(AluOp.PLUS, derefZp("z1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.LoadImm(RegisterId.Y, "#0"),
                new MicroOp.Clc(),
                new MicroOp.Adc(new Addr.ZpIndY("z1")));
    }

    @Test
    public void byteAlu_aaa_plus_derefMem_buildsScratchPtrThenClcThenAdc() {
        FragmentSolution sol = solveAluValueSpecial(AluOp.PLUS, derefMem("m1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Load(RegisterId.Y, Addr.abs("m1")),
                new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(SCRATCH_PTR_0)),
                new MicroOp.Load(RegisterId.Y, Addr.absOff("m1", 1)),
                new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(SCRATCH_PTR_0, 1)),
                new MicroOp.LoadImm(RegisterId.Y, "#0"),
                new MicroOp.Clc(),
                new MicroOp.Adc(new Addr.ZpScratchIndIdx(SCRATCH_PTR_0, RegisterId.Y)));
    }

    @Test
    public void byteAlu_aaa_plus_derefMem_emitsApplicableGoalSatisfyingMacroEdge() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.PLUS,
                new ValueSlot.Binding("aval"),
                derefMem("m1"),
                resources,
                Cpu6502Official.INSTANCE);

        MachineState start = goal.startState();
        List<FragmentEdge> edges = new FragmentEdgeProvider().outgoing(start, goal, new ScratchAllocator());
        assertFalse(edges.isEmpty());

        List<MicroOp> expectedOps = List.of(
                new MicroOp.Load(RegisterId.Y, Addr.abs("m1")),
                new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(SCRATCH_PTR_0)),
                new MicroOp.Load(RegisterId.Y, Addr.absOff("m1", 1)),
                new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(SCRATCH_PTR_0, 1)),
                new MicroOp.LoadImm(RegisterId.Y, "#0"),
                new MicroOp.Clc(),
                new MicroOp.Adc(new Addr.ZpScratchIndIdx(SCRATCH_PTR_0, RegisterId.Y))
        );

        FragmentEdge match = null;
        for (FragmentEdge edge : edges) {
            if (expectedOps.equals(edge.ops()) && edge.canTake(start)) {
                match = edge;
                break;
            }
        }

        assertNotNull(match);
        MachineState after = match.apply(start);
        assertTrue(after.satisfies(goal.goalState()));
    }

    @Test
    public void byteAlu_aaa_minus_derefMemY_stagesPointerWithX() {
        FragmentSolution sol = solveAluValueSpecial(AluOp.MINUS, derefMemY("m1"));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Load(RegisterId.X, Addr.abs("m1")),
                new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(SCRATCH_PTR_0)),
                new MicroOp.Load(RegisterId.X, Addr.absOff("m1", 1)),
                new MicroOp.Store(RegisterId.X, new Addr.ZpScratchOff(SCRATCH_PTR_0, 1)),
                new MicroOp.Sec(),
                new MicroOp.Sbc(new Addr.ZpScratchIndIdx(SCRATCH_PTR_0, RegisterId.Y)));
    }

    @Test
    public void byteAlu_aaa_minus_derefMemY_spillsYWhenXIsProtected() {
        var cpu = Cpu6502Official.INSTANCE;
        FragmentGoal goal = FragmentGoal.byteAluValue(ResourceNode.A, null, AluOp.MINUS,
                new ValueSlot.Binding("aval"), derefMemY("m1"), ResourceSetFactory.from(cpu), cpu);
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(ResourceNode.X));
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(SCRATCH_SAVED_Y)),
                new MicroOp.Load(RegisterId.Y, Addr.abs("m1")),
                new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(SCRATCH_PTR_0)),
                new MicroOp.Load(RegisterId.Y, Addr.absOff("m1", 1)),
                new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(SCRATCH_PTR_0, 1)),
                new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(SCRATCH_SAVED_Y)),
                new MicroOp.Sec(),
                new MicroOp.Sbc(new Addr.ZpScratchIndIdx(SCRATCH_PTR_0, RegisterId.Y)));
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
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal);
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
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Load(RegisterId.A, Addr.abs("m1")),
                new MicroOp.Sec(),
                new MicroOp.Sbc(Addr.abs("m2")),
                new MicroOp.Store(RegisterId.A, Addr.abs("m1")));
    }

    @Test
    public void byteStore_nestedQ_pointer_can_preserve_A_via_stack_when_X_unavailable() {
        ResourceSet resources = ResourceSet.of(ResourceNode.A, ResourceNode.Y);
        ValueSlot base = new ValueSlot.Binding("z1");
        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                SCRATCH_PTR_0,
                ptrWord,
                new ValueSlot.Const(0),
                RegisterId.Y,
                new ValueSlot.Binding("aval"),
                resources,
                Cpu6502Official.INSTANCE);

        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(sol);
        assertOps(sol,
                new MicroOp.Push(RegisterId.A),
                new MicroOp.LoadImm(RegisterId.Y, "#1"),
                new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z1")),
                new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(SCRATCH_PTR_0, 1)),
                new MicroOp.DecReg(RegisterId.Y),
                new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z1")),
                new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(SCRATCH_PTR_0)),
                new MicroOp.Pull(RegisterId.A),
                new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(SCRATCH_PTR_0, RegisterId.Y)));
    }

    @Test
    public void byteStore_nestedQ_constIndexedPointer_can_build_scratch_ptr_via_astar() {
        ResourceSet resources = ResourceSet.of(ResourceNode.A, ResourceNode.Y);
        ValueSlot qPointer = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Const(1)));
        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(qPointer, new ValueSlot.Binding("yval")),
                new ValueSlot.IndexedLoad(
                        qPointer,
                        ValueSlotAlgebra.canonicalResult(AluOp.PLUS, new ValueSlot.Binding("yval"), new ValueSlot.Const(1))));
        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                SCRATCH_PTR_0,
                ptrWord,
                new ValueSlot.Const(0),
                RegisterId.Y,
                new ValueSlot.Binding("aval"),
                resources,
                Cpu6502Official.INSTANCE);

        assertNestedStore(goal, qPointer, ptrWord);
    }

    @Test
    public void byteStore_nestedQ_zpIndexedPointer_can_build_scratch_ptr_via_astar() {
        ResourceSet resources = ResourceSet.of(ResourceNode.A, ResourceNode.Y);
        ValueSlot qPointer = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(1)));
        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(qPointer, new ValueSlot.Binding("yval")),
                new ValueSlot.IndexedLoad(
                        qPointer,
                        ValueSlotAlgebra.canonicalResult(AluOp.PLUS, new ValueSlot.Binding("yval"), new ValueSlot.Const(1))));
        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                SCRATCH_PTR_0,
                ptrWord,
                new ValueSlot.Const(0),
                RegisterId.Y,
                new ValueSlot.Binding("aval"),
                resources,
                Cpu6502Official.INSTANCE);

        assertNestedStore(goal, qPointer, ptrWord);
    }

    /** The indexed word is read through the first pointer, including the high byte when Y wraps. */
    private static void assertNestedStore(FragmentGoal goal, ValueSlot inner, ValueSlot outer) {
        FragmentSolution solution = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(solution);
        MachineState state = goal.startState();
        MemKey.ScratchPtr pointer = new MemKey.ScratchPtr(SCRATCH_PTR_0);
        boolean followed = false;
        for (FragmentEdge edge : solution.edges()) {
            assertTrue(edge.canTake(state));
            MachineState next = edge.apply(state);
            if (outer.equals(next.getMem(pointer)) && !outer.equals(state.getMem(pointer))) {
                assertEquals(inner, state.getMem(pointer));
                assertEquals(new ValueSlot.Binding("yval"), state.get(ResourceNode.Y));
                assertEquals(2, edge.ops().stream().filter(op -> op.equals(
                        new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(SCRATCH_PTR_0, RegisterId.Y)))).count());
                assertTrue(edge.ops().contains(new MicroOp.Inc(new Addr.ZpScratchOff(SCRATCH_PTR_0, 1))));
                followed = true;
            }
            state = next;
        }
        assertTrue(followed);
        assertTrue(state.satisfies(goal.goalState()));
        assertEquals(new ValueSlot.Binding("aval"), state.get(ResourceNode.A));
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
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal);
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
        FragmentSolution sol = FragmentAStarSolver.solveGoal(goal);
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

    private static FragmentSolution solveAssignValueSpecial(ValueSlot srcValue, ResourceNode dst, String dstBinding) {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAssignValue(dst, dstBinding, srcValue,
                resources, Cpu6502Official.INSTANCE);
        return FragmentAStarSolver.solveGoal(goal);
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
        return FragmentAStarSolver.solveGoal(goal);
    }

    private static FragmentSolution solveAluValueSpecial(AluOp op, ValueSlot rightValue) {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                op,
                new ValueSlot.Binding("aval"),
                rightValue,
                resources, Cpu6502Official.INSTANCE);
        return FragmentAStarSolver.solveGoal(goal);
    }

    private static ValueSlot indexedConstX(String binding) {
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Binding("xval"));
    }

    private static ValueSlot indexedConstY(String binding) {
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Binding("yval"));
    }

    private static ValueSlot indexedZpX(String binding) {
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Binding("xval"));
    }

    private static ValueSlot indexedZpY(String binding) {
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Binding("yval"));
    }

    private static ValueSlot derefZp(String binding) {
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Const(0));
    }

    private static ValueSlot derefMem(String binding) {
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Const(0));
    }

    private static ValueSlot derefMemY(String binding) {
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Binding("yval"));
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
        return FragmentAStarSolver.solveGoal(goal);
    }
}
