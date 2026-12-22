package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.synthesis.graph.WideOperand.Storage;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;

/** Plan all address arithmetic and sign fills before the first byte consumes carry.
 * Between bytes the only permitted address setup is a load of Y, which preserves A and C. */
final class WideAccess {
    record Read(Addr address, Addr y) {
        Read(Addr address) { this(address, null); }
    }

    @FunctionalInterface
    interface Rule {
        IntFunction<Read> prepare(WideAccess plan, WideOperand source);
    }

    record Mode(Rule read, Rule repeatedStore) {
        static Mode readOnly(Rule read) { return new Mode(read, null); }
        static Mode shared(Rule access) { return new Mode(access, access); }
        Rule writer(int writes) { return writes == 1 && repeatedStore != null ? read : repeatedStore; }
    }

    FragmentAddresses addresses() { return ctx.goal().addresses(); }

    private static final ValueSlot.Const ZERO = new ValueSlot.Const(0);
    private final ProducerRegistry.Context ctx;
    final List<MicroOp> ops = new ArrayList<>();
    private final Map<RegisterId, Addr> saved = new EnumMap<>(RegisterId.class);
    // A one-byte INC/DEC can replace LDY only at positions where the plan knows
    // both adjacent indices. Never infer this across loop or pointer boundaries.
    private final Map<Integer, MicroOp> indexSteps = new LinkedHashMap<>();
    private Addr currentY;
    private ValueSlot indexInX;
    private final boolean shareInputY;
    private final WideOperand singleY;
    private BoundedY traversal;
    private int scratchBytes;
    // A prepared pointer denotes an address, independent of signedness or projection.
    private final Map<ValueSlot, IntFunction<Read>> pinned = new LinkedHashMap<>();
    private int firstSave = -1;
    private int lastRestore = -1;
    private int lastStore;

    WideAccess(ProducerRegistry.Context ctx, WideOperand... sources) {
        this.ctx = ctx;
        // An unmodified Y can index any number of staged base pointers. If
        // another operand needs a different Y, fold it into memory pointers
        // instead of spending a fifth scratch byte on a saved index.
        boolean shared = true;
        int indexed = 0;
        WideOperand only = null;
        for (WideOperand src : sources) {
            if (needsY(src) || usesInputY(src)) {
                indexed++;
                only = src;
            }
            if (needsY(src) && !usesInputY(src)) shared = false;
        }
        singleY = indexed == 1 ? only : null;
        this.shareInputY = shared;
        // A may be overwritten while preparing a pointer. Capture register operands first.
        for (WideOperand src : sources) if (src.register() != null) save(src.register());
        for (WideOperand src : sources) {
            if (!(src.value() instanceof ValueSlot.IndexedLoad load)) continue;
            if (reg(load.idx()) == A) save(A);
            if (load.ptr() instanceof ValueSlot.WordValue pair && pair.lo() instanceof ValueSlot.IndexedLoad inner
                    && reg(inner.idx()) == A) save(A);
            // Only reads that still use the original Y after address preparation need a spill.
            if (!shareInputY && usesInputY(src) && src.storage() != Storage.MEMORY_POINTER) save(Y);
        }
    }

    private static boolean usesInputY(WideOperand src) {
        return src.value() instanceof ValueSlot.IndexedLoad load && reg(load.idx()) == Y
                && (src.storage() == Storage.ABSOLUTE_INDEXED || directByte(src) &&
                    (src.storage() == Storage.ZP_POINTER || src.storage() == Storage.MEMORY_POINTER));
    }

    /** An unmodified index addresses only the first byte. Later projections need
     * full pointer addition even if the projected value itself fits in a byte. */
    private static boolean directByte(WideOperand src) {
        return src.width() == 1 && src.offset() == 0;
    }

    boolean fitsScratch() {
        return scratchBytes <= 4;
    }

    boolean legal() {
        if (!fitsScratch()) return false;
        for (MicroOp op : ops) if (op.info(ctx.cpu()) == null) return false;
        return true;
    }

    ScratchSlot scratch(int bytes) {
        scratchBytes += bytes;
        return ctx.temporary(bytes);
    }

    private void save(RegisterId register) {
        if (saved.containsKey(register)) return;
        Addr slot = new Addr.ZpScratch(scratch(1));
        ops.add(new MicroOp.Store(register, slot));
        saved.put(register, slot);
    }

    static RegisterId reg(ValueSlot value) {
        return value instanceof ValueSlot.Binding b ? ProducerRegistry.INPUT_REGISTERS.get(b.name()) : null;
    }

    static boolean needsY(WideOperand src) {
        if (!(src.value() instanceof ValueSlot.IndexedLoad read)) return false;
        return src.storage() != Storage.ABSOLUTE_INDEXED || !(read.idx() instanceof ValueSlot.Const || reg(read.idx()) == X || reg(read.idx()) == Y);
    }

    /** Prepare the destination first. Read-modify-write expressions then share its address. */
    List<Read> destination(WideOperand dst) {
        return destination(dst, dst.width());
    }

    List<Read> destination(WideOperand dst, int writes) {
        Rule rule = ProducerRegistry.WIDE_ACCESS.get(dst.storage()).writer(writes);
        if (rule == null) return null;
        var stores = rule.prepare(this, dst);
        return stores == null ? null : bytes(dst, dst.width(), stores);
    }

    IntFunction<Read> prepare(WideOperand src) {
        var existing = pinned.get(src.value());
        if (existing != null) return existing;
        return ProducerRegistry.WIDE_ACCESS.get(src.storage()).read().prepare(this, src);
    }

    record Pair(List<Read> left, List<Read> right) {}

    /** Resolve both addresses before a sign read can overwrite the other operand's input Y. */
    Pair pair(WideOperand left, WideOperand right, int width) {
        var lhs = prepare(left);
        var rhs = prepare(right);
        if (lhs == null || rhs == null) return null;
        return new Pair(bytes(left, width, lhs), bytes(right, width, rhs));
    }

    List<Read> bytes(WideOperand src, int width) {
        var supplier = prepare(src);
        return supplier == null ? null : bytes(src, width, supplier);
    }

    /** A single sign byte serves every high position, even across a carry chain. */
    List<Read> bytes(WideOperand src, int width, IntFunction<Read> supplier) {
        List<Read> bytes = new ArrayList<>(width);
        for (int i = 0; i < src.width(); i++) bytes.add(supplier.apply(src.offset() + i));
        if (src.width() < width) {
            Read fill = new Read(Addr.imm("#0"));
            if (src.signed()) {
                load(bytes.get(src.width() - 1));
                ops.addAll(ScalarRules.SIGN_FILL);
                fill = new Read(new Addr.ZpScratch(scratch(1)));
                ops.add(new MicroOp.Store(A, fill.address()));
            }
            while (bytes.size() < width) bytes.add(fill);
        }
        return bytes;
    }

    IntFunction<Read> immediate(WideOperand src) {
        String name = src.binding();
        return i -> new Read(Addr.imm(name.startsWith("c") ? BindingRules.formatImmediateOffset(name, i)
                : "#" + ((Long.parseLong(name) >>> (8 * i)) & 255)));
    }

    IntFunction<Read> memory(WideOperand src) {
        return i -> new Read(BindingRules.address(src.binding(), src.zp(), i));
    }

    IntFunction<Read> register(WideOperand src) {
        return ctx.available(src.register()) ? i -> new Read(saved.get(src.register())) : null;
    }

    /** Capture one byte index before the carry chain. Other operands can still
     * use Y for independent direct or indirect addresses. */
    void preloadIndex(ValueSlot.Binding index) {
        ops.add(new MicroOp.Load(X, BindingRules.direct(index.name())));
        indexInX = index;
    }

    IntFunction<Read> absolute(WideOperand src) {
        var load = (ValueSlot.IndexedLoad) src.value();
        String name = ((ValueSlot.Binding) load.ptr()).name();
        if (load.idx() instanceof ValueSlot.Const c)
            return i -> new Read(Addr.absOff(name, c.value() + i));
        RegisterId index = reg(load.idx());
        if (index == X || load.idx().equals(indexInX))
            return i -> new Read(IndexedAddressRules.absoluteOffset(name, X, i));
        Addr initial = index == Y ? saved.get(Y) : scalar(load.idx());
        if (load.idx() instanceof ValueSlot.IndexedLoad inner) {
            // A computed byte index is materialized before the carry chain. Keep the
            // original Y available for the other operand's address preparation.
            if (!(inner.ptr() instanceof ValueSlot.Binding base) || !base.name().startsWith("c")
                    || reg(inner.idx()) != X && reg(inner.idx()) != Y) return null;
            ops.add(new MicroOp.Load(A, IndexedAddressRules.absoluteOffset(base.name(), reg(inner.idx()), 0)));
            Addr temp = new Addr.ZpScratch(scratch(1));
            ops.add(new MicroOp.Store(A, temp));
            return i -> new Read(IndexedAddressRules.absoluteOffset(name, Y, i), temp);
        }
        if (initial == null && index != Y) return null;
        return i -> new Read(IndexedAddressRules.absoluteOffset(name, Y, i), initial);
    }

    IntFunction<Read> zeroPage(WideOperand src) {
        var load = (ValueSlot.IndexedLoad) src.value();
        String name = ((ValueSlot.Binding) load.ptr()).name();
        // Y is eight bits. Retain the full addition if a projection could cross $ff.
        if (load.idx() instanceof ValueSlot.Const c && addresses().indexFits(c, src.offset() + src.width()))
            return i -> new Read(new Addr.ZpIndY(name), Addr.imm(c.value() + i));
        if (directByte(src) && reg(load.idx()) == Y)
            return i -> new Read(new Addr.ZpIndY(name), saved.get(Y));
        if (directByte(src) && reg(load.idx()) == Z && ctx.available(Z))
            return i -> new Read(new Addr.ZpIndIdx(name, Z));
        Addr index = scalar(load.idx());
        if (directByte(src) && index != null && !(load.idx() instanceof ValueSlot.Const))
            return i -> new Read(new Addr.ZpIndY(name), index);
        // Retain the fully staged plan. A second schedule can substitute the
        // original slot only if no other operand needs Y during the walk.
        int first = ops.size();
        var staged = pointer(src);
        if (staged != null && canWalk(src) && addresses().canStepY(name, load.idx(), src.offset() + src.width()))
            traversal = new BoundedY(first, ops.size(), staged.apply(0).address(), new Addr.ZpIndY(name),
                    src.offset() + src.width(), List.of());
        return staged;
    }

    private boolean canWalk(WideOperand src) {
        return src.equals(singleY) && !saved.containsKey(Y)
                && ctx.goal().goalState().flags().equals(FlagState.EMPTY)
                && src.value() instanceof ValueSlot.IndexedLoad load && load.idx() instanceof ValueSlot.Binding
                && addresses().indexFits(load.idx(), src.offset() + src.width());
    }

    IntFunction<Read> pointer(WideOperand src) {
        var load = (ValueSlot.IndexedLoad) src.value();
        String name = ((ValueSlot.Binding) load.ptr()).name();
        boolean zp = name.startsWith("z");
        ScratchSlot ptr = scratch(2);
        // For one byte the processor adds Y to the full staged pointer, including
        // a carry across the page boundary. Subsequent offsets still need pinning.
        if (shareInputY && !zp && usesInputY(src)) {
            PointerRules.stage(ops, ptr, name, false, A);
            return pin(src, i -> new Read(new Addr.ZpScratchIndIdx(ptr, Y), saved.get(Y)));
        }
        // Keep a fixed displacement in Y if every possible projection fits.
        // The supplier can be reused by views of up to four bytes.
        if (load.idx() instanceof ValueSlot.Const fixed && fixed.value() >= 0 && fixed.value() <= 252) {
            PointerRules.stage(ops, ptr, name, zp, A);
            var addr = new Addr.ZpScratchIndIdx(ptr, Y);
            return pin(src, i -> new Read(addr, Addr.imm(fixed.value() + i)));
        }
        return indexedPointer(src, load.idx(), ptr, name);
    }

    IntFunction<Read> nested(WideOperand src) {
        var load = (ValueSlot.IndexedLoad) src.value();
        if (!(load.ptr() instanceof ValueSlot.WordValue pair) || !(pair.lo() instanceof ValueSlot.IndexedLoad low))
            return null;
        // Resolve the inner address with the same table. Both bytes must be read before
        // replacing the temporary pointer used by the inner access.
        // The inner read can change Y. A balanced save lets two nested operands
        // share the four reserved zero-page bytes, one pointer per operand.
        var inner = new WideOperand(low, 2, false, 0);
        boolean preserveY = needsY(inner);
        if (preserveY) {
            ops.add(new MicroOp.Transfer(Y, A));
            ops.add(new MicroOp.Push(A));
        }
        // A private inner temporary can be recycled. A shared pointer must stay intact.
        boolean shared = pinned.containsKey(low);
        List<Read> word = bytes(inner, 2);
        if (word == null) return null;
        if (!shared) pinned.remove(low);
        ScratchSlot ptr = !shared && word.get(0).address() instanceof Addr.ZpScratchIndIdx in
                ? in.slot() : scratch(2);
        Addr lo = new Addr.ZpScratch(ptr), hi = new Addr.ZpScratchOff(ptr, 1);
        load(word.get(0));
        // Only a recycled pointer must stay intact until the second load.
        boolean recycle = word.get(0).address() instanceof Addr.ZpScratchIndIdx in && in.slot().equals(ptr);
        if (recycle) ops.add(new MicroOp.Push(A));
        else ops.add(new MicroOp.Store(A, lo));
        load(word.get(1));
        ops.add(new MicroOp.Store(A, hi));
        if (recycle) {
            ops.add(new MicroOp.Pull(A));
            ops.add(new MicroOp.Store(A, lo));
        }
        if (preserveY) {
            ops.add(new MicroOp.Pull(A));
            ops.add(new MicroOp.Transfer(A, Y));
            currentY = null;
        }
        return ZERO.equals(load.idx()) ? pin(src, ptr) : indexedPointer(src, load.idx(), ptr, null);
    }

    /** A nested pointer is already in scratch. Otherwise copy the base once
     * so even a store that overwrites its own pointer can safely advance Y. */
    private IntFunction<Read> indexedPointer(WideOperand src, ValueSlot index, ScratchSlot ptr, String name) {
        int first = ops.size();
        if (!indexToA(index)) return null;
        boolean zp = name != null && name.startsWith("z");
        Addr low = name == null ? new Addr.ZpScratch(ptr) : BindingRules.address(name, zp, 0);
        Addr high = name == null ? new Addr.ZpScratchOff(ptr, 1) : BindingRules.address(name, zp, 1);
        IndexedAddressRules.addIndex(ops, low, high, ptr);
        if (canWalk(src)) {
            var setup = new ArrayList<MicroOp>();
            if (name != null) PointerRules.stage(setup, ptr, name, zp, A);
            var indirect = new Addr.ZpScratchIndIdx(ptr, Y);
            traversal = new BoundedY(first, ops.size(), indirect, indirect, src.offset() + src.width(), setup);
        }
        return pin(src, ptr);
    }

    private IntFunction<Read> pin(WideOperand src, ScratchSlot ptr) {
        Addr addr = new Addr.ZpScratchIndIdx(ptr, Y);
        return pin(src, i -> new Read(addr, Addr.imm(i)));
    }

    private IntFunction<Read> pin(WideOperand src, IntFunction<Read> supplier) {
        pinned.put(src.value(), supplier);
        return supplier;
    }

    Addr scalar(ValueSlot value) {
        if (value instanceof ValueSlot.Const c) return Addr.imm(c.value());
        if (!(value instanceof ValueSlot.Binding b)) return null;
        return reg(value) == null ? BindingRules.direct(b.name()) : saved.get(reg(value));
    }

    private boolean indexToA(ValueSlot index) {
        RegisterId reg = reg(index);
        Addr operand = scalar(index);
        if (reg != null && !ctx.available(reg)) return false;
        if (operand != null) ops.add(new MicroOp.Load(A, operand));
        else if (reg != null && reg != A) ops.add(new MicroOp.Transfer(reg, A));
        else return false;
        return true;
    }

    /** Capture counts that will be overwritten while copying. Keep the final destination
     * index intact until an indirect read-modify-write has stored every result byte. */
    record Counter(RegisterId register, boolean stacked) {}

    Counter counter(FragmentGoal.MultiByteShiftSpec spec) {
        RegisterId input = reg(spec.count());
        if (input != null && !ctx.available(input)) return null;
        RegisterId live = null;
        if (spec.dst().value() instanceof ValueSlot.IndexedLoad load && spec.dst().storage() == Storage.ABSOLUTE_INDEXED)
            live = reg(load.idx());
        if (input != live && (input == X || input == Y && !needsY(spec.source())))
            return new Counter(input, false);

        // A direct copy only uses A. Capture the count before a possible alias
        // with the destination, keeping X live across the copy.
        if (!spec.source().indexed() && !spec.dst().indexed() && ctx.available(X)
                && (input == null || input == A)) {
            if (input == A) ops.add(new MicroOp.Transfer(A, X));
            else {
                Addr count = scalar(spec.count());
                if (count == null) return null;
                ops.add(new MicroOp.Load(X, count));
            }
            return new Counter(X, false);
        }
        if (input == null) {
            Addr count = scalar(spec.count());
            if (count == null) return null;
            ops.add(new MicroOp.Load(A, count));
        } else if (input != A) ops.add(new MicroOp.Transfer(input, A));
        ops.add(new MicroOp.Push(A));
        return new Counter(live == X ? Y : X, true);
    }

    void counted(Counter counter, List<MicroOp> step) {
        if (counter.stacked()) {
            ops.add(new MicroOp.Pull(A));
            ops.add(new MicroOp.Transfer(A, counter.register()));
        }
        ShiftRules.counted(ops, counter.register(), step);
        if (counter.register() == Y) currentY = null;
    }

    Addr address(Read read) {
        if (read.y() != null && !read.y().equals(currentY)) {
            if (currentY instanceof Addr.ImmInt current && read.y() instanceof Addr.ImmInt next) {
                int delta = next.value() - current.value();
                if (Math.abs(delta) == 1)
                    indexSteps.put(ops.size(), delta > 0 ? new MicroOp.IncReg(Y) : new MicroOp.DecReg(Y));
            }
            ops.add(new MicroOp.Load(Y, read.y()));
            currentY = read.y();
        }
        return read.address();
    }

    /** Only marked result bytes can move off the stack. Nested pointer saves are independent. */
    void defer() {
        if (firstSave < 0) firstSave = ops.size();
        ops.add(new MicroOp.Push(A));
    }

    void restore(int index, IntFunction<Addr> dst) {
        lastRestore = ops.size();
        ops.add(new MicroOp.Pull(A));
        Addr address = dst.apply(index);
        lastStore = ops.size();
        ops.add(new MicroOp.Store(A, address));
    }

    /** A locally computed index or shift count may be live across the copy
     * even if its register was free on entry. Only reuse a register untouched
     * through the final deferred store, including all address preparation. */
    private boolean canHold(RegisterId register) {
        if (firstSave < 0 || !ctx.available(register)
                || !(ctx.goal().startState().get(FragmentTransitions.node(register)) instanceof ValueSlot.Unknown))
            return false;
        for (int i = 0; i < lastStore; i++) {
            var info = ops.get(i).info(ctx.cpu());
            if (info == null || (register == X ? info.clobber().isRegisterX() : info.clobber().isRegisterY()))
                return false;
        }
        return true;
    }

    record Schedule(boolean stepY, RegisterId hold, boolean bounded) {
        Schedule(boolean stepY, RegisterId hold) { this(stepY, hold, false); }

        static Schedule boundedY(RegisterId hold) { return new Schedule(false, hold, true); }

        List<MicroOp> apply(WideAccess plan) {
            if (bounded && plan.traversal == null) return null;
            if (stepY && plan.indexSteps.isEmpty()) return null;
            if (!bounded && hold == null && !stepY && plan.saved.isEmpty()) return plan.ops;
            if (hold != null && !plan.canHold(hold)) return null;
            List<MicroOp> candidate = new ArrayList<>(plan.ops);
            if (stepY) plan.indexSteps.forEach(candidate::set);
            if (hold != null) plan.holdResult(candidate, hold);
            if (bounded) {
                candidate = plan.traversal.apply(candidate, plan.addresses());
                if (candidate == null) return null;
            }
            if (plan.ctx.goal().kind() != FragmentGoal.Kind.MULTI_BYTE_COMPARE_BRANCH)
                plan.forwardInputs(candidate);
            return candidate;
        }
    }

    /** A saved register with one use during the initial loads can feed that
     * load directly. Stop at operations which can consume flags or change control flow. */
    private void forwardInputs(List<MicroOp> candidate) {
        for (var input : saved.entrySet()) {
            RegisterId reg = input.getKey();
            Addr slot = input.getValue();
            int store = -1, use = -1;
            for (int i = 0; i < candidate.size(); i++) {
                MicroOp op = candidate.get(i);
                if (slot.equals(op.addr())) {
                    if (op instanceof MicroOp.Store save && save.reg() == reg) store = i;
                    else if (use < 0 && op instanceof MicroOp.Load) use = i;
                    else { use = -1; break; }
                } else if (use < 0 && !(op instanceof MicroOp.Store)
                        && !(op instanceof MicroOp.Load load && load.reg() != reg)) break;
            }
            if (store < 0 || use <= store) continue;
            RegisterId target = ((MicroOp.Load) candidate.get(use)).reg();
            if (target == reg) candidate.remove(use);
            else {
                var transfer = new MicroOp.Transfer(reg, target);
                if (transfer.info(ctx.cpu()) == null) continue;
                candidate.set(use, transfer);
            }
            candidate.remove(store);
        }
    }

    /** Fuse a transfer into the adjacent memory operation when the CPU supports it. */
    private void holdResult(List<MicroOp> candidate, RegisterId hold) {
        var store = (MicroOp.Store) candidate.get(lastStore);
        var direct = new MicroOp.Store(hold, store.addr());
        if (direct.info(ctx.cpu()) != null) {
            candidate.set(lastStore, direct);
            candidate.remove(lastRestore);
        } else candidate.set(lastRestore, new MicroOp.Transfer(hold, A));
        if (candidate.get(firstSave - 1) instanceof MicroOp.Load load && load.reg() == A) {
            var fetch = new MicroOp.Load(hold, load.addr());
            if (fetch.info(ctx.cpu()) != null) {
                candidate.set(firstSave - 1, fetch);
                candidate.remove(firstSave);
                return;
            }
        }
        candidate.set(firstSave, new MicroOp.Transfer(A, hold));
    }

    void load(Read read) {
        Addr addr = address(read);
        ops.add(addr instanceof Addr.ImmStr imm ? new MicroOp.LoadImm(A, imm.value()) : new MicroOp.Load(A, addr));
    }
}
