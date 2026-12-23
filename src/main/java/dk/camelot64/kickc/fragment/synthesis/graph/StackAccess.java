package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.*;

import java.util.ArrayList;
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

    public sealed interface Field permits Scalar, Structure {}
    public record Scalar(int width, boolean signed, WideOperand operand) implements Field {}
    public record Structure(WideOperand size, ValueSlot address) implements Field {}

    /** A caller-visible transfer cannot be split across producers. An intermediate
     * SP or a partially written return slot is not a valid ABI result. For short
     * fixed fields offer both the byte walk and the loop to the cost model. */
    static void emit(ProducerRegistry.Context ctx, ValueSlot.StackTransfer transfer) {
        StackAccess mode = transfer.access();
        WideOperand offset = transfer.offset();
        if (transfer.field() instanceof Scalar field) {
            WideOperand operand = field.operand();
            if (operand.register() != null && !ctx.available(operand.register())) return;
            MicroOps sequence = operand.indexed() ? mode.indexedOperand(ctx, offset, field)
                    : mode.transfer(ctx.cpu(), offset, field.width(), field.signed(), operand);
            offer(ctx, transfer, sequence);
        } else if (transfer.field() instanceof Structure block) {
            WideOperand size = block.size();
            if (size.register() != null && !ctx.available(size.register())) return;
            if (size.storage() == IMMEDIATE && !size.binding().startsWith("c")) {
                int width = Integer.parseInt(size.binding());
                if (width < 1 || width > 255) return;
                if (width <= 4 && block.address() instanceof ValueSlot.Binding direct)
                    offer(ctx, transfer, mode.transfer(ctx.cpu(), offset, width, false,
                            WideOperand.binding(direct.name(), width, false)));
            }
            offer(ctx, transfer, mode.structure(ctx, offset, block));
        }
    }

    private static void offer(ProducerRegistry.Context ctx, ValueSlot.StackTransfer transfer, MicroOps ops) {
        if (ops == null) return;
        ctx.add(s -> s.satisfies(ctx.goal().startState()),
                s -> FragmentTransitions.invalidate(s, ops.clobber()).withMem(MemKey.StackFrame.INSTANCE, transfer), ops);
    }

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
        if (toStack) {
            IntFunction<Addr> source = source(value);
            if (reg == null && source == null) return null;
            // Keep a register byte live across frame setup or a high-first push of extension bytes.
            if (reg != null && reg != Y && (indexed || width > 1)) {
                if (reg != A) ops.add(new MicroOp.Transfer(reg, A));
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

    private static IntFunction<Addr> source(WideOperand value) {
        String name = value.binding();
        return switch (value.storage()) {
            case ZERO_PAGE, MEMORY -> i -> BindingRules.address(name, value.zp(), value.offset() + i);
            case IMMEDIATE -> i -> name.startsWith("c")
                    ? Addr.imm(BindingRules.formatImmediateOffset(name, value.offset() + i))
                    : Addr.imm((int) (Long.parseLong(name) >>> (8 * i)) & 255);
            default -> null;
        };
    }

    /** Resolve pointers and preserve any register index before TSX takes X.
     * WideAccess pins multi-byte indirect destinations before the first write. */
    private MicroOps indexedOperand(ProducerRegistry.Context ctx, WideOperand offset, Scalar field) {
        WideOperand value = field.operand();
        var ops = MicroOps.builder(ctx.cpu());
        if (indexed && value.storage() == ABSOLUTE_INDEXED && value.value() instanceof ValueSlot.IndexedLoad load
                && WideAccess.reg(load.idx()) == X) {
            ops.add(new MicroOp.Transfer(X, A)).add(new MicroOp.Transfer(A, Y));
            value = new WideOperand(new ValueSlot.IndexedLoad(load.ptr(), ProducerRegistry.WORD_INDICES.get(Y)),
                    value.width(), value.signed(), value.offset());
        }
        var plan = new WideAccess(ctx, value);
        var bytes = toStack ? plan.bytes(value, field.width()) : plan.destination(value);
        if (bytes == null || !plan.legal()) return null;
        ops.addAll(plan.ops);
        plan.ops.clear();
        position(ops, offset);
        for (int n = 0; n < bytes.size(); n++) {
            if (indexed && n > 0 && n < field.width()) ops.add(new MicroOp.IncReg(X));
            var part = bytes.get(this == PUSH ? bytes.size() - 1 - n : n);
            Addr address = plan.address(part);
            ops.addAll(plan.ops);
            plan.ops.clear();
            if (toStack) ops.add(new MicroOp.Load(A, address));
            if (n < field.width()) access(ops);
            else if (n == field.width()) extend(ops, field.signed());
            if (!toStack) ops.add(new MicroOp.Store(A, address));
        }
        return ops.build();
    }

    /** Hold the full address across all iterations. In particular index 255
     * selects base+255, then base+256, even if a store aliases the pointer. */
    private static Addr blockAddress(ProducerRegistry.Context ctx, MicroOps.Builder ops, ValueSlot address) {
        if (address instanceof ValueSlot.Binding direct) return new Addr.AbsIdxY(direct.name());
        if (!(address instanceof ValueSlot.IndexedLoad load) || !(load.ptr() instanceof ValueSlot.Binding base))
            return null;
        String name = base.name();
        boolean absolute = name.startsWith("c");
        var setup = new ArrayList<MicroOp>();
        if (load.idx() instanceof ValueSlot.Const index && index.value() == 0) {
            if (absolute) return new Addr.AbsIdxY(name);
            PointerRules.stage(setup, ctx.pointer(), name, name.startsWith("z"), A);
        } else {
            RegisterId reg = WideAccess.reg(load.idx());
            if (reg != null) {
                if (!ctx.available(reg)) return null;
                if (reg != A) setup.add(new MicroOp.Transfer(reg, A));
            } else {
                Addr index = load.idx() instanceof ValueSlot.Const n ? Addr.imm(n.value())
                        : load.idx() instanceof ValueSlot.Binding b ? BindingRules.direct(b.name()) : null;
                if (index == null) return null;
                setup.add(new MicroOp.Load(A, index));
            }
            IndexedAddressRules.addIndex(setup,
                    absolute ? Addr.imm(BindingRules.formatImmediateOffset(name, 0)) : BindingRules.address(name, name.startsWith("z"), 0),
                    absolute ? Addr.imm(BindingRules.formatImmediateOffset(name, 1)) : BindingRules.address(name, name.startsWith("z"), 1),
                    ctx.pointer());
        }
        ops.addAll(setup);
        return new Addr.ZpScratchIndIdx(ctx.pointer(), Y);
    }

    private MicroOps structure(ProducerRegistry.Context ctx, WideOperand offset, Structure block) {
        var ops = MicroOps.builder(ctx.cpu());
        boolean reverse = this == PUSH;
        WideOperand size = block.size();
        RegisterId input = size.register();
        Addr count = BindingRules.direct(size.binding());
        // Capture a register length before address setup can overwrite it.
        boolean liveCount = reverse && input != null && block.address() instanceof ValueSlot.Binding;
        if (input != null && !liveCount) {
            count = new Addr.ZpScratch(ctx.temp());
            ops.add(new MicroOp.Store(input, count));
        } else if (size.storage() == IMMEDIATE && count == null) {
            count = Addr.imm(Integer.parseInt(size.binding()));
        }
        Addr memory = blockAddress(ctx, ops, block.address());
        if (memory == null) return null;
        if (liveCount) {
            if (input != Y) {
                if (input != A) ops.add(new MicroOp.Transfer(input, A));
                ops.add(new MicroOp.Transfer(A, Y));
            }
        } else if (reverse) ops.add(new MicroOp.Load(Y, count));
        else if (input == null && size.storage() != IMMEDIATE) {
            // A pull or load can overwrite the variable holding the length.
            Addr saved = new Addr.ZpScratch(ctx.temp());
            ops.add(new MicroOp.Load(A, count)).add(new MicroOp.Store(A, saved));
            count = saved;
        }
        position(ops, offset);
        if (reverse) count = Addr.imm(0);
        else ops.add(new MicroOp.Load(Y, Addr.imm(0)));
        // A zero-size block performs no access, even if its length is bound at assembly time.
        ops.add(new MicroOp.Cmp(Y, count)).add(new MicroOp.Branch(BranchCond.EQ, "!e+")).add(new MicroOp.Label("!:"));
        if (reverse) ops.add(new MicroOp.DecReg(Y));
        if (toStack) ops.add(new MicroOp.Load(A, memory));
        access(ops);
        if (!toStack) ops.add(new MicroOp.Store(A, memory));
        if (indexed) ops.add(new MicroOp.IncReg(X));
        if (!reverse) ops.add(new MicroOp.IncReg(Y));
        ops.add(new MicroOp.Cmp(Y, count)).add(new MicroOp.Branch(BranchCond.NEQ, "!-")).add(new MicroOp.Label("!e:"));
        return ops.build();
    }
}
