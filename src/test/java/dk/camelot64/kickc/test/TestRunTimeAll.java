package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import dk.camelot64.kickc.FileNameUtils;

import java.io.File;
import java.io.IOException;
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
 * <p>Each {@code @Test} case inherited from {@link TestRuntime} is executed
 * with one compile per mode and multiple runtime executions per mode
 * (default: 5 runs), in the order listed above,
 * inside a single test-suite run.
 * The active mode is tracked via {@link #activeMode} and its
 * {@link RuntimeTestMode} hooks are delegated automatically.
 */
public abstract class TestRuntimeAll extends TestRuntime {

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

    private static final Map<String, ModeMetrics> MODE_METRICS = new LinkedHashMap<>();
    private static final Map<String, Map<String, ModeMetrics>> SOURCE_MODE_METRICS = new LinkedHashMap<>();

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
        for (RuntimeTestMode mode : ALL_MODES) {
            activeMode = mode;
            ModeMetrics metrics = MODE_METRICS.get(runtimeArtifactTag());
            ModeMetrics sourceModeMetrics = sourceMetrics.get(runtimeArtifactTag());
            CompiledRuntimeProgram compiled = compileRuntimeProgram(cFile, options);
            if (compiled == null) {
                continue;
            }
            if (metrics != null) {
                metrics.addCompile(compiled.compileMillis());
            }
            if (sourceModeMetrics != null) {
                sourceModeMetrics.addCompile(compiled.compileMillis());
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
            }
        }
        printSourceOverview(cFile, sourceMetrics);
        activeMode = null;
        activeRunIndex = 1;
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
        appendCompileSection(out, MODE_METRICS);
        appendRuntimeSection(out, MODE_METRICS, "ms", new RuntimeMetricAccessor() {
            @Override public long total(ModeMetrics m) { return m.totalRuntimeMs; }
            @Override public long avg(ModeMetrics m) { return m.avgRuntimeMs(); }
            @Override public long min(ModeMetrics m) { return m.minRuntimeMs; }
            @Override public long max(ModeMetrics m) { return m.maxRuntimeMs; }
            @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
        });
        appendRuntimeSection(out, MODE_METRICS, "cpu-ms", new RuntimeMetricAccessor() {
            @Override public long total(ModeMetrics m) { return m.totalRuntimeCpuNanos / 1_000_000L; }
            @Override public long avg(ModeMetrics m) { return m.avgRuntimeCpuMs(); }
            @Override public long min(ModeMetrics m) { return m.minRuntimeCpuMs; }
            @Override public long max(ModeMetrics m) { return m.maxRuntimeCpuMs; }
            @Override public boolean hasValues(ModeMetrics m) { return m.runtimeCpuSamples > 0; }
        });
        appendRuntimeSection(out, MODE_METRICS, "instructions", new RuntimeMetricAccessor() {
            @Override public long total(ModeMetrics m) { return m.totalRuntimeInstructions; }
            @Override public long avg(ModeMetrics m) { return m.avgRuntimeInstructions(); }
            @Override public long min(ModeMetrics m) { return m.minRuntimeInstructions; }
            @Override public long max(ModeMetrics m) { return m.maxRuntimeInstructions; }
            @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
        });
        appendRuntimeSection(out, MODE_METRICS, "cycles", new RuntimeMetricAccessor() {
            @Override public long total(ModeMetrics m) { return m.totalRuntimeCycles; }
            @Override public long avg(ModeMetrics m) { return m.avgRuntimeCycles(); }
            @Override public long min(ModeMetrics m) { return m.minRuntimeCycles; }
            @Override public long max(ModeMetrics m) { return m.maxRuntimeCycles; }
            @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
        });
        appendLine(out, "");
        appendLine(out, "=== Runtime Metrics Per Source (" + currentSuiteDisplayName + ") ===");
        for (Map.Entry<String, Map<String, ModeMetrics>> entry : SOURCE_MODE_METRICS.entrySet()) {
            appendLine(out, "");
            appendLine(out, "Source: " + entry.getKey());
            appendCompileSection(out, entry.getValue());
            appendRuntimeSection(out, entry.getValue(), "ms", new RuntimeMetricAccessor() {
                @Override public long total(ModeMetrics m) { return m.totalRuntimeMs; }
                @Override public long avg(ModeMetrics m) { return m.avgRuntimeMs(); }
                @Override public long min(ModeMetrics m) { return m.minRuntimeMs; }
                @Override public long max(ModeMetrics m) { return m.maxRuntimeMs; }
                @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
            });
            appendRuntimeSection(out, entry.getValue(), "cpu-ms", new RuntimeMetricAccessor() {
                @Override public long total(ModeMetrics m) { return m.totalRuntimeCpuNanos / 1_000_000L; }
                @Override public long avg(ModeMetrics m) { return m.avgRuntimeCpuMs(); }
                @Override public long min(ModeMetrics m) { return m.minRuntimeCpuMs; }
                @Override public long max(ModeMetrics m) { return m.maxRuntimeCpuMs; }
                @Override public boolean hasValues(ModeMetrics m) { return m.runtimeCpuSamples > 0; }
            });
            appendRuntimeSection(out, entry.getValue(), "instructions", new RuntimeMetricAccessor() {
                @Override public long total(ModeMetrics m) { return m.totalRuntimeInstructions; }
                @Override public long avg(ModeMetrics m) { return m.avgRuntimeInstructions(); }
                @Override public long min(ModeMetrics m) { return m.minRuntimeInstructions; }
                @Override public long max(ModeMetrics m) { return m.maxRuntimeInstructions; }
                @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
            });
            appendRuntimeSection(out, entry.getValue(), "cycles", new RuntimeMetricAccessor() {
                @Override public long total(ModeMetrics m) { return m.totalRuntimeCycles; }
                @Override public long avg(ModeMetrics m) { return m.avgRuntimeCycles(); }
                @Override public long min(ModeMetrics m) { return m.minRuntimeCycles; }
                @Override public long max(ModeMetrics m) { return m.maxRuntimeCycles; }
                @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
            });
        }
        return out.toString();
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

    private static void appendCompileSection(StringBuilder out, Map<String, ModeMetrics> metricsByMode) {
        appendHeader(out, "Compile", "ms");
        appendMetricRow(out, "runs", modeValueString(metricsByMode, m -> Long.toString(m.compileRuns)));
        appendMetricRow(out, "ms", modeValueString(metricsByMode, m -> metricOrNa(m.totalCompileMs, m.compileRuns)));
    }

    private static void appendRuntimeSection(StringBuilder out, Map<String, ModeMetrics> metricsByMode, String unit, RuntimeMetricAccessor accessor) {
        appendHeader(out, "Runtime", unit);
        appendMetricRow(out, "runs", modeValueString(metricsByMode, m -> Long.toString(m.runtimeRuns)));
        appendMetricRow(out, "total", modeValueString(metricsByMode, m -> metricOrNa(accessor.total(m), accessor.hasValues(m) ? 1 : 0)));
        appendMetricRow(out, "avg", modeValueString(metricsByMode, m -> metricOrNa(accessor.avg(m), accessor.hasValues(m) ? 1 : 0)));
        appendMetricRow(out, "min", modeValueString(metricsByMode, m -> metricOrNa(accessor.min(m), accessor.hasValues(m) ? 1 : 0)));
        appendMetricRow(out, "max", modeValueString(metricsByMode, m -> metricOrNa(accessor.max(m), accessor.hasValues(m) ? 1 : 0)));
    }

    private static void appendHeader(StringBuilder out, String section, String unit) {
        appendLine(out, "");
        appendLine(out, "[" + section + " metrics - " + unit + "]");
        StringBuilder sb = new StringBuilder(String.format("%-16s", "measurement"));
        for (String mode : MODE_ORDER) {
            sb.append(String.format("| %-12s", MODE_LABELS.get(mode)));
        }
        appendLine(out, sb.toString());
        appendLine(out, "----------------|-------------|-------------|-------------|-------------");
    }

    private static void appendMetricRow(StringBuilder out, String name, List<String> values) {
        StringBuilder sb = new StringBuilder(String.format("%-16s", name));
        for (String value : values) {
            sb.append(String.format("| %-12s", value));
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

    protected static void resetAllMetricsForSuite() {
        for (ModeMetrics metrics : MODE_METRICS.values()) {
            metrics.reset();
        }
        SOURCE_MODE_METRICS.clear();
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

    private void printSourceOverview(String cFile, Map<String, ModeMetrics> sourceMetrics) {
        String sourceText = buildSourceOverviewText(cFile, sourceMetrics);
        writeSourceOverviewFile(cFile, sourceText);
        System.out.print(sourceText);
    }

    private String buildSourceOverviewText(String cFile, Map<String, ModeMetrics> sourceMetrics) {
        StringBuilder out = new StringBuilder(1024);
        appendLine(out, "");
        appendLine(out, "=== Source Metrics (" + cFile + ") ===");
        appendCompileSection(out, sourceMetrics);
        appendRuntimeSection(out, sourceMetrics, "ms", new RuntimeMetricAccessor() {
            @Override public long total(ModeMetrics m) { return m.totalRuntimeMs; }
            @Override public long avg(ModeMetrics m) { return m.avgRuntimeMs(); }
            @Override public long min(ModeMetrics m) { return m.minRuntimeMs; }
            @Override public long max(ModeMetrics m) { return m.maxRuntimeMs; }
            @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
        });
        appendRuntimeSection(out, sourceMetrics, "cpu-ms", new RuntimeMetricAccessor() {
            @Override public long total(ModeMetrics m) { return m.totalRuntimeCpuNanos / 1_000_000L; }
            @Override public long avg(ModeMetrics m) { return m.avgRuntimeCpuMs(); }
            @Override public long min(ModeMetrics m) { return m.minRuntimeCpuMs; }
            @Override public long max(ModeMetrics m) { return m.maxRuntimeCpuMs; }
            @Override public boolean hasValues(ModeMetrics m) { return m.runtimeCpuSamples > 0; }
        });
        appendRuntimeSection(out, sourceMetrics, "instructions", new RuntimeMetricAccessor() {
            @Override public long total(ModeMetrics m) { return m.totalRuntimeInstructions; }
            @Override public long avg(ModeMetrics m) { return m.avgRuntimeInstructions(); }
            @Override public long min(ModeMetrics m) { return m.minRuntimeInstructions; }
            @Override public long max(ModeMetrics m) { return m.maxRuntimeInstructions; }
            @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
        });
        appendRuntimeSection(out, sourceMetrics, "cycles", new RuntimeMetricAccessor() {
            @Override public long total(ModeMetrics m) { return m.totalRuntimeCycles; }
            @Override public long avg(ModeMetrics m) { return m.avgRuntimeCycles(); }
            @Override public long min(ModeMetrics m) { return m.minRuntimeCycles; }
            @Override public long max(ModeMetrics m) { return m.maxRuntimeCycles; }
            @Override public boolean hasValues(ModeMetrics m) { return m.runtimeRuns > 0; }
        });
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

    private interface RuntimeMetricAccessor {
        long total(ModeMetrics m);
        long avg(ModeMetrics m);
        long min(ModeMetrics m);
        long max(ModeMetrics m);
        boolean hasValues(ModeMetrics m);
    }

    private static class ModeMetrics {
        private long compileRuns;
        private long totalCompileMs;
        private long runtimeRuns;
        private long totalRuntimeMs;
        private long minRuntimeMs = Long.MAX_VALUE;
        private long maxRuntimeMs = Long.MIN_VALUE;
        private long totalRuntimeCpuNanos;
        private long runtimeCpuSamples;
        private long minRuntimeCpuMs = Long.MAX_VALUE;
        private long maxRuntimeCpuMs = Long.MIN_VALUE;
        private long totalRuntimeInstructions;
        private long minRuntimeInstructions = Long.MAX_VALUE;
        private long maxRuntimeInstructions = Long.MIN_VALUE;
        private long totalRuntimeCycles;
        private long minRuntimeCycles = Long.MAX_VALUE;
        private long maxRuntimeCycles = Long.MIN_VALUE;

        private void reset() {
            compileRuns = 0;
            totalCompileMs = 0;
            runtimeRuns = 0;
            totalRuntimeMs = 0;
            minRuntimeMs = Long.MAX_VALUE;
            maxRuntimeMs = Long.MIN_VALUE;
            totalRuntimeCpuNanos = 0;
            runtimeCpuSamples = 0;
            minRuntimeCpuMs = Long.MAX_VALUE;
            maxRuntimeCpuMs = Long.MIN_VALUE;
            totalRuntimeInstructions = 0;
            minRuntimeInstructions = Long.MAX_VALUE;
            maxRuntimeInstructions = Long.MIN_VALUE;
            totalRuntimeCycles = 0;
            minRuntimeCycles = Long.MAX_VALUE;
            maxRuntimeCycles = Long.MIN_VALUE;
        }

        private void addCompile(long compileMillis) {
            compileRuns++;
            totalCompileMs += compileMillis;
        }

        private void addRuntime(RuntimeArtifacts artifacts) {
            runtimeRuns++;
            totalRuntimeMs += artifacts.runtimeMillis();
            minRuntimeMs = Math.min(minRuntimeMs, artifacts.runtimeMillis());
            maxRuntimeMs = Math.max(maxRuntimeMs, artifacts.runtimeMillis());
            if (artifacts.runtimeCpuNanos() >= 0) {
                totalRuntimeCpuNanos += artifacts.runtimeCpuNanos();
                runtimeCpuSamples++;
                long runtimeCpuMs = artifacts.runtimeCpuNanos() / 1_000_000L;
                minRuntimeCpuMs = Math.min(minRuntimeCpuMs, runtimeCpuMs);
                maxRuntimeCpuMs = Math.max(maxRuntimeCpuMs, runtimeCpuMs);
            }
            totalRuntimeInstructions += artifacts.runtimeInstructions();
            minRuntimeInstructions = Math.min(minRuntimeInstructions, artifacts.runtimeInstructions());
            maxRuntimeInstructions = Math.max(maxRuntimeInstructions, artifacts.runtimeInstructions());
            totalRuntimeCycles += artifacts.runtimeCycles();
            minRuntimeCycles = Math.min(minRuntimeCycles, artifacts.runtimeCycles());
            maxRuntimeCycles = Math.max(maxRuntimeCycles, artifacts.runtimeCycles());
        }

        private long avgRuntimeMs() {
            return runtimeRuns == 0 ? 0 : totalRuntimeMs / runtimeRuns;
        }

        private long avgRuntimeCpuMs() {
            return runtimeCpuSamples == 0 ? 0 : (totalRuntimeCpuNanos / runtimeCpuSamples) / 1_000_000L;
        }

        private long avgRuntimeInstructions() {
            return runtimeRuns == 0 ? 0 : totalRuntimeInstructions / runtimeRuns;
        }

        private long avgRuntimeCycles() {
            return runtimeRuns == 0 ? 0 : totalRuntimeCycles / runtimeRuns;
        }
    }
}

