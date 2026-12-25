package kickc.test;

import java.util.Map;

import static kickc.test.RuntimeAlgorithmChecks.screenCode;
import static kickc.test.RuntimeProgramCases.*;

/** Standalone compiler tests whose observable result is ordinary RAM or text output. */
final class RuntimeScreenCases {
    private static final int SCREEN = 0x0400;

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("addresses/address-of-3.c", bytes(1, 0, 2, 0, 3, 0, 4, 0));
        cases.put("functions/call-parameter-autocast.c", hex("34 12 34 12 34 12"));
        cases.put("functions/function-pointer-advanced-1.c", text("02 01 03 04 06 05 ").stackParameters()
                .expectText(SCREEN + 40, "   03 06 0a 10 15 ")
                .expectText(SCREEN + 80, "   01 01 01 01 01 ")
                .expectText(SCREEN + 120, "   02 03 04 06 06 ")
                .expectText(SCREEN + 160, "   03 00 04 02 07 "));
        cases.put("functions/function-pointer-noarg-call-10.c", text("hello ".repeat(10) + "world ".repeat(10)));
        cases.put("functions/global-label-problem.c", text("abca"));
        cases.put("functions/library-constructor-1.c", text("*"));
        cases.put("functions/library-constructor-2.c", screen().expectUnchanged(SCREEN, 2).expectText(SCREEN + 2, "*"));
        cases.put("functions/library-constructor-3.c", text("*"));
        cases.put("functions/void-parameter.c", text("..."));
        cases.put("functions/nomodify-4.c", text("b"));
        cases.put("pointers/deref-to-derefidx.c", text("c3"));
        cases.put("pointers/deref-to-derefidx-2.c", text("cd34"));
        cases.put("pointers/pointer-void-1.c", hex("12 34 78"));
        cases.put("pointers/pointer-void-2.c", hex("12 34 78"));
        cases.put("struct-pointers/parse-negated-struct-ref.c", screen().expectUnchanged(SCREEN, 1));
        cases.put("screen/variants/helloworld2.c", spaced("hello world!", "hello world!"));
        cases.put("screen/helloworld2-inline.c", spaced("hello world!", "hello world!"));
        cases.put("functions/inline-function-print.c", spaced("hello world!", "hello world!"));
        cases.put("strings/inline-string.c", text("message 1 message 2 message 3 "));
        cases.put("strings/inline-string-2.c", text("Hello World!"));
        cases.put("strings/string-const-consolidation.c", text("rexrexrex"));
        cases.put("strings/string-const-consolidation-noroot.c", text("rexrexrex"));
        cases.put("strings/string-const-consolidation-root.c", text("string1string2string3string1string2string4"));
        cases.put("strings/strip.c", text("helloworld!goodbe blue sk!"));
        cases.put("loops/variants/loop-problem3.c", screen().expectFill(SCREEN, 1024, 0xa6));
        cases.put("loops/forrangesymbolic.c", screen().expectFill(0x2000, 8192, 0x5a));
        cases.put("arrays/iterarray.c", screen().expectBytes(0x1105, 9, 10, 11, 12, 13));
        cases.put("control-flow/longjump.c", bytes(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10));
        cases.put("control-flow/longjump2.c", bytes(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10));
        cases.put("preprocessor/preprocessor-7.c", text("x"));
        cases.put("preprocessor/preprocessor-8.c", text("x"));
        cases.put("register-allocation/register-0.c", text("cml").expectBytes(3, 3));
        cases.put("register-allocation/var-register.c", screen().expectFill(SCREEN, 101, 200));
        cases.put("zero-page/var-register-zp-3.c", spaced("hello", "world").allowWrites(250, 4));
        cases.put("register-allocation/liverange-2.c", liveRange(false));
        cases.put("register-allocation/liverange-3.c", liveRange(true));
        cases.put("register-allocation/liverange-4.c", liveRange(false));
        cases.put("register-allocation/liverange-5.c", liveRange(true));
        cases.put("arithmetic/problem-negate-const.c", bytes(4));

        cases.put("stack-calls/stack-relative-addressing.c", text("321"));
        cases.put("stack-calls/procedure-callingconvention-stack-7.c", screen().stackParameters()
                .initialize(SCREEN, 0x73).expectFill(SCREEN, 40, '*').expectBytes(SCREEN + 80, 0x73));
        cases.put("stack-calls/procedure-callingconvention-stack-8.c", screen().stackParameters()
                .expectFill(SCREEN, 40, '*').expectBytes(SCREEN + 80, '-'));
        cases.put("stack-calls/procedure-callingconvention-stack-9.c", bytes(5).stackParameters()
                .expectFill(SCREEN + 40, 6, 0xa5 + 6));
        var points = screen().stackParameters();
        var vectors = screen().stackParameters();
        for (int i = 0; i < 5; i++) {
            points.expectBytes(SCREEN + 2 * i, i, i / 2);
            vectors.expectBytes(SCREEN + 5 * i, i, i / 2, i + 1, i * 2, ' ');
        }
        cases.put("stack-calls/procedure-callingconvention-stack-10.c", points);
        cases.put("stack-calls/procedure-callingconvention-stack-11.c", vectors);
        cases.put("stack-calls/procedure-callingconvention-stack-12.c", text("h e l l o w  o  r  l  d  ").stackParameters());
    }

    private static RuntimeExpectations spaced(String first, String second) {
        var fixture = screen();
        for (int i = 0; i < first.length(); i++) fixture.expectBytes(SCREEN + 2 * i, screenCode(first.charAt(i)));
        for (int i = 0; i < second.length(); i++) fixture.expectBytes(SCREEN + 80 + 2 * i, screenCode(second.charAt(i)));
        return fixture;
    }

    private static RuntimeExpectations liveRange(boolean countCalls) {
        var result = screen().expectFill(SCREEN, 101, 200);
        if (countCalls) result.expectBytes(SCREEN + 999, (0xa5 + 101 * 101 * 101) & 255);
        return result;
    }
}
