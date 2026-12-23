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

/** Plan address arithmetic before the first byte consumes carry. Loading Y and
 * extending a sign into a dead pointer are safe between bytes since both preserve C. */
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
    private ScratchSlot releasedPointer;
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
        boolean computedIndex = false;
        int indexed = 0;
        WideOperand only = null;
        for (WideOperand src : sources) {
            if (src.value() instanceof ValueSlot.IndexedLoad load && load.idx() instanceof ValueSlot.IndexedLoad)
                computedIndex = true;
            if (needsY(src) || usesInputY(src)) {
                indexed++;
                only = src;
            }
            if (needsY(src) && !usesInputY(src)) shared = false;
        }
        singleY = indexed == 1 ? only : null;
        this.shareInputY = shared;
        // Two indirect addresses (or one address, a saved index and a sign byte)
        // can consume all four scratch bytes. Use A for pointer addition before any load.
        if (ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteCompareBranchSpec
                && sources.length == 2 && canConsumeA(sources[0]) && canConsumeA(sources[1])) {
            boolean both = accumulatorIndex(sources[0]) && accumulatorIndex(sources[1])
                    && !sources[0].value().equals(sources[1].value());
            if (both) ops.add(new MicroOp.Push(A));
            for (WideOperand src : sources) {
                if (!accumulatorIndex(src) || pinned.containsKey(src.value())) continue;
                if (!pinned.isEmpty()) ops.add(new MicroOp.Pull(A));
                var load = (ValueSlot.IndexedLoad) src.value();
                pinSum(src, scratch(2), ((ValueSlot.Binding) load.ptr()).name());
            }
        }
        // A may be overwritten while preparing a pointer. Capture register operands first.
        for (WideOperand src : sources) if (src.register() != null) save(src.register());
        for (WideOperand src : sources) {
            if (!(src.value() instanceof ValueSlot.IndexedLoad load) || pinned.containsKey(src.value())) continue;
            // Preparing a computed index can consume both A and Y before
            // the other operand is addressed. Capture their incoming bytes.
            ValueSlot index = load.idx();
            while (index instanceof ValueSlot.IndexedLoad inner) index = inner.idx();
            if (reg(index) == A) save(A);
            if (computedIndex && indexed > 1 && reg(index) == Y) save(Y);
            if (load.ptr() instanceof ValueSlot.WordValue pair && pair.lo() instanceof ValueSlot.IndexedLoad inner
                    && reg(inner.idx()) == A) save(A);
            // Only reads that still use the original Y after address preparation need a spill.
            if (!shareInputY && usesInputY(src) && src.storage() != Storage.MEMORY_POINTER) save(Y);
        }
    }

    /** Absolute indexed reads still need their input index during the comparison. */
    private static boolean canConsumeA(WideOperand operand) {
        return operand.value() instanceof ValueSlot.IndexedLoad load && load.ptr() instanceof ValueSlot.Binding
                && (load.idx() instanceof ValueSlot.Binding || load.idx() instanceof ValueSlot.Const)
                && (operand.storage() != Storage.ABSOLUTE_INDEXED || reg(load.idx()) != A);
    }

    private static boolean accumulatorIndex(WideOperand operand) {
        return operand.value() instanceof ValueSlot.IndexedLoad load && reg(load.idx()) == A;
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
        if (bytes == 2 && releasedPointer != null) {
            var slot = releasedPointer;
            releasedPointer = null;
            return slot;
        }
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

    record Pair(List<Read> left, List<Read> right, int fillLane, Read sign) {
        Pair(List<Read> left, List<Read> right) { this(left, right, -1, null); }

        Read signByte(boolean signedLeft) {
            if (sign != null) return sign;
            var bytes = signedLeft ? left : right;
            return bytes.get(bytes.size() - 1);
        }

        /** The short operand's pointer dies at the first extension byte. SIGN_FILL
         * preserves the borrow from the preceding byte, as do the load and store. */
        void extend(WideAccess plan, int lane) {
            if (lane != fillLane) return;
            plan.load(sign);
            plan.ops.addAll(ScalarRules.SIGN_FILL);
            plan.ops.add(new MicroOp.Store(A, new Addr.ZpScratch(((Addr.ZpScratchIndIdx) sign.address()).slot())));
        }
    }

    /** Resolve both addresses before a sign read can overwrite the other operand's input Y. */
    Pair pair(WideOperand left, WideOperand right, int width) {
        var lhs = prepare(left);
        var rhs = prepare(right);
        if (lhs == null || rhs == null) return null;
        if (ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteCompareBranchSpec
                && scratchBytes == 4 && left.width() != right.width() && !left.value().equals(right.value())) {
            boolean leftNarrow = left.width() < right.width();
            var narrow = leftNarrow ? left : right;
            var sign = (leftNarrow ? lhs : rhs).apply(narrow.offset() + narrow.width() - 1);
            if (narrow.signed() && sign.address() instanceof Addr.ZpScratchIndIdx ptr) {
                var a = bytes(left, left.width(), lhs);
                var b = bytes(right, right.width(), rhs);
                var promoted = leftNarrow ? a : b;
                var fill = new Read(new Addr.ZpScratch(ptr.slot()));
                while (promoted.size() < width) promoted.add(fill);
                return new Pair(a, b, narrow.width(), sign);
            }
        }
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
        if (index == Z && ctx.available(Z)) save(Z);
        Addr initial = indexOperand(load.idx());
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
        Addr index = directByte(src) ? indexOperand(load.idx()) : scalar(load.idx());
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
        if (load.idx() instanceof ValueSlot.IndexedLoad inner) {
            // A computed byte is consumed by the full address addition before
            // any later byte walk. Its private pointer can then hold the sum.
            Read index = readIndex(inner);
            if (index == null) return null;
            ScratchSlot ptr = index.address() instanceof Addr.ZpScratchIndIdx in ? in.slot() : scratch(2);
            IndexedAddressRules.addIndex(ops, BindingRules.address(name, zp, 0), BindingRules.address(name, zp, 1), ptr);
            return pin(src, ptr);
        }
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
        var result = pinSum(src, ptr, name);
        if (canWalk(src)) {
            var setup = new ArrayList<MicroOp>();
            if (name != null) PointerRules.stage(setup, ptr, name, name.startsWith("z"), A);
            var indirect = new Addr.ZpScratchIndIdx(ptr, Y);
            traversal = new BoundedY(first, ops.size(), indirect, indirect, src.offset() + src.width(), setup);
        }
        return result;
    }

    private IntFunction<Read> pinSum(WideOperand src, ScratchSlot ptr, String name) {
        boolean zp = name != null && name.startsWith("z");
        Addr low = name == null ? new Addr.ZpScratch(ptr) : BindingRules.address(name, zp, 0);
        Addr high = name == null ? new Addr.ZpScratchOff(ptr, 1) : BindingRules.address(name, zp, 1);
        IndexedAddressRules.addIndex(ops, low, high, ptr);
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

    /** A nested byte lookup uses the same typed addressing rules as an ordinary
     * source. Keep its result stable while Y is reused by the other operand. */
    private Addr indexOperand(ValueSlot value) {
        if (!(value instanceof ValueSlot.IndexedLoad inner)) return scalar(value);
        Read read = readIndex(inner);
        if (read == null) return null;
        Addr temp = new Addr.ZpScratch(read.address() instanceof Addr.ZpScratchIndIdx in ? in.slot() : scratch(1));
        ops.add(new MicroOp.Store(A, temp));
        return temp;
    }

    private Read readIndex(ValueSlot.IndexedLoad inner) {
        if (!(inner.ptr() instanceof ValueSlot.Binding base)
                || !ProducerRegistry.WIDE_POINTERS.containsKey(base.name().charAt(0))) return null;
        // Use a private supplier. A cached pointer belonging to another operand
        // must never be recycled as storage for the computed byte.
        var src = new WideOperand(inner, 1, false, 0);
        var previous = pinned.remove(inner);
        var reads = bytes(src, 1);
        pinned.remove(inner);
        if (previous != null) pinned.put(inner, previous);
        if (reads == null) return null;
        Read read = reads.get(0);
        load(read);
        return read;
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
        if (spec.count() instanceof ValueSlot.IndexedLoad load) {
            // Read the table before the copy can overwrite the index or count.
            // LDX abs,Y and LDY abs,X leave the index in its original register.
            if (!ctx.available(X) || !ctx.available(Y)) return null;
            var count = new WideOperand(load, 1, false, 0);
            if (reg(load.idx()) == A) save(A);
            if (spec.source().value() instanceof ValueSlot.IndexedLoad source) {
                if (!(source.ptr() instanceof ValueSlot.Binding) || source.idx() instanceof ValueSlot.IndexedLoad
                        || load.idx() instanceof ValueSlot.IndexedLoad) return null;
                // The count lookup may change Y. The constructor already captured
                // an incoming A index, and the lookup itself leaves X untouched.
                if (reg(source.idx()) == Y) save(Y);
                var read = readIndex(load);
                if (read == null) return null;
                // This private pointer dies when the count reaches A. Its two
                // scratch bytes can now hold the source address during the copy.
                if (read.address() instanceof Addr.ZpScratchIndIdx ptr) releasedPointer = ptr.slot();
                if (reg(source.idx()) == X) {
                    ops.add(new MicroOp.Push(A));
                    // Absolute stores still use X after the loop. Indirect stores
                    // use the staged pointer and no longer need the original X.
                    return new Counter(spec.dst().storage() == Storage.ABSOLUTE_INDEXED ? Y : X, true);
                }
                ops.add(new MicroOp.Transfer(A, X));
                return new Counter(X, false);
            }
            if (count.storage() != Storage.ABSOLUTE_INDEXED) {
                if (readIndex(load) == null) return null;
                ops.add(new MicroOp.Transfer(A, X));
                return new Counter(X, false);
            }
            var table = absolute(count);
            if (table == null) return null;
            RegisterId counter = reg(load.idx()) == X ? Y : X;
            ops.add(new MicroOp.Load(counter, address(table.apply(0))));
            return new Counter(counter, false);
        }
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

    private void restoreCounter(Counter counter) {
        if (counter.stacked()) {
            ops.add(new MicroOp.Pull(A));
            ops.add(new MicroOp.Transfer(A, counter.register()));
        }
    }

    void counted(Counter counter, List<MicroOp> step) {
        restoreCounter(counter);
        ShiftRules.counted(ops, counter.register(), step);
        if (counter.register() == Y) currentY = null;
    }

    /** After staging an in-place address the saved indices are dead. For an
     * absolute address the first read loads Y before reusing its saved byte,
     * and the counter occupies the other register through the last store. */
    List<Addr> shiftWork(int width) {
        var work = new ArrayList<>(saved.values());
        if (releasedPointer != null) {
            work.add(new Addr.ZpScratch(releasedPointer));
            work.add(new Addr.ZpScratchOff(releasedPointer, 1));
            releasedPointer = null;
        }
        while (work.size() < width && scratchBytes < 4) work.add(new Addr.ZpScratch(scratch(1)));
        return work;
    }

    /** A live indirect pointer leaves two work bytes. Keep the low byte in A
     * and the high byte in Y during the loop. Switching A and Y via the stack
     * preserves carry. Each indexed byte is read and written exactly once. */
    boolean shiftIndirectDword(Counter counter, ShiftOp shift, List<Read> target, List<Addr> work) {
        if (target.size() != 4 || work.size() != 2 || counter.register() != X
                || !(target.get(0).address() instanceof Addr.ZpScratchIndIdx)) return false;
        restoreCounter(counter);
        load(target.get(0));
        ops.add(new MicroOp.Push(A));
        for (int i = 0; i < 2; i++) {
            load(target.get(i + 1));
            ops.add(new MicroOp.Store(A, work.get(i)));
        }
        load(target.get(3));
        ops.add(new MicroOp.Transfer(A, Y));
        ops.add(new MicroOp.Pull(A));
        currentY = null;

        var step = new ArrayList<MicroOp>();
        var def = ProducerRegistry.SHIFTS.get(shift);
        for (int n = 0; n < 4; n++) {
            int i = def.stride() > 0 ? n : 3 - n;
            if (i == 3) {
                step.add(new MicroOp.Push(A));
                step.add(new MicroOp.Transfer(Y, A));
            }
            Addr lane = i == 0 || i == 3 ? Addr.acc() : work.get(i - 1);
            if (n == 0) def.start(step, lane);
            else step.add(def.following().apply(lane));
            if (i == 3) {
                step.add(new MicroOp.Transfer(A, Y));
                step.add(new MicroOp.Pull(A));
            }
        }
        ShiftRules.counted(ops, X, step);
        // The exhausted counter can now hold the high byte while Y addresses the stores.
        ops.add(new MicroOp.Push(A));
        ops.add(new MicroOp.Transfer(Y, A));
        ops.add(new MicroOp.Transfer(A, X));
        ops.add(new MicroOp.Pull(A));
        ops.add(new MicroOp.Store(A, address(target.get(0))));
        for (int i = 0; i < 2; i++) {
            ops.add(new MicroOp.Load(A, work.get(i)));
            ops.add(new MicroOp.Store(A, address(target.get(i + 1))));
        }
        ops.add(new MicroOp.Transfer(X, A));
        ops.add(new MicroOp.Store(A, address(target.get(3))));
        return true;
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
