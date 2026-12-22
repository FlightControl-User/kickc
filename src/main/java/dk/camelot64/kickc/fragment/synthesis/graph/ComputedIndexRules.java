package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Select and schedule byte operations containing a read of the form outer[inner[index]]. */
final class ComputedIndexRules {
    enum Operand { DIRECT, ACCUMULATOR, INDEXED, COMPUTED }
    enum Schedule { DIRECT, SAVE_VALUE, SAVE_INDEX }
    record Rule(Operand left, Operand right, Schedule schedule) {}

    private ComputedIndexRules() {}

    static void emit(ProducerRegistry.Context ctx) {
        ResourceSet resources = ctx.goal().resources();
        if (!resources.contains(ResourceNode.A) || !resources.contains(ResourceNode.Y)) return;
        for (ValueSlot.Result result : ctx.results()) {
            Source left = select(result.left());
            Source right = select(result.right());
            if (left == null || right == null) continue;
            for (Rule rule : ProducerRegistry.COMPUTED_INDEX_RULES) {
                if (rule.left() != left.kind() || rule.right() != right.kind()) continue;
                new Plan(ctx, result).emit(rule.schedule(), left, right);
            }
        }
    }

    /** The optional constant belongs to the direct operand or to the innermost index. */
    private record Source(Operand kind, Addr address, Addr inner, MemKey.Binding constant) {
        Source(Operand kind, Addr address) {
            this(kind, address, null, null);
        }

        MemKey.Binding immediate() {
            return kind == Operand.DIRECT ? constant : null;
        }
    }

    private static Source select(ValueSlot value) {
        if (value instanceof ValueSlot.Binding binding) {
            String name = binding.name();
            if (name.equals("aval")) return new Source(Operand.ACCUMULATOR, Addr.acc());
            Addr addr = BindingRules.direct(name);
            return addr == null ? null : new Source(Operand.DIRECT, addr, null,
                    addr instanceof Addr.ImmStr ? new MemKey.Binding(name) : null);
        }
        if (!(value instanceof ValueSlot.IndexedLoad load)) return null;
        Addr outer = indexedAddress(load.ptr());
        if (outer == null) return null;
        if (load.idx() instanceof ValueSlot.Binding idx && idx.name().equals("yval"))
            return new Source(Operand.INDEXED, outer);
        if (!(load.idx() instanceof ValueSlot.IndexedLoad inner)
                || !(inner.idx() instanceof ValueSlot.Binding index)) return null;
        Addr base = indexedAddress(inner.ptr());
        if (base == null) return null;
        if (index.name().equals("yval")) return new Source(Operand.COMPUTED, outer, base, null);
        if (index.name().startsWith("c"))
            return new Source(Operand.COMPUTED, outer, base, new MemKey.Binding(index.name()));
        return null;
    }

    private static Addr indexedAddress(ValueSlot pointer) {
        return pointer instanceof ValueSlot.Binding b
                ? PointerRules.directAddress(b.name(), RegisterId.Y) : null;
    }

    private static boolean available(MachineState state, ValueSlot value) {
        if (value instanceof ValueSlot.IndexedLoad load)
            return available(state, load.ptr()) && available(state, load.idx());
        if (!(value instanceof ValueSlot.Binding b)) return false;
        RegisterId reg = ProducerRegistry.INPUT_REGISTERS.get(b.name());
        return b.equals(reg == null ? state.getMem(new MemKey.Binding(b.name())) : state.get(FragmentTransitions.node(reg)));
    }

    private static final class Plan {
        private final ProducerRegistry.Context ctx;
        private final ValueSlot.Result result;
        private final Addr scratch;
        private final List<MicroOp> prefix = new ArrayList<>();
        private final Map<Integer, MemKey> immediates = new HashMap<>();

        Plan(ProducerRegistry.Context ctx, ValueSlot.Result result) {
            this.ctx = ctx;
            this.result = result;
            scratch = new Addr.ZpScratch(ctx.temp());
        }

        void emit(Schedule schedule, Source left, Source right) {
            if (schedule == Schedule.SAVE_INDEX) {
                prepareBoth(left, right);
                finish(right, false);
                return;
            }
            boolean computedLeft = left.kind() == Operand.COMPUTED;
            Source computed = computedLeft ? left : right;
            Source other = computedLeft ? right : left;
            if (schedule == Schedule.SAVE_VALUE) {
                if (other.kind() != Operand.ACCUMULATOR) load(other);
                prefix.add(new MicroOp.Store(RegisterId.A, scratch));
                other = new Source(Operand.DIRECT, scratch);
            }
            prepareIndex(computed);
            if (computedLeft || result.op().isCommutative()) {
                load(computed);
                finish(other, !computedLeft);
            } else {
                load(other);
                finish(computed, false);
            }
        }

        private void prepareBoth(Source left, Source right) {
            if (left.constant() == null && right.constant() != null) {
                // Use the original Y before loading the right-hand constant index.
                prepareIndex(left);
                load(left);
                prefix.add(new MicroOp.Store(RegisterId.A, scratch));
                prepareIndex(right);
                prefix.add(new MicroOp.Load(RegisterId.A, scratch));
            } else {
                // Preserve the right index before computing the left one in Y.
                readIndex(right);
                prefix.add(new MicroOp.Store(RegisterId.A, scratch));
                prepareIndex(left);
                load(left);
                prefix.add(new MicroOp.Load(RegisterId.Y, scratch));
            }
        }

        private void readIndex(Source source) {
            if (source.constant() != null) {
                immediates.put(prefix.size(), source.constant());
                prefix.add(new MicroOp.LoadImm(RegisterId.Y, "#{" + source.constant().name() + "}"));
            }
            prefix.add(new MicroOp.Load(RegisterId.A, source.inner()));
        }

        private void prepareIndex(Source source) {
            readIndex(source);
            prefix.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
        }

        private void load(Source source) {
            if (source.address() instanceof Addr.ImmStr imm) {
                immediates.put(prefix.size(), source.immediate());
                prefix.add(new MicroOp.LoadImm(RegisterId.A, imm.value()));
            } else {
                prefix.add(new MicroOp.Load(RegisterId.A, source.address()));
            }
        }

        private void finish(Source operand, boolean reversed) {
            var cpu = ctx.goal().cpu();
            if (prefix.stream().anyMatch(op -> op.info(cpu) == null)) return;
            MicroOps.Builder builder = MicroOps.builder(cpu).addAll(prefix);
            if (!result.op().appendTo(builder, operand.address(), cpu)) return;
            MicroOps ops = builder.build();
            if (operand.immediate() != null) immediates.put(ops.getOps().size() - 1, operand.immediate());
            Map<Integer, MemKey> sources = Map.copyOf(immediates);
            ValueSlot.Result requested = result;
            ctx.add(
                    s -> available(s, requested.left()) && available(s, requested.right()),
                    s -> replay(s, ops, sources, reversed), ops);
        }

        private static MachineState replay(MachineState state, MicroOps ops, Map<Integer, MemKey> sources,
                                           boolean reversed) {
            List<MicroOp> instructions = ops.getOps();
            for (int i = 0; i < instructions.size(); i++)
                state = FragmentTransitions.step(state, instructions.get(i), sources.get(i));
            if (reversed && state.get(ResourceNode.A) instanceof ValueSlot.Result r)
                state = state.withRegister(ResourceNode.A, new ValueSlot.Result(r.op(), r.right(), r.left()));
            return state;
        }
    }
}
