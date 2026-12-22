package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FragmentTransitions.node;
import static org.junit.jupiter.api.Assertions.*;

class TestHudsonRules {
    private static final dk.camelot64.cpufamily6502.Cpu65xx CPU = TargetCpu.HUC6280.getCpu65xx();
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    @Test
    void literalAndBoundZeroClearARegisterWithoutChangingFlags() {
        for (RegisterId reg : List.of(A, X, Y)) {
            for (ValueSlot zero : List.of(new ValueSlot.Const(0), new ValueSlot.Binding("0"))) {
                var goal = FragmentGoal.byteAssignValue(node(reg), null, zero, RESOURCES, CPU);
                var solution = new FragmentAStarSolver().solve(goal, FragmentGraphPolicy.preserving(new CpuClobber("cnzv")));
                assertNotNull(solution, reg + " " + zero);
                assertEquals(List.of(new MicroOp.Clear(reg)), solution.sequence().getOps());
                assertEquals(1, solution.bytes());
                assertEquals(2.0, solution.cycles());
                var after = solution.edges().get(0).apply(goal.startState().withCarry(CarryState.SET));
                assertEquals(zero, after.get(node(reg)));
                assertEquals(CarryState.SET, after.carry());
            }
        }
    }

    @Test
    void exchangeCompletesBothDestinationsAndProtectsBothRegisters() {
        for (var swap : List.of(new MicroOp.Swap(A, X), new MicroOp.Swap(A, Y), new MicroOp.Swap(X, Y))) {
            var first = node(swap.first());
            var second = node(swap.second());
            var goal = FragmentGoal.byteAssignValuePair(first, null, input(swap.second()),
                    second, null, input(swap.first()), RESOURCES, CPU);
            var solution = FragmentAStarSolver.solveGoal(goal);
            assertNotNull(solution);
            assertEquals(List.of(swap), solution.sequence().getOps());
            assertEquals(1, solution.bytes());
            assertEquals(3.0, solution.cycles());
            var edge = solution.edges().get(0);
            assertFalse(FragmentGraphPolicy.withProtected(first).allow(edge));
            assertFalse(FragmentGraphPolicy.withProtected(second).allow(edge));
            assertTrue(FragmentGraphPolicy.preserving(new CpuClobber("cnzv")).allow(edge));
            var before = goal.startState().withCarry(CarryState.CLEAR);
            var after = edge.apply(before);
            assertTrue(after.satisfies(goal.goalState()));
            assertEquals(before, edge.apply(after));
            assertFalse(edge.canTake(MachineState.empty()));
        }
    }

    @Test
    void protectedSourcePreventsUsingExchangeAsATransfer() {
        var goal = FragmentGoal.byteAssign(ResourceNode.X, null, ResourceNode.Y, null, RESOURCES, CPU);
        var solver = new FragmentAStarSolver();
        assertEquals(List.of(new MicroOp.Swap(X, Y)), solver.solve(goal).sequence().getOps());
        var safe = solver.solve(goal, FragmentGraphPolicy.withProtected(ResourceNode.X));
        assertNotNull(safe);
        assertFalse(safe.clobber().isRegisterX());
    }

    @Test
    void unavailableRegistersAndOtherCpusDoNotAcquireHudsonInstructions() {
        var resources = ResourceSet.copyOf(EnumSet.of(ResourceNode.X, ResourceNode.C, ResourceNode.M));
        var restricted = FragmentGoal.byteAssignValue(ResourceNode.X, null, new ValueSlot.Const(0), resources, CPU);
        var provider = new FragmentEdgeProvider();
        var edges = provider.outgoing(restricted.startState(), restricted, new ScratchAllocator());
        assertTrue(edges.stream().flatMap(e -> e.ops().stream()).noneMatch(MicroOp.Swap.class::isInstance));
        assertTrue(edges.stream().flatMap(e -> e.ops().stream()).noneMatch(op -> op instanceof MicroOp.Clear c && c.reg() != X));
        for (var target : List.of(TargetCpu.MOS6502X, TargetCpu.WDC65C02)) {
            var cpu = target.getCpu65xx();
            var goal = FragmentGoal.byteAssignValue(ResourceNode.X, null, new ValueSlot.Const(0),
                    ResourceSetFactory.from(cpu), cpu);
            var other = provider.outgoing(goal.startState(), goal, new ScratchAllocator());
            assertTrue(other.stream().flatMap(e -> e.ops().stream()).noneMatch(op ->
                    op instanceof MicroOp.Clear || op instanceof MicroOp.Swap));
        }
    }

    private static ValueSlot input(RegisterId reg) {
        return new ValueSlot.Binding(reg.name().toLowerCase(java.util.Locale.ROOT) + "val");
    }
}
