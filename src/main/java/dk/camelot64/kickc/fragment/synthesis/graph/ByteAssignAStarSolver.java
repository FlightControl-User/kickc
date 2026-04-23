package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.MicroOpFeatureFlag;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * A* solver for byte-assign graph routing.
 */
public final class ByteAssignAStarSolver {

    private final ByteAssignGraphEdgeProvider edgeProvider;
    private final ByteAssignGraphPolicy policy;

    public ByteAssignAStarSolver() {
        this(new ByteAssignGraphEdgeProvider(), ByteAssignGraphPolicy.defaultPolicy());
    }

    public ByteAssignAStarSolver(ByteAssignGraphEdgeProvider edgeProvider, ByteAssignGraphPolicy policy) {
        this.edgeProvider = Objects.requireNonNull(edgeProvider);
        this.policy = Objects.requireNonNull(policy);
    }

    public ByteAssignGraphSolution solve(ByteAssignGraphProblem problem) {
        if (problem.sourceNode() == problem.targetNode() && bindingsEquivalent(problem)) {
            return ByteAssignGraphSolution.from(Collections.emptyList());
        }
        return run(problem);
    }

    public ByteAssignGraphTrace explain(ByteAssignGraphProblem problem) {
        ByteAssignGraphSolution chosen = solve(problem);
        if (!MicroOpFeatureFlag.isExplainEnabled() || chosen == null) {
            return new ByteAssignGraphTrace(chosen, Collections.emptyList());
        }
        return new ByteAssignGraphTrace(chosen, alternatives(problem, chosen));
    }

    private ByteAssignGraphSolution run(ByteAssignGraphProblem problem) {
        PriorityQueue<Entry> open = new PriorityQueue<>();
        EnumMap<ResourceNode, Integer> bestBytes = new EnumMap<>(ResourceNode.class);

        open.add(new Entry(problem.sourceNode(), 0, 0.0, CpuClobber.CLOBBER_NONE, 0, null, null));

        while (!open.isEmpty()) {
            Entry current = open.poll();
            if (current.parent != null && current.node == problem.targetNode()) {
                return reconstruct(current);
            }
            if (current.parent != null) {
                Integer best = bestBytes.get(current.node);
                if (best != null && current.bytes > best) continue;
            }

            List<ByteAssignGraphEdge> edges = edgeProvider.outgoing(
                    current.node,
                    problem.sourceBinding(),
                    problem.targetBinding(),
                    problem.resources(),
                    problem.cpu());

            for (ByteAssignGraphEdge edge : edges) {
                if (!policy.allow(edge)) continue;
                int newBytes = current.bytes + edge.bytes();
                Integer prev = bestBytes.get(edge.to());
                if (prev != null && newBytes >= prev) continue;
                bestBytes.put(edge.to(), newBytes);
                open.add(new Entry(
                        edge.to(),
                        newBytes,
                        current.cycles + edge.cycles(),
                        new CpuClobber(current.clobber, edge.clobber()),
                        heuristic(edge.to(), problem),
                        current,
                        edge));
            }
        }

        return null;
    }

    private int heuristic(ResourceNode at, ByteAssignGraphProblem problem) {
        // Admissible baseline heuristic. Kept as Dijkstra-equivalent initially.
        return 0;
    }

    private static ByteAssignGraphSolution reconstruct(Entry end) {
        Deque<ByteAssignGraphEdge> stack = new ArrayDeque<>();
        for (Entry cursor = end; cursor != null && cursor.edgeFromParent != null; cursor = cursor.parent) {
            stack.push(cursor.edgeFromParent);
        }
        return ByteAssignGraphSolution.from(new ArrayList<>(stack));
    }

    private static boolean bindingsEquivalent(ByteAssignGraphProblem problem) {
        if (problem.sourceNode() == ResourceNode.M) {
            return Objects.equals(problem.sourceBinding(), problem.targetBinding());
        }
        return true;
    }

    private List<ByteAssignGraphSolution> alternatives(ByteAssignGraphProblem problem, ByteAssignGraphSolution chosen) {
        EnumSet<ResourceNode> used = EnumSet.noneOf(ResourceNode.class);
        for (ByteAssignGraphEdge edge : chosen.edges()) {
            used.add(edge.from());
            used.add(edge.to());
        }
        List<ByteAssignGraphSolution> alternatives = new ArrayList<>();
        for (ResourceNode candidate : problem.resources().asSet()) {
            if (candidate == ResourceNode.M || candidate == ResourceNode.C || used.contains(candidate)) continue;
            ByteAssignGraphSolution leg1 = solve(new ByteAssignGraphProblem(
                    problem.sourceNode(), problem.sourceBinding(),
                    candidate, null,
                    problem.resources(), problem.cpu()));
            if (leg1 == null) continue;
            ByteAssignGraphSolution leg2 = solve(new ByteAssignGraphProblem(
                    candidate, null,
                    problem.targetNode(), problem.targetBinding(),
                    problem.resources(), problem.cpu()));
            if (leg2 == null) continue;
            List<ByteAssignGraphEdge> joined = new ArrayList<>(leg1.edges());
            joined.addAll(leg2.edges());
            alternatives.add(ByteAssignGraphSolution.from(joined));
        }
        return alternatives;
    }

    private static int clobberScore(CpuClobber clobber) {
        int n = 0;
        if (clobber.isRegisterA()) n++;
        if (clobber.isRegisterX()) n++;
        if (clobber.isRegisterY()) n++;
        if (clobber.isRegisterZ()) n++;
        if (clobber.isFlagC()) n++;
        if (clobber.isFlagN()) n++;
        if (clobber.isFlagZ()) n++;
        if (clobber.isFlagV()) n++;
        return n;
    }

    private static final class Entry implements Comparable<Entry> {
        private final ResourceNode node;
        private final int bytes;
        private final double cycles;
        private final CpuClobber clobber;
        private final int heuristic;
        private final Entry parent;
        private final ByteAssignGraphEdge edgeFromParent;

        private Entry(ResourceNode node, int bytes, double cycles, CpuClobber clobber, int heuristic,
                      Entry parent, ByteAssignGraphEdge edgeFromParent) {
            this.node = node;
            this.bytes = bytes;
            this.cycles = cycles;
            this.clobber = clobber;
            this.heuristic = heuristic;
            this.parent = parent;
            this.edgeFromParent = edgeFromParent;
        }

        @Override
        public int compareTo(Entry other) {
            int cmp = Integer.compare(this.bytes + this.heuristic, other.bytes + other.heuristic);
            if (cmp != 0) return cmp;
            cmp = Double.compare(this.cycles, other.cycles);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(clobberScore(this.clobber), clobberScore(other.clobber));
            if (cmp != 0) return cmp;
            return this.node.compareTo(other.node);
        }
    }
}

