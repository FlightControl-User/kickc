package dk.camelot64.kickc.test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/** Expected results derived from the problems solved by the larger RT programs. */
final class RuntimeAlgorithmChecks {
    private static final int SCREEN = 0x0400;
    private static final int COLORS = 0xd800;
    private static final int WIDTH = 40;

    private RuntimeAlgorithmChecks() {}

    /** Letters, digits and punctuation used by the RT fixtures in mixed screen code. */
    static int screenCode(char c) {
        return c >= 'a' && c <= 'z' ? c - 'a' + 1 : c;
    }

    static void screenText(byte[] ram, int offset, String expected) {
        for (int i = 0; i < expected.length(); i++) {
            int address = SCREEN + offset + i;
            assertEquals(screenCode(expected.charAt(i)), ram[address] & 0xff,
                    () -> "Screen byte at $%04X in '%s'".formatted(address, expected));
        }
    }

    static void eightQueens(byte[] ram) {
        screenText(ram, 2 * WIDTH, "number of queens:8 ");
        screenText(ram, 6 * WIDTH, "#92:");
        screenText(ram, 7 * WIDTH, " 12345678");
        screenText(ram, 17 * WIDTH, "solutions: 92 ");

        // Check the final printed solution independently of the search order.
        int[] columns = new int[8];
        for (int row = 0; row < 8; row++) {
            int offset = (8 + row) * WIDTH;
            screenText(ram, offset, Integer.toString(row + 1));
            int queen = -1;
            for (int col = 0; col < 8; col++) {
                int cell = ram[SCREEN + offset + 1 + col] & 0xff;
                if (cell == screenCode('Q')) {
                    assertEquals(-1, queen, "Multiple queens in row " + row);
                    queen = col;
                } else {
                    assertEquals(screenCode('-'), cell, "Unexpected square in row " + row);
                }
            }
            assertNotEquals(-1, queen, "Missing queen in row " + row);
            for (int prev = 0; prev < row; prev++) {
                int distance = Math.abs(queen - columns[prev]);
                assertNotEquals(0, distance, "Duplicate queen column " + queen);
                assertNotEquals(row - prev, distance, "Diagonal conflict in rows " + prev + " and " + row);
            }
            columns[row] = queen;
        }
    }

    static void knightTour(byte[] ram) {
        screenText(ram, 2 * WIDTH, "  knights tour - warnsdorff  ");
        screenText(ram, 13 * WIDTH, "  tour complete - 64 squares  ");
        int[] colors = {2, 8, 7, 5, 14, 3, 9, 6, 13, 4, 10, 11, 15, 1, 12, 0};
        int[] square = new int[65];
        Arrays.fill(square, -1);
        for (int pos = 0; pos < 64; pos++) {
            int offset = (4 + pos / 8) * WIDTH + 12 + 2 * (pos % 8);
            int move = 10 * digit(ram, offset) + digit(ram, offset + 1);
            assertTrue(move >= 1 && move <= 64, "Invalid move at square " + pos);
            assertEquals(-1, square[move], "Duplicate move " + move);
            square[move] = pos;
            int color = colors[(move - 1) / 4];
            assertEquals(color, ram[COLORS + offset] & 0xff, "Tens color for move " + move);
            assertEquals(color, ram[COLORS + offset + 1] & 0xff, "Units color for move " + move);
        }
        assertEquals(0, square[1], "Starting square");
        for (int move = 2; move <= 64; move++) {
            int dx = square[move] % 8 - square[move - 1] % 8;
            int dy = square[move] / 8 - square[move - 1] / 8;
            assertEquals(5, dx * dx + dy * dy, "Illegal knight move " + move);
        }
    }

    private static int digit(byte[] ram, int offset) {
        int value = ram[SCREEN + offset] - '0';
        assertTrue(value >= 0 && value <= 9, "Expected digit at screen offset " + offset);
        return value;
    }

    /** Both coalescing tests round up to the next strictly greater even byte. */
    private static int nextEven(int n) {
        return (n + 2) & 0xfe;
    }

    static void coalesceZp(byte[] ram, int resultStart) {
        assertTrue(resultStart >= 0 && resultStart <= ram.length - 16, "Missing 16-byte Result region");
        int v = 0x31, acc = 0, sum = 0;
        for (int i = 0; i < 16; i++) {
            int a = (v + i + 3) & 0xff;
            int b = v ^ i;
            int c = i + 0x10;
            int mix = ((a + b) ^ c) + 0x17;
            mix = ((mix ^ a) + b) ^ 0x5a;
            mix = ((mix + c) ^ b) & 0xff;
            int wave = nextEven(mix + i);
            acc ^= wave;
            sum += wave + i * 3;
            v = mix ^ a ^ wave;
        }
        int[] first = {0xc5, 0x5a, acc, sum >> 8, sum & 0xff, v, (acc + v) & 0xff, (acc ^ sum) & 0xff};
        for (int i = 0; i < 16; i++) {
            int expected = i < 8 ? first[i] : (first[i - 8] + i * 7) & 0xff;
            assertEquals(expected, ram[resultStart + i] & 0xff, "RESULT[" + i + "]");
        }
        screenText(ram, 0, "COAL ZP TEST");
        screenText(ram, WIDTH, "ACC=%02X SUM=%04X V=%02X".formatted(acc, sum, v));
        StringBuilder values = new StringBuilder("R0..");
        for (int value : first) values.append(" %02X".formatted(value));
        screenText(ram, 2 * WIDTH, values.toString());
    }

    static void coalesceSpeed(byte[] ram) {
        int s0 = 0, s1 = 0, s2 = 0, s3 = 0;
        for (int i = 0; i < 96; i++) {
            // Collapse the copy chains, including the sum 1..15 and five increments in kernel_wide.
            int linear = i + 3;
            int branch = nextEven(linear + (i ^ 0x33));
            int cross = (((branch ^ i) + 120) ^ 0x5a) & 0xff;
            int wide = (cross + i + 7 + 5) & 0xff;
            s0 = (s0 + linear) & 0xff;
            s1 = (s1 + branch) & 0xff;
            s2 = (s2 + cross) & 0xff;
            s3 = (s3 + wide) & 0xff;
        }
        screenText(ram, 0, "COALESCE LONG PHASE");
        screenText(ram, WIDTH, "Expect compile coalesce to work hard");
        screenText(ram, 2 * WIDTH, " ".repeat(WIDTH));
        screenText(ram, 3 * WIDTH, "S0=%02x S1=%02x".formatted(s0, s1));
        screenText(ram, 4 * WIDTH, "S2=%02x S3=%02x".formatted(s2, s3));
        screenText(ram, 5 * WIDTH, "MIX=%02x".formatted(((s0 ^ s1) + (s2 ^ s3)) & 0xff));
        screenText(ram, 6 * WIDTH, "DONE");
    }
}
