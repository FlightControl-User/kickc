package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static org.junit.jupiter.api.Assertions.*;

class TestWideHighInput {
    private static final String HIGH = "wide.alu.high-input";
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
    private static final WideOperand BYTE = WideOperand.binding("z2", 1, false);

    private static FragmentGoal goal(AluOp op, WideOperand right, ResourceSet resources) {
        var address = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Binding("z3"));
        var source = new WideOperand(address, 2, false, 0);
        return FragmentGoal.multiByteAlu(WideOperand.binding("m1", 2, false), source, right,
                op, resources, Cpu6502Official.INSTANCE)
                .withAddresses(new FragmentAddresses(Map.of("m1", 0x28, "z3", 0x28)));
    }

    private static List<FragmentEdge> choices(FragmentGoal goal) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator());
    }

    private static boolean offersHighInput(FragmentGoal goal) {
        return choices(goal).stream().anyMatch(edge -> HIGH.equals(edge.ruleName()));
    }

    @Test
    void prefetchCompetesWhenTheLowStoreCanOverwriteTheIndex() {
        var alias = goal(AluOp.PLUS, BYTE, RESOURCES);
        // Even if the words coincide, there is no need to save the high input
        // when the index lives outside the destination.
        var separate = alias.withAddresses(new FragmentAddresses(Map.of("m1", 0x28, "z3", 0x30)));
        assertFalse(offersHighInput(separate));
        var selected = FragmentAStarSolver.solveGoal(alias);
        var edges = choices(alias);
        var high = edges.stream().filter(e -> HIGH.equals(e.ruleName())).findFirst().orElseThrow();
        var low = edges.stream().filter(e -> e.ruleName().equals("wide.alu")
                && e.bytes() == high.bytes()).findFirst().orElseThrow();
        if (ProducerRegistry.HIGH_ADJUST_RATE == 0.5) assertEquals(0.5, low.cycles() - high.cycles());
        assertEquals(high.bytes(), selected.bytes());
        assertEquals(Math.min(high.cycles(), low.cycles()), selected.cycles());
        assertTrue(FragmentAStarSolver.solveGoal(separate).bytes() < selected.bytes());
    }

    @Test
    void carrySetupCanBeElidedButFlagsAreNotWordResults() {
        for (AluOp op : List.of(AluOp.PLUS, AluOp.MINUS)) {
            var input = FlagState.EMPTY.withCarry(op == AluOp.PLUS ? CLEAR : SET);
            var base = goal(op, BYTE, RESOURCES);
            assertFalse(offersHighInput(base.withFlags(FlagState.EMPTY, input)));
            var goal = base.withFlags(input, FlagState.EMPTY);
            var edge = choices(goal).stream().filter(e -> HIGH.equals(e.ruleName())
                    && !e.ops().contains(op.carrySetup())).findFirst().orElseThrow();
            assertTrue(edge.canTake(goal.startState()));
            assertFalse(edge.canTake(base.startState()));
            assertEquals(UNKNOWN, edge.apply(goal.startState()).flags().c());
            var full = choices(base).stream().filter(e -> HIGH.equals(e.ruleName())).findFirst().orElseThrow();
            assertEquals(full.bytes() - 1, edge.bytes());
            assertEquals(full.cycles() - op.carrySetup().info(goal.cpu()).cycles(), edge.cycles());
            assertFalse(FragmentGraphPolicy.withProtected(ResourceNode.X).allow(edge));
        }
    }

    @Test
    void requiresAnAvailableNativeHighLoadAndUnsignedExtension() {
        var noX = ResourceSet.of(ResourceNode.A, ResourceNode.Y, ResourceNode.C, ResourceNode.M);
        assertFalse(offersHighInput(goal(AluOp.PLUS, BYTE, noX)));
        assertFalse(offersHighInput(goal(AluOp.MINUS, WideOperand.binding("z2", 1, true), RESOURCES)));
        assertFalse(offersHighInput(goal(AluOp.PLUS, WideOperand.binding("z2", 2, false), RESOURCES)));
        assertFalse(offersHighInput(goal(AluOp.XOR, BYTE, RESOURCES)));
    }
}
