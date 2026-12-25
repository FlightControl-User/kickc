package kickc.test;

import java.util.Locale;
import java.util.Map;

import static kickc.test.RuntimeProgramCases.screen;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Expected text, colors and computed screen buffers for RT output tests. */
final class RuntimeOutputCases {
    private static final int SCREEN = 0x0400;
    private static final int COLORS = 0xd800;
    private static final int WIDTH = 40;
    private static final int SIZE = WIDTH * 25;

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("strings/strcmp-0.c", stringComparisons());
        cases.put("conditions/test-signed-comparisons.c", signedComparisons());
        cases.put("register-allocation/coalesce-speed-test.c", coalescing());
        cases.put("screen/screen-show-spiral.c", spiral());
        cases.put("algorithms/atarixl-md5b.c", registerTrace());
    }

    private static RuntimeExpectations stringComparisons() {
        String[] messages = {
                "a<b strcmp()", "aaa<aab strcmp()", "aa<aaa strcmp()", "x=x strcmp()", "qwez=qwez strcmp()",
                "q>k strcmp()", "kkkq>kkkp strcmp()", "kkkq>kkk strcmp()",
                "aaax<aabx strncmp(3)", "qwe>qee strncmp(2)", "aab=aac strncmp(2)", "qwex=qwea strncmp(3)",
                "aa<aacx strncmp(3)", "aa<ab memcmp(2)", "x=x memcmp(2)", "xy=xz memcmp(1)", "qwez>qwex memcmp(4)"
        };
        RuntimeExpectations result = screen();
        for (int i = 0; i < messages.length; i++) {
            String line = "ok! " + messages[i];
            result.expectText(SCREEN + i * WIDTH, line).expectFill(COLORS + i * WIDTH, line.length(), 5);
        }
        return result;
    }

    private static RuntimeExpectations signedComparisons() {
        StringBuilder display = new StringBuilder(" ".repeat(SIZE));
        String header = " val  <-50 < 0  < 50 >-50 > 0  >50  ";
        display.replace(0, header.length(), header);
        for (int value = -100, offset = WIDTH; value <= 100; value += 10, offset += WIDTH) {
            String line = String.format(Locale.ROOT, "%4d    %d    %d    %d    %d    %d    %d",
                    value, value < -50 ? 1 : 0, value < 0 ? 1 : 0, value < 50 ? 1 : 0,
                    value > -50 ? 1 : 0, value > 0 ? 1 : 0, value > 50 ? 1 : 0);
            display.replace(offset, offset + line.length(), line);
        }
        return screen().expectText(SCREEN, display.toString()).expectFill(COLORS, SIZE, 14);
    }

    private static RuntimeExpectations coalescing() {
        String[] lines = {
                "COALESCE SPEED TEST", "", "T1: Simple chains = 10", "T2: Loop assigns = 5f",
                "T3: Nested loops = 64", "T4: Arithmetic = 0f", "T5: Multi chains = 06", "T6: Conditionals = 0b",
                "T7: Array access = 0d", "T8: Heavy stress = 08", "T9: Loop accumul = be", "T10: Expr trees = 14",
                "", "ALL TESTS COMPLETE"
        };
        // The clear loop touches just the first 250 bytes.
        RuntimeExpectations result = screen().requireWrites(SCREEN, 250);
        for (int row = 0; row < lines.length; row++)
            if (!lines[row].isEmpty()) result.expectText(SCREEN + row * WIDTH, lines[row]);
        return result;
    }

    private static RuntimeExpectations registerTrace() {
        String[] lines = {
                "00 67 ef 98", "00 98 f0 ef", "01 98 f0 ef", "01 ef f1 f0",
                "02 ef f1 f0", "02 f0 f2 f1", "03 f0 f2 f1", "03 f1 f3 f2"
        };
        StringBuilder display = new StringBuilder(" ".repeat(1024));
        for (int row = 0; row < lines.length; row++)
            display.replace(row * WIDTH, row * WIDTH + lines[row].length(), lines[row]);
        return screen().expectText(SCREEN, display.toString());
    }

    private static RuntimeExpectations spiral() {
        // malloc allocates downwards from $a000, first the two screens, then 48 squares.
        int distances = 0xa000 - SIZE;
        int angles = distances - SIZE;
        int squares = angles - 48 * 2;
        byte[] radii = new byte[SIZE];
        byte[] directions = new byte[SIZE];
        for (int i = 0; i < SIZE; i++) {
            int dx = 2 * (i % WIDTH) - 39;
            int dy = 2 * (i / WIDTH) - 24;
            radii[i] = (byte) Math.sqrt(dx * dx + dy * dy);
            directions[i] = (byte) Math.round(Math.atan2(dy, dx) * 128 / Math.PI);
        }
        RuntimeExpectations result = screen().expectFill(SCREEN, SIZE, 0) // '@' in mixed screen codes
                .expectBytes(distances, radii).requireWrites(angles, SIZE);
        for (int i = 0; i < 48; i++) result.expectWord(squares + 2 * i, i * i);
        return result.check("spiral angles", ram -> {
            for (int i = 0; i < SIZE; i++) {
                // Allow one step of rounding in the 8-bit CORDIC angle, wrapping at 256.
                int error = (byte) (ram[angles + i] - directions[i]);
                assertTrue(Math.abs(error) <= 1, "Angle error at screen offset " + i + " was " + error);
            }
        });
    }
}
