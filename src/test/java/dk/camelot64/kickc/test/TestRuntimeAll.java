package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import dk.camelot64.kickc.FileNameUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs all runtime test cases in one batch across all four compiler modes:
 * <ul>
 *   <li><b>None</b>      — uplift disabled, coalesce disabled</li>
 *   <li><b>Normal</b>    — uplift disabled, default coalesce behaviour</li>
 *   <li><b>Coalesced</b> — uplift disabled, zero-page coalesce enabled</li>
 *   <li><b>Uplifted</b>  — uplift enabled,  zero-page coalesce enabled</li>
 * </ul>
 *
 * <p>Each {@code @Test} case (inherited via {@link TestRuntimeAllTests}) is executed
 * with one compile per mode and multiple runtime executions per mode
 * (default: 5 runs), in the order listed above,
 * inside a single test-suite run.
 * The active mode is tracked via {@link #activeMode} and its
 * {@link RuntimeTestMode} hooks are delegated automatically.
 */
public abstract class TestRuntimeAll extends TestRuntimeBase {

    private static String currentSuiteJobName = "testruntimeall";
    private static String currentSuiteDisplayName = "TestRuntimeAll";

    private static final List<String> MODE_ORDER = List.of(
            "runtimenone",
            "runtimenormal",
            "runtimecoalesced",
            "runtimeuplifted"
    );

    private static final Map<String, String> MODE_LABELS = Map.of(
            "runtimenone", "none",
            "runtimenormal", "normal",
            "runtimecoalesced", "coalesced",
            "runtimeuplifted", "uplifted"
    );

    /** Ignore the first 4 chars per .result line (typically hex row addresses). */
    private static final String RESULT_IGNORE_PREFIX_REGEX = "^.{4}";
    /** Ignore embedded absolute addresses like $0ABC (eg. in segment headers). */
    private static final String RESULT_IGNORE_ABS_ADDR_REGEX = "\\$[0-9A-Fa-f]{1,4}";

    private static final Map<String, ModeMetrics> MODE_METRICS = new LinkedHashMap<>();
    private static final Map<String, Map<String, ModeMetrics>> SOURCE_MODE_METRICS = new LinkedHashMap<>();
    private static final Map<String, Map<String, ItemModeDetails>> SOURCE_MODE_DETAILS = new LinkedHashMap<>();
    private static final int MEASUREMENT_WIDTH = 19;
    private static final int MODE_WIDTH = 12;

    static {
        for (String mode : MODE_ORDER) {
            MODE_METRICS.put(mode, new ModeMetrics());
        }
    }

    /** Ordered list of all four modes executed per test case. */
    private static final List<RuntimeTestMode> ALL_MODES = List.of(
            new RuntimeTestMode() {
                @Override public void configureCompiler(Compiler c)  { TestRuntimeNone.configureNoneCompiler(c); }
                @Override public String compilerModeDescription()     { return "[" + suiteModePrefix() + "/none] uplift disabled, coalesce disabled"; }
                @Override public String runtimeArtifactTag()          { return "runtimenone"; }
            },
            new RuntimeTestMode() {
                @Override public void configureCompiler(Compiler c)  { TestRuntimeNormal.configureNormalCompiler(c); }
                @Override public String compilerModeDescription()     { return "[" + suiteModePrefix() + "/normal] uplift disabled, normal coalesce behavior"; }
                @Override public String runtimeArtifactTag()          { return "runtimenormal"; }
            },
            new RuntimeTestMode() {
                @Override public void configureCompiler(Compiler c)  { TestRuntimeCoalesced.configureCoalescedCompiler(c); }
                @Override public String compilerModeDescription()     { return "[" + suiteModePrefix() + "/coalesced] uplift disabled, zero-page coalesce enabled"; }
                @Override public String runtimeArtifactTag()          { return "runtimecoalesced"; }
            },
            new RuntimeTestMode() {
                @Override public void configureCompiler(Compiler c)  { TestRuntimeUplifted.configureUpliftedCompiler(c); }
                @Override public String compilerModeDescription()     { return "[" + suiteModePrefix() + "/uplifted] uplift enabled, zero-page coalesce enabled"; }
                @Override public String runtimeArtifactTag()          { return "runtimeuplifted"; }
            }
    );

    /** The mode currently being executed; drives the five hook overrides below. */
    private RuntimeTestMode activeMode;
    private int activeRunIndex = 1;

    protected static void setUpSuite(String suiteJobName, String suiteDisplayName) {
        currentSuiteJobName = suiteJobName;
        currentSuiteDisplayName = suiteDisplayName;
        resetAllMetricsForSuite();
        initRuntimeTestOutput(suiteJobName);
    }

    protected static void tearDownSuite() {
        printOverviewTable();
        cleanupRuntimeTestOutput();
    }

    private static String suiteModePrefix() {
        return currentSuiteJobName;
    }

    // ── RuntimeTestMode hook delegation ──────────────────────────────────────

    @Override
    public String compilerModeDescription() {
        return activeMode != null ? activeMode.compilerModeDescription() : "[" + suiteModePrefix() + "]";
    }

    @Override
    public String runtimeArtifactTag() {
        return activeMode != null ? activeMode.runtimeArtifactTag() : "runtimenone";
    }

    @Override
    public void configureCompiler(Compiler compiler) {
        if (activeMode != null) activeMode.configureCompiler(compiler);
    }

    @Override
    protected java.io.File runtimeMetricsFile(String baseFileName) {
        String runSuffix = ".run" + activeRunIndex;
        return getBinFile(baseFileName + runSuffix, runtimeExt("metrics"));
    }

    /** Number of runtime executions per mode for each compiled source (default: 5). */
    protected int runtimeRunsPerMode() {
        return 5;
    }

    // ── Batch execution ───────────────────────────────────────────────────────

    /**
     * Runs {@code cFile} through every mode in {@link #ALL_MODES} in sequence.
     * Each mode compiles once, then executes runtime {@link #runtimeRunsPerMode()} times.
     * A failure in any mode is reported immediately (fail-fast per mode).
     */
    @Override
    protected void compileAndRuntime(String cFile, RuntimeOptions options) throws Exception {
        Map<String, ModeMetrics> sourceMetrics = sourceMetricsFor(cFile);
        List<String> modeFailures = new ArrayList<>();
        Map<String, RuntimeArtifacts> latestArtifactsByMode = new LinkedHashMap<>();
        try {
            for (RuntimeTestMode mode : ALL_MODES) {
                activeMode = mode;
                activeRunIndex = 1;
                ModeMetrics metrics = MODE_METRICS.get(runtimeArtifactTag());
                ModeMetrics sourceModeMetrics = sourceMetrics.get(runtimeArtifactTag());
                try {
                    CompiledRuntimeProgram compiled = compileRuntimeProgram(cFile, options);
                    if (compiled == null) {
                        continue;
                    }
                    Map<String, ItemModeDetails> sourceDetails = sourceDetailsFor(cFile);
                    sourceDetails.put(runtimeArtifactTag(), ItemModeDetails.fromCompiled(compiled));
                    if (metrics != null) {
                        for (CompileSectionMetrics compileSection : compiled.compileSections()) {
                            metrics.addCompileSection(
                                    compileSection.compileMillis(),
                                    compileSection.compileZpMaxRegister(),
                                    compileSection.compileZpBytes());
                        }
                        if (compiled.linkSection() != null) {
                            metrics.addLinkSection(
                                    compiled.linkSection().linkMillis(),
                                    compiled.linkSection().linkZpMaxRegister(),
                                    compiled.linkSection().linkZpBytes());
                        }
                    }
                    for (int run = 1; run <= runtimeRunsPerMode(); run++) {
                        activeRunIndex = run;
                        RuntimeArtifacts artifacts = runRuntimeProgram(compiled, options);
                        if (artifacts == null) {
                            continue;
                        }
                        if (metrics != null) {
                            metrics.addRuntime(artifacts);
                        }
                        if (sourceModeMetrics != null) {
                            sourceModeMetrics.addRuntime(artifacts);
                        }
                        compareRuntimeArtifacts(cFile, artifacts);
                        // Track the latest produced .result artifact per mode for final cross-mode equality.
                        latestArtifactsByMode.put(runtimeArtifactTag(), artifacts);
                    }
                } catch (Throwable t) {
                    modeFailures.add(formatModeFailure(runtimeArtifactTag(), cFile, activeRunIndex, t));
                }
            }
            if (modeFailures.isEmpty()) {
                assertCrossModeRuntimeResultEqual(cFile, latestArtifactsByMode);
            }
        } finally {
            printSourceOverview(cFile, sourceMetrics);
            activeMode = null;
            activeRunIndex = 1;
        }
        if (!modeFailures.isEmpty()) {
            throw aggregatedFailure(cFile, modeFailures);
        }
    }

    void assertCrossModeRuntimeResultEqual(String cFile, Map<String, RuntimeArtifacts> artifactsByMode) {
        List<String> missingModes = new ArrayList<>();
        for (String mode : MODE_ORDER) {
            if (!artifactsByMode.containsKey(mode) || artifactsByMode.get(mode) == null) {
                missingModes.add(mode);
            }
        }
        if (!missingModes.isEmpty()) {
            throw messageOnlyAssertion(
                    "Unable to compare .result files for " + cFile
                            + ": missing runtime artifacts for modes " + missingModes);
        }

        String baselineMode = MODE_ORDER.get(0);
        RuntimeArtifacts baseline = artifactsByMode.get(baselineMode);
        String normalizedBaseline = normalizeResultForAddressAgnosticComparison(baseline.runtimeResult());

        StringBuilder payloadMismatch = new StringBuilder();
        for (int i = 1; i < MODE_ORDER.size(); i++) {
            String mode = MODE_ORDER.get(i);
            RuntimeArtifacts candidate = artifactsByMode.get(mode);
            String normalizedCandidate = normalizeResultForAddressAgnosticComparison(candidate.runtimeResult());
            String normalizedDiff = computeDiff(
                    baseline.runtimeResultFile().getPath(),
                    candidate.runtimeResultFile().getPath(),
                    normalizedBaseline,
                    normalizedCandidate);
            if (!normalizedDiff.isEmpty()) {
                payloadMismatch.append("\n--- mismatch: ")
                    .append(baselineMode)
                    .append(" vs ")
                    .append(mode)
                    .append(" ---\n")
                    .append(normalizedDiff)
                    .append('\n');
            }
        }

        if (payloadMismatch.length() > 0) {
            throw messageOnlyAssertion(
                    "Cross-mode runtime result mismatch for " + cFile + ". "
                            + "Expected all four generated .result files to be identical "
                            + "after ignoring the first 4 characters of each .result line. "
                            + "(none/normal/coalesced/uplifted)."
                            + payloadMismatch);
        }
    }

    /**
     * Normalize runtime result text for cross-mode comparison.
     * Regex-based ignore rules are only applied for .result comparison:
     * - strip first 4 chars of each line
     * - mask embedded $XXXX addresses
     */
    protected static String normalizeResultForAddressAgnosticComparison(String runtimeResult) {
        if (runtimeResult == null || runtimeResult.isBlank()) {
            return runtimeResult;
        }
        StringBuilder normalized = new StringBuilder(runtimeResult.length());
        for (String rawLine : runtimeResult.split("\\R", -1)) {
            String line = rawLine.replaceFirst(RESULT_IGNORE_PREFIX_REGEX, "");
            line = line.replaceAll(RESULT_IGNORE_ABS_ADDR_REGEX, "\\$ADDR");
            normalized.append(line).append(System.lineSeparator());
        }
        return normalized.toString();
    }

    private static AssertionError messageOnlyAssertion(String message) {
        AssertionError error = new AssertionError(message);
        error.setStackTrace(new StackTraceElement[0]);
        return error;
    }

    private static String formatModeFailure(String runtimeTag, String cFile, int run, Throwable t) {
        StringBuilder sb = new StringBuilder();
        sb.append("mode=").append(runtimeTag)
                .append(" source=").append(cFile)
                .append(" run=").append(run)
                .append(" -> ").append(t.getClass().getSimpleName());
        String message = t.getMessage();
        if (message != null && !message.isBlank()) {
            sb.append(": ").append(message);
        }
        return sb.toString();
    }

    private static AssertionError aggregatedFailure(String cFile, List<String> modeFailures) {
        StringBuilder sb = new StringBuilder();
        sb.append("Runtime all-mode execution failed for ").append(cFile)
                .append(" after completing compile variations:\n");
        for (String failure : modeFailures) {
            sb.append(" - ").append(failure).append('\n');
        }
        AssertionError error = new AssertionError(sb.toString());
        error.setStackTrace(new StackTraceElement[0]);
        return error;
    }

    private static void printOverviewTable() {
        String overviewText = buildOverviewTableText();
        writeOverviewTableFile(overviewText);
        System.out.print(overviewText);
    }

    private static String buildOverviewTableText() {
        StringBuilder out = new StringBuilder(2048);
        appendLine(out, "");
        appendLine(out, "=== Runtime Metrics Overview (" + currentSuiteDisplayName + ") ===");
        appendAggregateCompileSection(out, MODE_METRICS);
        appendAggregateLinkSection(out, MODE_METRICS);
        appendRuntimeMetricsSection(out, MODE_METRICS);
        appendPerSourceSection(out);
        return out.toString();
    }

    private static void appendPerSourceSection(StringBuilder out) {
        if (SOURCE_MODE_METRICS.isEmpty()) {
            return;
        }
        appendLine(out, "");
        appendLine(out, "=== Runtime Metrics Per Source (" + currentSuiteDisplayName + ") ===");
        for (Map.Entry<String, Map<String, ModeMetrics>> entry : SOURCE_MODE_METRICS.entrySet()) {
            String cFile = entry.getKey();
            Map<String, ModeMetrics> sourceMetrics = entry.getValue();
            Map<String, ItemModeDetails> sourceDetails = SOURCE_MODE_DETAILS.get(cFile);
            appendLine(out, "");
            appendLine(out, "Source: " + cFile);
            if (sourceDetails != null) {
                appendSourceCompileSections(out, sourceDetails);
                appendSourceLinkSection(out, sourceDetails);
            }
            appendRuntimeMetricsSection(out, sourceMetrics);
        }
    }

    private static void writeOverviewTableFile(String overviewText) {
        File overviewFile = new File(getBinDir(), "runtime/" + currentSuiteJobName + "-overview.txt");
        File parentDir = overviewFile.getParentFile();
        if (parentDir != null && !parentDir.exists() && !parentDir.mkdirs()) {
            throw new RuntimeException("Unable to create runtime overview folder " + parentDir);
        }
        try {
            java.nio.file.Files.writeString(
                    overviewFile.toPath(),
                    overviewText,
                    java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                    java.nio.file.StandardOpenOption.WRITE);
            verbose("Writing", FileNameUtils.clickablePath(overviewFile) + " - (runtime metrics overview)");
        } catch (IOException e) {
            throw new RuntimeException("Unable to write runtime overview file " + overviewFile, e);
        }
    }

    private static void appendAggregateCompileSection(StringBuilder out, Map<String, ModeMetrics> metricsByMode) {
        appendHeader(out, "Compile", "ms");
        appendMetricRow(out, "runs", modeValueString(metricsByMode, m -> Long.toString(m.compileRuns)));
        appendMetricRow(out, "comp.ms", modeValueString(metricsByMode, m -> metricOrNa(m.totalCompileMs, m.compileRuns)));
        appendMetricRow(out, "comp.zp.max", modeValueString(metricsByMode, m -> metricOrNa(m.maxCompileZpRegister, m.compileZpMaxSamples)));
        appendMetricRow(out, "comp.zp.bytes", modeValueString(metricsByMode, m -> metricOrNa(m.maxCompileZpRootBytes, m.compileZpRootSamples)));
    }

    private static void appendAggregateLinkSection(StringBuilder out, Map<String, ModeMetrics> metricsByMode) {
        appendHeader(out, "Link", "ms");
        appendMetricRow(out, "link.ms", modeValueString(metricsByMode, m -> metricOrNa(m.totalLinkMs, m.linkRuns)));
        appendMetricRow(out, "link.zp.max", modeValueString(metricsByMode, m -> metricOrNa(m.maxLinkZpMaxRegister, m.linkZpMaxSamples)));
        appendMetricRow(out, "link.zp.bytes", modeValueString(metricsByMode, m -> metricOrNa(m.maxLinkZpBytes, m.linkZpBytesSamples)));
    }

    private static void appendSourceCompileSections(StringBuilder out, Map<String, ItemModeDetails> detailsByMode) {
        int maxSections = 0;
        for (ItemModeDetails details : detailsByMode.values()) {
            if (details != null && details.compileSections() != null) {
                maxSections = Math.max(maxSections, details.compileSections().size());
            }
        }
        for (int idx = 0; idx < maxSections; idx++) {
            String sourceName = firstCompileSourceName(detailsByMode, idx);
            appendLine(out, "");
            appendLine(out, "Compile source: " + sourceName);
            appendHeader(out, "Compile", "ms");
            final int compileIndex = idx;
            appendMetricRow(out, "runs", detailValueString(detailsByMode, d -> hasCompileSection(d, compileIndex) ? "1" : "n/a"));
            appendMetricRow(out, "comp.ms", detailValueString(detailsByMode, d -> compileMetricOrNa(d, compileIndex, CompileSectionMetrics::compileMillis)));
            appendMetricRow(out, "comp.zp.max", detailValueString(detailsByMode, d -> compileMetricOrNa(d, compileIndex, CompileSectionMetrics::compileZpMaxRegister)));
            appendMetricRow(out, "comp.zp.bytes", detailValueString(detailsByMode, d -> compileMetricOrNa(d, compileIndex, CompileSectionMetrics::compileZpBytes)));
        }
    }

    private static void appendSourceLinkSection(StringBuilder out, Map<String, ItemModeDetails> detailsByMode) {
        appendHeader(out, "Link", "ms");
        appendMetricRow(out, "link.ms", detailValueString(detailsByMode, d -> d != null && d.linkSection() != null ? Long.toString(d.linkSection().linkMillis()) : "n/a"));
        appendMetricRow(out, "link.zp.max", detailValueString(detailsByMode, d -> d != null && d.linkSection() != null && d.linkSection().linkZpMaxRegister() != null ? String.valueOf(d.linkSection().linkZpMaxRegister()) : "n/a"));
        appendMetricRow(out, "link.zp.bytes", detailValueString(detailsByMode, d -> d != null && d.linkSection() != null && d.linkSection().linkZpBytes() != null ? String.valueOf(d.linkSection().linkZpBytes()) : "n/a"));
    }

    private static void appendRuntimeMetricsSection(StringBuilder out, Map<String, ModeMetrics> metricsByMode) {
        appendHeader(out, "Runtime", "ms");
        appendMetricRow(out, "runtime.exec.runs", modeValueString(metricsByMode, m -> Long.toString(m.runtimeRuns)));
        appendMetricRow(out, "runtime.exec.total", modeValueString(metricsByMode, m -> metricOrNa(m.totalRuntimeMs, m.runtimeRuns)));
        appendMetricRow(out, "runtime.exec.avg", modeValueString(metricsByMode, m -> metricOrNa(m.avgRuntimeMs(), m.runtimeRuns)));
        appendMetricRow(out, "runtime.exec.std", modeValueString(metricsByMode, m -> metricOrNa(m.stdRuntimeMs(), m.runtimeRuns)));
        appendSeparator(out);
        appendMetricRow(out, "runtime.cpu.total", modeValueString(metricsByMode, m -> metricOrNa(m.totalRuntimeCpuMs(), m.runtimeCpuSamples)));
        appendMetricRow(out, "runtime.cpu.avg", modeValueString(metricsByMode, m -> metricOrNa(m.avgRuntimeCpuMs(), m.runtimeCpuSamples)));
        appendMetricRow(out, "runtime.cpu.std", modeValueString(metricsByMode, m -> metricOrNa(m.stdRuntimeCpuMs(), m.runtimeCpuSamples)));
        appendSeparator(out);
        appendMetricRow(out, "runtime.instr.total", modeValueString(metricsByMode, m -> metricOrNa(m.totalRuntimeInstructions, m.runtimeRuns)));
        appendMetricRow(out, "runtime.instr.avg", modeValueString(metricsByMode, m -> metricOrNa(m.avgRuntimeInstructions(), m.runtimeRuns)));
        appendMetricRow(out, "runtime.instr.std", modeValueString(metricsByMode, m -> metricOrNa(m.stdRuntimeInstructions(), m.runtimeRuns)));
        appendSeparator(out);
        appendMetricRow(out, "runtime.cycl.total", modeValueString(metricsByMode, m -> metricOrNa(m.totalRuntimeCycles, m.runtimeRuns)));
        appendMetricRow(out, "runtime.cycl.avg", modeValueString(metricsByMode, m -> metricOrNa(m.avgRuntimeCycles(), m.runtimeRuns)));
        appendMetricRow(out, "runtime.cycl.std", modeValueString(metricsByMode, m -> metricOrNa(m.stdRuntimeCycles(), m.runtimeRuns)));
    }

    private static void appendHeader(StringBuilder out, String section, String unit) {
        appendLine(out, "");
        appendLine(out, "[" + section + " metrics - " + unit + "]");
        StringBuilder sb = new StringBuilder(String.format("%-" + MEASUREMENT_WIDTH + "s", "measurement"));
        for (String mode : MODE_ORDER) {
            sb.append(String.format("| %-" + MODE_WIDTH + "s", MODE_LABELS.get(mode)));
        }
        appendLine(out, sb.toString());
        appendSeparator(out);
    }

    private static void appendMetricRow(StringBuilder out, String name, List<String> values) {
        StringBuilder sb = new StringBuilder(String.format("%-" + MEASUREMENT_WIDTH + "s", name));
        for (String value : values) {
            sb.append(String.format("| %-" + MODE_WIDTH + "s", value));
        }
        appendLine(out, sb.toString());
    }

    private static void appendSeparator(StringBuilder out) {
        StringBuilder sb = new StringBuilder("-".repeat(MEASUREMENT_WIDTH));
        for (int i = 0; i < MODE_ORDER.size(); i++) {
            sb.append('|').append("-".repeat(MODE_WIDTH + 1));
        }
        appendLine(out, sb.toString());
    }

    private static void appendLine(StringBuilder out, String value) {
        out.append(value).append(System.lineSeparator());
    }

    private static List<String> modeValueString(Map<String, ModeMetrics> metricsByMode, java.util.function.Function<ModeMetrics, String> mapper) {
        java.util.ArrayList<String> values = new java.util.ArrayList<>(MODE_ORDER.size());
        for (String mode : MODE_ORDER) {
            ModeMetrics metrics = metricsByMode.get(mode);
            if (metrics == null) {
                metrics = new ModeMetrics();
            }
            values.add(mapper.apply(metrics));
        }
        return values;
    }

    private static List<String> detailValueString(Map<String, ItemModeDetails> detailsByMode, java.util.function.Function<ItemModeDetails, String> mapper) {
        java.util.ArrayList<String> values = new java.util.ArrayList<>(MODE_ORDER.size());
        for (String mode : MODE_ORDER) {
            values.add(mapper.apply(detailsByMode.get(mode)));
        }
        return values;
    }

    protected static void resetAllMetricsForSuite() {
        for (ModeMetrics metrics : MODE_METRICS.values()) {
            metrics.reset();
        }
        SOURCE_MODE_METRICS.clear();
        SOURCE_MODE_DETAILS.clear();
    }

    private static Map<String, ModeMetrics> sourceMetricsFor(String cFile) {
        Map<String, ModeMetrics> metrics = SOURCE_MODE_METRICS.get(cFile);
        if (metrics != null) {
            return metrics;
        }
        Map<String, ModeMetrics> created = new LinkedHashMap<>();
        for (String mode : MODE_ORDER) {
            created.put(mode, new ModeMetrics());
        }
        SOURCE_MODE_METRICS.put(cFile, created);
        return created;
    }

    private static Map<String, ItemModeDetails> sourceDetailsFor(String cFile) {
        Map<String, ItemModeDetails> details = SOURCE_MODE_DETAILS.get(cFile);
        if (details != null) {
            return details;
        }
        Map<String, ItemModeDetails> created = new LinkedHashMap<>();
        for (String mode : MODE_ORDER) {
            created.put(mode, null);
        }
        SOURCE_MODE_DETAILS.put(cFile, created);
        return created;
    }

    private void printSourceOverview(String cFile, Map<String, ModeMetrics> sourceMetrics) {
        String sourceText = buildSourceOverviewText(cFile, sourceMetrics);
        writeSourceOverviewFile(cFile, sourceText);
        System.out.print(sourceText);
    }

    private String buildSourceOverviewText(String cFile, Map<String, ModeMetrics> sourceMetrics) {
        StringBuilder out = new StringBuilder(1024);
        Map<String, ItemModeDetails> sourceDetails = sourceDetailsFor(cFile);
        appendLine(out, "");
        appendLine(out, "=== Source Metrics (" + cFile + ") ===");
        appendSourceCompileSections(out, sourceDetails);
        appendSourceLinkSection(out, sourceDetails);
        appendRuntimeMetricsSection(out, sourceMetrics);
        return out.toString();
    }

    private void writeSourceOverviewFile(String cFile, String sourceText) {
        String safeSourceName = cFile.replace('\\', '_').replace('/', '_').replace(':', '_').replace('.', '_');
        File sourceOverviewFile = new File(getBinDir(), "runtime/metrics/" + safeSourceName + ".stats.txt");
        File parentDir = sourceOverviewFile.getParentFile();
        if (parentDir != null && !parentDir.exists() && !parentDir.mkdirs()) {
            throw new RuntimeException("Unable to create source metrics folder " + parentDir);
        }
        try {
            java.nio.file.Files.writeString(
                    sourceOverviewFile.toPath(),
                    sourceText,
                    java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                    java.nio.file.StandardOpenOption.WRITE);
            verbose("Writing", FileNameUtils.clickablePath(sourceOverviewFile) + " - (source runtime metrics)");
        } catch (IOException e) {
            throw new RuntimeException("Unable to write source metrics file " + sourceOverviewFile, e);
        }
    }

    private static String metricOrNa(long value, long runs) {
        return runs == 0 ? "n/a" : Long.toString(value);
    }

    private static class ModeMetrics {
        private long compileRuns;
        private long totalCompileMs;
        private long maxCompileZpRegister;
        private long maxCompileZpRootBytes;
        private long compileZpMaxSamples;
        private long compileZpRootSamples;
        private long linkRuns;
        private long totalLinkMs;
        private long maxLinkZpBytes;
        private long linkZpBytesSamples;
        private long maxLinkZpMaxRegister;
        private long linkZpMaxSamples;
        private long runtimeRuns;
        private long totalRuntimeMs;
        private long totalRuntimeCpuNanos;
        private long runtimeCpuSamples;
        private long totalRuntimeInstructions;
        private long totalRuntimeCycles;
        private double runtimeMsSumSquares;
        private double runtimeCpuMsSumSquares;
        private double runtimeInstructionsSumSquares;
        private double runtimeCyclesSumSquares;

        private void reset() {
            compileRuns = 0;
            totalCompileMs = 0;
            maxCompileZpRegister = 0;
            maxCompileZpRootBytes = 0;
            compileZpMaxSamples = 0;
            compileZpRootSamples = 0;
            linkRuns = 0;
            totalLinkMs = 0;
            maxLinkZpBytes = 0;
            linkZpBytesSamples = 0;
            maxLinkZpMaxRegister = 0;
            linkZpMaxSamples = 0;
            runtimeRuns = 0;
            totalRuntimeMs = 0;
            totalRuntimeCpuNanos = 0;
            runtimeCpuSamples = 0;
            totalRuntimeInstructions = 0;
            totalRuntimeCycles = 0;
            runtimeMsSumSquares = 0.0;
            runtimeCpuMsSumSquares = 0.0;
            runtimeInstructionsSumSquares = 0.0;
            runtimeCyclesSumSquares = 0.0;
        }

        private void addCompileSection(
                long compileMillis,
                Integer zpMaxRegister,
                Integer zpRootBytes) {
            compileRuns++;
            totalCompileMs += compileMillis;
            if (zpMaxRegister != null) {
                maxCompileZpRegister = Math.max(maxCompileZpRegister, zpMaxRegister);
                compileZpMaxSamples++;
            }
            if (zpRootBytes != null) {
                maxCompileZpRootBytes = Math.max(maxCompileZpRootBytes, zpRootBytes);
                compileZpRootSamples++;
            }
        }

        private void addLinkSection(
                long linkMillis,
                Integer linkZpMaxRegister,
                Integer linkZpBytes) {
            totalLinkMs += linkMillis;
            linkRuns++;
            if (linkZpBytes != null) {
                maxLinkZpBytes = Math.max(maxLinkZpBytes, linkZpBytes);
                linkZpBytesSamples++;
            }
            if (linkZpMaxRegister != null) {
                maxLinkZpMaxRegister = Math.max(maxLinkZpMaxRegister, linkZpMaxRegister);
                linkZpMaxSamples++;
            }
        }

        private void addRuntime(RuntimeArtifacts artifacts) {
            runtimeRuns++;
            totalRuntimeMs += artifacts.runtimeMillis();
            runtimeMsSumSquares += (double) artifacts.runtimeMillis() * artifacts.runtimeMillis();
            if (artifacts.runtimeCpuNanos() >= 0) {
                totalRuntimeCpuNanos += artifacts.runtimeCpuNanos();
                runtimeCpuSamples++;
                double runtimeCpuMs = artifacts.runtimeCpuNanos() / 1_000_000.0;
                runtimeCpuMsSumSquares += runtimeCpuMs * runtimeCpuMs;
            }
            totalRuntimeInstructions += artifacts.runtimeInstructions();
            runtimeInstructionsSumSquares += (double) artifacts.runtimeInstructions() * artifacts.runtimeInstructions();
            totalRuntimeCycles += artifacts.runtimeCycles();
            runtimeCyclesSumSquares += (double) artifacts.runtimeCycles() * artifacts.runtimeCycles();
        }

        private long avgRuntimeMs() {
            return runtimeRuns == 0 ? 0 : totalRuntimeMs / runtimeRuns;
        }

        private long stdRuntimeMs() {
            return std(runtimeRuns, totalRuntimeMs, runtimeMsSumSquares);
        }

        private long totalRuntimeCpuMs() {
            return totalRuntimeCpuNanos / 1_000_000L;
        }

        private long avgRuntimeCpuMs() {
            return runtimeCpuSamples == 0 ? 0 : (totalRuntimeCpuNanos / runtimeCpuSamples) / 1_000_000L;
        }

        private long stdRuntimeCpuMs() {
            return std(runtimeCpuSamples, totalRuntimeCpuMs(), runtimeCpuMsSumSquares);
        }

        private long avgRuntimeInstructions() {
            return runtimeRuns == 0 ? 0 : totalRuntimeInstructions / runtimeRuns;
        }

        private long stdRuntimeInstructions() {
            return std(runtimeRuns, totalRuntimeInstructions, runtimeInstructionsSumSquares);
        }

        private long avgRuntimeCycles() {
            return runtimeRuns == 0 ? 0 : totalRuntimeCycles / runtimeRuns;
        }

        private long stdRuntimeCycles() {
            return std(runtimeRuns, totalRuntimeCycles, runtimeCyclesSumSquares);
        }

        private static long std(long count, long total, double sumSquares) {
            if (count <= 1) {
                return 0;
            }
            double mean = ((double) total) / count;
            double variance = Math.max(0.0, (sumSquares - count * mean * mean) / (count - 1));
            return Math.round(Math.sqrt(variance));
        }
    }

    private static class ItemModeDetails {
        private final List<CompileSectionMetrics> compileSections;
        private final LinkSectionMetrics linkSection;

        private ItemModeDetails(List<CompileSectionMetrics> compileSections, LinkSectionMetrics linkSection) {
            this.compileSections = compileSections;
            this.linkSection = linkSection;
        }

        private static ItemModeDetails fromCompiled(CompiledRuntimeProgram compiled) {
            return new ItemModeDetails(compiled.compileSections(), compiled.linkSection());
        }

        private List<CompileSectionMetrics> compileSections() {
            return compileSections;
        }

        private LinkSectionMetrics linkSection() {
            return linkSection;
        }
    }

    private static boolean hasCompileSection(ItemModeDetails details, int index) {
        return details != null
                && details.compileSections() != null
                && index >= 0
                && index < details.compileSections().size();
    }

    private static String firstCompileSourceName(Map<String, ItemModeDetails> detailsByMode, int index) {
        for (String mode : MODE_ORDER) {
            ItemModeDetails details = detailsByMode.get(mode);
            if (hasCompileSection(details, index)) {
                String sourceName = details.compileSections().get(index).sourceName();
                if (sourceName != null && !sourceName.isBlank()) {
                    return sourceName;
                }
            }
        }
        return "Compile #" + (index + 1);
    }

    private static String compileMetricOrNa(ItemModeDetails details, int index, java.util.function.Function<CompileSectionMetrics, Number> extractor) {
        if (!hasCompileSection(details, index)) {
            return "n/a";
        }
        Number value = extractor.apply(details.compileSections().get(index));
        return value == null ? "n/a" : String.valueOf(value.longValue());
    }
}

