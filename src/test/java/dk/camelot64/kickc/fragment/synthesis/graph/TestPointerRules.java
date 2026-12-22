package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dk.camelot64.kickc.fragment.microop.RegisterId.A;
import static dk.camelot64.kickc.fragment.microop.RegisterId.X;
import static dk.camelot64.kickc.fragment.microop.RegisterId.Y;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestPointerRules {

    private static final Cpu65xx CPU = TargetCpu.MOS6502.getCpu65xx();
    private static final ScratchSlot PTR = new ScratchSlot(2, 2);
    private static final ScratchSlot SRC = new ScratchSlot(3, 2);
    private static final ValueSlot.Binding ACC = new ValueSlot.Binding("aval");
    private static final ValueSlot.Binding INDEX = new ValueSlot.Binding("yval");

    private static ValueSlot.WordValue address(String name) {
        var base = new ValueSlot.Binding(name);
        return new ValueSlot.WordValue(new ValueSlot.ByteOf(base, 0), new ValueSlot.ByteOf(base, 1));
    }

    private static ProducerRegistry.Context context(FragmentGoal goal) {
        return new ProducerRegistry.Context(FragmentEdgeProvider.Demand.from(goal.startState(), goal),
                goal, new ScratchAllocator());
    }

    @Test
    void constantAddressUsesImmediateBytesAndPreservesCarrierOrder() {
        var word = address("c1");
        var goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(PTR, word, INDEX, Y, ACC,
                ResourceSetFactory.from(CPU), CPU);
        var ctx = context(goal);
        PointerRules.prepare(ctx, new MemKey.Binding("c1"), false);
        assertEquals(List.of(new MicroOp.LoadImm(A, "#<{c1}"), new MicroOp.Push(A),
                        new MicroOp.LoadImm(X, "#<{c1}"), new MicroOp.LoadImm(Y, "#<{c1}")),
                ctx.out().stream().map(e -> e.ops().get(0)).toList());
        FragmentEdge preserve = ctx.out().get(1);
        assertTrue(preserve.ops().contains(new MicroOp.LoadImm(A, "#>{c1}")));
        MachineState start = goal.startState();
        assertTrue(preserve.canTake(start));
        assertFalse(preserve.canTake(start.withRegister(ResourceNode.A, ValueSlot.UNKNOWN)));
        MachineState prepared = preserve.apply(start);
        assertEquals(ACC, prepared.get(ResourceNode.A));
        assertPointer(prepared, PTR, word);

        PointerRules.store(ctx);
        FragmentEdge store = ctx.out().get(4);
        assertFalse(store.canTake(start));
        assertFalse(store.canTake(prepared.withRegister(ResourceNode.Y, new ValueSlot.Const(1))));
        assertTrue(store.canTake(prepared));
        assertTrue(store.apply(prepared).satisfies(goal.goalState()));
    }

    @Test
    void directLoadAndStoreAvoidScratchWhileCheckingTheWholeAddress() {
        for (String name : List.of("z1", "c1")) {
            var word = address(name);
            Addr addr = name.equals("z1") ? new Addr.ZpIndY(name) : new Addr.AbsIdxY(name);
            var load = FragmentGoal.byteAssignValue(ResourceNode.A, null,
                    new ValueSlot.IndexedLoad(word, INDEX), ResourceSetFactory.from(CPU), CPU);
            var store = FragmentGoal.byteStoreIndirectIndexedViaScratch(PTR, word, INDEX, Y, ACC,
                    ResourceSetFactory.from(CPU), CPU);
            assertEquals(List.of(new MicroOp.Load(A, addr)), FragmentAStarSolver.solveGoal(load).sequence().getOps());
            assertEquals(List.of(new MicroOp.Store(A, addr)), FragmentAStarSolver.solveGoal(store).sequence().getOps());

            var ctx = context(store);
            PointerRules.directStore(ctx);
            MachineState start = store.startState();
            FragmentEdge edge = ctx.out().stream().filter(e -> e.canTake(start)).findFirst().orElseThrow();
            assertFalse(edge.canTake(start.withRegister(ResourceNode.A, new ValueSlot.Const(0))));
            assertFalse(edge.canTake(start.withRegister(ResourceNode.Y, new ValueSlot.Const(0))));
            assertFalse(edge.canTake(start.withMem(new MemKey.BindingOff(name, 1), new ValueSlot.Const(0))));
            MachineState after = edge.apply(start);
            assertTrue(after.satisfies(store.goalState()));
            assertEquals(ValueSlot.UNKNOWN, after.getMem(new MemKey.ScratchPtr(PTR)));
        }
    }

    @Test
    void nativeUnindexedIndirectStoreRequiresCpuSupport() {
        var zero = new ValueSlot.Const(0);
        MicroOp direct = new MicroOp.Store(A, new Addr.ZpInd("z1"));
        for (TargetCpu target : List.of(TargetCpu.MOS6502, TargetCpu.WDC65C02)) {
            Cpu65xx cpu = target.getCpu65xx();
            var goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(PTR, address("z1"), zero, Y, ACC,
                    ResourceSetFactory.from(cpu), cpu);
            var ops = FragmentAStarSolver.solveGoal(goal).sequence().getOps();
            if (target == TargetCpu.MOS6502)
                assertEquals(List.of(new MicroOp.LoadImm(Y, "#0"), new MicroOp.Store(A, new Addr.ZpIndY("z1"))), ops);
            else assertEquals(List.of(direct), ops);
        }
    }

    @Test
    void scratchLoadRequiresBothPointerAndIndex() {
        var word = address("m1");
        var goal = FragmentGoal.byteAssignValue(ResourceNode.A, null,
                new ValueSlot.IndexedLoad(word, INDEX), ResourceSetFactory.from(CPU), CPU);
        var ctx = context(goal);
        PointerRules.load(ctx);
        FragmentEdge load = ctx.out().get(0);
        MachineState prepared = FragmentTransitions.withPointer(goal.startState(), PTR, word);
        assertFalse(load.canTake(goal.startState()));
        assertFalse(load.canTake(prepared.withRegister(ResourceNode.Y, ValueSlot.UNKNOWN)));
        assertTrue(load.canTake(prepared));
        assertTrue(load.apply(prepared).satisfies(goal.goalState()));
    }

    @Test
    void memoryCopyStagesBothPointersAndBranchesBeforeReadingWithZeroCount() {
        var zero = new ValueSlot.Const(0);
        var dst = address("m1");
        var src = address("m2");
        var goal = FragmentGoal.memcpyIndirectIndexedViaScratch(PTR, SRC, Y, dst, zero, src, zero,
                new ValueSlot.Binding("z3"), ResourceSetFactory.from(CPU), CPU);
        var ctx = context(goal);
        IndirectMemoryRules.emit(ctx);
        assertEquals(1, ctx.out().size());
        FragmentEdge edge = ctx.out().get(0);
        List<MicroOp> ops = edge.ops();
        int countLoad = ops.indexOf(new MicroOp.Load(X, Addr.zp("z3")));
        assertTrue(countLoad >= 0);
        assertEquals(new MicroOp.Branch(BranchCond.EQ, "!e+"), ops.get(countLoad + 1));
        assertTrue(ops.indexOf(new MicroOp.Load(A, new Addr.ZpScratchIndIdx(SRC, Y))) > countLoad + 1);
        assertTrue(ops.contains(new MicroOp.Store(A, new Addr.ZpScratchIndIdx(PTR, Y))));
        assertTrue(edge.canTake(goal.startState()));
        MachineState after = edge.apply(goal.startState());
        assertPointer(after, PTR, dst);
        assertPointer(after, SRC, src);
        assertTrue(after.satisfies(goal.goalState()));
    }

    @Test
    void wordCountAdvancesOnlyPrivatePointersAndInvalidatesTheirHighBytes() {
        var zero = new ValueSlot.Const(0);
        var dst = address("c1");
        var src = address("z1");
        var goal = FragmentGoal.memcpyIndirectIndexedViaScratch(PTR, SRC, Y, dst, zero, src, zero,
                address("c2"), ResourceSetFactory.from(CPU), CPU);
        var ctx = context(goal);
        IndirectMemoryRules.emit(ctx);
        assertEquals(1, ctx.out().size());
        FragmentEdge edge = ctx.out().get(0);
        assertTrue(edge.ops().contains(new MicroOp.Load(X, Addr.imm("#>{c2}"))));
        assertTrue(edge.ops().contains(new MicroOp.Load(X, Addr.imm("#<{c2}"))));
        MachineState before = FragmentTransitions.withPointer(goal.startState(), PTR, dst);
        before = FragmentTransitions.withPointer(before, SRC, src);
        assertTrue(edge.canTake(before));
        MachineState after = edge.apply(before);
        assertTrue(after.satisfies(goal.goalState()));
        for (ScratchSlot slot : List.of(PTR, SRC)) {
            assertTrue(edge.ops().contains(new MicroOp.Inc(new Addr.ZpScratchOff(slot, 1))));
            assertEquals(before.getMem(new MemKey.Scratch(slot)), after.getMem(new MemKey.Scratch(slot)));
            assertEquals(ValueSlot.UNKNOWN, after.getMem(new MemKey.ScratchOff(slot, 1)));
            assertEquals(ValueSlot.UNKNOWN, after.getMem(new MemKey.ScratchPtr(slot)));
        }
        assertEquals(src.hi(), after.getMem(new MemKey.BindingOff("z1", 1)));
    }

    @Test
    void memcpyAcceptsWordOperandsWithoutTruncatingUnsupportedWidthsOrRegisters() {
        String prefix = "_deref_pvoc1=_deref_pvoz1_memcpy_";
        for (String size : List.of("vwuc2", "vwum2", "vwuz2"))
            assertNotNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(prefix + size), TargetCpu.MOS6502), size);
        for (String size : List.of("vduc2", "vwuxx"))
            assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(prefix + size), TargetCpu.MOS6502), size);
    }

    private static void assertPointer(MachineState state, ScratchSlot ptr, ValueSlot.WordValue word) {
        assertEquals(word.lo(), state.getMem(new MemKey.Scratch(ptr)));
        assertEquals(word.hi(), state.getMem(new MemKey.ScratchOff(ptr, 1)));
        assertEquals(word, state.getMem(new MemKey.ScratchPtr(ptr)));
    }
}
