package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.function.UnaryOperator;

import static dk.camelot64.kickc.fragment.microop.RegisterId.A;
import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercise the public edge boundary. The supplied transition describes value changes only. */
class TestFlagEdges {
    private static final FlagState INITIAL = new FlagState(SET, CLEAR, SET, SET, CLEAR, SET, UNKNOWN);
    private static final MachineState START = MachineState.empty().withFlags(INITIAL);

    private static FragmentEdge edge(UnaryOperator<MachineState> values, MicroOp... ops) {
        return new FragmentEdge(s -> true, values, MicroOps.of(TargetCpu.MOS6502.getCpu65xx(), ops));
    }

    private static FragmentEdge status(MicroOp... ops) {
        return edge(UnaryOperator.identity(), ops);
    }

    private static FragmentEdge accumulator(ValueSlot result, MicroOp... ops) {
        return edge(s -> s.withRegister(ResourceNode.A, result), ops);
    }

    @Test
    void explicitChangesLeaveUnrelatedStatusIntactAcrossEdges() {
        var changed = status(new MicroOp.Sed(), new MicroOp.Cli(), new MicroOp.Clv()).apply(START);
        assertEquals(new FlagState(SET, CLEAR, SET, CLEAR, SET, CLEAR, UNKNOWN), changed.flags());
        var binary = status(new MicroOp.Cld(), new MicroOp.Sei()).apply(changed);
        assertEquals(new FlagState(SET, CLEAR, SET, CLEAR, CLEAR, SET, UNKNOWN), binary.flags());
        var clear = status(new MicroOp.Clc()).apply(binary);
        assertEquals(CarryState.CLEAR, clear.carry());
        assertEquals(binary, status(new MicroOp.Sec()).apply(clear));
        assertEquals(INITIAL, START.flags());
    }

    @Test
    void pushAndPullRestoreTheSavedStatusAcrossEdges() {
        var saved = status(new MicroOp.PushFlags()).apply(START);
        assertNotEquals(START, saved);
        assertEquals(START.flags(), saved.flags());
        var changed = status(new MicroOp.Sed(), new MicroOp.Cli(), new MicroOp.Clv(), new MicroOp.Clc()).apply(saved);
        var loaded = accumulator(new ValueSlot.Const(0), new MicroOp.LoadImm(A, "#0")).apply(changed);
        assertEquals(SET, loaded.flags().z());
        var restored = status(new MicroOp.PullFlags()).apply(loaded);
        assertEquals(START.withRegister(ResourceNode.A, new ValueSlot.Const(0)), restored);
    }

    @Test
    void loadAndShiftProduceDistinctSignZeroAndCarryFacts() {
        var high = new ValueSlot.Const(0x80);
        var zero = new ValueSlot.Const(0);
        var before = START.withFlags(INITIAL.nz(zero, 8)).withCarry(CarryState.CLEAR);
        var loaded = accumulator(high, new MicroOp.Load(A, Addr.zp("z1")))
                .apply(before.withMem(new MemKey.Binding("z1"), high));
        assertEquals(SET, loaded.flags().taken(BranchCond.MINUS));
        assertEquals(CLEAR, loaded.flags().taken(BranchCond.EQ));
        assertEquals(CLEAR, loaded.flags().c());
        var shifted = accumulator(zero, new MicroOp.Asl(Addr.acc())).apply(loaded);
        assertEquals(new FlagState(SET, SET, CLEAR, SET, CLEAR, SET, UNKNOWN), shifted.flags());
        var stored = edge(s -> s.withMem(new MemKey.Binding("m1"), zero),
                new MicroOp.Store(A, Addr.abs("m1"))).apply(shifted);
        assertEquals(shifted.flags(), stored.flags());
    }

    @Test
    void arithmeticUsesIncomingCarryAndDoesNotAssumeBinaryResultsInDecimalMode() {
        var positive = new ValueSlot.Const(0x7f);
        var negative = new ValueSlot.Const(0x80);
        var input = START.withRegister(ResourceNode.A, positive);
        var ready = status(new MicroOp.Clc(), new MicroOp.Clv()).apply(input);
        var add = accumulator(negative, new MicroOp.Adc(Addr.imm(1)));
        var sum = add.apply(ready);
        assertEquals(new FlagState(CLEAR, CLEAR, SET, SET, CLEAR, SET, UNKNOWN), sum.flags());
        var subtract = accumulator(positive, new MicroOp.Sbc(Addr.imm(1)));
        var difference = subtract.apply(status(new MicroOp.Sec(), new MicroOp.Clv()).apply(sum));
        assertEquals(new FlagState(SET, CLEAR, CLEAR, SET, CLEAR, SET, UNKNOWN), difference.flags());
        var decimal = accumulator(ValueSlot.UNKNOWN, new MicroOp.Adc(Addr.imm(1)))
                .apply(status(new MicroOp.Sed()).apply(ready));
        assertEquals(new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, SET, SET, UNKNOWN), decimal.flags());
    }

    @Test
    void comparisonUsesTheValueFromThePreviousEdgeAndDoesNotOverwriteIt() {
        var zero = new ValueSlot.Const(0);
        var loaded = accumulator(zero, new MicroOp.LoadImm(A, "#0")).apply(START);
        var lower = status(new MicroOp.Cmp(A, Addr.imm(1))).apply(loaded);
        assertEquals(zero, lower.get(ResourceNode.A));
        assertEquals(new FlagState(CLEAR, CLEAR, SET, SET, CLEAR, SET, UNKNOWN), lower.flags());
        assertEquals(SET, lower.flags().taken(BranchCond.LT_U));
        var equal = status(new MicroOp.Cmp(A, Addr.imm(0))).apply(lower);
        assertEquals(new FlagState(SET, SET, CLEAR, SET, CLEAR, SET, UNKNOWN), equal.flags());
    }

    @Test
    void aLaterComparisonCannotObserveAnInventedBinaryDecimalResult() {
        var result = status(new MicroOp.Sed(), new MicroOp.Clc(), new MicroOp.LoadImm(A, "#9"),
                new MicroOp.Adc(Addr.imm(1)), new MicroOp.Cmp(A, Addr.imm(16))).apply(START);
        assertEquals(UNKNOWN, result.flags().z());
        assertEquals(SET, result.flags().d());
    }

    @Test
    void indexedWriteCanChangeARepeatedRead() {
        var address = new Addr.AbsIdxX("m1");
        var result = status(new MicroOp.Load(A, address), new MicroOp.Push(A), new MicroOp.LoadImm(A, "#1"),
                new MicroOp.Store(A, address), new MicroOp.Pull(A), new MicroOp.Cmp(A, address))
                .apply(START.withRegister(ResourceNode.X, new ValueSlot.Binding("xval")));
        assertEquals(UNKNOWN, result.flags().z());
    }

    @Test
    void nativeAccumulatorOperationsCarryTheirStatusIntoTheNextInstruction() {
        var ce = TargetCpu.CSG65CE02.getCpu65xx();
        var input = START.withRegister(ResourceNode.A, new ValueSlot.Const(0x81));
        var neg = FlagEffects.step(input, new MicroOp.Neg(), ce);
        assertEquals(new ValueSlot.Const(0x7f), neg.get(ResourceNode.A));
        assertEquals(INITIAL.nz(new ValueSlot.Const(0x7f), 8), neg.flags());
        var asr = FlagEffects.step(input, new MicroOp.Asr(), ce);
        assertEquals(new ValueSlot.Const(0xc0), asr.get(ResourceNode.A));
        assertEquals(SET, asr.flags().c());
        assertEquals(SET, asr.flags().n());

        var cpu = TargetCpu.MOS6502X.getCpu65xx();
        for (int i = 0; i < 256; i++) {
            var before = START.withRegister(ResourceNode.A, new ValueSlot.Const(i));
            var masked = FlagEffects.step(before, new MicroOp.Anc(Addr.imm(128)), cpu);
            assertEquals(FlagState.bit(i >= 128), masked.flags().c());
            assertEquals(masked.flags().n(), masked.flags().c());
            var result = FlagEffects.step(masked, new MicroOp.Rol(Addr.acc()), cpu);
            assertEquals(new ValueSlot.Const(i >>> 7), result.get(ResourceNode.A));
            assertEquals(FlagState.bit(i < 128), result.flags().z());
        }
    }

    @Test
    void unknownReadInvalidatesOnlyTheFlagsItWrites() {
        var loaded = accumulator(ValueSlot.UNKNOWN, new MicroOp.Load(A, Addr.abs("m1"))).apply(START);
        assertEquals(new FlagState(SET, UNKNOWN, UNKNOWN, SET, CLEAR, SET, UNKNOWN), loaded.flags());
        var compared = status(new MicroOp.Cmp(A, Addr.imm(42))).apply(loaded);
        assertEquals(new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, SET, CLEAR, SET, UNKNOWN), compared.flags());
        assertEquals(UNKNOWN, compared.flags().taken(BranchCond.NEQ));
    }

    @Test
    void symbolicLoadFactsRemainAboutTheInputEvenAfterAStore() {
        var value = new ValueSlot.Binding("m1");
        var key = new MemKey.Binding("m1");
        var loaded = accumulator(value, new MicroOp.Load(A, Addr.abs("m1"))).apply(START.withMem(key, value));
        var z = assertInstanceOf(FlagState.Expression.class, loaded.flags().z());
        assertEquals(FlagState.Predicate.ZERO, z.predicate());
        assertEquals(value, z.left());
        assertEquals(8, z.width());
        assertEquals(UNKNOWN, loaded.flags().taken(BranchCond.EQ));
        var stored = edge(s -> s.withMem(new MemKey.Binding("z1"), value),
                new MicroOp.Store(A, Addr.zp("z1"))).apply(loaded);
        assertEquals(loaded.flags(), stored.flags());
    }

    @Test
    void onlyReachableBranchArmsAffectTheSuccessor() {
        var branch = status(new MicroOp.Branch(BranchCond.NEQ, "!+"), new MicroOp.Clc(), new MicroOp.Label("!:"));
        assertEquals(START, branch.apply(START));
        var uncertain = MachineState.empty().withCarry(CarryState.SET);
        assertEquals(CarryState.UNKNOWN, branch.apply(uncertain).carry());
    }

    @Test
    void statusParticipatesInSearchIdentityAndPartialGoals() {
        var decimal = status(new MicroOp.Sed()).apply(START);
        var binary = status(new MicroOp.Cld()).apply(decimal);
        assertEquals(START, binary);
        assertEquals(2, new HashSet<>(List.of(START, decimal, binary)).size());
        var decimalGoal = MachineState.empty().withFlags(
                new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, SET, UNKNOWN, UNKNOWN));
        assertTrue(decimal.satisfies(decimalGoal));
        assertFalse(binary.satisfies(decimalGoal));
        assertFalse(MachineState.empty().satisfies(decimalGoal));
        assertTrue(decimal.satisfies(MachineState.empty()));
    }
}
