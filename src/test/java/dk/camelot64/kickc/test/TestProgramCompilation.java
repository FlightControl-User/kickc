package dk.camelot64.kickc.test;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

/** Compilation and assembly must work independently of snapshot comparisons. */
class TestProgramCompilation extends TestPrograms {
    @Test
    void buildsExecutableWithoutSnapshots() {
        compileSuccessfully("rt/loops/variants/loophead-problem-2.c");
        assertTrue(getLinkArtifactFile("rt/loops/variants/loophead-problem-2", ".prg").length() > 2);
    }

    @Test
    void expectedDiagnosticStillRequired() {
        assertError("failure/array-length-mismatch.c", "Array length mismatch", false);
    }

    @Test
    void missingAndEmptyAssemblyFail() throws IOException {
        File asm = getBinFile("missing", ".asm");
        File binary = getBinFile("missing", ".prg");
        File log = getBinFile("missing", ".log");
        assertThrows(AssertionError.class, () -> assemble(asm, binary, log));
        Files.createFile(asm.toPath());
        assertThrows(AssertionError.class, () -> assemble(asm, binary, log));
    }

    @Test
    void assemblerFailureCannotReusePreviousBinary() throws IOException {
        File asm = getBinFile("asm/broken", ".asm");
        File binary = getBinFile("broken", ".prg");
        File fallback = getBinFile("asm/broken", ".prg");
        Files.writeString(asm.toPath(), "*=$0801\n.error \"deliberate test error\"\n");
        Files.writeString(binary.toPath(), "stale");
        Files.writeString(fallback.toPath(), "stale");
        AssertionError failure = assertThrows(AssertionError.class,
                () -> assemble(asm, binary, getBinFile("broken", ".log")));
        assertTrue(failure.getMessage().contains("KickAssembler"), failure::getMessage);
        assertFalse(binary.exists());
        assertFalse(fallback.exists());
    }
}
