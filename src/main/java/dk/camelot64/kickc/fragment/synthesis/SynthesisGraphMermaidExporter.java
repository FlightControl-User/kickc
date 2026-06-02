package dk.camelot64.kickc.fragment.synthesis;

import java.util.*;

/**
 * Generates a Mermaid {@code flowchart TD} diagram for the synthesis subgraph
 * reachable from a given root signature.
 *
 * <p>Nodes represent fragment signatures; edges represent synthesis-rule dependencies
 * (a node needs its sub-signature(s) to be synthesised first).
 *
 * <p>Rendering: paste the returned string into any Markdown viewer or
 * <a href="https://mermaid.live">https://mermaid.live</a>.
 *
 * <p>Node shapes:
 * <ul>
 *   <li><b>Pink stadium</b>  – the root (target) fragment</li>
 *   <li><b>Rectangle</b>     – loaded directly from a {@code .asm} file</li>
 *   <li><b>Rounded rect</b>  – successfully synthesized from sub-fragments</li>
 *   <li><b>Hexagon</b>       – no solution found</li>
 * </ul>
 */
public class SynthesisGraphMermaidExporter {

    /** Maximum number of graph nodes rendered before the diagram is truncated. */
    private static final int MAX_NODES = 150;

    private SynthesisGraphMermaidExporter() {}

    /**
     * Builds a Mermaid flowchart for the synthesis subgraph rooted at {@code rootSignature}.
     *
     * @param graph         the full synthesis graph (from {@link AsmFragmentTemplateSynthesizer#getSynthesisGraph()})
     * @param rootSignature the fragment signature to start from
     * @return a string containing a fenced {@code ```mermaid} code block, ready to embed in Markdown
     */
    public static String toMermaid(Map<String, AsmFragmentSynthesis> graph, String rootSignature) {
        if (!graph.containsKey(rootSignature)) {
            return "```mermaid\nflowchart TD\n    noresult[\"" + escMd(rootSignature) + "\\n(not in graph)\"]\n```\n";
        }

        // BFS – collect nodes in visitation order
        Map<String, Integer> nodeIds    = new LinkedHashMap<>();
        List<int[]>          edgeIds    = new ArrayList<>();   // [fromId, toId]
        List<String>         edgeLabels = new ArrayList<>();

        Queue<String> bfsQueue = new ArrayDeque<>();
        nodeIds.put(rootSignature, 0);
        bfsQueue.add(rootSignature);

        while (!bfsQueue.isEmpty() && nodeIds.size() < MAX_NODES) {
            String sig  = bfsQueue.poll();
            AsmFragmentSynthesis node = graph.get(sig);
            if (node == null) continue;
            int fromId = nodeIds.get(sig);

            for (AsmFragmentSynthesis.SynthesisOption option : node.getSynthesisOptions()) {
                String ruleName = abbreviate(option.getRule().toString(), 35);
                for (String subSig : option.getSubSignatures()) {
                    if (!nodeIds.containsKey(subSig)) {
                        nodeIds.put(subSig, nodeIds.size());
                        if (nodeIds.size() < MAX_NODES) bfsQueue.add(subSig);
                    }
                    int toId = nodeIds.get(subSig);
                    edgeIds.add(new int[]{fromId, toId});
                    edgeLabels.add(ruleName);
                }
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("```mermaid\nflowchart TD\n");

        // ── Node definitions ──────────────────────────────────────────────
        for (Map.Entry<String, Integer> entry : nodeIds.entrySet()) {
            String sig  = entry.getKey();
            int    id   = entry.getValue();
            AsmFragmentSynthesis node = graph.get(sig);

            String sigLabel  = abbreviate(sig, 52);
            String statusLbl = statusLabel(node);
            String fullLabel = "\"" + escMermaid(sigLabel) + "\\n" + statusLbl + "\"";

            // shape: root=stadium, file=rectangle, synthesized=rounded, unsolvable=hexagon
            String shape;
            if (id == 0)                                                  shape = "([" + fullLabel + "])";
            else if (node != null && !node.getFileTemplates().isEmpty())  shape = "[" + fullLabel + "]";
            else if (node != null && !node.getBestTemplates().isEmpty())  shape = "(" + fullLabel + ")";
            else                                                           shape = "{{" + fullLabel + "}}";

            sb.append("    n").append(id).append(shape).append("\n");
        }

        // ── Styles ────────────────────────────────────────────────────────
        sb.append("    style n0 fill:#f8c,stroke:#c06,stroke-width:3px\n");

        // ── Edges (deduplicated) ──────────────────────────────────────────
        Set<String> seenEdges = new LinkedHashSet<>();
        for (int i = 0; i < edgeIds.size(); i++) {
            int[]  e   = edgeIds.get(i);
            String lbl = edgeLabels.get(i);
            String key = e[0] + "->" + e[1] + ":" + lbl;
            if (seenEdges.add(key)) {
                sb.append("    n").append(e[0])
                  .append(" -->|\"").append(escMermaid(lbl)).append("\"| ")
                  .append("n").append(e[1]).append("\n");
            }
        }

        // ── Truncation notice ─────────────────────────────────────────────
        if (nodeIds.size() >= MAX_NODES) {
            sb.append("    trunc([\"⚠ truncated – showing ").append(MAX_NODES)
              .append(" of ").append(graph.size()).append(" total nodes\"])\n");
        }

        sb.append("```\n");
        return sb.toString();
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private static String statusLabel(AsmFragmentSynthesis node) {
        if (node == null)                            return "?";
        if (!node.getFileTemplates().isEmpty())      return "\uD83D\uDCC1 file";      // 📁
        if (!node.getBestTemplates().isEmpty())      return "\u2713 synthesized";     // ✓
        return "\u2717 no solution";                                                   // ✗
    }

    private static String abbreviate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 1) + "\u2026";      // …
    }

    /**
     * Escape characters that have special meaning inside a Mermaid label string.
     * Mermaid uses HTML-entity notation for a small set of chars.
     */
    private static String escMermaid(String s) {
        return s.replace("\"", "#quot;")
                .replace("<",  "#lt;")
                .replace(">",  "#gt;")
                .replace("{",  "#123;")
                .replace("}",  "#125;");
    }

    /** Escape for the surrounding Markdown (used only in the fallback no-graph message). */
    private static String escMd(String s) {
        return s.replace("\"", "&quot;");
    }
}

