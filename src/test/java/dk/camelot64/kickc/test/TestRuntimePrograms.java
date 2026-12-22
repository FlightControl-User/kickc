package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Execute the original C sources with the same semantic checks in every compiler mode. */
@Execution(ExecutionMode.SAME_THREAD)
public class TestRuntimePrograms {
    @BeforeAll
    static void setUp() throws IOException {
        TestRuntimeBase.initRuntimeTestOutput("testruntimeprograms");
        Files.writeString(summary(), "program\tmode\tcompile\texecution\tmemory\tresult\tpeakStack\twrites\n");
    }

    private static Path summary() {
        return TestPrograms.getBinDir().toPath().resolve("programs.tsv");
    }

    @AfterAll
    static void tearDown() {
        TestRuntimeBase.cleanupRuntimeTestOutput();
    }

    @TestFactory
    Stream<DynamicTest> programs() {
        Pattern filter = Pattern.compile(System.getProperty("kickc.rt.filter", ".*"));
        String mode = System.getProperty("kickc.rt.mode", "all");
        List<RuntimeTestMode> modes = TestRuntimeAll.ALL_MODES.stream()
                .filter(m -> mode.equals("all") || m.runtimeArtifactTag().equals("runtime" + mode))
                .toList();
        if (modes.isEmpty()) throw new IllegalArgumentException("Unknown RT mode " + mode);
        var selected = RuntimeProgramCases.ALL.entrySet().stream()
                .filter(e -> filter.matcher(e.getKey()).find()
                        || filter.matcher(Path.of(e.getKey()).getFileName().toString()).find()).toList();
        if (selected.isEmpty()) throw new IllegalArgumentException("No RT programs match " + filter);
        return selected.stream().flatMap(entry -> modes.stream().map(m ->
                DynamicTest.dynamicTest(entry.getKey() + " [" + m.runtimeArtifactTag() + "]", () ->
                        new Runner(m).verify(entry.getKey(), entry.getValue()))));
    }

    private static final class Runner extends TestRuntimeBase {
        private final RuntimeTestMode mode;

        Runner(RuntimeTestMode mode) { this.mode = mode; }

        void verify(String name, RuntimeExpectations fixture) throws Exception {
            RuntimeOptions options = new RuntimeOptions().skipScreenImage().expect(fixture);
            String status = "FAIL\t-\t-\t-\t-\t-";
            try {
                var compiled = compileRuntimeProgram(RuntimeProgramCases.DIRECTORY + name, options);
                status = "OK\tERROR\t-\t-\t-\t-";
                var artifacts = runRuntimeProgram(compiled, options);
                var report = artifacts.report();
                var memory = report.memory();
                boolean clean = memory.fault() == null && memory.stackDepth() == 0 && memory.missingBytes() == 0;
                boolean passed = report.observations().stream().allMatch(o -> o.matches());
                String stop = report.execution().returnedByRts() ? "RETURN" : report.execution().stopReason().name();
                status = String.join("\t", "OK", stop,
                        clean ? "OK" : "FAIL", passed ? "PASS" : "FAIL",
                        Integer.toString(memory.maxStackDepth()), Long.toString(memory.writes()));
                compareRuntimeArtifacts(name, artifacts);
            } finally {
                Files.writeString(summary(), name + "\t" + runtimeArtifactTag() + "\t" + status + "\n",
                        StandardOpenOption.APPEND);
            }
        }

        @Override public String runtimeArtifactTag() { return mode.runtimeArtifactTag(); }
        @Override public String compilerModeDescription() { return mode.compilerModeDescription(); }
        @Override public void configureCompiler(Compiler compiler) { mode.configureCompiler(compiler); }
    }
}
