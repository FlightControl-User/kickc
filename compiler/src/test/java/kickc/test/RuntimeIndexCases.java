package kickc.test;

import java.util.Map;

import static kickc.test.RuntimeProgramCases.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** Expected arrays and observable pointer operations, independent of linked addresses. */
final class RuntimeIndexCases {
    private static final int SCREEN = 0x0400;

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("arrays/index-pointer-rewrite-0.c", entities(1));
        cases.put("arrays/index-pointer-rewrite-1.c", entities(2));
        cases.put("arrays/index-pointer-rewrite-2.c", entities(1));
        cases.put("arrays/index-pointer-rewrite-3.c", entities(2));
        cases.put("arrays/index-pointer-rewrite-4.c", fibonacci(1));
        cases.put("arrays/index-pointer-rewrite-5.c", fibonacci(2));
        cases.put("arrays/index-pointer-rewrite-6.c", fibonacci(1));
        cases.put("arrays/index-pointer-rewrite-7.c", fibonacci(2));
        cases.put("arrays/index-pointer-rewrite-8.c", balls());
        cases.put("arrays/index-pointer-rewrite-9.c", balls());

        byte[] items = new byte[15];
        for (int i = 0; i < items.length; i++) items[i] = (byte) (i / 5 * 16 + i % 5);
        cases.put("arrays/array-length-symbolic.c", screen().expectSymbolBytes("items", items));
        byte[] offsets = new byte[31 * 2];
        for (int i = 0; i < offsets.length; i += 2) {
            offsets[i] = (byte) 12345;
            offsets[i + 1] = (byte) (12345 >>> 8);
        }
        cases.put("arrays/array-16bit-init.c", screen().expectSymbolBytes("levelRowOff", offsets));

        byte[] plots = new byte[40];
        for (int i = 0; i < plots.length; i++) plots[i] = (byte) i;
        cases.put("constants/const-identification.c", screen().expectBytes(0x1000, plots)
                .expectFill(SCREEN, 11, 2).expectFill(SCREEN + 11, 29, 0));
        cases.put("constants/constref-not-literal-problem.c", screen().expectText(0x8000, "q"));
        cases.put("declarations/cstyle-decl-var-1.c", hex("78 56 34 12"));
        cases.put("pointers/pointer-swap.c", pointerSwap());
        cases.put("pointers/literal-word-pointer-0.c", screen().expectPointer(0x80, "main.str", 0));
        cases.put("pointers/literal-word-pointer-1.c", screen().expectPointer(0x80, "main.str", 0));
        cases.put("types/issue-594-case.c", screen().expectBytes(0x8000, 2));
        // The last four stores overwrite all but the low byte of the word at $ED.
        cases.put("zero-page/pcea-pointer-1.c", screen().expectBytes(0xed, 812 & 255, 12, 12, 12, 12));
        cases.put("zero-page/zpptr.c", screen().expectFill(0x1000, 21, 10));
    }

    private static RuntimeExpectations entities(int width) {
        byte[] values = new byte[25 * width];
        for (int i = 0; i < values.length; i += width) values[i] = 7;
        return screen().expectSymbolBytes("entities", values);
    }

    private static RuntimeExpectations fibonacci(int width) {
        byte[] values = new byte[25 * width];
        int a = 0, b = 1;
        for (int i = 0; i < values.length; i += width) {
            values[i] = (byte) a;
            if (width == 2) values[i + 1] = (byte) (a >>> 8);
            int next = a + b;
            a = b;
            b = next;
        }
        return screen().expectSymbolSnapshot("fibs", values);
    }

    private static RuntimeExpectations balls() {
        byte[] values = new byte[25 * 3];
        for (int i = 0; i < values.length; i += 3) {
            // Position advances by the initial zero velocity before acceleration.
            values[i + 1] = 10;
            values[i + 2] = '*';
        }
        return screen().expectSymbolSnapshot("balls", values);
    }

    private static RuntimeExpectations pointerSwap() {
        var fixture = screen();
        for (int row = 0; row < 4; row++)
            for (int col = 0; col <= 4; col += 2)
                fixture.requireWrites(SCREEN + row * 40 + col, 1);
        return fixture.check("alternating buffer pointer digits", ram -> {
            // The low nibbles of the two linked addresses vary with the compiler mode.
            byte first = ram[SCREEN + 2], second = ram[SCREEN + 4];
            assertNotEquals(first, second);
            assertEquals((byte) '0', ram[SCREEN]);
            for (int row = 1; row < 4; row++) {
                int address = SCREEN + row * 40;
                assertEquals(row % 2 == 1 ? first : second, ram[address]);
                assertEquals(row % 2 == 1 ? second : first, ram[address + 2]);
                assertEquals(ram[address], ram[address + 4]);
            }
        });
    }
}
