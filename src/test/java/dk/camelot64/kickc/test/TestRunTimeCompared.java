package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import dk.camelot64.kickc.FileNameUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

/**
 * Compares runtime output from the normal non-uplifted compile against an uplifted compile.
 * All @Test cases are inherited from {@link TestRuntime} via {@link TestRuntimeNormal}.
 */
public class TestRuntimeCompared extends TestRuntimeNormal {

    private String activeVariant;
    private boolean upliftedCompile;

    @BeforeAll
    public static void setUp() {
        initRuntimeTestOutput("testruntimecompared");
    }

    @AfterAll
    public static void tearDown() {
        cleanupRuntimeTestOutput();
    }

    @Override
    public String compilerModeDescription() {
        if (upliftedCompile) {
            return "[testruntimecompared/uplifted] uplift enabled, zero-page coalesce enabled";
        }
        return "[testruntimecompared/normal] uplift disabled, normal coalesce behavior";
    }

    @Override
    public String runtimeArtifactTag() {
        return "runtime";
    }

    @Override
    public void configureCompiler(Compiler compiler) {
        if (upliftedCompile) {
            TestRuntimeUplifted.configureUpliftedCompiler(compiler);
        } else {
            super.configureCompiler(compiler);
        }
    }

    @Override
    public java.io.File getBinFile(String fileName, String extension) {
        if (activeVariant == null || activeVariant.isBlank()) {
            return super.getBinFile(fileName, extension);
        }
        int lastSep = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
        String variantName = (lastSep >= 0)
                ? fileName.substring(0, lastSep + 1) + activeVariant + "/" + fileName.substring(lastSep + 1)
                : activeVariant + "/" + fileName;
        return super.getBinFile(variantName, extension);
    }

    @Override
    protected void compileAndRuntime(String cFile) throws Exception {
        compareAndRuntime(cFile, new RuntimeOptions());
    }

    @Override
    protected void compileAndRuntime(String cFile, RuntimeOptions options) throws Exception {
        compareAndRuntime(cFile, options);
    }

    protected void compareAndRuntime(String cFile, RuntimeOptions options) throws Exception {
        RuntimeArtifacts normal = runVariant(cFile, options, "normal", false);
        RuntimeArtifacts uplifted = runVariant(cFile, options, "uplifted", true);

        reportTimingDiff(cFile, normal, uplifted);
        compareRuntimeScreen(cFile, normal, uplifted);
    }

    private RuntimeArtifacts runVariant(String cFile, RuntimeOptions options, String variant, boolean uplifted) throws Exception {
        this.activeVariant = variant;
        this.upliftedCompile = uplifted;
        try {
            RuntimeArtifacts artifacts = compileAndRunArtifacts(cFile, options);
            if (artifacts == null) {
                failWithMessageOnly("Runtime artifacts were not generated for " + cFile + " (variant " + variant + ")");
            }
            return artifacts;
        } finally {
            this.activeVariant = null;
            this.upliftedCompile = false;
        }
    }

    private void reportTimingDiff(String cFile, RuntimeArtifacts normal, RuntimeArtifacts uplifted) throws Exception {
        long compileDelta = uplifted.compileMillis() - normal.compileMillis();
        long runtimeDelta = uplifted.runtimeMillis() - normal.runtimeMillis();
        long cyclesDelta = uplifted.runtimeCycles() - normal.runtimeCycles();

        String report = "program=" + cFile + "\n"
                + "compile.ms normal=" + normal.compileMillis()
                + " uplifted=" + uplifted.compileMillis()
                + " delta=" + formatDelta(compileDelta) + "\n"
                + "runtime.ms normal=" + normal.runtimeMillis()
                + " uplifted=" + uplifted.runtimeMillis()
                + " delta=" + formatDelta(runtimeDelta) + "\n"
                + "runtime.cycles normal=" + normal.runtimeCycles()
                + " uplifted=" + uplifted.runtimeCycles()
                + " delta=" + formatDelta(cyclesDelta) + "\n";

        String baseFileName = cFile.substring(0, cFile.lastIndexOf('.'));
        java.io.File reportFile = getBinFile(baseFileName, ".runtime.compare");
        try (java.io.FileWriter w = new java.io.FileWriter(reportFile)) {
            w.write(report);
        }
        verbose("Writing", FileNameUtils.clickablePath(reportFile) + " - (normal vs uplifted timing)");

        String summary = "compile(ms) normal=" + normal.compileMillis()
                + " uplifted=" + uplifted.compileMillis() + " d=" + formatDelta(compileDelta)
                + " | runtime(ms) normal=" + normal.runtimeMillis()
                + " uplifted=" + uplifted.runtimeMillis() + " d=" + formatDelta(runtimeDelta)
                + " | cycles normal=" + normal.runtimeCycles()
                + " uplifted=" + uplifted.runtimeCycles() + " d=" + formatDelta(cyclesDelta);
        verbose("Reporting", "timing " + summary);
    }

    private void compareRuntimeScreen(String cFile, RuntimeArtifacts normal, RuntimeArtifacts uplifted) {
        String normalScreen = normalizeScreenRows(normal.screenRows());
        String upliftedScreen = normalizeScreenRows(uplifted.screenRows());
        String diff = computeDiff(
                FileNameUtils.clickablePath(normal.runtimePngFile()),
                FileNameUtils.clickablePath(uplifted.runtimePngFile()),
                normalScreen,
                upliftedScreen);
        if (!diff.isEmpty()) {
            verbose("Differing", FileNameUtils.clickablePath(uplifted.runtimePngFile()));
            failWithMessageOnly("Runtime screen differs between normal and uplifted compile for " + cFile + "\n" + diff);
        }
        verbose("Matching", FileNameUtils.clickablePath(uplifted.runtimePngFile()));
    }


    private static String normalizeScreenRows(String[] rows) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.length; i++) {
            String row = rows[i] == null ? "" : rows[i].stripTrailing();
            if (i == 1 && row.matches("(?i)\\d+ bytes free")) {
                row = "<BYTES FREE>";
            }
            sb.append(String.format("%2d: %s%n", i, row));
        }
        return sb.toString();
    }

    private static String formatDelta(long delta) {
        return (delta >= 0 ? "+" : "") + delta;
    }

    private static void failWithMessageOnly(String message) {
        AssertionError error = new AssertionError(message);
        error.setStackTrace(new StackTraceElement[0]);
        throw error;
    }
}
