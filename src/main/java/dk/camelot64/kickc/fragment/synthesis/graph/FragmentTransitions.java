package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;

/** Symbolic execution for straight-line byte producers. Branches need explicit control flow. */
final class FragmentTransitions {

    private FragmentTransitions() {}

    /** At a control-flow join, retain exactly the tracked inputs the sequence preserves. */
    static MachineState invalidate(MachineState state, CpuClobber writes) {
        if (writes.isRegisterA()) state = state.withRegister(ResourceNode.A, ValueSlot.UNKNOWN);
        if (writes.isRegisterX()) state = state.withRegister(ResourceNode.X, ValueSlot.UNKNOWN);
        if (writes.isRegisterY()) state = state.withRegister(ResourceNode.Y, ValueSlot.UNKNOWN);
        if (writes.isRegisterZ()) state = state.withRegister(ResourceNode.Z, ValueSlot.UNKNOWN);
        if (writes.isRegisterBP()) state = state.withRegister(ResourceNode.B, ValueSlot.UNKNOWN);
        return state.withFlags(state.flags().invalidate(writes));
    }

    static MachineState apply(MachineState state, MicroOps ops) {
        return apply(state, ops, null);
    }

    /** The optional key retains the typed source of a bound immediate, including offset zero. */
    static MachineState apply(MachineState state, MicroOps ops, MemKey source) {
        for (MicroOp op : ops.getOps()) state = step(state, op, source);
        return state;
    }

    static MachineState step(MachineState s, MicroOp op, MemKey source) {
        if (op instanceof MicroOp.Tagged tagged) return step(s, tagged.op(), source);
        if (op instanceof MicroOp.Clear clear)
            return s.withRegister(node(clear.reg()), source == null ? new ValueSlot.Const(0) : s.getMem(source));
        if (op instanceof MicroOp.Swap swap) {
            var first = node(swap.first());
            var second = node(swap.second());
            return s.withRegister(first, s.get(second)).withRegister(second, s.get(first));
        }
        if (op instanceof MicroOp.Lax load) {
            ValueSlot value = read(s, load.addr(), source);
            return s.withRegister(ResourceNode.A, value).withRegister(ResourceNode.X, value);
        }
        if (op instanceof MicroOp.Sax sax) {
            ValueSlot value = ax(s);
            return source == null ? store(s, sax.addr(), value) : s.withMem(source, value);
        }
        if (op instanceof MicroOp.Axs axs && axs.addr() instanceof Addr.ImmInt imm) {
            // X = (A & X) - immediate, with no incoming borrow. Subtracting zero always sets C.
            ValueSlot value = ax(s);
            if (imm.value() != 0 && !(value instanceof ValueSlot.Unknown))
                value = ValueSlotAlgebra.applyDelta(value, -imm.value());
            return s.withRegister(ResourceNode.X, value)
                    .withCarry(imm.value() == 0 ? CarryState.SET : CarryState.UNKNOWN);
        }
        if (op instanceof MicroOp.Clc) return s.withCarry(CarryState.CLEAR);
        if (op instanceof MicroOp.Sec) return s.withCarry(CarryState.SET);
        if (op instanceof MicroOp.Transfer t) return s.withRegister(node(t.dst()), s.get(node(t.src())));
        if (op instanceof MicroOp.LoadImm bound && source != null)
            return s.withRegister(node(bound.reg()), s.getMem(source));
        if (op instanceof MicroOp.LoadImm imm)
            return s.withRegister(node(imm.reg()), immediate(s, imm.imm()));
        if (op instanceof MicroOp.Load load)
            return s.withRegister(node(load.reg()), read(s, load.addr(), source));
        if (op instanceof MicroOp.Store store)
            return source == null ? store(s, store.addr(), s.get(node(store.reg())))
                    : s.withMem(source, s.get(node(store.reg())));
        if (op instanceof MicroOp.Adc add) return alu(s, AluOp.PLUS, read(s, add.addr(), source));
        if (op instanceof MicroOp.Sbc sub) return alu(s, AluOp.MINUS, read(s, sub.addr(), source));
        if (op instanceof MicroOp.And and) return alu(s, AluOp.AND, read(s, and.addr(), source));
        if (op instanceof MicroOp.Ora or) return alu(s, AluOp.OR, read(s, or.addr(), source));
        if (op instanceof MicroOp.Eor xor) return alu(s, AluOp.XOR, read(s, xor.addr(), source));
        throw new IllegalArgumentException("Unmodeled byte operation " + op);
    }

    private static ValueSlot ax(MachineState s) {
        ValueSlot a = s.get(ResourceNode.A), x = s.get(ResourceNode.X);
        if (a instanceof ValueSlot.Unknown || x instanceof ValueSlot.Unknown) return ValueSlot.UNKNOWN;
        return AluOp.AND.goal(a, x);
    }

    private static MachineState alu(MachineState state, AluOp op, ValueSlot right) {
        ValueSlot left = state.get(ResourceNode.A);
        CarryState carry = op.requiredCarry();
        boolean known = !(left instanceof ValueSlot.Unknown) && !(right instanceof ValueSlot.Unknown)
                && (carry == null || state.carry() == carry && state.flags().d() != FlagState.Bit.SET);
        MachineState result = state.withRegister(ResourceNode.A,
                known ? ValueSlotAlgebra.canonicalResult(op, left, right) : ValueSlot.UNKNOWN);
        return carry == null ? result : result.withCarry(CarryState.UNKNOWN);
    }

    /** A macro writing a complete pointer also overwrites both byte aliases. */
    static MachineState withPointer(MachineState state, ScratchSlot ptr, ValueSlot.WordValue word) {
        return state.withMem(new MemKey.Scratch(ptr), word.lo())
                .withMem(new MemKey.ScratchOff(ptr, 1), word.hi())
                .withMem(new MemKey.ScratchPtr(ptr), word);
    }

    static MachineState store(MachineState state, Addr addr, ValueSlot value) {
        MemKey key = memoryKey(addr);
        MachineState next = state.withMem(key, value);
        // Wide operands may also expose the low byte under an explicit +0 key.
        if (key instanceof MemKey.Binding base) {
            MemKey low = new MemKey.BindingOff(base.name(), 0);
            if (state.memKeys().contains(low)) next = next.withMem(low, value);
        } else if (key instanceof MemKey.BindingOff off && off.offset() == 0) {
            MemKey base = new MemKey.Binding(off.name());
            if (state.memKeys().contains(base)) next = next.withMem(base, value);
        }
        ScratchSlot ptr = key instanceof MemKey.Scratch a ? a.slot()
                : key instanceof MemKey.ScratchOff b ? b.slot() : null;
        if (ptr == null || ptr.byteSize() != 2) return next;
        ValueSlot lo = next.getMem(new MemKey.Scratch(ptr));
        ValueSlot hi = next.getMem(new MemKey.ScratchOff(ptr, 1));
        ValueSlot word = ValueSlot.UNKNOWN;
        if (!(lo instanceof ValueSlot.Unknown) && !(hi instanceof ValueSlot.Unknown)) {
            word = new ValueSlot.WordValue(lo, hi);
            // Addr.absOff(name, 0) uses the base binding for the low byte.
            if (hi instanceof ValueSlot.ByteOf h && h.byteIndex() == 1
                    && (lo.equals(h.operand()) || lo.equals(new ValueSlot.ByteOf(h.operand(), 0))))
                word = h.operand();
        }
        return next.withMem(new MemKey.ScratchPtr(ptr), word);
    }

    static ValueSlot read(MachineState state, Addr addr, MemKey source) {
        if (addr instanceof Addr.ImmInt literal) return new ValueSlot.Const(literal.value());
        if (source == null && addr instanceof Addr.ImmStr imm) return immediate(state, imm.value());
        if (source != null) return state.getMem(source);
        if (addr instanceof Addr.AbsIdxX x)
            return indexed(new ValueSlot.Binding(x.binding()), state.get(ResourceNode.X));
        if (addr instanceof Addr.AbsIdxY y)
            return indexed(new ValueSlot.Binding(y.binding()), state.get(ResourceNode.Y));
        if (addr instanceof Addr.ZpIndY y)
            return indexed(state.getMem(new MemKey.Binding(y.binding())), state.get(ResourceNode.Y));
        if (addr instanceof Addr.ZpIndIdx z)
            return indexed(state.getMem(new MemKey.Binding(z.binding())), state.get(node(z.reg())));
        if (addr instanceof Addr.ZpInd z)
            return indexed(state.getMem(new MemKey.Binding(z.binding())), new ValueSlot.Const(0));
        if (addr instanceof Addr.ZpScratchIndIdx pair)
            return indexed(state.getMem(new MemKey.ScratchPtr(pair.slot())), state.get(node(pair.reg())));
        if (!direct(addr)) return ValueSlot.UNKNOWN;
        MemKey key = memoryKey(addr);
        ValueSlot value = state.getMem(key);
        if (value instanceof ValueSlot.Unknown && key instanceof MemKey.Binding base)
            return state.getMem(new MemKey.BindingOff(base.name(), 0));
        if (value instanceof ValueSlot.Unknown && key instanceof MemKey.BindingOff off) {
            ValueSlot base = state.getMem(new MemKey.Binding(off.name()));
            if (off.offset() == 0) return base;
            if (!(base instanceof ValueSlot.Unknown)) return new ValueSlot.ByteOf(base, off.offset());
        }
        return value;
    }

    /** Decode only the assembler forms produced by scalar bindings and immediates. */
    static ValueSlot immediate(MachineState state, String operand) {
        if (operand.startsWith("#{") && operand.endsWith("}"))
            return state.getMem(new MemKey.Binding(operand.substring(2, operand.length() - 1)));
        if (!operand.startsWith("#") || operand.length() == 1) return ValueSlot.UNKNOWN;
        try {
            int value = operand.startsWith("#$") ? Integer.parseInt(operand.substring(2), 16)
                    : Integer.parseInt(operand.substring(1));
            return new ValueSlot.Const(value);
        } catch (NumberFormatException ignored) {
            return ValueSlot.UNKNOWN;
        }
    }

    static boolean direct(Addr addr) {
        return addr instanceof Addr.Abs || addr instanceof Addr.Zp || addr instanceof Addr.AbsOff
                || addr instanceof Addr.ZpOff || addr instanceof Addr.ZpScratch || addr instanceof Addr.ZpScratchOff;
    }

    private static ValueSlot indexed(ValueSlot base, ValueSlot index) {
        return base instanceof ValueSlot.Unknown || index instanceof ValueSlot.Unknown
                ? ValueSlot.UNKNOWN : new ValueSlot.IndexedLoad(base, index);
    }

    private static MemKey memoryKey(Addr addr) {
        if (addr instanceof Addr.ZpScratch a) return new MemKey.Scratch(a.slot());
        if (addr instanceof Addr.ZpScratchOff a) return new MemKey.ScratchOff(a.slot(), a.offset());
        if (addr instanceof Addr.Zp a) return new MemKey.Binding(a.binding());
        if (addr instanceof Addr.Abs a) return new MemKey.Binding(a.binding());
        if (addr instanceof Addr.ZpOff a) return new MemKey.BindingOff(a.binding(), a.offset());
        if (addr instanceof Addr.AbsOff a) return new MemKey.BindingOff(a.binding(), a.offset());
        throw new IllegalArgumentException("Unmodeled memory address " + addr);
    }

    static ResourceNode node(RegisterId reg) {
        return ResourceNode.valueOf(reg.name());
    }
}
