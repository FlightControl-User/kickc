package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import static dk.camelot64.kickc.fragment.microop.RegisterId.A;
import static dk.camelot64.kickc.fragment.microop.RegisterId.Y;
import static dk.camelot64.kickc.fragment.synthesis.graph.IndexedAddressRules.Base;
import static dk.camelot64.kickc.fragment.synthesis.graph.IndexedAddressRules.Preparation.NONE;
import static dk.camelot64.kickc.fragment.synthesis.graph.ValueProducerTable.ProducerKind.INDEXED_LOAD;

/** Materialize a bound address and consume it through the CPU's indirect indexed mode. */
final class PointerRules {

    record Carrier(RegisterId register, boolean preserveA) {}

    private PointerRules() {}

    /** A pointer value assembled from one binding, as opposed to a word read through it. */
    static String pointerBinding(ValueSlot ptr) {
        if (ptr instanceof ValueSlot.WordValue word
                && word.lo() instanceof ValueSlot.ByteOf low && low.byteIndex() == 0
                && low.operand() instanceof ValueSlot.Binding binding
                && word.hi().equals(new ValueSlot.ByteOf(binding, 1))) {
            return binding.name();
        }
        return null;
    }

    static Base directBase(String name) {
        return name == null || name.isEmpty() || name.equals("zval") ? null
                : ProducerRegistry.DIRECT_BASES.get(name.charAt(0));
    }

    /** Direct accesses in wide stores and memory copies use the same addressing rows. */
    static Addr directAddress(String binding, RegisterId index) {
        Base base = directBase(binding);
        for (var row : ProducerRegistry.ADDRESSES)
            if (row.base() == base && row.preparation() == NONE && row.index() == index)
                return IndexedAddressRules.address(row, binding, null);
        return null;
    }

    static void directLoad(ProducerRegistry.Context ctx) {
        ctx.eachTerm(INDEXED_LOAD, ValueSlot.IndexedLoad.class,
                (c, load) -> direct(c, load.ptr(), load.idx(), (address, ready) ->
                        c.add(ready, s -> s.withRegister(ResourceNode.A, load), new MicroOp.Load(A, address))));
    }

    static void directStore(ProducerRegistry.Context ctx) {
        for (MemKey key : ctx.goal().goalState().memKeys()) {
            if (key instanceof MemKey.ScratchPtrIndexed dst && dst.slot().equals(ctx.pointer())
                    && ctx.goal().goalState().getMem(key) instanceof ValueSlot.StoredIndexed store)
                direct(ctx, store.ptr(), store.idx(), (address, ready) ->
                        ctx.add(s -> ready.test(s) && !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown)
                                        && s.get(ResourceNode.A).matches(store.value()),
                                s -> s.withMem(dst, stored(s, store.ptr(), store.idx())), new MicroOp.Store(A, address)));
        }
    }

    /** Loads, stores and ALU operations can all consume the same verified address. */
    static void direct(ProducerRegistry.Context ctx, ValueSlot pointer, ValueSlot index,
                       BiConsumer<Addr, Predicate<MachineState>> emit) {
        String name = pointerBinding(pointer);
        if (name == null || !(pointer instanceof ValueSlot.WordValue word)) return;
        Base mode = directBase(name);
        if (mode == null) return;
        var base = new ValueSlot.Binding(name);
        var key = new MemKey.Binding(name);
        var lo = new MemKey.BindingOff(name, 0);
        var hi = new MemKey.BindingOff(name, 1);
        Predicate<MachineState> ready = s -> base.equals(s.getMem(key))
                && word.lo().equals(s.getMem(lo)) && word.hi().equals(s.getMem(hi));
        boolean zero = index instanceof ValueSlot.Const c && c.value() == 0;
        if (mode == Base.ABSOLUTE && zero) {
            emit.accept(Addr.abs(name), ready);
            return;
        }
        for (var row : ProducerRegistry.ADDRESSES) {
            if (row.base() != mode || row.preparation() != NONE) continue;
            if (row.index() == null ? !zero : !ctx.available(row.index())) continue;
            var address = IndexedAddressRules.address(row, name, null);
            emit.accept(address, row.index() == null ? ready
                    : ready.and(s -> index.equals(s.get(FragmentTransitions.node(row.index())))));
        }
    }

    static void prepare(ProducerRegistry.Context ctx, MemKey.Binding key, boolean zp) {
        FragmentGoal goal = ctx.goal();
        ValueSlot.Binding base = new ValueSlot.Binding(key.name());
        ValueSlot.WordValue word = new ValueSlot.WordValue(
                new ValueSlot.ByteOf(base, 0), new ValueSlot.ByteOf(base, 1));
        if (!goal.goalState().containsSubterm(word)) return;

        for (Carrier carrier : ProducerRegistry.POINTER_CARRIERS) {
            ResourceNode node = FragmentTransitions.node(carrier.register());
            if (!ctx.available(carrier.register())) continue;
            List<MicroOp> ops = new ArrayList<>(6);
            if (carrier.preserveA()) ops.add(new MicroOp.Push(A));
            stage(ops, ctx.pointer(), key.name(), zp, carrier.register());
            if (carrier.preserveA()) ops.add(new MicroOp.Pull(A));
            ctx.add(s -> base.equals(s.getMem(key)) && (!carrier.preserveA() || liveAccumulator(s, goal)),
                    s -> {
                        MachineState next = FragmentTransitions.withPointer(s, ctx.pointer(), word);
                        return carrier.preserveA() ? next : next.withRegister(node, word.hi());
                    }, ops.toArray(MicroOp[]::new));
        }
    }

    private static boolean liveAccumulator(MachineState state, FragmentGoal goal) {
        ValueSlot value = state.get(ResourceNode.A);
        return !(value instanceof ValueSlot.Unknown) && goal.goalState().containsSubterm(value);
    }

    /** ByteOf(c1, i) denotes an immediate address byte. Only IndexedLoad reads through c1. */
    static void stage(List<MicroOp> ops, ScratchSlot ptr, String name, boolean zp, RegisterId reg) {
        for (int i = 0; i < 2; i++) {
            ops.add(BindingRules.isConstantBinding(name)
                    ? new MicroOp.LoadImm(reg, BindingRules.formatImmediateOffset(name, i))
                    : new MicroOp.Load(reg, BindingRules.address(name, zp, i)));
            ops.add(new MicroOp.Store(reg, i == 0 ? new Addr.ZpScratch(ptr) : new Addr.ZpScratchOff(ptr, i)));
        }
    }

    static void load(ProducerRegistry.Context ctx) {
        MemKey.ScratchPtr ptr = new MemKey.ScratchPtr(ctx.pointer());
        MicroOp op = new MicroOp.Load(A, new Addr.ZpScratchIndIdx(ctx.pointer(), Y));
        ctx.replay(s -> knownAddress(s, ptr) && ctx.goal().goalState().containsSubterm(
                new ValueSlot.IndexedLoad(s.getMem(ptr), s.get(ResourceNode.Y))), op);
    }

    static void store(ProducerRegistry.Context ctx) {
        MemKey.ScratchPtrIndexed dst = new MemKey.ScratchPtrIndexed(ctx.pointer(), Y);
        ValueSlot wanted = ctx.goal().goalState().getMem(dst);
        if (!(wanted instanceof ValueSlot.StoredIndexed store)) return;
        // Two independent byte accesses can both require (zp),Y. Offer the
        // original destination index as an input even after a source read
        // reuses Y. The graph only pays for saving it if both steps are used.
        if (WideAccess.reg(store.idx()) == Y && ValueSlot.containsIndexedLoad(store.value())) {
            var saved = new MemKey.Scratch(ctx.savedY());
            Addr slot = new Addr.ZpScratch(ctx.savedY());
            ctx.replay(s -> store.idx().equals(s.get(ResourceNode.Y)) && !store.idx().equals(s.getMem(saved)),
                    new MicroOp.Store(Y, slot));
            ctx.replay(s -> store.idx().equals(s.getMem(saved)) && !store.idx().equals(s.get(ResourceNode.Y)),
                    new MicroOp.Load(Y, slot));
        }
        MemKey.ScratchPtr ptr = new MemKey.ScratchPtr(ctx.pointer());
        MicroOp op = new MicroOp.Store(A, new Addr.ZpScratchIndIdx(ctx.pointer(), Y));
        ctx.add(s -> knownAddress(s, ptr) && !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown)
                        && stored(s, ptr).matches(wanted),
                s -> s.withMem(dst, stored(s, ptr)), op);
    }

    private static boolean knownAddress(MachineState state, MemKey.ScratchPtr ptr) {
        return !(state.getMem(ptr) instanceof ValueSlot.Unknown)
                && !(state.get(ResourceNode.Y) instanceof ValueSlot.Unknown);
    }

    private static ValueSlot.StoredIndexed stored(MachineState state, MemKey.ScratchPtr ptr) {
        return stored(state, state.getMem(ptr), state.get(ResourceNode.Y));
    }

    private static ValueSlot.StoredIndexed stored(MachineState state, ValueSlot pointer, ValueSlot index) {
        return new ValueSlot.StoredIndexed(pointer, index, state.get(ResourceNode.A));
    }
}
