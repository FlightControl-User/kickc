package kickc.test.runtime;

import kickc.runtime.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Assertions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public class TestPrgFiles6502Runtime {

    /**
     * Provides all .prg files found in ../../compiler/src/test/ref and ../../compiler/src/test/kc/examples/c64/krillload and ../../compiler/src/test/kc/complex/borderline_pacman.
     */
    static List<Path> prgFiles() throws IOException {
        try (Stream<Path> ref = Files.walk(Path.of("../../compiler/src/test/ref")).filter(p -> p.toString().endsWith(".prg"));
             Stream<Path> krill = Files.walk(Path.of("../../compiler/src/test/kc/examples/c64/krillload")).filter(p -> p.toString().endsWith(".prg"));
             Stream<Path> pacman = Files.walk(Path.of("../../compiler/src/test/kc/complex/borderline_pacman")).filter(p -> p.toString().endsWith(".prg"))) {
            return Stream.concat(Stream.concat(ref, krill), pacman).toList();
        }
    }

    @ParameterizedTest
    @MethodSource("prgFiles")
    public void testPrgFile(Path prgPath) throws IOException {
        byte[] prg = Files.readAllBytes(prgPath);
        InProcess6502Runtime runtime = new InProcess6502Runtime();
        PrgLoader.LoadedPrg loadedPrg = PrgLoader.loadToMemory(prg, runtime.getMemory());
        runtime.resetTo(loadedPrg.startAddress());
        InProcess6502Runtime.ExecutionResult result = runtime.runUntilStop(10000);
        // Save screen output for review
        String testName = "prgfile-" + prgPath.getFileName().toString();
        saveResultScreen(testName, runtime.getMemory());
        // Save instruction log
        saveInstructionLog(testName, runtime.getInstructionLog());
        // Log stop reason
        System.out.println("Test " + prgPath.getFileName() + ": " + result.stopReason());
        // Basic assertion: program must stop (BRK or TIMEOUT)
        Assertions.assertTrue(result.stopReason() == InProcess6502Runtime.StopReason.BRK || result.stopReason() == InProcess6502Runtime.StopReason.TIMEOUT);
    }

    private static void saveResultScreen(String testName, byte[] memory) throws IOException {
        // Reuse existing saveResultScreen logic from TestInProcess6502Runtime
        TestInProcess6502Runtime.saveResultScreen(testName, memory);
    }

    private static void saveInstructionLog(String testName, List<String> log) throws IOException {
        Path logPath = Path.of("target", testName + ".log.txt");
        Files.write(logPath, log);
    }
}
