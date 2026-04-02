package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

/**
 * Runtime test suite compiled with uplift and coalesce enabled.
 * All @Test cases are inherited from {@link TestRuntime}.
 */
public class TestRuntimeUplifted extends TestRuntime {

    @BeforeAll
    public static void setUp() {
        initRuntimeTestOutput("testruntimeuplifted");
    }

    @AfterAll
    public static void tearDown() {
        cleanupRuntimeTestOutput();
    }

    @Override
    public String compilerModeDescription() {
        return "[testruntimeuplifted] uplift enabled, zero-page coalesce enabled";
    }

    @Override
    public String runtimeArtifactTag() {
        return "runtimeuplifted";
    }

    protected static void configureUpliftedCompiler(Compiler compiler) {
        compiler.setDisableUplift(false);
        compiler.enableZeroPageCoalesce();
    }

    @Override
    public void configureCompiler(Compiler compiler) {
        configureUpliftedCompiler(compiler);
    }

    @Override
    public void configureCompileLog(dk.camelot64.kickc.CompileLog log) {
        super.configureCompileLog(log);
    }
}
