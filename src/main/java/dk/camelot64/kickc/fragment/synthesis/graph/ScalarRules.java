package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.synthesis.graph.ProducerRegistry.Context;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FragmentTransitions.node;

/** Emit register and scalar operations selected by the registry. */
final class ScalarRules {
    private ScalarRules() {}

    private static final List<MicroOp.Swap> SWAPS = List.of(
            new MicroOp.Swap(A, X), new MicroOp.Swap(A, Y), new MicroOp.Swap(X, Y));

    static void transfer(Context ctx, RegisterId src, RegisterId dst, boolean scratch) {
        Addr temp = new Addr.ZpScratch(ctx.temp());
        MicroOp[] instructions = scratch
                ? new MicroOp[]{new MicroOp.Store(src, temp), new MicroOp.Load(dst, temp)}
                : new MicroOp[]{new MicroOp.Transfer(src, dst)};
        ctx.replay(s -> !(s.get(node(src)) instanceof ValueSlot.Unknown)
                && !s.get(node(src)).equals(s.get(node(dst))), instructions);
    }

    /** A HuC6280 swap writes both registers, including the source of a one-way move. */
    static void swap(Context ctx) {
        var resources = ctx.goal().resources();
        for (MicroOp.Swap swap : SWAPS) {
            ResourceNode first = node(swap.first()), second = node(swap.second());
            if (!resources.contains(first) || !resources.contains(second)) continue;
            ctx.replay(s -> !s.get(first).equals(s.get(second)), swap);
        }
    }

    /** Prefer the one-byte, flag-preserving alternative when the target provides it. */
    static boolean clearRegister(Context ctx, RegisterId reg, MemKey source) {
        if (!ctx.goal().resources().contains(node(reg))) return false;
        var clear = new MicroOp.Clear(reg);
        MicroOps ops = MicroOps.tryOf(ctx.cpu(), clear);
        if (ops == null) return false;
        ctx.add(s -> source == null || !(s.getMem(source) instanceof ValueSlot.Unknown),
                s -> FragmentTransitions.step(s, clear, source), ops);
        return true;
    }

    static void literal(Context ctx, ValueSlot.Const value) {
        for (RegisterId reg : ctx.registers()) {
            if (value.value() == 0 && clearRegister(ctx, reg, null)) continue;
            MicroOp load = new MicroOp.LoadImm(reg, "#" + value.value());
            ctx.add(s -> true, s -> s.withRegister(node(reg), value), load);
        }
    }

    static void literalAlu(Context ctx, ValueSlot.Result result) {
        if (!(result.right() instanceof ValueSlot.Const literal)) return;
        MicroOps.Builder builder = MicroOps.builder(ctx.cpu());
        if (!result.op().appendTo(builder, Addr.imm(literal.value()), ctx.cpu())) return;
        MicroOps ops = builder.build();
        ctx.add(s -> s.get(ResourceNode.A).equals(result.left()),
                s -> FragmentTransitions.apply(s, ops), ops);
    }

    static boolean wantsAx(Context ctx, MachineState state) {
        ValueSlot a = state.get(ResourceNode.A), x = state.get(ResourceNode.X);
        return ctx.wants(AluOp.AND, a, x) || ctx.wants(AluOp.AND, x, a);
    }

    /** AXS subtracts an immediate from A & X without borrowing. Equal inputs reduce A & X to X. */
    static void axs(Context ctx) {
        if (!ctx.available(X)) return;
        var and = new MicroOp.Axs(Addr.imm(0));
        if (and.opcode(ctx.cpu()) == null) return;
        if (ctx.operations().contains(AluOp.AND)) ctx.replay(s -> wantsAx(ctx, s), and);
        if (!ctx.destination(X)) return;
        for (var result : ctx.results()) {
            if (result.op() != AluOp.PLUS && result.op() != AluOp.MINUS) continue;
            String immediate = immediate(result.right());
            if (immediate != null) {
                String operand = result.op() == AluOp.MINUS ? immediate : "#-[" + immediate.substring(1) + "]";
                ctx.add(s -> result.left().equals(s.get(ResourceNode.A)) && result.left().equals(s.get(ResourceNode.X)),
                        s -> s.withRegister(ResourceNode.X, result).withCarry(CarryState.UNKNOWN),
                        new MicroOp.Axs(Addr.imm(operand)));
            } else if (result.op() == AluOp.MINUS && (immediate = immediate(result.left())) != null) {
                // c - A = ~A - (-c - 1). Mask the operand for c = $ff.
                String operand = "#<[-[" + immediate.substring(1) + "]-1]";
                ctx.add(s -> result.right().equals(s.get(ResourceNode.A)),
                        s -> s.withRegister(ResourceNode.A, AluOp.XOR.goal(result.right(), new ValueSlot.Const(255)))
                                .withRegister(ResourceNode.X, result).withCarry(CarryState.UNKNOWN),
                        new MicroOp.Eor(Addr.imm(255)), new MicroOp.Transfer(A, X), new MicroOp.Axs(Addr.imm(operand)));
            }
        }
    }

    private static String immediate(ValueSlot term) {
        if (term instanceof ValueSlot.Const c) return "#" + c.value();
        return term instanceof ValueSlot.Binding b && BindingRules.isConstantBinding(b.name())
                ? BindingRules.formatImmediate(b.name()) : null;
    }

    static void scratchAlu(Context ctx, RegisterId source) {
        Addr temp = new Addr.ZpScratch(ctx.temp());
        MicroOp store = new MicroOp.Store(source, temp);
        if (store.info(ctx.cpu()) == null) return;
        arithmetic(ctx, temp, null, s -> s.get(node(source)), store);
    }

    /** Direct operands and register spills share the same operand test and transition. */
    static void arithmetic(Context ctx, Addr address, MemKey key,
                           Function<MachineState, ValueSlot> right, MicroOp... prefix) {
        for (AluOp op : ctx.operations()) {
            MicroOps.Builder builder = MicroOps.builder(ctx.cpu());
            for (MicroOp step : prefix) builder.add(step);
            if (!op.appendTo(builder, address, ctx.cpu())) continue;
            MicroOps ops = builder.build();
            ctx.add(
                    s -> ctx.wants(op, s.get(ResourceNode.A), right.apply(s)),
                    s -> FragmentTransitions.apply(s, ops, key), ops);
        }
    }

    /** The indexed minuend can add the one's complement of A with carry set. */
    static void subtractIndexed(Context ctx) {
        for (var result : ctx.results()) {
            if (result.op() != AluOp.MINUS || !(result.left() instanceof ValueSlot.IndexedLoad load)
                    || !(load.ptr() instanceof ValueSlot.Binding base)) continue;
            RegisterId index = WideAccess.reg(load.idx());
            if (index == null || !ctx.available(index)) continue;
            Addr address = PointerRules.directAddress(base.name(), index);
            if (address == null) continue;
            MemKey key = new MemKey.Binding(base.name());
            subtractIndexed(ctx, result, address,
                    s -> base.equals(s.getMem(key)) && load.idx().equals(s.get(node(index))));
        }
    }

    static void subtractIndexed(Context ctx, ValueSlot.Result result, Addr address, Predicate<MachineState> ready) {
        ctx.add(s -> result.right().equals(s.get(ResourceNode.A)) && ready.test(s) && s.flags().d() != FlagState.Bit.SET,
                s -> s.withRegister(ResourceNode.A, result).withCarry(CarryState.UNKNOWN),
                new MicroOp.Eor(Addr.imm(255)), new MicroOp.Sec(), new MicroOp.Adc(address));
    }

    /** Recover the exact two-byte supplier shared by narrowing shifts and Boolean comparisons. */
    static WideOperand wordSource(ValueSlot.WordValue word) {
        String binding = PointerRules.pointerBinding(word);
        if (binding != null)
            return ProducerRegistry.INPUT_REGISTERS.containsKey(binding) ? null : WideOperand.binding(binding, 2, false);
        var load = IndexedAddressRules.wordRead(word);
        if (load == null || load.ptr() instanceof ValueSlot.Binding base
                && !ProducerRegistry.WIDE_POINTERS.containsKey(base.name().charAt(0))) return null;
        return new WideOperand(load, 2, false, 0);
    }

    static void reverseSubtract(Context ctx, RegisterId src) {
        Addr temp = new Addr.ZpScratch(ctx.temp());
        ctx.replay(s -> ctx.wants(AluOp.MINUS, s.get(node(src)), s.get(ResourceNode.A)),
                new MicroOp.Store(A, temp), new MicroOp.Transfer(src, A),
                new MicroOp.Sec(), new MicroOp.Sbc(temp));
    }

    static void doubleAccumulator(Context ctx) {
        ctx.add(s -> ctx.wants(AluOp.PLUS, s.get(ResourceNode.A), s.get(ResourceNode.A)),
                s -> s.withRegister(ResourceNode.A,
                        new ValueSlot.Result(AluOp.PLUS, s.get(ResourceNode.A), s.get(ResourceNode.A)))
                        .withCarry(CarryState.UNKNOWN), new MicroOp.Asl(Addr.acc()));
    }

    static void negate(Context ctx, RegisterId src) {
        ResourceNode source = node(src);
        Function<MachineState, ValueSlot.Result> result = s ->
                new ValueSlot.Result(AluOp.MINUS, new ValueSlot.Const(0), s.get(source));
        if (src == A && new MicroOp.Neg().opcode(ctx.cpu()) != null) {
            ctx.add(s -> ctx.results().contains(result.apply(s)),
                    s -> s.withRegister(ResourceNode.A, result.apply(s)), new MicroOp.Neg());
            return;
        }
        MicroOp invert = new MicroOp.Eor(Addr.imm("#$ff"));
        MicroOp[] ops = src == A
                ? new MicroOp[]{invert, new MicroOp.Clc(), new MicroOp.Adc(Addr.imm("#$01"))}
                : new MicroOp[]{new MicroOp.DecReg(src), new MicroOp.Transfer(src, A), invert};
        ctx.add(s -> !(s.get(source) instanceof ValueSlot.Unknown) && ctx.results().contains(result.apply(s)),
                s -> {
                    MachineState next = s.withRegister(ResourceNode.A, result.apply(s));
                    return src == A ? next.withCarry(CarryState.UNKNOWN)
                            : next.withRegister(source, ValueSlotAlgebra.applyDelta(s.get(source), -1));
                }, ops);
    }

    /** Registers may walk a delta. Memory updates must finish it in one step. */
    static void adjust(Context ctx, RegisterId register, BindingRules.Bound memory, int delta) {
        boolean index = register != null && register != A;
        Addr address = memory == null ? Addr.acc() : memory.address();
        MicroOp step = index
                ? (delta > 0 ? new MicroOp.IncReg(register) : new MicroOp.DecReg(register))
                : (delta > 0 ? new MicroOp.Inc(address) : new MicroOp.Dec(address));
        Function<MachineState, ValueSlot> read = memory == null
                ? s -> s.get(node(register)) : s -> s.getMem(memory.key());
        ctx.add(s -> {
            ValueSlot current = read.apply(s);
            if (current instanceof ValueSlot.Unknown) return false;
            for (var target : ctx.results()) {
                int remaining = ValueSlotAlgebra.remainingDeltaTo(current, target).orElse(0);
                if ((memory == null ? Integer.signum(remaining) : remaining) == delta) return true;
            }
            return false;
        }, s -> {
            ValueSlot next = ValueSlotAlgebra.applyDelta(read.apply(s), delta);
            return memory == null ? s.withRegister(node(register), next) : s.withMem(memory.key(), next);
        }, step);
    }

    /** Map the sign bit in A to $00 or $ff without depending on the incoming carry. */
    static final List<MicroOp> SIGN_FILL = List.of(
            new MicroOp.Ora(Addr.imm("#$7f")), new MicroOp.Branch(BranchCond.MINUS, "!+"),
            new MicroOp.LoadImm(A, "#0"), new MicroOp.Label("!:"));

    static void signExtend(Context ctx) {
        ctx.add(s -> !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown)
                        && ctx.goal().goalState().containsSubterm(new ValueSlot.SignExtend(s.get(ResourceNode.A))),
                s -> s.withRegister(ResourceNode.A, new ValueSlot.SignExtend(s.get(ResourceNode.A))),
                SIGN_FILL.toArray(MicroOp[]::new));
    }
}
