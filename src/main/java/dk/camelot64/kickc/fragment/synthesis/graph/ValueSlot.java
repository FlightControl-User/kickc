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
 * </ul>
 */
public sealed interface ValueSlot permits ValueSlot.Unknown, ValueSlot.Binding, ValueSlot.Result,
        ValueSlot.Shifted, ValueSlot.IndexedLoad, ValueSlot.WordValue, ValueSlot.CompareResult,
        ValueSlot.SignExtend,
        ValueSlot.BranchTaken, ValueSlot.ByteOf, ValueSlot.Const, ValueSlot.StoredIndexed {

    /** Singleton unknown / wildcard slot. */
    Unknown UNKNOWN = new Unknown();

    /**
     * Returns {@code true} if this slot satisfies the given goal slot.
     * An {@link Unknown} goal matches any current slot; all other variants are matched structurally.
     */
    default boolean matches(ValueSlot goal) {
        if (goal instanceof Unknown) return true;
        if (this instanceof Unknown) return false;

        if (this instanceof Binding a && goal instanceof Binding b)
            return a.name().equals(b.name());
        if (this instanceof Const a && goal instanceof Const b)
            return a.value() == b.value();

        if (this instanceof Result a && goal instanceof Result b)
            return a.op() == b.op()
                    && a.left().matches(b.left())
                    && a.right().matches(b.right());

        if (this instanceof Shifted a && goal instanceof Shifted b)
            return a.op() == b.op()
                    && a.count() == b.count()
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

        return false;
    }

    /**
     * Returns {@code true} if {@code candidate} appears anywhere in the tree rooted at {@code tree}.
     *
     * <p>Used by the edge provider's relevance filter so that indexed-load edges are only emitted
     * when the resulting {@link IndexedLoad} value is needed somewhere in the goal state — preventing
     * infinite nesting of load values in the A* state space.
     */
    static boolean isSubterm(ValueSlot candidate, ValueSlot tree) {
        if (candidate.equals(tree)) return true;
        if (tree instanceof Result r)
            return isSubterm(candidate, r.left()) || isSubterm(candidate, r.right());
        if (tree instanceof Shifted s)
            return isSubterm(candidate, s.operand());
        if (tree instanceof IndexedLoad il)
            return isSubterm(candidate, il.ptr()) || isSubterm(candidate, il.idx());
        if (tree instanceof WordValue w)
            return isSubterm(candidate, w.lo()) || isSubterm(candidate, w.hi());
        if (tree instanceof CompareResult c)
            return isSubterm(candidate, c.left()) || isSubterm(candidate, c.right());
        if (tree instanceof SignExtend sx)
            return isSubterm(candidate, sx.operand());
        if (tree instanceof ByteOf bo)
            return isSubterm(candidate, bo.operand());
        if (tree instanceof StoredIndexed si)
            return isSubterm(candidate, si.ptr()) || isSubterm(candidate, si.idx()) || isSubterm(candidate, si.value());
        return false;
    }

    /**
     * Returns {@code true} if the tree contains any {@link Shifted} node at any depth.
     *
     * <p>Used by {@link FragmentEdgeProvider GoalAnalysis} to determine whether shift / rotate
     * edges should be generated at all for a given goal — avoiding unnecessary state-space
     * expansion for goals that never need shifted values.
     */
    static boolean containsShifted(ValueSlot tree) {
        if (tree instanceof Shifted) return true;
        if (tree instanceof Result r)
            return containsShifted(r.left()) || containsShifted(r.right());
        if (tree instanceof IndexedLoad il)
            return containsShifted(il.ptr()) || containsShifted(il.idx());
        if (tree instanceof WordValue w)
            return containsShifted(w.lo()) || containsShifted(w.hi());
        if (tree instanceof CompareResult c)
            return containsShifted(c.left()) || containsShifted(c.right());
        if (tree instanceof SignExtend sx)
            return containsShifted(sx.operand());
        if (tree instanceof StoredIndexed si)
            return containsShifted(si.ptr()) || containsShifted(si.idx()) || containsShifted(si.value());
        if (tree instanceof ByteOf bo)    return containsShifted(bo.operand());
        return false;
    }

    /**
     * Returns {@code true} if the tree contains any {@link IndexedLoad} node at any depth.
     *
     * <p>Used by {@link FragmentEdgeProvider GoalAnalysis} to determine whether indexed-load
     * edges should be generated at all for a given goal — preventing infinite nesting in the
     * A* state space for goals whose value tree contains no {@code IndexedLoad} nodes.
     */
    static boolean containsIndexedLoad(ValueSlot tree) {
        if (tree instanceof IndexedLoad) return true;
        if (tree instanceof Shifted s)   return containsIndexedLoad(s.operand());
        if (tree instanceof Result r)
            return containsIndexedLoad(r.left()) || containsIndexedLoad(r.right());
        if (tree instanceof WordValue w)
            return containsIndexedLoad(w.lo()) || containsIndexedLoad(w.hi());
        if (tree instanceof CompareResult c)
            return containsIndexedLoad(c.left()) || containsIndexedLoad(c.right());
        if (tree instanceof SignExtend sx)
            return containsIndexedLoad(sx.operand());
        if (tree instanceof StoredIndexed si)
            return containsIndexedLoad(si.ptr()) || containsIndexedLoad(si.idx()) || containsIndexedLoad(si.value());
        if (tree instanceof ByteOf bo)   return containsIndexedLoad(bo.operand());
        return false;
    }

    /**
     * Collects all {@link Binding} names referenced anywhere in the tree into {@code out}.
     *
     * <p>Used by {@link FragmentEdgeProvider GoalAnalysis} to build the set of binding names
     * that the goal actually cares about, enabling edge-level filtering for ALU / load / store
     * operations to skip entirely irrelevant bindings.
     */
    static void collectBindings(ValueSlot tree, java.util.Set<String> out) {
        if (tree instanceof Binding b)    { out.add(b.name()); return; }
        if (tree instanceof Result r)     { collectBindings(r.left(), out); collectBindings(r.right(), out); return; }
        if (tree instanceof Shifted s)    { collectBindings(s.operand(), out); return; }
        if (tree instanceof IndexedLoad il) { collectBindings(il.ptr(), out); collectBindings(il.idx(), out); return; }
        if (tree instanceof WordValue w)  { collectBindings(w.lo(), out); collectBindings(w.hi(), out); return; }
        if (tree instanceof CompareResult c) { collectBindings(c.left(), out); collectBindings(c.right(), out); return; }
        if (tree instanceof SignExtend sx) { collectBindings(sx.operand(), out); return; }
        if (tree instanceof StoredIndexed si) { collectBindings(si.ptr(), out); collectBindings(si.idx(), out); collectBindings(si.value(), out); return; }
        if (tree instanceof ByteOf bo) {
            if (bo.operand() instanceof Binding b) {
                out.add(b.name() + "+" + bo.byteIndex());
                return;
            }
            collectBindings(bo.operand(), out);
        }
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
}
