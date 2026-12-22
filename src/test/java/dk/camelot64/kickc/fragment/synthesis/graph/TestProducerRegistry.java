package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestProducerRegistry {

    private static final Cpu65xx CPU = TargetCpu.MOS6502.getCpu65xx();
    private static final ValueSlot.Binding PTR = new ValueSlot.Binding("z1");
    private static final ValueSlot.Binding X = new ValueSlot.Binding("xval");

    private static FragmentGoal load(ValueSlot index, Cpu65xx cpu) {
        return FragmentGoal.byteAssignValue(ResourceNode.A, null, new ValueSlot.IndexedLoad(PTR, index),
                ResourceSetFactory.from(cpu), cpu);
    }

    private static List<FragmentEdge> edges(FragmentGoal goal) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator());
    }

    @Test
    void indexPreparationOverwritesYAndScratch() {
        FragmentGoal goal = load(X, CPU);
        MachineState start = goal.startState().withRegister(ResourceNode.Y, new ValueSlot.Const(99))
                .withCarry(CarryState.SET);
        FragmentEdge staged = edges(goal).stream().filter(e -> e.canTake(start))
                .filter(e -> e.ops().contains(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z1"))))
                .findFirst().orElseThrow();
        MachineState after = staged.apply(start);
        assertEquals(X, after.get(ResourceNode.X));
        assertEquals(X, after.get(ResourceNode.Y));
        assertEquals(X, after.getMem(new MemKey.Scratch(new ScratchSlot(0, 1))));
        assertEquals(CarryState.SET, after.carry());
        assertTrue(after.satisfies(goal.goalState()));
        assertFalse(FragmentGraphPolicy.withProtected(ResourceNode.Y).allow(staged));
        assertTrue(ValueProducerTable.collectRequests(after, goal).isEmpty());
    }

    @Test
    void useUnindexedIndirectOnlyWhenCpuSupportsIt() {
        ValueSlot zero = new ValueSlot.Const(0);
        FragmentGoal nmos = load(zero, CPU);
        FragmentGoal cmos = load(zero, TargetCpu.WDC65C02.getCpu65xx());
        MicroOp direct = new MicroOp.Load(RegisterId.A, new Addr.ZpInd("z1"));
        assertTrue(edges(nmos).stream().noneMatch(e -> e.ops().contains(direct)));
        assertEquals(List.of(direct), FragmentAStarSolver.solveGoal(cmos).sequence().getOps());
        FragmentSolution selected = FragmentAStarSolver.solveGoal(nmos);
        assertNotNull(selected);
        assertTrue(selected.sequence().getOps().contains(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z1"))));
    }

    @Test
    void operationEffectsComeFromTheSameSequenceThatIsLowered() {
        ValueSlot.Binding left = new ValueSlot.Binding("aval");
        MachineState input = load(X, CPU).startState().withRegister(ResourceNode.A, left).withCarry(CarryState.SET);
        Addr scratch = new Addr.ZpScratch(new ScratchSlot(0, 1));
        for (AluOp op : AluOp.values()) {
            MicroOps.Builder builder = MicroOps.builder(CPU)
                    .add(new MicroOp.Store(RegisterId.X, scratch))
                    .add(new MicroOp.Load(RegisterId.Y, scratch));
            assertTrue(op.appendTo(builder, new Addr.ZpIndY("z1"), CPU));
            MachineState result = FragmentTransitions.apply(input, builder.build());
            assertEquals(X, result.get(ResourceNode.Y));
            assertEquals(new ValueSlot.Result(op, left, new ValueSlot.IndexedLoad(PTR, X)), result.get(ResourceNode.A));
            assertEquals(op.requiredCarry() == null ? CarryState.SET : CarryState.UNKNOWN, result.carry());
        }
    }

    @Test
    void nestedPointerLoadRequiresOriginalIndexBeforeAndAfterPreparation() {
        var base = new ValueSlot.Binding("c1");
        var y = new ValueSlot.Binding("yval");
        var pointer = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
        var goal = FragmentGoal.byteAssignValue(ResourceNode.A, null, new ValueSlot.IndexedLoad(pointer, y),
                ResourceSetFactory.from(CPU), CPU);
        var start = goal.startState();
        FragmentSolution load = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(load);
        assertTrue(load.sequence().getOps().stream().noneMatch(op -> op instanceof MicroOp.Push || op instanceof MicroOp.Pull));
        var changedY = ValueSlotAlgebra.applyDelta(y, 1);
        assertFalse(canFinishInOneEdge(goal, start.withRegister(ResourceNode.Y, changedY)));

        var prepared = edges(goal).stream().filter(edge -> edge.canTake(start))
                .map(edge -> edge.apply(start))
                .filter(state -> state.memKeys().stream().anyMatch(key ->
                        key instanceof MemKey.ScratchPtr && pointer.equals(state.getMem(key))))
                .filter(state -> y.equals(state.get(ResourceNode.Y)) && !state.satisfies(goal.goalState()))
                .findFirst().orElseThrow();
        assertTrue(canFinishInOneEdge(goal, prepared));
        assertFalse(canFinishInOneEdge(goal, prepared.withRegister(ResourceNode.Y, changedY)));
    }

    private static boolean canFinishInOneEdge(FragmentGoal goal, MachineState state) {
        return new FragmentEdgeProvider().outgoing(state, goal, new ScratchAllocator()).stream()
                .anyMatch(edge -> edge.canTake(state) && edge.apply(state).satisfies(goal.goalState()));
    }

    @Test
    void demandDropsCompletedDestinationAndRestoresItWhenClobbered() {
        var read = new ValueSlot.IndexedLoad(PTR, new ValueSlot.Binding("yval"));
        var literal = new ValueSlot.Const(7);
        var goal = FragmentGoal.byteAssignValuePair(ResourceNode.A, null, read, ResourceNode.X, null, literal,
                ResourceSetFactory.from(CPU), CPU);
        var start = goal.startState();
        var initial = FragmentEdgeProvider.Demand.from(start, goal);
        assertTrue(initial.requests().containsAll(ValueProducerTable.requestsFor(read)));
        var loaded = start.withRegister(ResourceNode.A, read);
        var remaining = FragmentEdgeProvider.Demand.from(loaded, goal);
        assertNotEquals(initial, remaining);
        assertEquals(ValueProducerTable.requestsFor(literal), remaining.requests());
        var candidates = new FragmentEdgeProvider().candidates(remaining, goal, new ScratchAllocator());
        var indexedLoad = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY("z1"));
        assertTrue(edges(goal).stream().anyMatch(edge -> edge.ops().contains(indexedLoad)));
        assertFalse(candidates.stream().anyMatch(edge -> edge.ops().contains(indexedLoad)));
        var done = loaded.withRegister(ResourceNode.X, literal);
        assertTrue(FragmentEdgeProvider.Demand.from(done, goal).requests().isEmpty());
        assertEquals(ValueProducerTable.requestsFor(read),
                FragmentEdgeProvider.Demand.from(done.withRegister(ResourceNode.A, literal), goal).requests());
    }

    @Test
    void registeredEdgesHaveStableUniqueNamesAndDeterministicOrder() {
        var names = ProducerRegistry.names();
        var goal = load(X, CPU);
        var first = edges(goal).stream().map(FragmentEdge::ruleName).toList();
        assertTrue(first.contains("indexed.load"));
        assertTrue(names.containsAll(first));
        assertEquals(first, edges(goal).stream().map(FragmentEdge::ruleName).toList());
        assertEquals(java.util.Set.of(ShiftOp.values()), ProducerRegistry.SHIFTS.keySet());
    }

    @Test
    void addressBaseIsNotLoadedAsAnIndependentByteUnlessAlsoRequested() {
        assertFalse(edges(load(X, CPU)).stream().anyMatch(e -> e.ruleName().equals("binding.load")));
        var read = new ValueSlot.IndexedLoad(PTR, X);
        var goal = FragmentGoal.byteAluValue(ResourceNode.A, null, AluOp.XOR, read, PTR,
                ResourceSetFactory.from(CPU), CPU);
        assertTrue(edges(goal).stream().anyMatch(e -> e.ruleName().equals("binding.load")));
        var xor = edges(goal).stream().filter(e -> e.ruleName().equals("binding.alu")).findFirst().orElseThrow();
        assertFalse(xor.canTake(goal.startState().withRegister(ResourceNode.A, X)));
        var ready = goal.startState().withRegister(ResourceNode.A, read);
        assertTrue(xor.canTake(ready));
        assertTrue(xor.apply(ready).satisfies(goal.goalState()));
    }

    @Test
    void shiftCandidatesStopAtTheRequestedCount() {
        var input = new ValueSlot.Binding("aval");
        var goal = FragmentGoal.byteShiftValue(ResourceNode.A, null, ShiftOp.ASL, 2, input,
                ResourceSetFactory.from(CPU), CPU);
        var shifts = edges(goal).stream().filter(e -> e.ruleName().equals("shift.accumulator")).toList();
        var legal = shifts.stream().filter(e -> e.canTake(goal.startState())).toList();
        assertEquals(1, legal.size());
        var step = legal.get(0);
        var once = step.apply(goal.startState());
        assertTrue(step.canTake(once));
        var done = step.apply(once);
        assertTrue(done.satisfies(goal.goalState()));
        assertTrue(shifts.stream().noneMatch(e -> e.canTake(done)));
    }

    @Test
    void doubleIsOnlyOfferedForAnExplicitEqualOperandSubexpression() {
        var input = new ValueSlot.Binding("aval");
        var twice = new ValueSlot.Result(AluOp.PLUS, input, input);
        var goal = FragmentGoal.byteAluValue(ResourceNode.A, null, AluOp.XOR, twice,
                new ValueSlot.Const(0x55), ResourceSetFactory.from(CPU), CPU);
        var step = edges(goal).stream().filter(e -> e.ruleName().equals("alu.double")).findFirst().orElseThrow();
        assertTrue(step.canTake(goal.startState()));
        assertEquals(List.of(new MicroOp.Asl(Addr.acc())), step.ops());
        assertEquals(twice, step.apply(goal.startState()).get(ResourceNode.A));
        assertEquals(List.of(new MicroOp.Asl(Addr.acc()), new MicroOp.Eor(Addr.imm(0x55))),
                FragmentAStarSolver.solveGoal(goal).sequence().getOps());

        var sum = FragmentGoal.byteAluValue(ResourceNode.A, null, AluOp.PLUS, input, X,
                ResourceSetFactory.from(CPU), CPU);
        assertFalse(edges(sum).stream().anyMatch(e -> e.ruleName().equals("alu.double")));
    }

    @Test
    void loadOnlyDemandDoesNotProposeAccumulatorArithmetic() {
        FragmentGoal goal = load(X, CPU);
        assertTrue(edges(goal).stream().flatMap(e -> e.ops().stream()).noneMatch(
                op -> op instanceof MicroOp.Adc || op instanceof MicroOp.Sbc || op instanceof MicroOp.Ora));
    }
}
