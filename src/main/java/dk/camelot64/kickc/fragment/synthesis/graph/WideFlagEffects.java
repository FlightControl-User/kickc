package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOp.QInstruction;

import static dk.camelot64.kickc.fragment.microop.MicroOp.QInstruction.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Predicate.*;

/** Execute one word or quad operation. Read every input byte before changing any alias. */
final class WideFlagEffects {
    private WideFlagEffects() {}

    private static final ResourceNode[] Q = {ResourceNode.A, ResourceNode.X, ResourceNode.Y, ResourceNode.Z};

    static MachineState step(MachineState s, MicroOp op) {
        if (op instanceof MicroOp.QOp q) return quad(s, q);
        if (op instanceof MicroOp.Asw) return update(s, op.addr(), ASLQ, 16);
        if (op instanceof MicroOp.Row) return update(s, op.addr(), ROLQ, 16);
        if (op instanceof MicroOp.Inw) return update(s, op.addr(), INQ, 16);
        if (op instanceof MicroOp.Dew) return update(s, op.addr(), DEQ, 16);
        throw new IllegalArgumentException("Expected a word or quad instruction");
    }

    private static MachineState quad(MachineState s, MicroOp.QOp op) {
        QInstruction instruction = op.instruction();
        Addr memory = op.addr();
        FlagState flags = s.flags();
        if (instruction == LDQ) {
            var bytes = read(s, memory, 32);
            return write(s, Addr.acc(), bytes).withFlags(flags.nz(pack(bytes), 32));
        }
        if (instruction == STQ) {
            // The two NEG prefixes restore A and leave N/Z from that byte.
            return write(s, memory, read(s, Addr.acc(), 32)).withFlags(flags.nz(s.get(ResourceNode.A), 8));
        }
        if (instruction != ADCQ && instruction != SBCQ && instruction != ANDQ && instruction != ORQ
                && instruction != EORQ && instruction != CPQ && instruction != BITQ)
            return update(s, memory, instruction, 32);

        ValueSlot a = pack(read(s, Addr.acc(), 32)), b = pack(read(s, memory, 32));
        if (instruction == CPQ) return s.withFlags(flags.compare(a, b, 32));
        if (instruction == BITQ) {
            ValueSlot bits = binary(AluOp.AND, a, b);
            return s.withFlags(new FlagState(flags.c(), FlagState.test(ZERO, bits, 32),
                    FlagState.test(NEGATIVE, b, 32), FlagState.test(BIT6, b, 32),
                    flags.d(), flags.i(), flags.e()));
        }
        ValueSlot result;
        if (instruction == ADCQ || instruction == SBCQ) {
            boolean subtract = instruction == SBCQ;
            result = ValueSlot.UNKNOWN;
            if (flags.d() != SET && (flags.c() == SET || flags.c() == CLEAR)) {
                AluOp operation = subtract ? AluOp.MINUS : AluOp.PLUS;
                result = binary(operation, a, b);
                if (subtract != (flags.c() == SET))
                    result = binary(operation, result, new ValueSlot.Const(1));
            }
            flags = flags.arithmetic(subtract, a, b, result, 32);
        } else {
            result = binary(instruction == ANDQ ? AluOp.AND : instruction == ORQ ? AluOp.OR : AluOp.XOR, a, b);
            flags = flags.nz(result, 32);
        }
        return write(s, Addr.acc(), split(result, 32)).withFlags(flags);
    }

    private static ValueSlot binary(AluOp op, ValueSlot a, ValueSlot b) {
        if (a instanceof ValueSlot.Unknown || b instanceof ValueSlot.Unknown) return ValueSlot.UNKNOWN;
        if (a instanceof ValueSlot.Const x && b instanceof ValueSlot.Const y)
            return new ValueSlot.Const(switch (op) {
                case PLUS -> x.value() + y.value();
                case MINUS -> x.value() - y.value();
                case AND -> x.value() & y.value();
                case OR -> x.value() | y.value();
                case XOR -> x.value() ^ y.value();
            });
        return new ValueSlot.Result(op, a, b);
    }

    private static MachineState update(MachineState s, Addr addr, QInstruction instruction, int width) {
        ValueSlot input = pack(read(s, addr, width));
        FlagState flags = s.flags();
        ValueSlot result;
        if (instruction == INQ || instruction == DEQ) {
            result = binary(instruction == INQ ? AluOp.PLUS : AluOp.MINUS, input, new ValueSlot.Const(1));
        } else {
            boolean left = instruction == ASLQ || instruction == ROLQ;
            boolean rotate = instruction == ROLQ || instruction == RORQ;
            result = shift(input, width, left, instruction == ASRQ, rotate ? flags.c() : CLEAR);
            flags = flags.withCarry(FlagState.test(left ? NEGATIVE : LOW_BIT, input, width));
        }
        return write(s, addr, split(result, width)).withFlags(flags.nz(result, width));
    }

    private static ValueSlot shift(ValueSlot input, int width, boolean left, boolean signed, FlagState.Fact bit) {
        if (input instanceof ValueSlot.Unknown || bit != SET && bit != CLEAR) return ValueSlot.UNKNOWN;
        ValueSlot result;
        if (input instanceof ValueSlot.Const k)
            result = new ValueSlot.Const(left ? k.value() << 1 : signed ? k.value() >> 1 : k.value() >>> 1);
        else result = new ValueSlot.Shifted(left ? ShiftOp.ASL : signed ? ShiftOp.ASR : ShiftOp.LSR, 1, input);
        return bit == CLEAR ? result : binary(AluOp.OR, result, new ValueSlot.Const(left ? 1 : 1 << (width - 1)));
    }

    /** Retain symbolic identity only for a complete sequence of byte projections. */
    private static ValueSlot pack(ValueSlot[] bytes) {
        int value = 0;
        if (bytes[0] instanceof ValueSlot.ByteOf first) {
            for (int i = 0; i < bytes.length; i++)
                if (!bytes[i].equals(new ValueSlot.ByteOf(first.operand(), i))) return ValueSlot.UNKNOWN;
            return first.operand();
        }
        for (int i = 0; i < bytes.length; i++) {
            if (!(bytes[i] instanceof ValueSlot.Const b)) return ValueSlot.UNKNOWN;
            value |= (b.value() & 255) << (8 * i);
        }
        return new ValueSlot.Const(value);
    }

    private static ValueSlot[] split(ValueSlot value, int width) {
        ValueSlot[] bytes = new ValueSlot[width / 8];
        for (int i = 0; i < bytes.length; i++)
            bytes[i] = value instanceof ValueSlot.Unknown ? value : value instanceof ValueSlot.Const k
                    ? new ValueSlot.Const(k.value() >>> (8 * i) & 255) : new ValueSlot.ByteOf(value, i);
        return bytes;
    }

    private static Addr byteAddress(Addr addr, int i) {
        if (addr instanceof Addr.Abs a) return new Addr.AbsOff(a.binding(), i);
        if (addr instanceof Addr.AbsOff a) return new Addr.AbsOff(a.binding(), a.offset() + i);
        if (addr instanceof Addr.Zp a) return new Addr.ZpOff(a.binding(), i);
        if (addr instanceof Addr.ZpOff a) return new Addr.ZpOff(a.binding(), a.offset() + i);
        if (addr instanceof Addr.ZpScratch a) return i == 0 ? addr : new Addr.ZpScratchOff(a.slot(), i);
        if (addr instanceof Addr.ZpScratchOff a) return new Addr.ZpScratchOff(a.slot(), a.offset() + i);
        return null;
    }

    private static ValueSlot[] read(MachineState s, Addr addr, int width) {
        ValueSlot[] bytes = new ValueSlot[width / 8];
        for (int i = 0; i < bytes.length; i++) {
            Addr part = byteAddress(addr, i);
            if (addr instanceof Addr.Acc) bytes[i] = s.get(Q[i]);
            else if (part instanceof Addr.AbsOff a) bytes[i] = lane(s, a.binding(), a.offset());
            else if (part instanceof Addr.ZpOff a) bytes[i] = lane(s, a.binding(), a.offset());
            else bytes[i] = part == null ? ValueSlot.UNKNOWN : FragmentTransitions.read(s, part, null);
        }
        return bytes;
    }

    /** A scalar store to the base writes byte zero. It provides no information
     * about an absent high byte, so avoid inferring that byte from the base. */
    private static ValueSlot lane(MachineState state, String binding, int offset) {
        ValueSlot value = state.getMem(new MemKey.BindingOff(binding, offset));
        if (offset == 0 && value instanceof ValueSlot.Unknown)
            return state.getMem(new MemKey.Binding(binding));
        return value;
    }

    private static MachineState write(MachineState s, Addr addr, ValueSlot[] bytes) {
        if (!(addr instanceof Addr.Acc) && byteAddress(addr, 0) == null) {
            // The address is not represented by direct keys. An indirect store
            // may alias any tracked location, so do not retain stale facts.
            for (MemKey key : s.memKeys()) s = s.withMem(key, ValueSlot.UNKNOWN);
            return s;
        }
        for (int i = 0; i < bytes.length; i++)
            s = addr instanceof Addr.Acc ? s.withRegister(Q[i], bytes[i])
                    : FragmentTransitions.store(s, byteAddress(addr, i), bytes[i]);
        Addr low = byteAddress(addr, 0);
        if (low instanceof Addr.AbsOff a && a.offset() == 0)
            s = FragmentTransitions.store(s, Addr.abs(a.binding()), bytes[0]);
        if (low instanceof Addr.ZpOff a && a.offset() == 0)
            s = FragmentTransitions.store(s, Addr.zp(a.binding()), bytes[0]);
        return s;
    }
}
