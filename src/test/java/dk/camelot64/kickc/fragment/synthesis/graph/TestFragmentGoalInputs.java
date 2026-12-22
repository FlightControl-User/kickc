package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu65CE02;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentGoalInputs {
    private static final Cpu65CE02 CPU = Cpu65CE02.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    @Test
    void byteOfRegisterSeedsOnlyThePhysicalRegister() {
        for (ResourceNode node : List.of(ResourceNode.A, ResourceNode.X, ResourceNode.Y, ResourceNode.Z, ResourceNode.B)) {
            var source = new ValueSlot.Binding(node.name().toLowerCase() + "val");
            var goal = FragmentGoal.byteAssignValue(ResourceNode.A, null, new ValueSlot.ByteOf(source, 0), RESOURCES, CPU);
            assertEquals(source, goal.startState().get(node));
            assertTrue(goal.bindings().isEmpty());
            assertEquals(FragmentGoal.byteAssign(node, null, ResourceNode.A, null, RESOURCES, CPU).startState(),
                    goal.startState());
        }
    }

    @Test
    void nestedStoreSeedsBothPointerAliasesAndRuntimeInputsInOrder() {
        var base = new ValueSlot.Binding("z1");
        var lo = new ValueSlot.ByteOf(base, 0);
        var hi = new ValueSlot.ByteOf(base, 1);
        var y = new ValueSlot.Binding("yval");
        var count = new ValueSlot.Binding("m2");
        var source = new ValueSlot.ShiftedBy(ShiftOp.LSR, count, new ValueSlot.SignExtend(lo));
        var goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(new ScratchSlot(2, 2),
                new ValueSlot.WordValue(lo, hi), y, RegisterId.Y, source, RESOURCES, CPU);
        var pointer = new MemKey.Binding("z1");
        var low = new MemKey.BindingOff("z1", 0);
        var high = new MemKey.BindingOff("z1", 1);
        var counter = new MemKey.Binding("m2");
        assertEquals(List.of(pointer, low, high, counter), List.copyOf(goal.bindings().keySet()));
        assertEquals(base, goal.startState().getMem(pointer));
        assertEquals(lo, goal.startState().getMem(low));
        assertEquals(hi, goal.startState().getMem(high));
        assertEquals(count, goal.startState().getMem(counter));
        assertEquals(y, goal.startState().get(ResourceNode.Y));
        assertTrue(goal.bindings().get(low));
        assertFalse(goal.bindings().get(counter));
    }

    @Test
    void byteVectorKeepsStablePriorityWhenSourceAndDestinationOverlap() {
        var src = new ValueSlot.ByteOf(new ValueSlot.Binding("m1"), 0);
        var goal = FragmentGoal.multiByteAssignValues("m1", false,
                List.of(new ValueSlot.Binding("c1"), src, new ValueSlot.Binding("aval"),
                        new ValueSlot.Binding("xval")), RESOURCES, CPU);
        assertEquals(List.of(2, 1, 3, 0), goal.goalState().memKeys().stream()
                .filter(MemKey.BindingOff.class::isInstance)
                .map(key -> ((MemKey.BindingOff) key).offset()).toList());
        assertEquals(src, goal.startState().getMem(new MemKey.BindingOff("m1", 0)));
    }

    @Test
    void selfSubtractionRetainsTheOriginalSourceAndTheNormalizedZero() {
        var goal = FragmentGoal.byteAlu(ResourceNode.M, "m1", AluOp.MINUS,
                ResourceNode.X, null, ResourceNode.X, null, RESOURCES, CPU);
        assertEquals(new ValueSlot.Binding("xval"), goal.startState().get(ResourceNode.X));
        var zero = new ValueSlot.Binding("0");
        assertEquals(zero, goal.startState().getMem(new MemKey.Binding("0")));
        assertEquals(zero, goal.goalState().getMem(new MemKey.Binding("m1")));
    }
}
