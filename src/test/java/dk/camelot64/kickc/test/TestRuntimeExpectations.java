package dk.camelot64.kickc.test;

import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import dk.camelot64.kickc.runtime.RuntimeTestResult;
import dk.camelot64.kickc.runtime.RuntimeTestResult.Observation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestRuntimeExpectations {
    @Test
    void bindsPointersToThisBuildAndScope(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        var fixture = new RuntimeExpectations().expectPointer(0x400, "main.ptr", 2);
        var file = dir.resolve("program.sym");
        byte[] ram = new byte[65536];
        ram[0x400] = 1;
        ram[0x401] = 9;
        for (String address : List.of("8ff", "9ff")) {
            java.nio.file.Files.writeString(file, ".label ptr=$10\n.label main=$805 {\n  .label ptr=$" + address + "\n}\n");
            var run = fixture.resolve(file.toFile());
            assertEquals(address.equals("8ff"), run.evaluate(ram, ram, List.of()).get(0).matches());
        }
        java.nio.file.Files.writeString(file, ".label ptr=$8ff\n");
        assertThrows(AssertionError.class, () -> fixture.resolve(file.toFile()));
    }

    @Test
    void reportsTheFirstWrongAddressAndDetectsGuardCorruption() {
        RuntimeExpectations fixture = new RuntimeExpectations()
                .fillMemory(0x400, 1001, 0xa5)
                .expectFill(0x400, 1000, 0x20)
                .expectUnchanged(0x7e8, 1);
        byte[] before = new byte[65536];
        fixture.seed(before);
        byte[] after = before.clone();
        java.util.Arrays.fill(after, 0x400, 0x7e9, (byte) 0x20);
        after[0x702] = 0x21;
        List<Observation> checks = fixture.evaluate(before, after, List.of());
        assertEquals(new Observation("bytes", 0x702, "20", "21"), checks.get(0));
        assertEquals(new Observation("unchanged", 0x7e8, "A5", "20"), checks.get(1));
        var exit = new InProcess6502Runtime.ExecutionResult(
                InProcess6502Runtime.StopReason.BRK, 10, 0x804, 255, 40, null, true);
        var report = new RuntimeTestResult("test.c", "normal", exit, 8, 4, 0, checks);
        assertFalse(report.toJson().getBoolean("passed"));
        assertEquals("$0702", report.toJson().getJsonArray("observations").getJsonObject(0).getString("address"));
    }

    @Test
    void resolvesResultPerBuildAndRejectsMissingOrAmbiguousRanges() {
        var fixture = new RuntimeExpectations().expectResult(0x44);
        byte[] ram = new byte[65536];
        ram[0x820] = ram[0x900] = 0x44;
        var a = new TestRuntimeBase.MemoryRegion(0x820, 0x820);
        var b = new TestRuntimeBase.MemoryRegion(0x900, 0x900);
        assertTrue(fixture.evaluate(ram, ram, List.of(a)).get(0).matches());
        assertTrue(fixture.evaluate(ram, ram, List.of(b)).get(0).matches());
        assertFalse(fixture.evaluate(ram, ram, List.of()).get(0).matches());
        assertFalse(fixture.evaluate(ram, ram, List.of(a, b)).get(0).matches());
    }

    @Test
    void emptyChecksCannotPass() {
        assertThrows(IllegalStateException.class, () -> new RuntimeExpectations().seed(new byte[65536]));
        assertThrows(IllegalArgumentException.class, () -> new RuntimeExpectations().expectBytes(0, 256));
    }

    @Test
    void invalidBoardsFailTheirIndependentChecks() {
        var fixture = new RuntimeExpectations()
                .check("moves", RuntimeAlgorithmChecks::knightTour)
                .check("solutions", RuntimeAlgorithmChecks::eightQueens);
        byte[] ram = new byte[65536];
        assertTrue(fixture.evaluate(ram, ram, List.of()).stream().noneMatch(Observation::matches));
    }
}
