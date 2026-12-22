package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Illegal;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;

import static org.junit.jupiter.api.Assertions.*;

class TestSubtermCostEstimator {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    @Test
    void transferAndIncrementCanCostOneByte() {
        var value = new ValueSlot.Const(7);
        var transfer = FragmentGoal.byteAssignValue(ResourceNode.X, null, value, RESOURCES, CPU);
        var staged = transfer.startState().withRegister(ResourceNode.A, value);
        assertBound(transfer, staged, 1);

        var increment = FragmentGoal.byteAluValue(ResourceNode.X, null, AluOp.PLUS,
                new ValueSlot.Binding("xval"), new ValueSlot.Const(1), RESOURCES, CPU);
        assertBound(increment, increment.startState(), 1);
    }

    @Test
    void zeroPageWriteUsesTheDestinationAddressingMode() {
        var copy = FragmentGoal.byteAssign(ResourceNode.M, "m1", ResourceNode.M, "z1", RESOURCES, CPU);
        var staged = copy.startState().withRegister(ResourceNode.A, new ValueSlot.Binding("m1"));
        assertBound(copy, staged, 2);
    }

    @Test
    void shiftsCountOnlyOutstandingWorkIncludingFusedShortcuts() {
        for (ShiftOp op : new ShiftOp[]{ShiftOp.ASL, ShiftOp.LSR}) {
            for (int count = 1; count <= 7; count++) {
                var goal = FragmentGoal.byteShift(ResourceNode.A, null, op, count, ResourceNode.A, null, RESOURCES, CPU);
                var state = goal.startState();
                int optimum = exactBytes(goal, state, count);
                var solution = FragmentAStarSolver.solveGoal(goal);
                assertNotNull(solution);
                assertEquals(optimum, solution.bytes());
                for (int done = 0; done <= count; done++) {
                    int remaining = count - done;
                    assertBound(goal, state, Math.min(remaining, 11 - remaining));
                    state = state.withRegister(ResourceNode.A, ValueSlotAlgebra.applyShift(op, state.get(ResourceNode.A)));
                }
            }
        }
    }

    @Test
    void signBitExtractionHasAThreeByteBoundOn6502X() {
        var cpu = Cpu6502Illegal.INSTANCE;
        var goal = FragmentGoal.byteShift(ResourceNode.A, null, ShiftOp.LSR, 7,
                ResourceNode.A, null, ResourceSetFactory.from(cpu), cpu);
        assertBound(goal, goal.startState(), 3);
        assertEquals(3, FragmentAStarSolver.solveGoal(goal).bytes());
        var longer = FragmentGoal.byteShift(ResourceNode.A, null, ShiftOp.LSR, 8,
                ResourceNode.A, null, ResourceSetFactory.from(cpu), cpu);
        var start = longer.startState();
        var once = ValueSlotAlgebra.applyShift(ShiftOp.LSR, start.get(ResourceNode.A));
        assertBound(longer, start.withRegister(ResourceNode.A, once), 3);
    }

    @Test
    void materializedPointerOnlyNeedsTheFinalIndirectLoad() {
        var base = new ValueSlot.Binding("c1");
        var pointer = new ValueSlot.WordValue(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
        var read = new ValueSlot.IndexedLoad(pointer, new ValueSlot.Binding("yval"));
        var goal = FragmentGoal.byteAssignValue(ResourceNode.A, null, read, RESOURCES, CPU);
        var estimator = new SubtermCostEstimator(goal);
        var ready = goal.startState().withMem(new MemKey.ScratchPtr(new ScratchSlot(2, 2)), pointer);
        assertTrue(estimator.h(goal.startState()) > estimator.h(ready));
        assertBound(goal, ready, 2);
    }

    private static FragmentGoal projected(Cpu65xx cpu, String name, ShiftOp op, int bits) {
        var source = new ValueSlot.Binding(name);
        var word = new ValueSlot.WordValue(new ValueSlot.ByteOf(source, 0), new ValueSlot.ByteOf(source, 1));
        return FragmentGoal.byteShiftValue(ResourceNode.A, null, op, bits, word, ResourceSetFactory.from(cpu), cpu);
    }

    @Test
    void projectingTheHighByteIsOneLoadBeforeAnyRemainingShift() {
        for (String name : new String[]{"z1", "m1", "c1"}) {
            int load = name.equals("m1") ? 3 : 2;
            for (int extra = 0; extra <= 1; extra++) {
                var goal = projected(CPU, name, ShiftOp.LSR, Byte.SIZE + extra);
                assertBound(goal, goal.startState(), load + extra);
                assertEquals(load + extra, FragmentAStarSolver.solveGoal(goal).bytes());
            }
        }
    }

    @Test
    void aLessAdvancedCopyCanUseTheCheaperSevenBitShortcut() {
        var cpu = Cpu6502Illegal.INSTANCE;
        var goal = FragmentGoal.byteShift(ResourceNode.A, null, ShiftOp.LSR, 7,
                ResourceNode.A, null, ResourceSetFactory.from(cpu), cpu);
        var start = goal.startState();
        var once = ValueSlotAlgebra.applyShift(ShiftOp.LSR, start.get(ResourceNode.A));
        assertBound(goal, start.withRegister(ResourceNode.X, once), 3);
    }

    @Test
    void projectedShiftsAgreeWithUniformCostIncludingCycles() {
        for (var cpu : new Cpu65xx[]{CPU, Cpu6502Illegal.INSTANCE}) {
            for (int bits : new int[]{1, 4, 5, 6, 7, 8, 9, 14, 15, 16}) {
                var goal = projected(cpu, "z1", ShiftOp.LSR, bits);
                for (var objective : FragmentGraphPolicy.Objective.values()) {
                    var policy = FragmentGraphPolicy.defaultPolicy().optimizing(objective);
                    var solution = FragmentAStarSolver.solveGoal(goal, policy);
                    assertNotNull(solution);
                    var optimum = exact(goal, goal.startState(), Integer.MAX_VALUE, policy);
                    assertEquals(optimum.bytes(), solution.bytes());
                    assertEquals(optimum.cycles(), solution.cycles());
                    assertTrue(new SubtermCostEstimator(goal).h(goal.startState()) <= optimum.bytes());
                }
            }
        }
    }

    private static void assertBound(FragmentGoal goal, MachineState state, int expectedBytes) {
        int optimum = exactBytes(goal, state, expectedBytes);
        assertEquals(expectedBytes, optimum);
        int h = new SubtermCostEstimator(goal).h(state);
        assertTrue(h >= 0 && h <= optimum, () -> "h=" + h + " exceeds " + optimum + " for " + state);
    }

    private record Step(MachineState state, int bytes, double cycles) {}

    private static int exactBytes(FragmentGoal goal, MachineState start, int limit) {
        return exact(goal, start, limit, FragmentGraphPolicy.defaultPolicy()
                .optimizing(FragmentGraphPolicy.Objective.SIZE)).bytes();
    }

    /** Uniform-cost reference search independent of A* ordering and dominance pruning. */
    private static Step exact(FragmentGoal goal, MachineState start, int limit, FragmentGraphPolicy policy) {
        var open = new PriorityQueue<Step>((a, b) ->
                policy.objective().compare(a.bytes(), a.cycles(), b.bytes(), b.cycles()));
        var closed = new HashSet<MachineState>();
        var candidates = new HashMap<FragmentEdgeProvider.Demand, List<FragmentEdge>>();
        var provider = new FragmentEdgeProvider();
        open.add(new Step(start, 0, 0.0));
        while (!open.isEmpty()) {
            Step step = open.remove();
            if (!closed.add(step.state())) continue;
            if (step.state().satisfies(goal.goalState())) return step;
            var demand = FragmentEdgeProvider.Demand.from(step.state(), goal);
            for (var edge : candidates.computeIfAbsent(demand, d ->
                    provider.candidates(d, goal, new ScratchAllocator()))) {
                int bytes = step.bytes() + edge.bytes();
                if (bytes <= limit && policy.allow(edge) && edge.canTake(step.state()))
                    open.add(new Step(edge.apply(step.state()), bytes, step.cycles() + edge.cycles()));
            }
        }
        throw new AssertionError("No path within " + limit + " bytes from " + start + " to " + goal);
    }
}
