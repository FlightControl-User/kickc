package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Architectural guard for Stage 6 scratch-slot lifecycle repair.
 *
 * <p>For one {@link ScratchAllocator} passed into {@link FragmentEdgeProvider#outgoing},
 * every emitted edge that refers to the same logical scratch role must reuse the same
 * {@link ScratchSlot} object instance. This catches regressions where producers recreate
 * equal-by-value slots instead of threading the allocator-provided object through store/load
 * and pointer-stage operands.
 */
public class TestScratchSlotCoherence {

    @Test
    public void outgoing_byteAssignYToX_reusesSingleScratchTempObject() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAssign(
                ResourceNode.Y, null,
                ResourceNode.X, null,
                resources, Cpu6502Official.INSTANCE);

        assertOutgoingScratchSlotIdentity(goal, Set.of(0));
    }

    @Test
    public void outgoing_byteAluAToAPlusX_reusesSingleScratchTempObject() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAlu(
                ResourceNode.A, null,
                AluOp.PLUS,
                ResourceNode.A, null,
                ResourceNode.X, null,
                resources, Cpu6502Official.INSTANCE);

        assertOutgoingScratchSlotIdentity(goal, Set.of(0));
    }

    @Test
    public void outgoing_derefMemYGoal_reusesSavedYAndPointerScratchObjects() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.MINUS,
                new ValueSlot.Binding("aval"),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("m1"), new ValueSlot.Binding("yval")),
                resources,
                Cpu6502Official.INSTANCE);

        assertOutgoingScratchSlotIdentity(goal, Set.of(1, 2));
    }

    private static void assertOutgoingScratchSlotIdentity(FragmentGoal goal, Set<Integer> expectedIndices) {
        List<FragmentEdge> edges = new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator());
        assertFalse(edges.isEmpty(), "Expected emitted edges for goal " + goal);

        Map<Integer, ScratchSlot> canonicalByIndex = new LinkedHashMap<>();
        Set<Integer> seenIndices = new TreeSet<>();

        for (FragmentEdge edge : edges) {
            for (MicroOp op : edge.ops()) {
                for (ScratchSlot slot : referencedScratchSlots(op)) {
                    seenIndices.add(slot.index());
                    ScratchSlot canonical = canonicalByIndex.get(slot.index());
                    if (canonical == null) {
                        canonicalByIndex.put(slot.index(), slot);
                    } else {
                        assertSame(
                                canonical,
                                slot,
                                () -> "Scratch slot identity mismatch for index " + slot.index()
                                        + " in edge " + edge.debugSummary()
                                        + "; expected shared instance " + canonical
                                        + " but saw " + slot);
                    }
                }
            }
        }

        assertTrue(
                seenIndices.containsAll(expectedIndices),
                () -> "Expected scratch indices " + expectedIndices + " but saw " + seenIndices);
    }

    private static List<ScratchSlot> referencedScratchSlots(MicroOp op) {
        List<ScratchSlot> slots = new ArrayList<>();
        addAddrSlot(op.addr(), slots);
        return slots;
    }

    private static void addAddrSlot(Addr addr, List<ScratchSlot> slots) {
        if      (addr instanceof Addr.ZpScratch a) slots.add(a.slot());
        else if (addr instanceof Addr.ZpScratchOff a) slots.add(a.slot());
        else if (addr instanceof Addr.ZpScratchIndIdx a) slots.add(a.slot());
    }
}

