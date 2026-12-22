package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;

import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Predicate.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FragmentTransitions.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.A;

/**
 * Status transfer for the actual instructions of an edge. A producer describes the
 * visible value transformation. This replay also sees intermediate values that can
 * determine flags long after the register containing them has been overwritten.
 */
final class FlagEffects {
    private FlagEffects() {}

    static MachineState apply(MachineState before, MachineState result, MicroOps sequence) {
        var ops = sequence.getOps();
        if (ops.isEmpty()) return result.withFlags(before.flags());
        if (ops.size() == 1 && !(ops.get(0) instanceof MicroOp.Tagged)) {
            var op = untag(ops.get(0));
            // Most edges are loads, stores or transfers. Reuse their exact typed result.
            var writes = sequence.clobber();
            if (op instanceof MicroOp.Load load)
                return nz(before, result, load.reg());
            if (op instanceof MicroOp.LoadImm load)
                return nz(before, result, load.reg());
            if (op instanceof MicroOp.Transfer t && writes.isFlagZ() && writes.isFlagN())
                return nz(before, result, t.dst());
            if (op instanceof MicroOp.Store || op instanceof MicroOp.Sax || op instanceof MicroOp.Swap
                    || op instanceof MicroOp.Clear || op instanceof MicroOp.Branch)
                return result.withFlags(before.flags());
        }
        for (MicroOp op : ops) {
            if (op instanceof MicroOp.Branch || op instanceof MicroOp.Jump || op instanceof MicroOp.Tagged
                    || op instanceof MicroOp.Jsr || op instanceof MicroOp.Rti) {
                var joined = FlagControlFlow.run(before, ops, (state, instruction) -> step(state, instruction, sequence.cpu()));
                return result.withFlags(joined.flags()).withStack(joined.stack());
            }
        }
        MachineState replay = before;
        for (MicroOp op : ops) replay = step(replay, op, sequence.cpu());
        return result.withFlags(replay.flags()).withStack(replay.stack());
    }

    private static MachineState nz(MachineState before, MachineState result, RegisterId reg) {
        return result.withFlags(before.flags().nz(result.get(node(reg)), 8));
    }

    private static MicroOp untag(MicroOp op) {
        while (op instanceof MicroOp.Tagged t) op = t.op();
        return op;
    }

    static MachineState step(MachineState s, MicroOp instruction, Cpu65xx cpu) {
        MicroOp op = untag(instruction);
        FlagState f = s.flags();
        if (op instanceof MicroOp.Label || op instanceof MicroOp.Branch || op instanceof MicroOp.Jump
                || op instanceof MicroOp.DataByte) return s;
        if (op instanceof MicroOp.Jsr || op instanceof MicroOp.Rti) return MachineState.empty();
        if (op instanceof MicroOp.Clc) return s.withCarry(CarryState.CLEAR);
        if (op instanceof MicroOp.Sec) return s.withCarry(CarryState.SET);
        if (op instanceof MicroOp.Clv) return s.withFlags(new FlagState(f.c(), f.z(), f.n(), CLEAR, f.d(), f.i(), f.e()));
        if (op instanceof MicroOp.Cle || op instanceof MicroOp.See) {
            var e = FlagState.bit(op instanceof MicroOp.See);
            // Changing the width of the stack pointer invalidates tracked stack addresses.
            if (f.e() != e) s = s.withStack(null);
            return s.withFlags(new FlagState(f.c(), f.z(), f.n(), f.v(), f.d(), f.i(), e));
        }
        if (op instanceof MicroOp.Cld || op instanceof MicroOp.Sed)
            return s.withFlags(new FlagState(f.c(), f.z(), f.n(), f.v(), FlagState.bit(op instanceof MicroOp.Sed), f.i(), f.e()));
        if (op instanceof MicroOp.Cli || op instanceof MicroOp.Sei)
            return s.withFlags(new FlagState(f.c(), f.z(), f.n(), f.v(), f.d(), FlagState.bit(op instanceof MicroOp.Sei), f.e()));
        if (op instanceof MicroOp.QOp || op instanceof MicroOp.Inw || op instanceof MicroOp.Dew
                || op instanceof MicroOp.Asw || op instanceof MicroOp.Row)
            return WideFlagEffects.step(s, op);
        if (op instanceof MicroOp.StoreZero || op instanceof MicroOp.Push || op instanceof MicroOp.Pull) {
            if (op.opcode(cpu) == null) {
                var pair = op.fallback();
                return step(step(s, pair.first(), cpu), pair.second(), cpu);
            }
        }
        if (op instanceof MicroOp.PushFlags)
            return s.withStack(new MachineState.Push(ValueSlot.UNKNOWN, f, s.stack()));
        if (op instanceof MicroOp.Push push)
            return s.withStack(new MachineState.Push(s.get(node(push.reg())), null, s.stack()));
        if (op instanceof MicroOp.PullFlags || op instanceof MicroOp.Pull) {
            var top = s.stack();
            if (top != null) s = s.withStack(top.previous());
            if (op instanceof MicroOp.Pull pull) {
                ValueSlot value = top == null ? ValueSlot.UNKNOWN : top.value();
                return s.withRegister(node(pull.reg()), value).withFlags(f.nz(value, 8));
            }
            return s.withFlags(top == null || top.status() == null ? f.invalidate(op.info(cpu).clobber()) : top.status());
        }
        if (op instanceof MicroOp.Txs) return s.withStack(null);
        if (op instanceof MicroOp.Tsx)
            return s.withRegister(ResourceNode.X, ValueSlot.UNKNOWN).withFlags(f.nz(ValueSlot.UNKNOWN, 8));
        if (op instanceof MicroOp.Clear || op instanceof MicroOp.Swap) return FragmentTransitions.step(s, op, null);
        if (op instanceof MicroOp.Load load) {
            var value = operand(s, load.addr());
            return s.withRegister(node(load.reg()), value).withFlags(f.nz(value, 8));
        }
        if (op instanceof MicroOp.LoadImm load)
            return nz(s, FragmentTransitions.step(s, op, null), load.reg());
        if (op instanceof MicroOp.Lax) {
            var value = operand(s, op.addr());
            return s.withRegister(A, value).withRegister(ResourceNode.X, value).withFlags(f.nz(value, 8));
        }
        if (op instanceof MicroOp.Transfer transfer) {
            var next = FragmentTransitions.step(s, op, null);
            return transfer.dst() == RegisterId.B ? next : nz(s, next, transfer.dst());
        }
        if (op instanceof MicroOp.Store || op instanceof MicroOp.Sax || op instanceof MicroOp.StoreZero) {
            if (!direct(op.addr())) return forgetMemory(s);
            if (op instanceof MicroOp.StoreZero)
                return FragmentTransitions.store(s, op.addr(), new ValueSlot.Const(0));
            return FragmentTransitions.step(s, op, null);
        }

        if (op instanceof MicroOp.Cmp cmp)
            return s.withFlags(f.compare(s.get(node(cmp.reg())), operand(s, cmp.addr()), 8));
        if (op instanceof MicroOp.Adc || op instanceof MicroOp.Sbc || op instanceof MicroOp.And
                || op instanceof MicroOp.Ora || op instanceof MicroOp.Eor) {
            ValueSlot right = operand(s, op.addr());
            if (op instanceof MicroOp.Adc || op instanceof MicroOp.Sbc) {
                boolean subtract = op instanceof MicroOp.Sbc;
                ValueSlot left = s.get(A);
                ValueSlot value = ValueSlot.UNKNOWN;
                if (f.d() != SET && (f.c() == SET || f.c() == CLEAR)) {
                    value = logical(subtract ? AluOp.MINUS : AluOp.PLUS, left, right);
                    if (subtract && f.c() == CLEAR) value = increment(value, -1);
                    if (!subtract && f.c() == SET) value = increment(value, 1);
                }
                return s.withRegister(A, value).withFlags(f.arithmetic(subtract, left, right, value, 8));
            }
            AluOp alu = op instanceof MicroOp.And ? AluOp.AND : op instanceof MicroOp.Ora ? AluOp.OR : AluOp.XOR;
            ValueSlot result = logical(alu, s.get(A), right);
            return s.withRegister(A, result).withFlags(f.nz(result, 8));
        }
        if (op instanceof MicroOp.Anc) {
            var value = logical(AluOp.AND, s.get(A), operand(s, op.addr()));
            var nz = f.nz(value, 8);
            return s.withRegister(A, value).withFlags(nz.withCarry(nz.n()));
        }
        if (op instanceof MicroOp.Neg) {
            var value = logical(AluOp.MINUS, new ValueSlot.Const(0), s.get(A));
            return s.withRegister(A, value).withFlags(f.nz(value, 8));
        }
        if (op instanceof MicroOp.Asr) {
            var source = s.get(A);
            ValueSlot value = source;
            if (source instanceof ValueSlot.Const k) value = new ValueSlot.Const(((byte) k.value() >> 1) & 255);
            else if (!(source instanceof ValueSlot.Unknown)) value = ValueSlotAlgebra.applyShift(ShiftOp.ASR, source);
            return s.withRegister(A, value).withFlags(f.nz(value, 8).withCarry(FlagState.test(LOW_BIT, source, 8)));
        }
        if (op instanceof MicroOp.Axs axs) {
            ValueSlot left = logical(AluOp.AND, s.get(A), s.get(ResourceNode.X));
            ValueSlot right = read(s, axs.addr(), null);
            ValueSlot value = logical(AluOp.MINUS, left, right);
            FlagState compare = f.compare(left, right, 8);
            return s.withRegister(ResourceNode.X, value).withFlags(f.nz(value, 8).withCarry(compare.c()));
        }
        if (op instanceof MicroOp.Tsb || op instanceof MicroOp.Trb) {
            var memory = read(s, op.addr(), null);
            var mask = s.get(A);
            ValueSlot tested = logical(AluOp.AND, memory, mask);
            ValueSlot value = op instanceof MicroOp.Tsb ? logical(AluOp.OR, memory, mask)
                    : logical(AluOp.AND, memory, logical(AluOp.XOR, mask, new ValueSlot.Const(255)));
            boolean hudson = op.info(cpu).clobber().isFlagV();
            return store(s, op.addr(), value).withFlags(new FlagState(f.c(),
                    FlagState.test(ZERO, hudson ? value : tested, 8),
                    hudson ? FlagState.test(NEGATIVE, memory, 8) : f.n(),
                    hudson ? FlagState.test(BIT6, memory, 8) : f.v(), f.d(), f.i(), f.e()));
        }

        if (op instanceof MicroOp.IncReg inc) return delta(s, node(inc.reg()), 1);
        if (op instanceof MicroOp.DecReg dec) return delta(s, node(dec.reg()), -1);
        if (op instanceof MicroOp.Inc || op instanceof MicroOp.Dec ||
                op instanceof MicroOp.Asl || op instanceof MicroOp.Lsr ||
                op instanceof MicroOp.Rol || op instanceof MicroOp.Ror) {
            Addr target = op.addr();
            boolean accumulator = Addr.acc().equals(target);
            ValueSlot old = accumulator ? s.get(A) : operand(s, target);
            ValueSlot value;
            if (op instanceof MicroOp.Inc || op instanceof MicroOp.Dec) {
                value = increment(old, op instanceof MicroOp.Inc ? 1 : -1);
                f = f.nz(value, 8);
            } else {
                boolean left = op instanceof MicroOp.Asl || op instanceof MicroOp.Rol;
                boolean rotate = op instanceof MicroOp.Rol || op instanceof MicroOp.Ror;
                FlagState.Fact input = rotate ? f.c() : CLEAR;
                value = shifted(old, left, input);
                var carry = FlagState.test(left ? NEGATIVE : LOW_BIT, old, 8);
                var nz = f.nz(value, 8);
                // The new high bit of ROR is exactly the previous carry. The
                // corresponding bit of ROL is always bit 6 of the input.
                var n = left ? FlagState.test(BIT6, old, 8) : input;
                var z = nz.z();
                if (input == SET) z = CLEAR;
                else if (z == UNKNOWN && input instanceof FlagState.Expression && !(old instanceof ValueSlot.Unknown))
                    z = new FlagState.Expression(left ? ROL_ZERO : ROR_ZERO, old, ValueSlot.UNKNOWN, input, 8);
                f = new FlagState(carry, z, value instanceof ValueSlot.Unknown ? n : nz.n(), f.v(), f.d(), f.i(), f.e());
            }
            MachineState next = accumulator ? s.withRegister(A, value)
                    : direct(target) ? store(s, target, value) : forgetMemory(s);
            return next.withFlags(f);
        }
        return FragmentTransitions.invalidate(s, op.info(cpu).clobber());
    }

    /** Indexed reads in a macro can alias intervening stores. Only a typed
     * producer at the edge boundary can prove the value of such a load. */
    private static ValueSlot operand(MachineState s, Addr addr) {
        return direct(addr) || addr instanceof Addr.ImmInt || addr instanceof Addr.ImmStr
                ? read(s, addr, null) : ValueSlot.UNKNOWN;
    }

    private static MachineState forgetMemory(MachineState s) {
        for (var key : s.memKeys()) s = s.withMem(key, ValueSlot.UNKNOWN);
        return s;
    }

    private static MachineState delta(MachineState s, ResourceNode reg, int delta) {
        ValueSlot next = increment(s.get(reg), delta);
        return s.withRegister(reg, next).withFlags(s.flags().nz(next, 8));
    }

    private static ValueSlot increment(ValueSlot old, int delta) {
        if (old instanceof ValueSlot.Unknown) return old;
        if (old instanceof ValueSlot.Const k) return new ValueSlot.Const((k.value() + delta) & 255);
        return ValueSlotAlgebra.applyDelta(old, delta);
    }

    private static ValueSlot shifted(ValueSlot old, boolean left, FlagState.Fact input) {
        if (old instanceof ValueSlot.Unknown || input != SET && input != CLEAR) return ValueSlot.UNKNOWN;
        if (old instanceof ValueSlot.Const k) {
            int value = k.value() & 255;
            return new ValueSlot.Const(left ? ((value << 1) & 255) | (input == SET ? 1 : 0)
                    : (value >> 1) | (input == SET ? 128 : 0));
        }
        ValueSlot shift = ValueSlotAlgebra.applyShift(left ? ShiftOp.ASL : ShiftOp.LSR, old);
        return input == CLEAR ? shift : AluOp.OR.goal(shift, new ValueSlot.Const(left ? 1 : 128));
    }

    private static ValueSlot logical(AluOp op, ValueSlot a, ValueSlot b) {
        if (a instanceof ValueSlot.Unknown || b instanceof ValueSlot.Unknown) return ValueSlot.UNKNOWN;
        if (a instanceof ValueSlot.Const x && b instanceof ValueSlot.Const y) {
            int value = switch (op) {
                case PLUS -> x.value() + y.value();
                case MINUS -> x.value() - y.value();
                case OR -> x.value() | y.value();
                case XOR -> x.value() ^ y.value();
                case AND -> x.value() & y.value();
            };
            return new ValueSlot.Const(value & 255);
        }
        return ValueSlotAlgebra.canonicalResult(op, a, b);
    }
}
