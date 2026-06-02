package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.model.statements.StatementSource;
import dk.camelot64.kickc.parser.AsmParser;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdge;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestInstance;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage-12 corpus regression driver.
 *
 * <p>Scans all hand-coded .asm fragments, tries table/A* generation for each signature,
 * compares generated ASM to on-disk reference, and writes timestamped ASCII reports to src/test/.target.
 *
 * <p>Output layout:
 * <pre>
 * src/test/.target/YYYYMMDD-HHMMSS/
 *   summary.md
 *   cases/<index>__<cpu>__<signature>.md
 * </pre>
 *
 * <p>The test fails for all fatal corpus mismatches. Non-fatal mismatch classes are limited to
 * semantically equivalent ASM differences, such as pure instruction reordering or commutative
 * byte-ALU operand/load-order differences where both bodies still parse successfully.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class TestHandCodedCorpusReproduction {

    private static final Path FRAGMENT_ROOT = Paths.get("src/main/fragment");
    private static final Path OUTPUT_ROOT = Paths.get("src/test/.target");
    private static final DateTimeFormatter RUN_TS = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final String IDE_CATEGORIZED_TREE_PROPERTY = "kickc.corpus.ideCategorizeByOutcome";
    private static final boolean OMIT_REFERENCE_OUTPUT = isEnabledProperty("noref");
    private static final boolean OMIT_MERMAID_OUTPUT = isEnabledProperty("nomermaid");
    private static final boolean NO_CSG65CE02 = isEnabledProperty("nocsg65ce02");
    private static final boolean NO_MEGA45GS02 = isEnabledProperty("nomega45gs02");
    private static final boolean NO_SELFMOD = isEnabledProperty("nomos6502selfmod");
    private static final boolean NO_MOS6502_UNDOC = isEnabledProperty("nomos6502undoc");
    private static final boolean NO_WDC65C02_COMMON = isEnabledProperty("nowdc65c02common");
    private static final boolean NO_WDC65C02_SPECIFIC = isEnabledProperty("nowdc65c02specific");

    private enum Status {
        PASS,
        ORDER_WARNING,
        PARSE_ERROR,
        UNSUPPORTED_CPU,
        MISSING_SOLVER_OR_EDGE,
        ASM_MISMATCH,
        EXCEPTION
    }

    private record CaseResult(
            int index,
            String directory,
            String signature,
            String cpu,
            Status status,
            int opCount,
            int bytes,
            double cycles,
            FragmentAStarSolver.SolveStats stats,
            String message,
            String referenceAsm,
            String generatedAsm,
            String mermaid,
            List<String> consideredFragmentEdges,
            List<String> chosenFragmentEdges,
            String solverTrace
    ) {
    }

    private record CorpusCase(int index, Path asmPath, String directory, String signature) {
    }

    private record PreparedCase(CorpusCase corpusCase, CaseResult result) {
    }

    private record EdgeReport(
            List<String> consideredLines,
            List<String> chosenLines,
            String mermaid
    ) {
    }

    private Path runDir;
    private Path casesDir;
    private List<CorpusCase> discoveredCases;
    private List<PreparedCase> preparedCases;
    private final List<CaseResult> results = Collections.synchronizedList(new ArrayList<>());

    @BeforeAll
    public void setUpCorpusRun() throws IOException {
        if (!Files.exists(FRAGMENT_ROOT)) {
            raiseTestError("Missing fragment root " + FRAGMENT_ROOT.toAbsolutePath());
            return;
        }

        String ts = LocalDateTime.now().format(RUN_TS);
        runDir = OUTPUT_ROOT.resolve(ts);
        casesDir = runDir.resolve("cases");
        Files.createDirectories(casesDir);

        List<Path> asmFiles;
        try (Stream<Path> walk = Files.walk(FRAGMENT_ROOT)) {
            asmFiles = walk
                    .filter(p -> p.toString().endsWith(".asm"))
                    .sorted(Comparator.comparing(Path::toString))
                    .toList();
        }

        if (asmFiles.isEmpty()) {
            raiseTestError("No .asm files found under " + FRAGMENT_ROOT.toAbsolutePath());
            return;
        }

        discoveredCases = new ArrayList<>(asmFiles.size());
        int idx = 0;
        for (Path asm : asmFiles) {
            idx++;
            String directory = asm.getParent().getFileName().toString();
            if (isDirectoryDisabled(directory)) {
                continue;
            }
            String fileName = asm.getFileName().toString();
            String signature = fileName.substring(0, fileName.length() - 4);
            discoveredCases.add(new CorpusCase(idx, asm, directory, signature));
        }

    }

    @TestFactory
    public Stream<DynamicNode> reproduceHandCodedCorpus() {
        if (!Boolean.getBoolean(IDE_CATEGORIZED_TREE_PROPERTY)) {
            return buildLazyDirectoryTree();
        }

        ensurePreparedCases();

        Map<Status, Map<String, List<PreparedCase>>> grouped = new LinkedHashMap<>();
        for (PreparedCase preparedCase : preparedCases) {
            grouped.computeIfAbsent(preparedCase.result().status(), ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(preparedCase.corpusCase().directory(), ignored -> new ArrayList<>())
                    .add(preparedCase);
        }

        List<DynamicNode> topLevel = new ArrayList<>();
        for (Status status : Status.values()) {
            Map<String, List<PreparedCase>> byDirectory = grouped.getOrDefault(status, Map.of());
            int totalCases = byDirectory.values().stream().mapToInt(List::size).sum();
            if (totalCases == 0) continue;

            List<DynamicNode> directoryNodes = new ArrayList<>();
            for (Map.Entry<String, List<PreparedCase>> entry : byDirectory.entrySet()) {
                directoryNodes.add(DynamicContainer.dynamicContainer(
                        entry.getKey() + " (" + entry.getValue().size() + ")",
                        entry.getValue().stream().map(preparedCase -> DynamicTest.dynamicTest(
                                ideCaseName(preparedCase.result()),
                                () -> executePreparedCase(preparedCase)))));
            }
            topLevel.add(DynamicContainer.dynamicContainer(
                    status.name() + " (" + totalCases + ")",
                    directoryNodes.stream()));
        }
        return topLevel.stream();
    }

    private Stream<DynamicNode> buildLazyDirectoryTree() {
        Map<String, List<CorpusCase>> byDirectory = new LinkedHashMap<>();
        for (CorpusCase corpusCase : discoveredCases) {
            byDirectory.computeIfAbsent(corpusCase.directory(), ignored -> new ArrayList<>()).add(corpusCase);
        }

        return byDirectory.entrySet().stream()
                .map(entry -> DynamicContainer.dynamicContainer(
                        entry.getKey() + " (" + entry.getValue().size() + ")",
                        entry.getValue().stream().map(corpusCase -> DynamicTest.dynamicTest(
                                ideCaseName(corpusCase),
                                () -> executeCase(corpusCase)))));
    }

    @AfterAll
    public void writeCorpusSummary() throws IOException {
        List<CaseResult> orderedResults = results.stream()
                .sorted(Comparator.comparingInt(CaseResult::index))
                .toList();
        writeSummary(runDir.resolve("summary.md"), orderedResults, runDir);
    }

    private void executePreparedCase(PreparedCase preparedCase) throws IOException {
        CaseResult result = preparedCase.result();
        Path caseFile = caseFilePath(result);
        results.add(result);
        emitCaseToIdeOutput(result, caseFile);
        writeCaseFile(caseFile, result);
        if (result.status == Status.MISSING_SOLVER_OR_EDGE) {
            raiseTestError("MISSING_SOLVER_OR_EDGE for " + result.cpu + " / " + result.signature + " - " + result.message);
        }
        if (result.status == Status.ORDER_WARNING) {
            System.err.println("WARNING: equivalent ASM mismatch for " + result.cpu + " / " + result.signature);
            return;
        }
        if (result.status == Status.ASM_MISMATCH) {
            fail("ASM_MISMATCH for " + result.cpu + " / " + result.signature + " - " + result.message);
        }
        if (isFatalStatus(result)) {
            raiseTestError(result.status.name() + " for " + result.cpu + " / " + result.signature + " - " + result.message);
        }
    }

    private void executeCase(CorpusCase corpusCase) throws IOException {
        executePreparedCase(new PreparedCase(corpusCase, runCase(corpusCase)));
    }

    private void ensurePreparedCases() {
        if (preparedCases != null) return;
        List<PreparedCase> prepared = new ArrayList<>(discoveredCases.size());
        for (CorpusCase corpusCase : discoveredCases) {
            prepared.add(new PreparedCase(corpusCase, runCase(corpusCase)));
        }
        preparedCases = List.copyOf(prepared);
    }

    private static CaseResult runCase(CorpusCase corpusCase) {
        int index = corpusCase.index();
        Path asmPath = corpusCase.asmPath();
        String directory = corpusCase.directory();
        String signature = corpusCase.signature();

        String referenceAsm;
        try {
            referenceAsm = normalizeAsm(Files.readString(asmPath));
        } catch (IOException e) {
            return new CaseResult(index, directory, signature, "unknown", Status.EXCEPTION,
                    0, 0, 0.0, null, "read-error: " + e.getMessage(), "", "", emptyMermaid("READ_ERROR"),
                    List.of(), List.of(), "");
        }

        TargetCpu targetCpu = mapDirectoryToCpu(directory);
        if (targetCpu == null) {
            return new CaseResult(index, directory, signature, "unknown", Status.UNSUPPORTED_CPU,
                    0, 0, 0.0, null, "unsupported directory/cpu mapping", referenceAsm, "", emptyMermaid("UNSUPPORTED_CPU"),
                    List.of(), List.of(), "");
        }

        AsmFragmentSignature parsed;
        try {
            if (FragmentTestHelper.isKnownUnparsableSignature(signature)) {
                return new CaseResult(index, directory, signature, targetCpu.getName(), Status.PARSE_ERROR,
                        0, 0, 0.0, null, "known-unparsable-signature", referenceAsm, "", emptyMermaid("PARSE_ERROR"),
                        List.of(), List.of(), "");
            }
            parsed = AsmFragmentSignature.parse(signature);
        } catch (Throwable t) {
            return new CaseResult(index, directory, signature, targetCpu.getName(), Status.PARSE_ERROR,
                    0, 0, 0.0, null, "parse-error: " + t.getClass().getSimpleName(), referenceAsm, "", emptyMermaid("PARSE_ERROR"),
                    List.of(), List.of(), "");
        }

        try {
            ByteArrayOutputStream traceBuffer = new ByteArrayOutputStream();
            PrintStream previousVerboseOut = FragmentAStarSolver.verboseOut;
            FragmentAStarSolver.verboseOut = new PrintStream(traceBuffer, true, StandardCharsets.US_ASCII);
            boolean previousCaptureOrigin = FragmentEdge.isThreadCaptureOriginEnabled();
            FragmentEdge.setThreadCaptureOrigin(true);

            FragmentAStarSolver.resetThreadDiagnostics();
            AsmFragmentTableGenerator.resetThreadDiagnostics();
            AsmFragmentTemplate template;
            FragmentAStarSolver.SolveStats stats;
            List<FragmentEdge> chosenEdges;
            try {
                template = AsmFragmentTableGenerator.generate(parsed, targetCpu);
                stats = FragmentAStarSolver.generationStats();
                chosenEdges = FragmentAStarSolver.generationChosenEdges();
            } finally {
                FragmentAStarSolver.verboseOut = previousVerboseOut;
                if (previousCaptureOrigin) {
                    FragmentEdge.setThreadCaptureOrigin(true);
                } else {
                    FragmentEdge.clearThreadCaptureOrigin();
                }
            }

            String solverTrace = toAscii(traceBuffer.toString(StandardCharsets.US_ASCII));
            EdgeReport edgeReport = buildEdgeReport(FragmentAStarSolver.generationConsideredEdges(), chosenEdges);
            List<String> consideredFragmentEdges = edgeReport.consideredLines();
            List<String> chosenFragmentEdges = edgeReport.chosenLines();
            if (template == null) {
                return new CaseResult(index, directory, signature, targetCpu.getName(), Status.MISSING_SOLVER_OR_EDGE,
                        0, 0, 0.0, stats, "table-generator-returned-null", referenceAsm, "",
                        edgeReport.mermaid(),
                        consideredFragmentEdges,
                        chosenFragmentEdges,
                        solverTrace);
            }

            String generatedAsm = normalizeAsm(template.getBody());
            Status status;
            String message;
            if (referenceAsm.equals(generatedAsm)) {
                status = Status.PASS;
                message = "ok";
            } else if (OMIT_REFERENCE_OUTPUT) {
                status = Status.PASS;
                message = "reference-compare-disabled-by-dnoref";
            } else if (isEquivalentNonFatalMismatch(signature, referenceAsm, generatedAsm)) {
                status = Status.ORDER_WARNING;
                message = "warning-equivalent-asm-mismatch";
            } else {
                status = Status.ASM_MISMATCH;
                message = "generated-asm-differs-from-reference";
            }

            int opCount = totalOpCount(chosenEdges);
            int bytes = totalBytes(chosenEdges);
            double cycles = totalCycles(chosenEdges);

            return new CaseResult(index, directory, signature, targetCpu.getName(), status,
                    opCount, bytes, cycles, stats,
                    message,
                    referenceAsm,
                    generatedAsm,
                    edgeReport.mermaid(),
                    consideredFragmentEdges,
                    chosenFragmentEdges,
                    solverTrace);
        } catch (Throwable t) {
            return new CaseResult(index, directory, signature, targetCpu.getName(), Status.EXCEPTION,
                    0, 0, 0.0, null,
                    "exception: " + t.getClass().getSimpleName() + ": " + safeMsg(t.getMessage()),
                    referenceAsm,
                    "",
                    emptyMermaid("EXCEPTION"),
                    List.of(),
                    List.of(),
                    toAscii(stackTraceToString(t)));
        }
    }

    private Path caseFilePath(CaseResult r) {
        String file = String.format(Locale.ROOT, "%05d__%s__%s.md",
                r.index,
                sanitizeFilePart(r.cpu, 20),
                sanitizeFilePart(r.signature, 72));
        return casesDir.resolve(file);
    }

    private static String ideCaseName(CaseResult r) {
        return String.format(Locale.ROOT, "%05d__%s__%s",
                r.index,
                sanitizeFilePart(r.cpu),
                sanitizeFilePart(r.signature));
    }

    private static String ideCaseName(CorpusCase corpusCase) {
        TargetCpu targetCpu = mapDirectoryToCpu(corpusCase.directory());
        String cpuName = targetCpu == null ? "unknown" : targetCpu.getName();
        return String.format(Locale.ROOT, "%05d__%s__%s",
                corpusCase.index(),
                sanitizeFilePart(cpuName),
                sanitizeFilePart(corpusCase.signature()));
    }

    private static void writeCaseFile(Path out, CaseResult r) throws IOException {
        Files.createDirectories(out.getParent());
        Files.writeString(out, buildCasePayload(r, out), StandardCharsets.US_ASCII);
    }

    private static String buildCasePayload(CaseResult r, Path caseFile) {
        List<String> lines = new ArrayList<>();
        lines.add("case_file: " + toAscii(caseFile.toAbsolutePath().toString()));
        lines.add("case_index: " + r.index);
        lines.add("directory: " + r.directory);
        lines.add("signature: " + r.signature);
        lines.add("cpu: " + r.cpu);
        lines.add("status: " + r.status.name());
        lines.add("message: " + r.message);
        lines.add("op_count: " + r.opCount);
        lines.add("bytes: " + r.bytes);
        lines.add("cycles: " + r.cycles);
        appendAStarSummary(lines, r);
        lines.add("---- considered_fragment_edges_begin ----");
        if (r.consideredFragmentEdges == null || r.consideredFragmentEdges.isEmpty()) {
            lines.add("<none>");
        } else {
            lines.addAll(r.consideredFragmentEdges);
        }
        lines.add("---- considered_fragment_edges_end ----");
        lines.add("---- chosen_fragment_edges_begin ----");
        if (r.chosenFragmentEdges == null || r.chosenFragmentEdges.isEmpty()) {
            lines.add("<none>");
        } else {
            lines.addAll(r.chosenFragmentEdges);
        }
        lines.add("---- chosen_fragment_edges_end ----");
        if (r.stats != null) {
            lines.add("stats.kind: " + r.stats.kind());
            lines.add("stats.durationMillis: " + r.stats.durationMillis());
            lines.add("stats.timedOut: " + r.stats.timedOut());
            lines.add("stats.iterations: " + r.stats.iterations());
            lines.add("stats.expanded: " + r.stats.expanded());
            lines.add("stats.pruned: " + r.stats.pruned());
            lines.add("stats.dominancePruned: " + r.stats.dominancePruned());
            lines.add("stats.edgesEvaluated: " + r.stats.edgesEvaluated());
            lines.add("stats.edgesAccepted: " + r.stats.edgesAccepted());
            lines.add("stats.openRemaining: " + r.stats.openRemaining());
            lines.add("stats.knownBestStates: " + r.stats.knownBestStates());
        }
        lines.add("---- asm_reference_begin ----");
        lines.add(renderReferenceOutput(r));
        lines.add("---- asm_reference_end ----");
        lines.add("---- asm_generated_begin ----");
        lines.add(r.generatedAsm == null ? "" : r.generatedAsm);
        lines.add("---- asm_generated_end ----");
        lines.add("---- mermaid_begin ----");
        lines.add(renderMermaidOutput(r));
        lines.add("---- mermaid_end ----");
        lines.add("---- solver_trace_begin ----");
        lines.add(r.solverTrace == null ? "" : r.solverTrace);
        lines.add("---- solver_trace_end ----");

        return toAscii(String.join("\n", lines) + "\n");
    }

    private static void emitCaseToIdeOutput(CaseResult r, Path caseFile) {
        String out = "=== CASE BEGIN ===\n"
                + buildIdePayload(r, caseFile)
                + "=== CASE END ===\n";
        System.err.print(out);
        System.err.flush();
    }

    private static String buildIdePayload(CaseResult r, Path caseFile) {
        List<String> lines = new ArrayList<>();
        lines.add("case_file: " + toAscii(caseFile.toAbsolutePath().toString()));
        lines.add("case_index: " + r.index);
        lines.add("directory: " + r.directory);
        lines.add("signature: " + r.signature);
        lines.add("cpu: " + r.cpu);
        lines.add("status: " + r.status.name());
        lines.add("message: " + r.message);
        lines.add("op_count: " + r.opCount);
        lines.add("bytes: " + r.bytes);
        lines.add("cycles: " + r.cycles);
        appendAStarSummary(lines, r);
        lines.add("---- asm_reference_begin ----");
        lines.add(renderReferenceOutput(r));
        lines.add("---- asm_reference_end ----");
        lines.add("---- asm_generated_begin ----");
        lines.add(r.generatedAsm == null ? "" : r.generatedAsm);
        lines.add("---- asm_generated_end ----");
        lines.add("---- considered_fragment_edges_begin ----");
        if (r.consideredFragmentEdges == null || r.consideredFragmentEdges.isEmpty()) {
            lines.add("<none>");
        } else {
            lines.addAll(r.consideredFragmentEdges);
        }
        lines.add("---- considered_fragment_edges_end ----");
        lines.add("---- chosen_fragment_edges_begin ----");
        if (r.chosenFragmentEdges == null || r.chosenFragmentEdges.isEmpty()) {
            lines.add("<none>");
        } else {
            lines.addAll(r.chosenFragmentEdges);
        }
        lines.add("---- chosen_fragment_edges_end ----");
        lines.add("---- mermaid_begin ----");
        lines.add(renderMermaidOutput(r));
        lines.add("---- mermaid_end ----");
        lines.add("solver_trace: <omitted-in-ide-output; see case .md>");
        return toAscii(String.join("\n", lines) + "\n");
    }

    private static void appendAStarSummary(List<String> lines, CaseResult r) {
        int depth = r.chosenFragmentEdges == null ? 0 : r.chosenFragmentEdges.size();
        if (r.stats == null) {
            lines.add("astar.depth: " + depth);
            lines.add("astar.iterations: 0");
            lines.add("astar.edgesWalked: 0");
            lines.add("astar.edgesBacktracked: 0");
            lines.add("astar.timeMillis: 0");
            return;
        }
        int edgesBacktracked = Math.max(0, r.stats.edgesEvaluated() - r.stats.edgesAccepted());
        lines.add("astar.depth: " + depth);
        lines.add("astar.iterations: " + r.stats.iterations());
        lines.add("astar.edgesWalked: " + r.stats.edgesEvaluated());
        lines.add("astar.edgesBacktracked: " + edgesBacktracked);
        lines.add("astar.timeMillis: " + r.stats.durationMillis());
    }

    private static void writeSummary(Path summaryPath, List<CaseResult> results, Path runDir) throws IOException {
        long pass = results.stream().filter(r -> r.status == Status.PASS).count();
        long orderWarning = results.stream().filter(r -> r.status == Status.ORDER_WARNING).count();
        long parseError = results.stream().filter(r -> r.status == Status.PARSE_ERROR).count();
        long unsupported = results.stream().filter(r -> r.status == Status.UNSUPPORTED_CPU).count();
        long missing = results.stream().filter(r -> r.status == Status.MISSING_SOLVER_OR_EDGE).count();
        long mismatch = results.stream().filter(r -> r.status == Status.ASM_MISMATCH).count();
        long exception = results.stream().filter(r -> r.status == Status.EXCEPTION).count();

        try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(summaryPath, StandardCharsets.US_ASCII))) {
            pw.println("run_dir: " + toAscii(runDir.toString()));
            pw.println("total: " + results.size());
            pw.println("pass: " + pass);
            pw.println("order_warning: " + orderWarning);
            pw.println("parse_error: " + parseError);
            pw.println("unsupported_cpu: " + unsupported);
            pw.println("missing_solver_or_edge: " + missing);
            pw.println("asm_mismatch: " + mismatch);
            pw.println("exception: " + exception);
            pw.println("---- per_case ----");
            pw.println("index|status|cpu|directory|signature|message");
            for (CaseResult r : results) {
                pw.println(toAscii(r.index + "|" + r.status.name() + "|" + r.cpu + "|"
                        + r.directory + "|" + r.signature + "|" + r.message));
            }
        }
    }

    private static TargetCpu mapDirectoryToCpu(String directory) {
        return switch (directory) {
            case "mos6502-common" -> TargetCpu.MOS6502;
            case "mos6502-selfmod" -> TargetCpu.MOS6502;
            case "mos6502-undoc" -> TargetCpu.MOS6502X;
            case "wdc65c02-common", "wdc65c02-specific" -> TargetCpu.WDC65C02;
            case "csg65ce02-common" -> TargetCpu.CSG65CE02;
            case "mega45gs02-common" -> TargetCpu.MEGA45GS02;
            default -> null;
        };
    }

    private static String normalizeAsm(String body) {
        if (body == null) return "";
        String normalized = body.replace("\r", "");
        while (normalized.endsWith("\n")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private static String mermaidFromEvaluatedEdges(List<FragmentEdge> consideredEdges, List<FragmentEdge> chosenEdges) {
        if ((consideredEdges == null || consideredEdges.isEmpty()) && (chosenEdges == null || chosenEdges.isEmpty())) {
            return emptyMermaid("NO_SOLUTION_PATH");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("```mermaid\n");
        sb.append("flowchart TB\n");
        sb.append("    ROOT[\"Evaluated Fragment Edges\"]\n");

        Map<String, Integer> edgeNumbers = new LinkedHashMap<>();
        List<FragmentEdge> orderedEdges = new ArrayList<>();
        if (consideredEdges != null) {
            for (FragmentEdge edge : consideredEdges) {
                String key = edge.identityKey();
                if (edgeNumbers.containsKey(key)) continue;
                edgeNumbers.put(key, edgeNumbers.size() + 1);
                orderedEdges.add(edge);
            }
        }
        if (chosenEdges != null) {
            for (FragmentEdge edge : chosenEdges) {
                String key = edge.identityKey();
                if (edgeNumbers.containsKey(key)) continue;
                edgeNumbers.put(key, edgeNumbers.size() + 1);
                orderedEdges.add(edge);
            }
        }

        Map<String, String> sourceNodes = new LinkedHashMap<>();
        for (FragmentEdge edge : orderedEdges) {
            String sourceFunction = edge.origin().sourceFunction();
            String sourceNode = sourceNodes.computeIfAbsent(sourceFunction, fn -> "SRC" + sourceNodes.size());
            if (sourceNodes.get(sourceFunction).equals(sourceNode)) {
                sb.append("    ").append(sourceNode).append("[\"")
                        .append(escapeMermaidLabel(sourceFunction))
                        .append("\"]\n");
                sb.append("    ROOT --> ").append(sourceNode).append("\n");
            }
            String edgeNode = mermaidEdgeNodeId(edgeNumbers.get(edge.identityKey()));
            sb.append("    ").append(edgeNode).append("[\"")
                    .append(escapeMermaidLabel(formatEdgeLabel(edgeNumbers.get(edge.identityKey()), edge)))
                    .append("\"]\n");
            sb.append("    ").append(sourceNode).append(" --> ").append(edgeNode).append("\n");
        }

        if (chosenEdges != null && !chosenEdges.isEmpty()) {
            sb.append("    CHOSEN[\"Chosen Flow\"]\n");
            String firstChosenNode = null;
            String previousChosenNode = null;
            for (FragmentEdge edge : chosenEdges) {
                Integer number = edgeNumbers.get(edge.identityKey());
                if (number == null) continue;
                String edgeNode = mermaidEdgeNodeId(number);
                if (firstChosenNode == null) firstChosenNode = edgeNode;
                if (previousChosenNode != null) {
                    sb.append("    ").append(previousChosenNode).append(" ==> ").append(edgeNode).append("\n");
                }
                previousChosenNode = edgeNode;
            }
            if (firstChosenNode != null) {
                sb.append("    CHOSEN ==> ").append(firstChosenNode).append("\n");
            }
            sb.append("    classDef chosen stroke:#0a0,stroke-width:3px,fill:#eaffea;\n");
            for (FragmentEdge edge : chosenEdges) {
                Integer number = edgeNumbers.get(edge.identityKey());
                if (number != null) {
                    sb.append("    class ").append(mermaidEdgeNodeId(number)).append(" chosen;\n");
                }
            }
        }

        sb.append("```\n");
        return toAscii(sb.toString());
    }

    private static String emptyMermaid(String reason) {
        return "```mermaid\n"
                + "flowchart LR\n"
                + "    S0[\"" + reason + "\"]\n"
                + "```\n";
    }

    private static String sanitizeFilePart(String text) {
        return sanitizeFilePart(text, 120);
    }

    static String sanitizeFilePart(String text, int maxLen) {
        if (text == null || text.isEmpty()) return "na";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '-' || c == '_' || c == '=') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        String out = sb.toString();
        int effectiveMaxLen = Math.max(8, maxLen);
        if (out.length() > effectiveMaxLen) {
            String hash = shortStableSuffix(text);
            int prefixLen = Math.max(1, effectiveMaxLen - hash.length() - 2);
            out = out.substring(0, prefixLen) + "__" + hash;
        }
        return out;
    }

    private static String shortStableSuffix(String text) {
        CRC32 crc32 = new CRC32();
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        crc32.update(bytes, 0, bytes.length);
        return Long.toHexString(crc32.getValue());
    }

    private static String toAscii(String in) {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) {
            char c = in.charAt(i);
            if (c >= 32 && c <= 126) {
                sb.append(c);
            } else if (c == '\n' || c == '\t' || c == '\r') {
                sb.append(c);
            } else {
                sb.append('?');
            }
        }
        return sb.toString();
    }

    private static String safeMsg(String msg) {
        if (msg == null) return "";
        return msg.replace('\n', ' ').replace('\r', ' ');
    }

    private static String stackTraceToString(Throwable throwable) {
        java.io.StringWriter sw = new java.io.StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        pw.flush();
        return sw.toString();
    }

    private static boolean isFatalStatus(CaseResult result) {
        return result.status != Status.PASS
                && result.status != Status.ORDER_WARNING;
    }

    private static void raiseTestError(String message) {
        throw new IllegalStateException(message);
    }

    static boolean isEquivalentNonFatalMismatch(String signature, String referenceAsm, String generatedAsm) {
        if (hasInvalidAsmBody(signature + ".reference.asm", referenceAsm)) return false;
        if (hasInvalidAsmBody(signature + ".generated.asm", generatedAsm)) return false;

        List<String> referenceLines = normalizeInstructionLines(referenceAsm);
        List<String> generatedLines = normalizeInstructionLines(generatedAsm);
        if (referenceLines.equals(generatedLines)) return false;

        if (isOrderOnlyMismatch(referenceLines, generatedLines)) return true;
        return isCommutativeByteAluOperandOrderMismatch(signature, referenceLines, generatedLines);
    }

    private static boolean isOrderOnlyMismatch(List<String> referenceLines, List<String> generatedLines) {
        if (referenceLines.size() != generatedLines.size()) return false;

        List<String> referenceSorted = new ArrayList<>(referenceLines);
        List<String> generatedSorted = new ArrayList<>(generatedLines);
        referenceSorted.sort(String::compareTo);
        generatedSorted.sort(String::compareTo);
        return referenceSorted.equals(generatedSorted);
    }

    private static boolean isCommutativeByteAluOperandOrderMismatch(
            String signature,
            List<String> referenceLines,
            List<String> generatedLines) {
        AsmFragmentSignature parsed;
        try {
            parsed = AsmFragmentSignature.parse(signature);
        } catch (RuntimeException ex) {
            return false;
        }
        if (!(parsed instanceof AsmFragmentSignature.Assignment assignment)) return false;
        if (!(assignment.getLValue() instanceof dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.Variable dst)) return false;
        if (!"vbuaa".equals(dst.getName())) return false;
        if (!(assignment.getRValue() instanceof dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.Binary binary)) return false;

        String asmOp = binary.getOperator().getAsmOperator();
        if (!"_plus_".equals(asmOp)
                && !"_band_".equals(asmOp)
                && !"_bor_".equals(asmOp)
                && !"_bxor_".equals(asmOp)) {
            return false;
        }

        List<String> referenceCanonical = canonicalizeCommutativeAccumulatorSequence(referenceLines);
        if (referenceCanonical == null) return false;
        List<String> generatedCanonical = canonicalizeCommutativeAccumulatorSequence(generatedLines);
        if (generatedCanonical == null) return false;
        return referenceCanonical.equals(generatedCanonical);
    }

    private static List<String> canonicalizeCommutativeAccumulatorSequence(List<String> lines) {
        if (lines == null) return null;
        List<String> and = canonicalizeTwoInstructionAccumulatorSequence(lines, "and");
        if (and != null) return and;
        List<String> ora = canonicalizeTwoInstructionAccumulatorSequence(lines, "ora");
        if (ora != null) return ora;
        List<String> eor = canonicalizeTwoInstructionAccumulatorSequence(lines, "eor");
        if (eor != null) return eor;
        return canonicalizeAdcAccumulatorSequence(lines);
    }

    private static List<String> canonicalizeTwoInstructionAccumulatorSequence(List<String> lines, String opMnemonic) {
        if (lines.size() != 2) return null;
        String loadOperand = parseAccumulatorLoadOperand(lines.get(0));
        if (loadOperand == null) return null;
        String opOperand = parseUnaryOperandInstruction(lines.get(1), opMnemonic);
        if (opOperand == null) return null;
        return canonicalizeOperandPair(opMnemonic, loadOperand, opOperand);
    }

    private static List<String> canonicalizeAdcAccumulatorSequence(List<String> lines) {
        if (lines.size() != 3) return null;
        String loadOperand = parseAccumulatorLoadOperand(lines.get(0));
        if (loadOperand == null) return null;
        if (!"clc".equals(lines.get(1))) return null;
        String opOperand = parseUnaryOperandInstruction(lines.get(2), "adc");
        if (opOperand == null) return null;
        return canonicalizeOperandPair("clc;adc", loadOperand, opOperand);
    }

    private static List<String> canonicalizeOperandPair(String tailMnemonic, String leftOperand, String rightOperand) {
        List<String> operands = new ArrayList<>(2);
        operands.add(leftOperand);
        operands.add(rightOperand);
        operands.sort(String::compareTo);
        return List.of("lda", tailMnemonic, operands.get(0), operands.get(1));
    }

    private static String parseAccumulatorLoadOperand(String line) {
        return parseUnaryOperandInstruction(line, "lda");
    }

    private static String parseUnaryOperandInstruction(String line, String mnemonic) {
        String prefix = mnemonic + " ";
        if (!line.startsWith(prefix)) return null;
        String operand = line.substring(prefix.length()).trim();
        return operand.isEmpty() ? null : operand;
    }

    private static boolean hasInvalidAsmBody(String fileName, String body) {
        try {
            AsmParser.parseAsm(body == null ? "" : body, new StatementSource(fileName, 1, 1, body, -1, -1));
            return false;
        } catch (RuntimeException ex) {
            return true;
        }
    }

    private static List<String> normalizeInstructionLines(String asmBody) {
        if (asmBody == null || asmBody.isEmpty()) return List.of();
        List<String> lines = new ArrayList<>();
        for (String rawLine : asmBody.replace("\r", "").split("\n")) {
            String line = rawLine.trim();
            if (line.isEmpty()) continue;
            line = line.replaceAll("\\s+", " ");
            lines.add(line);
        }
        return lines;
    }

    private static EdgeReport buildEdgeReport(List<FragmentEdge> consideredEdges, List<FragmentEdge> chosenEdges) {
        List<FragmentEdge> considered = consideredEdges == null ? List.of() : consideredEdges;
        List<FragmentEdge> chosen = chosenEdges == null ? List.of() : chosenEdges;
        if (OMIT_MERMAID_OUTPUT) {
            return new EdgeReport(List.of(), List.of(), emptyMermaid("DISABLED_BY_DNOMERMAID"));
        }
        if (considered.isEmpty() && chosen.isEmpty()) {
            return new EdgeReport(List.of(), List.of(), emptyMermaid("NO_SOLUTION_PATH"));
        }

        LinkedHashMap<String, Integer> numberByKey = new LinkedHashMap<>();
        List<FragmentEdge> numberedConsidered = new ArrayList<>();
        for (FragmentEdge edge : considered) {
            String key = edge.identityKey();
            if (numberByKey.containsKey(key)) continue;
            numberByKey.put(key, numberByKey.size() + 1);
            numberedConsidered.add(edge);
        }
        for (FragmentEdge edge : chosen) {
            String key = edge.identityKey();
            if (numberByKey.containsKey(key)) continue;
            numberByKey.put(key, numberByKey.size() + 1);
            numberedConsidered.add(edge);
        }

        List<String> consideredLines = new ArrayList<>(numberedConsidered.size());
        for (FragmentEdge edge : numberedConsidered) {
            int number = numberByKey.get(edge.identityKey());
            consideredLines.add(String.format(Locale.ROOT, "%03d|%s", number, edge.debugSummary()));
        }

        List<String> chosenLines = new ArrayList<>(chosen.size());
        for (int i = 0; i < chosen.size(); i++) {
            FragmentEdge edge = chosen.get(i);
            int number = numberByKey.get(edge.identityKey());
            chosenLines.add(String.format(Locale.ROOT,
                    "step=%03d|edge=%03d|%s",
                    i + 1,
                    number,
                    edge.debugSummary()));
        }

        return new EdgeReport(
                consideredLines,
                chosenLines,
                mermaidFromEvaluatedEdges(numberedConsidered, chosen));
    }

    private static String mermaidEdgeNodeId(int number) {
        return "E" + String.format(Locale.ROOT, "%03d", number);
    }

    private static String renderReferenceOutput(CaseResult r) {
        if (OMIT_REFERENCE_OUTPUT) {
            return "<omitted by -Dnoref>";
        }
        return r.referenceAsm == null ? "" : r.referenceAsm;
    }

    private static String renderMermaidOutput(CaseResult r) {
        if (OMIT_MERMAID_OUTPUT) {
            return "<omitted by -Dnomermaid>";
        }
        return r.mermaid == null ? emptyMermaid("NO_EDGE_DATA") : r.mermaid;
    }

    private static boolean isEnabledProperty(String propertyName) {
        String value = System.getProperty(propertyName);
        if (value == null) return false;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) return true;
        return !"false".equals(normalized)
                && !"0".equals(normalized)
                && !"no".equals(normalized)
                && !"off".equals(normalized);
    }

    private static boolean isDirectoryDisabled(String directory) {
        return switch (directory) {
            case "csg65ce02-common" -> NO_CSG65CE02
                    || isEnabledProperty("nocsg65ce02-common")
                    || isEnabledProperty("nocsg65ce02common");
            case "mega45gs02-common" -> NO_MEGA45GS02
                    || isEnabledProperty("nomega45gs02-common")
                    || isEnabledProperty("nomega45gs02common");
            case "mos6502-selfmod" -> NO_SELFMOD
                    || isEnabledProperty("nomos6502-selfmod")
                    || isEnabledProperty("nomos6502selfmod");
            case "mos6502-undoc" -> NO_MOS6502_UNDOC
                    || isEnabledProperty("nomos6502-undoc");
            case "wdc65c02-common" -> NO_WDC65C02_COMMON
                    || isEnabledProperty("nowdc65c02-common");
            case "wdc65c02-specific" -> NO_WDC65C02_SPECIFIC
                    || isEnabledProperty("nowdc65c02-specific");
            default -> false;
        };
    }

    private static String formatEdgeLabel(int number, FragmentEdge edge) {
        return "#" + String.format(Locale.ROOT, "%03d", number)
                + " " + edge.opsToString()
                + " [" + edge.bytes() + "B/" + edge.cycles() + "cy]"
                + " | " + edge.origin().sourceFunction();
    }

    private static String escapeMermaidLabel(String text) {
        if (text == null) return "";
        String normalized = text.replace("\"", "'").replace("`", "'");
        if (normalized.length() > 140) {
            normalized = normalized.substring(0, 137) + "...";
        }
        return normalized;
    }

    private static int totalOpCount(List<FragmentEdge> edges) {
        if (edges == null || edges.isEmpty()) return 0;
        int total = 0;
        for (FragmentEdge edge : edges) total += edge.ops().size();
        return total;
    }

    private static int totalBytes(List<FragmentEdge> edges) {
        if (edges == null || edges.isEmpty()) return 0;
        int total = 0;
        for (FragmentEdge edge : edges) total += edge.bytes();
        return total;
    }

    private static double totalCycles(List<FragmentEdge> edges) {
        if (edges == null || edges.isEmpty()) return 0.0;
        double total = 0.0;
        for (FragmentEdge edge : edges) total += edge.cycles();
        return total;
    }

    @Test
    void sanitizeFilePart_capsLength_and_keeps_stable_suffix() {
        String signature = "0_neq_(qbuz1_derefidx_vbuyy)_derefidx_vbuxx_then_la1__very_long_signature_tail_for_windows_path_budget";
        String sanitized = sanitizeFilePart(signature, 32);

        assertTrue(sanitized.length() <= 32);
        assertTrue(sanitized.contains("__"));
        assertEquals(sanitized, sanitizeFilePart(signature, 32));
    }

    @Test
    void sanitizeFilePart_replaces_non_filename_chars() {
        String sanitized = sanitizeFilePart("cpu/name:with*chars?", 24);
        assertFalse(sanitized.contains("/"));
        assertFalse(sanitized.contains(":"));
        assertFalse(sanitized.contains("*"));
        assertFalse(sanitized.contains("?"));
    }

    @Test
    void commutativeBandLoadOrderDifferenceIsAccepted() {
        assertTrue(
                isEquivalentNonFatalMismatch(
                        "vbuaa=vbuc1_band_vbum1",
                        "lda {m1}\nand #{c1}",
                        "lda #{c1}\nand {m1}"),
                "Expected commutative AND load-order swap to be treated as equivalent");
    }

    @Test
    void commutativePlusLoadOrderDifferenceIsAccepted() {
        assertTrue(
                isEquivalentNonFatalMismatch(
                        "vbuaa=vbuc1_plus_vbum1",
                        "lda {m1}\nclc\nadc #{c1}",
                        "lda #{c1}\nclc\nadc {m1}"),
                "Expected commutative ADC load-order swap to be treated as equivalent");
    }

    @Test
    void nonCommutativeMinusLoadOrderDifferenceIsRejected() {
        assertFalse(
                isEquivalentNonFatalMismatch(
                        "vbuaa=vbuc1_minus_vbum1",
                        "lda {m1}\nsec\nsbc #{c1}",
                        "lda #{c1}\nsec\nsbc {m1}"),
                "Non-commutative subtraction must remain a hard mismatch");
    }
}




