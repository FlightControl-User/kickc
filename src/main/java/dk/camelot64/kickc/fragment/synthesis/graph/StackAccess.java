package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.*;

import java.util.function.IntFunction;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.WideOperand.Storage.*;

/** Stack values are little endian. Only a push walks the object backwards. */
public enum StackAccess {
    PUSH(true, false), PULL(false, false), STORE(true, true), LOAD(false, true);

    private final boolean toStack, indexed;
    private static final Addr PAGE = new Addr.StackPageX();

    StackAccess(boolean toStack, boolean indexed) {
        this.toStack = toStack;
        this.indexed = indexed;
    }

    public boolean toStack() { return toStack; }
    public boolean indexed() { return indexed; }

    /** The next free byte and the two return-address bytes precede the frame.
     * Add the displacement in eight bits, then increment X between bytes so $1ff wraps to $100. */
    private void position(MicroOps.Builder ops, WideOperand offset) {
        if (!indexed) return;
        String name = offset.binding();
        Addr displacement = name.startsWith("c") ? Addr.imm("#<{" + name + "}+3")
                : Addr.imm((Integer.parseInt(name) + 3) & 255);
        ops.add(new MicroOp.Tsx()).add(new MicroOp.Transfer(X, A)).add(new MicroOp.Clc())
                .add(new MicroOp.Adc(displacement)).add(new MicroOp.Transfer(A, X));
    }

    public MicroOps padding(Cpu65xx cpu, long bytes) {
        return padding(cpu, bytes, FragmentGraphPolicy.defaultPolicy().objective());
    }

    /** Compare repeated single-byte accesses with one eight-bit stack pointer adjustment. */
    public MicroOps padding(Cpu65xx cpu, long bytes, FragmentGraphPolicy.Objective objective) {
        if (indexed || bytes < 1 || bytes > 255) return null;
        int count = (int) bytes;
        int delta = toStack ? -count : count;
        var adjust = MicroOps.builder(cpu).add(new MicroOp.Tsx()).add(new MicroOp.Transfer(X, A));
        // A and X both hold SP, so AXS computes SP - (-delta) with no input borrow.
        if (!adjust.tryAdd(new MicroOp.Axs(Addr.imm(-delta & 255))))
            adjust.add(new MicroOp.Clc()).add(new MicroOp.Adc(Addr.imm(delta & 255))).add(new MicroOp.Transfer(A, X));
        MicroOps direct = adjust.add(new MicroOp.Txs()).build();
        MicroOp single = toStack ? new MicroOp.Push(A) : new MicroOp.Pull(A);
        var cost = single.info(cpu);
        if (objective.compare(direct.bytes(), direct.cycles(), cost.bytes() * count, cost.cycles() * count) < 0)
            return direct;
        var repeated = MicroOps.builder(cpu);
        for (int i = 0; i < count; i++) repeated.add(single);
        return repeated.build();
    }

    private void access(MicroOps.Builder ops) {
        switch (this) {
            case PUSH -> ops.add(new MicroOp.Push(A));
            case PULL -> ops.add(new MicroOp.Pull(A));
            case STORE -> ops.add(new MicroOp.Store(A, PAGE));
            case LOAD -> ops.add(new MicroOp.Load(A, PAGE));
        }
    }

    public MicroOps transfer(Cpu65xx cpu, WideOperand offset, int width, boolean signed, WideOperand value) {
        var ops = MicroOps.builder(cpu);
        RegisterId reg = value.register();
        if (reg == Z) return null;
        if (toStack) {
            IntFunction<Addr> source = source(ops, value);
            if (reg == null && source == null) return null;
            // Keep a register byte live across frame setup or a high-first push of extension bytes.
            if (reg != null && reg != Y && (indexed || width > 1)) {
                if (reg == X) ops.add(new MicroOp.Transfer(X, A));
                ops.add(new MicroOp.Transfer(A, Y));
                reg = Y;
            }
            position(ops, offset);
            int high = value.width() - 1;
            for (int n = 0; n < width; n++) {
                int i = this == PUSH ? width - 1 - n : n;
                if (n > 0 && indexed) ops.add(new MicroOp.IncReg(X));
                if (i <= high) read(ops, reg, source, i);
                else if (n == 0 || this != PUSH && i == high + 1) {
                    if (value.signed() && this == PUSH) read(ops, reg, source, high);
                    extend(ops, value.signed());
                }
                access(ops);
            }
        } else {
            if (reg == null && value.storage() != MEMORY && value.storage() != ZERO_PAGE) return null;
            position(ops, offset);
            for (int i = 0; i < value.width(); i++) {
                if (i < width) {
                    if (indexed && i > 0) ops.add(new MicroOp.IncReg(X));
                    access(ops);
                } else if (i == width) extend(ops, signed);
                if (reg == null) ops.add(new MicroOp.Store(A, BindingRules.address(value.binding(), value.zp(), i)));
                else if (reg != A) ops.add(new MicroOp.Transfer(A, reg));
            }
        }
        return ops.build();
    }

    private static void extend(MicroOps.Builder ops, boolean signed) {
        if (signed) ops.addAll(ScalarRules.SIGN_FILL);
        else ops.add(new MicroOp.LoadImm(A, "#0"));
    }

    private static void read(MicroOps.Builder ops, RegisterId reg, IntFunction<Addr> source, int i) {
        if (reg == null) ops.add(new MicroOp.Load(A, source.apply(i)));
        else if (reg != A) ops.add(new MicroOp.Transfer(reg, A));
    }

    private IntFunction<Addr> source(MicroOps.Builder ops, WideOperand value) {
        String name = value.binding();
        return switch (value.storage()) {
            case ZERO_PAGE, MEMORY -> i -> BindingRules.address(name, value.zp(), value.offset() + i);
            case IMMEDIATE -> i -> name.startsWith("c")
                    ? Addr.imm(BindingRules.formatImmediateOffset(name, value.offset() + i))
                    : Addr.imm((int) (Long.parseLong(name) >>> (8 * i)) & 255);
            case ABSOLUTE_INDEXED -> {
                var address = indexed ? null : absolute(ops, (ValueSlot.IndexedLoad) value.value());
                yield address == null ? null : i -> address.apply(value.offset() + i);
            }
            default -> null;
        };
    }

    private static IntFunction<Addr> absolute(MicroOps.Builder ops, ValueSlot.IndexedLoad load) {
        String base = ((ValueSlot.Binding) load.ptr()).name();
        if (load.idx() instanceof ValueSlot.Const c) return i -> Addr.absOff(base, c.value() + i);
        RegisterId reg = WideAccess.reg(load.idx());
        if (reg == null && load.idx() instanceof ValueSlot.Binding b) {
            Addr index = BindingRules.direct(b.name());
            if (index == null) return null;
            ops.add(new MicroOp.Load(Y, index));
        } else if (reg != X && reg != Y) return null;
        return i -> IndexedAddressRules.absoluteOffset(base, reg == null ? Y : reg, i);
    }

    public MicroOps structure(Cpu65xx cpu, WideOperand offset, WideOperand size, String binding) {
        if (size.storage() != IMMEDIATE && !(this == PUSH && size.register() == Y)) return null;
        if (size.storage() == IMMEDIATE && !size.binding().startsWith("c")) {
            int width = Integer.parseInt(size.binding());
            if (width == 0) return null;
            if (width <= 4) return transfer(cpu, offset, width, false, WideOperand.binding(binding, width, false));
        }
        var ops = MicroOps.builder(cpu);
        position(ops, offset);
        boolean reverse = this == PUSH;
        Addr count = size.register() == Y ? null : BindingRules.direct(size.binding());
        if (size.register() != Y && count == null) count = Addr.imm(Integer.parseInt(size.binding()));
        if (reverse) {
            if (count != null) ops.add(new MicroOp.Load(Y, count));
            count = Addr.imm(0);
        } else ops.add(new MicroOp.Load(Y, Addr.imm(0)));
        // A zero-size block performs no access, even if its length is bound at assembly time.
        ops.add(new MicroOp.Cmp(Y, count)).add(new MicroOp.Branch(BranchCond.EQ, "!e+")).add(new MicroOp.Label("!:"));
        if (reverse) ops.add(new MicroOp.DecReg(Y));
        Addr memory = new Addr.AbsIdxY(binding);
        if (toStack) ops.add(new MicroOp.Load(A, memory));
        access(ops);
        if (!toStack) ops.add(new MicroOp.Store(A, memory));
        if (indexed) ops.add(new MicroOp.IncReg(X));
        if (!reverse) ops.add(new MicroOp.IncReg(Y));
        ops.add(new MicroOp.Cmp(Y, count)).add(new MicroOp.Branch(BranchCond.NEQ, "!-")).add(new MicroOp.Label("!e:"));
        return ops.build();
    }
}
