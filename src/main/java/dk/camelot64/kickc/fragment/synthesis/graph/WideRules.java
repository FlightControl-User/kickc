package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOp.QInstruction;
import dk.camelot64.kickc.fragment.microop.MicroOp.QOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.synthesis.graph.ProducerRegistry.Context;
import dk.camelot64.kickc.fragment.synthesis.graph.WideAccess.Read;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.fragment.microop.MicroOp.QInstruction.*;

/** Terminal producers for carry chains and control flow across multiple bytes. */
final class WideRules {
    private WideRules() {}

    private static IntFunction<Addr> memory(WideOperand dst) {
        return i -> BindingRules.address(dst.binding(), dst.zp(), i);
    }

    private static boolean direct(WideOperand operand, int width) {
        return operand.width() == width && operand.offset() == 0
                && (operand.storage() == WideOperand.Storage.MEMORY || operand.storage() == WideOperand.Storage.ZERO_PAGE);
    }

    /** Q aliases all four byte registers. Memory-only operations do not require them. */
    private static boolean qRegisters(FragmentGoal goal) {
        ResourceSet resources = goal.resources();
        return resources.contains(ResourceNode.A) && resources.contains(ResourceNode.X)
                && resources.contains(ResourceNode.Y) && resources.contains(ResourceNode.Z);
    }

    private static QOp quad(QInstruction instruction, WideOperand operand) {
        return new QOp(instruction, BindingRules.address(operand.binding(), operand.zp(), 0));
    }

    private static final List<ResourceNode> Q_BYTES = List.of(ResourceNode.A, ResourceNode.X, ResourceNode.Y, ResourceNode.Z);

    /** Match a one-to-one copy by the seeded memory keys. Both ByteOf projections
     * and ordinary byte bindings must match all four offsets of the same source. */
    private record QuadCopy(String source, String destination, MicroOps sequence) {
        static QuadCopy find(FragmentGoal goal) {
            if (goal.kind() != FragmentGoal.Kind.MULTI_BYTE_ASSIGN || !qRegisters(goal)) return null;
            MachineState target = goal.goalState();
            MemKey.BindingOff dst = null;
            int lanes = 0;
            for (MemKey key : target.memKeys()) {
                if (target.getMem(key) instanceof ValueSlot.Unknown) continue;
                if (!(key instanceof MemKey.BindingOff byteKey)) return null;
                if (byteKey.offset() == 0) dst = byteKey;
                lanes++;
            }
            if (lanes != 4 || dst == null || BindingRules.isConstantBinding(dst.name())) return null;
            for (MemKey key : goal.startState().memKeys()) {
                if (!(key instanceof MemKey.BindingOff src) || src.offset() != 0
                        || BindingRules.isConstantBinding(src.name()) || src.name().equals(dst.name())) continue;
                boolean copy = true;
                for (int i = 0; i < 4; i++) {
                    var input = goal.startState().getMem(new MemKey.BindingOff(src.name(), i));
                    var output = target.getMem(new MemKey.BindingOff(dst.name(), i));
                    if (input instanceof ValueSlot.Unknown || !input.equals(output)) {
                        copy = false;
                        break;
                    }
                }
                if (!copy) continue;
                var load = new QOp(LDQ, BindingRules.address(src.name(), goal.bindings().get(src), 0));
                var store = new QOp(STQ, BindingRules.address(dst.name(), goal.bindings().get(dst), 0));
                MicroOps sequence = MicroOps.tryOf(goal.cpu(), load, store);
                return sequence == null ? null : new QuadCopy(src.name(), dst.name(), sequence);
            }
            return null;
        }

        MachineState apply(MachineState before) {
            MachineState after = before;
            for (int i = 0; i < 4; i++) {
                ValueSlot value = before.getMem(new MemKey.BindingOff(source, i));
                after = after.withRegister(Q_BYTES.get(i), value)
                        .withMem(new MemKey.BindingOff(destination, i), value);
            }
            return after;
        }
    }

    static int qCopyBytes(FragmentGoal goal) {
        QuadCopy copy = QuadCopy.find(goal);
        return copy == null ? Integer.MAX_VALUE : copy.sequence().bytes();
    }

    static void qCopy(Context ctx) {
        QuadCopy copy = QuadCopy.find(ctx.goal());
        if (copy != null)
            ctx.add(s -> s.satisfies(ctx.goal().startState()), copy::apply, copy.sequence());
    }

    /** Capture both full inputs before committing the result, including when dst aliases rhs. */
    static void qAlu(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteAluSpec spec)
                || !qRegisters(ctx.goal()) || !direct(spec.dst(), 4)
                || !direct(spec.left(), 4) || !direct(spec.right(), 4)) return;
        QInstruction op = switch (spec.aluOp()) {
            case PLUS -> ADCQ;
            case MINUS -> SBCQ;
            case AND -> ANDQ;
            case OR -> ORQ;
            case XOR -> EORQ;
        };
        WideAccess plan = new WideAccess(ctx);
        plan.ops.add(quad(LDQ, spec.left()));
        MicroOp carry = spec.aluOp().carrySetup();
        if (carry != null) plan.ops.add(carry);
        plan.ops.add(quad(op, spec.right()));
        plan.ops.add(quad(STQ, spec.dst()));
        terminal(ctx, plan);
    }

    static void qIncDec(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteIncDecSpec spec)) return;
        qUnary(ctx, spec.source(), spec.dst(), spec.increment() ? INQ : DEQ, 1);
    }

    static void qShift(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteShiftSpec spec)
                || !(spec.count() instanceof ValueSlot.Const bits) || bits.value() < 1
                || bits.value() >= Byte.SIZE) return;
        QInstruction op = switch (spec.shift()) {
            case ASL -> ASLQ;
            case LSR -> LSRQ;
            case ASR -> ASRQ;
            case ROL, ROR -> null;
        };
        if (op != null) qUnary(ctx, spec.source(), spec.dst(), op, bits.value());
    }

    /** Offer both a register-preserving memory update and the Q-register chain.
     * The latter can amortize the load/store across several shifts. */
    private static void qUnary(Context ctx, WideOperand source, WideOperand dst, QInstruction op, int count) {
        if (!direct(source, 4) || !direct(dst, 4)) return;
        if (source.sameStart(dst)) {
            QOp update = quad(op, dst);
            if (update.info(ctx.cpu()) != null) {
                WideAccess plan = new WideAccess(ctx);
                for (int i = 0; i < count; i++) plan.ops.add(update);
                terminal(ctx, plan);
            }
        }
        if (!qRegisters(ctx.goal())) return;
        WideAccess plan = new WideAccess(ctx);
        plan.ops.add(quad(LDQ, source));
        for (int i = 0; i < count; i++) plan.ops.add(new QOp(op, Addr.acc()));
        plan.ops.add(quad(STQ, dst));
        terminal(ctx, plan);
    }

    /** CPQ sets Z for equality and C for unsigned order. Signed order still
     * needs the subtraction and overflow correction in the byte producer. */
    static void qCompare(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteCompareBranchSpec spec)
                || !qRegisters(ctx.goal()) || !direct(spec.left(), 4) || !direct(spec.right(), 4)) return;
        CompareRules.Condition test = ProducerRegistry.COMPARISONS.get(spec.compareOp());
        if (test == null || test.ordering() && (spec.left().signed() || spec.right().signed())) return;
        WideAccess plan = new WideAccess(ctx);
        plan.ops.add(quad(LDQ, spec.left()));
        plan.ops.add(quad(CPQ, spec.right()));
        plan.ops.add(new MicroOp.Branch(test.unsignedBranch(), "{la1}"));
        terminal(ctx, plan);
    }

    /** ASW starts a little-endian carry chain, followed by ROW or a final odd byte.
     * Both word instructions use absolute addressing, independent of the base page. */
    static void wordShift(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteShiftSpec spec)
                || spec.shift() != ShiftOp.ASL || !(spec.count() instanceof ValueSlot.Const bits)
                || bits.value() < 1 || bits.value() >= Byte.SIZE) return;
        int width = spec.dst().width();
        if (width < 2 || !direct(spec.dst(), width) || spec.dst().zp() || !direct(spec.source(), width)) return;
        var dst = memory(spec.dst());
        MicroOp start = new MicroOp.Asw(dst.apply(0));
        if (start.info(ctx.cpu()) == null) return;
        WideAccess plan = new WideAccess(ctx, spec.source());
        copy(plan, spec.source(), spec.dst(), plan.bytes(spec.source(), width), dst, 0, null);
        for (int i = 0; i < bits.value(); i++) {
            plan.ops.add(start);
            if (width == 3) plan.ops.add(new MicroOp.Rol(dst.apply(2)));
            if (width == 4) plan.ops.add(new MicroOp.Row(dst.apply(2)));
        }
        terminal(ctx, plan);
    }

    /** A chain consumes the original operands. Registers written by a loop or a branch
     * have no reliable value at the join unless they represent the requested outcome. */
    static void terminal(Context ctx, WideAccess plan) {
        if (!plan.fitsScratch()) return;
        for (var schedule : ProducerRegistry.WIDE_SCHEDULES) {
            var ops = schedule.apply(plan);
            if (ops == null) continue;
            MicroOps sequence = MicroOps.tryOf(ctx.cpu(), ops.toArray(MicroOp[]::new));
            if (sequence != null) emit(ctx, sequence);
        }
    }

    private static void emit(Context ctx, MicroOps sequence) {
        MachineState target = ctx.goal().goalState();
        ctx.add(s -> s.satisfies(ctx.goal().startState()), s -> {
            MachineState next = FragmentTransitions.invalidate(s, sequence.clobber());
            for (MemKey key : target.memKeys()) {
                if (key instanceof MemKey.BindingOff || key instanceof MemKey.Indirect)
                    next = next.withMem(key, target.getMem(key));
            }
            if (target.get(ResourceNode.A) instanceof ValueSlot.BranchTaken taken)
                next = next.withRegister(ResourceNode.A, taken);
            return next;
        }, sequence);
    }

    /** A carry chain always runs low to high. Independent bitwise lanes can
     * also run high to low when two indexed inputs compete for Y. */
    static void alu(Context ctx, boolean stream) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteAluSpec spec)) return;
        int width = spec.dst().width();
        boolean inPlace = spec.dst().indexed()
                && (spec.left().sameStart(spec.dst()) || spec.left().independent())
                && (spec.right().sameStart(spec.dst()) || spec.right().independent());
        if (stream && !inPlace) return;
        if (inPlace) {
            // Keep the delayed alternative for a different Y traversal or register cost.
            alu(ctx, spec, WideSchedule.inPlace(width, stream));
            return;
        }
        order(ctx, spec, false).alternatives(ctx.goal(), i -> i, order -> alu(ctx, spec, order));
        if (width > 1 && spec.aluOp().requiredCarry() == null
                && spec.left().indexed() && spec.right().indexed())
            alu(ctx, spec, order(ctx, spec, true));
    }

    static WideSchedule order(Context ctx, FragmentGoal.MultiByteAluSpec spec, boolean descending) {
        var addresses = ctx.goal().addresses();
        return WideSchedule.order(spec.dst().width(), descending, (store, read) ->
                addresses.overlaps(spec.dst(), store, spec.left(), read)
                        || addresses.overlaps(spec.dst(), store, spec.right(), read));
    }

    private static void alu(Context ctx, FragmentGoal.MultiByteAluSpec spec, WideSchedule order) {
        alu(ctx, spec, order, new WideAccess(ctx, spec.dst(), spec.left(), spec.right()));
    }

    static void alu(Context ctx, FragmentGoal.MultiByteAluSpec spec, WideSchedule order, WideAccess plan) {
        alu(ctx, spec, order, plan, false);
    }

    private static void alu(Context ctx, FragmentGoal.MultiByteAluSpec spec, WideSchedule order, WideAccess plan,
                            boolean conditional) {
        List<Read> stores = plan.destination(spec.dst());
        if (stores == null) return;
        // Commute an incoming register into the load position. This lets the
        // live-input schedule consume it before A is overwritten.
        boolean swap = spec.aluOp().isCommutative() && spec.left().register() != A
                && spec.right().register() != null;
        WideOperand left = swap ? spec.right() : spec.left();
        WideOperand right = swap ? spec.left() : spec.right();
        var pair = plan.pair(left, right, order.size());
        if (pair == null) return;
        IntFunction<Addr> dst = i -> plan.address(stores.get(i));
        MicroOp carry = spec.aluOp().carrySetup();
        for (int step = 0; step < order.size(); step++) {
            int i = order.index(step);
            boolean zeroLeft = i >= left.width() && !left.signed();
            boolean zeroRight = i >= right.width() && !right.signed();
            if ((zeroLeft || zeroRight) && (spec.aluOp() == AluOp.OR || spec.aluOp() == AluOp.XOR)) {
                if (zeroLeft != zeroRight && !order.deferred(step) && !spec.dst().indexed()
                        && (zeroLeft ? right : left).sameStart(spec.dst())) continue;
                plan.load((zeroLeft ? pair.right() : pair.left()).get(i));
            } else if (spec.aluOp() == AluOp.AND && (zeroLeft && !right.indexed() || zeroRight && !left.indexed())) {
                plan.ops.add(new MicroOp.LoadImm(A, "#0"));
            } else {
                plan.load(pair.left().get(i));
                Addr rhs = plan.address(pair.right().get(i));
                if (step == 0 && carry != null) plan.ops.add(carry);
                // 0 + 0 + C is the incoming carry bit, with outgoing C clear.
                plan.ops.add(zeroLeft && zeroRight && spec.aluOp() == AluOp.PLUS
                        ? new MicroOp.Rol(Addr.acc()) : spec.aluOp().toMicroOp(rhs));
            }
            order.store(plan, step, dst);
        }
        order.commit(plan, dst);
        if (conditional)
            WideIndexRules.conditional(plan, spec, dst, order.size());
        else if (order.size() < spec.dst().width())
            update(plan.ops, dst, spec.aluOp() == AluOp.PLUS, order.size(), spec.dst().width());
        terminal(ctx, plan);
    }

    /** In-place updates need only the high bytes reached by a carry or borrow.
     * Each low store is still delayed if it can invalidate a pending operand. */
    static void carry(Context ctx, boolean conditional) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteAluSpec spec)
                || spec.aluOp().requiredCarry() == null) return;
        WideOperand dst = spec.dst(), left = spec.left(), right = spec.right();
        boolean add = spec.aluOp() == AluOp.PLUS;
        if (conditional && !WideIndexRules.canSkipHigh(ctx, dst)) return;
        if (add && left.equals(right) && left.width() == dst.width() && !dst.indexed() && !left.indexed()) {
            var twice = new FragmentGoal.MultiByteShiftSpec(dst, left, new ValueSlot.Const(1), ShiftOp.ASL);
            shift(ctx, twice, !dst.sameStart(left));
        }
        if (add && !left.sameStart(dst) && right.sameStart(dst)) {
            left = spec.right();
            right = spec.left();
        }
        if (!left.sameStart(dst) || left.width() != dst.width()
                || dst.indexed() && dst.storage() != WideOperand.Storage.ABSOLUTE_INDEXED) return;
        if (!conditional && right.storage() == WideOperand.Storage.IMMEDIATE && right.offset() == 0 && "1".equals(right.binding())) {
            WideAccess plan = new WideAccess(ctx, dst);
            var stores = plan.destination(dst);
            if (stores == null) return;
            update(plan.ops, i -> plan.address(stores.get(i)), add, 0, dst.width());
            terminal(ctx, plan);
        } else if (!right.signed() && right.width() < dst.width()) {
            WideOperand low = right;
            var order = WideSchedule.order(low.width(), false,
                    (store, read) -> ctx.goal().addresses().overlaps(dst, store, low, read));
            alu(ctx, spec, order, new WideAccess(ctx, dst, left, right), conditional);
        }
    }

    /** The overlap depends on both the projection and displacement. For example,
     * shifting a high word left one byte still moves it toward lower addresses.
     * Returns true if restoring earlier results may have displaced the final byte in A. */
    private static boolean copy(WideAccess plan, WideOperand src, WideOperand dst, List<Read> reads,
                                IntFunction<Addr> output, int displacement, ShiftRules.Definition shift) {
        int kept = dst.width() - Math.abs(displacement);
        int start = Math.max(0, displacement);
        int from = Math.max(0, -displacement);
        // An indexed shift uses a separate work buffer. Otherwise, check the
        // actual bytes before any fill can overwrite part of the source.
        boolean descending = shift != null ? shift.stride() < 0 : !src.indexed() && displacement > src.offset();
        var order = WideSchedule.order(kept, descending, (store, read) -> !dst.indexed()
                && plan.addresses().overlaps(dst, start + store, src, from + read));
        IntFunction<Addr> target = i -> output.apply(start + i);
        for (int step = 0; step < kept; step++) {
            int i = order.index(step);
            var read = reads.get(from + i);
            if (shift == null && order.saved() == 0 && read.address().equals(target.apply(i))) continue;
            plan.load(read);
            if (shift != null) {
                if (step == 0) shift.start(plan.ops, Addr.acc());
                else plan.ops.add(shift.following().apply(Addr.acc()));
            }
            order.store(plan, step, target);
        }
        order.commit(plan, target);
        return order.saved() > 0 || descending && kept > 1;
    }

    /** Compete with the scratch-buffer loop for small constant shifts. A is the
     * only work byte. Each store preserves the carry consumed by the next rotation. */
    static void shiftAccumulator(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteShiftSpec spec)
                || !spec.dst().indexed() || !spec.dst().equals(spec.source())
                || !(spec.count() instanceof ValueSlot.Const count) || count.value() < 1
                || count.value() >= Byte.SIZE) return;
        WideAccess plan = new WideAccess(ctx, spec.dst());
        List<Read> target = plan.destination(spec.dst());
        if (target == null) return;
        var def = ProducerRegistry.SHIFTS.get(spec.shift());
        int first = def.stride() > 0 ? 0 : target.size() - 1;
        for (int step = 0; step < count.value(); step++) {
            for (int n = 0; n < target.size(); n++) {
                Addr addr = plan.address(target.get(first + n * def.stride()));
                plan.ops.add(new MicroOp.Load(A, addr));
                if (n == 0) def.start(plan.ops, Addr.acc());
                else plan.ops.add(def.following().apply(Addr.acc()));
                plan.ops.add(new MicroOp.Store(A, addr));
            }
        }
        terminal(ctx, plan);
    }

    static void shift(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteShiftSpec spec)
                || spec.source().width() > spec.dst().width()
                || spec.dst().indexed() && !spec.dst().equals(spec.source())) return;
        if (spec.count() instanceof ValueSlot.Const bits && bits.value() >= 5 && bits.value() < Byte.SIZE)
            reverseShift(ctx, spec, Byte.SIZE - bits.value());
        shift(ctx, spec, false);
    }

    /** Fuse the first pass with the source loads. A shift fixes the byte order,
     * so overlapping inputs still pass through the ordinary dependency check. */
    static void shiftCopy(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteShiftSpec spec)
                || spec.dst().indexed() || spec.source().width() > spec.dst().width()
                || !(spec.count() instanceof ValueSlot.Const bits) || bits.value() < 1
                || bits.value() >= Byte.SIZE * spec.dst().width() || bits.value() % Byte.SIZE == 0
                || bits.value() < Byte.SIZE && spec.dst().sameStart(spec.source())
                    && spec.dst().width() == spec.source().width()) return;
        shift(ctx, spec, true);
    }

    private static void shift(Context ctx, FragmentGoal.MultiByteShiftSpec spec, boolean fuse) {
        WideAccess plan = new WideAccess(ctx, spec.source());
        int width = spec.dst().width();
        boolean runtime = !(spec.count() instanceof ValueSlot.Const);
        var counter = runtime ? plan.counter(spec) : null;
        if (runtime && counter == null) return;
        List<Read> src = spec.dst().indexed() ? plan.destination(spec.dst()) : plan.bytes(spec.source(), width);
        if (src == null) return;
        IntFunction<Addr> dst = memory(spec.dst());
        int count = spec.count() instanceof ValueSlot.Const c ? c.value() : 0;
        if (spec.dst().indexed()) {
            // The 6502 has no indirect read-modify-write shift. Reuse dead
            // index storage after the effective address has been staged.
            var work = plan.shiftWork(width);
            if (work.size() < width) {
                if (!runtime) {
                    // An indirect dword leaves only two scratch bytes. Use the same
                    // register loop for literals, saturating once all bits have shifted out.
                    plan.ops.add(new MicroOp.Load(X, Addr.imm(Math.min(width * Byte.SIZE, count))));
                    counter = new WideAccess.Counter(X, false);
                }
                if (plan.shiftIndirectDword(counter, spec.shift(), src, work)) terminal(ctx, plan);
                return;
            }
            dst = work::get;
        }
        var def = ProducerRegistry.SHIFTS.get(spec.shift());
        int whole = Math.min(width, count / Byte.SIZE);
        int kept = width - whole;
        int offset = def.stride() > 0 ? whole : 0;
        boolean restored = copy(plan, spec.source(), spec.dst(), src, dst, whole * def.stride(), fuse ? def : null);
        if (whole > 0) {
            if (def.signCarry()) {
                if (kept == 0) plan.load(src.get(width - 1));
                else if (restored) plan.ops.add(new MicroOp.Load(A, dst.apply(kept - 1)));
                plan.ops.addAll(ScalarRules.SIGN_FILL);
            } else plan.ops.add(new MicroOp.LoadImm(A, "#0"));
            int first = def.stride() > 0 ? 0 : kept;
            for (int i = 0; i < whole; i++) plan.ops.add(new MicroOp.Store(A, dst.apply(first + i)));
        }
        int residual = count % Byte.SIZE - (fuse ? 1 : 0);
        if (runtime || kept > 0 && residual > 0) {
            List<MicroOp> step = new ArrayList<>();
            IntFunction<Addr> work = dst;
            ShiftRules.wideStep(step, spec.shift(), kept, i -> work.apply(offset + i));
            if (runtime) plan.counted(counter, step);
            else for (int i = 0; i < residual; i++) plan.ops.addAll(step);
        }
        if (spec.dst().indexed()) {
            for (int i = 0; i < width; i++) {
                plan.ops.add(new MicroOp.Load(A, dst.apply(i)));
                plan.ops.add(new MicroOp.Store(A, plan.address(src.get(i))));
            }
        }
        terminal(ctx, plan);
    }

    /**
     * Move one byte farther than requested and shift back through the discarded byte.
     * The first pass streams in the opposite direction, so the displaced store can
     * only overwrite a byte already read. Keep indirect and overlapping projections
     * on the ordinary path. Later passes need the bits shifted out of the result.
     */
    private static void reverseShift(Context ctx, FragmentGoal.MultiByteShiftSpec spec, int steps) {
        int width = spec.source().width();
        int resultWidth = spec.dst().width();
        if (spec.dst().indexed() || spec.source().indexed() || width > resultWidth
                || width < resultWidth && spec.source().signed()
                || spec.source().offset() != 0 || spec.shift().usesCarryIn()) return;
        WideAccess plan = new WideAccess(ctx, spec.source());
        List<Read> src = plan.bytes(spec.source(), width);
        if (src == null) return;
        var dst = memory(spec.dst());
        var reverse = ProducerRegistry.SHIFTS.get(spec.shift() == ShiftOp.ASL ? ShiftOp.LSR : ShiftOp.ASL);
        int first = reverse.stride() > 0 ? 0 : width - 1;
        // A widening left shift retains the displaced byte in the result. It
        // supplies carry for the remaining steps without a scratch allocation.
        boolean keepHigh = width < resultWidth && spec.shift() == ShiftOp.ASL;
        // The first result either spills to scratch or fills the widening lane.
        // Each following store targets the previous lane in the reverse traversal.
        var order = WideSchedule.order(width, reverse.stride() < 0, (i, read) ->
                (i != first || keepHigh) && plan.addresses().overlaps(spec.dst(), i - reverse.stride(), spec.source(), read));
        if (order.saved() != 0) return;
        Addr extra = keepHigh ? dst.apply(width) : steps > 1 ? new Addr.ZpScratch(plan.scratch(1)) : null;
        plan.load(src.get(first));
        reverse.start(plan.ops, Addr.acc());
        if (extra != null) plan.ops.add(new MicroOp.Store(A, extra));
        for (int n = 1; n < width; n++) {
            int i = first + n * reverse.stride();
            plan.load(src.get(i));
            plan.ops.add(reverse.following().apply(Addr.acc()));
            plan.ops.add(new MicroOp.Store(A, dst.apply(i - reverse.stride())));
        }
        // After the final ASL/ROL, C is the original sign bit. The high byte
        // for an arithmetic right shift is entirely sign bits at this point.
        plan.ops.add(new MicroOp.LoadImm(A, "#0"));
        // Zero-extension stores do not disturb the carry for the last rotation.
        for (int i = keepHigh ? width + 1 : width; i < resultWidth; i++)
            plan.ops.add(new MicroOp.Store(A, dst.apply(i)));
        if (spec.shift() == ShiftOp.ASR) {
            plan.ops.add(new MicroOp.Branch(BranchCond.LT_U, "!+"));
            plan.ops.add(new MicroOp.LoadImm(A, "#$ff"));
            plan.ops.add(new MicroOp.Label("!:"));
        } else plan.ops.add(reverse.following().apply(Addr.acc()));
        plan.ops.add(new MicroOp.Store(A, dst.apply(width - 1 - first)));
        for (int step = 1; step < steps; step++) {
            reverse.start(plan.ops, extra);
            for (int n = 0; n < width; n++)
                plan.ops.add(reverse.following().apply(dst.apply(first + n * reverse.stride())));
        }
        terminal(ctx, plan);
    }

    static void incDec(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteIncDecSpec spec)) return;
        int width = spec.dst().width();
        var dst = memory(spec.dst());
        // ±1 is an add/subtract of zero with the carry input inverted.
        if (!spec.dst().sameStart(spec.source()) && direct(spec.source(), width) && direct(spec.dst(), width)) {
            WideAccess chain = new WideAccess(ctx);
            var src = memory(spec.source());
            AluOp op = spec.increment() ? AluOp.PLUS : AluOp.MINUS;
            var order = WideSchedule.order(width, false,
                    (store, read) -> chain.addresses().overlaps(spec.dst(), store, spec.source(), read));
            chain.ops.add(spec.increment() ? new MicroOp.Sec() : new MicroOp.Clc());
            for (int i = 0; i < width; i++) {
                chain.ops.add(new MicroOp.Load(A, src.apply(i)));
                chain.ops.add(op.toMicroOp(Addr.imm("#0")));
                order.store(chain, i, dst);
            }
            order.commit(chain, dst);
            terminal(ctx, chain);
        }
        WideAccess plan = new WideAccess(ctx);
        List<MicroOp> ops = plan.ops;
        copy(plan, spec.source(), spec.dst(), plan.bytes(spec.source(), width), dst, 0, null);
        // The CE02 can update a zero-page word in one instruction, preserving A and carry.
        if (width == 2 && spec.dst().zp()) {
            MicroOp word = spec.increment() ? new MicroOp.Inw(dst.apply(0)) : new MicroOp.Dew(dst.apply(0));
            if (word.info(ctx.cpu()) != null) {
                ops.add(word);
                terminal(ctx, plan);
                ops.remove(ops.size() - 1);
            }
        }
        update(ops, dst, spec.increment(), 0, width);
        terminal(ctx, plan);
    }

    static MicroOp.Branch skipHigh(boolean add) {
        return MicroOp.Branch.skipNext(add ? BranchCond.LT_U : BranchCond.GE_U, ProducerRegistry.HIGH_ADJUST_RATE);
    }

    static void update(List<MicroOp> ops, IntFunction<Addr> dst, boolean increment, int start, int width,
                       MicroOp... onCarry) {
        // A single native high update has the same execution probability as
        // its register and accumulator alternatives. Longer chains branch again.
        if (start > 0 && start + 1 == width && onCarry.length == 0) {
            ops.add(skipHigh(increment));
            Addr target = dst.apply(start);
            ops.add(increment ? new MicroOp.Inc(target) : new MicroOp.Dec(target));
            ops.add(new MicroOp.Label("!:"));
            return;
        }
        if (start > 0) ops.add(new MicroOp.Branch(increment ? BranchCond.LT_U : BranchCond.GE_U, "!e+"));
        if (onCarry.length != 0) ops.addAll(List.of(onCarry));
        if (increment) {
            for (int i = start; i < width; i++) {
                ops.add(new MicroOp.Inc(dst.apply(i)));
                if (i + 1 < width) ops.add(new MicroOp.Branch(BranchCond.NEQ, "!e+"));
            }
        } else {
            // Find the first nonzero byte, then decrement it and every lower byte.
            for (int i = start; i < width - 1; i++) {
                ops.add(new MicroOp.Load(A, dst.apply(i)));
                ops.add(new MicroOp.Branch(BranchCond.NEQ, byteLabel(i) + "+"));
            }
            for (int i = width - 1; i >= start; i--) {
                if (i < width - 1) ops.add(new MicroOp.Label(byteLabel(i) + ":"));
                ops.add(new MicroOp.Dec(dst.apply(i)));
            }
        }
        if (increment || start > 0) ops.add(new MicroOp.Label("!e:"));
    }

    private static String byteLabel(int offset) {
        return "!" + (char) ('a' + offset);
    }
}
