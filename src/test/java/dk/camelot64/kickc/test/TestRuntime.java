package dk.camelot64.kickc.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;


/**
 * Runtime emulator tests — each source file is its own {@code @Test} method.
 * Extends {@link TestRuntimeBase} to reuse the compile/assemble/bin-dir infrastructure.
 * Implements {@link RuntimeTestMode} to formalise mode-specific hooks
 * ({@link #configureCompiler}, {@link #compilerModeDescription},
 * {@link #runtimeArtifactTag()}) that each concrete test suite overrides.
 */
public abstract class TestRuntime extends TestRuntimeBase implements RuntimeCases {

    @BeforeAll
    public static void setUp() {
        initRuntimeTestOutput("testruntime");
    }

    @AfterAll
    public static void tearDown() {
        cleanupRuntimeTestOutput();
    }
}
