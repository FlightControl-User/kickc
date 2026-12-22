package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.ScratchAllocator;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
 * <p>The policy orders both the frontier and repeated visits to a state.
 * Equal costs retain producer order. Dominance pruning requires a state that
 * is at least as informative and no worse in either dimension.
 *
 * <p><b>Verbose tracing:</b> set {@link #verboseOut} to a {@link PrintStream} (e.g.
 * {@code System.err}) to enable step-by-step A* trace output.  Set to {@code null} to
 * disable (default).  Settable from tests or from the CLI via {@code -vastar}.
 */
public final class FragmentAStarSolver {

    /** Each goal gets the same expansion budget regardless of JVM warmup or tracing. */
    private static final ThreadLocal<Integer> EXPANSION_LIMIT = ThreadLocal.withInitial(() -> 20_000);

    /** Scope a different search budget to one caller without affecting concurrent compilations. */
    public static void withExpansionLimit(int limit, Runnable action) {
        if (limit < 0) throw new IllegalArgumentException("Negative expansion limit");
        int previous = EXPANSION_LIMIT.get();
        try {
            EXPANSION_LIMIT.set(limit);
            action.run();
        } finally {
            EXPANSION_LIMIT.set(previous);
        }
    }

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

    /** Immutable diagnostics from the most recent solve() call on the current thread. */
    public record SolveStats(
            FragmentGoal.Kind kind,
            long durationMillis,
            boolean budgetExhausted,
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

    /** Only tracing and origin probes need formatted edge identities and complete edge lists. */
    public static boolean detailedDiagnosticsEnabled() {
        return verboseOut != null || FragmentEdge.isThreadCaptureOriginEnabled();
    }

    /** Unique fragment edges considered during the most recent solve, when diagnostics were enabled. */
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

    /** Reset thread-local solver diagnostics before a higher-level generation pass. */
    public static void resetThreadDiagnostics() {
        LAST_STATS.remove();
        LAST_GOAL.remove();
        LAST_SOLUTION.remove();
        LAST_CONSIDERED_EDGES.remove();
        GENERATION_CONSIDERED_EDGES.remove();
        GENERATION_CHOSEN_EDGES.remove();
        GENERATION_STATS.remove();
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
     * @return the optimal {@link FragmentSolution}, or {@code null} if the frontier empties or the expansion budget is exhausted (see {@link #lastStats()})
     */
    public FragmentSolution solve(FragmentGoal goal) {
        return solve(goal, policy);
    }

    /**
     * Solves the given fragment goal under an explicit policy.
     *
     * @return the optimal {@link FragmentSolution}, or {@code null} if the frontier empties or the expansion budget is exhausted (see {@link #lastStats()})
     */
    public FragmentSolution solve(FragmentGoal goal, FragmentGraphPolicy effectivePolicy) {
        return solve(goal, effectivePolicy, null);
    }

    enum Poll { EXPAND, GOAL, STALE }
    enum Rejection { POLICY, PRECONDITION, NO_CHANGE, CLOSED, DOMINATED }

    /**
     * Optional observer for a single search. Each expansion is followed by one
     * queue or rejection event per candidate. An expansion limit leaves the
     * unexpanded entry in the reported frontier, as in {@link SolveStats}.
     */
    interface Trace {
        void queued(Entry entry);
        void polled(Entry entry, Poll result);
        void rejected(FragmentEdge edge, Rejection reason);
    }

    FragmentSolution solve(FragmentGoal goal, FragmentGraphPolicy effectivePolicy, Trace trace) {
        LAST_GOAL.set(goal);
        LAST_SOLUTION.remove();
        LAST_CONSIDERED_EDGES.set(detailedDiagnosticsEnabled() ? new LinkedHashMap<>() : null);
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
        return run(goal, effectivePolicy, started, EXPANSION_LIMIT.get(), trace);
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

    static Comparator<Entry> queueOrder(FragmentGraphPolicy.Objective objective) {
        return (left, right) -> {
            int order = objective.compare(left.bytes + left.h, left.cycles, right.bytes + right.h, right.cycles);
            return order != 0 ? order : Long.compare(left.seq, right.seq);
        };
    }

    private FragmentSolution run(
            FragmentGoal goal,
            FragmentGraphPolicy effectivePolicy,
            long startedNanos,
            int expansionLimit,
            Trace trace) {
        final PrintStream v = verboseOut;   // snapshot once to avoid repeated volatile reads
        var considered = LAST_CONSIDERED_EDGES.get();
        var objective = effectivePolicy.objective();
        PriorityQueue<Entry> open = new PriorityQueue<>(queueOrder(objective));
        Map<MachineState, Cost> bestCosts = new HashMap<>();
        // Per solve, so neither CPU, scratch allocation nor diagnostic origin escapes this goal.
        Map<FragmentEdgeProvider.Demand, List<FragmentEdge>> candidates = new HashMap<>();
        // Dominance-pruning index: regSig → list of (state, bytes, cycles) entries.
        // A state Y is dominated when some entry X satisfies X.values ⊇ Y.values and cost(X) ≤ cost(Y).
        Map<Integer, List<DomEntry>> dominanceIndex = new HashMap<>();
        MachineState goalState = goal.goalState();
        // The estimator supplies byte bounds only. Use uniform cost for speed.
        java.util.function.ToIntFunction<MachineState> estimate = objective == FragmentGraphPolicy.Objective.SIZE
                ? new SubtermCostEstimator(goal)::h : state -> 0;
        long lastProgressNanos = startedNanos;
        long seq = 0;

        if (v != null) {
            v.println("╔══════════════════════════════════════════════════════════════");
            v.println("║ A* SOLVE  kind=" + goal.kind() + " objective=" + objective);
            v.println("║  start : " + goal.startState());
            v.println("║  goal  : " + goalState);
            v.println("║  bind  : " + goal.bindings());
            v.println("╚══════════════════════════════════════════════════════════════");
        }

        // Seed the start state so any cycle back to it is recognised and pruned.
        int startH = estimate.applyAsInt(goal.startState());
        bestCosts.put(goal.startState(), new Cost(0, 0.0));
        addToDominanceIndex(objective, dominanceIndex, goal.startState(), 0, 0.0);
        Entry start = new Entry(goal.startState(), 0, 0.0, startH, seq++, null, null);
        open.add(start);
        if (trace != null) trace.queued(start);

        int expandCount  = 0;
        int pruneCount   = 0;
        int domPruned    = 0;
        int edgeCount    = 0;
        int iterationCount = 0;
        int edgeAccepted = 0;

        while (!open.isEmpty()) {
            Entry current = open.poll();
            if (current == null) continue;
            iterationCount++;

            // ---- Goal check ----
            if (current.parent != null && current.state.satisfies(goalState)) {
                if (trace != null) trace.polled(current, Poll.GOAL);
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
                if (best != null && objective.compare(current.bytes, current.cycles, best.bytes, best.cycles) > 0) {
                    if (trace != null) trace.polled(current, Poll.STALE);
                    pruneCount++;
                    if (v != null) {
                        v.println("  ✗ PRUNE stale  bytes=" + current.bytes + " cycles=" + current.cycles
                                + " best=" + best
                                + "  seq=" + current.seq + "  state=" + current.state);
                    }
                    continue;
                }
            }

            // A goal queued by the last allowed expansion still wins. Stale entries cost no expansions.
            if (expandCount >= expansionLimit) {
                if (v != null) v.println("  EXPANSION LIMIT reached: expanded=" + expandCount
                        + "  edgesEvaluated=" + edgeCount + "  openRemaining=" + (open.size() + 1));
                SolveStats stats = new SolveStats(goal.kind(), elapsedMillis(startedNanos), true,
                        iterationCount, expandCount, pruneCount, domPruned, edgeCount, edgeAccepted,
                        open.size() + 1, bestCosts.size());
                LAST_STATS.set(stats);
                rememberGenerationSolve(stats, null, considered);
                return null;
            }
            expandCount++;
            if (trace != null) trace.polled(current, Poll.EXPAND);
            if (v != null) {
                long now = System.nanoTime();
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
                        + "  estimatedBytes=" + (current.bytes + current.h)
                        + "  seq=" + current.seq + "  via=[" + edgeLabel + "]");
                v.println("          state=" + current.state);
            }

            // ---- Expand ----
            var demand = FragmentEdgeProvider.Demand.from(current.state, goal);
            List<FragmentEdge> edges = candidates.computeIfAbsent(demand, key -> {
                List<FragmentEdge> generated = edgeProvider.candidates(key, goal, new ScratchAllocator());
                if (considered != null) {
                    for (FragmentEdge edge : generated) considered.putIfAbsent(edge.identityKey(), edge);
                }
                // Equal combined costs use insertion order. Offer the cheaper sibling
                // first so a predicted reload saving must pay for a larger fragment.
                if (goal.consumer() != null && generated.size() > 1)
                    return generated.stream().sorted((a, b) ->
                            objective.compare(a.bytes(), a.cycles(), b.bytes(), b.cycles())).toList();
                return generated;
            });
            for (FragmentEdge edge : edges) {
                edgeCount++;
                if (!effectivePolicy.allow(edge)) {
                    if (trace != null) trace.rejected(edge, Rejection.POLICY);
                    if (v != null) v.println("    · policy-block  edge=" + edge.opsToString());
                    continue;
                }
                if (!edge.canTake(current.state)) {
                    if (trace != null) trace.rejected(edge, Rejection.PRECONDITION);
                    if (v != null) v.println("    · precond-fail  edge=" + edge.opsToString());
                    continue;
                }

                MachineState next     = edge.apply(current.state);
                if (next.equals(current.state)) {
                    if (trace != null) trace.rejected(edge, Rejection.NO_CHANGE);
                    if (v != null) {
                        v.println("    · no-op-skip  edge=" + edge.opsToString());
                    }
                    continue;
                }
                int          newBytes  = current.bytes + edge.bytes();
                double       newCycles = current.cycles + edge.cycles();

                // Charge the immediate use before merging equivalent terminal states.
                // Reconstructed solutions still report only the instructions they emit.
                if (goal.consumer() != null && next.satisfies(goalState)) {
                    var use = goal.consumer().cost(edge, goal.cpu());
                    if (use != null) {
                        newBytes += use.bytes();
                        newCycles += use.cycles();
                    }
                }

                // ---- Closed-set check ----
                Cost prev = bestCosts.get(next);
                if (prev != null && objective.compare(newBytes, newCycles, prev.bytes, prev.cycles) >= 0) {
                    if (trace != null) trace.rejected(edge, Rejection.CLOSED);
                    if (v != null) {
                        v.println("    · closed-skip  edge=" + edge.opsToString()
                                + "  newBytes=" + newBytes + "  newCycles=" + newCycles + " best=" + prev);
                    }
                    continue;
                }

                // ---- Value-superset dominance pruning ----
                if (isDominated(next, newBytes, newCycles, dominanceIndex)) {
                    if (trace != null) trace.rejected(edge, Rejection.DOMINATED);
                    domPruned++;
                    if (v != null) {
                        v.println("    · dom-prune  edge=" + edge.opsToString()
                                + "  newBytes=" + newBytes);
                    }
                    continue;
                }

                bestCosts.put(next, new Cost(newBytes, newCycles));
                addToDominanceIndex(objective, dominanceIndex, next, newBytes, newCycles);

                int nextH = estimate.applyAsInt(next);
                if (v != null) {
                    v.println("    + ADD  edge=" + edge.opsToString()
                            + "  bytes=" + newBytes + "  h=" + nextH
                            + "  cycles=" + newCycles + "  next=" + next);
                }

                edgeAccepted++;
                Entry child = new Entry(next, newBytes, newCycles, nextH, seq++, current, edge);
                open.add(child);
                if (trace != null) trace.queued(child);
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
        if (consideredEdges == null) return;
        if (!consideredEdges.isEmpty()) {
            consideredEdges.forEach(generationConsideredEdgesMutable()::putIfAbsent);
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
        private boolean budgetExhausted;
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
            this.budgetExhausted |= stats.budgetExhausted();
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
                    budgetExhausted,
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
            FragmentGraphPolicy.Objective objective,
            Map<Integer, List<DomEntry>> index, MachineState state, int bytes, double cycles) {
        int sig = regSignature(state);
        List<DomEntry> bucket = index.computeIfAbsent(sig, k -> new ArrayList<>(DOMINANCE_BUCKET_CAP));
        if (bucket.size() < DOMINANCE_BUCKET_CAP) {
            bucket.add(new DomEntry(state, bytes, cycles));
        } else {
            // Replace the most expensive existing entry when the new entry is cheaper.
            int worstIdx   = -1;
            int worstBytes = bytes;
            double worstCycles = cycles;
            for (int i = 0; i < bucket.size(); i++) {
                DomEntry entry = bucket.get(i);
                if (objective.compare(entry.bytes(), entry.cycles(), worstBytes, worstCycles) > 0) {
                    worstIdx = i;
                    worstBytes = entry.bytes();
                    worstCycles = entry.cycles();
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
     *   <li>Every known status fact in Y also holds in X.</li>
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
        return x.flags().satisfies(y.flags()) && java.util.Objects.equals(x.stack(), y.stack());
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

    static final class Entry {
        final MachineState state;
        final int          bytes;
        final double       cycles;
        /** Lower bound on remaining bytes for SIZE, zero for SPEED. */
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
    }
}
