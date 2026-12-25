package kickc.test;

import java.util.Locale;
import java.util.Map;

import static kickc.test.RuntimeProgramCases.screen;
import static kickc.test.RuntimeProgramCases.text;

/** RT console output through conio, printf and the CHROUT entry point. */
final class RuntimeConsoleCases {
    private static final int SCREEN = 0x0400;
    private static final int COLORS = 0xd800;
    private static final int WIDTH = 40;
    private static final int WHITE = 1;
    private static final int LIGHT_BLUE = 14;

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("algorithms/prng-xorshift.c", randomNumbers(LIGHT_BLUE));
        cases.put("algorithms/rand-1.c", randomNumbers(WHITE));
        cases.put("strings/kc-ka-string-encoding.c", text("v=e").expectFill(COLORS, 3, LIGHT_BLUE));
        // This fixture passes CHROUT its character through a reserved byte at $ff.
        // CHROUT treats PETSCII $8d as RETURN and displays $5c as screen code $1c.
        cases.put("strings/string-escapes-2.c", text("hello").expectText(SCREEN + WIDTH, "world")
                .expectBytes(SCREEN + WIDTH + 5, 0x1c).allowWrites(0xff, 1)
                .expectFill(COLORS, 5, LIGHT_BLUE).expectFill(COLORS + WIDTH, 6, LIGHT_BLUE));
    }

    private static RuntimeExpectations randomNumbers(int countColor) {
        String title = "generating unique randoms...";
        String count = "found 65535";
        StringBuilder display = new StringBuilder(" ".repeat(25 * WIDTH));
        display.replace(0, title.length() + count.length(), title + count);

        // Both generators start at one and visit every nonzero 16-bit value.
        // Every 256th value is printed down six columns, wrapping after 144 samples.
        int state = 1;
        for (int step = 1; step <= 65535; step++) {
            state = (state ^ (state << 7)) & 0xffff;
            state ^= state >>> 9;
            state = (state ^ (state << 8)) & 0xffff;
            if (step % 256 != 0) continue;
            int sample = step / 256 - 1;
            int row = 1 + sample % 24;
            int column = 3 + 6 * (sample / 24 % 6);
            int offset = row * WIDTH + column;
            display.replace(offset, offset + 5, String.format(Locale.ROOT, "%5d", state));
        }

        int end = title.length() + count.length();
        return screen().expectText(SCREEN, display.toString())
                .expectFill(COLORS, title.length(), WHITE)
                .expectFill(COLORS + title.length(), count.length(), countColor)
                .expectFill(COLORS + end, display.length() - end, LIGHT_BLUE);
    }
}
