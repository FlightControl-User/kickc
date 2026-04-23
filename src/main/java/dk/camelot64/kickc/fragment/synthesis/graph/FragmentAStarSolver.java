package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Unified A* solver for fragment code generation.
 *
 * <p>Nodes are {@link MachineState} snapshots; edges are {@link FragmentEdge}s produced by a
 * {@link FragmentEdgeProvider}.  The search terminates when a state satisfies the goal
 * ({@link MachineState#satisfies(MachineState)}).
 *
 * <p>Primary cost metric: byte count (minimised first).  Secondary: cycle count.  Tertiary:
 * clobber score (fewer clobbered resources preferred).
 *
 * <p>Closed-set pruning: a state is pruned if a previously reached occurrence had equal or fewer
 * bytes.
 */
public final class FragmentAStarSolver {

    private final FragmentEdgeProvider edgeProvider;
    private final FragmentGraphPolicy  policy;

    public FragmentAStarSolver() {
        this(new FragmentEdgeProvider(), FragmentGraphPolicy.defaultPolicy());
    }

    public FragmentAStarSolver(FragmentEdgeProvider edgeProvider, FragmentGraphPolicy policy) {
        this.edgeProvider = Objects.requireNonNull(edgeProvider);
        this.policy       = Objects.requireNonNull(policy);
    }

    /**
     * Solves the given fragment goal under the default policy.
     *
     * @return the optimal {@link FragmentSolution}, or {@code null} if no solution exists
     */
    public FragmentSolution solve(FragmentGoal goal) {
        return solve(goal, policy);
    }

    /**
     * Solves the given fragment goal under an explicit policy.
     *
     * @return the optimal {@link FragmentSolution}, or {@code null} if no solution exists
     */
    public FragmentSolution solve(FragmentGoal goal, FragmentGraphPolicy effectivePolicy) {
        // Trivial case: start state already satisfies the goal (no-op sequence)
        if (goal.startState().satisfies(goal.goalState())) {
            return FragmentSolution.from(Collections.emptyList());
        }
        return run(goal, effectivePolicy);
    }

    // ------------------------------------------------------------------

    private FragmentSolution run(FragmentGoal goal, FragmentGraphPolicy effectivePolicy) {
        PriorityQueue<Entry> open    = new PriorityQueue<>();
        Map<MachineState, Integer> bestBytes = new HashMap<>();

        open.add(new Entry(goal.startState(), 0, 0.0, CpuClobber.CLOBBER_NONE, null, null));

        while (!open.isEmpty()) {
            Entry current = open.poll();

            // ---- Goal check ----
            if (current.parent != null && current.state.satisfies(goal.goalState())) {
                return reconstruct(current);
            }

            // ---- Closed-set pruning ----
            if (current.parent != null) {
                Integer best = bestBytes.get(current.state);
                if (best != null && current.bytes > best) continue;
            }

            // ---- Expand ----
            List<FragmentEdge> edges = edgeProvider.outgoing(current.state, goal);
            for (FragmentEdge edge : edges) {
                if (!effectivePolicy.allow(edge))  continue;
                if (!edge.canTake(current.state))  continue;

                MachineState next    = edge.apply(current.state);
                int          newBytes = current.bytes + edge.bytes();
                Integer      prev    = bestBytes.get(next);
                if (prev != null && newBytes >= prev) continue;
                bestBytes.put(next, newBytes);

                open.add(new Entry(
                        next,
                        newBytes,
                        current.cycles + edge.cycles(),
                        new CpuClobber(current.clobber, edge.clobber()),
                        current,
                        edge));
            }
        }

        return null; // no solution
    }

    private static FragmentSolution reconstruct(Entry end) {
        Deque<FragmentEdge> stack = new ArrayDeque<>();
        for (Entry c = end; c != null && c.edgeFromParent != null; c = c.parent) {
            stack.push(c.edgeFromParent);
        }
        return FragmentSolution.from(new ArrayList<>(stack));
    }

    // ------------------------------------------------------------------

    private static int clobberScore(CpuClobber c) {
        int n = 0;
        if (c.isRegisterA()) n++;
        if (c.isRegisterX()) n++;
        if (c.isRegisterY()) n++;
        if (c.isRegisterZ()) n++;
        if (c.isFlagC())     n++;
        if (c.isFlagN())     n++;
        if (c.isFlagZ())     n++;
        if (c.isFlagV())     n++;
        return n;
    }

    private static final class Entry implements Comparable<Entry> {
        final MachineState state;
        final int          bytes;
        final double       cycles;
        final CpuClobber   clobber;
        final Entry        parent;
        final FragmentEdge edgeFromParent;

        Entry(MachineState state, int bytes, double cycles, CpuClobber clobber,
              Entry parent, FragmentEdge edgeFromParent) {
            this.state          = state;
            this.bytes          = bytes;
            this.cycles         = cycles;
            this.clobber        = clobber;
            this.parent         = parent;
            this.edgeFromParent = edgeFromParent;
        }

        @Override
        public int compareTo(Entry other) {
            int cmp = Integer.compare(this.bytes,  other.bytes);
            if (cmp != 0) return cmp;
            cmp = Double.compare(this.cycles, other.cycles);
            if (cmp != 0) return cmp;
            return Integer.compare(clobberScore(this.clobber), clobberScore(other.clobber));
        }
    }
}
