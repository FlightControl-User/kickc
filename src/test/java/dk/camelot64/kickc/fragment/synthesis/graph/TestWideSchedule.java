package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static dk.camelot64.kickc.fragment.microop.RegisterId.A;
import static dk.camelot64.kickc.fragment.microop.RegisterId.Y;
import static org.junit.jupiter.api.Assertions.*;

class TestWideSchedule {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    private static List<FragmentEdge> candidates(FragmentGoal goal) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator());
    }

    private static FragmentSolution cheapest(FragmentGoal goal) {
        var edges = candidates(goal);
        var best = edges.stream().min(Comparator.comparingInt(FragmentEdge::bytes)
                .thenComparingDouble(FragmentEdge::cycles)).orElseThrow();
        var solution = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(solution);
        assertTrue(edges.stream().anyMatch(edge -> edge.bytes() > best.bytes()));
        assertEquals(best.bytes(), solution.bytes());
        assertEquals(best.cycles(), solution.cycles());
        return solution;
    }

    @Test
    void deferOnlyThreatenedBytesInEitherTraversalOrder() {
        for (boolean reverse : List.of(false, true)) {
            var order = WideSchedule.order(4, reverse, (store, read) -> store == 1 && read == (reverse ? 0 : 2));
            assertEquals(1, order.saved());
            for (int step = 0; step < 4; step++)
                assertEquals(order.index(step) == 1, order.deferred(step));
        }
    }

    @Test
    void swappingTheMiddleBytesLeavesBothEndsFreeToStream() {
        var dst = WideOperand.binding("m1", 4, false);
        var byte1 = new WideOperand(dst.value(), 1, false, 1);
        var byte2 = new WideOperand(dst.value(), 1, false, 2);
        var first = WideOperand.binding("m2", 1, false);
        var last = WideOperand.binding("m3", 1, false);
        var goal = FragmentGoal.multiByteCompose(dst, List.of(first, byte2, byte1, last), -1, 1, RESOURCES, CPU);
        var solution = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(solution);
        var ops = solution.sequence().getOps();
        assertEquals(new MicroOp.Store(A, Addr.abs("m1")), ops.get(1), ops::toString);
        assertTrue(ops.stream().noneMatch(MicroOp.Push.class::isInstance), ops::toString);
        assertEquals(Addr.absOff("m1", 1), ops.get(ops.size() - 1).addr());
    }

    @Test
    void movingTheLowWordUpCanAvoidAllSavesButSwappingWordsCannot() {
        var dst = WideOperand.binding("m1", 4, false);
        var low = WideOperand.binding("m1", 2, false);
        var other = WideOperand.binding("m2", 2, false);
        var high = new WideOperand(dst.value(), 2, false, 2);
        var move = FragmentGoal.multiByteCompose(dst, List.of(other, low), -1, 2, RESOURCES, CPU);
        var swap = FragmentGoal.multiByteCompose(dst, List.of(high, low), -1, 2, RESOURCES, CPU);
        var moved = cheapest(move).sequence().getOps();
        assertTrue(moved.stream().noneMatch(MicroOp.Push.class::isInstance));
        assertEquals(new MicroOp.Load(A,
                Addr.absOff("m1", 1)), moved.get(0));
        assertTrue(candidates(swap).stream().allMatch(edge -> edge.ops().stream().anyMatch(MicroOp.Push.class::isInstance)));
    }

    @Test
    void descendingBitwiseOrderReusesYButSubtractionMustPropagateBorrow() {
        var dst = WideOperand.binding("m1", 2, false);
        var left = indexed("z2", 1);
        var right = indexed("z3", 0);
        var descending = new MicroOp.Load(Y, Addr.imm(2));
        var ascending = new MicroOp.Load(Y, Addr.imm(1));
        for (AluOp op : AluOp.values()) {
            var goal = FragmentGoal.multiByteAlu(dst, left, right, op, RESOURCES, CPU);
            if (op.requiredCarry() != null) {
                for (var edge : candidates(goal)) assertEquals(ascending, edge.ops().get(0));
            } else {
                assertTrue(candidates(goal).stream().anyMatch(edge -> ascending.equals(edge.ops().get(0))));
                assertEquals(descending, cheapest(goal).sequence().getOps().get(0));
            }
        }
    }

    private static WideOperand indexed(String name, int displacement) {
        var read = new ValueSlot.IndexedLoad(new ValueSlot.Binding(name), new ValueSlot.Const(displacement));
        return new WideOperand(read, 2, false, 0);
    }
}
