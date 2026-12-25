package kickc.test;

import java.util.Arrays;
import java.util.Map;

import static kickc.test.RuntimeAlgorithmChecks.screenCode;
import static kickc.test.RuntimeAlgorithmChecks.screenText;
import static kickc.test.RuntimeProgramCases.screen;
import static kickc.test.RuntimeProgramCases.text;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Expected RT screen contents for the standalone text and formatting tests. */
final class RuntimeTextCases {
    private static final int SCREEN = 0x0400;
    private static final int COLORS = 0xd800;
    private static final int WIDTH = 40;
    private static final int SIZE = WIDTH * 25;
    private static final int LIGHT_BLUE = 14;
    private static final String[] STARS = {"50 50", "40 70", "30 20", "70 10", "40 80"};

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("strings/atoi-1.c", cleared("1234", "-5678"));
        cases.put("strings/casting-negative.c", cleared("-4", "-3", "-2", "-1", "0"));
        cases.put("strings/circlechars.c", circle());
        cases.put("strings/function-pointer-noarg-call-14.c", console("hello world!"));
        cases.put("strings/printf-1.c", cleared("       cml", "     rules", "cml       ", "rules     "));
        cases.put("strings/printf-2.c", cleared("   -77", "+00143", "D80       "));
        cases.put("strings/printf-10.c", text("Hello, I am Jesper. who are you?"));
        cases.put("strings/printf-11.c", text("Commodore is 0156 cool"));
        cases.put("strings/printf-12.c", formattedTypes());
        cases.put("strings/printf-13.c", cleared(
                "%3s  '  x' ' xx' 'xxx' 'xxxx'",
                "%-3s 'x  ' 'xx ' 'xxx' 'xxxx'",
                "%3d  '  1' ' 11' '111' '1111'",
                "%-3d '-2 ' '-22' '-222' '-2222'",
                "%+3d  ' +3' '-44' '+555' '-6666'",
                "%03d '001' '011' '111' '1111'",
                "%o   '1' '13' '157' '2127'",
                "%x   '1' 'b' '6f' '457'",
                "%X   '1' 'B' '6F' '457'"));
        cases.put("strings/printf-14.c", cleared("7"));
        cases.put("strings/printf-15.c", cleared("Lone 1", "Lone 2"));
        cases.put("strings/printf-16.c", cleared(
                "%d %d:     1 2", "%1$d %2$d: 1 2", "%1$d %1$d: 1 1", "%2$d %2$d: 2 2", "%2$d %1$d: 2 1"));
        // snprintf's six-byte buffer includes the terminating zero.
        cases.put("strings/printf-17.c", text("hello world! hello world! hello 3+b! hi 22"));
        cases.put("strings/printf-18.c", console("-hello world!- -hello world!-"));
        cases.put("strings/printf-19.c", text("hello world! hello world! hello 3+b! hi 22222222! "));
        cases.put("strings/stars-1.c", starPointers());
        cases.put("strings/stars-2.c", cleared(STARS));
        cases.put("strings/stdlib-string-memchr-1.c", memchr());
    }

    private static RuntimeExpectations console(String message) {
        return text(message).expectFill(COLORS, message.length(), LIGHT_BLUE);
    }

    private static String display(String... lines) {
        StringBuilder display = new StringBuilder(" ".repeat(SIZE));
        for (int i = 0; i < lines.length; i++) {
            int offset = i * WIDTH;
            display.replace(offset, offset + lines[i].length(), lines[i]);
        }
        return display.toString();
    }

    private static RuntimeExpectations cleared(String... lines) {
        return screen().expectText(SCREEN, display(lines)).expectFill(COLORS, SIZE, LIGHT_BLUE);
    }

    private static RuntimeExpectations memchr() {
        String[] lines = {"ok! finding a", "ok! not finding a"};
        byte[] colors = new byte[SIZE];
        Arrays.fill(colors, (byte) LIGHT_BLUE);
        for (int i = 0; i < lines.length; i++)
            Arrays.fill(colors, i * WIDTH, i * WIDTH + lines[i].length(), (byte) 5);
        return screen().expectText(SCREEN, display(lines)).expectBytes(COLORS, colors);
    }

    private static RuntimeExpectations circle() {
        StringBuilder cells = new StringBuilder(" ".repeat(SIZE));
        for (int i = 0; i < SIZE; i++) {
            double dx = i % WIDTH - 19.5;
            int dy = i / WIDTH - 12;
            if (dx * dx + dy * dy < 81) cells.setCharAt(i, '*');
        }
        String count = "250 chars";
        cells.replace(0, count.length(), count);
        return screen().expectText(SCREEN, cells.toString()).expectFill(COLORS, count.length(), LIGHT_BLUE);
    }

    private static RuntimeExpectations formattedTypes() {
        return screen().requireWrites(SCREEN, SIZE).expectFill(COLORS, SIZE, LIGHT_BLUE)
                .check("printf conversions", ram -> {
                    int pointer = pointerAt(ram, WIDTH + "A pointer: ".length());
                    assertEquals(screenCode('x'), ram[pointer] & 255);
                    screenText(ram, 0, display(
                            "A char: x", "A pointer: " + Integer.toHexString(pointer), "A percent: %",
                            "A signed char: -12", "An unsigned char: 34", "A signed int: -1234",
                            "An unsigned int: 5678", "A signed long: -123456", "An unsigned long: 567890"));
                });
    }

    private static RuntimeExpectations starPointers() {
        return screen().requireWrites(SCREEN, SIZE).expectFill(COLORS, SIZE, LIGHT_BLUE)
                .check("array of star structures", ram -> {
                    int first = pointerAt(ram, 0);
                    assertTrue(first + 4 * STARS.length <= ram.length);
                    String[] lines = new String[STARS.length];
                    for (int row = 0; row < lines.length; row++) {
                        int address = first + 4 * row;
                        assertEquals(STARS[row], (ram[address] & 255) + " " + (ram[address + 1] & 255));
                        lines[row] = Integer.toHexString(address) + " " + STARS[row];
                    }
                    screenText(ram, 0, display(lines));
                });
    }

    /** %p prints a variable-width hexadecimal address in mixed screen codes. */
    private static int pointerAt(byte[] ram, int offset) {
        int address = 0;
        for (int i = 0; i < 4; i++) {
            int code = ram[SCREEN + offset + i] & 255;
            if (code == ' ') break;
            int digit = code >= 1 && code <= 6 ? code + 9 : code - '0';
            assertTrue(digit >= 0 && digit < 16, "Invalid pointer digit");
            address = 16 * address + digit;
        }
        assertTrue(address > 0, "Null pointer");
        return address;
    }
}
