package dk.camelot64.kickc.test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Expected diagnostics from the corresponding src/test/ref logs, independent of assembly layout. */
final class ExpectedCompilerWarnings {
    private static final String CAST = "Warning! Adding boolean cast to non-boolean condition ";

    static void verify(String filename, String log) {
        String source = filename.replace('\\', '/');
        if (source.startsWith(RuntimeProgramCases.DIRECTORY))
            source = source.substring(RuntimeProgramCases.DIRECTORY.length());
        List<String> expected = switch (source) {
            case "preprocessor/pragma-unknown.c" -> List.of("Warning! Unknown #pragma unknown");
            case "conditions/condition-integer-4.c" -> Collections.nCopies(4, CAST + "main::<temporary>");
            case "strings/strncat-0.c" -> List.of(CAST + "strncat::num", CAST + "*strncat::dst");
            case "printf-12.c" -> List.of(
                    CAST + "utoa::started", CAST + "ultoa::started", CAST + "uctoa::started",
                    CAST + "printf_number_buffer::format_zero_padding",
                    CAST + "printf_number_buffer::format_justify_left",
                    CAST + "printf_number_buffer::padding",
                    CAST + "printf_number_buffer::padding",
                    CAST + "printf_number_buffer::padding");
            default -> List.of();
        };
        // Outside the migration, check only sources with a documented warning contract.
        if (expected.isEmpty() && !RuntimeProgramCases.ALL.containsKey(source)) return;
        // Compiler logs also contain echoed C and assembly comments mentioning warnings.
        List<String> actual = log.lines()
                .map(String::strip)
                .filter(line -> line.startsWith("Warning!") || line.startsWith("Warning:"))
                .map(ExpectedCompilerWarnings::normalize)
                .sorted().toList();
        assertEquals(expected.stream().sorted().toList(), actual, "Compiler warnings for " + filename);
    }

    private static String normalize(String line) {
        if (!line.startsWith(CAST)) return line;
        // Ignore SSA versions and temporary numbers but retain the procedure, variable and dereference.
        return line.replaceFirst("#[0-9]+$", "").replaceFirst("::\\$[0-9]+$", "::<temporary>");
    }
}
