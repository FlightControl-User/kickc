package dk.camelot64.kickc.fragment.synthesis.graph;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * JUnit 5 extension that measures wall-clock time for every test method and prints a
 * ranked summary after the suite runs.
 *
 * <p>Each test that exceeds {@link #WARN_MS} is marked ⚠ SLOW; normal tests that exceed
 * {@link #FAIL_MS} cause an {@link AssertionError} so the suite flags them explicitly.
 * Coverage-report sweeps are warning-only because they intentionally execute many fragment
 * generations in one method and are used as diagnostics rather than tight unit-speed budgets.
 *
 * <p>Usage: annotate the test class with
 * {@code @ExtendWith(TimingExtension.class)}.
 */
public class TimingExtension implements BeforeTestExecutionCallback, AfterTestExecutionCallback {

    /** Log a warning when a test exceeds this many milliseconds. */
    private static final long WARN_MS = 200;

    /**
     * Fail the test when it exceeds this many milliseconds.
     * Set high enough not to be flaky on a cold JVM or slow CI box.
     */
    private static final long FAIL_MS = 3_000;

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(TimingExtension.class);

    private static final String START_KEY = "startNanos";

    // Collected per whole class run so we can print a summary at the end.
    // Using ConcurrentHashMap so it is safe even when tests run in parallel.
    static final Map<String, Long> timings = new ConcurrentHashMap<>();

    @Override
    public void beforeTestExecution(ExtensionContext ctx) {
        ctx.getStore(NAMESPACE).put(START_KEY, System.nanoTime());
    }

    @Override
    public void afterTestExecution(ExtensionContext ctx) throws Exception {
        long startNanos = ctx.getStore(NAMESPACE).remove(START_KEY, long.class);
        long elapsedMs  = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

        String name = ctx.getRequiredTestMethod().getName();
        boolean isCoverageReport = "testCoverageReport".equals(name);
        timings.put(name, elapsedMs);

        String tag = elapsedMs >= WARN_MS ? " ⚠ SLOW" : " ✓";
        System.out.printf("  [timing] %-70s %4d ms%s%n", name, elapsedMs, tag);

        if (!isCoverageReport && elapsedMs > FAIL_MS) {
            throw new AssertionError(
                    "Test '" + name + "' exceeded the acceptable time limit: "
                    + elapsedMs + " ms > " + FAIL_MS + " ms");
        }
    }

    /**
     * Prints a sorted summary of all timings collected in this JVM session.
     * Call this from an {@code @AfterAll} method in the test class if you want
     * a ranked table at the end of the run.
     */
    public static void printSummary() {
        if (timings.isEmpty()) return;
        System.out.println();
        System.out.println("══════════════════════════════════════════════════════════════════");
        System.out.printf("  %-70s  %s%n", "Test", "ms");
        System.out.println("──────────────────────────────────────────────────────────────────");
        timings.entrySet().stream()
                .sorted(Comparator.comparingLong(Map.Entry<String, Long>::getValue).reversed())
                .forEach(e -> {
                    String tag = e.getValue() >= WARN_MS ? " ⚠" : "";
                    System.out.printf("  %-70s %4d%s%n", e.getKey(), e.getValue(), tag);
                });
        long total = timings.values().stream().mapToLong(Long::longValue).sum();
        long max   = timings.values().stream().mapToLong(Long::longValue).max().orElse(0);
        System.out.println("──────────────────────────────────────────────────────────────────");
        System.out.printf("  %-70s %4d ms (total)%n", "ALL " + timings.size() + " tests", total);
        System.out.printf("  %-70s %4d ms (slowest)%n", "", max);
        System.out.println("══════════════════════════════════════════════════════════════════");
    }
}



