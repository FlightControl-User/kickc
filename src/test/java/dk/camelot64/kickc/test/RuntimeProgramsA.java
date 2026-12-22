package dk.camelot64.kickc.test;

import java.util.Map;
import java.util.function.IntUnaryOperator;

import static dk.camelot64.kickc.test.RuntimeProgramCases.*;

/** Expected results of the address through include-define programs. */
final class RuntimeProgramsA {

    private static final int SCREEN = 0x0400;

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("addresses/address-0.c", addressedCounter(0x02));
        cases.put("addresses/address-1.c", addressedCounter(0x02));
        cases.put("addresses/address-2.c", addressedCounter(0x2000));
        cases.put("addresses/address-3.c", addressedCounter(0x2000));
        cases.put("addresses/address-4.c", screen().expectBytes(0x02, 8)
                .expectBytes(SCREEN, pattern(16, i -> 2 - (i & 1))));
        cases.put("addresses/address-8.c", bytes(0x73).initialize(0x1000, 0x73).expectUnchanged(0x1000, 1000));
        cases.put("addresses/address-9.c", bytes(0x73, 0x91).initialize(0x1000, 0x73, 0x91).expectUnchanged(0x1000, 2000));
        cases.put("addresses/address-of-0.c", sequence(11, i -> i + 1));
        cases.put("addresses/address-of-1.c", text("cml"));
        cases.put("addresses/address-of-2.c", bytes(0, 1, 2, 3, 4, 5).expectBytes(SCREEN + 40, '.', '.', 2, 3, 4, 5));
        cases.put("addresses/address-with-expression-value.c", bytes(0xb7)
                .initialize(0x1100, 0xb7).expectUnchanged(0x1100, 1000));
        // The 128 low bytes run from $ff down to $01. Lookup 128 wraps back to the first element.
        cases.put("arrays/array-16bit-lookup.c", sequence(129 * 2, i -> (i & 1) == 0 ? 127 - (i / 2 % 128) : 0));
        cases.put("arrays/arrays-init.c", text("cml"));
        cases.put("arrays/arrays-init-short.c", text("camelot").expectText(SCREEN + 40, "cml"));
        cases.put("expressions/assignment-chained.c", text("cmm").expectText(SCREEN + 40, "cml"));
        cases.put("arithmetic/bitwise-not.c", sequence(27, i -> ~Math.max(i, 1)));
        cases.put("arithmetic/bitwise-not-1.c", bytes(0xef));
        cases.put("conditions/bool-const.c", text("tft"));
        cases.put("conditions/bool-function.c", sequence(101, i -> (i & 9) == 1 ? ' ' : '*'));
        cases.put("conditions/bool-ifs.c", booleanRows());
        cases.put("conditions/bool-ifs-min.c", strided(5, 2, i -> '*'));
        cases.put("conditions/bool-not-operator-1.c", bytes(1, 0, 1, 0, 1, 0, 1, 0));
        cases.put("conditions/bool-not-operator-2.c", bytes(1, 0, 1, 0, 1, 0, 1, 0));
        cases.put("conditions/bool-pointer.c", bytes(1, 0, 1, 1));
        cases.put("conditions/bool-vars.c", booleanRows());
        cases.put("algorithms/bresenham.c", line(4, 4, 10));
        cases.put("algorithms/bresenhamarr.c", line(0, 0, 11));
        cases.put("functions/callconstparam.c", bytes(1, 3, 4));
        cases.put("types/cast-deref.c", hex("ff fe fd fc"));
        cases.put("types/casting.c", sequence(101, i -> 200 - i)
                .expectBytes(SCREEN + 120, pattern(101, i -> -i))
                .expectFill(SCREEN + 240, 11, 50)
                .expectBytes(SCREEN + 360, pattern(11, i -> i + 50)));
        cases.put("types/cast-not-needed.c", screen().expectBytes(0x4778, 0x40));
        cases.put("types/cast-not-needed-2.c", screen().expectBytes(0x0778, 0x22));
        cases.put("types/cast-not-needed-3.c", bytes(0x3b).initialize(0x0778, 0x3b).expectUnchanged(0x0778, 1));
        cases.put("types/cast-not-needed-4.c", screen().expectBytes(0x4000, pattern(2000, i -> i - 1000)));
        cases.put("register-allocation/coalesce-assignment.c", sequence(36, i -> 2 * (i / 6 + i % 6)));
        cases.put("control-flow/code-after-return.c", text("a").expectUnchanged(SCREEN + 1, 1));
        cases.put("control-flow/code-after-return-1.c", bytes(0).expectUnchanged(SCREEN + 1, 1));
        cases.put("expressions/comma-decl.c", text("cde"));
        cases.put("expressions/comma-decl-2.c", bytes(0, 0, 0));
        cases.put("expressions/comma-decl-for.c", text("ghijklmnop"));
        cases.put("expressions/comma-expr-1.c", bytes(4));
        cases.put("expressions/comma-expr-2.c", bytes(4));
        cases.put("expressions/comma-expr-for.c", text("ghijklmnop"));
        cases.put("conditions/comparison-rewriting.c", comparisonTable());
        cases.put("preprocessor/includes/includes-1.c", bytes(8));
        // The quoted include resolves to the local string.c whose strlen returns 'x'.
        cases.put("preprocessor/includes/includes-2.c", text("x"));
        cases.put("preprocessor/includes/includes-3.c", text("ax"));
        cases.put("conditions/condition-integer-0.c", text("+ ++ ++"));
        cases.put("conditions/condition-integer-1.c", text("0 0 0"));
        cases.put("conditions/condition-integer-2.c", bytes(2, 1, ' ', 2, 1, 0, ' ', 2, 1, 0));
        cases.put("conditions/condition-integer-3.c", text("++0++"));
        cases.put("conditions/condition-integer-4.c", bitConditions());
        cases.put("conditions/condition-type-mismatch.c", text("a"));
        cases.put("constants/consolidate-constant-problem.c", screen()
                .expectBytes(SCREEN + 37, 0).expectBytes(SCREEN + 39, 0)
                .expectBytes(SCREEN + 77, 0).expectBytes(SCREEN + 79, 0));
        cases.put("constants/consolidate-constant-problem-2.c", screen().expectBytes(SCREEN + 2, 0, 0, 0, 0, 1, 1, 1, 1));
        cases.put("constants/constabsmin.c", bytes(1));
        cases.put("strings/constant-string-concat.c", text("camelot").expectBytes(SCREEN + 7, 0));
        cases.put("strings/constant-string-concat-0.c", text("camelot"));
        cases.put("constants/const-bool-0.c", bytes(7));
        cases.put("constants/const-bool-return-problem.c", screen().expectFill(SCREEN, 5, 4));
        cases.put("constants/const-condition.c", text("!"));
        cases.put("constants/const-declaration.c", screen().expectBytes(SCREEN + 164, '*').expectBytes(SCREEN + 205, '*'));
        cases.put("constants/const-early-identification.c", text("abacb"));
        cases.put("constants/const-if-problem.c", text("a"));
        cases.put("constants/const-int-cast-problem.c", screen().expectBytes(SCREEN + 121, 7, 7));
        cases.put("constants/const-mult-div.c", bytes(25));
        cases.put("constants/const-param.c", hex("83 8d 8c"));
        cases.put("constants/const-parenthesis.c", bytes(7, 7));
        cases.put("constants/const-pointer.c", text("*"));
        cases.put("constants/const-signed-promotion.c", screen().expectWord(SCREEN, 400));
        cases.put("constants/const-word-pointer.c", hex("03 0d 0c 21"));
        cases.put("declarations/cstyle-decl-function.c", text("cm"));
        cases.put("declarations/cstyle-decl-var.c", text("cml"));
        cases.put("declarations/cstyle-decl-var-multiple.c", screen().expectFill(SCREEN, 11 * 11, '*'));
        cases.put("memory/declared-memory-var-0.c", bytes(0, 0, 1, 3, 6, 10));
        cases.put("memory/declared-memory-var-1.c", bytes(0, 0, 1, 3, 6, 10));
        cases.put("memory/declared-memory-var-2.c", strided(25, 41, i -> '*'));
        cases.put("memory/declared-memory-var-3.c", text("ab"));
        cases.put("memory/declared-memory-var-4.c", text("abqwe").expectFill(SCREEN + 5, 9, 0));
        cases.put("memory/declared-memory-var-5.c", text("ab"));
        cases.put("memory/declared-memory-var-6.c", text("..........")
                .allowWrites(0x10, 1).allowWrites(0x1000, 1)
                .expectBytes(0x11, '.').expectBytes(0x1001, '.'));
        cases.put("memory/declared-memory-var-7.c", bytes(0, 0, 1, 3, 6, 10));
        cases.put("memory/declared-memory-var-8.c", bytes(0, 0, 1, 3, 6, 10).expectBytes(0x1000, 15));
        cases.put("memory/declared-ssa-var-0.c", text("CML!").expectText(SCREEN + 40, "CML!")
                .expectText(SCREEN + 80, "CML!").expectText(SCREEN + 120, "CML!"));
        // f1 through f100 can have a hundred two-byte return addresses on the stack.
        cases.put("functions/deep-nesting.c", bytes(99).limitStack(216));
        cases.put("screen/default-font.c", sequence(1000, i -> {
            int row = i / 40 - 1, col = i % 40 - 1;
            return row >= 0 && row < 16 && col >= 0 && col < 16 ? row * 16 + col : ' ';
        }));
        cases.put("pointers/derefidx-word-0.c", strided(25, 40, i -> 1));
        cases.put("pointers/derefidx-word-1.c", screen().expectText(SCREEN + 400, "a"));
        cases.put("pointers/derefidx-word-2.c", screen().expectFill(SCREEN + 400, 40, 1));
        cases.put("arithmetic/divide-2s.c", sequence(11, i -> i)
                .expectBytes(SCREEN + 40, pattern(11, i -> i / 2))
                .expectBytes(SCREEN + 80, pattern(11, i -> i / 4))
                .expectBytes(SCREEN + 120, pattern(11, i -> i / 8))
                .expectBytes(SCREEN + 200, pattern(11, i -> -i >> 1)));
        cases.put("expressions/double-assignment.c", bytes(12, 12));
        cases.put("arithmetic/dword.c", sequence(101, i -> (int) (4_000_000_000L + i)));
        cases.put("functions/empty-function-0.c", bytes(7));
        cases.put("functions/empty-function-1.c", text("x"));
        cases.put("strings/encoding-atascii.c", hex("9b 9b"));
        cases.put("strings/encoding-literal-char.c", hex("c1 41 41 01").expectHex(SCREEN + 40, "c1 41 41 01"));
        cases.put("types/enum-0.c", bytes(1));
        cases.put("types/enum-1.c", bytes(9));
        cases.put("types/enum-2.c", text("b"));
        cases.put("types/enum-3.c", bytes(19));
        cases.put("types/enum-4.c", bytes(1));
        cases.put("types/enum-5.c", bytes(1).expectBytes(SCREEN + 40, 8));
        cases.put("types/enum-6.c", bytes(1, 0));
        cases.put("types/enum-7.c", bytes(0, 24));
        cases.put("types/enum-8.c", bytes(2, 24));
        cases.put("algorithms/euclid-problem.c", bytes(2));
        cases.put("algorithms/euclid-problem-2.c", bytes(2, 1, 5, 3));
        cases.put("screen/fillscreen-1.c", screen().expectFill(SCREEN, 1000, ' '));
        cases.put("screen/fillscreen-2.c", screen().expectFill(SCREEN, 1000, ' '));
        cases.put("screen/fillscreen-3.c", screen().expectFill(SCREEN, 1000, ' '));
        cases.put("screen/fill-square.c", square());
        cases.put("loops/forclassicmin.c", sequence(100, i -> i));
        cases.put("loops/for-empty-increment.c", sequence(10, i -> i));
        cases.put("loops/for-empty-init.c", sequence(10, i -> i));
        cases.put("loops/for-ever-2.c", screen().expectFill(SCREEN, 256, 0xa6));
        cases.put("loops/forincrementassign.c", strided(20, 2, i -> i * 2));
        cases.put("loops/forrangedwords.c", screen().expectWord(SCREEN, 0xffff).expectWord(SCREEN + 3, 0x7ffe));
        cases.put("loops/forrangemin.c", sequence(256, i -> i).expectBytes(0x0500, pattern(101, i -> i)));
        cases.put("loops/for-two-vars.c", sequence(40, i -> 39 - i));
        cases.put("optimization/fragment-synth.c", hex("a0 05").expectHex(0x0452, "f0 0f"));
        // Despite its name, mul16u adds its arguments and returns a dword.
        cases.put("optimization/fragment-variations.c", hex("14 00 00 00 d0 07 00 00"));
        cases.put("functions/function-pointer-noarg-call-7.c", text("hello ".repeat(10)));
        cases.put("functions/function-pointer-noarg-call-8.c", text("hello ".repeat(10) + "world ".repeat(10)));
        cases.put("functions/function-pointer-noarg-call-9.c", screen().expectText(SCREEN + 1, "aa"));
        cases.put("functions/function-pointer-param-0.c", text("cacb".repeat(40)));
        cases.put("screen/helloworld0.c", text("hello world!"));
        cases.put("algorithms/hex2dec-ptrptr.c", hexadecimalRows());
        cases.put("conditions/ifmin.c", bytes(49));
        cases.put("preprocessor/importing.c", bytes(1).expectBytes(0xd021, 2));
        cases.put("preprocessor/include-define.c", text("a"));
    }

    private static RuntimeExpectations addressedCounter(int address) {
        return screen().expectBytes(SCREEN + 3, 3, 4, 5, 6).expectBytes(address, 7);
    }

    private static byte[] pattern(int length, IntUnaryOperator value) {
        byte[] expected = new byte[length];
        for (int i = 0; i < length; i++) expected[i] = (byte) value.applyAsInt(i);
        return expected;
    }

    private static RuntimeExpectations sequence(int length, IntUnaryOperator value) {
        return screen().expectBytes(SCREEN, pattern(length, value));
    }

    private static RuntimeExpectations strided(int count, int stride, IntUnaryOperator value) {
        RuntimeExpectations result = screen();
        for (int i = 0; i < count; i++) result.expectBytes(SCREEN + stride * i, value.applyAsInt(i));
        return result;
    }

    private static RuntimeExpectations booleanRows() {
        return text("* ".repeat(5) + " ".repeat(11))
                .expectText(SCREEN + 40, "**********" + "* ".repeat(5) + "*")
                .expectText(SCREEN + 80, " ".repeat(10) + " *".repeat(5) + " ")
                .expectText(SCREEN + 120, "* ".repeat(5) + " *".repeat(5) + " ");
    }

    // Closed form of the row at each x. The array variant advances on > instead of >=,
    // so its initial error of 12 contributes a bias of 11.
    private static RuntimeExpectations line(int x0, int y0, int bias) {
        RuntimeExpectations result = screen();
        for (int x = x0; x <= 39; x++) {
            int y = y0 + ((x - x0) * (24 - y0) + bias) / (39 - x0);
            result.expectBytes(SCREEN + 40 * y + x, 81);
        }
        return result;
    }

    private static RuntimeExpectations comparisonTable() {
        // The inclusive clear loop writes one byte beyond the 25 rows.
        byte[] table = pattern(1001, i -> ' ');
        String header = "  <  <= == >= >";
        for (int i = 0; i < header.length(); i++) table[i] = (byte) header.charAt(i);
        for (int digit = 0; digit < 10; digit++) {
            int row = (digit + 1) * 40;
            table[row] = (byte) ('0' + digit);
            int[] columns = digit < 5 ? new int[]{2, 5} : digit == 5 ? new int[]{5, 8, 11} : new int[]{11, 14};
            for (int column : columns) table[row + column] = '+';
        }
        return screen().expectBytes(SCREEN, table);
    }

    private static RuntimeExpectations bitConditions() {
        RuntimeExpectations result = screen();
        int[][] set = {{1, 3, 5, 7}, {2, 3, 6, 7}, {3, 7}, {1, 2, 3, 5, 6, 7}};
        for (int row = 0; row < set.length; row++)
            for (int col : set[row]) result.expectBytes(SCREEN + 40 * row + col, '+');
        return result;
    }

    private static RuntimeExpectations square() {
        RuntimeExpectations result = screen();
        for (int y = 5; y <= 15; y++) {
            int first = y + 5;
            result.expectBytes(SCREEN + 40 * y + 5, pattern(11, i -> first + i));
        }
        return result;
    }

    private static RuntimeExpectations hexadecimalRows() {
        int[] values = {0, 1234, 5678, 9999, 58888};
        RuntimeExpectations result = screen();
        for (int row = 0; row < values.length; row++) {
            String digits = Integer.toHexString(values[row]);
            int start = SCREEN + 40 * row;
            result.expectText(start, digits).expectBytes(start + digits.length(), 0)
                    .expectFill(start + digits.length() + 1, 39 - digits.length(), ' ');
        }
        return result.expectFill(SCREEN + 200, 800, ' ');
    }
}
