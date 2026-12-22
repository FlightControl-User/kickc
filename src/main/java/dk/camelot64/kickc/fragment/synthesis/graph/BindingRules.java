package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.synthesis.graph.ProducerRegistry.Context;

import static dk.camelot64.kickc.fragment.synthesis.graph.FragmentTransitions.node;

/** Address a scalar or an individual byte of a wider binding without losing its symbolic key. */
final class BindingRules {
    private BindingRules() {}

    record Bound(MemKey key, boolean zp, Addr address, String immediate, boolean writable, boolean zero) {
        static Bound resolve(Context ctx, MemKey key, boolean zp) {
            var part = key instanceof MemKey.BindingOff off ? off : null;
            String name = part == null ? ((MemKey.Binding) key).name() : part.name();
            boolean constant = isConstantBinding(name);
            boolean writable = !constant && ctx.goal().goalState().memKeys().contains(key);
            if (!ctx.references(key, writable)) return null;

            int offset = part == null ? 0 : part.offset();
            String immediate = !constant ? null : part == null ? formatImmediate(name) : formatImmediateOffset(name, offset);
            Addr address = constant ? Addr.imm(immediate) : BindingRules.address(name, zp, offset);
            boolean zero = writable && new ValueSlot.Binding("0").equals(ctx.goal().goalState().getMem(key));
            return new Bound(key, zp, address, immediate, writable, zero);
        }
    }

    static void load(Context ctx, Bound binding) {
        boolean zero = binding.key() instanceof MemKey.Binding b && b.name().equals("0");
        for (RegisterId reg : ctx.moveRegisters()) {
            if (zero && ScalarRules.clearRegister(ctx, reg, binding.key())) continue;
            MicroOp op = binding.immediate() == null
                    ? new MicroOp.Load(reg, binding.address())
                    : new MicroOp.LoadImm(reg, binding.immediate());
            ctx.add(s -> !(s.getMem(binding.key()) instanceof ValueSlot.Unknown),
                    s -> FragmentTransitions.step(s, op, binding.key()), op);
        }
        // AXS can consume both copies immediately. The immediate LAX form is unstable.
        if (binding.immediate() == null && ctx.destination(RegisterId.X)
                && (ctx.operations().contains(AluOp.PLUS) || ctx.operations().contains(AluOp.MINUS))) {
            MicroOp load = new MicroOp.Lax(binding.address());
            ctx.add(s -> !(s.getMem(binding.key()) instanceof ValueSlot.Unknown),
                    s -> FragmentTransitions.step(s, load, binding.key()), load);
        }
    }

    static void store(Context ctx, Bound binding) {
        for (RegisterId reg : ctx.moveRegisters()) {
            MicroOp op = new MicroOp.Store(reg, binding.address());
            ctx.add(s -> !(s.get(node(reg)) instanceof ValueSlot.Unknown),
                    s -> FragmentTransitions.step(s, op, binding.key()), op);
        }
    }

    /** SAX writes the conjunction directly, preserving both inputs and all flags. */
    static void sax(Context ctx, Bound binding) {
        if (!ctx.operations().contains(AluOp.AND) || !ctx.available(RegisterId.X)) return;
        MicroOp.Sax store = new MicroOp.Sax(binding.address());
        ctx.add(s -> ScalarRules.wantsAx(ctx, s),
                s -> FragmentTransitions.step(s, store, binding.key()), store);
    }

    /** CMOS memory updates. TRB clears selected bits, so invert an AND mask first. */
    static void updateBits(Context ctx, Bound binding) {
        MemKey key = binding.key();
        for (AluOp op : ctx.operations()) {
            if (op != AluOp.OR && op != AluOp.AND) continue;
            MicroOp[] instructions = op == AluOp.OR
                    ? new MicroOp[]{new MicroOp.Tsb(binding.address())}
                    : new MicroOp[]{new MicroOp.Eor(Addr.imm(255)), new MicroOp.Trb(binding.address())};
            ctx.add(s -> ctx.wants(op, s.getMem(key), s.get(ResourceNode.A))
                            || ctx.wants(op, s.get(ResourceNode.A), s.getMem(key)),
                    s -> {
                        ValueSlot a = s.get(ResourceNode.A), mem = s.getMem(key);
                        ValueSlot value = ctx.wants(op, mem, a) ? op.goal(mem, a) : op.goal(a, mem);
                        MachineState next = s.withMem(key, value);
                        return op == AluOp.OR ? next : next.withRegister(ResourceNode.A,
                                AluOp.XOR.goal(a, new ValueSlot.Const(255)));
                    }, instructions);
        }
    }

    static void clear(Context ctx, Bound binding) {
        // On the 65CE02 and its descendants STZ writes the current value of Z.
        MicroOp[] clear = ctx.cpu().hasRegisterZ()
                ? new MicroOp[]{new MicroOp.LoadImm(RegisterId.A, "#0"), new MicroOp.Store(RegisterId.A, binding.address())}
                : new MicroOp[]{new MicroOp.StoreZero(binding.address())};
        MicroOps ops = MicroOps.tryOf(ctx.cpu(), clear);
        if (ops == null) return;
        // A synthesized LDA #0 / STA clobbers A. Native STZ preserves it.
        ValueSlot zero = new ValueSlot.Binding("0");
        ctx.add(s -> true, s -> {
            MachineState next = s.withMem(binding.key(), zero);
            return ops.clobber().isRegisterA() ? next.withRegister(ResourceNode.A, zero) : next;
        }, ops);
    }

    static void arithmetic(Context ctx, Bound binding) {
        ScalarRules.arithmetic(ctx, binding.address(), binding.key(), s -> s.getMem(binding.key()));
    }

    /** x - A is x + ~A + 1 in binary mode, for both immediate and memory operands. */
    static void reverseSubtract(Context ctx, Bound binding) {
        ctx.add(s -> ctx.wants(AluOp.MINUS, s.getMem(binding.key()), s.get(ResourceNode.A)),
                s -> s.withRegister(ResourceNode.A,
                        new ValueSlot.Result(AluOp.MINUS, s.getMem(binding.key()), s.get(ResourceNode.A)))
                        .withCarry(CarryState.UNKNOWN),
                new MicroOp.Eor(Addr.imm("#$ff")), new MicroOp.Sec(), new MicroOp.Adc(binding.address()));
    }

    /** A scalar operand is either immediate or read directly from its binding. */
    static Addr direct(String name) {
        if (name.isEmpty() || ProducerRegistry.INPUT_REGISTERS.containsKey(name)) return null;
        return switch (name.charAt(0)) {
            case 'c' -> Addr.imm(formatImmediate(name));
            case 'm', 'z' -> address(name, name.startsWith("z"), 0);
            default -> null;
        };
    }

    static Addr address(String binding, boolean zp, int offset) {
        return zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);
    }

    /** Returns {@code true} if the binding represents a constant (immediate) value. */
    static boolean isConstantBinding(String binding) {
        if (binding == null || binding.isEmpty()) return false;
        char first = binding.charAt(0);
        return first == 'c' || Character.isDigit(first) || first == '-' || first == '+';
    }

    static String formatImmediate(String binding) {
        if (binding != null && !binding.isEmpty() && binding.charAt(0) == 'c') {
            return "#{" + binding + "}";
        }
        return "#" + binding;
    }

    static String formatImmediateOffset(String binding, int offset) {
        if (binding != null && !binding.isEmpty() && binding.charAt(0) == 'c') {
            return switch (offset) {
                case 0 -> "#<{" + binding + "}";
                case 1 -> "#>{" + binding + "}";
                case 2 -> "#<{" + binding + "}>>$10";
                case 3 -> "#>{" + binding + "}>>$10";
                default -> "#byte" + offset + "{" + binding + "}";
            };
        }
        return switch (offset) {
            case 0 -> "#<" + binding;
            case 1 -> "#>" + binding;
            default -> "#byte" + offset + binding;
        };
    }
}
