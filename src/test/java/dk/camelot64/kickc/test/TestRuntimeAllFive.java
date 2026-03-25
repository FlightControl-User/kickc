package dk.camelot64.kickc.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

/**
 * Runtime batch suite: compile each source once per mode, run five times per mode.
 */
public class TestRuntimeAllFive extends TestRuntimeAll {

	@BeforeAll
	public static void setUp() {
		setUpSuite("testruntimeallfive", "TestRuntimeAllFive");
	}

	@AfterAll
	public static void tearDown() {
		tearDownSuite();
	}
}



