package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal.MultiByteComposeSpec;
import dk.camelot64.kickc.fragment.synthesis.graph.ProducerRegistry.Context;
import dk.camelot64.kickc.fragment.synthesis.graph.WideAccess.Read;
import dk.camelot64.kickc.fragment.synthesis.graph.WideOperand.Storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

import static dk.camelot64.kickc.fragment.microop.RegisterId.A;

/** Place fields in little-endian order, retaining the original bytes outside a replacement. */
final class CompositionRules {
    private CompositionRules() {}

    private record Move(int target, WideOperand source, int index) {
        boolean overwrites(Move read, WideOperand dst, FragmentAddresses addresses) {
            return addresses.overlaps(dst, target, read.source(), read.index());
        }
    }

    /** A negative offset concatenates equal-sized fields, including a single copy or projection. */
    private static List<Move> layout(MultiByteComposeSpec spec) {
        WideOperand dst = spec.dst();
        int width = spec.width(), offset = spec.offset();
        List<WideOperand> parts = spec.sources();
        List<Move> moves = new ArrayList<>(dst.width());
        for (int i = 0; i < dst.width(); i++) {
            boolean replace = offset >= 0 && i >= offset && i < offset + width;
            int part = offset < 0 ? i / width : replace ? 1 : 0;
            int index = offset < 0 ? i % width : replace ? i - offset : i;
            WideOperand src = part < parts.size() ? parts.get(part) : null;
            if (src == null || index >= src.width() && !src.signed()) {
                src = WideOperand.binding("0", 1, false);
                index = 0;
            }
            if (index < src.width() && src.value().equals(dst.value()) && src.offset() + index == dst.offset() + i) continue;
            moves.add(new Move(i, src, index));
        }
        return moves;
    }

    static void compose(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof MultiByteComposeSpec spec)) return;
        WideOperand dst = spec.dst();
        if (dst.storage() == Storage.IMMEDIATE || dst.storage() == Storage.REGISTER) return;
        if (spec.offset() < 0 && spec.sources().size() == 1 && spec.width() == dst.width())
            signExtend(ctx, dst, spec.sources().get(0));
        List<Move> moves = layout(spec);

        Map<WideOperand, Integer> widths = new LinkedHashMap<>();
        for (Move move : moves) widths.merge(move.source(), move.index() + 1, Math::max);

        // Direct register stores can precede all loads when no address setup can overwrite them.
        List<Move> direct = new ArrayList<>();
        if (!WideAccess.needsY(dst) && widths.keySet().stream().noneMatch(src ->
                src.indexed() || src.value().equals(dst.value()) || dst.indexed() && !src.independent())) {
            for (Move move : moves) {
                var reg = move.source().register();
                if (reg != null && (!dst.indexed() || reg == A) && widths.get(move.source()) == 1) {
                    if (!ctx.available(reg)) return;
                    if (moves.stream().noneMatch(read -> move.overwrites(read, dst, ctx.goal().addresses())))
                        direct.add(move);
                }
            }
            moves.removeAll(direct);
            // The same register can supply both an early store and a delayed one.
            for (Move move : direct)
                if (moves.stream().noneMatch(m -> m.source().equals(move.source()))) widths.remove(move.source());
        }

        WideSchedule.Hazard hazard = (store, read) ->
                moves.get(store).overwrites(moves.get(read), dst, ctx.goal().addresses());
        var forward = WideSchedule.order(moves.size(), false, hazard);
        forward.alternatives(ctx.goal(), i -> moves.get(i).target(),
                order -> compose(ctx, dst, moves, direct, widths, order));
        // When two indexed words compete for Y, keeping the low byte in X can
        // save two index reloads. Let the cost policy compare both orders.
        if (forward.saved() == 0 && moves.size() == 2 && dst.indexed() && moves.get(0).source().indexed())
            compose(ctx, dst, moves, direct, widths, WideSchedule.inPlace(2, false));
        // A reversed placement can avoid a spill when the low half of the source
        // belongs in the high half of the destination. Cycles still require a save.
        if (forward.saved() > 0) {
            var reverse = WideSchedule.order(moves.size(), true, hazard);
            if (reverse.saved() < forward.saved())
                compose(ctx, dst, moves, direct, widths, reverse);
        }
    }

    private static void compose(Context ctx, WideOperand dst, List<Move> moves, List<Move> direct,
                                Map<WideOperand, Integer> widths, WideSchedule order) {
        var operands = new ArrayList<>(widths.keySet());
        operands.add(dst);
        WideAccess plan = new WideAccess(ctx, operands.toArray(WideOperand[]::new));
        List<Read> target = plan.destination(dst, moves.size() + direct.size());
        if (target == null) return;
        for (Move move : direct)
            plan.ops.add(new MicroOp.Store(move.source().register(), plan.address(target.get(move.target()))));

        Map<WideOperand, IntFunction<Read>> addresses = new LinkedHashMap<>();
        for (WideOperand src : widths.keySet()) {
            var address = plan.prepare(src);
            if (address == null) return;
            addresses.put(src, address);
        }
        Map<WideOperand, List<Read>> bytes = new LinkedHashMap<>();
        widths.forEach((src, width) -> bytes.put(src, plan.bytes(src, width, addresses.get(src))));
        IntFunction<Addr> output = i -> plan.address(target.get(moves.get(i).target()));
        Read previous = null;
        for (int step = 0; step < moves.size(); step++) {
            Move move = moves.get(order.index(step));
            Read read = bytes.get(move.source()).get(move.index());
            // A store preserves A. A deferred transfer may have replaced the preceding load.
            if (step == 0 || order.deferred(step - 1) || !(read.address() instanceof Addr.ImmStr) || !read.equals(previous))
                plan.load(read);
            previous = read;
            order.store(plan, step, output);
        }
        order.commit(plan, output);
        WideRules.terminal(ctx, plan);
    }

    /** After the most significant source byte is stored, A still holds its sign.
     * With no subsequent input reads, fill the remaining bytes before restoring
     * any earlier result that had to wait for an overlapping source. */
    private static void signExtend(Context ctx, WideOperand dst, WideOperand src) {
        if (!src.signed() || src.width() >= dst.width() || dst.indexed() || src.sameStart(dst)) return;
        WideAccess plan = new WideAccess(ctx, src);
        List<Read> reads = plan.bytes(src, src.width());
        if (reads == null) return;
        var order = WideSchedule.order(src.width(), false,
                (store, read) -> ctx.goal().addresses().overlaps(dst, store, src, read));
        IntFunction<Addr> output = i -> BindingRules.address(dst.binding(), dst.zp(), i);
        for (int i = 0; i < src.width(); i++) {
            plan.load(reads.get(i));
            order.store(plan, i, output);
        }
        plan.ops.addAll(ScalarRules.SIGN_FILL);
        for (int i = src.width(); i < dst.width(); i++) plan.ops.add(new MicroOp.Store(A, output.apply(i)));
        order.commit(plan, output);
        WideRules.terminal(ctx, plan);
    }
}
