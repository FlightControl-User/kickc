package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.synthesis.graph.ProducerRegistry.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;

/** Shift operations shared by accumulator, memory, counted and multi-byte rules. */
final class ShiftRules {
    private ShiftRules() {}

    /** The first byte starts a carry chain. The remaining bytes rotate through it. */
    record Definition(Function<Addr, MicroOp> first, Function<Addr, MicroOp> following,
                              int stride, boolean signCarry) {
        void start(List<MicroOp> ops, Addr target) {
            if (signCarry) {
                if (!(target instanceof Addr.Acc)) ops.add(new MicroOp.Load(RegisterId.A, target));
                ops.add(new MicroOp.Cmp(RegisterId.A, Addr.imm("#$80")));
            }
            ops.add(first.apply(target));
        }
    }

    /** A fused shift is available only when all its typed instructions are legal. */
    record Shortcut(int count, List<MicroOp> ops) {
        static Shortcut masked(ShiftOp rotate, int count, int mask) {
            // A 6502 rotate cycles through nine bits including carry.
            var ops = new ArrayList<MicroOp>();
            var rotation = ProducerRegistry.SHIFTS.get(rotate);
            for (int i = 0; i < 9 - count; i++) rotation.start(ops, Addr.acc());
            ops.add(new MicroOp.And(Addr.imm(mask)));
            return new Shortcut(count, List.copyOf(ops));
        }
    }

    /** At least one byte per single shift. Take the cheapest way to advance
     * AT LEAST n bits: a shorter prefix in another register can still win
     * when a seven-bit shortcut is cheaper than six single shifts. */
    static int[] lowerBounds(ValueSlot.Shifted goal, Cpu65xx cpu) {
        int count = Math.max(0, Math.min(Byte.SIZE, goal.count()));
        int[] costs = new int[count + 1];
        for (int n = 1; n <= count; n++) costs[n] = n;
        for (Shortcut option : ProducerRegistry.SHIFT_SHORTCUTS.getOrDefault(goal.op(), List.of())) {
            if (option.count() > goal.count()) continue;
            var sequence = MicroOps.tryOf(cpu, option.ops().toArray(MicroOp[]::new));
            if (sequence == null) continue;
            for (int n = 1; n <= count; n++) {
                int rest = Math.max(0, n - option.count());
                costs[n] = Math.min(costs[n], sequence.bytes() + costs[rest]);
            }
        }
        if (goal.operand() instanceof ValueSlot.WordValue && rightShift(goal)) {
            // Projecting a whole byte costs just one load. For a partial
            // projection each direction reads both bytes, then shifts the pair.
            int projected = highOnly(goal) ? 2 + costs[highBits(goal)]
                    : 4 + 2 * Math.min(goal.count(), Byte.SIZE - goal.count());
            for (int n = 1; n <= count; n++) costs[n] = Math.min(costs[n], projected);
        }
        return costs;
    }

    private record Target(Addr address, Function<MachineState, ValueSlot> read,
                          BiFunction<MachineState, ValueSlot, MachineState> write) {}
    private static final Target ACC = new Target(Addr.acc(), s -> s.get(ResourceNode.A),
            (s, v) -> s.withRegister(ResourceNode.A, v));

    /** The native signed shift reproduces the sign bit without seeding carry. */
    private static void shiftAccumulator(Context ctx, List<MicroOp> ops, ShiftOp shift) {
        if (shift == ShiftOp.ASR && new MicroOp.Asr().opcode(ctx.cpu()) != null)
            ops.add(new MicroOp.Asr());
        else ProducerRegistry.SHIFTS.get(shift).start(ops, ACC.address());
    }

    static void accumulator(Context ctx) {
        for (ShiftOp shift : ctx.shifts()) {
            List<MicroOp> ops = new ArrayList<>();
            shiftAccumulator(ctx, ops, shift);
            emit(ctx, ACC, shift, 1, ops);
            for (Shortcut option : ProducerRegistry.SHIFT_SHORTCUTS.getOrDefault(shift, List.of()))
                emit(ctx, ACC, shift, option.count(), option.ops());
        }
    }

    static void memory(Context ctx, MemKey.Binding key, boolean zp) {
        Target target = new Target(BindingRules.address(key.name(), zp, 0), s -> s.getMem(key),
                (s, v) -> s.withMem(key, v));
        for (ShiftOp shift : ctx.shifts()) {
            Definition def = ProducerRegistry.SHIFTS.get(shift);
            // The sign-carry sequence also writes A, so only offer it through ACC.
            if (!def.signCarry()) emit(ctx, target, shift, 1, List.of(def.first().apply(target.address())));
        }
    }

    private static void emit(Context ctx, Target target, ShiftOp shift, int count, List<MicroOp> ops) {
        ctx.add(s -> ctx.wantsShift(shift, target.read().apply(s), count),
                s -> target.write().apply(s, ValueSlotAlgebra.applyShift(shift, target.read().apply(s), count))
                        .withCarry(CarryState.UNKNOWN), ops.toArray(MicroOp[]::new));
    }

    private static boolean rightShift(ValueSlot.Shifted shift) {
        return shift.op() == ShiftOp.ASR || shift.op() == ShiftOp.LSR;
    }

    private static boolean highOnly(ValueSlot.Shifted shift) { return shift.count() >= Byte.SIZE; }

    private static int highBits(ValueSlot.Shifted shift) {
        return Math.min(Byte.SIZE, shift.count() - Byte.SIZE);
    }

    /** (word >> k) & 255 equals the high byte of word << (8-k), for
     * either signedness and 1 <= k <= 7. The outgoing carry differs. */
    static void narrow(Context ctx, boolean reverse) {
        if (!(ctx.goal().goalState().get(ResourceNode.A) instanceof ValueSlot.Shifted shift)
                || !(shift.operand() instanceof ValueSlot.WordValue word)
                || !rightShift(shift) || shift.count() < 1) return;
        WideOperand source = ScalarRules.wordSource(word);
        if (source == null) return;
        if (reverse) {
            if (highOnly(shift) || !ctx.goal().goalState().flags().equals(FlagState.EMPTY)) return;
            for (Reverse option : ProducerRegistry.REVERSE_WORD_SHIFTS) option.emit(ctx, source, shift);
            return;
        }

        WideAccess plan = new WideAccess(ctx, source);
        var bytes = plan.bytes(source, 2);
        if (bytes == null) return;
        plan.load(bytes.get(1));
        if (highOnly(shift)) {
            int remaining = highBits(shift);
            if (ctx.goal().goalState().flags().equals(FlagState.EMPTY)) {
                for (Shortcut option : ProducerRegistry.SHIFT_SHORTCUTS.getOrDefault(shift.op(), List.of())) {
                    if (option.count() != remaining) continue;
                    int start = plan.ops.size();
                    plan.ops.addAll(option.ops());
                    finish(ctx, plan, shift);
                    plan.ops.subList(start, plan.ops.size()).clear();
                }
            }
            for (int i = 0; i < remaining; i++) shiftAccumulator(ctx, plan.ops, shift.op());
        } else {
            // The unsigned pair operation also gives the correct low byte of a signed shift.
            pair(plan, bytes.get(0), ShiftOp.LSR, shift.count());
        }
        finish(ctx, plan, shift);
    }

    /** Start with the byte supplying carry in A, then load the result lane. */
    private static void pair(WideAccess plan, WideAccess.Read result, ShiftOp direction, int count) {
        Definition step = ProducerRegistry.SHIFTS.get(direction);
        if (count == 1) {
            step.start(plan.ops, Addr.acc());
            plan.load(result);
            plan.ops.add(step.following().apply(Addr.acc()));
        } else {
            var temp = new Addr.ZpScratch(plan.scratch(1));
            plan.ops.add(new MicroOp.Store(RegisterId.A, temp));
            plan.load(result);
            rotate(plan, step, count, temp, Addr.acc());
        }
    }

    private static void rotate(WideAccess plan, Definition step, int count, Addr first, Addr second) {
        for (int i = 0; i < count; i++) {
            step.start(plan.ops, first);
            plan.ops.add(step.following().apply(second));
        }
    }

    record Reverse(boolean lowFirst, RegisterId spare) {
        void emit(Context ctx, WideOperand source, ValueSlot.Shifted shift) {
            if (lowFirst && !source.independent() && !ctx.goal().addresses().canReorderReads(source)) return;
            if (spare != null && !ctx.available(spare)) return;
            int count = Byte.SIZE - shift.count();
            WideAccess plan = new WideAccess(ctx, source);
            var bytes = plan.bytes(source, 2);
            if (bytes == null) return;
            var low = bytes.get(0);
            var high = bytes.get(1);
            Definition step = ProducerRegistry.SHIFTS.get(ShiftOp.ASL);
            if (lowFirst) {
                plan.load(low);
                pair(plan, high, ShiftOp.ASL, count);
            } else if (spare == null) {
                // Buffer the high byte. On the last step LDA preserves the
                // carry from ASL, so the final rotation can write A directly.
                Addr temp = new Addr.ZpScratch(plan.scratch(1));
                plan.load(high);
                plan.ops.add(new MicroOp.Store(RegisterId.A, temp));
                plan.load(low);
                rotate(plan, step, count - 1, Addr.acc(), temp);
                step.start(plan.ops, Addr.acc());
                plan.ops.add(new MicroOp.Load(RegisterId.A, temp));
                plan.ops.add(step.following().apply(Addr.acc()));
            } else if (count == 1) {
                // The second read must still use its original effective index.
                if (source.indexed() && (spare == RegisterId.Y && WideAccess.needsY(source)
                        || source.value() instanceof ValueSlot.IndexedLoad load && WideAccess.reg(load.idx()) == spare)) return;
                plan.ops.add(new MicroOp.Load(spare, plan.address(high)));
                plan.load(low);
                step.start(plan.ops, Addr.acc());
                plan.ops.add(new MicroOp.Transfer(spare, RegisterId.A));
                plan.ops.add(step.following().apply(Addr.acc()));
            } else {
                Addr temp = new Addr.ZpScratch(plan.scratch(1));
                plan.load(high);
                plan.ops.add(new MicroOp.Load(spare, plan.address(low)));
                plan.ops.add(new MicroOp.Store(spare, temp));
                rotate(plan, step, count, temp, Addr.acc());
            }
            finish(ctx, plan, shift);
        }
    }

    private static void finish(Context ctx, WideAccess plan, ValueSlot.Shifted shift) {
        if (!plan.fitsScratch()) return;
        MicroOps sequence = MicroOps.tryOf(ctx.cpu(), plan.ops.toArray(MicroOp[]::new));
        if (sequence == null || sequence.clobber().isRegisterY() && !ctx.available(RegisterId.Y)) return;
        ctx.add(s -> s.satisfies(ctx.goal().startState()),
                s -> FragmentTransitions.invalidate(s, sequence.clobber()).withRegister(ResourceNode.A, shift),
                sequence);
    }

    static void byRegister(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.ByteShiftBySpec spec)
                || !(spec.countValue() instanceof ValueSlot.Binding binding)) return;
        Addr countAddress = binding.name().startsWith("z") ? BindingRules.direct(binding.name()) : null;
        if (spec.dstNode() != ResourceNode.A && countAddress == null) return;
        RegisterId input = WideAccess.reg(spec.srcValue());
        boolean countInA = WideAccess.reg(binding) == RegisterId.A;
        RegisterId counter = countInA || countAddress != null
                ? (input == RegisterId.X ? RegisterId.Y : RegisterId.X)
                : ProducerRegistry.shiftCounter(binding.name());
        if (counter == null || !ctx.available(counter)) return;
        List<MicroOp> ops = new ArrayList<>();
        if (countInA) ops.add(new MicroOp.Transfer(RegisterId.A, counter));
        if (input != null) {
            if (!ctx.available(input)) return;
            if (input != RegisterId.A) ops.add(new MicroOp.Transfer(input, RegisterId.A));
        } else {
            Addr source = spec.srcValue() instanceof ValueSlot.Binding b ? BindingRules.direct(b.name())
                    : spec.srcValue() instanceof ValueSlot.Const c ? Addr.imm(c.value()) : null;
            if (source == null) return;
            ops.add(new MicroOp.Load(RegisterId.A, source));
        }
        // Keep the original loop variable intact.
        if (countAddress != null) ops.add(new MicroOp.Load(counter, countAddress));
        List<MicroOp> step = new ArrayList<>();
        shiftAccumulator(ctx, step, spec.shiftOp());
        counted(ops, counter, step);
        var result = new ValueSlot.ShiftedBy(spec.shiftOp(), spec.countValue(), spec.srcValue());
        // A runtime-counted shift is a single producer, including the final store.
        var target = spec.dstNode() == ResourceNode.M ? new MemKey.Binding(spec.dstBinding()) : null;
        if (target != null) ops.add(new MicroOp.Store(RegisterId.A, Addr.zp(target.name())));
        ctx.add(s -> s.satisfies(ctx.goal().startState()),
                s -> {
                    var next = s.withRegister(ResourceNode.A, result)
                            .withRegister(FragmentTransitions.node(counter), new ValueSlot.Const(0)).withCarry(CarryState.UNKNOWN);
                    return target == null ? next : next.withMem(target, result);
                },
                ops.toArray(MicroOp[]::new));
    }

    /** Copying the input may change Z. Always test the counter before executing a step. */
    static void counted(List<MicroOp> ops, RegisterId counter, List<MicroOp> step) {
        ops.add(new MicroOp.Cmp(counter, Addr.imm("#0")));
        ops.add(new MicroOp.Branch(BranchCond.EQ, "!e+"));
        ops.add(new MicroOp.Label("!:"));
        ops.addAll(step);
        ops.add(new MicroOp.DecReg(counter));
        ops.add(new MicroOp.Branch(BranchCond.NEQ, "!-"));
        ops.add(new MicroOp.Label("!e:"));
    }

    static void wideStep(List<MicroOp> ops, ShiftOp shift, int width, IntFunction<Addr> address) {
        Definition def = ProducerRegistry.SHIFTS.get(shift);
        int start = def.stride() > 0 ? 0 : width - 1;
        def.start(ops, address.apply(start));
        for (int i = 1; i < width; i++) {
            ops.add(def.following().apply(address.apply(start + i * def.stride())));
        }
    }

}
