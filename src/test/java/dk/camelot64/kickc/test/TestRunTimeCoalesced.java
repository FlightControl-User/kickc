package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

/**
 * Runtime test suite compiled without uplift and with zero-page coalesce enabled.
 * All @Test cases are inherited from {@link TestRuntime}.
 */
public class TestRuntimeCoalesced extends TestRuntime {

    @BeforeAll
    public static void setUp() {
        initRuntimeTestOutput("testruntimecoalesced");
    }

    @AfterAll
    public static void tearDown() {
        cleanupRuntimeTestOutput();
    }

    @Override
    public String compilerModeDescription() {
        return "[testruntimecoalesced] uplift disabled, zero-page coalesce enabled";
    }

    @Override
    public String runtimeArtifactTag() {
        return "runtimecoalesced";
    }

    public static void configureCoalescedCompiler(Compiler compiler) {
        compiler.setDisableUplift(true);
        compiler.enableZeroPageCoalesce();
    }

    @Override
    public void configureCompiler(Compiler compiler) {
        configureCoalescedCompiler(compiler);
    }
}
