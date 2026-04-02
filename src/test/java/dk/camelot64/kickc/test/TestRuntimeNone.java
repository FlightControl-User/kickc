package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

/**
 * Runtime test suite compiled without uplift and without coalesce.
 * All @Test cases are inherited from {@link TestRuntime}.
 */
public class TestRuntimeNone extends TestRuntime {

    @BeforeAll
    public static void setUp() {
        initRuntimeTestOutput("testruntimenone");
    }

    @AfterAll
    public static void tearDown() {
        cleanupRuntimeTestOutput();
    }

    @Override
    public String compilerModeDescription() {
        return "[testruntimenone] uplift disabled, coalesce disabled";
    }

    @Override
    public String runtimeArtifactTag() {
        return "runtimenone";
    }

    protected static void configureNoneCompiler(Compiler compiler) {
        compiler.setDisableUplift(true);
        compiler.disableCoalesce();
    }

    @Override
    public void configureCompiler(Compiler compiler) {
        configureNoneCompiler(compiler);
    }
}
