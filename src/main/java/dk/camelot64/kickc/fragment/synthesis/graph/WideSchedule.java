package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;

import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;

import static dk.camelot64.kickc.fragment.microop.RegisterId.A;

/** Traversal order and a bit for each store that must wait for a later read. */
record WideSchedule(int size, boolean descending, int deferredMask) {
    @FunctionalInterface
    interface Hazard {
        boolean overwrites(int store, int laterRead);
    }

    /** Test each proposed store independently. A later hazard does not imply
     * that the earlier bytes must also be buffered. */
    static WideSchedule order(int size, boolean descending, Hazard hazard) {
        var order = new WideSchedule(size, descending, 0);
        int mask = 0;
        for (int step = 0; step < size - 1; step++) {
            for (int later = step + 1; later < size; later++) {
                if (hazard.overwrites(order.index(step), order.index(later))) {
                    mask |= 1 << step;
                    break;
                }
            }
        }
        return mask == 0 ? order : new WideSchedule(size, descending, mask);
    }

    static WideSchedule inPlace(int width, boolean stream) {
        return new WideSchedule(width, false, stream ? 0 : (1 << (width - 1)) - 1);
    }

    /** Always offer the dependency-safe order. Optionally keep the next consumer's
     * byte until the final store. Reads and the arithmetic carry chain stay in order. */
    void alternatives(FragmentGoal goal, IntUnaryOperator lane, Consumer<WideSchedule> emit) {
        emit.accept(this);
        var use = goal.consumer();
        if (use == null || saved() != 0 || !goal.goalState().flags().equals(FlagState.EMPTY)) return;
        for (int step = 0; step + 1 < size; step++) {
            if (lane.applyAsInt(index(step)) == use.offset()) {
                emit.accept(new WideSchedule(size, descending, 1 << step));
                return;
            }
        }
    }

    int index(int step) {
        return descending ? size - 1 - step : step;
    }

    int saved() { return Integer.bitCount(deferredMask); }

    boolean deferred(int step) { return (deferredMask & (1 << step)) != 0; }

    void store(WideAccess plan, int step, IntFunction<Addr> dst) {
        if (deferred(step)) plan.defer();
        else plan.ops.add(new MicroOp.Store(A, dst.apply(index(step))));
    }

    void commit(WideAccess plan, IntFunction<Addr> dst) {
        for (int step = size - 1; step >= 0; step--)
            if (deferred(step)) plan.restore(index(step), dst);
    }
}
