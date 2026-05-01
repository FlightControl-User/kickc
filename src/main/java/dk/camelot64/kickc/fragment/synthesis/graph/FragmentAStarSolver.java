package dk.camelot64.kickc.fragment.synthesis.graph;

import java.io.PrintStream;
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
 * FIFO insertion order — preserves the edge-generation order from {@link FragmentEdgeProvider},
 * which lists A-register operations before X/Y and loads before STZ, giving a canonical
 * left-to-right, A-first output when costs are equal.
 *
 * <p>Closed-set pruning: a state is pruned if a previously reached occurrence had equal or
 * fewer bytes.
 *
 * <p><b>Verbose tracing:</b> set {@link #verboseOut} to a {@link PrintStream} (e.g.
 * {@code System.err}) to enable step-by-step A* trace output.  Set to {@code null} to
 * disable (default).  Settable from tests or from the CLI via {@code -vastar}.
 */
public final class FragmentAStarSolver {

    /**
     * When non-null, each A* iteration emits a trace line to this stream.
     * Set to {@code System.err} (or any other stream) to enable verbose output.
     * Thread-safe: volatile, but trace output from concurrent solvers will interleave.
     */
    public static volatile PrintStream verboseOut = null;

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
            PrintStream v = verboseOut;
            if (v != null) v.println("[A*] TRIVIAL – start already satisfies goal: " + goal);
            return FragmentSolution.from(Collections.emptyList());
        }
        return run(goal, effectivePolicy);
    }

    // ------------------------------------------------------------------

    private FragmentSolution run(FragmentGoal goal, FragmentGraphPolicy effectivePolicy) {
        final PrintStream v = verboseOut;   // snapshot once to avoid repeated volatile reads
        PriorityQueue<Entry> open     = new PriorityQueue<>();
        Map<MachineState, Integer> bestBytes = new HashMap<>();
        MachineState goalState = goal.goalState();
        long seq = 0;

        if (v != null) {
            v.println("╔══════════════════════════════════════════════════════════════");
            v.println("║ A* SOLVE  kind=" + goal.kind());
            v.println("║  start : " + goal.startState());
            v.println("║  goal  : " + goalState);
            v.println("║  bind  : " + goal.bindings());
            v.println("╚══════════════════════════════════════════════════════════════");
        }

        // Seed the start state so any cycle back to it is recognised and pruned.
        bestBytes.put(goal.startState(), 0);
        open.add(new Entry(goal.startState(), 0, 0.0, seq++, null, null));

        int expandCount = 0;
        int pruneCount  = 0;
        int edgeCount   = 0;

        while (!open.isEmpty()) {
            Entry current = open.poll();

            // ---- Goal check ----
            if (current.parent != null && current.state.satisfies(goalState)) {
                FragmentSolution sol = reconstruct(current);
                if (v != null) {
                    v.println("  ★ GOAL at " + current.bytes + "B / " + current.cycles + " cy  seq=" + current.seq);
                    v.println("    path: " + sol.sequence().getOps());
                    v.println("  stats: expanded=" + expandCount + "  pruned=" + pruneCount
                            + "  edgesEvaluated=" + edgeCount + "  openRemaining=" + open.size());
                }
                return sol;
            }

            // ---- Closed-set pruning ----
            if (current.parent != null) {
                Integer best = bestBytes.get(current.state);
                if (best != null && current.bytes > best) {
                    pruneCount++;
                    if (v != null) {
                        v.println("  ✗ PRUNE stale  bytes=" + current.bytes + " best=" + best
                                + "  seq=" + current.seq + "  state=" + current.state);
                    }
                    continue;
                }
            }

            expandCount++;
            if (v != null) {
                String edgeLabel = current.edgeFromParent == null ? "<start>"
                        : current.edgeFromParent.opsToString();
                v.println("  ► EXPAND bytes=" + current.bytes + "  seq=" + current.seq + "  via=[" + edgeLabel + "]");
                v.println("          state=" + current.state);
            }

            // ---- Expand ----
            List<FragmentEdge> edges = edgeProvider.outgoing(current.state, goal);
            for (FragmentEdge edge : edges) {
                edgeCount++;
                if (!effectivePolicy.allow(edge)) {
                    if (v != null) v.println("    · policy-block  edge=" + edge.opsToString());
                    continue;
                }
                if (!edge.canTake(current.state)) {
                    if (v != null) v.println("    · precond-fail  edge=" + edge.opsToString());
                    continue;
                }

                MachineState next     = edge.apply(current.state);
                int          newBytes = current.bytes + edge.bytes();
                Integer      prev     = bestBytes.get(next);
                if (prev != null && newBytes >= prev) {
                    if (v != null) {
                        v.println("    · closed-skip  edge=" + edge.opsToString()
                                + "  newBytes=" + newBytes + " >= best=" + prev);
                    }
                    continue;
                }
                bestBytes.put(next, newBytes);

                if (v != null) {
                    v.println("    + ADD  edge=" + edge.opsToString()
                            + "  bytes=" + newBytes + "  next=" + next);
                }

                open.add(new Entry(
                        next,
                        newBytes,
                        current.cycles + edge.cycles(),
                        seq++,
                        current,
                        edge));
            }
        }

        if (v != null) {
            v.println("  ✗ NO SOLUTION  stats: expanded=" + expandCount
                    + "  pruned=" + pruneCount + "  edgesEvaluated=" + edgeCount);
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

    private static final class Entry implements Comparable<Entry> {
        final MachineState state;
        final int          bytes;
        final double       cycles;
        final long         seq;        // insertion order — last tiebreaker for determinism
        final Entry        parent;
        final FragmentEdge edgeFromParent;

        Entry(MachineState state, int bytes, double cycles, long seq,
              Entry parent, FragmentEdge edgeFromParent) {
            this.state          = state;
            this.bytes          = bytes;
            this.cycles         = cycles;
            this.seq            = seq;
            this.parent         = parent;
            this.edgeFromParent = edgeFromParent;
        }

        @Override
        public int compareTo(Entry other) {
            int cmp = Integer.compare(this.bytes, other.bytes);
            if (cmp != 0) return cmp;
            cmp = Double.compare(this.cycles, other.cycles);
            if (cmp != 0) return cmp;
            // FIFO among equal-cost entries: preserves edge-generation order so that
            // A-register ops (added first in outgoing()) beat X/Y/STZ.
            return Long.compare(this.seq, other.seq);
        }
    }
}
