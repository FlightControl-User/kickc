package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;

/** Address selection shared by byte loads and accumulator consumers. */
final class IndexedAddressRules {
    enum Base { ABSOLUTE, ZP_POINTER, MEMORY_POINTER, SCRATCH }
    enum Preparation { NONE, ZERO_Y, X_TO_Y, X_VIA_A, STAGE }

    record Rule(Base base, RegisterId index, Preparation preparation, RegisterId carrier,
                List<RegisterId> destinations) {
        Rule(Base base, RegisterId index, Preparation preparation, List<RegisterId> destinations) {
            this(base, index, preparation, null, destinations);
        }

        static Rule pointer(RegisterId index, RegisterId carrier) {
            return new Rule(Base.MEMORY_POINTER, index, Preparation.STAGE, carrier, List.of(A));
        }

        boolean destroysA() { return preparation == Preparation.X_VIA_A || carrier == A; }
    }

    private IndexedAddressRules() {}

    static void arithmetic(ProducerRegistry.Context ctx) {
        for (ValueSlot.Result r : ctx.results()) {
            if (r.right() instanceof ValueSlot.IndexedLoad load) emit(ctx, load, r);
            emitPreparedAlu(ctx, r, false);
            if (r.op().isCommutative() || r.op() == AluOp.MINUS) emitPreparedAlu(ctx, r, true);
        }
    }

    /** A null consumer denotes a load. An ALU request must match both operands exactly. */
    static void emit(ProducerRegistry.Context ctx, ValueSlot.IndexedLoad term, ValueSlot.Result consumer) {
        if (!(term.ptr() instanceof ValueSlot.Binding binding)) return;
        String name = binding.name();
        MemKey.Binding key = new MemKey.Binding(name);
        Boolean zp = ctx.goal().bindings().get(key);
        if (zp == null) return;
        Base base = name.startsWith("c") ? Base.ABSOLUTE : zp ? Base.ZP_POINTER : Base.MEMORY_POINTER;
        for (Rule rule : ProducerRegistry.ADDRESSES) {
            if (rule.base() != base || !available(ctx, rule, term)) continue;
            if (consumer != null && rule.destroysA()) continue;
            Addr addr = address(rule, name, ctx.pointer());
            List<MicroOp> prefix = preparation(rule, name, ctx);
            Cpu65xx cpu = ctx.goal().cpu();
            if (prefix.stream().anyMatch(op -> op.info(cpu) == null)) continue;
            for (RegisterId dst : rule.destinations()) {
                if (!ctx.goal().resources().contains(FragmentTransitions.node(dst))) continue;
                MicroOps.Builder builder = MicroOps.builder(cpu).addAll(prefix);
                if (consumer == null) {
                    MicroOp load = new MicroOp.Load(dst, addr);
                    if (!builder.tryAdd(load)) continue;
                } else if (dst != A || !consumer.op().appendTo(builder, addr, cpu)) continue;
                MicroOps ops = builder.build();
                ctx.add(
                        s -> s.getMem(key).equals(binding)
                                && (rule.index() == null || s.get(FragmentTransitions.node(rule.index())).equals(term.idx()))
                                && (consumer == null || s.get(ResourceNode.A).equals(consumer.left())),
                        s -> FragmentTransitions.apply(s, ops), ops);
            }
            // Prefer a native LDX at equal cost. LAX can also load X through (zp),Y.
            if (consumer == null && ctx.destination(X) && ctx.available(X)
                    && ctx.goal().resources().contains(ResourceNode.A)) {
                MicroOps.Builder builder = MicroOps.builder(cpu).addAll(prefix);
                if (builder.tryAdd(new MicroOp.Lax(addr))) {
                    MicroOps ops = builder.build();
                    ctx.add(s -> s.getMem(key).equals(binding)
                                    && (rule.index() == null || s.get(FragmentTransitions.node(rule.index())).equals(term.idx())),
                            s -> FragmentTransitions.apply(s, ops), ops);
                }
            }
        }
    }

    private static boolean available(ProducerRegistry.Context ctx, Rule rule, ValueSlot.IndexedLoad term) {
        ResourceSet resources = ctx.goal().resources();
        if (rule.preparation() != Preparation.NONE && !resources.contains(ResourceNode.Y)) return false;
        if (rule.carrier() != null && !ctx.available(rule.carrier())) return false;
        if (rule.index() == null) return term.idx() instanceof ValueSlot.Const c && c.value() == 0;
        return resources.contains(FragmentTransitions.node(rule.index()));
    }

    /** Adding to the base keeps the effective address correct even for an index of 255. */
    static Addr absoluteOffset(String name, RegisterId index, int offset) {
        if (index == null) return Addr.absOff(name, offset);
        if (offset == 0) return index == X ? new Addr.AbsIdxX(name) : new Addr.AbsIdxY(name);
        return index == X ? new Addr.AbsIdxXOff(name, offset) : new Addr.AbsIdxYOff(name, offset);
    }

    static Addr address(Rule rule, String name, ScratchSlot ptr) {
        return switch (rule.base()) {
            case ABSOLUTE -> absoluteOffset(name, rule.index(), 0);
            case MEMORY_POINTER, SCRATCH -> new Addr.ZpScratchIndIdx(ptr, Y);
            case ZP_POINTER -> {
                if (rule.index() == Z) yield new Addr.ZpIndIdx(name, Z);
                if (rule.index() == null && rule.preparation() == Preparation.NONE) yield new Addr.ZpInd(name);
                yield new Addr.ZpIndY(name);
            }
        };
    }

    /** Project an upper byte of an indexed operand without wrapping the effective address. */
    static void emitByte(ProducerRegistry.Context ctx, ValueSlot.ByteOf part) {
        int offset = part.byteIndex();
        if (offset < 1 || offset > 3 || !(part.operand() instanceof ValueSlot.IndexedLoad load)
                || !(load.ptr() instanceof ValueSlot.Binding base)) return;
        MemKey.Binding key = new MemKey.Binding(base.name());
        Boolean zp = ctx.goal().bindings().get(key);
        if (zp == null) return;
        Cpu65xx cpu = ctx.goal().cpu();
        if (base.name().startsWith("c")) {
            for (Rule rule : ProducerRegistry.ADDRESSES) {
                if (rule.base() != Base.ABSOLUTE || !available(ctx, rule, load)) continue;
                Addr address = absoluteOffset(base.name(), rule.index(), offset);
                MicroOp op = new MicroOp.Load(A, address);
                if (op.info(cpu) == null) continue;
                ResourceNode index = FragmentTransitions.node(rule.index());
                ctx.add(
                        s -> load.idx().equals(s.get(index)) && base.equals(s.getMem(key)),
                        s -> s.withRegister(ResourceNode.A, part), op);
            }
            return;
        }
        if (!ctx.goal().resources().contains(ResourceNode.Y)) return;

        List<MicroOp> ops = new ArrayList<>();
        if (zp && ctx.goal().addresses().indexFits(load.idx(), offset + 1)) {
            ValueSlot projected = ValueSlotAlgebra.applyDelta(load.idx(), offset);
            boolean immediate;
            if (projected instanceof ValueSlot.Const fixed) {
                ops.add(new MicroOp.Load(Y, Addr.imm(fixed.value())));
                immediate = true;
            } else if (load.idx() instanceof ValueSlot.Binding b && BindingRules.isConstantBinding(b.name())) {
                ops.add(new MicroOp.LoadImm(Y, BindingRules.formatImmediate(b.name()) + "+" + offset));
                immediate = true;
            } else {
                for (int i = 0; i < offset; i++) ops.add(new MicroOp.IncReg(Y));
                immediate = false;
            }
            ops.add(new MicroOp.Load(A, new Addr.ZpIndY(base.name())));
            ctx.add(s -> base.equals(s.getMem(key)) && (immediate || load.idx().equals(s.get(ResourceNode.Y))),
                    s -> s.withRegister(ResourceNode.Y, projected).withRegister(ResourceNode.A, part),
                    ops.toArray(MicroOp[]::new));
            return;
        }
        // The projected byte may be the high byte of the pointer itself. Even a
        // temporary INC of that binding changes the value observed through it.
        // Add the displacement to a private 16-bit base, leaving the index intact.
        ops.add(new MicroOp.Load(A, Addr.imm(offset)));
        addIndex(ops, BindingRules.address(base.name(), zp, 0), BindingRules.address(base.name(), zp, 1), ctx.pointer());
        ops.add(new MicroOp.Load(A, new Addr.ZpScratchIndIdx(ctx.pointer(), Y)));
        if (ops.stream().anyMatch(op -> op.info(cpu) == null)) return;
        MicroOps sequence = MicroOps.builder(cpu).addAll(ops).build();
        ctx.add(s -> base.equals(s.getMem(key)) && load.idx().equals(s.get(ResourceNode.Y)),
                s -> FragmentTransitions.apply(s, sequence).withRegister(ResourceNode.A, part), sequence);
    }

    /** Return the first access only when this word reads two consecutive bytes. */
    static ValueSlot.IndexedLoad wordRead(ValueSlot.WordValue word) {
        if (!(word.lo() instanceof ValueSlot.IndexedLoad lo)) return null;
        return word.hi().equals(new ValueSlot.IndexedLoad(lo.ptr(), ValueSlotAlgebra.applyDelta(lo.idx(), 1)))
                ? lo : null;
    }

    /** The reader writes both scratch bytes. The row also describes its register effects. */
    @FunctionalInterface
    interface Reader {
        void read(List<MicroOp> ops, String name, ScratchSlot ptr, RegisterId index);
    }

    record Fetch(Base source, RegisterId index, Reader reader, Integer finalY, boolean altersCarry) {}

    /** Materialize a demanded pointer for subsequent loads, stores or arithmetic. */
    static void prepareWord(ProducerRegistry.Context ctx, ValueSlot.WordValue word) {
        var lo = wordRead(word);
        if (lo == null) return;
        String name = lo.ptr() instanceof ValueSlot.Binding b ? b.name() : null;
        Base source = lo.ptr() instanceof ValueSlot.WordValue ? Base.SCRATCH
                : PointerRules.directBase(name);
        if (source == null) return;
        for (Fetch row : ProducerRegistry.WORD_FETCHES) {
            if (row.source() != source) continue;
            if (row.index() != null && !ctx.available(row.index())) continue;
            if (row.finalY() != null && !ctx.available(Y)) continue;
            // An index can be loaded from a binding during search. The edge predicate
            // checks its actual value at use, irrespective of its original location.
            if (row.index() == null && !lo.idx().equals(new ValueSlot.Const(0))) continue;
            for (var carrier : ProducerRegistry.POINTER_CARRIERS) {
                RegisterId reg = carrier.register();
                // Both bytes must use the original index. Indirect reads require A.
                if (!ctx.available(reg) || reg == row.index() || reg != A && source != Base.ABSOLUTE) continue;
                fetch(ctx, word, lo, name, row, carrier);
            }
        }
    }

    private static void fetch(ProducerRegistry.Context ctx, ValueSlot.WordValue word, ValueSlot.IndexedLoad lo,
                              String name, Fetch row, PointerRules.Carrier carrier) {
        MemKey.ScratchPtr target = new MemKey.ScratchPtr(ctx.pointer());
        MemKey source = name == null ? target : new MemKey.Binding(name);
        boolean stepY = row.source() == Base.ZP_POINTER && row.index() == Y
                && ctx.goal().addresses().canStepY(name, lo.idx(), 2);
        boolean keepY = !stepY && row.source() == Base.ZP_POINTER
                && ctx.goal().goalState().containsSubterm(ProducerRegistry.WORD_INDICES.get(Y));
        Addr savedY = new Addr.ZpScratch(ctx.savedY());
        List<MicroOp> ops = new ArrayList<>();
        if (keepY) ops.add(new MicroOp.Store(Y, savedY));
        if (carrier.preserveA()) ops.add(new MicroOp.Push(A));
        if (stepY) {
            // Both reads use the original pointer. Restore Y for the outer access.
            Addr indirect = new Addr.ZpIndY(name);
            ops.add(new MicroOp.Load(A, indirect));
            ops.add(new MicroOp.Store(A, new Addr.ZpScratch(ctx.pointer())));
            ops.add(new MicroOp.IncReg(Y));
            ops.add(new MicroOp.Load(A, indirect));
            ops.add(new MicroOp.Store(A, new Addr.ZpScratchOff(ctx.pointer(), 1)));
            ops.add(new MicroOp.DecReg(Y));
        } else if (row.source() == Base.SCRATCH && ctx.goal().addresses().indexFits(lo.idx(), 2)) {
            staged(ops, name, ctx.pointer(), null);
            ops.add(new MicroOp.LoadImm(Y, "#0"));
        } else if (carrier.register() == A) row.reader().read(ops, name, ctx.pointer(), row.index());
        else absolute(ops, name, ctx.pointer(), row.index(), carrier.register());
        if (carrier.preserveA()) ops.add(new MicroOp.Pull(A));
        if (keepY) ops.add(new MicroOp.Load(Y, savedY));
        ctx.add(s -> (!carrier.preserveA() || !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown))
                        && !word.equals(s.getMem(target)) && lo.ptr().equals(s.getMem(source))
                        && (row.index() == null || lo.idx().equals(s.get(FragmentTransitions.node(row.index())))),
                s -> {
                    MachineState next = FragmentTransitions.withPointer(s, ctx.pointer(), word);
                    if (!carrier.preserveA()) next = next.withRegister(FragmentTransitions.node(carrier.register()),
                            stepY || row.source() == Base.ABSOLUTE ? word.hi() : word.lo());
                    if (stepY) return next;
                    if (keepY) next = next.withMem(new MemKey.Scratch(ctx.savedY()), s.get(ResourceNode.Y));
                    else if (row.finalY() != null) next = next.withRegister(ResourceNode.Y, new ValueSlot.Const(row.finalY()));
                    return row.altersCarry() ? next.withCarry(CarryState.UNKNOWN) : next;
                }, ops.toArray(MicroOp[]::new));
    }

    static void absolute(List<MicroOp> ops, String name, ScratchSlot ptr, RegisterId index) {
        absolute(ops, name, ptr, index, A);
    }

    private static void absolute(List<MicroOp> ops, String name, ScratchSlot ptr, RegisterId index, RegisterId carrier) {
        ops.add(new MicroOp.Load(carrier, absoluteOffset(name, index, 0)));
        ops.add(new MicroOp.Store(carrier, new Addr.ZpScratch(ptr)));
        ops.add(new MicroOp.Load(carrier, absoluteOffset(name, index, 1)));
        ops.add(new MicroOp.Store(carrier, new Addr.ZpScratchOff(ptr, 1)));
    }

    /** Read high first so Y is ready for an unindexed access. */
    static void indirect(List<MicroOp> ops, String name, ScratchSlot ptr, RegisterId index) {
        Addr indirect = new Addr.ZpIndY(name);
        ops.add(new MicroOp.LoadImm(Y, "#1"));
        ops.add(new MicroOp.Load(A, indirect));
        ops.add(new MicroOp.Store(A, new Addr.ZpScratchOff(ptr, 1)));
        ops.add(new MicroOp.DecReg(Y));
        ops.add(new MicroOp.Load(A, indirect));
        ops.add(new MicroOp.Store(A, new Addr.ZpScratch(ptr)));
    }

    /** Form the full address first so an index of 255 still reaches the next page. */
    static void indexed(List<MicroOp> ops, String name, ScratchSlot ptr, RegisterId index) {
        ops.add(new MicroOp.Transfer(index, A));
        addIndex(ops, Addr.zp(name), Addr.zpOff(name, 1), ptr);
        ops.add(new MicroOp.LoadImm(Y, "#0"));
        staged(ops, name, ptr, null);
    }

    /** Add the unsigned byte in A to a pointer, carrying into its high byte. */
    static void addIndex(List<MicroOp> ops, Addr low, Addr high, ScratchSlot ptr) {
        ops.add(new MicroOp.Clc());
        ops.add(new MicroOp.Adc(low));
        ops.add(new MicroOp.Store(A, new Addr.ZpScratch(ptr)));
        ops.add(new MicroOp.Load(A, high));
        ops.add(new MicroOp.Adc(Addr.imm(0)));
        ops.add(new MicroOp.Store(A, new Addr.ZpScratchOff(ptr, 1)));
    }

    /** Both reads use the original scratch address, so save its low result on the stack. */
    static void staged(List<MicroOp> ops, String name, ScratchSlot ptr, RegisterId index) {
        Addr indirect = new Addr.ZpScratchIndIdx(ptr, Y);
        Addr high = new Addr.ZpScratchOff(ptr, 1);
        ops.add(new MicroOp.Load(A, indirect));
        ops.add(new MicroOp.Push(A));
        ops.add(new MicroOp.IncReg(Y));
        if (index != null) {
            // Only the private scratch address can change on an index wrap.
            ops.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
            ops.add(new MicroOp.Inc(high));
            ops.add(new MicroOp.Label("!:"));
        }
        ops.add(new MicroOp.Load(A, indirect));
        ops.add(new MicroOp.Store(A, high));
        ops.add(new MicroOp.Pull(A));
        ops.add(new MicroOp.Store(A, new Addr.ZpScratch(ptr)));
        if (index != null) ops.add(new MicroOp.LoadImm(Y, "#0"));
    }

    /** A direct or staged address can supply either operand while the other stays in A. */
    static void emitPreparedAlu(ProducerRegistry.Context ctx, ValueSlot.Result result, boolean reversed) {
        ValueSlot operand = reversed ? result.left() : result.right();
        if (!(operand instanceof ValueSlot.IndexedLoad load) || !(load.ptr() instanceof ValueSlot.WordValue)) return;
        PointerRules.direct(ctx, load.ptr(), load.idx(), (addr, ready) -> consume(ctx, result, reversed, addr, ready));
        var ptr = new MemKey.ScratchPtr(ctx.pointer());
        consume(ctx, result, reversed, new Addr.ZpScratchIndIdx(ctx.pointer(), Y),
                s -> load.idx().equals(s.get(ResourceNode.Y)) && load.ptr().equals(s.getMem(ptr)));
    }

    private static void consume(ProducerRegistry.Context ctx, ValueSlot.Result result, boolean reversed,
                                Addr address, Predicate<MachineState> ready) {
        if (reversed && result.op() == AluOp.MINUS) {
            ScalarRules.subtractIndexed(ctx, result, address, ready);
            return;
        }
        ValueSlot left = reversed ? result.right() : result.left();
        var builder = MicroOps.builder(ctx.cpu());
        if (!result.op().appendTo(builder, address, ctx.cpu())) return;
        ctx.add(s -> left.equals(s.get(ResourceNode.A)) && ready.test(s)
                        && (result.op().requiredCarry() == null || s.flags().d() != FlagState.Bit.SET),
                s -> s.withRegister(ResourceNode.A, result), builder.build());
    }

    /** Materialize the word at a pointer, preserving A when it holds a live operand. */
    static boolean readPointer(List<MicroOp> ops, String name, ScratchSlot ptr, boolean preserveA) {
        Base source = PointerRules.directBase(name);
        for (Fetch row : ProducerRegistry.WORD_FETCHES) {
            if (row.source() != source || row.index() != null) continue;
            if (preserveA) ops.add(new MicroOp.Push(A));
            row.reader().read(ops, name, ptr, null);
            if (preserveA) ops.add(new MicroOp.Pull(A));
            return true;
        }
        return false;
    }

    private static List<MicroOp> preparation(Rule rule, String name, ProducerRegistry.Context ctx) {
        Addr temp = new Addr.ZpScratch(ctx.temp());
        Addr savedY = new Addr.ZpScratch(ctx.savedY());
        MicroOp zeroY = new MicroOp.LoadImm(Y, "#0");
        return switch (rule.preparation()) {
            case NONE -> List.of();
            case ZERO_Y -> List.of(zeroY);
            case X_TO_Y -> List.of(new MicroOp.Store(X, temp), new MicroOp.Load(Y, temp));
            case X_VIA_A -> List.of(new MicroOp.Transfer(X, A), new MicroOp.Transfer(A, Y));
            case STAGE -> {
                List<MicroOp> ops = new ArrayList<>();
                boolean spill = rule.index() == rule.carrier();
                if (spill) ops.add(new MicroOp.Store(Y, savedY));
                PointerRules.stage(ops, ctx.pointer(), name, false, rule.carrier());
                if (spill) ops.add(new MicroOp.Load(Y, savedY));
                if (rule.index() == null) ops.add(zeroY);
                yield ops;
            }
        };
    }
}
