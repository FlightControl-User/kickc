package dk.camelot64.kickc.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Linker runtime batch suite — {@code aotlinker/alphabet} fixture,
 * all four deployment variants × four optimization modes.
 *
 * <p>Executes the multi-source alphabet fixture through:
 * <ul>
 *   <li>4 deployment variants: mem-stackcall, mem-varcall, zp-stackcall, zp-varcall</li>
 *   <li>4 optimization modes: none, normal, coalesced, uplifted</li>
 * </ul>
 * producing <b>16 compilations</b> in total (1 runtime run each).
 *
 * <p>After all four test methods complete, {@link #tearDown()} performs a
 * <b>16-way cross-validation</b> asserting that every generated {@code .result}
 * file is identical across all deployment variants and optimization modes —
 * confirming that register allocation strategy and memory-model selection do not
 * affect observable program output.
 *
 * <p>Compile / link / runtime metrics are written to
 * {@code target/bin/runtime/testlinkerruntimeallonce-overview.txt}.
 *
 * <p>Extends {@link TestLinker} for multi-source makefile support.
 * Does <em>not</em> extend {@link TestRuntimeAllTests}, so the standard
 * {@code rt/} test battery is not inherited.
 */
public class TestLinkerRuntimeAllOnce extends TestLinker {

    // ── Result collector: key = "mode:baseFileName", value = normalised result ──

    private static final LinkedHashMap<String, String> ALL_RESULTS = new LinkedHashMap<>();

    // ── Suite lifecycle ───────────────────────────────────────────────────────

    @BeforeAll
    public static void setUp() {
        ALL_RESULTS.clear();
        setUpSuite("testlinkerruntimeallonce", "TestLinkerRuntimeAllOnce");
    }

    /**
     * Performs the 16-way cross-validation, then writes the metrics overview file.
     * Cross-validation is done first so failures are surfaced before cleanup.
     */
    @AfterAll
    public static void tearDown() {
        crossValidateAllSixteenResults();
        tearDownSuite();
    }

    // ── Configuration ─────────────────────────────────────────────────────────

    /** One runtime execution per optimization mode (4 modes × 4 variants = 16 total). */
    @Override
    protected int runtimeRunsPerMode() {
        return 1;
    }

    // ── Result collector hook ─────────────────────────────────────────────────

    /**
     * Delegates to the standard reference comparison, then pushes the normalised
     * result string into {@link #ALL_RESULTS} for the final 16-way cross-validation.
     *
     * <p>Key format: {@code "<runtimeArtifactTag>:<baseFileName>"}, e.g.
     * {@code "runtimenone:src/test/kc/aotlinker/alphabet/mem-stackcall/alphabet-library"}.
     * Both the mode tag and the variant-specific subdirectory path differ across all 16
     * runs, so all 16 entries are guaranteed to have distinct keys.
     */
    @Override
    protected void compareRuntimeArtifacts(String cFile, RuntimeArtifacts artifacts) throws Exception {
        super.compareRuntimeArtifacts(cFile, artifacts);
        if (artifacts != null && artifacts.runtimeResult() != null) {
            String key = runtimeArtifactTag() + ":" + artifacts.baseFileName();
            ALL_RESULTS.put(key, normalizeResultForAddressAgnosticComparison(artifacts.runtimeResult()));
        }
    }

    // ── 16-way cross-validation ───────────────────────────────────────────────

    /**
     * Asserts that all collected {@code .result} files are identical after address-agnostic
     * normalisation.  The first collected entry is the baseline; all others are compared
     * against it.  All mismatches are gathered and reported together in a single
     * {@link AssertionError}.
     */
    private static void crossValidateAllSixteenResults() {
        if (ALL_RESULTS.size() < 2) {
            System.out.println("Cross-validation skipped: only " + ALL_RESULTS.size() + " result(s) collected.");
            return;
        }

        Map.Entry<String, String> baselineEntry = ALL_RESULTS.entrySet().iterator().next();
        String baselineKey    = baselineEntry.getKey();
        String baselineResult = baselineEntry.getValue();

        List<String> mismatches = new ArrayList<>();
        for (Map.Entry<String, String> entry : ALL_RESULTS.entrySet()) {
            if (entry.getKey().equals(baselineKey)) {
                continue;
            }
            String diff = computeDiff(baselineKey, entry.getKey(), baselineResult, entry.getValue());
            if (!diff.isEmpty()) {
                mismatches.add("  [" + baselineKey + "] vs [" + entry.getKey() + "]:\n" + diff);
            }
        }

        if (!mismatches.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append("16-way cross-validation FAILED: ")
              .append(mismatches.size())
              .append(" result(s) differ from baseline [")
              .append(baselineKey)
              .append("] — expected all ")
              .append(ALL_RESULTS.size())
              .append(" compilations to produce identical output "
                    + "(4 variants × 4 modes must yield the same screen content):\n");
            for (String m : mismatches) {
                sb.append(m).append('\n');
            }
            AssertionError error = new AssertionError(sb.toString());
            error.setStackTrace(new StackTraceElement[0]);
            throw error;
        }

        System.out.println("Cross-validation OK: all " + ALL_RESULTS.size()
                + " results are identical (4 variants × 4 modes).");
    }

    // ── Test cases ────────────────────────────────────────────────────────────

    @Test
    public void testAlphabetMemStackcall() throws Exception {
        compileAndRuntimeMakefile(
                "src/test/kc/aotlinker/alphabet/mem-stackcall/alphabet-library.m");
    }

    @Test
    public void testAlphabetMemVarcall() throws Exception {
        compileAndRuntimeMakefile(
                "src/test/kc/aotlinker/alphabet/mem-varcall/alphabet-library.m");
    }

    @Test
    public void testAlphabetZpStackcall() throws Exception {
        compileAndRuntimeMakefile(
                "src/test/kc/aotlinker/alphabet/zp-stackcall/alphabet-library.m");
    }

    @Test
    public void testAlphabetZpVarcall() throws Exception {
        compileAndRuntimeMakefile(
                "src/test/kc/aotlinker/alphabet/zp-varcall/alphabet-library.m");
    }
}

