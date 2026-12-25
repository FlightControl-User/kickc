package kickc.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Expected diagnostics independent of assembly layout and SSA numbering. */
final class ExpectedCompilerWarnings {
    private static final String CAST = "Warning! Adding boolean cast to non-boolean condition ";
    private static final List<String> PRINTF_STRING = List.of(
            CAST + "printf_string::format_justify_left",
            CAST + "printf_string::padding",
            CAST + "printf_string::padding");

    // Each reachable conversion contributes one cast, even when called several times.
    // Cases without reference logs use the same diagnostics for the same library routines.
    private static List<String> printfNumbers(String... conversions) {
        List<String> warnings = new ArrayList<>();
        for (String conversion : conversions) warnings.add(CAST + conversion + "::started");
        warnings.add(CAST + "printf_number_buffer::format_zero_padding");
        warnings.add(CAST + "printf_number_buffer::format_justify_left");
        warnings.addAll(Collections.nCopies(3, CAST + "printf_number_buffer::padding"));
        return warnings;
    }

    private static List<String> printfNumbersAndStrings(String... conversions) {
        List<String> warnings = printfNumbers(conversions);
        warnings.addAll(PRINTF_STRING);
        return warnings;
    }

    static void verify(String filename, String log) {
        String source = filename.replace('\\', '/');
        if (source.startsWith(CompilerTestSources.DIRECTORY))
            source = source.substring(CompilerTestSources.DIRECTORY.length());
        List<String> expected = switch (source) {
            case "preprocessor/pragma-unknown.c" -> List.of("Warning! Unknown #pragma unknown");
            case "conditions/condition-integer-4.c" -> Collections.nCopies(4, CAST + "main::<temporary>");
            case "strings/strncat-0.c" -> List.of(CAST + "strncat::num", CAST + "*strncat::dst");
            case "strings/printf-1.c", "strings/printf-18.c" -> PRINTF_STRING;
            case "strings/printf-14.c", "strings/stars-2.c",
                    "conditions/test-signed-comparisons.c" -> printfNumbers("uctoa");
            case "strings/strcmp-0.c" -> printfNumbersAndStrings("uctoa");
            case "strings/atoi-1.c", "strings/casting-negative.c", "strings/circlechars.c",
                    "strings/printf-16.c" -> printfNumbers("utoa");
            case "strings/printf-2.c", "strings/stars-1.c" -> printfNumbers("uctoa", "utoa");
            case "algorithms/prng-xorshift.c", "algorithms/rand-1.c" -> printfNumbers("utoa", "ultoa");
            case "strings/printf-12.c" -> printfNumbers("uctoa", "utoa", "ultoa");
            case "strings/printf-13.c", "strings/printf-17.c",
                    "strings/stdlib-string-memchr-1.c" -> printfNumbersAndStrings("utoa");
            case "strings/printf-19.c" -> printfNumbersAndStrings("utoa", "ultoa");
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
