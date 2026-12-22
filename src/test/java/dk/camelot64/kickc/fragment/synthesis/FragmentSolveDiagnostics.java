package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdge;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.MachineState;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * CLI/test helper for verbose end-to-end fragment generator diagnostics.
 *
 * <p>Usage from a compiled test classpath:
 * <pre>{@code
 * java dk.camelot64.kickc.fragment.synthesis.FragmentSolveDiagnostics \
 *      "vbuaa=vbuxx" "vwuz1=vwuz1_plus_1"
 * }</pre>
 *
 * <p>The runner intentionally invokes {@link AsmFragmentTableGenerator#generate} rather than
 * constructing goals directly, so the reported path is the real facade → assignment/branch
 * dispatcher → goal builder → A* solver → lowerer flow used by production generation.
 */
public final class FragmentSolveDiagnostics {

    private FragmentSolveDiagnostics() {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: java " + FragmentSolveDiagnostics.class.getName()
                    + " \"fragment_signature\" [\"fragment_signature\" ...]");
            System.exit(2);
        }
        boolean ok = reportSignatures(Arrays.asList(args), TargetCpu.MOS6502, System.out);
        if (!ok) System.exit(1);
    }

    public static boolean reportSignatures(List<String> signatures, TargetCpu targetCpu, PrintStream out) {
        boolean allSolved = true;
        for (String signatureText : signatures) {
            if (!reportSignature(signatureText, targetCpu, out)) allSolved = false;
        }
        return allSolved;
    }

    public static boolean reportSignature(String signatureText, TargetCpu targetCpu, PrintStream out) {
        out.println("================================================================================");
        out.println("signature: " + signatureText);
        out.println("targetCpu: " + targetCpu);
        out.println();

        boolean previousOriginCapture = FragmentEdge.isThreadCaptureOriginEnabled();
        FragmentEdge.setThreadCaptureOrigin(true);
        long startedNanos = System.nanoTime();
        AsmFragmentTemplate template = null;
        RuntimeException failure = null;
        try {
            AsmFragmentSignature signature = AsmFragmentSignature.parse(signatureText);
            template = AsmFragmentTableGenerator.generate(signature, targetCpu);
        } catch (RuntimeException ex) {
            failure = ex;
        } finally {
            if (previousOriginCapture) {
                FragmentEdge.setThreadCaptureOrigin(true);
            } else {
                FragmentEdge.clearThreadCaptureOrigin();
            }
        }
        long elapsedNanos = System.nanoTime() - startedNanos;

        FragmentGoal goal = FragmentAStarSolver.lastGoal();
        FragmentAStarSolver.SolveStats stats = FragmentAStarSolver.generationStats();
        if (stats == null) stats = FragmentAStarSolver.lastStats();
        List<FragmentEdge> consideredEdges = FragmentAStarSolver.generationConsideredEdges();
        List<FragmentEdge> chosenEdges = FragmentAStarSolver.generationChosenEdges();

        out.printf(Locale.ROOT, "solveSeconds: %.6f%n", elapsedNanos / 1_000_000_000.0);
        if (stats != null) printStats(stats, consideredEdges, chosenEdges, out);
        out.println();

        printSourceRoute(chosenEdges, out);
        out.println();

        if (goal == null) {
            out.println("goalStart: <no FragmentGoal was built>");
            out.println("goalEnd:   <no FragmentGoal was built>");
        } else {
            printGoalReplay(goal, chosenEdges, out);
        }
        out.println();

        printAStarPath(chosenEdges, out);
        out.println();

        printConsideredEdges(consideredEdges, out);
        out.println();

        if (template != null) {
            out.println("fragmentAsm:");
            printIndented(template.getBody(), out);
        } else {
            out.println("fragmentAsm: <no template generated>");
        }

        if (failure != null) {
            out.println();
            out.println("failure: " + failure.getClass().getName() + ": " + failure.getMessage());
        }
        out.println();
        return template != null;
    }

    private static void printStats(
            FragmentAStarSolver.SolveStats stats,
            List<FragmentEdge> consideredEdges,
            List<FragmentEdge> chosenEdges,
            PrintStream out) {
        out.println("solveStats:");
        out.println("  goalKind: " + stats.kind());
        out.printf(Locale.ROOT, "  solverReportedSeconds: %.6f%n", stats.durationMillis() / 1000.0);
        out.println("  budgetExhausted: " + stats.budgetExhausted());
        out.println("  iterations: " + stats.iterations());
        out.println("  expanded: " + stats.expanded());
        out.println("  pruned: " + stats.pruned());
        out.println("  dominancePruned: " + stats.dominancePruned());
        out.println("  edgesConsideredEvaluated: " + stats.edgesEvaluated());
        out.println("  edgesConsideredUnique: " + consideredEdges.size());
        out.println("  edgesAccepted: " + stats.edgesAccepted());
        out.println("  edgesChosen: " + chosenEdges.size());
        out.println("  openRemaining: " + stats.openRemaining());
        out.println("  knownBestStates: " + stats.knownBestStates());
    }

    private static void printSourceRoute(List<FragmentEdge> chosenEdges, PrintStream out) {
        out.println("sourceRoute:");
        out.println("  01 AsmFragmentSignature.parse(signatureText)");
        out.println("  02 AsmFragmentTableGenerator.generate(signature, targetCpu)");
        out.println("  03 AsmFragmentAssignmentGenerator / AsmFragmentConditionalJumpGenerator dispatch");
        out.println("  04 FragmentGoalBuilder builds exact FragmentGoal");
        out.println("  05 FragmentAStarSolver.solve(goal)");
        out.println("  06 FragmentEdgeProvider + ValueProducerTable emit graph edges");
        out.println("  07 AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu)");
        if (!chosenEdges.isEmpty()) {
            out.println("  chosenEdgeSources:");
            for (int i = 0; i < chosenEdges.size(); i++) {
                FragmentEdge edge = chosenEdges.get(i);
                out.printf(Locale.ROOT, "    %02d %s @ %s | %s%n",
                        i + 1,
                        edge.origin().sourceFunction(),
                        edge.origin().sourceFile(),
                        edge.opsToString());
            }
        }
    }

    private static void printGoalReplay(FragmentGoal goal, List<FragmentEdge> chosenEdges, PrintStream out) {
        out.println("goal:");
        out.println("  kind: " + goal.kind());
        out.println("  bindings: " + goal.bindings());
        out.println("goalStart:");
        out.println("  " + goal.startState());

        MachineState state = goal.startState();
        if (chosenEdges.isEmpty()) {
            out.println("goalIntermediates: <none>");
        } else {
            out.println("goalIntermediates:");
            for (int i = 0; i < chosenEdges.size(); i++) {
                FragmentEdge edge = chosenEdges.get(i);
                boolean canTake = edge.canTake(state);
                MachineState next = canTake ? edge.apply(state) : state;
                out.printf(Locale.ROOT, "  %02d edge: %s%n", i + 1, edge.opsToString());
                out.printf(Locale.ROOT, "     source: %s @ %s%n", edge.origin().sourceFunction(), edge.origin().sourceFile());
                out.println("     canTakeFromPrevious: " + canTake);
                out.println("     state: " + next);
                state = next;
            }
        }

        out.println("goalEnd:");
        out.println("  required: " + goal.goalState());
        out.println("  actual:   " + state);
        out.println("  satisfied: " + state.satisfies(goal.goalState()));
    }

    private static void printAStarPath(List<FragmentEdge> chosenEdges, PrintStream out) {
        out.println("aStarChosenPath:");
        if (chosenEdges.isEmpty()) {
            out.println("  <empty path / no-op solve>");
            return;
        }
        int totalBytes = 0;
        double totalCycles = 0.0;
        for (int i = 0; i < chosenEdges.size(); i++) {
            FragmentEdge edge = chosenEdges.get(i);
            totalBytes += edge.bytes();
            totalCycles += edge.cycles();
            out.printf(Locale.ROOT,
                    "  %02d bytes=%d cycles=%.2f totalBytes=%d totalCycles=%.2f ops=%s%n",
                    i + 1,
                    edge.bytes(),
                    edge.cycles(),
                    totalBytes,
                    totalCycles,
                    edge.opsToString());
        }
    }

    private static void printConsideredEdges(List<FragmentEdge> consideredEdges, PrintStream out) {
        out.println("consideredEdgesUnique:");
        if (consideredEdges.isEmpty()) {
            out.println("  <none>");
            return;
        }
        for (int i = 0; i < consideredEdges.size(); i++) {
            FragmentEdge edge = consideredEdges.get(i);
            out.printf(Locale.ROOT, "  %03d %s%n", i + 1, edge.debugSummary());
        }
    }

    private static void printIndented(String text, PrintStream out) {
        if (text == null || text.isEmpty()) {
            out.println("  <empty>");
            return;
        }
        for (String line : text.split("\\R", -1)) {
            if (!line.isEmpty()) out.println("  " + line);
        }
    }
}


