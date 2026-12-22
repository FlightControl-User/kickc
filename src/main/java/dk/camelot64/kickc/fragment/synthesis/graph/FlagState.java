package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.BranchCond;

import java.util.Objects;

import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Predicate.*;

/**
 * Facts about the status register, expressed in terms of values, never physical
 * registers. Overwriting a register does not change the meaning of an old flag.
 * UNKNOWN is unconstrained in a goal and supplies no evidence in a precondition.
 */
public record FlagState(Fact c, Fact z, Fact n, Fact v, Fact d, Fact i, Fact e) {
    public sealed interface Fact permits Bit, Expression {}
    public enum Bit implements Fact { UNKNOWN, CLEAR, SET }
    public enum Predicate {
        ZERO, NEGATIVE, BIT6, LOW_BIT, EQUAL, DIFFERENCE_NEGATIVE,
        ADD_CARRY, NO_BORROW, ADD_OVERFLOW, SUB_OVERFLOW,
        ADD_ZERO, ADD_NEGATIVE, SUB_ZERO, SUB_NEGATIVE, ROL_ZERO, ROR_ZERO
    }
    /** The carry input is captured before arithmetic overwrites it. Width is in bits. */
    public record Expression(Predicate predicate, ValueSlot left, ValueSlot right,
                             Fact carryIn, int width) implements Fact {}

    public static final FlagState EMPTY = new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN);

    public FlagState {
        Objects.requireNonNull(c);
        Objects.requireNonNull(z);
        Objects.requireNonNull(n);
        Objects.requireNonNull(v);
        Objects.requireNonNull(d);
        Objects.requireNonNull(i);
        Objects.requireNonNull(e);
    }

    public FlagState withCarry(Fact value) {
        return c.equals(value) ? this : new FlagState(value, z, n, v, d, i, e);
    }

    public CarryState carry() {
        return c == SET ? CarryState.SET : c == CLEAR ? CarryState.CLEAR : CarryState.UNKNOWN;
    }

    private static boolean satisfies(Fact actual, Fact wanted) {
        return wanted == UNKNOWN || actual.equals(wanted);
    }

    public boolean satisfies(FlagState wanted) {
        return this == wanted || wanted == EMPTY ||
                satisfies(c, wanted.c) && satisfies(z, wanted.z) && satisfies(n, wanted.n)
                && satisfies(v, wanted.v) && satisfies(i, wanted.i) && satisfies(d, wanted.d)
                && satisfies(e, wanted.e);
    }

    /** Keep a fact at a control-flow join only when every predecessor establishes it. */
    public FlagState join(FlagState other) {
        if (equals(other)) return this;
        return new FlagState(common(c, other.c), common(z, other.z), common(n, other.n),
                common(v, other.v), common(d, other.d), common(i, other.i), common(e, other.e));
    }

    private static Fact common(Fact a, Fact b) { return a.equals(b) ? a : UNKNOWN; }

    public FlagState invalidate(CpuClobber writes) {
        if (this == EMPTY) return this;
        return new FlagState(writes.isFlagC() ? UNKNOWN : c, writes.isFlagZ() ? UNKNOWN : z,
                writes.isFlagN() ? UNKNOWN : n, writes.isFlagV() ? UNKNOWN : v,
                writes.isFlagD() ? UNKNOWN : d, writes.isFlagI() ? UNKNOWN : i,
                writes.isFlagE() ? UNKNOWN : e);
    }

    static Bit bit(boolean value) { return value ? SET : CLEAR; }

    static Fact test(Predicate test, ValueSlot value, int width) {
        if (value instanceof ValueSlot.Unknown) return UNKNOWN;
        if (value instanceof ValueSlot.Const k) {
            long x = k.value() & ((1L << width) - 1);
            return switch (test) {
                case ZERO -> bit(x == 0);
                case NEGATIVE -> bit((x & (1L << (width - 1))) != 0);
                case BIT6 -> bit((x & (1L << (width - 2))) != 0);
                case LOW_BIT -> bit((x & 1) != 0);
                default -> throw new IllegalArgumentException("Expected a unary status test");
            };
        }
        return new Expression(test, value, ValueSlot.UNKNOWN, UNKNOWN, width);
    }

    public FlagState nz(ValueSlot value, int width) {
        return new FlagState(c, test(ZERO, value, width), test(NEGATIVE, value, width), v, d, i, e);
    }

    private static Fact binary(Predicate test, ValueSlot a, ValueSlot b, Fact input, int width) {
        if (a instanceof ValueSlot.Unknown || b instanceof ValueSlot.Unknown || input == UNKNOWN)
            return UNKNOWN;
        if (a.equals(b) && input == SET) {
            if (test == EQUAL || test == NO_BORROW) return SET;
            if (test == DIFFERENCE_NEGATIVE || test == SUB_OVERFLOW) return CLEAR;
        }
        if (b instanceof ValueSlot.Const k && k.value() == 0 && input == SET) {
            if (test == EQUAL) return test(ZERO, a, width);
            if (test == DIFFERENCE_NEGATIVE) return test(NEGATIVE, a, width);
            if (test == NO_BORROW) return SET;
            if (test == SUB_OVERFLOW) return CLEAR;
        }
        if (a instanceof ValueSlot.Const l && b instanceof ValueSlot.Const r && input instanceof Bit) {
            long mask = (1L << width) - 1, sign = 1L << (width - 1);
            long x = l.value() & mask, y = r.value() & mask;
            long sum = x + y + (input == SET ? 1 : 0);
            long difference = x - y - (input == SET ? 0 : 1);
            return switch (test) {
                case EQUAL -> bit(x == y);
                case DIFFERENCE_NEGATIVE -> bit((difference & sign) != 0);
                case NO_BORROW -> bit(difference >= 0);
                case ADD_CARRY -> bit(sum > mask);
                case ADD_OVERFLOW -> bit((~(x ^ y) & (x ^ sum) & sign) != 0);
                case SUB_OVERFLOW -> bit(((x ^ y) & (x ^ difference) & sign) != 0);
                default -> throw new IllegalArgumentException("Expected a binary status test");
            };
        }
        return new Expression(test, a, b, input, width);
    }

    public FlagState compare(ValueSlot a, ValueSlot b, int width) {
        return new FlagState(binary(NO_BORROW, a, b, SET, width), binary(EQUAL, a, b, SET, width),
                binary(DIFFERENCE_NEGATIVE, a, b, SET, width), v, d, i, e);
    }

    /** The fragment ABI uses binary arithmetic. Never infer binary facts in known decimal mode. */
    FlagState arithmetic(boolean subtract, ValueSlot a, ValueSlot b, ValueSlot result, int width) {
        if (d == SET) return new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, d, i, e);
        if (a instanceof ValueSlot.Const x && b instanceof ValueSlot.Const y && (c == CLEAR || c == SET))
            result = new ValueSlot.Const(x.value() + (subtract ? ~y.value() : y.value()) + (c == SET ? 1 : 0));
        FlagState nz = nz(result, width);
        // Higher bytes depend on a symbolic carry from the previous byte.
        if (result instanceof ValueSlot.Unknown && !(a instanceof ValueSlot.Unknown)
                && !(b instanceof ValueSlot.Unknown) && c != UNKNOWN) {
            nz = new FlagState(c, new Expression(subtract ? SUB_ZERO : ADD_ZERO, a, b, c, width),
                    new Expression(subtract ? SUB_NEGATIVE : ADD_NEGATIVE, a, b, c, width), v, d, i, e);
        }
        return new FlagState(binary(subtract ? NO_BORROW : ADD_CARRY, a, b, c, width),
                nz.z, nz.n, binary(subtract ? SUB_OVERFLOW : ADD_OVERFLOW, a, b, c, width), d, i, e);
    }

    /** Evaluate only established conditions, without guessing an unknown direction. */
    public Bit taken(BranchCond condition) {
        Fact flag = switch (condition) {
            case EQ, NEQ -> z;
            case LT_U, GE_U -> c;
            case LT_S, GE_S, MINUS, PLUS -> n;
            case V_SET, V_CLR -> v;
            case JUMP -> SET;
        };
        if (flag != SET && flag != CLEAR) return UNKNOWN;
        return switch (condition) {
            case NEQ, LT_U, GE_S, PLUS, V_CLR -> bit(flag == CLEAR);
            default -> bit(flag == SET);
        };
    }
}
