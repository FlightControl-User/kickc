package dk.camelot64.kickc.test;

import java.util.Map;

import static dk.camelot64.kickc.test.RuntimeProgramCases.*;

/** Source-level expectations for operators, procedure calls, strings and structures. */
final class RuntimeProgramsC {
    private RuntimeProgramsC() {}

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("expressions/post-increment-problem-3.c", bytes(0));
        cases.put("expressions/post-increment-problem-4.c", text("hello world!"));
        cases.put("preprocessor/pragma-noparam-noparen.c", text("a"));
        cases.put("preprocessor/pragma-unknown.c", text("a"));
        cases.put("expressions/precedence-1.c", bytes((1 + 2 * 3 * 4 + 5 * 6) | 7));

        cases.put("preprocessor/preprocessor-0.c", text("a"));
        cases.put("preprocessor/preprocessor-1.c", text("a"));
        cases.put("preprocessor/preprocessor-11.c", text("a"));
        cases.put("preprocessor/preprocessor-12.c", text("a"));
        cases.put("preprocessor/preprocessor-13.c", bytes(2, 4, 21));
        cases.put("preprocessor/preprocessor-14.c", bytes(1));
        cases.put("preprocessor/preprocessor-17.c", bytes(127, 0));
        cases.put("preprocessor/preprocessor-2.c", text("xa"));
        cases.put("preprocessor/preprocessor-3.c", text("*"));
        cases.put("preprocessor/preprocessor-4.c", text("-a-"));
        cases.put("preprocessor/preprocessor-5.c", text("-xx-"));
        cases.put("preprocessor/preprocessor-6.c", text("b"));
        cases.put("preprocessor/preprocessor-9.c", bytes('4', 4, 9));
        cases.put("screen/print-problem.c", bytes(0x46).expectBytes(0x428, 0x46));
        cases.put("conditions/problem-bool-compare.c", screen().expectUnchanged(0x400, 1).expectBytes(0x401, '*'));
        cases.put("conditions/problem-bool-compare-2.c", screen().expectUnchanged(0x400, 1).expectBytes(0x401, '*'));
        cases.put("constants/problem-negative-word-const.c", hex("00 00 FF FF 02 00 FF FF 04 00 FF FF 06 00 FF FF"));

        cases.put("stack-calls/procedure-callingconvention-stack-0.c", text("7").stackParameters());
        cases.put("stack-calls/procedure-callingconvention-stack-1.c", text("7").stackParameters());
        cases.put("stack-calls/procedure-callingconvention-stack-13.c", bytes(1 << 6).stackParameters());
        cases.put("stack-calls/procedure-callingconvention-stack-2.c", screen().expectWord(0x400, 0x1234 + 0x2345).stackParameters());
        cases.put("stack-calls/procedure-callingconvention-stack-3.c", screen().expectWord(0x400, '7').stackParameters());
        cases.put("stack-calls/procedure-callingconvention-stack-4.c", screen().expectUnchanged(0x400, 1).expectText(0x401, "13").stackParameters());
        cases.put("stack-calls/procedure-callingconvention-stack-5.c", hex("30 00 31 00").stackParameters());
        cases.put("functions/procedure-declare-0.c", text("a"));
        cases.put("functions/procedure-declare-1.c", text("a"));
        cases.put("functions/procedure-declare-10.c", text("hello world\0"));
        cases.put("functions/procedure-declare-2.c", text("ce"));
        cases.put("functions/procedure-declare-3.c", text("ce"));
        cases.put("functions/procedure-declare-4.c", text("ce"));
        cases.put("functions/procedure-declare-5.c", bytes(7));
        cases.put("functions/procedure-declare-8.c", text("ab"));
        cases.put("pointers/ptrptr-optimize-0.c", text("ab"));
        cases.put("pointers/ptrptr-optimize-1.c", text("ab"));
        cases.put("pointers/ptrptr-optimize-2.c", text("ab"));
        cases.put("pointers/ptrtest.c", screen().expectFill(0x400, 8, 4).expectFill(0x408, 2, 3));
        cases.put("pointers/ptrtestmin.c", screen().initialize(0x408, 0x31, 0x62, 0x93)
                .expectUnchanged(0x408, 3).expectBytes(0x400 + 999, 0x62));

        cases.put("zero-page/reserve-zp-global.c", bytes(0, 2, 4).guard(2, 1).guard(5, 1));
        cases.put("zero-page/reserve-zp-global-range.c", bytes(0, 2, 4).guard(0, 128));
        cases.put("zero-page/reserve-zp-procedure-1.c", bytes(0, 2, 4));
        cases.put("zero-page/reserve-zp-procedure-2.c", bytes(0, 2, 4).expectBytes(0x428, 0, 3, 6));
        cases.put("zero-page/reserve-zp-procedure-3.c", bytes(0, 2, 4));
        cases.put("zero-page/reserve-zp-procedure-4.c", bytes(0, 2, 4));
        RuntimeExpectations rowOffsets = screen();
        for (int y = 0; y <= 5; y++)
            rowOffsets.expectWord(0x400 + 4 * y, y * 40).expectWord(0x402 + 4 * y, y * 40);
        cases.put("control-flow/robozzle64-label-problem.c", rowOffsets);
        cases.put("arithmetic/roll-variable.c", hex("55 AA 54 A8 50 A0 40 80"));

        cases.put("functions/runtime-unused-procedure.c", text("a").expectUnchanged(0x401, 2));
        cases.put("control-flow/sandbox-ternary-error.c", text("c"));
        cases.put("register-allocation/scrollbig-clobber.c", text("cml ".repeat(64)));
        cases.put("optimization/sepa-optimize-problem-1.c", bytes(0, 1).stackParameters()
                .expectBytes(0xa00, 1).expectBytes(0xa40, 1));
        cases.put("optimization/sequence-locality-0.c", hex("FB FC FD FE FF 00 06 07 08 09 0A"));
        cases.put("optimization/sequence-locality-1.c", bytes(0, 1, 2, 3, 4, 5, 12, 14, 16, 18, 20));
        int[] signed = new int[254];
        for (int i = -127; i < 127; i++)
            signed[i + 127] = i & 0xff;
        cases.put("types/signed-bytes.c", bytes(signed).expectUnchanged(0x4fe, 2));
        // dy > -120 writes 0..127 and -119..-1, indexed as unsigned bytes.
        cases.put("conditions/signed-char-comparison.c", screen().expectFill(0x400, 128, 10)
                .expectUnchanged(0x480, 9).expectFill(0x489, 119, 10));
        RuntimeExpectations differences = screen();
        for (int i = 0; i <= 10; i++)
            differences.expectWord(0x400 + 2 * i, 1234 - (i + 1) * 41);
        cases.put("types/signed-word-minus-byte-2.c", differences);

        cases.put("types/sizeof-arrays.c", text("339484"));
        // KickC's unsized number type has sizeof -1, so '0' + sizeof(number) is '/'.
        cases.put("types/sizeof-expr.c", text("/11/").expectText(0x405, "/2").expectText(0x408, "22"));
        cases.put("types/sizeof-in-const-pointer.c", screen().expectText(0x400 + 100, "a"));
        cases.put("types/sizeof-noparen.c", text("/1212"));
        cases.put("types/sizeof-struct.c", text("23").expectText(0x403, "23").expectText(0x406, "8493"));
        cases.put("types/sizeof-types.c", text("0").expectText(0x402, "11111").expectText(0x408, "222222")
                .expectText(0x40f, "2222").expectText(0x414, "4444"));
        cases.put("algorithms/sqr-delta.c", bytes(2, 0, 0, 0));
        cases.put("expressions/statement-sequence-1.c", bytes(6, 6, 8, 8, 10, 10, 12, 13, 14, 15, 16));
        cases.put("declarations/static-init-code-0.c", text("ok"));
        cases.put("declarations/static-init-code-1.c", text("ok"));
        cases.put("declarations/static-init-code-2.c", text("ok"));
        cases.put("register-allocation/static-register-optimization-problem.c", bytes(0xff, 0, 1, 2, 3, 4, 5, 6, 7, 8));
        cases.put("control-flow/stmt-empty.c", screen().expectFill(0x400, 1000, '*').expectUnchanged(0x7e8, 24));
        cases.put("control-flow/stmt-empty-1.c", text("6"));
        cases.put("strings/strcpy-0.c", text("hello\0").expectText(0x428, "world\0"));
        cases.put("optimization/strength-reduction-1.c", screen().initialize(0x400, 0xfd).expectFill(0x400, 40, 2));

        cases.put("strings/string-encoding-pragma.c", hex("41 42 43 C1 C2 C3")
                .expectHex(0x428, "41 42 43 C1 C2 C3")
                .expectText(0x450, "abcABC").expectText(0x478, "abcABC")
                .expectHex(0x4a0, "61 62 63 01 02 03"));
        cases.put("strings/string-escapes-0.c", hex("8D D3 CD 22 27 5C"));
        cases.put("strings/string-escapes-1.c", text("hello").expectText(0x428, "world"));
        cases.put("strings/string-escapes-10.c", bytes(1, 2, 3, 255));
        cases.put("strings/string-escapes-3.c", text("hello").expectText(0x428, "world")
                .expectText(0x478, "again").expectBytes(0x4a0, 0x8d));
        cases.put("strings/string-escapes-5.c", hex("11 FF 17 60 05 DD 12").expectBytes(0x428, 0xff));
        cases.put("strings/string-escapes-6.c", text("a bb ccc "));
        cases.put("strings/string-escapes-7.c", hex("22 27").expectHex(0x428, "22 27"));
        cases.put("strings/string-escapes-8.c", bytes(0));
        cases.put("strings/string-escapes-9.c", bytes(1, 1, 1, 255));
        cases.put("strings/string-pointer-problem.c", text("keyboard").expectFill(0x408, 9, 0));
        cases.put("strings/strncat-0.c", text("hello world"));

        cases.put("structs/struct-0.c", bytes(2, 3));
        cases.put("structs/struct-1.c", bytes(3, 2));
        cases.put("structs/struct-10.c", screen().expectWord(0x400, 1000).expectWord(0x402, 1000));
        cases.put("structs/struct-13.c", bytes(2, 3));
        cases.put("structs/struct-14.c", bytes(2, 3));
        cases.put("structs/struct-15.c", bytes(2, 3));
        cases.put("structs/struct-16.c", bytes(2, 3));
        cases.put("structs/struct-17.c", bytes(2, 3, 4, 5));
        cases.put("structs/struct-18.c", bytes(2, 3, 4, 5));
        cases.put("structs/struct-19.c", bytes(2, 3, 4, 5));
        cases.put("structs/struct-2.c", bytes(2, 3, 4, 3));
        cases.put("structs/struct-20.c", bytes(2, 3, 4, 5));
        cases.put("structs/struct-21.c", bytes(2, 3));
        cases.put("structs/struct-23.c", bytes(2, 3, 4, 5));
        cases.put("structs/struct-24.c", bytes(2).expectText(0x401, "jg"));
        cases.put("structs/struct-25.c", bytes(4));
        cases.put("structs/struct-26.c", bytes(2).expectText(0x401, "jg"));
        cases.put("structs/struct-27.c", bytes(2).expectText(0x401, "jg"));
        cases.put("structs/struct-28.c", bytes(2).expectText(0x401, "jg"));
        cases.put("structs/struct-29.c", bytes(2).expectText(0x401, "jg"));
        cases.put("structs/struct-30.c", bytes(2).expectText(0x401, "jg"));
        cases.put("structs/struct-31.c", bytes(2, 3));
        cases.put("structs/struct-32.c", bytes(2, 3));
        cases.put("structs/struct-33.c", bytes(2, 3));
        cases.put("structs/struct-34.c", bytes(2, 3));
        cases.put("structs/struct-35.c", bytes(2, 3));
        cases.put("structs/struct-36.c", bytes(2).expectText(0x401, "jg"));
        cases.put("structs/struct-37.c", text("abcdef"));
        cases.put("structs/struct-38.c", hex("01 00 02 00 03 00 04 00 05 00 06 00"));
        cases.put("structs/struct-39.c", hex("01 00 02 00 03 00 04 00 05 00 06 00"));
        cases.put("structs/struct-4.c", bytes(2, 4));
        cases.put("structs/struct-40.c", bytes(2, 3, 4, 5, 2, 3, 4, 5, 2, 3, 6, 7, 2, 3, 8, 9));
        cases.put("structs/struct-41.c", bytes(2, 3, 4, 5, 2, 3, 4, 5, 2, 3, 6, 7, 2, 3, 6, 7, 2, 3, 8, 9));
        cases.put("structs/struct-42.c", bytes(2, 3));
        cases.put("structs/struct-43.c", hex("03 00 01 00 02 00"));
        cases.put("structs/struct-5.c", bytes(2, 3));
        cases.put("structs/struct-6.c", bytes(10, 10, 5));
        cases.put("structs/struct-7.c", bytes(1, 2, 3, 4, 5, 6));
        cases.put("structs/struct-8.c", bytes(10, 5)); // Radius overwrites y.
        cases.put("structs/struct-9.c", bytes(10, 10, 12));
        cases.put("structs/struct-directives.c", bytes(2));
        cases.put("structs/struct-function.c", text("fx"));
        cases.put("struct-pointers/struct-pointer-to-member-2.c", screen().expectSymbolBytes("COLORS", 0, 6));
    }
}
