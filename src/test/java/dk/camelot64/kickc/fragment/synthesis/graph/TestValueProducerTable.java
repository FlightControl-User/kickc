package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
}


