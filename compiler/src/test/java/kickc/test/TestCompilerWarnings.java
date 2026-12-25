package kickc.test;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestCompilerWarnings {
    private static final String CAST = "Warning! Adding boolean cast to non-boolean condition ";

    @Test
    void requiresTheUnknownPragmaDiagnostic() {
        String pragma = "Warning! Unknown #pragma unknown";
        ExpectedCompilerWarnings.verify("preprocessor/pragma-unknown.c", pragma);
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("preprocessor/pragma-unknown.c", ""));
        assertThrows(AssertionError.class, () ->
                ExpectedCompilerWarnings.verify("preprocessor/pragma-unknown.c", pragma + "Name"));
    }

    @Test
    void leavesUnregisteredSourcesAlone() {
        ExpectedCompilerWarnings.verify("unregistered.c", "Warning! Unknown #pragma unknown");
        ExpectedCompilerWarnings.verify("subfolder/pragma-unknown.c", "");
    }

    @Test
    void rejectsNewWarningsButIgnoresEchoedComments() {
        ExpectedCompilerWarnings.verify("zero-page/zeropage-exhausted.c", "// Tests warning when running out of zeropage-addresses\n"
                + "  // Warning! Unknown #pragma unknown");
        AssertionError failure = assertThrows(AssertionError.class, () ->
                ExpectedCompilerWarnings.verify("declarations/initializer-0.c", "Warning: Complex PHI-value using constant."));
        assertTrue(failure.getMessage().contains("declarations/initializer-0.c"));
        assertTrue(failure.getMessage().contains("Complex PHI-value"));
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("declarations/initializer-0.c",
                "Warning! Unknown fragment for statement [4]\nMissing ASM fragment example"));
    }

    @Test
    void ignoresOrderAndSsaNumbersButChecksTheOperand() {
        String log = CAST + "*strncat::dst#31\r\n" + CAST + "strncat::num#15\r\n";
        ExpectedCompilerWarnings.verify("strings/strncat-0.c", log);
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("strings/strncat-0.c", log.replace("*", "")));
    }

    @Test
    void countsEveryTemporaryCast() {
        String three = CAST + "main::$23\n" + CAST + "main::$17\n" + CAST + "main::$6\n";
        ExpectedCompilerWarnings.verify("conditions/condition-integer-4.c", three + CAST + "main::$32");
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("conditions/condition-integer-4.c", three));
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("conditions/condition-integer-4.c",
                three + CAST + "other::$32"));
    }

    @Test
    void checksRepeatedPrintfPaddingCasts() {
        String padding = CAST + "printf_number_buffer::padding#19\n";
        String log = CAST + "utoa::started#4\n" + CAST + "ultoa::started#4\n" + CAST + "uctoa::started#4\n"
                + CAST + "printf_number_buffer::format_zero_padding#12\n"
                + CAST + "printf_number_buffer::format_justify_left#12\n" + padding.repeat(3);
        ExpectedCompilerWarnings.verify("compiler/strings/printf-12.c", log);
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("strings/printf-12.c", log + padding));
        String missing = log.substring(0, log.length() - padding.length());
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("strings/printf-12.c", missing));
    }

    @Test
    void checksOnlyTheConversionsUsedByEachProgram() {
        String number = CAST + "utoa::started#4\n" + CAST + "ultoa::started#2\n"
                + CAST + "printf_number_buffer::format_zero_padding#0\n"
                + CAST + "printf_number_buffer::format_justify_left#0\n"
                + (CAST + "printf_number_buffer::padding#7\n").repeat(3);
        String string = CAST + "printf_string::format_justify_left#0\n"
                + (CAST + "printf_string::padding#3\n").repeat(2);
        ExpectedCompilerWarnings.verify("compiler\\algorithms\\rand-1.c", number);
        ExpectedCompilerWarnings.verify("strings/printf-18.c", string);
        ExpectedCompilerWarnings.verify("strings/printf-19.c", string + number);
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("strings/printf-19.c", number));
        assertThrows(AssertionError.class, () -> ExpectedCompilerWarnings.verify("algorithms/rand-1.c", number + string));
    }
}
