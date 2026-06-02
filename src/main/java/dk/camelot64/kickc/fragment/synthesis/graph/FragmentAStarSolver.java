package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.ScratchAllocator;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.atomic.AtomicBoolean;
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
    public static volatile long maxSolveMillis = 2_000L;

    /** Minimum effective solve budget while verbose tracing is enabled. */
    private static final long VERBOSE_TRACE_MIN_SOLVE_MILLIS = 1_500L;

    /** One-time larger budget used for an immediate retry after the first cold-start timeout. */
    private static final long COLD_START_RETRY_SOLVE_MILLIS = 1_500L;

    /** Emit a progress line every N expanded states when verbose tracing is enabled. */
    public static volatile int progressExpandInterval = 200;

    /**
     * When non-null, each A* iteration emits a trace line to this stream.
     * Set to {@code System.err} (or any other stream) to enable verbose output.
     * Thread-safe: volatile, but trace output from concurrent solvers will interleave.
     */
    public static volatile PrintStream verboseOut = null;

    private static final ThreadLocal<SolveStats> LAST_STATS = new ThreadLocal<>();
    private static final ThreadLocal<FragmentGoal> LAST_GOAL = new ThreadLocal<>();
    private static final ThreadLocal<FragmentSolution> LAST_SOLUTION = new ThreadLocal<>();
    private static final ThreadLocal<LinkedHashMap<String, FragmentEdge>> LAST_CONSIDERED_EDGES = new ThreadLocal<>();
    private static final ThreadLocal<LinkedHashMap<String, FragmentEdge>> GENERATION_CONSIDERED_EDGES = new ThreadLocal<>();
    private static final ThreadLocal<List<FragmentEdge>> GENERATION_CHOSEN_EDGES = new ThreadLocal<>();
    private static final ThreadLocal<SolveStatsAccumulator> GENERATION_STATS = new ThreadLocal<>();
    private static final ThreadLocal<Integer> THREAD_TIMEOUT_COUNT = ThreadLocal.withInitial(() -> 0);
    private static final AtomicBoolean NON_TRIVIAL_SOLVER_WARMED = new AtomicBoolean(false);

    /** Immutable diagnostics from the most recent solve() call on the current thread. */
    public record SolveStats(
            FragmentGoal.Kind kind,
            long durationMillis,
            boolean timedOut,
            int iterations,
            int expanded,
            int pruned,
            int dominancePruned,
            int edgesEvaluated,
            int edgesAccepted,
            int openRemaining,
            int knownBestStates) {
    }

    public static SolveStats lastStats() {
        return LAST_STATS.get();
    }

    /** Last goal solved on the current thread, or {@code null} if no solve has been attempted. */
    public static FragmentGoal lastGoal() {
        return LAST_GOAL.get();
    }

    /** Last reconstructed solution for the current thread, or {@code null} if the last solve failed. */
    public static FragmentSolution lastSolution() {
        return LAST_SOLUTION.get();
    }

    /** Unique fragment edges considered during the most recent solve() call on the current thread. */
    public static List<FragmentEdge> lastConsideredEdges() {
        LinkedHashMap<String, FragmentEdge> considered = LAST_CONSIDERED_EDGES.get();
        if (considered == null || considered.isEmpty()) return List.of();
        return List.copyOf(considered.values());
    }

    /** Unique fragment edges considered across all solve() calls since the last thread reset. */
    public static List<FragmentEdge> generationConsideredEdges() {
        LinkedHashMap<String, FragmentEdge> considered = GENERATION_CONSIDERED_EDGES.get();
        if (considered == null || considered.isEmpty()) return List.of();
        return List.copyOf(considered.values());
    }

    /** Fragment edges chosen across all successful solve() calls since the last thread reset. */
    public static List<FragmentEdge> generationChosenEdges() {
        List<FragmentEdge> chosen = GENERATION_CHOSEN_EDGES.get();
        if (chosen == null || chosen.isEmpty()) return List.of();
        return List.copyOf(chosen);
    }

    /** Aggregated stats across all solve() calls since the last thread reset. */
    public static SolveStats generationStats() {
        SolveStatsAccumulator acc = GENERATION_STATS.get();
        return acc == null ? null : acc.toSolveStats();
    }

    /** Record a non-graph but graph-backed chosen edge for diagnostics in hybrid generators. */
    public static void recordChosenDiagnosticEdge(FragmentEdge edge) {
        if (edge == null) return;
        generationChosenEdgesMutable().add(edge);
    }

    /** Reset thread-local solver diagnostics before a higher-level generation pass. */
    public static void resetThreadDiagnostics() {
        LAST_STATS.remove();
        LAST_GOAL.remove();
        LAST_SOLUTION.remove();
        LAST_CONSIDERED_EDGES.remove();
        GENERATION_CONSIDERED_EDGES.remove();
        GENERATION_CHOSEN_EDGES.remove();
        GENERATION_STATS.remove();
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
        LAST_GOAL.set(goal);
        LAST_SOLUTION.remove();
        LAST_CONSIDERED_EDGES.set(new LinkedHashMap<>());
        // Trivial case: start state already satisfies the goal (no-op sequence)
        long started = System.nanoTime();
        if (goal.startState().satisfies(goal.goalState())) {
            PrintStream v = verboseOut;
            if (v != null) v.println("[A*] TRIVIAL – start already satisfies goal: " + goal);
            SolveStats stats = new SolveStats(goal.kind(), elapsedMillis(started), false, 0, 0, 0, 0, 0, 0, 0, 1);
            LAST_STATS.set(stats);
            FragmentSolution trivial = FragmentSolution.from(Collections.emptyList());
            LAST_SOLUTION.set(trivial);
            rememberGenerationSolve(stats, trivial, LAST_CONSIDERED_EDGES.get());
            return trivial;
        }
        boolean allowColdStartRetry = !NON_TRIVIAL_SOLVER_WARMED.get();
        FragmentSolution solution = run(goal, effectivePolicy, started, maxSolveMillis, allowColdStartRetry);
        NON_TRIVIAL_SOLVER_WARMED.set(true);
        return solution;
    }

    /**
     * Convenience static helper that constructs a solver and runs it with the default policy.
     * This centralizes call-sites that previously used `new FragmentAStarSolver().solve(goal)`.
     */
    public static FragmentSolution solveGoal(FragmentGoal goal) {
        return new FragmentAStarSolver().solve(goal);
    }

    /**
     * Convenience static helper that constructs a solver and runs it with an explicit policy.
     */
    public static FragmentSolution solveGoal(FragmentGoal goal, FragmentGraphPolicy policy) {
        return new FragmentAStarSolver().solve(goal, policy);
    }

    // ------------------------------------------------------------------

    private FragmentSolution run(
            FragmentGoal goal,
            FragmentGraphPolicy effectivePolicy,
            long startedNanos,
            long solveBudgetMillis,
            boolean allowColdStartRetry) {
        final PrintStream v = verboseOut;   // snapshot once to avoid repeated volatile reads
        PriorityQueue<Entry> open     = new PriorityQueue<>();
        Map<MachineState, Cost> bestCosts = new HashMap<>();
        // Dominance-pruning index: regSig → list of (state, bytes, cycles) entries.
        // A state Y is dominated when some entry X satisfies X.values ⊇ Y.values and cost(X) ≤ cost(Y).
        Map<Integer, List<DomEntry>> dominanceIndex = new HashMap<>();
        MachineState goalState = goal.goalState();
        SubtermCostEstimator estimator = new SubtermCostEstimator(goal);
        long effectiveSolveMillis = verboseOut == null
                ? solveBudgetMillis
                : Math.max(solveBudgetMillis, VERBOSE_TRACE_MIN_SOLVE_MILLIS);
        long deadlineNanos = startedNanos + effectiveSolveMillis * 1_000_000L;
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
        int startH = estimator.h(goal.startState());
        bestCosts.put(goal.startState(), new Cost(0, 0.0));
        addToDominanceIndex(dominanceIndex, goal.startState(), 0, 0.0);
        open.add(new Entry(goal.startState(), 0, 0.0, startH, seq++, null, null));

        int expandCount  = 0;
        int pruneCount   = 0;
        int domPruned    = 0;
        int edgeCount    = 0;
        int iterationCount = 0;
        int edgeAccepted = 0;

        while (!open.isEmpty()) {
            long now = System.nanoTime();
            if (now > deadlineNanos) {
                if (allowColdStartRetry) {
                    if (v != null) {
                        v.println("  ⏱ COLD-START RETRY after " + elapsedMillis(startedNanos)
                                + " ms  retryBudget=" + Math.max(maxSolveMillis, COLD_START_RETRY_SOLVE_MILLIS) + " ms");
                    }
                    LAST_CONSIDERED_EDGES.set(new LinkedHashMap<>());
                    return run(
                            goal,
                            effectivePolicy,
                            System.nanoTime(),
                            Math.max(maxSolveMillis, COLD_START_RETRY_SOLVE_MILLIS),
                            false);
                }
                long duration = elapsedMillis(startedNanos);
                if (v != null) {
                    v.println("  ⏱ TIMEOUT after " + duration + " ms"
                            + "  stats: expanded=" + expandCount
                            + "  pruned=" + pruneCount
                            + "  domPruned=" + domPruned
                            + "  edgesEvaluated=" + edgeCount
                            + "  openRemaining=" + open.size()
                            + "  bestStates=" + bestCosts.size());
                }
                SolveStats stats = new SolveStats(
                        goal.kind(),
                        duration,
                        true,
                        iterationCount,
                        expandCount,
                        pruneCount,
                        domPruned,
                        edgeCount,
                        edgeAccepted,
                        open.size(),
                        bestCosts.size());
                LAST_STATS.set(stats);
                LAST_SOLUTION.remove();
                rememberGenerationSolve(stats, null, LAST_CONSIDERED_EDGES.get());
                THREAD_TIMEOUT_COUNT.set(THREAD_TIMEOUT_COUNT.get() + 1);
                return null;
            }
            Entry current = open.poll();
            if (current == null) continue;
            iterationCount++;

            // ---- Goal check ----
            if (current.parent != null && current.state.satisfies(goalState)) {
                FragmentSolution sol = reconstruct(current);
                if (v != null) {
                    v.println("  ★ GOAL at " + current.bytes + "B / " + current.cycles + " cy  seq=" + current.seq);
                    v.println("    path: " + sol.sequence().getOps());
                    v.println("  stats: expanded=" + expandCount + "  pruned=" + pruneCount
                            + "  domPruned=" + domPruned
                            + "  edgesEvaluated=" + edgeCount + "  openRemaining=" + open.size());
                }
                SolveStats stats = new SolveStats(
                        goal.kind(),
                        elapsedMillis(startedNanos),
                        false,
                        iterationCount,
                        expandCount,
                        pruneCount,
                        domPruned,
                        edgeCount,
                        edgeAccepted,
                        open.size(),
                        bestCosts.size());
                LAST_STATS.set(stats);
                LAST_SOLUTION.set(sol);
                rememberGenerationSolve(stats, sol, LAST_CONSIDERED_EDGES.get());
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
                v.println("  ► EXPAND bytes=" + current.bytes + "  h=" + current.h
                        + "  f=" + (current.bytes + current.h)
                        + "  seq=" + current.seq + "  via=[" + edgeLabel + "]");
                v.println("          state=" + current.state);
            }

            // ---- Expand ----
            List<FragmentEdge> edges = edgeProvider.outgoing(current.state, goal, new ScratchAllocator());
            for (FragmentEdge edge : edges) {
                rememberConsideredEdge(edge);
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
                int          newBytes  = current.bytes + edge.bytes();
                double       newCycles = current.cycles + edge.cycles();

                // ---- Closed-set check ----
                Cost prev = bestCosts.get(next);
                if (prev != null && !isBetter(newBytes, newCycles, prev)) {
                    if (v != null) {
                        v.println("    · closed-skip  edge=" + edge.opsToString()
                                + "  newBytes=" + newBytes + "  newCycles=" + newCycles + " best=" + prev);
                    }
                    continue;
                }

                // ---- Value-superset dominance pruning ----
                if (isDominated(next, newBytes, newCycles, dominanceIndex)) {
                    domPruned++;
                    if (v != null) {
                        v.println("    · dom-prune  edge=" + edge.opsToString()
                                + "  newBytes=" + newBytes);
                    }
                    continue;
                }

                bestCosts.put(next, new Cost(newBytes, newCycles));
                addToDominanceIndex(dominanceIndex, next, newBytes, newCycles);

                int nextH = estimator.h(next);
                if (v != null) {
                    v.println("    + ADD  edge=" + edge.opsToString()
                            + "  bytes=" + newBytes + "  h=" + nextH
                            + "  cycles=" + newCycles + "  next=" + next);
                }

                edgeAccepted++;
                open.add(new Entry(
                        next,
                        newBytes,
                        newCycles,
                        nextH,
                        seq++,
                        current,
                        edge));
            }
        }

        if (v != null) {
            v.println("  ✗ NO SOLUTION  stats: expanded=" + expandCount
                    + "  pruned=" + pruneCount + "  domPruned=" + domPruned
                    + "  edgesEvaluated=" + edgeCount);
        }
        SolveStats stats = new SolveStats(
                goal.kind(),
                elapsedMillis(startedNanos),
                false,
                iterationCount,
                expandCount,
                pruneCount,
                domPruned,
                edgeCount,
                edgeAccepted,
                0,
                bestCosts.size());
        LAST_STATS.set(stats);
        LAST_SOLUTION.remove();
        rememberGenerationSolve(stats, null, LAST_CONSIDERED_EDGES.get());
        return null; // no solution
    }

    private static void rememberConsideredEdge(FragmentEdge edge) {
        LinkedHashMap<String, FragmentEdge> considered = LAST_CONSIDERED_EDGES.get();
        if (considered == null) {
            considered = new LinkedHashMap<>();
            LAST_CONSIDERED_EDGES.set(considered);
        }
        considered.putIfAbsent(edge.identityKey(), edge);
    }

    private static void rememberGenerationSolve(
            SolveStats stats,
            FragmentSolution solution,
            LinkedHashMap<String, FragmentEdge> consideredEdges) {
        if (stats != null) {
            SolveStatsAccumulator acc = GENERATION_STATS.get();
            if (acc == null) {
                acc = new SolveStatsAccumulator();
                GENERATION_STATS.set(acc);
            }
            acc.add(stats);
        }
        if (consideredEdges != null && !consideredEdges.isEmpty()) {
            LinkedHashMap<String, FragmentEdge> generationConsidered = generationConsideredEdgesMutable();
            for (FragmentEdge edge : consideredEdges.values()) {
                generationConsidered.putIfAbsent(edge.identityKey(), edge);
            }
        }
        if (solution != null && !solution.edges().isEmpty()) {
            generationChosenEdgesMutable().addAll(solution.edges());
        }
    }

    private static LinkedHashMap<String, FragmentEdge> generationConsideredEdgesMutable() {
        LinkedHashMap<String, FragmentEdge> considered = GENERATION_CONSIDERED_EDGES.get();
        if (considered == null) {
            considered = new LinkedHashMap<>();
            GENERATION_CONSIDERED_EDGES.set(considered);
        }
        return considered;
    }

    private static List<FragmentEdge> generationChosenEdgesMutable() {
        List<FragmentEdge> chosen = GENERATION_CHOSEN_EDGES.get();
        if (chosen == null) {
            chosen = new ArrayList<>();
            GENERATION_CHOSEN_EDGES.set(chosen);
        }
        return chosen;
    }

    private static final class SolveStatsAccumulator {
        private FragmentGoal.Kind kind;
        private long durationMillis;
        private boolean timedOut;
        private int iterations;
        private int expanded;
        private int pruned;
        private int dominancePruned;
        private int edgesEvaluated;
        private int edgesAccepted;
        private int openRemaining;
        private int knownBestStates;

        private void add(SolveStats stats) {
            if (stats == null) return;
            this.kind = stats.kind();
            this.durationMillis += stats.durationMillis();
            this.timedOut |= stats.timedOut();
            this.iterations += stats.iterations();
            this.expanded += stats.expanded();
            this.pruned += stats.pruned();
            this.dominancePruned += stats.dominancePruned();
            this.edgesEvaluated += stats.edgesEvaluated();
            this.edgesAccepted += stats.edgesAccepted();
            this.openRemaining = stats.openRemaining();
            this.knownBestStates = Math.max(this.knownBestStates, stats.knownBestStates());
        }

        private SolveStats toSolveStats() {
            if (kind == null) return null;
            return new SolveStats(
                    kind,
                    durationMillis,
                    timedOut,
                    iterations,
                    expanded,
                    pruned,
                    dominancePruned,
                    edgesEvaluated,
                    edgesAccepted,
                    openRemaining,
                    knownBestStates);
        }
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
    // Dominance pruning helpers
    // ------------------------------------------------------------------

    /** Maximum number of entries kept per dominance-index bucket (caps memory and check cost). */
    private static final int DOMINANCE_BUCKET_CAP = 8;

    /**
     * A single entry in the dominance index: a known state and the cost at which it was reached.
     */
    private record DomEntry(MachineState state, int bytes, double cycles) {}

    /**
     * Adds {@code state} at the given cost into the coarse dominance index.
     * The index is keyed on a register-occupancy signature (which register slots are non-Unknown).
     */
    private static void addToDominanceIndex(
            Map<Integer, List<DomEntry>> index, MachineState state, int bytes, double cycles) {
        int sig = regSignature(state);
        List<DomEntry> bucket = index.computeIfAbsent(sig, k -> new ArrayList<>(DOMINANCE_BUCKET_CAP));
        if (bucket.size() < DOMINANCE_BUCKET_CAP) {
            bucket.add(new DomEntry(state, bytes, cycles));
        } else {
            // Replace the most expensive existing entry when the new entry is cheaper.
            int worstIdx   = -1;
            int worstBytes = bytes; // only replace if we find a strictly more expensive entry
            for (int i = 0; i < bucket.size(); i++) {
                if (bucket.get(i).bytes() > worstBytes) {
                    worstBytes = bucket.get(i).bytes();
                    worstIdx   = i;
                }
            }
            if (worstIdx >= 0) bucket.set(worstIdx, new DomEntry(state, bytes, cycles));
        }
    }

    /**
     * Returns {@code true} if {@code y} at cost {@code (yBytes, yCycles)} is dominated by any
     * state X already in {@code dominanceIndex}.
     *
     * <p>X dominates Y when:
     * <ol>
     *   <li>For every non-Unknown value in Y's registers, X holds the same value.</li>
     *   <li>For every non-Unknown value in Y's memory slots, X holds the same value.</li>
     *   <li>Y.carry is UNKNOWN, or X.carry == Y.carry.</li>
     *   <li>cost(X) ≤ cost(Y).</li>
     * </ol>
     *
     * <p>For performance the check is restricted to the <em>same</em> register-occupancy-signature
     * bucket (no superset-sig enumeration), so the per-query cost is O({@link #DOMINANCE_BUCKET_CAP}).
     * Same-sig dominance covers the common case where two paths reach the same register set at
     * different costs/memory-slot content (e.g., one path wrote a scratch slot unnecessarily).
     */
    private static boolean isDominated(
            MachineState y, int yBytes, double yCycles,
            Map<Integer, List<DomEntry>> dominanceIndex) {
        int ySig = regSignature(y);
        List<DomEntry> bucket = dominanceIndex.get(ySig);
        if (bucket == null) return false;
        for (DomEntry x : bucket) {
            if (x.bytes() <= yBytes
                    && Double.compare(x.cycles(), yCycles) <= 0
                    && valuesSuperset(x.state(), y)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if X values-supersets Y: for every non-Unknown slot in Y,
     * X holds the exact same value.
     */
    private static boolean valuesSuperset(MachineState x, MachineState y) {
        for (ResourceNode reg : RESOURCE_NODES) {
            ValueSlot yVal = y.get(reg);
            if (yVal instanceof ValueSlot.Unknown) continue;
            if (!yVal.equals(x.get(reg))) return false;
        }
        for (MemKey key : y.memKeys()) {
            ValueSlot yVal = y.getMem(key);
            if (yVal instanceof ValueSlot.Unknown) continue;
            if (!yVal.equals(x.getMem(key))) return false;
        }
        // Carry: X must match Y unless Y's carry is UNKNOWN
        if (y.carry() != CarryState.UNKNOWN && x.carry() != y.carry()) return false;
        return true;
    }

    /** Cached ResourceNode array to avoid defensive-copy allocation on each call. */
    private static final ResourceNode[] RESOURCE_NODES = ResourceNode.values();

    /**
     * Computes a coarse register-occupancy signature: bit i is set iff
     * {@code ResourceNode.values()[i]} holds a non-Unknown value in {@code state}.
     */
    private static int regSignature(MachineState state) {
        int sig = 0;
        for (int i = 0; i < RESOURCE_NODES.length; i++) {
            if (!(state.get(RESOURCE_NODES[i]) instanceof ValueSlot.Unknown)) sig |= (1 << i);
        }
        return sig;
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
        /** Admissible heuristic: h(state) = Σ minCostToProduce(unsatisfied subterm). */
        final int          h;
        final long         seq;        // insertion order — last tiebreaker for determinism
        final Entry        parent;
        final FragmentEdge edgeFromParent;

        Entry(MachineState state, int bytes, double cycles, int h, long seq,
              Entry parent, FragmentEdge edgeFromParent) {
            this.state          = state;
            this.bytes          = bytes;
            this.cycles         = cycles;
            this.h              = h;
            this.seq            = seq;
            this.parent         = parent;
            this.edgeFromParent = edgeFromParent;
        }

        @Override
        public int compareTo(Entry other) {
            // Primary: f = bytes + h  (A* order: minimise estimated total cost)
            int cmp = Integer.compare(this.bytes + this.h, other.bytes + other.h);
            if (cmp != 0) return cmp;
            // Secondary: raw cycle count
            cmp = Double.compare(this.cycles, other.cycles);
            if (cmp != 0) return cmp;
            // Tertiary: FIFO insertion order — preserves canonical A-first output
            // (edge-generation order: A-register ops are listed before X/Y/STZ)
            return Long.compare(this.seq, other.seq);
        }
    }
}
