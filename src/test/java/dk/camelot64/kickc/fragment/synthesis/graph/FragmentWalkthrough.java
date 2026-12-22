package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentSolutionLowerer;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver.Entry;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver.Poll;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver.Rejection;
import dk.camelot64.kickc.model.TargetCpu;

import javax.json.Json;
import javax.json.JsonArrayBuilder;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;

/** Shared recorder for the offline example and the local interactive guide. */
final class FragmentWalkthrough implements FragmentAStarSolver.Trace {
    private static final String SIGNATURE = "vbuxx=vbuyy";
    private static final TargetCpu CPU = TargetCpu.MOS6502;
    private static final FragmentGraphPolicy.Objective SIZE = FragmentGraphPolicy.Objective.SIZE;
    // Limit presentation data independently of the compiler's own expansion budget.
    private static final int MAX_EVENTS = 3000;
    private static final int QUEUE_ROWS = 8;

    static JsonObject example() {
        var request = (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse(SIGNATURE);
        try {
            // Use the ordinary dispatch and assignment visitor to obtain the exact goal for both runs.
            Objects.requireNonNull(AsmFragmentTableGenerator.generate(request, CPU), "Cannot generate " + request.getName());
            var goal = Objects.requireNonNull(FragmentAStarSolver.lastGoal());
            return Json.createObjectBuilder()
                    .add("cpu", CPU.name())
                    .add("signature", request.getName())
                    .add("left", request.getLValue().getName())
                    .add("right", request.getRValue().getName())
                    .add("kind", goal.kind().name())
                    .add("input", value(goal.startState(), ResourceNode.Y))
                    .add("target", value(goal.goalState(), ResourceNode.X))
                    .add("free", new FragmentWalkthrough(goal, CPU, SIZE, MAX_EVENTS).record(SIGNATURE, false))
                    .add("protected", new FragmentWalkthrough(goal, CPU, SIZE, MAX_EVENTS).record(SIGNATURE, true))
                    .build();
        } finally {
            FragmentAStarSolver.resetThreadDiagnostics();
        }
    }

    /** Run the table generator directly. A cache or platform override would hide the search. */
    static JsonObject solve(String signature, String cpuName, String objectiveName) {
        return solve(signature, cpuName, objectiveName, MAX_EVENTS);
    }

    static JsonObject solve(String signature, String cpuName, String objectiveName, int eventLimit) {
        if (eventLimit < 1) throw new IllegalArgumentException("The trace must include the start entry.");
        if (signature == null || signature.isBlank() || signature.length() > 512)
            throw new IllegalArgumentException("Enter a fragment signature of up to 512 characters.");
        var cpu = TargetCpu.valueOf(cpuName.toUpperCase(Locale.ROOT));
        var objective = FragmentGraphPolicy.Objective.valueOf(objectiveName.toUpperCase(Locale.ROOT));
        var request = FragmentDesignParser.parse(signature.strip());
        var name = request.getName();
        try {
            var template = AsmFragmentTableGenerator.generate(request, cpu);
            var result = Json.createObjectBuilder().add("signature", name).add("cpu", cpu.name())
                    .add("objective", objective.name()).add("parsed", request.getClass().getSimpleName());
            var goal = FragmentAStarSolver.lastGoal();
            if (goal == null) {
                result.add("run", Json.createObjectBuilder()
                        .add("status", template == null ? "UNSUPPORTED" : "DIRECT")
                        .add("assembly", template == null ? "" : template.getBody().strip()));
            } else {
                result.add("kind", goal.kind().name())
                        .add("start", goal.startState().toString()).add("target", goal.goalState().toString())
                        .add("run", new FragmentWalkthrough(goal, cpu, objective, eventLimit).record(name, false));
            }
            return result.build();
        } finally {
            FragmentAStarSolver.resetThreadDiagnostics();
        }
    }

    private final FragmentGoal goal;
    private final TargetCpu cpu;
    private final FragmentGraphPolicy.Objective objective;
    private final int eventLimit;
    private final JsonArrayBuilder entries = Json.createArrayBuilder();
    private final JsonArrayBuilder events = Json.createArrayBuilder();
    private final TreeSet<Entry> frontier;
    private Entry current;
    private Entry winner;
    private int count;

    private FragmentWalkthrough(FragmentGoal goal, TargetCpu cpu, FragmentGraphPolicy.Objective objective, int eventLimit) {
        this.goal = goal;
        this.cpu = cpu;
        this.objective = objective;
        this.eventLimit = eventLimit;
        this.frontier = new TreeSet<>(FragmentAStarSolver.queueOrder(objective));
    }

    private JsonObject record(String name, boolean protectA) {
        var policy = protectA ? FragmentGraphPolicy.withProtected(ResourceNode.A) : FragmentGraphPolicy.defaultPolicy();
        var solution = new FragmentAStarSolver().solve(goal, policy.optimizing(objective), this);
        var stats = FragmentAStarSolver.lastStats();
        boolean truncated = count > eventLimit;
        if (!truncated && frontier.size() != stats.openRemaining()) throw new IllegalStateException("Incomplete A* trace");
        var result = Json.createObjectBuilder()
                .add("entries", entries)
                .add("events", events)
                .add("truncated", truncated)
                .add("expanded", stats.expanded())
                .add("evaluated", stats.edgesEvaluated())
                .add("accepted", stats.edgesAccepted());
        if (solution == null)
            return result.add("status", stats.budgetExhausted() ? "LIMIT" : "EXHAUSTED").build();
        if (truncated) result.add("winnerPath", winnerPath());
        var body = AsmFragmentSolutionLowerer.lower(name, solution, cpu).getBody();
        return result.add("status", "SOLVED")
                .add("assembly", body.strip().replace("\r\n", "\n"))
                .add("bytes", solution.bytes())
                .add("cycles", solution.cycles())
                .build();
    }

    /** Preserve the final path separately, without inventing queue events after the recording stopped. */
    private JsonArrayBuilder winnerPath() {
        var path = new ArrayDeque<Entry>();
        for (Entry entry = winner; entry != null; entry = entry.parent) path.push(entry);
        var nodes = Json.createArrayBuilder();
        for (Entry entry : path) {
            var node = Json.createObjectBuilder()
                    .add("id", entry.seq)
                    .add("parent", entry.parent == null ? -1 : entry.parent.seq)
                    .add("g", entry.bytes)
                    .add("h", entry.h)
                    .add("cycles", entry.cycles)
                    .add("goal", entry.state.satisfies(goal.goalState()));
            if (entry.edgeFromParent != null) node.add("edge", describe(entry.edgeFromParent));
            nodes.add(node);
        }
        return nodes;
    }

    @Override
    public void queued(Entry entry) {
        if (++count > eventLimit) return;
        frontier.add(entry);
        var facts = Json.createObjectBuilder()
                .add("parent", entry.parent == null ? -1 : entry.parent.seq)
                .add("a", value(entry.state, ResourceNode.A))
                .add("x", value(entry.state, ResourceNode.X))
                .add("y", value(entry.state, ResourceNode.Y))
                .add("goal", entry.state.satisfies(goal.goalState()))
                .add("g", entry.bytes)
                .add("h", entry.h)
                .add("cycles", entry.cycles);
        facts.add("facts", entry.state.toString());
        entries.add(facts);
        event(entry.parent == null ? "START" : "QUEUE", entry, entry.edgeFromParent);
    }

    @Override
    public void polled(Entry entry, Poll result) {
        if (result == Poll.GOAL) winner = entry;
        if (++count > eventLimit) return;
        if (frontier.pollFirst() != entry) throw new IllegalStateException("Trace diverged from solver queue order");
        current = entry;
        event(result.name(), entry, null);
    }

    @Override
    public void rejected(FragmentEdge edge, Rejection reason) {
        if (++count > eventLimit) return;
        event(reason.name(), current, edge);
    }

    private void event(String action, Entry entry, FragmentEdge edge) {
        var queue = Json.createArrayBuilder();
        frontier.stream().limit(QUEUE_ROWS).forEach(item -> queue.add(item.seq));
        var event = Json.createObjectBuilder().add("action", action).add("id", entry.seq).add("queue", queue);
        if (frontier.size() > QUEUE_ROWS) event.add("remaining", frontier.size() - QUEUE_ROWS);
        if (edge != null) event.add("edge", describe(edge));
        events.add(event);
    }

    private JsonObjectBuilder describe(FragmentEdge edge) {
        // Preview each candidate with the same scratch layout convention as the final template.
        String asm = AsmFragmentSolutionLowerer.lowerBody(edge.microOps(), cpu, AsmFragmentSolutionLowerer.DEFAULT_SCRATCH_TOP);
        return Json.createObjectBuilder()
                .add("rule", edge.ruleName())
                .add("ops", edge.opsToString())
                .add("asm", asm.strip().replace("\r\n", "\n"))
                .add("bytes", edge.bytes())
                .add("cycles", edge.cycles());
    }

    private static String value(MachineState state, ResourceNode register) {
        var value = state.get(register);
        return value instanceof ValueSlot.Binding binding ? binding.name() : value.toString();
    }
}
