package kickc.test;

import org.junit.jupiter.api.Test;

import javax.json.Json;
import javax.json.JsonObject;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

/** Negative controls exercise the entire compiler, emulator and reporting path. */
class TestRuntimeProtection extends TestRuntimeBase {
    @Override public String runtimeArtifactTag() { return "protection"; }

    private JsonObject report(String base) throws IOException {
        var path = getBinFile(CompilerTestSources.DIRECTORY + base, runtimeExt("json")).toPath();
        try (var reader = Json.createReader(Files.newInputStream(path))) {
            var json = reader.readObject();
            assertFalse(json.getBoolean("passed"));
            return json;
        }
    }

    @Test
    void guardOverridesAnOtherwiseValidOutput() throws Exception {
        var fixture = new RuntimeExpectations().fillMemory(0x400, 1000, 0xa5)
                .expectFill(0x400, 1000, 0x20).guard(0x7e7, 1);
        var failure = assertThrows(AssertionError.class, () ->
                compileAndRuntime(CompilerTestSources.DIRECTORY + "screen/variants/fillscreen-1.c", new RuntimeOptions().expect(fixture)));
        assertTrue(failure.getMessage().contains("guard write"), failure::getMessage);
        var json = report("screen/variants/fillscreen-1");
        assertEquals("MEMORY_VIOLATION", json.getString("termination"));
        var fault = json.getJsonObject("memory").getJsonObject("violation");
        assertEquals(json.getInt("pc"), fault.getInt("pc"));
        assertEquals(0x7e7, fault.getInt("address"));
        assertEquals(0xa5, fault.getInt("previousValue"));
        assertEquals(0x20, fault.getInt("attemptedValue"));
    }

    @Test
    void reservedChroutByteRequiresExplicitWritePermission() throws Exception {
        // The normal fixture allows the program's store to $ff. Reserving it
        // prevents linker allocation but does not permit the store at runtime.
        var fixture = new RuntimeExpectations().expectBytes(0x400, 8);
        var failure = assertThrows(AssertionError.class, () ->
                compileAndRuntime(CompilerTestSources.DIRECTORY + "strings/string-escapes-2.c", new RuntimeOptions().expect(fixture)));
        assertTrue(failure.getMessage().contains("unallocated zero page"), failure::getMessage);
        var json = report("strings/string-escapes-2");
        assertEquals("MEMORY_VIOLATION", json.getString("termination"));
        assertEquals(0xff, json.getJsonObject("memory").getJsonObject("violation").getInt("address"));
    }

    @Test
    void matchingInitialValueCannotHideAMissingStore() throws Exception {
        var fixture = new RuntimeExpectations().expectResult(100)
                .initialize(0x400, 42).expectBytes(0x400, 42);
        var failure = assertThrows(AssertionError.class, () ->
                compileAndRuntime(CompilerTestSources.DIRECTORY + "loops/loop100.c", new RuntimeOptions().expect(fixture)));
        assertTrue(failure.getMessage().contains("missing output writes at $0400"), failure::getMessage);
        var json = report("loops/loop100");
        assertEquals("RETURN", json.getString("termination"));
        assertEquals(1, json.getJsonObject("memory").getInt("missingBytes"));
    }

    @Test
    void inputCannotReplaceTheLinkedEntryPoint() {
        var fixture = new RuntimeExpectations().expectBytes(0x400, 8).initialize(0x801, 0);
        var failure = assertThrows(AssertionError.class, () ->
                compileAndRuntime(CompilerTestSources.DIRECTORY + "screen/variants/helloworld0.c", new RuntimeOptions().expect(fixture)));
        assertTrue(failure.getMessage().contains("fixture overwrote code at $0801"), failure::getMessage);
    }

    @Test
    void stackLimitIncludesTheEntryCall() throws Exception {
        var fixture = new RuntimeExpectations().expectResult(40).limitStack(1);
        var failure = assertThrows(AssertionError.class, () ->
                compileAndRuntime(CompilerTestSources.DIRECTORY + "loops/loopmin.c", new RuntimeOptions().expect(fixture)));
        assertTrue(failure.getMessage().contains("stack overflow"), failure::getMessage);
        var memory = report("loops/loopmin").getJsonObject("memory");
        assertEquals(1, memory.getInt("maxStackDepth"));
        assertEquals(0x801, memory.getJsonObject("violation").getInt("pc"));
    }
}
