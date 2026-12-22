package dk.camelot64.kickc.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Linker runtime batch suite — grouped fixture cases where each case executes
 * all four deployment variants across all four optimization modes.
 *
 * <p>Executes the multi-source alphabet and life fixtures through:
 * <ul>
 *   <li>4 deployment variants: mem-stackcall, mem-varcall, zp-stackcall, zp-varcall</li>
 *   <li>4 optimization modes: none, normal, coalesced, uplifted</li>
 * </ul>
 * producing <b>16 compilations per case</b> in total (1 runtime run each).
 *
 * <p>After all test cases complete, {@link #tearDown()} performs per-case
 * cross-validation asserting that every generated {@code .result} file is
 * identical across all deployment variants and optimization modes for that case.
 *
 * <p>Compile / link / runtime metrics are written to
 * {@code target/bin/runtime/testlinkerruntimeallonce-overview.txt}.
 *
 * <p>Extends {@link TestLinker} for multi-source makefile support.
 * Does <em>not</em> extend {@link TestRuntimeAllTests}, so the standard
 * {@code rt/} test battery is not inherited.
 */
public class TestLinkerRuntimeAllOnce extends TestLinker {

    private static final int COMPILE_MODE_COUNT = 4;
    private static final int RUNTIME_RUNS_PER_MODE = 1;
    private static final Map<String, List<String>> CASE_VARIANT_MAKEFILES = Map.of(
            "alphabet", List.of(
                    "src/test/kc/aotlinker/alphabet/mem-stackcall/alphabet-library.m",
                    "src/test/kc/aotlinker/alphabet/mem-varcall/alphabet-library.m",
                    "src/test/kc/aotlinker/alphabet/zp-stackcall/alphabet-library.m",
                    "src/test/kc/aotlinker/alphabet/zp-varcall/alphabet-library.m"
            ),
            "life", List.of(
                    "src/test/kc/aotlinker/life/mem-stackcall/life.m",
                    "src/test/kc/aotlinker/life/mem-varcall/life.m",
                    "src/test/kc/aotlinker/life/zp-stackcall/life.m",
                    "src/test/kc/aotlinker/life/zp-varcall/life.m"
            )
    );

    // key = case id, value = per-case collected normalized runtime results.
    // per-case key format: "<runtimeArtifactTag>:<baseFileName>"
    private static final LinkedHashMap<String, LinkedHashMap<String, String>> CASE_RESULTS = new LinkedHashMap<>();
    private static final LinkedHashMap<String, Integer> CASE_VARIANT_COUNTS = new LinkedHashMap<>();

    private String activeCaseId;

    /** These variants are checked against one another by crossValidateAllCases(). */
    @Override
    protected void checkReference(String baseFileName, String actual,
            java.util.List<dk.camelot64.kickc.runtime.RuntimeTestResult.Observation> checks) throws java.io.IOException {
        if (runtimeRefFile(baseFileName, "result").isFile())
            super.checkReference(baseFileName, actual, checks);
    }

    // ── Suite lifecycle ───────────────────────────────────────────────────────

    @BeforeAll
    public static void setUp() {
        CASE_RESULTS.clear();
        CASE_VARIANT_COUNTS.clear();
        setUpSuite("testlinkerruntimeallonce", "TestLinkerRuntimeAllOnce");
    }

    /**
     * Performs per-case cross-validation, then writes the metrics overview file.
     * Cross-validation is done first so failures are surfaced before cleanup.
     */
    @AfterAll
    public static void tearDown() {
        crossValidateAllCases();
        tearDownSuite();
    }

    // ── Configuration ─────────────────────────────────────────────────────────

    /** One runtime execution per optimization mode (4 modes × 4 variants = 16 total). */
    @Override
    protected int runtimeRunsPerMode() {
        return RUNTIME_RUNS_PER_MODE;
    }

    // ── Result collector hook ─────────────────────────────────────────────────

    /**
     * Delegates to the standard reference comparison, then pushes the normalised
     * result string into the active case bucket for final per-case cross-validation.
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
            if (activeCaseId == null || activeCaseId.isBlank()) {
                throw new IllegalStateException("No active linker runtime case set while collecting results for " + cFile);
            }
            LinkedHashMap<String, String> resultsForCase =
                    CASE_RESULTS.computeIfAbsent(activeCaseId, ignored -> new LinkedHashMap<>());
            String key = runtimeArtifactTag() + ":" + artifacts.baseFileName();
            resultsForCase.put(key, normalizeResultForAddressAgnosticComparison(artifacts.runtimeResult()));
        }
    }

    // ── Grouped case execution ────────────────────────────────────────────────

    private void runSingleVariant(String caseId, String makefile) throws Exception {
        activeCaseId = caseId;
        try {
            compileAndRuntimeMakefile(makefile,
                    new RuntimeOptions()
                            .showScreen()
                            .screenScale(2)
                            .maxInstructions(500000000)
            );
        } finally {
            activeCaseId = null;
        }
    }

    private static String variantDisplayName(String makefile) {
        String normalized = makefile.replace('\\', '/');
        int marker = normalized.indexOf("/aotlinker/");
        if (marker >= 0) {
            return normalized.substring(marker + 1);
        }
        return normalized;
    }

    // ── Per-case cross-validation ─────────────────────────────────────────────

    /**
     * Asserts per-case that all collected {@code .result} files are identical after
     * address-agnostic normalisation. The first collected entry is the baseline;
     * all others are compared against it. All mismatches are gathered and reported
     * together in a single
     * {@link AssertionError}.
     */
    private static void crossValidateAllCases() {
        if (CASE_RESULTS.isEmpty()) {
            System.out.println("Cross-validation skipped: no case results collected.");
            return;
        }
        for (Map.Entry<String, LinkedHashMap<String, String>> entry : CASE_RESULTS.entrySet()) {
            String caseId = entry.getKey();
            LinkedHashMap<String, String> results = entry.getValue();
            int variants = CASE_VARIANT_COUNTS.getOrDefault(caseId, 0);
            int expected = variants * COMPILE_MODE_COUNT * RUNTIME_RUNS_PER_MODE;
            crossValidateSingleCase(caseId, results, expected, variants);
        }
    }

    private static void crossValidateSingleCase(String caseId,
                                                LinkedHashMap<String, String> caseResults,
                                                int expectedCount,
                                                int variants) {
        if (caseResults.size() < 2) {
            System.out.println("Cross-validation skipped for case '" + caseId + "': only "
                    + caseResults.size() + " result(s) collected.");
            return;
        }
        if (expectedCount > 0 && caseResults.size() != expectedCount) {
            AssertionError error = new AssertionError(
                    "Case '" + caseId + "' collected " + caseResults.size() + " result(s), expected "
                            + expectedCount + " (" + variants + " variants x "
                            + COMPILE_MODE_COUNT + " modes x " + RUNTIME_RUNS_PER_MODE + " run(s)/mode).");
            error.setStackTrace(new StackTraceElement[0]);
            throw error;
        }

        Map.Entry<String, String> baselineEntry = caseResults.entrySet().iterator().next();
        String baselineKey = baselineEntry.getKey();
        String baselineResult = baselineEntry.getValue();

        List<String> mismatches = new ArrayList<>();
        for (Map.Entry<String, String> candidate : caseResults.entrySet()) {
            if (candidate.getKey().equals(baselineKey)) {
                continue;
            }
            String diff = computeDiff(baselineKey, candidate.getKey(), baselineResult, candidate.getValue());
            if (!diff.isEmpty()) {
                mismatches.add("  [" + baselineKey + "] vs [" + candidate.getKey() + "]:\n" + diff);
            }
        }

        if (!mismatches.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append("Cross-validation FAILED for case '").append(caseId).append("': ")
              .append(mismatches.size())
              .append(" result(s) differ from baseline [")
              .append(baselineKey)
              .append("] — expected all ")
              .append(caseResults.size())
              .append(" compilations to produce identical output (")
              .append(variants).append(" variants x ")
              .append(COMPILE_MODE_COUNT).append(" modes).\n");
            for (String mismatch : mismatches) {
                sb.append(mismatch).append('\n');
            }
            AssertionError error = new AssertionError(sb.toString());
            error.setStackTrace(new StackTraceElement[0]);
            throw error;
        }

        System.out.println("Cross-validation OK for case '" + caseId + "': all " + caseResults.size()
                + " results are identical (" + variants + " variants x " + COMPILE_MODE_COUNT + " modes).");
    }

    // ── Test cases ────────────────────────────────────────────────────────────

    private DynamicNode buildCaseNode(String caseId) {
        List<String> makefiles = CASE_VARIANT_MAKEFILES.get(caseId);
        if (makefiles == null || makefiles.isEmpty()) {
            throw new IllegalArgumentException("No makefiles configured for case '" + caseId + "'.");
        }
        CASE_VARIANT_COUNTS.put(caseId, makefiles.size());

        List<DynamicNode> variants = new ArrayList<>();
        for (String makefile : makefiles) {
            variants.add(DynamicTest.dynamicTest(
                    variantDisplayName(makefile),
                    () -> runSingleVariant(caseId, makefile)));
        }
        return DynamicContainer.dynamicContainer(caseId, variants);
    }

    @TestFactory
    public Stream<DynamicNode> alphabet() {
        return Stream.of(buildCaseNode("alphabet"));
    }

    @TestFactory
    public Stream<DynamicNode> life() {
        return Stream.of(buildCaseNode("life"));
    }
}
