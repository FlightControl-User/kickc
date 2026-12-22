package dk.camelot64.kickc.test;

import java.util.Map;
import java.util.function.IntUnaryOperator;

import static dk.camelot64.kickc.test.RuntimeProgramCases.*;

/** Struct layout, expressions, types, unions, words and zero-page allocation. */
final class RuntimeProgramsD {
    private static final int SCREEN = 0x0400;

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("struct-pointers/struct-ptr-0.c", bytes(0,1,2,3,4).expectBytes(0x428, 1,2,3,4,5));
        cases.put("struct-pointers/struct-ptr-1.c", bytes(0,1,2,3).expectBytes(0x428, 4,5,6,7));
        cases.put("struct-pointers/struct-ptr-10.c", sequence(1000, i -> i % 2 == 0 ? 2 : i / 2));
        cases.put("struct-pointers/struct-ptr-11.c", sequence(12, i -> i % 3 == 1 ? -(i / 3) : i / 3));
        cases.put("struct-pointers/struct-ptr-12.c", bytes(2,3));
        cases.put("struct-pointers/struct-ptr-12-ref.c", bytes(3,2));
        cases.put("struct-pointers/struct-ptr-13.c", bytes(7,4).initialize(0x1000, 2,255).expectBytes(0x1000, 7,4));
        cases.put("struct-pointers/struct-ptr-14.c", bytes(4,5));
        cases.put("struct-pointers/struct-ptr-15.c", bytes(2,3,8,9));
        cases.put("struct-pointers/struct-ptr-16.c", bytes(1,2,3,4,5,6)
                .initialize(0xa000, 1,2).initialize(0xb000, 3,4).initialize(0xe000, 5,6));
        cases.put("struct-pointers/struct-ptr-17.c", bytes(0,7,1,7,2,7));
        cases.put("struct-pointers/struct-ptr-2.c", bytes(0,1,2,3).expectBytes(0x428, 4,5,6,7));
        cases.put("struct-pointers/struct-ptr-20.c", text("ac"));
        cases.put("struct-pointers/struct-ptr-21.c", bytes(1,0,2,0,3,0));
        cases.put("struct-pointers/struct-ptr-25.c", bytes(0x73).initialize(0x100f, 0x73));
        cases.put("struct-pointers/struct-ptr-3.c", bytes(2,3,5,7).initialize(0x1000, 2,3,5,7));
        cases.put("struct-pointers/struct-ptr-32.c", text("ab"));
        cases.put("struct-pointers/struct-ptr-33.c", text("sn"));
        cases.put("struct-pointers/struct-ptr-35.c", bytes(64,128));
        cases.put("struct-pointers/struct-ptr-4.c", bytes(0,5,32,1,6,32,2,7,32,3,8,32)
                .expectBytes(0x1000, 0,5,1,6,2,7,3,8));
        cases.put("struct-pointers/struct-ptr-5.c", hex("31 06 10 20 32 03 10 20 33 00 00 20")
                .expectHex(0x1000, "01 06 10 03 00 00 02 03 10"));
        cases.put("struct-pointers/struct-ptr-6.c", bytes(2,3,5,7).initialize(0x1000, 2,3,5,7));
        cases.put("struct-pointers/struct-ptr-7.c", bytes(2,3).expectBytes(0x403, 5,6));
        cases.put("struct-pointers/struct-ptr-8.c", bytes(2,3,32,3,4,32));
        cases.put("struct-pointers/struct-ptr-9.c", bytes(2,0,2,1));
        cases.put("structs/struct-unwinding-1.c", bytes(1,2).expectBytes(0x404, 1,2).expectBytes(0x408, 3,2)
                .expectBytes(0x40c, 4,2).expectBytes(0x410, 4,2));
        cases.put("structs/struct-with-huge-array.c", sequence(282, i -> i + 1));
        cases.put("optimization/subexpr-optimize-0.c", bytes(0,0,2,2,4,4));
        RuntimeExpectations shifted = screen().initialize(SCREEN, generate(160, i -> i));
        for (int row = 0; row < 160; row += 40) {
            int first = row + 1;
            shifted.expectBytes(SCREEN + row, generate(39, i -> first + i));
        }
        cases.put("optimization/subexpr-optimize-1.c", shifted);
        cases.put("optimization/subexpr-optimize-2.c", bytes(2,2,4,4,6,6));
        cases.put("optimization/subexpr-optimize-3.c", bytes(3,3,6,6,9,9));
        cases.put("optimization/subexpr-optimize-4.c", bytes(0,0,4,4,8,8));
        cases.put("functions/summin.c", bytes(32));
        cases.put("control-flow/switch-0.c", text("d1444d"));
        cases.put("control-flow/switch-1.c", bytes(1,0xb1,1,1,0xb1,1));
        cases.put("control-flow/switch-2.c", bytes(1));
        cases.put("control-flow/switch-4.c", screen().expectBytes(0x401, '1').expectBytes(0x404, '4'));
        cases.put("control-flow/ternary-1.c", text("aaaaabbbbb"));
        cases.put("control-flow/ternary-2.c", text("ab"));
        cases.put("control-flow/ternary-3.c", sequence(10, i -> i + (i < 5 ? 5 : 10)));
        cases.put("control-flow/ternary-4.c", sequence(16, i -> i < 4 ? 0 : (i & 2) == 0 ? 128 : 88));
        cases.put("control-flow/ternary-inference.c", sequence(11, i -> (i < 5 ? 0x57 : '0') + i));
        cases.put("comments/test-comments-block.c", sequence(11, i -> 1 + i));
        cases.put("comments/test-comments-global.c", text("aa"));
        cases.put("comments/test-comments-loop.c", screen().expectFill(SCREEN, 11, 1));
        cases.put("comments/test-comments-single.c", sequence(11, i -> 1 + i));
        cases.put("comments/test-comments-usage.c", text("a"));
        cases.put("byte-word-operations/test-lohiconst.c", hex("32 43 f6 a9"));
        cases.put("screen/test-scroll-up.c", screen().initialize(SCREEN, generate(1000, i -> i))
                .expectBytes(SCREEN, generate(960, i -> Math.min(24, i / 40 + 3) * 40 + i % 40))
                .expectUnchanged(SCREEN + 960, 40));
        cases.put("arrays/test-word-size-arrays.c", screen().initialize(SCREEN, generate(1000, i -> i))
                .expectBytes(SCREEN, generate(960, i -> i + 40)).expectFill(SCREEN + 960, 40, ' '));
        cases.put("types/typedef-0.c", text("a"));
        cases.put("types/typedef-1.c", bytes(4,7));
        cases.put("types/typedef-2.c", screen().expectLowByte(SCREEN, "ptr", 50));
        cases.put("types/typedef-3.c", bytes(3,13,12,0,0,0,0));
        cases.put("types/typedef-4.c", text("cv"));
        cases.put("types/typedef-5.c", bytes(42,98).initialize(0xa003, 42,98));
        cases.put("types/typedef-6.c", bytes(42,98).initialize(0xa003, 42,98));
        cases.put("types/typedef-7.c", bytes(42,98).initialize(0xa003, 42,98));
        cases.put("types/typedef-8.c", bytes(0));
        cases.put("types/typedef-9.c", bytes(0,1,0));
        cases.put("types/typeid-plus-byte-problem.c", bytes((39 + 250) & 255));
        // Untyped integer expressions have ID 0. Byte arithmetic retains its operand type.
        cases.put("types/typeid-plus-bytes.c", bytes(0,1,1,0,1,1,1,1,1,1,1)
                .expectFill(0x428, 4, 250).expectFill(0x42c, 7, 244)
                .expectBytes(0x450, 0,2,2,0,2,2,2,2,2,2,2)
                .expectFill(0x478, 4, 136).expectFill(0x47c, 7, 16));
        cases.put("types/typeid-simple.c", hex("00 01 02 03 04 05 06 07 11 12 13 14 15 16 17 1f 21")
                .expectBytes(0x428, 1,2,1,4,4,4,4,4,4,4,3,3,3,6,6,6,5,5));
        // KickC evaluates -48 + unsigned byte as a byte before widening to word.
        cases.put("types/type-inference.c", wordSeries(21, i -> (i - 48) & 255));
        cases.put("types/type-mix.c", sequence(11, i -> -12 * (i + 1)));
        cases.put("types/type-truncate.c", bytes(5000 & 255));
        cases.put("expressions/unary-plus.c", bytes(3,3).expectBytes(0x428, 3,0,3,0));
        cases.put("declarations/uninitialized.c", bytes(0).expectWord(0x402, 0).expectBytes(0x405, 0));
        cases.put("unions/union-0.c", bytes(1234 & 255));
        cases.put("unions/union-1.c", bytes(1234 & 255));
        cases.put("unions/union-10.c", bytes(1));
        cases.put("unions/union-11.c", bytes(1));
        cases.put("unions/union-12.c", bytes(1));
        cases.put("unions/union-13.c", bytes(1));
        cases.put("unions/union-2.c", bytes(1,0x34));
        cases.put("unions/union-3.c", sequence(10, i -> 0x30 + i));
        cases.put("unions/union-4.c", hex("12 34 56 78"));
        cases.put("unions/union-5.c", hex("12 34 56 78"));
        cases.put("unions/union-6.c", hex("12 34"));
        cases.put("unions/union-8.c", hex("34 78"));
        cases.put("unions/union-9.c", bytes(1234 & 255));
        cases.put("optimization/unroll-for-min.c", text("aaa"));
        cases.put("optimization/unroll-loop-modifyvar.c", screen().expectBytes(0x403, generate(12, i -> i + 3)));
        cases.put("optimization/unroll-screenfill-for.c", sequence(1000, i -> i % 40));
        RuntimeExpectations square = screen();
        for (int row = 0; row < 11; row++)
            square.expectBytes(SCREEN + 40 * row, generate(11, i -> i));
        cases.put("optimization/unroll-screenfill-for-double.c", square);
        cases.put("optimization/unroll-screenfill-while.c", sequence(1000, i -> i % 40));
        cases.put("optimization/unroll-while-min.c", text("aa"));
        cases.put("functions/unused-method.c", bytes(1));
        cases.put("declarations/useglobal.c", bytes(1));
        cases.put("declarations/useuninitialized.c", bytes(3,1));
        cases.put("declarations/var-export.c", text("x"));
        cases.put("declarations/var-forward-problem.c", text("a"));
        cases.put("declarations/var-forward-problem2.c", text("a"));
        cases.put("declarations/var-init-problem.c", text("a"));
        cases.put("memory/varmodel-ma_mem.c", text("aaaaaa"));
        cases.put("memory/varmodel-ma_mem-2.c", text("aaaaaa"));
        cases.put("memory/varmodel-ma_mem-3.c", text("aaaaaa").expectText(0x428, "bbbbbb"));
        cases.put("memory/varmodel-ma_mem-4.c", sequence(18, i -> i % 3 == 2 ? i / 3 : i % 3 + 1));
        cases.put("memory/varmodel-ma_mem-5.c", text("*****"));
        cases.put("memory/varmodel-mem-1.c", sequence(6, i -> 4 * i));
        cases.put("register-allocation/var-register-noarg.c", text("camelot!".repeat(20)));
        cases.put("zero-page/var-register-zp.c", bytes(0,0,2,0,1,0,6,0));
        cases.put("declarations/volatile-0.c", screen().expectBytes(0x403, 3,4,5,6));
        cases.put("declarations/volatile-1.c", screen().expectBytes(0x403, 3,4,5,6));
        cases.put("declarations/volatile-2.c", screen().expectFill(0x403, 4, 3));
        cases.put("algorithms/weeip-checksum.c", hex("12 34 69 cf"));
        byte[] headers = new byte[80];
        headers[13] = headers[27] = headers[53] = headers[67] = (byte) 0xff;
        java.util.Arrays.fill(headers, 40 + 12, 40 + 16, (byte) 0xdd);
        headers[40 + 36] = headers[40 + 37] = (byte) 0xee;
        cases.put("algorithms/weeip-ipv4.c", screen().expectBytes(SCREEN, headers));
        cases.put("arrays/word-array-0.c", wordInput());
        cases.put("arrays/word-array-1.c", digitPairs());
        cases.put("arrays/word-array-2.c", bytes(255,255));
        cases.put("pointers/word-pointer-compound.c", text("123456"));
        cases.put("pointers/word-pointer-iteration.c", digitPairs());
        cases.put("pointers/word-pointer-iteration-0.c", wordInput().expectBytes(0x4f4, 1,2));
        cases.put("pointers/word-pointer-math.c", digitPairs());
        cases.put("pointers/word-pointer-math-0.c", wordInput());
        cases.put("pointers/word-pointer-math-1.c", screen().expectWord(SCREEN, 0x140 / 2));
        cases.put("zero-page/zeropage-detect-advanced.c", bytes(0x78));
        // The counters must spill to memory without using the reserved zero page.
        // $FC..$FF remain the fragment scratch area.
        cases.put("zero-page/zeropage-exhausted.c", wordSeries(10, i -> i).guard(0x02, 0xfa));
        cases.put("zero-page/zeropage-overflow.c", wordSeries(10, i -> 3 * i + 2).guard(0x02, 0xf5));
        cases.put("zero-page/zpparammin.c", sequence(11, i -> 3 * i + 3)
                .expectBytes(0x428, generate(11, i -> 3 * i + 3)));
    }

    private static RuntimeExpectations wordInput() {
        return screen().initialize(0x402, 1,2,3,4).expectUnchanged(0x400, 6).expectBytes(0x4f0, 1,2,3,4);
    }

    private static RuntimeExpectations digitPairs() {
        return text("01").expectText(0x403, "23").expectText(0x406, "45").expectText(0x409, "67");
    }

    private static RuntimeExpectations wordSeries(int count, IntUnaryOperator value) {
        return sequence(count * 2, i -> value.applyAsInt(i / 2) >>> (8 * (i & 1)));
    }

    private static byte[] generate(int size, IntUnaryOperator value) {
        byte[] result = new byte[size];
        for (int i = 0; i < size; i++) result[i] = (byte) value.applyAsInt(i);
        return result;
    }

    private static RuntimeExpectations sequence(int size, IntUnaryOperator value) {
        return screen().expectBytes(SCREEN, generate(size, value));
    }
}
