package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stage 3 tests for producer-table demand and request extraction.
 */
public class TestValueProducerTable {

    @Test
    public void collectRequests_byteAlu_containsResultAndBindingKinds() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAlu(
                ResourceNode.A, null,
                AluOp.PLUS,
                ResourceNode.M, "m1",
                ResourceNode.M, "m2",
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);

        assertTrue(ValueProducerTable.needsKind(requests, ValueProducerTable.ProducerKind.RESULT));
        assertTrue(ValueProducerTable.needsKind(requests, ValueProducerTable.ProducerKind.BINDING));

        Set<String> bindings = ValueProducerTable.referencedBindings(requests);
        assertTrue(bindings.contains("m1"));
        assertTrue(bindings.contains("m2"));
    }

    @Test
    public void collectRequests_constAssign_containsConstKind() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                new ValueSlot.Const(7),
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);

        assertTrue(ValueProducerTable.needsKind(requests, ValueProducerTable.ProducerKind.CONST));
    }

    @Test
    public void collectRequests_shiftGoal_setsNeedsShifted() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteShift(
                ResourceNode.A, null,
                ShiftOp.ROL, 2,
                ResourceNode.A, null,
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);
        assertTrue(ValueProducerTable.shouldEmitShiftedProducer(requests));
    }

    @Test
    public void bindingProducerDispatch_filtersUnreferencedReadonlyBinding() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAlu(
                ResourceNode.A, null,
                AluOp.PLUS,
                ResourceNode.M, "m1",
                ResourceNode.M, "m2",
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);

        assertTrue(ValueProducerTable.shouldEmitBindingProducer(new MemKey.Binding("m1"), false, requests));
        assertFalse(ValueProducerTable.shouldEmitBindingProducer(new MemKey.Binding("m9"), false, requests));
        // Writable destination bindings are always retained.
        assertTrue(ValueProducerTable.shouldEmitBindingProducer(new MemKey.Binding("m9"), true, requests));
    }

    @Test
    public void bindingProducerDispatch_matchesByteOffsetBaseReference() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.multiByteAssign(
                "m1", false, 2,
                "m2", false, false, 2,
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);

        assertTrue(ValueProducerTable.shouldEmitBindingProducer(new MemKey.BindingOff("m2", 0), false, requests));
        assertTrue(ValueProducerTable.shouldEmitBindingProducer(new MemKey.BindingOff("m2", 1), false, requests));
    }

    @Test
    public void bindingProducerDispatch_keepsDerefMemOperandBindingForByteAluValueGoal() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.PLUS,
                new ValueSlot.Binding("aval"),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("m1"), new ValueSlot.Const(0)),
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);

        assertTrue(ValueProducerTable.referencedBindings(requests).contains("m1"));
        assertTrue(ValueProducerTable.shouldEmitBindingProducer(new MemKey.Binding("m1"), false, requests));
    }

    @Test
    public void compareBranchTerminator_emitsCmpThenBranchMacroEdge() {
        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitCompareBranchTerminator(
                "m2",
                false,
                BranchCond.NEQ,
                "!e+",
                Cpu6502Official.INSTANCE,
                edges);

        assertFalse(edges.isEmpty());
        FragmentEdge edge = edges.get(0);
        assertEquals(2, edge.ops().size());
        assertTrue(edge.ops().get(0) instanceof MicroOp.Cmp);
        assertTrue(edge.ops().get(1) instanceof MicroOp.Branch);
    }

    @Test
    public void compareBoolProducer_emitsApplicableEdge_forAccumulatorEqConstToMemory() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        ValueSlot.CompareResult compare = new ValueSlot.CompareResult(
                "EQ",
                new ValueSlot.Binding("aval"),
                new ValueSlot.Const(0),
                false);
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.M,
                "m1",
                compare,
                resources,
                Cpu6502Official.INSTANCE);

        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitCompareBoolProducers(goal.goalState(), Cpu6502Official.INSTANCE, edges);

        assertFalse(edges.isEmpty());
        assertTrue(edges.stream().anyMatch(edge -> edge.canTake(goal.startState())));
    }

    @Test
    public void compareBoolProducer_solvesUnsignedMemoryLessThanConstToMemory() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        ValueSlot.CompareResult compare = new ValueSlot.CompareResult(
                "LT",
                new ValueSlot.Binding("m2"),
                new ValueSlot.Const(7),
                false);
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.M,
                "m1",
                compare,
                resources,
                Cpu6502Official.INSTANCE);

        assertNotNull(FragmentAStarSolver.solveGoal(goal));
    }

    @Test
    public void multiByteCarryChainStep_emitsLdaAluStaForHigherByte() {
        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitMultiByteCarryChainStep(
                "m1",
                "m2",
                1,
                AluOp.PLUS,
                false,
                Cpu6502Official.INSTANCE,
                edges);

        assertFalse(edges.isEmpty());
        FragmentEdge edge = edges.get(0);
        assertEquals(3, edge.ops().size());
        assertTrue(edge.ops().get(0) instanceof MicroOp.Load);
        assertTrue(edge.ops().get(1) instanceof MicroOp.Adc);
        assertTrue(edge.ops().get(2) instanceof MicroOp.Store);
    }

    @Test
    public void multiByteEqShortCircuit_emitsCompareBranchChain() {
        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitMultiByteEqShortCircuit(
                "m1",
                "m2",
                2,
                "!done+",
                false,
                Cpu6502Official.INSTANCE,
                edges);

        assertFalse(edges.isEmpty());
        FragmentEdge edge = edges.get(0);
        assertEquals(5, edge.ops().size()); // lda/cmp/bne/lda/cmp for width=2
        assertTrue(edge.ops().get(0) instanceof MicroOp.Load);
        assertTrue(edge.ops().get(1) instanceof MicroOp.Cmp);
        assertTrue(edge.ops().get(2) instanceof MicroOp.Branch);
        assertTrue(edge.ops().get(3) instanceof MicroOp.Load);
        assertTrue(edge.ops().get(4) instanceof MicroOp.Cmp);
    }

    @Test
    public void nestedIndexedPlusMacroProducer_emitsApplicableEdge_forDirectLeftComputedRightShape() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.PLUS,
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval")),
                new ValueSlot.IndexedLoad(
                        new ValueSlot.Binding("z2"),
                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z3"), new ValueSlot.Binding("yval"))),
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);
        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitNestedIndexedPlusMacroProducers(
                requests,
                Cpu6502Official.INSTANCE,
                goal.goalState(),
                new ScratchSlot(0, 1),
                edges);

        assertFalse(edges.isEmpty());
        assertTrue(edges.stream().anyMatch(edge -> edge.canTake(goal.startState())));
    }

    @Test
    public void nestedIndexedLoadMacroProducer_emitsApplicableEdge_forNestedQConstIndexedLoad() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        ValueSlot qPointer = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Const(1)));
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                new ValueSlot.IndexedLoad(qPointer, new ValueSlot.Binding("yval")),
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);
        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitNestedIndexedLoadMacroProducers(
                requests,
                Cpu6502Official.INSTANCE,
                goal.goalState(),
                new ScratchSlot(0, 1),
                new ScratchSlot(1, 2),
                edges);

        assertFalse(edges.isEmpty());
        assertTrue(edges.stream().anyMatch(edge -> edge.canTake(goal.startState())));
    }

    @Test
    public void nestedIndexedLoadMacroProducer_emitsApplicableEdge_forNestedQIndexedPointerLoad() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        ValueSlot qPointer = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(1)));
        ValueSlot nestedPointer = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(qPointer, new ValueSlot.Binding("yval")),
                new ValueSlot.IndexedLoad(qPointer, new ValueSlot.Result(AluOp.PLUS, new ValueSlot.Binding("yval"), new ValueSlot.Const(1))));
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                new ValueSlot.IndexedLoad(nestedPointer, new ValueSlot.Binding("xval")),
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);
        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitNestedIndexedLoadMacroProducers(
                requests,
                Cpu6502Official.INSTANCE,
                goal.goalState(),
                new ScratchSlot(0, 1),
                new ScratchSlot(1, 2),
                edges);

        assertFalse(edges.isEmpty());
        assertTrue(edges.stream().anyMatch(edge -> edge.canTake(goal.startState())));
    }

    @Test
    public void nestedIndexedPlusMacroProducer_emitsApplicableEdge_forDoubleComputedShape() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.PLUS,
                new ValueSlot.IndexedLoad(
                        new ValueSlot.Binding("z1"),
                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z2"), new ValueSlot.Binding("yval"))),
                new ValueSlot.IndexedLoad(
                        new ValueSlot.Binding("z3"),
                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z4"), new ValueSlot.Binding("yval"))),
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);
        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitNestedIndexedPlusMacroProducers(
                requests,
                Cpu6502Official.INSTANCE,
                goal.goalState(),
                new ScratchSlot(0, 1),
                edges);

        assertFalse(edges.isEmpty());
        assertTrue(edges.stream().anyMatch(edge -> edge.canTake(goal.startState())));
    }

    @Test
    public void nestedIndexedAluMacroProducer_emitsApplicableEdge_forAccumulatorComputedBorShape() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.OR,
                new ValueSlot.Binding("aval"),
                new ValueSlot.IndexedLoad(
                        new ValueSlot.Binding("c1"),
                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval"))),
                resources,
                Cpu6502Official.INSTANCE);

        Set<ValueProducerTable.ProducerRequest> requests =
                ValueProducerTable.collectRequests(goal.startState(), goal);
        ArrayList<FragmentEdge> edges = new ArrayList<>();
        ValueProducerTable.emitNestedIndexedAluMacroProducers(
                requests,
                Cpu6502Official.INSTANCE,
                goal.goalState(),
                new ScratchSlot(0, 1),
                new ScratchSlot(1, 2),
                edges);

        assertFalse(edges.isEmpty());
        assertTrue(edges.stream().anyMatch(edge -> edge.canTake(goal.startState())));
    }

    @Test
    public void edgeProvider_emitsGoalReachingEdge_forDoubleComputedBorShape() {
        ResourceSet resources = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        FragmentGoal goal = FragmentGoal.byteAluValue(
                ResourceNode.A,
                null,
                AluOp.OR,
                new ValueSlot.IndexedLoad(
                        new ValueSlot.Binding("c1"),
                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("c2"))),
                new ValueSlot.IndexedLoad(
                        new ValueSlot.Binding("c3"),
                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("c4"))),
                resources,
                Cpu6502Official.INSTANCE);

        FragmentEdgeProvider provider = new FragmentEdgeProvider();
        var edges = provider.outgoing(goal.startState(), goal, new ScratchAllocator());

        assertTrue(edges.stream()
                        .filter(edge -> edge.canTake(goal.startState()))
                        .map(edge -> edge.apply(goal.startState()))
                        .anyMatch(state -> state.satisfies(goal.goalState())),
                "Expected at least one emitted edge to satisfy the double-computed BOR goal in one step");
    }
}


