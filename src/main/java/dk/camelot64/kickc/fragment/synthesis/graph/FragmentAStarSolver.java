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

    /** Hard per-solve time budget in milliseconds. */
    public static volatile long maxSolveMillis = 300L;

    /** Emit a progress line every N expanded states when verbose tracing is enabled. */
    public static volatile int progressExpandInterval = 200;

    /**
     * When non-null, each A* iteration emits a trace line to this stream.
     * Set to {@code System.err} (or any other stream) to enable verbose output.
     * Thread-safe: volatile, but trace output from concurrent solvers will interleave.
     */
    public static volatile PrintStream verboseOut = null;

    private static final ThreadLocal<SolveStats> LAST_STATS = new ThreadLocal<>();
    private static final ThreadLocal<Integer> THREAD_TIMEOUT_COUNT = ThreadLocal.withInitial(() -> 0);

    /** Immutable diagnostics from the most recent solve() call on the current thread. */
    public record SolveStats(
            FragmentGoal.Kind kind,
            long durationMillis,
            boolean timedOut,
            int expanded,
            int pruned,
            int edgesEvaluated,
            int openRemaining,
            int knownBestStates) {
    }

    public static SolveStats lastStats() {
        return LAST_STATS.get();
    }

    /** Reset thread-local solver diagnostics before a higher-level generation pass. */
    public static void resetThreadDiagnostics() {
        LAST_STATS.remove();
        THREAD_TIMEOUT_COUNT.set(0);
    }

    /** Number of capped solves on the current thread since last reset. */
    public static int threadTimeoutCount() {
        return THREAD_TIMEOUT_COUNT.get();
    }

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
        long started = System.nanoTime();
        if (goal.startState().satisfies(goal.goalState())) {
            PrintStream v = verboseOut;
            if (v != null) v.println("[A*] TRIVIAL – start already satisfies goal: " + goal);
            LAST_STATS.set(new SolveStats(goal.kind(), elapsedMillis(started), false, 0, 0, 0, 0, 1));
            return FragmentSolution.from(Collections.emptyList());
        }
        return run(goal, effectivePolicy, started);
    }

    // ------------------------------------------------------------------

    private FragmentSolution run(FragmentGoal goal, FragmentGraphPolicy effectivePolicy, long startedNanos) {
        final PrintStream v = verboseOut;   // snapshot once to avoid repeated volatile reads
        PriorityQueue<Entry> open     = new PriorityQueue<>();
        Map<MachineState, Cost> bestCosts = new HashMap<>();
        MachineState goalState = goal.goalState();
        long deadlineNanos = startedNanos + maxSolveMillis * 1_000_000L;
        long lastProgressNanos = startedNanos;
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
        bestCosts.put(goal.startState(), new Cost(0, 0.0));
        open.add(new Entry(goal.startState(), 0, 0.0, goal.startState().goalProgress(goalState), seq++, null, null));

        int expandCount = 0;
        int pruneCount  = 0;
        int edgeCount   = 0;

        while (!open.isEmpty()) {
            long now = System.nanoTime();
            if (now > deadlineNanos) {
                long duration = elapsedMillis(startedNanos);
                if (v != null) {
                    v.println("  ⏱ TIMEOUT after " + duration + " ms"
                            + "  stats: expanded=" + expandCount
                            + "  pruned=" + pruneCount
                            + "  edgesEvaluated=" + edgeCount
                            + "  openRemaining=" + open.size()
                            + "  bestStates=" + bestCosts.size());
                }
                LAST_STATS.set(new SolveStats(
                        goal.kind(),
                        duration,
                        true,
                        expandCount,
                        pruneCount,
                        edgeCount,
                        open.size(),
                        bestCosts.size()));
                THREAD_TIMEOUT_COUNT.set(THREAD_TIMEOUT_COUNT.get() + 1);
                return null;
            }
            Entry current = open.poll();
            if (current == null) continue;

            // ---- Goal check ----
            if (current.parent != null && current.state.satisfies(goalState)) {
                FragmentSolution sol = reconstruct(current);
                if (v != null) {
                    v.println("  ★ GOAL at " + current.bytes + "B / " + current.cycles + " cy  seq=" + current.seq);
                    v.println("    path: " + sol.sequence().getOps());
                    v.println("  stats: expanded=" + expandCount + "  pruned=" + pruneCount
                            + "  edgesEvaluated=" + edgeCount + "  openRemaining=" + open.size());
                }
                LAST_STATS.set(new SolveStats(
                        goal.kind(),
                        elapsedMillis(startedNanos),
                        false,
                        expandCount,
                        pruneCount,
                        edgeCount,
                        open.size(),
                        bestCosts.size()));
                return sol;
            }

            // ---- Closed-set pruning ----
            if (current.parent != null) {
                Cost best = bestCosts.get(current.state);
                if (best != null && isWorse(current.bytes, current.cycles, best)) {
                    pruneCount++;
                    if (v != null) {
                        v.println("  ✗ PRUNE stale  bytes=" + current.bytes + " cycles=" + current.cycles
                                + " best=" + best
                                + "  seq=" + current.seq + "  state=" + current.state);
                    }
                    continue;
                }
            }

            expandCount++;
            if (v != null) {
                long progressAgeNanos = now - lastProgressNanos;
                boolean emitInterval = progressExpandInterval > 0 && (expandCount % progressExpandInterval == 0);
                boolean emitTime = progressAgeNanos >= 50_000_000L;
                if (emitInterval || emitTime) {
                    v.println("    … PROGRESS t=" + elapsedMillis(startedNanos) + "ms"
                            + " expanded=" + expandCount
                            + " open=" + open.size()
                            + " bestStates=" + bestCosts.size()
                            + " edges=" + edgeCount);
                    lastProgressNanos = now;
                }
            }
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
                if (next.equals(current.state)) {
                    if (v != null) {
                        v.println("    · no-op-skip  edge=" + edge.opsToString());
                    }
                    continue;
                }
                int          newBytes = current.bytes + edge.bytes();
                double       newCycles = current.cycles + edge.cycles();
                Cost         prev      = bestCosts.get(next);
                if (prev != null && !isBetter(newBytes, newCycles, prev)) {
                    if (v != null) {
                        v.println("    · closed-skip  edge=" + edge.opsToString()
                                + "  newBytes=" + newBytes + "  newCycles=" + newCycles + " best=" + prev);
                    }
                    continue;
                }
                bestCosts.put(next, new Cost(newBytes, newCycles));

                if (v != null) {
                    v.println("    + ADD  edge=" + edge.opsToString()
                            + "  bytes=" + newBytes + "  cycles=" + newCycles + "  next=" + next);
                }

                open.add(new Entry(
                        next,
                        newBytes,
                        newCycles,
                        next.goalProgress(goalState),
                        seq++,
                        current,
                        edge));
            }
        }

        if (v != null) {
            v.println("  ✗ NO SOLUTION  stats: expanded=" + expandCount
                    + "  pruned=" + pruneCount + "  edgesEvaluated=" + edgeCount);
        }
        LAST_STATS.set(new SolveStats(
                goal.kind(),
                elapsedMillis(startedNanos),
                false,
                expandCount,
                pruneCount,
                edgeCount,
                0,
                bestCosts.size()));
        return null; // no solution
    }

    private static boolean isWorse(int bytes, double cycles, Cost best) {
        return bytes > best.bytes || (bytes == best.bytes && Double.compare(cycles, best.cycles) > 0);
    }

    private static boolean isBetter(int bytes, double cycles, Cost best) {
        return bytes < best.bytes || (bytes == best.bytes && Double.compare(cycles, best.cycles) < 0);
    }

    private static long elapsedMillis(long startedNanos) {
        return (System.nanoTime() - startedNanos) / 1_000_000L;
    }

    private static FragmentSolution reconstruct(Entry end) {
        Deque<FragmentEdge> stack = new ArrayDeque<>();
        for (Entry c = end; c != null && c.edgeFromParent != null; c = c.parent) {
            stack.push(c.edgeFromParent);
        }
        return FragmentSolution.from(new ArrayList<>(stack));
    }

    // ------------------------------------------------------------------

    private record Cost(int bytes, double cycles) {
        @Override
        public String toString() {
            return bytes + "B/" + cycles + "cy";
        }
    }

    private static final class Entry implements Comparable<Entry> {
        final MachineState state;
        final int          bytes;
        final double       cycles;
        final int          progress;
        final long         seq;        // insertion order — last tiebreaker for determinism
        final Entry        parent;
        final FragmentEdge edgeFromParent;

        Entry(MachineState state, int bytes, double cycles, int progress, long seq,
              Entry parent, FragmentEdge edgeFromParent) {
            this.state          = state;
            this.bytes          = bytes;
            this.cycles         = cycles;
            this.progress       = progress;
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
            cmp = Integer.compare(other.progress, this.progress);
            if (cmp != 0) return cmp;
            // FIFO among equal-cost entries: preserves edge-generation order so that
            // A-register ops (added first in outgoing()) beat X/Y/STZ.
            return Long.compare(this.seq, other.seq);
        }
    }
}
