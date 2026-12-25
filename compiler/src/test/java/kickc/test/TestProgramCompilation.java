package kickc.test;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Compilation and assembly must work independently of snapshot comparisons. */
class TestProgramCompilation extends TestPrograms {
    @Test
    void entrySourcesDeclareTheirMachine() throws IOException {
        Path root = Path.of(testPath);
        try (var files = Files.walk(root)) {
            var problems = files.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".c") && !path.startsWith(root.resolve("build")))
                    .filter(path -> path.getParent().equals(root)
                            || (CompilerTestSources.target(path) == null && CompilerTestSources.hasMain(path)))
                    .map(root::relativize).sorted().toList();
            assertTrue(problems.isEmpty(), "Unclassified or untagged test entries " + problems);
        }
    }

    @Test
    void runtimeSelectionUsesTheEntryDirective(@TempDir Path temp) throws IOException {
        Path source = temp.resolve("example.c");
        Files.writeString(source, """
                // #pragma target(rt)
                /* #pragma target(rtx) */
                char message[] = "#pragma target(rt)";
                """);
        assertNull(CompilerTestSources.target(source));
        assertFalse(CompilerTestSources.hasMain(source));
        assertFalse(CompilerTestSources.isRuntime(null));

        Files.writeString(source, "#pragma target(c64)\n");
        assertEquals("c64", CompilerTestSources.target(source));
        assertFalse(CompilerTestSources.isRuntime("c64"));
        Files.writeString(source, "// Program header\n#pragma target(rt)\nvoid main() {}\n");
        assertEquals("rt", CompilerTestSources.target(source));
        assertTrue(CompilerTestSources.hasMain(source));
        assertTrue(CompilerTestSources.isRuntime(CompilerTestSources.target(source)));
        Files.writeString(source, "#pragma target vic20\n#pragma constructor_for init main\n");
        assertEquals("vic20", CompilerTestSources.target(source));
        Files.writeString(source, "#pragma target(rtx)\n");
        assertEquals("rtx", CompilerTestSources.target(source));
        assertTrue(CompilerTestSources.isRuntime("rtx"));

        Files.writeString(source, "#pragma target(rt\n");
        assertNull(CompilerTestSources.target(source));
        Files.writeString(source, "#pragma target\nrt\n");
        assertNull(CompilerTestSources.target(source));
    }

    @Test
    void buildsExecutableWithoutSnapshots() {
        String program = CompilerTestSources.DIRECTORY + "loops/variants/loophead-problem-2";
        compileSuccessfully(program + ".c");
        assertTrue(getLinkArtifactFile(program, ".prg").length() > 2);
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
