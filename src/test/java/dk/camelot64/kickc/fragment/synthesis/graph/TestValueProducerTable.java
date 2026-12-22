package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Producer demand, registry dispatch and complete instruction sequences.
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
        assertTrue(ValueProducerTable.needsKind(requests, ValueProducerTable.ProducerKind.SHIFTED));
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
        var cpu = Cpu6502Official.INSTANCE;
        FragmentGoal goal = FragmentGoal.byteCompareBranch(new ValueSlot.Binding("aval"),
                new ValueSlot.Binding("m2"), "NEQ", false, BranchCond.NEQ, ResourceSetFactory.from(cpu), cpu);
        FragmentEdge edge = applicable(goal, "branch.byte");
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

        FragmentEdge edge = applicable(goal, "compare.boolean");
        assertTrue(edge.apply(goal.startState()).satisfies(goal.goalState()));
    }

    private static FragmentEdge applicable(FragmentGoal goal, String rule) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator()).stream()
                .filter(edge -> rule.equals(edge.ruleName()) && edge.canTake(goal.startState()))
                .findFirst().orElseThrow();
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
        var cpu = Cpu6502Official.INSTANCE;
        FragmentGoal goal = FragmentGoal.multiByteAlu("m1", false, "m1", false, "m2", false,
                false, 2, AluOp.PLUS, ResourceSetFactory.from(cpu), cpu);
        var ops = applicable(goal, "wide.alu").ops();
        assertEquals(1, ops.stream().filter(MicroOp.Clc.class::isInstance).count());
        assertTrue(ops.get(ops.size() - 3) instanceof MicroOp.Load);
        assertTrue(ops.get(ops.size() - 2) instanceof MicroOp.Adc);
        assertTrue(ops.get(ops.size() - 1) instanceof MicroOp.Store);
    }

    @Test
    public void multiByteEqShortCircuit_emitsCompareBranchChain() {
        var cpu = Cpu6502Official.INSTANCE;
        FragmentGoal goal = FragmentGoal.multiByteCompareBranch("m1", false, "m2", false, false,
                2, "EQ", false, BranchCond.EQ, ResourceSetFactory.from(cpu), cpu);
        FragmentEdge edge = applicable(goal, "wide.compare");
        assertEquals(new MicroOp.Branch(BranchCond.NEQ, "!e+"), edge.ops().get(2));
        assertEquals(new MicroOp.Branch(BranchCond.EQ, "{la1}"), edge.ops().get(5));
        assertTrue(edge.ops().get(0) instanceof MicroOp.Load);
        assertTrue(edge.ops().get(1) instanceof MicroOp.Cmp);
        assertTrue(edge.ops().get(2) instanceof MicroOp.Branch);
        assertTrue(edge.ops().get(3) instanceof MicroOp.Load);
        assertTrue(edge.ops().get(4) instanceof MicroOp.Cmp);
    }

    @Test
    public void registeredPlusSavesDirectOperandBeforeComputingIndex() {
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

        var edge = computedEdge(goal);
        var after = edge.apply(goal.startState());
        var left = ((ValueSlot.Result) goal.goalState().get(ResourceNode.A)).left();
        assertEquals(left, after.getMem(new MemKey.Scratch(new ScratchSlot(0, 1))));
        assertFalse(edge.canTake(goal.startState().withRegister(ResourceNode.Y, new ValueSlot.Const(0))));
    }

    @Test
    public void registeredProducersSolveNestedQConstIndexedLoad() {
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

        FragmentSolution solution = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(solution);
        MachineState state = goal.startState();
        for (FragmentEdge edge : solution.edges()) {
            assertTrue(edge.canTake(state));
            state = edge.apply(state);
        }
        assertEquals(qPointer, state.getMem(new MemKey.ScratchPtr(new ScratchSlot(2, 2))));
        assertTrue(state.satisfies(goal.goalState()));
    }

    @Test
    public void registeredProducersSolveNestedQIndexedPointerLoad() {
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

        FragmentSolution solution = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(solution);
        MachineState state = goal.startState();
        for (FragmentEdge edge : solution.edges()) {
            assertTrue(edge.canTake(state));
            state = edge.apply(state);
        }
        assertEquals(nestedPointer, state.getMem(new MemKey.ScratchPtr(new ScratchSlot(2, 2))));
        assertTrue(state.satisfies(goal.goalState()));
    }

    @Test
    public void registeredPlusReadsBothIndicesBeforeReplacingY() {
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

        var edge = computedEdge(goal);
        var after = edge.apply(goal.startState());
        var index = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z4"), new ValueSlot.Binding("yval"));
        assertEquals(index, after.get(ResourceNode.Y));
        assertEquals(index, after.getMem(new MemKey.Scratch(new ScratchSlot(0, 1))));
        int transfer = edge.ops().indexOf(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
        assertTrue(transfer > 0);
        var beforeTransfer = edge.ops().subList(0, transfer);
        assertTrue(beforeTransfer.contains(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z2"))));
        assertTrue(beforeTransfer.contains(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z4"))));
    }

    @Test
    public void registeredOrPreservesCarryAndRequiresOriginalAccumulator() {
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

        var edge = computedEdge(goal);
        var after = edge.apply(goal.startState().withCarry(CarryState.SET));
        assertEquals(CarryState.SET, after.carry());
        assertEquals(new ValueSlot.Binding("aval"), after.getMem(new MemKey.Scratch(new ScratchSlot(0, 1))));
        assertFalse(edge.canTake(goal.startState().withRegister(ResourceNode.A, new ValueSlot.Const(1))));
    }

    private static FragmentEdge computedEdge(FragmentGoal goal) {
        var start = goal.startState();
        return new FragmentEdgeProvider().outgoing(start, goal, new ScratchAllocator()).stream()
                .filter(edge -> edge.canTake(start) && edge.apply(start).satisfies(goal.goalState()))
                .findFirst().orElseThrow();
    }

    @Test
    void computedIndexUsesDeclaredAddressModesAndIndependentImmediateBindings() {
        var cpu = Cpu6502Official.INSTANCE;
        var index = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Binding("c2"));
        var left = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), index);
        for (AluOp op : AluOp.values()) {
            var goal = FragmentGoal.byteAluValue(ResourceNode.A, null, op, left,
                    new ValueSlot.Binding("c3"), ResourceSetFactory.from(cpu), cpu);
            var edge = computedEdge(goal);
            var after = edge.apply(goal.startState().withCarry(CarryState.SET));
            assertEquals(index, after.get(ResourceNode.Y));
            assertTrue(edge.ops().contains(new MicroOp.LoadImm(RegisterId.Y, "#{c2}")));
            assertTrue(edge.ops().contains(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY("c1"))));
            assertTrue(edge.ops().contains(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z1"))));
            assertTrue(edge.ops().contains(op.toMicroOp(Addr.imm("#{c3}"))));
            assertEquals(op.requiredCarry() == null ? CarryState.SET : CarryState.UNKNOWN, after.carry());
            assertFalse(edge.canTake(goal.startState().withMem(new MemKey.Binding("z1"), new ValueSlot.Const(1))));
        }
    }

    @Test
    void computedIndexKeepsSubtractionOperandsInOrder() {
        var cpu = Cpu6502Official.INSTANCE;
        var y = new ValueSlot.Binding("yval");
        var index = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), y);
        var computed = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), index);
        ValueSlot[] others = {new ValueSlot.Binding("aval"), new ValueSlot.Binding("z2"),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z3"), y)};
        for (var other : others) {
            for (boolean first : new boolean[]{true, false}) {
                var goal = FragmentGoal.byteAluValue(ResourceNode.A, null, AluOp.MINUS,
                        first ? computed : other, first ? other : computed, ResourceSetFactory.from(cpu), cpu);
                var edge = computedEdge(goal);
                assertEquals(index, edge.apply(goal.startState()).get(ResourceNode.Y));
                if (!first) assertEquals(new MicroOp.Sbc(new Addr.AbsIdxY("c1")),
                        edge.ops().get(edge.ops().size() - 1));
            }
        }
    }

    @Test
    void subtractionConsumesOriginalYBeforeLoadingSecondIndex() {
        var cpu = Cpu6502Official.INSTANCE;
        var leftIndex = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval"));
        var rightIndex = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z2"), new ValueSlot.Binding("c3"));
        var left = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), leftIndex);
        var right = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c2"), rightIndex);
        var goal = FragmentGoal.byteAluValue(ResourceNode.A, null, AluOp.MINUS, left, right,
                ResourceSetFactory.from(cpu), cpu);
        var edge = computedEdge(goal);
        var after = edge.apply(goal.startState());
        assertEquals(left, after.getMem(new MemKey.Scratch(new ScratchSlot(0, 1))));
        assertEquals(rightIndex, after.get(ResourceNode.Y));
        assertEquals(new MicroOp.Sbc(new Addr.AbsIdxY("c2")), edge.ops().get(edge.ops().size() - 1));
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


