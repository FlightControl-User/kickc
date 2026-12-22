package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.ArrayList;
import java.util.List;

import static dk.camelot64.kickc.fragment.microop.RegisterId.A;
import static dk.camelot64.kickc.fragment.microop.RegisterId.X;
import static dk.camelot64.kickc.fragment.microop.RegisterId.Y;

/** Whole-range copies and zero fills. */
final class IndirectMemoryRules {

    private static final ValueSlot ZERO = new ValueSlot.Const(0);

    private IndirectMemoryRules() {}

    private record Range(ValueSlot pointer, ValueSlot index, ScratchSlot slot) {
        Addr direct(RegisterId register) {
            return PointerRules.directAddress(PointerRules.pointerBinding(pointer), register);
        }

        String fixedBase() {
            String name = PointerRules.pointerBinding(pointer);
            return ZERO.equals(index) && name != null && name.startsWith("c") ? name : null;
        }
    }

    /** A zero fill has no source range. Copies always visit source bytes in ascending order. */
    private record Block(Range dst, Range src, ValueSlot count) {
        static Block from(FragmentGoal goal, MemKey.ScratchPtrIndexed dst, ValueSlot effect) {
            if (effect instanceof ValueSlot.FilledMemory fill)
                return new Block(new Range(fill.dstPtr(), fill.dstIdx(), dst.slot()), null, fill.count());
            if (effect instanceof ValueSlot.CopiedMemory copy && goal.goalSpec() instanceof FragmentGoal.MemcpySpec spec
                    && spec.indexReg() == dst.indexReg() && spec.dstScratchPtr().equals(dst.slot())
                    && !dst.slot().equals(spec.srcScratchPtr()))
                return new Block(new Range(copy.dstPtr(), copy.dstIdx(), dst.slot()),
                        new Range(copy.srcPtr(), copy.srcIdx(), spec.srcScratchPtr()), copy.count());
            return null;
        }

        boolean pages() { return count instanceof ValueSlot.WordValue; }
        boolean single() { return count instanceof ValueSlot.Const c && c.value() == 1; }
        boolean indexed() { return !ZERO.equals(dst.index()) || src != null && !ZERO.equals(src.index()); }
        boolean fixedBases() {
            return dst.fixedBase() != null && (src == null || src.fixedBase() != null);
        }
    }

    static void emit(ProducerRegistry.Context ctx) {
        FragmentGoal goal = ctx.goal();
        for (MemKey key : goal.goalState().memKeys()) {
            if (!(key instanceof MemKey.ScratchPtrIndexed dst) || dst.indexReg() != Y) continue;
            ValueSlot effect = goal.goalState().getMem(key);
            Block block = Block.from(goal, dst, effect);
            if (block == null) continue;
            List<MicroOp> ops = new ArrayList<>();
            List<Range> staged = new ArrayList<>(2);
            if (!transfer(block, ops, staged) || ops.stream().anyMatch(op -> op.info(goal.cpu()) == null)) continue;
            MicroOps sequence = MicroOps.builder(goal.cpu()).addAll(ops).build();
            ctx.add(s -> s.satisfies(goal.startState()) && !s.getMem(key).equals(effect), s -> {
                MachineState next = FragmentTransitions.invalidate(s.withMem(key, effect), sequence.clobber());
                for (Range range : staged) {
                    ScratchSlot slot = range.slot();
                    var address = (ValueSlot.WordValue) range.pointer();
                    boolean indexed = !ZERO.equals(range.index());
                    if (indexed || block.pages()) {
                        // Page advances preserve the low byte. An added index can change both bytes.
                        next = next.withMem(new MemKey.Scratch(slot), indexed ? ValueSlot.UNKNOWN : address.lo())
                                .withMem(new MemKey.ScratchOff(slot, 1), ValueSlot.UNKNOWN)
                                .withMem(new MemKey.ScratchPtr(slot), ValueSlot.UNKNOWN);
                    } else next = FragmentTransitions.withPointer(next, slot, address);
                }
                return next;
            }, sequence);
        }
    }

    private static Addr byteAddress(String binding, int offset) {
        return binding.startsWith("c") ? Addr.imm(BindingRules.formatImmediateOffset(binding, offset))
                : BindingRules.address(binding, binding.startsWith("z"), offset);
    }

    private static Addr limit(ValueSlot count) {
        if (count instanceof ValueSlot.Const c && c.value() >= 0 && c.value() <= 255) return Addr.imm(c.value());
        return count instanceof ValueSlot.Binding b ? BindingRules.direct(b.name()) : null;
    }

    /** A byte index covers the whole object. Only the last increment may wrap.
     * The processor still carries into the high byte when adding the index to the base.
     * Walk a shared offset with one register, or use the zero-based side as the counter. */
    private static boolean indexedTransfer(Block block, List<MicroOp> ops) {
        Range dst = block.dst(), src = block.src();
        boolean shared = src == null || dst.index().equals(src.index());
        boolean sourceIndexed = src != null && !ZERO.equals(src.index());
        if (!shared && sourceIndexed && !ZERO.equals(dst.index())) return false;
        ValueSlot offset = sourceIndexed ? src.index() : dst.index();
        RegisterId input = WideAccess.reg(offset);
        RegisterId count = WideAccess.reg(block.count());
        Addr size = limit(block.count());
        // Two walking indexes leave no register for a mutable count.
        if (!shared && !immediate(size)) return false;
        if (size == null && count != X && count != Y && count != A) return false;

        for (RegisterId index : input == X ? List.of(X, Y) : List.of(Y, X)) {
            RegisterId other = index == Y ? X : Y;
            Addr store = dst.direct(shared || !sourceIndexed ? index : other);
            Addr load = src == null ? null : src.direct(sourceIndexed ? index : other);
            if (store == null || src != null && load == null) continue;
            if (input != index && count == index || input == other && count == A) continue;
            if (input == other) ops.add(new MicroOp.Transfer(other, A));
            if (input == A || input == other) ops.add(new MicroOp.Transfer(A, index));
            else if (input != index) {
                Addr initial = limit(offset);
                if (initial == null) return false;
                ops.add(new MicroOp.Load(index, initial));
            }

            boolean testZero = !immediate(size);
            if (!shared) ops.add(new MicroOp.Load(other, Addr.imm(0)));
            else if (!block.single()) {
                if (count == other) ops.add(new MicroOp.Cmp(other, Addr.imm(0)));
                else if (count == A || count == index) {
                    if (count == index) ops.add(new MicroOp.Transfer(index, A));
                    ops.add(new MicroOp.Transfer(A, other));
                } else ops.add(new MicroOp.Load(other, size));
                if (testZero) ops.add(new MicroOp.Branch(BranchCond.EQ, "!e+"));
            }
            if (src == null) ops.add(new MicroOp.LoadImm(A, "#0"));
            if (!block.single()) ops.add(new MicroOp.Label("!:"));
            if (load != null) ops.add(new MicroOp.Load(A, load));
            ops.add(new MicroOp.Store(A, store));
            if (!block.single()) {
                ops.add(new MicroOp.IncReg(index));
                if (!shared) ops.add(new MicroOp.IncReg(other));
                ops.add(shared ? new MicroOp.DecReg(other) : new MicroOp.Cmp(other, size));
                ops.add(new MicroOp.Branch(BranchCond.NEQ, "!-"));
                if (testZero) ops.add(new MicroOp.Label("!e:"));
            }
            return true;
        }
        return false;
    }

    /** Fold the offset into a private pointer when the ranges cannot walk directly. */
    private static Addr address(Range range, Block block, List<MicroOp> ops, List<Range> staged) {
        String name = PointerRules.pointerBinding(range.pointer());
        if (name == null || BindingRules.direct(name) == null) return null;
        if (ZERO.equals(range.index())) {
            // After a single store neither pointer is read again. Longer copies can
            // overwrite either pointer binding and must snapshot mutable addresses.
            if (block.single() || !block.pages() && BindingRules.isConstantBinding(name)) {
                Addr direct = PointerRules.directAddress(name, Y);
                if (direct != null) return direct;
            }
            PointerRules.stage(ops, range.slot(), name, name.startsWith("z"), A);
        } else {
            RegisterId reg = WideAccess.reg(range.index());
            if (reg == X || reg == Y) ops.add(new MicroOp.Transfer(reg, A));
            else if (reg != A) {
                Addr index = limit(range.index());
                if (index == null) return null;
                ops.add(new MicroOp.Load(A, index));
            }
            IndexedAddressRules.addIndex(ops, byteAddress(name, 0), byteAddress(name, 1), range.slot());
        }
        staged.add(range);
        return new Addr.ZpScratchIndIdx(range.slot(), Y);
    }

    private static boolean transfer(Block block, List<MicroOp> ops, List<Range> staged) {
        if (ZERO.equals(block.count())) return true;
        if (!block.pages() && block.indexed() && indexedTransfer(block, ops)) return true;
        if (block.count() instanceof ValueSlot.Const c && c.value() > 0 && c.value() <= 2 && block.fixedBases()) {
            // At most two direct accesses per range fit in the space of the loop and avoid clobbering Y.
            if (block.src() == null) ops.add(new MicroOp.LoadImm(A, "#0"));
            for (int i = 0; i < c.value(); i++) {
                if (block.src() != null) ops.add(new MicroOp.Load(A, Addr.absOff(block.src().fixedBase(), i)));
                ops.add(new MicroOp.Store(A, Addr.absOff(block.dst().fixedBase(), i)));
            }
            return true;
        }

        // Address setup writes A but never X/Y. Consume an A-based index first and
        // save A only for a second use, including a count that aliases an index.
        RegisterId counter = WideAccess.reg(block.count());
        boolean saveCount = counter == A && !block.fixedBases();
        boolean sourceFirst = block.src() != null && WideAccess.reg(block.src().index()) == A;
        boolean sharedA = sourceFirst && WideAccess.reg(block.dst().index()) == A;
        if (saveCount) ops.add(new MicroOp.Push(A));
        if (sharedA) ops.add(new MicroOp.Push(A));
        Addr src = sourceFirst ? address(block.src(), block, ops, staged) : null;
        if (sharedA) ops.add(new MicroOp.Pull(A));
        Addr dst = address(block.dst(), block, ops, staged);
        if (!sourceFirst && block.src() != null) src = address(block.src(), block, ops, staged);
        if (dst == null || block.src() != null && src == null) return false;
        if (saveCount) ops.add(new MicroOp.Pull(A));

        boolean fill = src == null;
        if (block.single()) {
            ops.add(new MicroOp.LoadImm(Y, "#0"));
            ops.add(fill ? new MicroOp.LoadImm(A, "#0") : new MicroOp.Load(A, src));
            ops.add(new MicroOp.Store(A, dst));
            return true;
        }
        Addr tail = limit(block.count());
        boolean pages = block.pages();
        if (block.count() instanceof ValueSlot.WordValue word) {
            String name = PointerRules.pointerBinding(word);
            if (name == null && !(word.lo() instanceof ValueSlot.Const && word.hi() instanceof ValueSlot.Const)) return false;
            tail = name == null ? limit(word.lo()) : byteAddress(name, 0);
            Addr high = name == null ? limit(word.hi()) : byteAddress(name, 1);
            if (tail == null || high == null) return false;
            // A dynamic count may itself lie in the destination range.
            if (!immediate(tail)) {
                ops.add(new MicroOp.Load(A, tail));
                ops.add(new MicroOp.Push(A));
            }
            ops.add(new MicroOp.LoadImm(Y, "#0"));
            ops.add(new MicroOp.Load(X, high));
            boolean testHigh = !(high instanceof Addr.ImmInt n && n.value() > 0);
            if (testHigh) ops.add(new MicroOp.Branch(BranchCond.EQ, "!tail+"));
            loop(ops, src, dst, null, staged);
            if (testHigh) ops.add(new MicroOp.Label("!tail:"));
            if (ZERO.equals(word.lo())) return true;
            if (!immediate(tail)) {
                ops.add(new MicroOp.Pull(A));
                counter = A;
            }
        }

        // A byte immediate can compare directly against Y, preserving X. After
        // complete pages X is already free and DEX costs a byte less than CPY.
        RegisterId countdown = fill ? Y : X;
        Addr compare = null;
        // Indexed C objects have positive compile-time sizes. Dynamic counts and
        // the low byte of a word count can still be zero.
        boolean testLow = !(tail instanceof Addr.ImmInt) && (pages || !block.indexed() || !immediate(tail));
        if (counter == X || counter == Y || counter == A) {
            if (counter != A) ops.add(new MicroOp.Transfer(counter, A));
            if (counter != countdown) ops.add(new MicroOp.Transfer(A, countdown));
        } else if (tail == null) return false;
        else if (!fill && !pages && immediate(tail)) {
            compare = tail;
            ops.add(new MicroOp.LoadImm(Y, "#0"));
            if (testLow) ops.add(new MicroOp.Cmp(Y, tail));
        } else ops.add(new MicroOp.Load(countdown, tail));

        if (testLow) ops.add(new MicroOp.Branch(BranchCond.EQ, "!e+"));
        if (!fill && !pages && compare == null) ops.add(new MicroOp.LoadImm(Y, "#0"));
        loop(ops, src, dst, compare, List.of());
        if (testLow) ops.add(new MicroOp.Label("!e:"));
        return true;
    }

    private static boolean immediate(Addr address) {
        return address instanceof Addr.ImmStr || address instanceof Addr.ImmInt;
    }

    /** Y indexes every transfer. On zero fills it also counts down the remaining
     * bytes, with DEY setting the loop condition across STA. */
    private static void loop(List<MicroOp> ops, Addr src, Addr dst, Addr limit, List<Range> pages) {
        String label = pages.isEmpty() ? "!" : "!page";
        if (src == null) ops.add(new MicroOp.LoadImm(A, "#0"));
        ops.add(new MicroOp.Label(label + ":"));
        if (src == null) ops.add(new MicroOp.DecReg(Y));
        else ops.add(new MicroOp.Load(A, src));
        ops.add(new MicroOp.Store(A, dst));
        if (src != null) ops.add(new MicroOp.IncReg(Y));
        if (!pages.isEmpty()) {
            ops.add(new MicroOp.Branch(BranchCond.NEQ, label + "-"));
            for (Range page : pages) ops.add(new MicroOp.Inc(new Addr.ZpScratchOff(page.slot(), 1)));
        }
        if (src != null || !pages.isEmpty())
            ops.add(limit == null ? new MicroOp.DecReg(X) : new MicroOp.Cmp(Y, limit));
        ops.add(new MicroOp.Branch(BranchCond.NEQ, label + "-"));
    }
}
