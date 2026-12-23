package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.BranchCond;

/**
 * The semantic value held by a resource (register or memory slot) in a {@link MachineState}.
 *
 * <ul>
 *   <li>{@link Unknown}      - don't-care / wildcard; matches any slot when used as a goal.</li>
 *   <li>{@link Binding}      - slot holds the value of a named fragment binding (e.g. {@code "m1"}, {@code "c1"}).</li>
 *   <li>{@link Result}       - slot holds the result of an ALU operation on two sub-values.</li>
 *   <li>{@link Shifted}      - slot holds the result of N applications of a shift/rotate on an operand.</li>
 *   <li>{@link IndexedLoad}  - slot holds the byte loaded from {@code *(ptr + idx)}.</li>
 *   <li>{@link WordValue}    - slot holds a composed 2-byte value (lo + hi).</li>
 *   <li>{@link CompareResult} - slot holds compare semantics used by conditional goals.</li>
 *   <li>{@link BranchTaken}  - slot models a taken branch goal.</li>
 *   <li>{@link SignExtend}   - slot holds the 0x00/0xff fill derived from a source byte's sign bit.</li>
 *   <li>{@link Const}        - slot holds a known integer constant.</li>
 *   <li>{@link StoredIndexed} - slot records that {@code value} was stored to {@code (ptr),idx}.</li>
 *   <li>{@link CopiedMemory} - slot records that {@code count} bytes were copied between indexed addresses.</li>
 *   <li>{@link FilledMemory} - slot records that {@code count} bytes were zeroed at an indexed address.</li>
 * </ul>
 */
public sealed interface ValueSlot permits ValueSlot.Unknown, ValueSlot.Binding, ValueSlot.Result,
        ValueSlot.Shifted, ValueSlot.ShiftedBy, ValueSlot.IndexedLoad, ValueSlot.WordValue, ValueSlot.CompareResult,
        ValueSlot.SignExtend,
        ValueSlot.BranchTaken, ValueSlot.ByteOf, ValueSlot.Const, ValueSlot.StoredIndexed,
        ValueSlot.CopiedMemory, ValueSlot.FilledMemory, ValueSlot.StackTransfer {

    /** The caller and callee agree on a complete field, its byte order and its stack position. */
    record StackTransfer(StackAccess access, WideOperand offset, StackAccess.Field field) implements ValueSlot {}

    /** Singleton unknown / wildcard slot. */
    Unknown UNKNOWN = new Unknown();

    /**
     * Returns {@code true} if this slot satisfies the given goal slot.
     * An {@link Unknown} goal matches any current slot; all other variants are matched structurally.
     */
    default boolean matches(ValueSlot goal) {
        if (goal instanceof Unknown) return true;
        if (this instanceof Unknown) return false;
        if (this instanceof StackTransfer) return equals(goal);

        if (this instanceof Binding a && goal instanceof Binding b)
            return a.name().equals(b.name());
        if (this instanceof Const a && goal instanceof Const b)
            return a.value() == b.value();

        if (this instanceof Result a && goal instanceof Result b)
            return a.op() == b.op()
                    && (a.left().matches(b.left()) && a.right().matches(b.right())
                    || a.op().isCommutative() && a.left().matches(b.right()) && a.right().matches(b.left()));

        if (this instanceof Shifted a && goal instanceof Shifted b)
            return a.op() == b.op()
                    && a.count() == b.count()
                    && a.operand().matches(b.operand());

        if (this instanceof ShiftedBy a && goal instanceof ShiftedBy b)
            return a.op() == b.op()
                    && a.count().matches(b.count())
                    && a.operand().matches(b.operand());

        if (this instanceof IndexedLoad a && goal instanceof IndexedLoad b)
            return a.ptr().matches(b.ptr())
                    && a.idx().matches(b.idx());

        if (this instanceof WordValue a && goal instanceof WordValue b)
            return a.lo().matches(b.lo())
                    && a.hi().matches(b.hi());

        if (this instanceof CompareResult a && goal instanceof CompareResult b)
            return a.op().equals(b.op())
                    && a.signed() == b.signed()
                    && a.left().matches(b.left())
                    && a.right().matches(b.right());

        if (this instanceof SignExtend a && goal instanceof SignExtend b)
            return a.operand().matches(b.operand());

        if (this instanceof BranchTaken a && goal instanceof BranchTaken b)
            return a.cond() == b.cond();

        if (this instanceof ByteOf a && goal instanceof ByteOf b)
            return a.byteIndex() == b.byteIndex()
                    && a.operand().matches(b.operand());

        if (this instanceof StoredIndexed a && goal instanceof StoredIndexed b)
            return a.ptr().matches(b.ptr())
                    && a.idx().matches(b.idx())
                    && a.value().matches(b.value());

        if (this instanceof CopiedMemory a && goal instanceof CopiedMemory b)
            return a.dstPtr().matches(b.dstPtr())
                    && a.dstIdx().matches(b.dstIdx())
                    && a.srcPtr().matches(b.srcPtr())
                    && a.srcIdx().matches(b.srcIdx())
                    && a.count().matches(b.count());
        if (this instanceof FilledMemory a && goal instanceof FilledMemory b)
            return a.dstPtr().matches(b.dstPtr()) && a.dstIdx().matches(b.dstIdx()) && a.count().matches(b.count());

        return false;
    }

    /** A pre-order traversal with early exit. The caller supplies one context for the entire walk. */
    @FunctionalInterface
    interface Visitor<T> {
        enum Step { DESCEND, SKIP, STOP }

        Step enter(ValueSlot value, T context);

        /** Producers request a shift operand before its count and a copy source before its destination. */
        default boolean inputsFirst() { return false; }

        default boolean walk(ValueSlot value, T context) {
            Step step = enter(value, context);
            if (step != Step.DESCEND) return step == Step.STOP;
            if (value instanceof Result r) return walk(r.left(), context) || walk(r.right(), context);
            if (value instanceof Shifted s) return walk(s.operand(), context);
            if (value instanceof ShiftedBy s)
                return inputsFirst() ? walk(s.operand(), context) || walk(s.count(), context)
                        : walk(s.count(), context) || walk(s.operand(), context);
            if (value instanceof IndexedLoad i) return walk(i.ptr(), context) || walk(i.idx(), context);
            if (value instanceof WordValue w) return walk(w.lo(), context) || walk(w.hi(), context);
            if (value instanceof CompareResult c) return walk(c.left(), context) || walk(c.right(), context);
            if (value instanceof SignExtend s) return walk(s.operand(), context);
            if (value instanceof StackTransfer s) {
                if (s.offset() != null && walk(s.offset().value(), context)) return true;
                if (s.field() instanceof StackAccess.Structure block)
                    return walk(block.size().value(), context) || walk(block.address(), context);
                return walk(((StackAccess.Scalar) s.field()).operand().value(), context);
            }
            if (value instanceof ByteOf b) return walk(b.operand(), context);
            if (value instanceof StoredIndexed s)
                return walk(s.ptr(), context) || walk(s.idx(), context) || walk(s.value(), context);
            if (value instanceof FilledMemory f)
                return walk(f.dstPtr(), context) || walk(f.dstIdx(), context) || walk(f.count(), context);
            if (value instanceof CopiedMemory c) {
                if (inputsFirst())
                    return walk(c.srcPtr(), context) || walk(c.srcIdx(), context)
                            || walk(c.dstPtr(), context) || walk(c.dstIdx(), context) || walk(c.count(), context);
                return walk(c.dstPtr(), context) || walk(c.dstIdx(), context)
                        || walk(c.srcPtr(), context) || walk(c.srcIdx(), context) || walk(c.count(), context);
            }
            return false;
        }
    }

    /** Relevance queries use exact equality, including for unknown slots. */
    static boolean isSubterm(ValueSlot candidate, ValueSlot tree) {
        Visitor<ValueSlot> exact = (value, wanted) -> wanted.equals(value) ? Visitor.Step.STOP : Visitor.Step.DESCEND;
        return exact.walk(tree, candidate);
    }

    static boolean containsShifted(ValueSlot tree) {
        Visitor<Void> shifted = (v, ignored) -> v instanceof Shifted || v instanceof ShiftedBy
                ? Visitor.Step.STOP : Visitor.Step.DESCEND;
        return shifted.walk(tree, null);
    }

    static boolean containsIndexedLoad(ValueSlot tree) {
        Visitor<Void> indexed = (v, ignored) -> v instanceof IndexedLoad ? Visitor.Step.STOP : Visitor.Step.DESCEND;
        return indexed.walk(tree, null);
    }

    /** An extracted binding byte references its precise offset, including offset zero. */
    static void collectBindings(ValueSlot tree, java.util.Set<String> out) {
        Visitor<java.util.Set<String>> bindings = (value, names) -> {
            if (value instanceof ByteOf part && part.operand() instanceof Binding b) {
                names.add(b.name() + "+" + part.byteIndex());
                return Visitor.Step.SKIP;
            }
            if (value instanceof Binding b) names.add(b.name());
            return Visitor.Step.DESCEND;
        };
        bindings.walk(tree, out);
    }

    // ------------------------------------------------------------------
    // Permits
    // ------------------------------------------------------------------

    /** Don't-care slot; when used as goal, matches anything. */
    record Unknown() implements ValueSlot {
        @Override
        public String toString() { return "?"; }
    }

    /**
     * Slot holds the value associated with a named fragment binding (e.g. the value read from
     * memory location {@code m1}, or the constant {@code c1}).
     */
    record Binding(String name) implements ValueSlot {
        public Binding {
            if (name == null || name.isEmpty()) throw new IllegalArgumentException("binding name must not be empty");
        }

        @Override
        public String toString() { return "Binding(" + name + ")"; }
    }

    /**
     * Slot holds the result of an ALU operation applied to two sub-slots.
     * Used to represent the goal value after e.g. {@code ADC} / {@code AND}.
     */
    record Result(AluOp op, ValueSlot left, ValueSlot right) implements ValueSlot {
        @Override
        public String toString() { return "Result(" + op + ", " + left + ", " + right + ")"; }
    }

    /**
     * Slot holds the result of {@code count} applications of a shift/rotate on {@code operand}.
     *
     * <p>Each {@code asl/lsr/rol/ror} edge applied to a register accumulates the count:
     * if the current slot is {@code Shifted(op, k, v)} and the same shift op fires again,
     * the new slot becomes {@code Shifted(op, k+1, v)} rather than nesting a new wrapper.
     * This lets the A* goal-check match {@code Shifted(ROL, 6, v)} after exactly 6 rol edges.
     */
    record Shifted(ShiftOp op, int count, ValueSlot operand) implements ValueSlot {
        @Override
        public String toString() { return "Shifted(" + op + ", " + count + ", " + operand + ")"; }
    }

    /**
     * Slot holds the result of shifting/rotating an operand by a runtime count value.
     *
     * <p>Used for register-counted byte shifts such as {@code vbuaa=vbuaa_rol_vbuyy}, where the
     * shift amount is carried by a structural value slot instead of a compile-time literal.
     */
    record ShiftedBy(ShiftOp op, ValueSlot count, ValueSlot operand) implements ValueSlot {
        @Override
        public String toString() { return "ShiftedBy(" + op + ", " + count + ", " + operand + ")"; }
    }

    /**
     * Slot holds the byte read from the memory address {@code *(ptr + idx)}.
     *
     * <p>Used as a goal value for {@code derefidx} signature nodes so the A* solver can
     * discover the correct load sequence (e.g. {@code lda (zp),y}) automatically.
     */
    record IndexedLoad(ValueSlot ptr, ValueSlot idx) implements ValueSlot {
        @Override
        public String toString() { return "IndexedLoad(" + ptr + ", " + idx + ")"; }
    }

    /**
     * Slot holds a composed 2-byte value.
     */
    record WordValue(ValueSlot lo, ValueSlot hi) implements ValueSlot {
        @Override
        public String toString() { return "WordValue(" + lo + ", " + hi + ")"; }
    }

    /**
     * Slot models compare intent used by conditional-jump goals.
     */
    record CompareResult(String op, ValueSlot left, ValueSlot right, boolean signed) implements ValueSlot {
        @Override
        public String toString() {
            return "CompareResult(" + op + ", " + left + ", " + right + ", signed=" + signed + ")";
        }
    }

    /**
     * Slot holds the sign-extension fill byte (0x00 or 0xff) derived from a source byte value.
     */
    record SignExtend(ValueSlot operand) implements ValueSlot {
        @Override
        public String toString() { return "SignExtend(" + operand + ")"; }
    }

    /**
     * Slot models a control-flow goal where a given branch condition is taken.
     */
    record BranchTaken(BranchCond cond) implements ValueSlot {
        @Override
        public String toString() { return "BranchTaken(" + cond + ")"; }
    }

    /**
     * Slot holds byte {@code byteIndex} (0 = lo, 1 = hi, etc.) of a wider {@code operand} value.
     *
     * <p>Used for byte-extraction operations in type-cast and wide-to-narrow fragment goals,
     * e.g. extracting the low byte of a word: {@code ByteOf(Binding("m1"), 0)}.
     */
    record ByteOf(ValueSlot operand, int byteIndex) implements ValueSlot {
        @Override
        public String toString() { return "ByteOf(" + operand + ", " + byteIndex + ")"; }
    }

    /**
     * Slot holds a known integer constant (e.g. 0, 1, 255).
     *
     * <p>Complements {@link Binding} for literal immediate values that do not
     * correspond to a named fragment binding.
     */
    record Const(int value) implements ValueSlot {
        @Override
        public String toString() { return "Const(" + value + ")"; }
    }

    /**
     * Slot records that {@code value} has been written to the byte addressed by {@code (ptr),idx}.
     */
    record StoredIndexed(ValueSlot ptr, ValueSlot idx, ValueSlot value) implements ValueSlot {
        @Override
        public String toString() { return "StoredIndexed(" + ptr + ", " + idx + ", " + value + ")"; }
    }

    /** A fragment memset always fills the requested byte range with zero. */
    record FilledMemory(ValueSlot dstPtr, ValueSlot dstIdx, ValueSlot count) implements ValueSlot {}

    /**
     * Slot records that {@code count} bytes have been copied from {@code srcPtr+srcIdx} to {@code dstPtr+dstIdx}.
     */
    record CopiedMemory(ValueSlot dstPtr, ValueSlot dstIdx, ValueSlot srcPtr, ValueSlot srcIdx, ValueSlot count) implements ValueSlot {
        @Override
        public String toString() {
            return "CopiedMemory(" + dstPtr + ", " + dstIdx + ", " + srcPtr + ", " + srcIdx + ", " + count + ")";
        }
    }
}
