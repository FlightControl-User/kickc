package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.synthesis.graph.WideOperand.Storage;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestWideAccess {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    @Test
    void everyStorageClassHasAProducer() {
        assertEquals(EnumSet.allOf(Storage.class), ProducerRegistry.WIDE_ACCESS.keySet());
        assertEquals(EnumSet.complementOf(EnumSet.of(Storage.IMMEDIATE, Storage.REGISTER)),
                ProducerRegistry.WIDE_ACCESS.keySet().stream()
                        .filter(storage -> ProducerRegistry.WIDE_ACCESS.get(storage).writer(2) != null)
                        .collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void mixedWidthsRequireOnlyRealInputs() {
        var index = new ValueSlot.Binding("yval");
        var read = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z2"), index);
        var goal = FragmentGoal.multiByteAlu(WideOperand.binding("m1", 4, false),
                new WideOperand(read, 2, false, 0), WideOperand.binding("m3", 1, true),
                AluOp.MINUS, RESOURCES, CPU);
        var start = goal.startState();
        assertEquals(index, start.get(ResourceNode.Y));
        assertTrue(start.getMem(new MemKey.BindingOff("z2", 2)) instanceof ValueSlot.Unknown);
        assertTrue(start.getMem(new MemKey.BindingOff("m3", 1)) instanceof ValueSlot.Unknown);
        var edges = new FragmentEdgeProvider().outgoing(start, goal, new ScratchAllocator());
        assertEquals(4, edges.size());
        assertTrue(edges.get(1).bytes() < edges.get(0).bytes());
        var chosen = FragmentAStarSolver.solveGoal(goal);
        var protectedX = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(ResourceNode.X));
        assertEquals(edges.get(1).bytes(), protectedX.bytes());
        assertFalse(protectedX.edges().get(0).clobber().isRegisterX());
        assertTrue(chosen.edges().get(0).clobber().isRegisterX());
        assertTrue(chosen.bytes() < protectedX.bytes());
        assertTrue(chosen.cycles() < protectedX.cycles());
        var edge = edges.get(0);
        assertTrue(edge.canTake(start));
        assertFalse(edge.canTake(start.withRegister(ResourceNode.Y, ValueSlot.UNKNOWN)));
        assertFalse(edge.canTake(start.withMem(new MemKey.BindingOff("z2", 1), ValueSlot.UNKNOWN)));
        assertFalse(edge.canTake(start.withMem(new MemKey.BindingOff("m3", 0), ValueSlot.UNKNOWN)));
        assertEquals(1, edge.ops().stream().filter(MicroOp.Sec.class::isInstance).count());
        assertEquals(4, edge.ops().stream().filter(MicroOp.Sbc.class::isInstance).count());
        assertTrue(edge.apply(start).satisfies(goal.goalState()));
        assertTrue(edge.apply(start).get(ResourceNode.Y) instanceof ValueSlot.Unknown);
    }

    @Test
    void inPlaceShiftChoosesAmongAccumulatorAndScratchSchedules() {
        var address = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Binding("xval"));
        var dst = new WideOperand(address, 2, false, 0);
        for (int count : new int[]{1, 5}) {
            var goal = FragmentGoal.multiByteShift(dst, dst, new ValueSlot.Const(count), ShiftOp.ASL, RESOURCES, CPU);
            var candidates = new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator());
            assertEquals(2, candidates.stream().map(FragmentEdge::ruleName).distinct().count());
            var cheapest = candidates.stream().min(java.util.Comparator.comparingInt(FragmentEdge::bytes)
                    .thenComparingDouble(FragmentEdge::cycles)).orElseThrow();
            var solution = FragmentAStarSolver.solveGoal(goal);
            assertEquals(cheapest.bytes(), solution.bytes());
            assertEquals(cheapest.cycles(), solution.cycles());
            assertEquals(count == 1 ? "wide.shift.accumulator" : "wide.shift", solution.edges().get(0).ruleName());
        }
    }

    @Test
    void earlyStoresRequireAnInPlaceOrIndependentInput() {
        var address = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Binding("xval"));
        var dst = new WideOperand(address, 2, false, 0);
        for (String name : java.util.List.of("m2", "c2")) {
            var rhs = WideOperand.binding(name, 2, false);
            var goal = FragmentGoal.multiByteAlu(dst, dst, rhs, AluOp.PLUS, RESOURCES, CPU);
            var solution = FragmentAStarSolver.solveGoal(goal);
            assertEquals(name.equals("c2") ? "wide.alu.stream" : "wide.alu", solution.edges().get(0).ruleName());
        }
    }

    @Test
    void oneFinalStoreCanUseTheOriginalPointerButTwoStoresMustPinIt() {
        var address = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0));
        var dst = new WideOperand(address, 2, false, 0);
        var replacement = WideOperand.binding("c1", 1, false);
        var one = FragmentGoal.multiByteCompose(dst, List.of(dst, replacement), 1, 1, RESOURCES, CPU);
        var both = FragmentGoal.multiByteCompose(dst, List.of(replacement, replacement), -1, 1, RESOURCES, CPU);
        var single = FragmentAStarSolver.solveGoal(one).sequence().getOps();
        assertTrue(single.stream().anyMatch(op -> op instanceof MicroOp.Store s && s.addr() instanceof Addr.ZpIndY));
        assertFalse(single.stream().anyMatch(op -> op instanceof MicroOp.Store s && s.addr() instanceof Addr.ZpScratch));
        var pair = FragmentAStarSolver.solveGoal(both).sequence().getOps();
        assertEquals(2, pair.stream().filter(op -> op instanceof MicroOp.Store s
                && s.addr() instanceof Addr.ZpScratchIndIdx).count());
    }

    @Test
    void promotedAndProjectedViewsShareOneAddressAcrossTheCarryChain() {
        var address = new ValueSlot.IndexedLoad(new ValueSlot.Binding("m1"), new ValueSlot.Binding("yval"));
        var dst = new WideOperand(address, 2, false, 0);
        var left = new WideOperand(address, 2, true, 0);
        var high = new WideOperand(address, 1, false, 1);
        var goal = FragmentGoal.multiByteAlu(dst, left, high, AluOp.PLUS, RESOURCES, CPU);
        var solution = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(solution);
        assertEquals(1, solution.sequence().getOps().stream().filter(op -> op instanceof MicroOp.Store s
                && s.addr() instanceof Addr.ZpScratch).count());
        assertEquals("wide.alu", solution.edges().get(0).ruleName());
    }

    @Test
    void literalIndexMayUseYOnlyWhenTheWholeReadFits() {
        for (int offset : new int[]{254, 255}) {
            var address = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(offset));
            var source = new WideOperand(address, 2, false, 0);
            var goal = FragmentGoal.multiByteCompose(WideOperand.binding("m1", 2, false), List.of(source),
                    -1, 2, RESOURCES, CPU);
            var ops = FragmentAStarSolver.solveGoal(goal).sequence().getOps();
            assertEquals(offset == 254, ops.stream().anyMatch(op -> op instanceof MicroOp.Load load
                    && load.addr() instanceof Addr.ZpIndY));
        }
    }

    @Test
    void aProjectionDoesNotReadUnselectedBytes() {
        var upper = new WideOperand(new ValueSlot.Binding("m2"), 2, false, 2);
        var goal = FragmentGoal.multiByteAlu(WideOperand.binding("m1", 2, false),
                upper, WideOperand.binding("m3", 2, false), AluOp.PLUS, RESOURCES, CPU);
        var start = goal.startState();
        var edge = new FragmentEdgeProvider().outgoing(start, goal, new ScratchAllocator()).get(0);
        assertFalse(goal.bindings().containsKey(new MemKey.BindingOff("m2", 0)));
        assertTrue(goal.bindings().containsKey(new MemKey.BindingOff("m2", 3)));
        assertTrue(edge.ops().contains(new MicroOp.Adc(Addr.absOff("m3", 1))));
    }
}
