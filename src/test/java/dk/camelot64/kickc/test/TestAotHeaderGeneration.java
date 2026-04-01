package dk.camelot64.kickc.test;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CS5 scaffold for generated `.i` header expectations.
 *
 * <p>Current tests validate committed fixture `.i` snapshots.
 * The real integration test for `.i` generation must compile export-library sources
 * through pass5 and then assert emitted `.i` output.
 */
public class TestAotHeaderGeneration {

    private record HeaderFixture(Path header, List<String> expectedPrototypes) {
    }

    private static final List<HeaderFixture> GENERATED_HEADERS = List.of(
            new HeaderFixture(
                    Path.of("src/test/kc/aotlinker/test1-export-2-functions/calc-lib.i"),
                    List.of(
                            "unsigned char plus(unsigned char a, unsigned char b);",
                            "unsigned char min(unsigned char a, unsigned char b);"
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
                            "void cbm_plot(unsigned char c, unsigned char x, unsigned char y);",
                            "void cbm_line(unsigned char c, unsigned char x1, unsigned char y1, unsigned char x2, unsigned char y2);"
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

            // AOT `.i` files should be annotation-free plain prototypes.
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

    @Disabled("Enable when .i emission is wired in compile flow after pass5.")
    @Test
    public void testGeneratedIHeadersAfterPass5Compilation() {
        // TODO(CS5): Compile export library sources (eg calc-lib.c / plot-lib.c),
        // then assert the generated `.i` files exist and contain plain prototypes.
        // This test must validate compiler output, not committed fixture snapshots.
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



