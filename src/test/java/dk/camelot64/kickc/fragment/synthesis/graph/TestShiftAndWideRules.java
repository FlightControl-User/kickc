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
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestShiftAndWideRules {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    private static List<FragmentEdge> candidates(FragmentGoal goal) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator());
    }

    private static FragmentEdge terminal(FragmentGoal goal, int width, String... inputs) {
        MachineState start = goal.startState();
        List<FragmentEdge> edges = candidates(goal);
        assertEquals(1, edges.size());
        FragmentEdge edge = edges.get(0);
        assertTrue(edge.canTake(start));
        assertTrue(edge.apply(start).satisfies(goal.goalState()));
        assertTrue(edge.bytes() > 0);
        var scratch = new MemKey.Scratch(new ScratchSlot(0, 1));
        var sentinel = new ValueSlot.Const(42);
        assertEquals(sentinel, edge.apply(start.withMem(scratch, sentinel)).getMem(scratch));
        // The start state also contains unknown scratch slots. Only remove actual source bytes.
        for (String input : inputs) {
            for (int i = 0; i < width; i++) {
                var key = new MemKey.BindingOff(input, i);
                assertFalse(start.getMem(key) instanceof ValueSlot.Unknown, "Unseeded input " + key);
                assertFalse(edge.canTake(start.withMem(key, ValueSlot.UNKNOWN)), "Missing input " + key);
            }
        }
        return edge;
    }

    @ParameterizedTest
    @EnumSource(AluOp.class)
    void onlyLowByteSetsUpCarry(AluOp op) {
        for (int width = 2; width <= 4; width++) {
            FragmentGoal goal = FragmentGoal.multiByteAlu("z1", true, "z1", true,
                    "m2", false, false, width, op, RESOURCES, CPU);
            List<MicroOp> expected = new ArrayList<>();
            for (int i = 0; i < width; i++) {
                expected.add(new MicroOp.Load(RegisterId.A, Addr.zpOff("z1", i)));
                if (i == 0 && op == AluOp.PLUS) expected.add(new MicroOp.Clc());
                if (i == 0 && op == AluOp.MINUS) expected.add(new MicroOp.Sec());
                expected.add(op.toMicroOp(Addr.absOff("m2", i)));
                expected.add(new MicroOp.Store(RegisterId.A, Addr.zpOff("z1", i)));
            }
            assertEquals(expected, terminal(goal, width, "z1", "m2").ops());
        }
    }

    @Test
    void numericOperandIsSplitIntoRealImmediateBytes() {
        FragmentGoal goal = FragmentGoal.multiByteAlu("z1", true, "m1", false,
                "23", false, true, 4, AluOp.PLUS, RESOURCES, CPU);
        List<MicroOp> adds = terminal(goal, 4, "m1", "23").ops().stream()
                .filter(MicroOp.Adc.class::isInstance).toList();
        MicroOp zero = new MicroOp.Adc(Addr.imm("#0"));
        assertEquals(List.of(new MicroOp.Adc(Addr.imm("#23")), zero, zero, zero), adds);
    }

    @Test
    void wideShiftUsesTheCorrectEndAndPropagatesCarryOnEachStep() {
        Addr lo = Addr.zp("z1"), mid = Addr.zpOff("z1", 1), hi = Addr.zpOff("z1", 2);
        List<MicroOp> left = List.of(new MicroOp.Asl(lo), new MicroOp.Rol(mid), new MicroOp.Rol(hi));
        List<MicroOp> right = List.of(new MicroOp.Lsr(hi), new MicroOp.Ror(mid), new MicroOp.Ror(lo));
        List<MicroOp> signed = List.of(new MicroOp.Load(RegisterId.A, hi),
                new MicroOp.Cmp(RegisterId.A, Addr.imm("#$80")),
                new MicroOp.Ror(hi), new MicroOp.Ror(mid), new MicroOp.Ror(lo));
        for (boolean shiftLeft : new boolean[]{true, false}) {
            for (boolean sign : new boolean[]{true, false}) {
                FragmentGoal goal = FragmentGoal.multiByteShift("z1", true, "z1", true,
                        3, 2, shiftLeft, sign, RESOURCES, CPU);
                List<MicroOp> step = shiftLeft ? left : sign ? signed : right;
                List<MicroOp> expected = new ArrayList<>(step);
                expected.addAll(step);
                assertEquals(expected, terminal(goal, 3, "z1").ops());
            }
        }
    }

    @Test
    void largeWideShiftsCompeteWithTheOrdinaryCarryChain() {
        for (boolean left : new boolean[]{true, false}) {
            for (int count = 5; count <= 7; count++) {
                var goal = FragmentGoal.multiByteShift("m1", false, "m2", false,
                        4, count, left, false, RESOURCES, CPU);
                var choice = FragmentAStarSolver.solveGoal(goal);
                assertNotNull(choice);
                assertTrue(candidates(goal).stream().anyMatch(edge -> edge.bytes() > choice.bytes()));
                assertEquals(31 + (count == 7 ? 0 : 2 + (7 - count) * 14), choice.bytes());
                assertFalse(choice.edges().get(0).clobber().isRegisterX());
                assertFalse(choice.edges().get(0).clobber().isRegisterY());
            }
        }
    }

    @Test
    void inPlaceShiftsCanStillPreserveALiveAccumulator() {
        var solver = new FragmentAStarSolver();
        for (boolean signed : new boolean[]{true, false}) {
            var word = WideOperand.binding("m1", 2, signed);
            for (ShiftOp op : signed ? List.of(ShiftOp.ASL) : List.of(ShiftOp.ASL, ShiftOp.LSR)) {
                for (int count = 5; count <= 7; count++) {
                    var goal = FragmentGoal.multiByteShift(word, word, new ValueSlot.Const(count),
                            op, RESOURCES, CPU);
                    var protectedA = solver.solve(goal, FragmentGraphPolicy.withProtected(ResourceNode.A));
                    assertNotNull(protectedA);
                    assertFalse(protectedA.clobber().isRegisterA());
                    assertTrue(solver.solve(goal).bytes() <= protectedA.bytes());
                }
            }
        }
    }

    @Test
    void wideningLeftShiftUsesTheHighResultByteForCarry() {
        var src = WideOperand.binding("m2", 2, false);
        var dst = WideOperand.binding("m1", 4, false);
        for (int count = 5; count <= 7; count++) {
            var goal = FragmentGoal.multiByteShift(dst, src, new ValueSlot.Const(count),
                    ShiftOp.ASL, RESOURCES, CPU);
            var choice = FragmentAStarSolver.solveGoal(goal);
            assertNotNull(choice);
            assertEquals(23 + (7 - count) * 9, choice.bytes());
            assertTrue(choice.sequence().getOps().contains(new MicroOp.Store(RegisterId.A, Addr.absOff("m1", 2))));
            assertFalse(choice.sequence().getOps().stream()
                    .anyMatch(op -> op instanceof MicroOp.Store store && store.addr() instanceof Addr.ZpScratch));
        }
    }

    @Test
    void zeroTestsUseAByteReductionOrTheSignBit() {
        for (int width = 2; width <= 4; width++) {
            var zero = WideOperand.binding("0", width, true);
            var value = WideOperand.binding("m1", width, true);
            var equality = FragmentGoal.multiByteCompareBranch(value, zero, "EQ", BranchCond.EQ, RESOURCES, CPU);
            var signed = FragmentGoal.multiByteCompareBranch(value, zero, "LT", BranchCond.MINUS, RESOURCES, CPU);
            var eq = FragmentAStarSolver.solveGoal(equality);
            var lt = FragmentAStarSolver.solveGoal(signed);
            assertNotNull(eq);
            assertNotNull(lt);
            assertEquals(3 * width + 2, eq.bytes());
            assertEquals(width - 1, eq.sequence().getOps().stream().filter(MicroOp.Ora.class::isInstance).count());
            assertEquals(List.of(new MicroOp.Load(RegisterId.A, Addr.absOff("m1", width - 1)),
                    new MicroOp.Branch(BranchCond.MINUS, "{la1}")), lt.sequence().getOps());
        }
    }

    @Test
    void destructiveMemoryShiftRequiresWritableBinding() {
        FragmentGoal load = FragmentGoal.byteShift(ResourceNode.M, "z1", ShiftOp.ASL, 1,
                ResourceNode.A, null, RESOURCES, CPU);
        FragmentGoal update = FragmentGoal.byteShift(ResourceNode.M, "z1", ShiftOp.ASL, 1,
                ResourceNode.M, "z1", RESOURCES, CPU);
        MicroOp shift = new MicroOp.Asl(Addr.zp("z1"));
        assertTrue(candidates(load).stream().noneMatch(edge -> edge.ops().contains(shift)));
        assertTrue(candidates(update).stream().anyMatch(edge -> edge.ops().equals(List.of(shift))
                && edge.canTake(update.startState()) && edge.apply(update.startState()).satisfies(update.goalState())));
    }

    @ParameterizedTest
    @CsvSource({"vbsaa=_deref_pbsz1_ror_1,true", "vbsaa=pbsz1_derefidx_vbuyy_ror_1,true",
            "vbuaa=_deref_pbuz1_ror_1,false", "vbuaa=pbuz1_derefidx_vbuyy_ror_1,false"})
    void rightShiftUsesTheSignednessOfThePointedByte(String signature, boolean signed) {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), TargetCpu.MOS6502);
        assertNotNull(template, signature);
        String body = template.getBody();
        assertEquals(signed, body.contains("cmp #$80"), body);
        assertTrue(body.contains(signed ? "ror" : "lsr"), body);
    }

    private static FragmentEdge available(FragmentGoal goal, MachineState state, String rule) {
        return new FragmentEdgeProvider().outgoing(state, goal, new ScratchAllocator()).stream()
                .filter(e -> rule.equals(e.ruleName()) && e.canTake(state)).findFirst()
                .orElseThrow(() -> new AssertionError("Missing " + rule + " for " + state));
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"WDC65C02", "CSG65CE02", "MEGA45GS02"})
    void wideningClearsTheHighByteEvenWithNonzeroZ(TargetCpu target) {
        Cpu65xx cpu = target.getCpu65xx();
        FragmentGoal goal = FragmentGoal.multiByteAssign("z1", true, 2, "m2", false, false, 1,
                ResourceSetFactory.from(cpu), cpu);
        boolean usesZ = target != TargetCpu.WDC65C02;
        var initial = new ValueSlot.Const(42);
        var start = goal.startState();
        if (usesZ) start = start.withRegister(ResourceNode.Z, initial);
        // Multi-byte moves expose one destination byte at a time. Copy the low byte first.
        var loaded = available(goal, start, "binding.load").apply(start);
        var copied = available(goal, loaded, "binding.store").apply(loaded);
        var clear = available(goal, copied, "binding.clear");
        Addr high = Addr.zpOff("z1", 1);
        if (usesZ) {
            assertEquals(List.of(new MicroOp.LoadImm(RegisterId.A, "#0"), new MicroOp.Store(RegisterId.A, high)),
                    clear.ops());
        } else {
            assertEquals(List.of(new MicroOp.StoreZero(high)), clear.ops());
        }
        var zero = new ValueSlot.Binding("0");
        MachineState result = clear.apply(copied);
        assertTrue(result.satisfies(goal.goalState()));
        assertEquals(zero, result.getMem(new MemKey.BindingOff("z1", 1)));
        assertEquals(usesZ, clear.clobber().isRegisterA());
        assertEquals(usesZ ? zero : copied.get(ResourceNode.A), result.get(ResourceNode.A));
        if (usesZ) assertEquals(initial, result.get(ResourceNode.Z));
    }
}
