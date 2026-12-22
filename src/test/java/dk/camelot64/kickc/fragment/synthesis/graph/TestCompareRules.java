package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class TestCompareRules {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    private static FragmentEdge completingEdge(FragmentGoal goal) {
        MachineState start = goal.startState();
        return new FragmentEdgeProvider().outgoing(start, goal, new ScratchAllocator()).stream()
                .filter(e -> e.canTake(start) && e.apply(start).satisfies(goal.goalState()))
                .findFirst().orElseThrow();
    }

    @ParameterizedTest
    @CsvSource({"EQ,false,EQ,NEQ", "NEQ,true,NEQ,EQ", "LT,false,LT_U,GE_U",
            "GE,false,GE_U,LT_U", "LT,true,MINUS,PLUS", "GE,true,PLUS,MINUS"})
    void jumpAndBooleanShareFlagsAndUnsignedOrderCanUseCarry(
            String op, boolean signed, BranchCond taken, BranchCond skip) {
        var left = new ValueSlot.Binding("m1");
        var right = new ValueSlot.Binding("z2");
        FragmentGoal jump = FragmentGoal.byteCompareBranch(left, right, op, signed, taken, RESOURCES, CPU);
        FragmentGoal bool = FragmentGoal.byteAssignValue(ResourceNode.X, null,
                new ValueSlot.CompareResult(op, left, right, signed), RESOURCES, CPU);
        FragmentEdge jumpEdge = completingEdge(jump);
        var choices = new FragmentEdgeProvider().outgoing(bool.startState(), bool, new ScratchAllocator()).stream()
                .filter(e -> e.canTake(bool.startState()) && e.apply(bool.startState()).satisfies(bool.goalState()))
                .toList();
        int branch = jumpEdge.ops().size() - 1;
        assertEquals(new MicroOp.Branch(taken, "{la1}"), jumpEdge.ops().get(branch));
        assertTrue(choices.stream().anyMatch(edge -> edge.ops().get(branch).equals(new MicroOp.Branch(skip, "!+"))));
        var prefix = jumpEdge.ops().subList(0, branch);
        assertTrue(choices.stream().anyMatch(edge -> edge.ops().subList(0, branch).equals(prefix)));
        for (var edge : choices) {
            if (edge.ops().subList(0, branch).equals(prefix)) continue;
            // Equality can also normalize the XOR difference to a Boolean.
            assertTrue(taken == BranchCond.EQ || taken == BranchCond.NEQ);
            assertEquals(prefix.subList(0, branch - 1), edge.ops().subList(0, branch - 1));
            var cmp = assertInstanceOf(MicroOp.Cmp.class, prefix.get(branch - 1));
            assertEquals(new MicroOp.Eor(cmp.addr()), edge.ops().get(branch - 1));
            assertEquals(new MicroOp.Branch(BranchCond.EQ, "!+"), edge.ops().get(branch));
        }
        if (taken == BranchCond.GE_U || taken == BranchCond.LT_U) {
            var solution = FragmentAStarSolver.solveGoal(bool);
            assertNotNull(solution);
            var ops = solution.sequence().getOps();
            assertEquals(new MicroOp.LoadImm(RegisterId.A, "#0"), ops.get(branch));
            assertEquals(new MicroOp.Rol(Addr.acc()), ops.get(branch + 1));
            assertEquals(taken == BranchCond.LT_U, ops.contains(new MicroOp.Eor(Addr.imm("#1"))));
            assertFalse(ops.stream().anyMatch(MicroOp.Branch.class::isInstance));
        }
        for (String operand : new String[]{"m1", "z2"}) {
            MachineState changed = jump.startState().withMem(new MemKey.Binding(operand), new ValueSlot.Const(0));
            assertFalse(jumpEdge.canTake(changed));
            for (var edge : choices) assertFalse(edge.canTake(changed));
        }
    }

    @Test
    void rightRegisterIsSavedBeforeLoadingTheLeftOperand() {
        for (RegisterId reg : new RegisterId[]{RegisterId.A, RegisterId.X, RegisterId.Y, RegisterId.Z}) {
            Cpu65xx cpu = reg == RegisterId.Z ? TargetCpu.CSG65CE02.getCpu65xx() : CPU;
            var rhs = new ValueSlot.Binding(reg.name().toLowerCase() + "val");
            FragmentGoal jump = FragmentGoal.byteCompareBranch(new ValueSlot.Const(0), rhs,
                    "LT", false, BranchCond.LT_U, ResourceSetFactory.from(cpu), cpu);
            FragmentEdge edge = completingEdge(jump);
            var store = assertInstanceOf(MicroOp.Store.class, edge.ops().get(0));
            assertEquals(reg, store.reg());
            var scratch = assertInstanceOf(Addr.ZpScratch.class, store.addr());
            assertEquals(1, scratch.slot().byteSize());
            assertEquals(new MicroOp.LoadImm(RegisterId.A, "#0"), edge.ops().get(1));
            assertEquals(new MicroOp.Cmp(RegisterId.A, scratch), edge.ops().get(2));
            assertEquals(rhs, edge.apply(jump.startState()).getMem(new MemKey.Scratch(scratch.slot())));
            assertFalse(edge.canTake(jump.startState().withRegister(FragmentTransitions.node(reg), ValueSlot.UNKNOWN)));
        }
    }

    @Test
    void signedBooleanSavesRightAccumulatorBeforeTransferringLeftRegister() {
        var comparison = new ValueSlot.CompareResult("GE", new ValueSlot.Binding("xval"),
                new ValueSlot.Binding("aval"), true);
        FragmentGoal goal = FragmentGoal.byteAssignValue(ResourceNode.A, null, comparison, RESOURCES, CPU);
        var ops = completingEdge(goal).ops();
        var store = assertInstanceOf(MicroOp.Store.class, ops.get(0));
        assertEquals(RegisterId.A, store.reg());
        assertEquals(new MicroOp.Transfer(RegisterId.X, RegisterId.A), ops.get(1));
        assertEquals(new MicroOp.Sec(), ops.get(2));
        assertEquals(new MicroOp.Sbc(store.addr()), ops.get(3));
    }

    @ParameterizedTest
    @CsvSource({"_deref_pbsz1_gt_vbsaa_then_la1,sbc,bmi",
            "_deref_pbsz1_le_vbsaa_then_la1,sbc,bpl",
            "_deref_pbuz1_gt_vbuaa_then_la1,cmp,bcc"})
    void swappingAPointerReadPreservesTheElementSignedness(String signature, String compare, String branch) {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), TargetCpu.MOS6502);
        assertNotNull(template, signature);
        String body = template.getBody();
        assertTrue(body.contains(compare + " ({z1}),y"), body);
        assertTrue(body.contains(branch + " {la1}"), body);
    }

    @ParameterizedTest
    @CsvSource({"vbuaa_lt_vbuzz_then_la1", "vbuxx_lt_vbuzz_then_la1", "vbuyy_lt_vbuzz_then_la1",
            "vbuzz_gt_0_then_la1", "vbuzz_gt_vbuc1_then_la1", "vbuzz_gt_vbum1_then_la1",
            "vbuzz_le_0_then_la1", "vbuzz_le_vbuc1_then_la1"})
    void comparisonWithZRequiresARealZRegister(String signature) {
        var parsed = AsmFragmentSignature.parse(signature);
        for (TargetCpu cpu : new TargetCpu[]{TargetCpu.CSG65CE02, TargetCpu.MEGA45GS02}) {
            var template = AsmFragmentTableGenerator.generate(parsed, cpu);
            assertNotNull(template, cpu.getName());
            String mnemonic = signature.startsWith("vbuzz_") ? "cpz " : "stz ";
            assertTrue(template.getBody().startsWith(mnemonic), template.getBody());
            assertFalse(template.getBody().contains("zval"));
        }
        assertNull(AsmFragmentTableGenerator.generate(parsed, TargetCpu.MOS6502));
        assertNull(AsmFragmentTableGenerator.generate(parsed, TargetCpu.WDC65C02));
    }

    @Test
    void nestedCompareTracksBothBytesOfTheScratchPointer() {
        var pointer = new ValueSlot.Binding("z1");
        var zero = new ValueSlot.Const(0);
        var word = new ValueSlot.WordValue(new ValueSlot.IndexedLoad(pointer, zero),
                new ValueSlot.IndexedLoad(pointer, new ValueSlot.Const(1)));
        FragmentGoal jump = FragmentGoal.byteCompareBranch(new ValueSlot.Binding("aval"),
                new ValueSlot.IndexedLoad(word, zero), "LT", true, BranchCond.MINUS, RESOURCES, CPU);
        FragmentEdge edge = completingEdge(jump);
        MicroOp.Sbc subtract = edge.ops().stream().filter(MicroOp.Sbc.class::isInstance)
                .map(MicroOp.Sbc.class::cast).findFirst().orElseThrow();
        var operand = assertInstanceOf(Addr.ZpScratchIndIdx.class, subtract.addr());
        ScratchSlot ptr = operand.slot();
        assertEquals(RegisterId.Y, operand.reg());
        MachineState result = edge.apply(jump.startState());
        assertEquals(zero, result.get(ResourceNode.Y));
        assertEquals(word, result.getMem(new MemKey.ScratchPtr(ptr)));
        assertEquals(word.lo(), result.getMem(new MemKey.Scratch(ptr)));
        assertEquals(word.hi(), result.getMem(new MemKey.ScratchOff(ptr, 1)));
    }
}
