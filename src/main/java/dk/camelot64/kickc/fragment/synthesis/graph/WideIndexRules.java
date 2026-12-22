package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal.MultiByteAluSpec;
import dk.camelot64.kickc.fragment.synthesis.graph.ProducerRegistry.Context;

import java.util.function.IntFunction;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.WideOperand.Storage.ABSOLUTE_INDEXED;

/** Carry-chain schedules which use one index register for the address or sign. */
final class WideIndexRules {
    private WideIndexRules() {}

    /** Absolute,Y has no native INC/DEC on a 6502. A skipped high access is
     * only legal for ordinary memory and when neither path owes status flags. */
    static boolean canSkipHigh(Context ctx, WideOperand dst) {
        return dst.storage() == ABSOLUTE_INDEXED && ctx.available(Y)
                && dst.value() instanceof ValueSlot.IndexedLoad load
                && !(load.idx() instanceof ValueSlot.Const) && WideAccess.reg(load.idx()) != X
                && ctx.goal().goalState().flags().equals(FlagState.EMPTY)
                && ctx.goal().startState().flags().d() != FlagState.Bit.SET
                && ctx.goal().addresses().ordinary(dst);
    }

    /** The low lanes and all deferred stores are complete. No address or
     * source needs restoring after the join. LDA and STA preserve carry. */
    static void conditional(WideAccess plan, MultiByteAluSpec spec, IntFunction<Addr> dst, int start) {
        plan.ops.add(WideRules.skipHigh(spec.aluOp() == AluOp.PLUS));
        for (int i = start; i < spec.dst().width(); i++) {
            Addr target = dst.apply(i);
            plan.ops.add(new MicroOp.Load(A, target));
            plan.ops.add(spec.aluOp().toMicroOp(Addr.imm("#0")));
            plan.ops.add(new MicroOp.Store(A, target));
        }
        plan.ops.add(new MicroOp.Label("!:"));
    }

    /** A memory index normally uses Y. Preloading it into a free X also
     * works when Y is live across the statement or needed by another operand. */
    static void preload(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof MultiByteAluSpec spec) || !ctx.available(X)
                || !(ctx.goal().startState().get(ResourceNode.X) instanceof ValueSlot.Unknown)) return;
        var operands = new WideOperand[]{spec.dst(), spec.left(), spec.right()};
        var indices = new java.util.LinkedHashSet<ValueSlot.Binding>();
        for (var operand : operands) {
            if (operand.storage() == ABSOLUTE_INDEXED && operand.value() instanceof ValueSlot.IndexedLoad load
                    && load.idx() instanceof ValueSlot.Binding index && WideAccess.reg(index) == null
                    && !BindingRules.isConstantBinding(index.name())) indices.add(index);
        }
        for (var index : indices) {
            var plan = new WideAccess(ctx, operands);
            plan.preloadIndex(index);
            WideRules.alu(ctx, spec, WideRules.order(ctx, spec, false), plan);
        }
    }

    /** Only absolute,X supports INC/DEC on the 6502. A single unsigned byte
     * is consumed in full before the first store, including an incoming X. */
    static void indexX(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof MultiByteAluSpec spec)
                || spec.aluOp().requiredCarry() == null || !ctx.available(X)) return;
        WideOperand dst = spec.dst(), wide = spec.left(), low = spec.right();
        if (spec.aluOp().isCommutative() && !wide.sameStart(dst)) {
            wide = spec.right();
            low = spec.left();
        }
        if (dst.storage() != ABSOLUTE_INDEXED || dst.width() < 2 || dst.offset() != 0
                || !wide.sameStart(dst) || wide.width() != dst.width()
                || low.width() != 1 || low.signed() || low.indexed()
                || !(dst.value() instanceof ValueSlot.IndexedLoad load)
                || !(load.ptr() instanceof ValueSlot.Binding base) || !base.name().startsWith("c")) return;
        RegisterId index = WideAccess.reg(load.idx());
        if (index != A && index != X && index != Y || !ctx.available(index)) return;
        if (low.register() == A && (index != X || spec.aluOp() == AluOp.MINUS)) {
            accumulator(ctx, spec, base.name(), index);
            return;
        }
        if (index == X) return;

        // Capture the byte before TAX or TYA. Only the two proven-identical
        // addresses use X; the original goal still controls the input liveness.
        WideAccess plan = new WideAccess(ctx, low);
        if (index == Y) plan.ops.add(new MicroOp.Transfer(Y, A));
        plan.ops.add(new MicroOp.Transfer(A, X));
        var address = new ValueSlot.IndexedLoad(base, ProducerRegistry.WORD_INDICES.get(X));
        var target = new WideOperand(address, dst.width(), dst.signed(), dst.offset());
        var source = new WideOperand(address, wide.width(), wide.signed(), wide.offset());
        WideRules.alu(ctx, new MultiByteAluSpec(target, source, low, spec.aluOp()),
                new WideSchedule(1, false, 0), plan);
    }

    /** Use A directly, including when it also supplies the index. Complementing
     * an unsigned subtrahend turns low-byte subtraction into addition with C set.
     * With a live Y, defer the transfer into X until carry reaches the high byte. */
    private static void accumulator(Context ctx, MultiByteAluSpec spec, String base, RegisterId index) {
        WideAccess plan = new WideAccess(ctx);
        boolean add = spec.aluOp() == AluOp.PLUS;
        if (index == A) plan.ops.add(new MicroOp.Transfer(A, X));
        Addr lo = IndexedAddressRules.absoluteOffset(base, index == Y ? Y : X, 0);
        if (!add) plan.ops.add(new MicroOp.Eor(Addr.imm("#$ff")));
        plan.ops.add(spec.aluOp().carrySetup());
        plan.ops.add(AluOp.PLUS.toMicroOp(lo));
        plan.ops.add(new MicroOp.Store(A, lo));
        MicroOp[] reindex = index == Y
                ? new MicroOp[]{new MicroOp.Transfer(Y, A), new MicroOp.Transfer(A, X)} : new MicroOp[0];
        WideRules.update(plan.ops, i -> IndexedAddressRules.absoluteOffset(base, X, i),
                add, 1, spec.dst().width(), reindex);
        WideRules.terminal(ctx, plan);
    }

    /** A word plus or minus a zero-extended byte needs only carry at the top.
     * When the low store could change the index needed for the high input, load it first into
     * an index register. Its load and the low store both preserve carry.
     * The final carry and overflow describe only the low operation. */
    static void highInput(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof MultiByteAluSpec spec)
                || spec.aluOp().requiredCarry() == null || spec.dst().width() != 2 || spec.dst().indexed()
                || !ctx.goal().goalState().flags().equals(FlagState.EMPTY)
                || ctx.goal().startState().flags().d() == FlagState.Bit.SET) return;
        boolean add = spec.aluOp() == AluOp.PLUS;
        boolean reversed = add && spec.left().width() == 1;
        WideOperand word = reversed ? spec.right() : spec.left();
        WideOperand part = reversed ? spec.left() : spec.right();
        if (word.width() != 2 || part.width() != 1 || part.signed()
                || !ctx.goal().addresses().overlaps(spec.dst(), 0, word, 1)) return;

        WideAccess plan = new WideAccess(ctx, word, part);
        var stores = plan.destination(spec.dst());
        var reads = plan.pair(word, part, 2);
        if (stores == null || reads == null) return;
        boolean partFirst = reversed || add && part.register() != null;
        plan.load((partFirst ? reads.right() : reads.left()).get(0));
        Addr rhs = plan.address((partFirst ? reads.left() : reads.right()).get(0));
        plan.ops.add(spec.aluOp().carrySetup());
        plan.ops.add(spec.aluOp().toMicroOp(rhs));

        Addr high = plan.address(reads.left().get(1));
        int prefix = plan.ops.size();
        for (RegisterId reg : ctx.registers()) {
            if (reg != X && reg != Y) continue;
            var fetch = new MicroOp.Load(reg, high);
            if (fetch.opcode(ctx.cpu()) == null) continue;
            plan.ops.add(fetch);
            plan.ops.add(new MicroOp.Store(A, stores.get(0).address()));
            plan.ops.add(WideRules.skipHigh(add));
            plan.ops.add(add ? new MicroOp.IncReg(reg) : new MicroOp.DecReg(reg));
            plan.ops.add(new MicroOp.Label("!:"));
            plan.ops.add(new MicroOp.Store(reg, stores.get(1).address()));
            WideRules.terminal(ctx, plan);
            plan.ops.subList(prefix, plan.ops.size()).clear();
        }
    }

    /** Consume a signed byte once, preserving its extension in a spare index.
     * For a subtrahend, complement the byte before extending and set C for +1. */
    static void signedByte(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof MultiByteAluSpec spec)
                || spec.aluOp().requiredCarry() == null || spec.dst().width() < 2) return;
        WideOperand dst = spec.dst();
        boolean right = spec.right().width() == 1 && spec.right().signed();
        WideOperand part = right ? spec.right() : spec.left();
        WideOperand wide = right ? spec.left() : spec.right();
        if (part.width() != 1 || !part.signed() || wide.width() > dst.width()
                || wide.width() < dst.width() && wide.signed()) return;
        // The narrow input is dead at the first store. Check the remaining
        // reads with the same word and address rules as the ordinary carry chain.
        if (dst.indexed() && dst.storage() != ABSOLUTE_INDEXED) return;
        if (WideSchedule.order(dst.width(), false,
                (store, read) -> ctx.goal().addresses().overlaps(dst, store, wide, read)).saved() != 0) return;
        for (RegisterId sign : ctx.registers()) {
            if (sign != X && sign != Y || sign == indexOf(dst) || sign == indexOf(wide)) continue;
            WideAccess plan = new WideAccess(ctx, dst, wide, part);
            var stores = plan.destination(dst);
            var bytes = plan.bytes(wide, dst.width());
            var input = plan.bytes(part, 1);
            if (stores == null || bytes == null || input == null) return;
            boolean complement = right && spec.aluOp() == AluOp.MINUS;
            AluOp op = complement ? AluOp.PLUS : spec.aluOp();
            // The load supplies N if the sign register is already free.
            boolean late = indexOf(part) == sign || part.register() != null;
            var zero = new MicroOp.Load(sign, Addr.imm(0));
            if (!late) plan.ops.add(zero);
            plan.load(input.get(0));
            if (complement) plan.ops.add(new MicroOp.Eor(Addr.imm("#$ff")));
            if (late) {
                plan.ops.add(zero);
                plan.ops.add(new MicroOp.Cmp(A, Addr.imm("#$80")));
            }
            plan.ops.add(new MicroOp.Branch(late ? BranchCond.LT_U : BranchCond.PLUS, "!+"));
            plan.ops.add(new MicroOp.DecReg(sign));
            plan.ops.add(new MicroOp.Label("!:"));
            plan.ops.add(spec.aluOp().carrySetup());
            for (int i = 0; i < dst.width(); i++) {
                if (i != 0) plan.ops.add(new MicroOp.Transfer(sign, A));
                plan.ops.add(op.toMicroOp(plan.address(bytes.get(i))));
                plan.ops.add(new MicroOp.Store(A, plan.address(stores.get(i))));
            }
            WideRules.terminal(ctx, plan);
        }
    }

    /** WideAccess uses X for a live absolute X index and Y for prepared addresses. */
    private static RegisterId indexOf(WideOperand operand) {
        if (!(operand.value() instanceof ValueSlot.IndexedLoad address)) return null;
        return operand.storage() == ABSOLUTE_INDEXED && WideAccess.reg(address.idx()) == X ? X : Y;
    }
}
