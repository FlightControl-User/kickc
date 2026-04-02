package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

/**
 * Runtime test suite compiled without uplift while keeping the normal coalesce behavior.
 * All @Test cases are inherited from {@link TestRuntime}.
 */
public class TestRuntimeNormal extends TestRuntime {

    @BeforeAll
    public static void setUp() {
        initRuntimeTestOutput("testruntimenormal");
    }

    @AfterAll
    public static void tearDown() {
        cleanupRuntimeTestOutput();
    }

    @Override
    public String compilerModeDescription() {
        return "[testruntimenormal] uplift disabled, normal coalesce behavior";
    }

    @Override
    public String runtimeArtifactTag() {
        return "runtimenormal";
    }

    protected static void configureNormalCompiler(Compiler compiler) {
        compiler.setDisableUplift(true);
    }

    @Override
    public void configureCompiler(Compiler compiler) {
        configureNormalCompiler(compiler);
    }
}

