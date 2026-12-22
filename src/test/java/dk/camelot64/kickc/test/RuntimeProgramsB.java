package dk.camelot64.kickc.test;

import java.util.Arrays;
import java.util.Map;
import java.util.function.IntUnaryOperator;

import static dk.camelot64.kickc.test.RuntimeProgramCases.*;

/** Source-level results for the initializer, loop, numeric and pointer regression programs. */
final class RuntimeProgramsB {
    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("declarations/initializer-0.c", bytes(1, 2, 3));
        cases.put("declarations/initializer-1.c", bytes(1, 0, 2, 0, 3, 0));
        cases.put("declarations/initializer-2.c", bytes(1, 2, 3, 4, 5, 6));
        cases.put("declarations/initializer-3.c", bytes(1, 2, 0, 3, 4, 0, 5, 6, 0));
        cases.put("declarations/initializer-4.c", bytes(1, 2, 3));
        cases.put("declarations/initializer-5.c", bytes(1, 2, 0, 3, 4, 0, 5, 6, 0));
        cases.put("declarations/init-value-npe.c", screen().initialize(0x7000, 99).expectBytes(0x7000, 0));
        cases.put("arrays/inlinearrayproblem.c", text("qwer").expectBytes(0x428, 1, 2, 3, 4));
        byte[] line = series(40, i -> i);
        cases.put("optimization/inline-assignment.c", screen().expectBytes(0x400, line).expectBytes(0x450, line));
        cases.put("optimization/inline-dword-0.c", hex("78 56 34 12"));
        cases.put("optimization/inline-function-if.c", bytes(0x43, 13));
        cases.put("optimization/inline-function-level2.c", plottedLines());
        cases.put("optimization/inline-function-min.c", bytes(3, 13, 12));
        cases.put("optimization/inline-pointer-0.c", text("a"));
        cases.put("optimization/inline-pointer-1.c", text("a").expectText(0x518, "a"));
        cases.put("optimization/inline-pointer-2.c", screen().expectText(0x428, "a"));
        cases.put("optimization/inline-string-3.c", text("c").expectPointer(0x9ffe, "main.STRING", 0));
        cases.put("optimization/inline-string-4.c", screen().expectPointer(0x400, "main.msg", 0).expectWord(0x402, 0));
        cases.put("optimization/inline-word.c", screen().expectText(0x404, "****")
                .expectText(0x504, "****").expectText(0x604, "****"));
        cases.put("optimization/inline-word-0.c", bytes(1, 2));
        cases.put("optimization/inline-word-1.c", bytes(2, 1));
        cases.put("optimization/inline-word-2.c", bytes(2, 1));
        cases.put("arrays/inmemarray.c", text("camelot ".repeat(12) + "camel"));
        cases.put("strings/inmemstring.c", text("camelot ".repeat(125)));
        cases.put("expressions/inner-increment-problem.c", characterCounts());
        cases.put("optimization/intermediates-simple.c", screen().expectBytes(0x400,
                series(50, i -> i / 10 + i / 2 % 5)));
        cases.put("optimization/intermediates-struct.c", bytes(3, 4));

        // KickC typeid codes are 1/2 for unsigned/signed byte, 3/4 for word and 5/6 for dword.
        cases.put("constants/int-literals.c", bytes(1, 1, 2, 2, 3, 3, 3, 4, 4, 4, 5, 5, 6, 6, 6, 3)
                .expectFill(0x410, 984, ' ').expectFill(0xd800, 16, 5));
        cases.put("control-flow/labelgoto-0.c", screen().expectBytes(0x400, series(10, i -> i)).expectText(0x428, "*"));
        cases.put("control-flow/labelgoto-2.c", screen().expectText(0x401, "*").expectUnchanged(0x400, 1));
        cases.put("control-flow/labelgoto-3.c", screen().expectFill(0x400, 256, '*'));
        cases.put("control-flow/labelgoto-5.c", screen().initialize(0x428, 0).expectUnchanged(0x400, 1)
                .expectFill(0x401, 9, '*').expectBytes(0x428, 10));
        cases.put("constants/literal-char-minus-number.c", bytes(0));
        cases.put("constants/literals.c", text("a").expectBytes(0x402, 1)
                .expectText(0x404, "bcde").expectBytes(0x409, 2, 3, 4, 5));
        cases.put("strings/literal-string-array.c", text("hellocruelworld"));
        cases.put("strings/literal-strings.c", text("cml").expectBytes(0x403, 0).expectText(0x428, "cmlt"));
        cases.put("register-allocation/liverange.c", bytes(14, 25));
        cases.put("register-allocation/liverange-1.c", text("cm"));
        cases.put("register-allocation/liverange-10.c", signedAndUnsignedHex());
        cases.put("register-allocation/liverange-6.c", text("hello world!"));
        cases.put("register-allocation/liverange-7.c", screen().expectBytes(0x401, line));
        cases.put("register-allocation/liverange-8.c", screen().expectBytes(0x401, series(80, i -> i / 2)));
        cases.put("register-allocation/liverange-9.c", screen().expectBytes(0x401, series(120, i -> switch (i % 3) {
            case 0 -> '-';
            case 1 -> (i / 3) << 4;
            default -> (i / 3) & 15;
        })));
        cases.put("register-allocation/liverange-call-problem.c", screen().expectWord(0x400, 2).expectWord(0x404, 2));
        cases.put("register-allocation/liverange-problem-0.c", screen().expectBytes(0x401, 0, 0));
        cases.put("declarations/localscope-loops.c", text("aaaaaa").expectText(0x428, "bbbbbb"));
        cases.put("strings/local-string.c", text("message 2 "));

        cases.put("loops/loop-break.c", screen().initialize(0x480, 1)
                .expectFill(0x400, 128, 1).expectUnchanged(0x480, 113));
        cases.put("loops/loop-break-continue.c", text("hellobravenewworld"));
        cases.put("loops/loop-break-nested.c", screen().initialize(0x405, 1).initialize(0x450, 1)
                .expectFill(0x400, 5, 1).expectUnchanged(0x405, 35)
                .expectFill(0x428, 40, 1).expectUnchanged(0x450, 920));
        cases.put("loops/loop-continue.c", skipSpace(0, 240));
        cases.put("loops/loop-for-continue.c", text("hellobravenewworld!"));
        cases.put("loops/loop-for-empty-body.c", text("6"));
        cases.put("loops/loop-for-sideeffect.c", screen().expectText(0x408, "x"));
        cases.put("loops/loophead-problem.c", text("bbb").expectText(0x428, "ab"));
        cases.put("loops/loophead-problem-2.c", bytes(2).expectWord(0x402, 0xff38));
        cases.put("loops/loophead-trivial-1.c", screen().expectFill(0x400, 40, '*'));
        cases.put("loops/loop-memset-min.c", screen().expectFill(0x400, 1000, 3));
        cases.put("loops/loopnest.c", bytes(1));
        cases.put("loops/loopnest2.c", bytes(1));
        cases.put("loops/loopnest3.c", screen().expectFill(0x400, 101, 100));
        cases.put("loops/loop-problem.c", text("5"));
        cases.put("loops/loopsplit.c", bytes(255));
        cases.put("loops/loop-while-continue.c", skipSpace(1, 239));
        cases.put("loops/loop-while-min.c", screen().expectBytes(0x400, series(100, i -> i)));
        cases.put("loops/loop-while-sideeffect.c", screen().expectText(0x408, "x"));

        // The RT entry discards main's return value, so the two programs also publish it in Result.
        cases.put("functions/main-param-0.c", screen().expectUnchanged(0x400, 1024).expectResult(0xa5, 0));
        cases.put("functions/main-param-1.c", bytes(0, 0));
        cases.put("functions/main-return.c", screen().expectUnchanged(0x400, 1024).expectResult(0xa5, 0));
        cases.put("byte-word-operations/makelong-0.c", bytes(99, 0, 99, 0));
        cases.put("byte-word-operations/makelong4-0.c", bytes(9, 9, 9, 9));
        cases.put("byte-word-operations/makelong4-1.c", bytes(4, 3, 2, 1));
        cases.put("byte-word-operations/makeword-0.c", bytes(99, 99));
        cases.put("memory/memcpy-1.c", text("camelot").expectText(0x40a, "camelot")
                .expectText(0x428, "reigns").expectText(0x432, "rules"));
        // The library allocator takes successive blocks from the top of the heap at $a000.
        cases.put("memory/memory-heap.c", bytes(0, 255)
                .expectBytes(0xa000 - 100, series(100, i -> i))
                .expectBytes(0xa000 - 200, series(100, i -> 255 - i))
                .expectUnchanged(0xa000 - 201, 1).expectUnchanged(0xa000, 1));
        cases.put("expressions/minus-precedence-problem.c", bytes(248));
        cases.put("expressions/missing-band.c", bytes(1));
        cases.put("arrays/mixed-array-0.c", bytes(1, 2, 3));
        cases.put("arrays/mixed-array-1.c", bytes(255, 0, 1));
        cases.put("declarations/modglobal.c", bytes(1, 3, 2, 2));
        cases.put("declarations/modglobalmin.c", bytes(1, 4));
        cases.put("arithmetic/mul8u-min.c", screen().expectBytes(0x400, words(36, i -> (i / 6) * (i % 6))));
        cases.put("arithmetic/multiply-1.c", bytes(36));
        cases.put("arithmetic/multiply-2.c", bytes(0, 7, 14, 21, 28));
        cases.put("arithmetic/multiply-2s.c", powersOfTwo());
        cases.put("arithmetic/multiply-2s-left.c", powersOfTwo());
        cases.put("arithmetic/multiply-4.c", bytes(0, 7, 14, 21, 28));
        RuntimeExpectations multiples = screen();
        for (int row = 0; row < 15; row++) {
            int factor = row + 1;
            multiples.expectBytes(0x400 + 40 * row, series(18, i -> i * factor));
        }
        cases.put("arithmetic/multiply-ns.c", multiples);
        cases.put("arrays/nes-array.c", hex("f2 cc 68 24"));
        cases.put("declarations/nomodify-3.c", bytes(7));
        cases.put("types/noop-cast-elimination.c", screen().expectBytes(0x400,
                words(11, i -> 0x1234 + i * (i + 1) / 2)));
        cases.put("declarations/npe-problem-0.c", bytes(0, 0));
        cases.put("constants/null-constant.c", text("ab").expectText(0x450, "ab").expectText(0x4a0, "ab"));
        cases.put("constants/null-constant-1.c", screen().initialize(0x400, 39).expectBytes(0x400, 0, 39));
        cases.put("types/number-conversion.c", bytes(2, 4, 6, 4, 4, 6, 6, 6, 6)
                .expectFill(0xd800, 9, 5)
                .expectBytes(0x428, 1, 1, 3, 3, 5, 3, 3, 5, 5, 5, 5, 5)
                .expectFill(0xd828, 12, 5)
                .expectBytes(0x450, 1, 1, 1, 3, 3, 5, 3, 3, 3, 5, 5, 5, 5, 5)
                .expectFill(0xd850, 14, 5));
        cases.put("types/number-ternary-fail.c", screen().expectBytes(0x400,
                series(41, i -> i % 2 == 0 ? 128 : 0)));
        cases.put("types/number-ternary-fail-3.c", bytes(0, 1, 1, 0, 1, 0, 0, 1)
                .initialize(0xa000, 0, 128, 255, 127, 170, 85, 1, 254).expectUnchanged(0xa000, 8));
        cases.put("types/number-type.c", screen().expectFill(0x400, 13, 12).expectFill(0x428, 12, 244));
        cases.put("declarations/old-keywords.c", screen().expectBytes(0x400, series(100, i -> i / 5 * (i % 5 + 1))));
        cases.put("byte-word-operations/operator-byte0.c", hex("11 79 07 07 20 4f 80 0f 00"));
        cases.put("byte-word-operations/operator-byte0-initializer.c", hex("b3 b5 56 07"));
        cases.put("byte-word-operations/operator-byte0-lvalue-1.c", hex("39 30 01 30 01 02 a0 5b 02 5b 07 87 02 87"));
        cases.put("byte-word-operations/operator-byte1.c", hex("00 01 00 00 4e ff 84 5b 00"));
        cases.put("byte-word-operations/operator-byte2.c", hex("00 00 05 00 00 00 00 1e c6 00"));
        cases.put("byte-word-operations/operator-byte3.c", hex("00 00 13 00 00 00 00 00 ff 00"));
        cases.put("byte-word-operations/operator-lohi-problem.c", screen().expectWord(0x400, 0x2000).expectWord(0x403, 0x2001));
        cases.put("byte-word-operations/operator-lohi-problem-1.c", bytes(128, 0));
        cases.put("byte-word-operations/operator-word0.c", hex("11 00 79 01 07 00 07 00 20 4e 4f ff 80 84 0f 5b 00 00"));
        cases.put("byte-word-operations/operator-word1.c", screen().expectFill(0x400, 12, 0).expectHex(0x40c, "1e 00 c6 ff 00 00"));
        cases.put("conditions/optimize-unsigned-comparisons.c", screen().expectUnchanged(0x400, 1024).expectResult(1));
        cases.put("register-allocation/overlap-allocation.c", screen().expectFill(0x400, 11, '*'));
        cases.put("register-allocation/overlap-allocation-2.c", screen().expectFill(0x400, 9, '*').expectFill(0x40a, 9, '*')
                .expectFill(0x414, 9, '*').expectFill(0x41e, 9, '*'));
        cases.put("preprocessor/platform-default-define.c", text("a"));
        cases.put("arithmetic/plus-0.c", screen().expectFill(0x400, 120, 1).expectFill(0x2000, 120, 2));

        cases.put("pointers/pointer-anding.c", hex("aa 55 aa 55 aa 55").expectHex(0x428, "00 55 00 55 00 55"));
        RuntimeExpectations casts = screen();
        for (int row = 0; row < 4; row++)
            casts.expectHex(0x400 + 40 * row, "29 d7 00 30 00 d0");
        cases.put("pointers/pointer-cast.c", casts);
        cases.put("pointers/pointer-cast-2.c", bytes(1).expectBytes(0x428, 1));
        cases.put("pointers/pointer-cast-3.c", bytes(255));
        cases.put("pointers/pointer-cast-4.c", bytes(0, 0, 1, 0, 2, 0));
        cases.put("pointers/pointer-const.c", text("hello world!")
                .initialize(0xa004, 0xc1, 0x42, 0x83, 0xff, '0').expectUnchanged(0xa004, 5)
                .expectBytes(0x428, 1, 2, 3, 63));
        cases.put("pointers/pointer-const-typedef.c", screen().initialize(0x400, 41).expectFill(0x400, 9, 41));
        cases.put("pointers/pointer-plus-0.c", text("hg"));
        cases.put("pointers/pointer-plus-signed-word.c", screen().expectBytes(0x400 + 390, series(21, i -> i - 10)));
        cases.put("pointers/pointer-pointer-1.c", text("a"));
        cases.put("pointers/pointer-pointer-2.c", text("camelot rex ".repeat(10) + "camelot "));
        cases.put("pointers/pointer-pointer-3.c", text("a").expectText(0x428, "a"));
        cases.put("pointers/pointer-void-0.c", bytes(1234 & 255));
        cases.put("pointers/pointer-void-3.c", text("ab").expectText(0xc001, "ab"));
        cases.put("expressions/post-increment-problem.c", text("camelotx"));
        cases.put("expressions/post-increment-problem-2.c", screen().initialize(0x590, 0, 255)
                .expectBytes(0x590, 0, 255));
    }

    private static byte[] series(int count, IntUnaryOperator at) {
        byte[] values = new byte[count];
        for (int i = 0; i < count; i++) values[i] = (byte) at.applyAsInt(i);
        return values;
    }

    private static byte[] words(int count, IntUnaryOperator at) {
        return series(count * 2, i -> at.applyAsInt(i / 2) >>> (8 * (i % 2)));
    }

    private static RuntimeExpectations plottedLines() {
        byte[] image = new byte[1000];
        Arrays.fill(image, (byte) ' ');
        // The two x coordinates advance a quarter and half a column per row.
        for (int y = 0; y < 10; y++) image[40 * y + 2 + y / 4] = '*';
        for (int y = 0; y < 15; y++) image[40 * y + 4 + y / 2] = '.';
        return screen().expectBytes(0x400, image);
    }

    private static RuntimeExpectations characterCounts() {
        // Cross a word carry boundary and include both ends of the 7-bit character range.
        byte[] input = series(1000, i -> i < 384 ? 42 : i % 128);
        int[] counts = new int[256];
        for (byte value : input) counts[value & 255]++;
        return screen().initialize(0x400, input).expectUnchanged(0x400, input.length)
                .expectSymbolSnapshot("CHAR_COUNTS", words(counts.length, i -> counts[i]));
    }

    private static RuntimeExpectations signedAndUnsignedHex() {
        // Pre-incrementing a char cursor wraps the 340 characters into one page.
        byte[] page = new byte[256];
        int cursor = 0;
        for (int i = -20; i < 60; i++) {
            int value = i < 20 ? i : i - 20;
            if (value < 0) page[++cursor & 255] = '-';
            for (int shift = 12; shift >= 0; shift -= 4) {
                int digit = Math.abs(value) >> shift & 15;
                page[++cursor & 255] = (byte) (digit < 10 ? '0' + digit : digit - 9);
            }
        }
        return screen().expectBytes(0x400, page);
    }

    private static RuntimeExpectations skipSpace(int first, int last) {
        return screen().initialize(0x478, ' ').expectUnchanged(0x478, 1)
                .expectFill(0x400 + first, 120 - first, 0xa6)
                .expectFill(0x479, last - 120, 0xa6);
    }

    private static RuntimeExpectations powersOfTwo() {
        RuntimeExpectations output = screen();
        for (int row = 0; row < 4; row++) {
            int factor = 1 << row;
            output.expectBytes(0x400 + 40 * row, series(11, i -> i * factor));
        }
        return output.expectBytes(0x400 + 5 * 40, series(11, i -> -2 * i));
    }
}
