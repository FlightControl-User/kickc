package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOp.QOp;
import org.junit.jupiter.api.Test;

import static dk.camelot64.kickc.fragment.microop.MicroOp.QInstruction.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.WideFlagEffects.step;
import static org.junit.jupiter.api.Assertions.*;

class TestWideFlagEffects {
    private static MachineState memory(MachineState s, String name, int value) {
        for (int i = 0; i < 4; i++)
            s = s.withMem(new MemKey.BindingOff(name, i), new ValueSlot.Const(value >>> (8 * i) & 255));
        return s;
    }

    private static int value(MachineState state, String name) {
        int result = 0;
        for (int i = 0; i < 4; i++) {
            var part = state.getMem(new MemKey.BindingOff(name, i));
            result |= assertInstanceOf(ValueSlot.Const.class, part).value() << (8 * i);
        }
        return result;
    }

    @Test
    void scalarAndWordAccessesShareTheSameLowByte() {
        var s = memory(MachineState.empty(), "m1", 0);
        Addr base = Addr.abs("m1");
        s = FragmentTransitions.store(s, base, new ValueSlot.Const(1));
        var result = step(s, new MicroOp.Asw(base));
        assertEquals(2, value(result, "m1"));
        assertEquals(new ValueSlot.Const(2), FragmentTransitions.read(result, base, null));
        assertEquals(CLEAR, result.flags().z());
    }

    @Test
    void wordShiftConsumesTheCarryFromThePrecedingWord() {
        var s = memory(MachineState.empty(), "m1", 0x80018000);
        var low = step(s, new MicroOp.Asw(Addr.abs("m1")));
        assertEquals(0x80010000, value(low, "m1"));
        assertEquals(SET, low.flags().c());
        assertEquals(SET, low.flags().z());
        var high = step(low, new MicroOp.Row(Addr.absOff("m1", 2)));
        assertEquals(0x00030000, value(high, "m1"));
        assertEquals(SET, high.flags().c());
        assertEquals(CLEAR, high.flags().z());
        assertEquals(CLEAR, high.flags().n());
    }

    @Test
    void wordUpdatesWrapWithoutAffectingCarryOrTheNextWord() {
        var s = memory(MachineState.empty().withCarry(CarryState.SET), "z1", 0x1234ffff);
        var inc = step(s, new MicroOp.Inw(Addr.zp("z1")));
        assertEquals(0x12340000, value(inc, "z1"));
        assertEquals(SET, inc.flags().z());
        var dec = step(inc, new MicroOp.Dew(Addr.zp("z1")));
        assertEquals(0x1234ffff, value(dec, "z1"));
        assertEquals(SET, dec.flags().n());
        assertEquals(SET, dec.flags().c());
    }

    @Test
    void arithmeticUsesAllFourBytesBeforeTheStoreResetsNZFromA() {
        var s = memory(MachineState.empty().withCarry(CarryState.CLEAR), "m1", 0x7fffffff);
        s = memory(s, "m2", 1);
        s = step(s, new QOp(LDQ, Addr.abs("m1")));
        var sum = step(s, new QOp(ADCQ, Addr.abs("m2")));
        assertEquals(SET, sum.flags().v());
        assertEquals(SET, sum.flags().n());
        assertEquals(CLEAR, sum.flags().c());
        assertEquals(CLEAR, sum.flags().z());
        var stored = step(sum, new QOp(STQ, Addr.abs("m1")));
        assertEquals(0x80000000, value(stored, "m1"));
        assertEquals(SET, stored.flags().z());
        assertEquals(CLEAR, stored.flags().n());
        assertEquals(SET, stored.flags().v());
        // The clear carry subtracts an additional one.
        var difference = step(stored, new QOp(SBCQ, Addr.abs("m2")));
        assertEquals(SET, difference.flags().c());
        assertEquals(SET, difference.flags().v());
        assertEquals(0x7ffffffe, value(step(difference, new QOp(STQ, Addr.abs("m1"))), "m1"));
    }

    @Test
    void shiftsAndComparisonsDistinguishTheSignBitFromCarry() {
        var s = memory(MachineState.empty(), "m1", 0x80000001);
        s = step(s, new QOp(LDQ, Addr.abs("m1")));
        var signed = step(s, new QOp(ASRQ, Addr.acc()));
        assertEquals(SET, signed.flags().n());
        assertEquals(SET, signed.flags().c());
        var unsigned = step(s, new QOp(LSRQ, Addr.abs("m1")));
        assertEquals(0x40000000, value(unsigned, "m1"));
        assertEquals(CLEAR, unsigned.flags().n());
        var greater = step(unsigned, new QOp(CPQ, Addr.abs("m1")));
        assertEquals(SET, greater.flags().c());
        assertEquals(CLEAR, greater.flags().z());
        var equal = step(s, new QOp(CPQ, Addr.abs("m1")));
        assertEquals(SET, equal.flags().c());
        assertEquals(SET, equal.flags().z());
    }

    @Test
    void projectionsPreserveIdentityAndMissingCarryCannotInventAResult() {
        var source = new ValueSlot.Binding("m1");
        var s = MachineState.empty();
        for (int i = 0; i < 4; i++)
            s = s.withMem(new MemKey.BindingOff("m1", i), new ValueSlot.ByteOf(source, i));
        var loaded = step(s, new QOp(LDQ, Addr.abs("m1")));
        assertEquals(FlagState.test(FlagState.Predicate.NEGATIVE, source, 32), loaded.flags().n());
        var shifted = step(loaded, new QOp(RORQ, Addr.acc()));
        assertEquals(FlagState.test(FlagState.Predicate.LOW_BIT, source, 32), shifted.flags().c());
        assertEquals(UNKNOWN, shifted.flags().n());
        assertEquals(ValueSlot.UNKNOWN, shifted.get(ResourceNode.A));
        assertEquals(ValueSlot.UNKNOWN, shifted.get(ResourceNode.Z));
    }
}
