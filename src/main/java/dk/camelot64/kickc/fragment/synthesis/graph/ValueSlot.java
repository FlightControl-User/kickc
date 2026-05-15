package dk.camelot64.kickc.fragment.synthesis.graph;

/**
 * The semantic value held by a resource (register or memory slot) in a {@link MachineState}.
 *
 * <ul>
 *   <li>{@link Unknown}      – don't-care / wildcard; matches any slot when used as a goal.</li>
 *   <li>{@link Binding}      – slot holds the value of a named fragment binding (e.g. {@code "m1"}, {@code "c1"}).</li>
 *   <li>{@link Result}       – slot holds the result of an ALU operation on two sub-values.</li>
 *   <li>{@link Shifted}      – slot holds the result of N applications of a shift/rotate on an operand.</li>
 *   <li>{@link IndexedLoad}  – slot holds the byte loaded from {@code *(ptr + idx)}.</li>
 *   <li>{@link Const}        – slot holds a known integer constant.</li>
 * </ul>
 */
public sealed interface ValueSlot permits ValueSlot.Unknown, ValueSlot.Binding, ValueSlot.Result,
        ValueSlot.Shifted, ValueSlot.IndexedLoad, ValueSlot.DerefLoad, ValueSlot.ByteOf, ValueSlot.Const {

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

        if (this instanceof DerefLoad a && goal instanceof DerefLoad b)
            return a.ptr().matches(b.ptr());

        if (this instanceof ByteOf a && goal instanceof ByteOf b)
            return a.byteIndex() == b.byteIndex()
                    && a.operand().matches(b.operand());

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
        if (tree instanceof DerefLoad dl)
            return isSubterm(candidate, dl.ptr());
        if (tree instanceof ByteOf bo)
            return isSubterm(candidate, bo.operand());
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
        if (tree instanceof DerefLoad dl) return containsShifted(dl.ptr());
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
        if (tree instanceof DerefLoad dl) return containsIndexedLoad(dl.ptr());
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
        if (tree instanceof DerefLoad dl) { collectBindings(dl.ptr(), out); return; }
        if (tree instanceof ByteOf bo)    { collectBindings(bo.operand(), out); }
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
     * Slot holds the byte at the address stored in {@code ptr} (simple pointer dereference, no index).
     *
     * <p>Distinct from {@link IndexedLoad}: {@code DerefLoad} corresponds to {@code lda (zp),y}
     * with {@code y=0}, i.e. {@code *(zp + 0)} — the ZP location holds a 2-byte pointer and the
     * result is the byte at that pointer address.
     */
    record DerefLoad(ValueSlot ptr) implements ValueSlot {
        @Override
        public String toString() { return "DerefLoad(" + ptr + ")"; }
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
}
