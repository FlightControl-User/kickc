package kickc.ide.compiler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestKickCCompiler {
    @TempDir Path temp;
    private final KickCCompiler compiler = new KickCCompiler();
    private final List<String> output = new ArrayList<>();
    private final List<Diagnostic> problems = new ArrayList<>();

    @Test
    void includesFollowCompilerSearchOrder() throws Exception {
        Path entry = Path.of("app/main.c");
        Path local = Files.createDirectories(temp.resolve("include/gfx"));
        Path source = local.resolve("draw.h");
        Path beside = Files.createFile(local.resolve("color.h"));
        Path shared = Files.createFile(temp.resolve("include/color.h"));
        assertEquals(beside, compiler.resolveInclude(temp, entry, source, "\"color.h\""));
        assertEquals(shared, compiler.resolveInclude(temp, entry, source, "<color.h>"));
        assertEquals(shared, compiler.resolveInclude(temp, entry, source, "\"../color.h\""));
        Path override = Files.createFile(Files.createDirectory(temp.resolve("app")).resolve("color.h"));
        assertEquals(override, compiler.resolveInclude(temp, entry, source, "<color.h>"));
        assertNull(compiler.resolveInclude(temp, entry, source, "<gfx>"));
    }

    @Test
    void buildsDebugProgramWithProjectAndSdkHeaders() throws Exception {
        assertTrue(compiler.targets(null).keySet().containsAll(List.of("c64", "rt")));
        assertTrue(Files.isRegularFile(compiler.includeDirectory().resolve("stdint.h")));
        Path project = Files.createDirectory(temp.resolve("My Project"));
        Path include = Files.createDirectory(project.resolve("include"));
        Files.writeString(include.resolve("screen.h"), "uint8_t* const SCREEN = (uint8_t*)0x0400;\n");
        Path entry = Files.createDirectory(project.resolve("src")).resolve("main.c");
        Files.writeString(entry, """
                #include <stdint.h>
                #include "screen.h"
                void main() {
                    SCREEN[0] = 1;
                }
                """);

        int exitCode = compiler.compile(project, project.relativize(entry), "c64", output::add, problems::add);
        assertEquals(0, exitCode, () -> String.join("\n", output));
        assertFalse(output.isEmpty());
        assertEquals(project.resolve("build/main.prg"), compiler.program(project, entry));
        for (String extension : List.of("prg", "asm", "dbg", "vs")) {
            assertTrue(Files.size(project.resolve("build/main." + extension)) > 0);
        }
    }

    @Test
    void discoversTargetMetadataInCompilerSearchOrder() throws Exception {
        var sdk = compiler.targets(null);
        assertEquals("pet8032.ld", sdk.get("pet3032").link());
        assertEquals("asm6502.tgt", sdk.get("asm6502").description());
        assertEquals("a26", sdk.get("atari2600").extension());
        Path targets = Files.createDirectory(temp.resolve("target"));
        String machine = """
                {"description":"My machine", "cpu":"MOS6502", "link":"rt.ld", "extension":"bin"}
                """;
        Files.writeString(targets.resolve("local.tgt"), machine);
        Files.writeString(targets.resolve("c64.tgt"), machine);
        Files.writeString(temp.resolve("c64.tgt"), machine.replace("My machine", "Override"));
        Files.writeString(temp.resolve("invalid.tgt"), "{");
        var local = compiler.targets(temp);
        assertEquals("My machine", local.get("local").description());
        assertEquals("Override", local.get("c64").description());
        assertFalse(local.containsKey("invalid"));
        assertEquals(sdk.get("rt"), local.get("rt"));
    }

    @Test
    void explicitProjectTargetOverridesSourceBeforePreprocessing() throws Exception {
        Path entry = Files.writeString(temp.resolve("main.c"), """
                #pragma target(c64)
                #if !defined(__RT__) || defined(__C64__)
                #error Wrong platform macros
                #endif
                void main() { *(char*)0x0400 = 1; }
                """);
        var result = compiler.build(temp, entry, "rt", true, output::add, problems::add);
        assertEquals(0, result.exitCode(), () -> String.join("\n", output));
    }

    @Test
    void refusesToDebugTheWrongMachineWhenSourceOverridesTheProject() throws Exception {
        Path entry = Files.writeString(temp.resolve("main.c"), "#pragma target(c64)\nvoid main() { *(char*)0x0400 = 1; }");
        var error = assertThrows(java.io.IOException.class,
                () -> compiler.compile(temp, entry, "rt", output::add, problems::add));
        assertTrue(error.getMessage().contains("built for c64"), error::getMessage);
    }

    @Test
    void parsesLocationsWithAndWithoutColumns() {
        Path source = temp.resolve("my file.c");
        assertEquals(new Diagnostic(source, 2, 8, false, "Syntax error: unexpected token"),
                Diagnostic.parse(temp, source + ":2:8: error: Syntax error: unexpected token").orElseThrow());
        assertEquals(new Diagnostic(source, 4, 1, true, "Unused"),
                Diagnostic.parse(temp, "my file.c:4: warning: Unused").orElseThrow());
        assertTrue(Diagnostic.parse(temp, "Assembling   ./build/main.prg").isEmpty());
    }
}
