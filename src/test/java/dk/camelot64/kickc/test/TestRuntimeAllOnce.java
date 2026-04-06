package dk.camelot64.kickc.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

/**
 * Runtime batch suite: compile each source once per mode, run once per mode.
 */
public class TestRuntimeAllOnce extends TestRuntimeAllTests {

    @BeforeAll
    public static void setUp() {
        setUpSuite("testruntimeallonce", "TestRuntimeAllOnce");
    }

    @AfterAll
    public static void tearDown() {
        tearDownSuite();
    }

    @Override
    protected int runtimeRunsPerMode() {
        return 1;
    }
}


