package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdge;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CLI probe for graph-solver edge relevance.
 *
 * <p>Usage:
 * <pre>
 *   java ... dk.camelot64.kickc.fragment.synthesis.FragmentEdgeRelevanceProbe "vbuxx=vbuaa"
 *   java ... dk.camelot64.kickc.fragment.synthesis.FragmentEdgeRelevanceProbe "vbuxx=vbuaa" mos6502x
 * </pre>
 */
public final class FragmentEdgeRelevanceProbe {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("[A-Za-z][A-Za-z0-9_]*");

    private FragmentEdgeRelevanceProbe() {
    }

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Usage: FragmentEdgeRelevanceProbe <fragment-signature> [target-cpu]");
            System.err.println("Example: FragmentEdgeRelevanceProbe \"vbuxx=vbuxx_plus_1\" mos6502");
            System.exit(2);
            return;
        }

        String signature = args[0];
        TargetCpu cpu = args.length == 2 ? parseCpu(args[1]) : TargetCpu.MOS6502;
        Analysis analysis = analyze(signature, cpu);
        render(analysis, System.out);

        if (!analysis.generatedTemplate()) {
            System.exit(1);
        }
    }

    static Analysis analyze(String signature, TargetCpu targetCpu) {
        FragmentAStarSolver.resetThreadDiagnostics();
        FragmentEdge.setThreadCaptureOrigin(true);
        try {
            AsmFragmentSignature parsedSignature = AsmFragmentSignature.parse(signature);
            AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(parsedSignature, targetCpu);

            List<FragmentEdge> considered = FragmentAStarSolver.generationConsideredEdges();
            List<FragmentEdge> chosen = FragmentAStarSolver.generationChosenEdges();
            FragmentAStarSolver.SolveStats stats = FragmentAStarSolver.generationStats();

            String body = template == null ? null : template.getBody();
            return new Analysis(signature, targetCpu, template != null, body, considered, chosen, stats);
        } finally {
            FragmentEdge.clearThreadCaptureOrigin();
        }
    }

    static void render(Analysis analysis, PrintStream out) {
        out.println("Fragment edge relevance probe");
        out.println("signature : " + analysis.signature());
        out.println("cpu       : " + analysis.targetCpu().getName());
        out.println("generated : " + analysis.generatedTemplate());

        if (!analysis.generatedTemplate()) {
            out.println("No template generated for this signature (no graph-edge listing available).");
            return;
        }

        if (analysis.stats() != null) {
            out.println("goal kind : " + analysis.stats().kind());
            out.println("stats     : edgesEvaluated=" + analysis.stats().edgesEvaluated()
                    + " edgesAccepted=" + analysis.stats().edgesAccepted()
                    + " expanded=" + analysis.stats().expanded()
                    + " budgetExhausted=" + analysis.stats().budgetExhausted());
        }

        out.println("considered edges: " + analysis.consideredEdges().size());
        out.println("chosen edges    : " + analysis.chosenEdges().size());
        out.println();

        for (String line : renderEdgeRelevanceLines(
                analysis.signature(),
                analysis.consideredEdges(),
                analysis.chosenEdges(),
                analysis.stats(),
                true)) {
            out.println(line);
        }
    }

    /**
     * Renders the probe-style edge-relevance listing as a list of ASCII lines.
     *
     * @param signature        fragment signature, used for token-hit annotation in the {@code why} field
     * @param consideredEdges  edges evaluated by A*
     * @param chosenEdges      edges on the final A* solution path
     * @param stats            solver stats (may be {@code null}); used for the {@code goal kind} suffix in {@code why}
     * @param sortChosenFirst  when {@code true}, mirror the CLI probe ordering (CHOSEN first, then by ops string);
     *                         when {@code false}, preserve the A* evaluation order of {@code consideredEdges}
     *                         followed by any chosen edges not in the considered list
     */
    public static List<String> renderEdgeRelevanceLines(
            String signature,
            List<FragmentEdge> consideredEdges,
            List<FragmentEdge> chosenEdges,
            FragmentAStarSolver.SolveStats stats,
            boolean sortChosenFirst) {
        List<FragmentEdge> safeConsidered = consideredEdges == null ? List.of() : consideredEdges;
        List<FragmentEdge> safeChosen = chosenEdges == null ? List.of() : chosenEdges;

        Set<String> chosenKeys = new LinkedHashSet<>();
        for (FragmentEdge edge : safeChosen) {
            chosenKeys.add(edge.identityKey());
        }
        Set<String> signatureTokens = extractTokens(signature == null ? "" : signature);

        List<FragmentEdge> ordered = new ArrayList<>();
        Set<String> seenKeys = new LinkedHashSet<>();
        for (FragmentEdge edge : safeConsidered) {
            if (seenKeys.add(edge.identityKey())) ordered.add(edge);
        }
        for (FragmentEdge edge : safeChosen) {
            if (seenKeys.add(edge.identityKey())) ordered.add(edge);
        }
        if (sortChosenFirst) {
            ordered.sort(Comparator
                    .comparing((FragmentEdge e) -> !chosenKeys.contains(e.identityKey()))
                    .thenComparing(FragmentEdge::opsToString));
        }

        List<String> lines = new ArrayList<>();
        int i = 1;
        for (FragmentEdge edge : ordered) {
            boolean chosen = chosenKeys.contains(edge.identityKey());
            Set<String> tokenHits = findTokenHits(edge.opsToString(), signatureTokens);
            lines.add(String.format(Locale.ROOT,
                    "[%03d] %s  bytes=%d  cycles=%.1f",
                    i++,
                    chosen ? "CHOSEN" : "CANDIDATE",
                    edge.bytes(),
                    edge.cycles()));
            lines.add("  ops   : " + edge.opsToString());
            lines.add("  rule  : " + edge.ruleName());
            lines.add("  src   : " + edge.origin().sourceFunction() + " (" + edge.origin().sourceFile() + ")");
            lines.add("  why   : " + buildWhy(chosen, edge, stats, tokenHits));
        }
        return lines;
    }

    private static String buildWhy(
            boolean chosen,
            FragmentEdge edge,
            FragmentAStarSolver.SolveStats stats,
            Set<String> tokenHits) {
        StringBuilder why = new StringBuilder();

        if (chosen) {
            why.append("selected by A* for the final solution path");
        } else {
            why.append("generated as a relevant candidate by ")
                    .append(edge.origin().sourceFunction())
                    .append(" and evaluated by A*");
        }

        if (stats != null && stats.kind() != null) {
            why.append(" for goal kind ").append(stats.kind());
        }

        if (!tokenHits.isEmpty()) {
            why.append("; edge ops reference signature token(s) ").append(tokenHits);
        }

        return why.toString();
    }

    private static Set<String> findTokenHits(String text, Set<String> tokens) {
        Set<String> hits = new LinkedHashSet<>();
        String lower = text.toLowerCase(Locale.ROOT);
        for (String token : tokens) {
            if (token.length() < 2) continue;
            if (lower.contains(token.toLowerCase(Locale.ROOT))) {
                hits.add(token);
            }
        }
        return hits;
    }

    private static Set<String> extractTokens(String signature) {
        Set<String> tokens = new LinkedHashSet<>();
        Matcher matcher = TOKEN_PATTERN.matcher(signature);
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        return tokens;
    }

    private static TargetCpu parseCpu(String cpuName) {
        for (TargetCpu value : TargetCpu.values()) {
            if (value.getName().equalsIgnoreCase(cpuName) || value.name().equalsIgnoreCase(cpuName)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown CPU '" + cpuName + "'. Example values: mos6502, mos6502x, wdc65c02");
    }

    record Analysis(
            String signature,
            TargetCpu targetCpu,
            boolean generatedTemplate,
            String templateBody,
            List<FragmentEdge> consideredEdges,
            List<FragmentEdge> chosenEdges,
            FragmentAStarSolver.SolveStats stats) {
    }
}
