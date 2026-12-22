package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit;
import dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Expression;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Predicate.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Use mathematical integer ranges as an independent oracle for binary 6502 flags. */
class TestSymbolicFlagArithmetic {

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void everyBytePairForAdcAndSbc(int carry) {
        FlagState input = new FlagState(bit(carry == 1), SET, CLEAR, SET, CLEAR, SET, CLEAR);
        for (int a = 0; a < 256; a++) {
            for (int b = 0; b < 256; b++) {
                var left = new ValueSlot.Const(a);
                var right = new ValueSlot.Const(b);
                var add = input.arithmetic(false, left, right, ValueSlot.UNKNOWN, 8);
                int sum = a + b + carry;
                int signedSum = (byte) a + (byte) b + carry;
                check("ADC", a, b, input, sum, sum > 255, overflow(signedSum), add);

                var subtract = input.arithmetic(true, left, right, ValueSlot.UNKNOWN, 8);
                int difference = a - b - (1 - carry);
                int signedDifference = (byte) a - (byte) b - (1 - carry);
                check("SBC", a, b, input, difference, difference >= 0, overflow(signedDifference), subtract);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void everyCompareIgnoresIncomingCarryAndPreservesOverflowAndMode(boolean set) {
        var input = new FlagState(bit(set), SET, SET, bit(set), bit(set), SET, CLEAR);
        for (int a = 0; a < 256; a++) {
            for (int b = 0; b < 256; b++) {
                var comparison = input.compare(new ValueSlot.Const(a), new ValueSlot.Const(b), 8);
                check("CMP", a, b, input, a - b, a >= b, bit(set), comparison);
            }
        }
    }

    private static void check(String opcode, int a, int b, FlagState input, int result,
                              boolean carry, Bit overflow, FlagState actual) {
        var expected = new FlagState(bit(carry), bit((byte) result == 0), bit((byte) result < 0),
                overflow, input.d(), input.i(), input.e());
        assertEquals(expected, actual, () -> opcode + " a=" + a + " b=" + b + " input=" + input);
    }

    private static Bit bit(boolean value) {
        return value ? SET : CLEAR;
    }

    private static Bit overflow(int signed) {
        return bit(signed < Byte.MIN_VALUE || signed > Byte.MAX_VALUE);
    }

    @Test
    void compareFoldsIdenticalValuesAndZeroWithoutLosingSymbolicOverflow() {
        var a = new ValueSlot.Binding("m1");
        var b = new ValueSlot.Binding("m2");
        var input = FlagState.EMPTY.withCarry(CLEAR).arithmetic(false, a, b, ValueSlot.UNKNOWN, 8);
        assertEquals(new Expression(ADD_OVERFLOW, a, b, CLEAR, 8), input.v());
        assertEquals(input.withCarry(SET).nz(new ValueSlot.Const(0), 8), input.compare(a, a, 8));
        assertEquals(input.withCarry(SET).nz(a, 8), input.compare(a, new ValueSlot.Const(0), 8));
        var compare = input.compare(a, b, 8);
        assertEquals(new Expression(NO_BORROW, a, b, SET, 8), compare.c());
        assertEquals(new Expression(EQUAL, a, b, SET, 8), compare.z());
        assertEquals(new Expression(DIFFERENCE_NEGATIVE, a, b, SET, 8), compare.n());
        assertEquals(input.v(), compare.v());
    }

    @Test
    void symbolicCarryChainsCaptureThePreviousByte() {
        var a = new ValueSlot.Binding("m1");
        var b = new ValueSlot.Binding("m2");
        var low = FlagState.EMPTY.withCarry(CLEAR).arithmetic(false, a, b, ValueSlot.UNKNOWN, 8);
        assertEquals(new Expression(ADD_CARRY, a, b, CLEAR, 8), low.c());
        assertEquals(new Expression(ADD_NEGATIVE, a, b, CLEAR, 8), low.n());
        assertEquals(new Expression(ADD_ZERO, a, b, CLEAR, 8), low.z());
        var high = low.arithmetic(true, b, a, ValueSlot.UNKNOWN, 8);
        assertEquals(new Expression(NO_BORROW, b, a, low.c(), 8), high.c());
        assertEquals(new Expression(SUB_OVERFLOW, b, a, low.c(), 8), high.v());
        assertEquals(new Expression(SUB_NEGATIVE, b, a, low.c(), 8), high.n());
        assertEquals(new Expression(SUB_ZERO, b, a, low.c(), 8), high.z());
    }

    @Test
    void unknownCarryAndKnownDecimalModeCannotEstablishBinaryResults() {
        var decimal = new FlagState(SET, SET, SET, SET, SET, CLEAR, SET);
        var one = new ValueSlot.Const(1);
        for (boolean subtract : new boolean[]{false, true}) {
            assertEquals(FlagState.EMPTY, FlagState.EMPTY.arithmetic(subtract, one, one, ValueSlot.UNKNOWN, 8));
            assertEquals(new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, SET, CLEAR, SET),
                    decimal.arithmetic(subtract, one, one, one, 8));
        }
    }
}
