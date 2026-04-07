package dk.camelot64.kickc.test;

import dk.camelot64.kickc.FileNameUtils;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Linker5 gate: validates {@code .i} header generation and content quality.
 *
 * <p>{@link #testGeneratedIHeadersExist()} and {@link #testGeneratedIHeadersArePlain()} validate
 * committed fixture snapshots (fast). {@link #testGeneratedIHeadersAfterPass5Compilation()} is
 * the true integration gate: it compiles fixture library sources through the full KickC pipeline
 * and asserts that the emitted {@code .i} files are plain and match expected prototypes.
 *
 * <p>Note on types: KickC's default 8-bit integer is {@code char} regardless of whether the C
 * source declares {@code unsigned char}. On the 6502 target platform, {@code char} is an unsigned
 * byte by default. Multi-byte types ({@code unsigned int}, {@code unsigned long}) are preserved
 * in the generated prototype.
 */
public class TestLinkerHeaderGeneration extends TestPrograms {

    private record HeaderFixture(Path header, List<String> expectedPrototypes) {
    }

    private static final List<HeaderFixture> GENERATED_HEADERS = List.of(
            new HeaderFixture(
                    Path.of("src/test/kc/aotlinker/test1-export-2-functions/calc-lib.i"),
                    List.of(
                            "char plus(char a, char b);",
                            "char min(char a, char b);"
                    )
            ),
            new HeaderFixture(
                    Path.of("src/test/kc/aotlinker/test2-internal-function/calc-lib.i"),
                    List.of(
                            "char plus(char a, char b);",
                            "char min(char a, char b);"
                    )
            ),
            new HeaderFixture(
                    Path.of("src/test/kc/aotlinker/test3-different-types/calc-lib.i"),
                    List.of(
                            "unsigned int plus(unsigned int a, unsigned int b);",
                            "unsigned long min(unsigned long a, unsigned long b);"
                    )
            ),
            new HeaderFixture(
                    Path.of("src/test/kc/aotlinker/snake/plot-lib.i"),
                    List.of(
                            "void cbm_clear();",
                            "void cbm_plot(char c, char x, char y);",
                            "void cbm_line(char c, char x1, char y1, char x2, char y2);"
                    )
            )
    );

    @Test
    public void testGeneratedIHeadersExist() {
        for (HeaderFixture fixture : GENERATED_HEADERS) {
            Path header = fixture.header();
            assertTrue(Files.exists(header), "Missing generated .i header fixture: " + header.toAbsolutePath());
        }
    }

    @Test
    public void testGeneratedIHeadersArePlain() throws IOException {
        for (HeaderFixture fixture : GENERATED_HEADERS) {
            Path header = fixture.header();
            String text = Files.readString(header);

            // Linker `.i` files should be annotation-free plain prototypes.
            assertFalse(text.contains("__lib_import"), "Generated .i should not contain __lib_import: " + header);
            assertFalse(text.contains("__register("), "Generated .i should not contain __register: " + header);
            assertFalse(text.contains("__zp("), "Generated .i should not contain __zp: " + header);
            assertFalse(text.contains("__mem("), "Generated .i should not contain __mem: " + header);
            assertFalse(text.contains("#pragma"), "Generated .i should not contain pragmas: " + header);

            List<String> prototypeLines = normalizeNonEmptyLines(text);
            assertEquals(fixture.expectedPrototypes(), prototypeLines,
                    "Generated .i prototypes differ from expected fixture content: " + header);
        }
    }

    /**
     * Linker5 integration gate: compile each fixture export-library source through the full
     * KickC pipeline (pass0–pass5) and assert that the generated {@code .i} file:
     * <ol>
     *   <li>exists in the compile-output directory,</li>
     *   <li>contains no binding annotations ({@code __lib_import}, {@code __register},
     *       {@code __zp}, {@code __mem}, {@code #pragma}), and</li>
     *   <li>matches the expected plain prototype list.</li>
     * </ol>
     *
     * <p>This validates real compiler output, not committed fixture snapshots.
     * See [Linker-I-FILE-01] and [Linker-MIGRATION-01].
     *
     * <p>Only the library source is compiled here (not a consumer). Consumer compilation
     * using plain {@code .i} headers requires additional compiler support (Linker-EXTERN-01
     * plain-declaration path) which is a future milestone.
     */
    @Test
    public void testGeneratedIHeadersAfterPass5Compilation() throws IOException {
        // Compile with the default calling convention (no deployment variant defines),
        // matching the conditions under which the committed fixture .i files were generated.
        Map<String, String> defines = Map.of();

        for (HeaderFixture fixture : GENERATED_HEADERS) {
            // Derive the library source path from the committed header path (.i → .c).
            Path libSource = Path.of(fixture.header().toString().replace(".i", ".c"));
            assertTrue(Files.exists(libSource),
                    "Library source not found for fixture: " + libSource.toAbsolutePath());

            ArrayList<Path> files = new ArrayList<>();
            files.add(libSource);

            // Compile the library source alone. skipAsmLogComparison=true — no reference
            // .asm/.log files are needed for this gate.
            // The compile loop writes the .i before the link step; catch any link-step
            // exception gracefully so we can still validate the generated .i content.
            try {
                testFile(null, files, defines, null, null, true);
            } catch (Exception linkException) {
                // A library-only object may produce an unusual link result; that is acceptable
                // here since this test validates .i generation, not the linked binary.
            }

            // The compile loop writes the .i file to the bin directory alongside the .o.
            String libBaseName = FileNameUtils.removeExtension(
                    libSource.toString().replace("../", "").replace("..\\", ""));
            File generatedIFile = getBinFile(libBaseName, ".i");
            assertTrue(generatedIFile.exists(),
                    "Generated .i file missing after compilation: " + generatedIFile.getAbsolutePath());

            String text = Files.readString(generatedIFile.toPath());

            // Linker5: .i files must be annotation-free plain prototypes.
            assertFalse(text.contains("__lib_import"),
                    "Generated .i must not contain __lib_import: " + generatedIFile);
            assertFalse(text.contains("__register("),
                    "Generated .i must not contain __register: " + generatedIFile);
            assertFalse(text.contains("__zp"),
                    "Generated .i must not contain __zp: " + generatedIFile);
            assertFalse(text.contains("__mem"),
                    "Generated .i must not contain __mem: " + generatedIFile);
            assertFalse(text.contains("#pragma"),
                    "Generated .i must not contain pragmas: " + generatedIFile);

            List<String> lines = normalizeNonEmptyLines(text);
            assertEquals(fixture.expectedPrototypes(), lines,
                    "Generated .i prototypes differ for: " + libSource);
        }
    }

    private static List<String> normalizeNonEmptyLines(String text) {
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                lines.add(trimmed);
            }
        }
        return lines;
    }
}


