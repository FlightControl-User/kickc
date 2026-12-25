package kickc.test;

import java.util.Map;

import static kickc.test.RuntimeProgramCases.screen;

/** RT treats the border and background addresses as ordinary bytes of RAM. */
final class RuntimeDisplayCases {
    private static final int SCREEN = 0x0400;
    private static final int BORDER = 0xd020;
    private static final int BACKGROUND = 0xd021;

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("functions/asm-uses-0.c", display().expectBytes(BORDER, 0));

        // Taking a function's address must not call it. The last index in 0..100 selects fn1.
        cases.put("functions/function-pointer-noarg.c", display().expectUnchanged(BORDER, 2)
                .expectPointer(SCREEN, "fn1", 0).expectPointer(SCREEN + 2, "fn2", 0));
        cases.put("functions/function-pointer-noarg-2.c", display().expectUnchanged(BORDER, 2)
                .expectPointer(SCREEN, "fn1", 0));
        cases.put("functions/function-pointer-noarg-call.c", display().expectBytes(BORDER, 0x21));
        cases.put("functions/function-pointer-noarg-call-11.c", display().expectBytes(BORDER, 0x21, 0x41));
        cases.put("functions/function-pointer-noarg-call-12.c", display().expectBytes(BORDER, 0x21, 0x41));

        // The RT loops run six times. Only call-4 returns fn1 for both even and odd indices.
        cases.put("functions/function-pointer-noarg-3.c", display().expectBytes(BORDER, 0x23, 0x43));
        cases.put("functions/function-pointer-noarg-call-2.c", display().expectBytes(BORDER, 0x23, 0x43));
        cases.put("functions/function-pointer-noarg-call-3.c", display().expectBytes(BORDER, 0x23, 0x43));
        cases.put("functions/function-pointer-noarg-call-4.c", display().expectBytes(BORDER, 0x26)
                .expectUnchanged(BACKGROUND, 1));
        cases.put("functions/function-pointer-noarg-call-5.c", display().expectBytes(BORDER, 0x23, 0x43));
        cases.put("functions/function-pointer-return.c", display().expectUnchanged(BORDER, 2)
                .expectLowByte(SCREEN, "fn1", 0));
        cases.put("functions/function-pointer-return-1.c", display().stackParameters().expectBytes(BORDER, 0x23, 0x43)
                .expectBytes(SCREEN, 0x23));
        cases.put("functions/function-pointer-return-3.c", display().expectBytes(BORDER, 1, 2));

        // Each of the three color cells triggers an increment of the entire visible screen.
        cases.put("functions/function-pointer-noarg-call-6.c", screen()
                .initialize(0xd800, 1, 0x7f, 0xff).expectBytes(0xd800, 2, 0x80, 0)
                .expectFill(SCREEN, 1000, 0xa5 + 3).expectUnchanged(SCREEN + 1000, 24));

        cases.put("functions/varcall-1.c", display().expectBytes(BACKGROUND, 0x0b));
        cases.put("functions/varcall-2.c", display().expectBytes(BACKGROUND, 4));
        cases.put("functions/varcall-3.c", display().expectWord(BORDER, 2 * (0x0102 + 0x0203)));
        cases.put("functions/varcall-4.c", display().expectBytes(BORDER, 7 + 6));
        cases.put("functions/varcall-5.c", display().expectBytes(BORDER, 2, 4));
        cases.put("functions/varcall-6.c", display().expectBytes(BORDER, 4, 7));
        cases.put("functions/varcall-7.c", display().expectBytes(BORDER, 3, 5));
        cases.put("functions/varcall-8.c", display().expectBytes(BORDER, 3, 5));
        cases.put("functions/varcall-9.c", display().expectBytes(BORDER, 5 + 6 + 7 + 8 + 9 + 10 + 11 + 12));

        cases.put("declarations/localscope-simple.c", display().expectBytes(BACKGROUND, 1));
        cases.put("struct-pointers/struct-pointer-to-member.c", display().expectBytes(BORDER, 0, 6));
        cases.put("preprocessor/double-import.c", display().expectBytes(BACKGROUND, 2));
        cases.put("preprocessor/bgblack.c", display().expectBytes(BACKGROUND, 0));
        cases.put("expressions/incd020.c", display().expectBytes(SCREEN, 0x21).expectBytes(BORDER, 0x20));
        cases.put("expressions/incd020-2.c", display().expectBytes(BORDER, 255));
        cases.put("pointers/ptr-complex.c", pointerCopies());

        // The original loop-problem2 fixture starts with $ff. Exercise its other branch here.
        cases.put("loops/variants/loop-problem2.c", display().expectFill(SCREEN, 1000, ' ')
                .expectUnchanged(SCREEN + 1000, 24).expectBytes(BORDER, 3).guard(BORDER - 1, 1).guard(BACKGROUND, 1));
        cases.put("loops/variants/loophead-problem-3.c", display().expectWord(BORDER, 4 * 123)
                .expectUnchanged(SCREEN, 1024).guard(BORDER - 1, 1).guard(BACKGROUND + 1, 1));
        cases.put("memory/test-kasm.c", display().expectBytes(BORDER, 0x21));
        cases.put("memory/test-kasm-pc.c", display().expectBytes(BORDER, 3)
                .guard(0x2000, 3).expectSnapshot(0x2000, new byte[]{1, 2, 3}));
        cases.put("screen/scroll-clobber.c", screen().expectUnchanged(SCREEN, 1)
                .expectText(SCREEN + 1, "0123456701234567").expectUnchanged(SCREEN + 17, 1024 - 17));
    }

    private static RuntimeExpectations display() {
        return screen().initialize(BORDER, 0x20, 0x40);
    }

    private static RuntimeExpectations pointerCopies() {
        byte[] first = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
        byte[] last = {31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41};
        return display().initialize(SCREEN + 40, first).initialize(SCREEN + 121, 21, 22)
                .initialize(SCREEN + 200, last)
                .expectBytes(SCREEN, first).expectBytes(SCREEN + 81, 21, 22)
                .expectBytes(SCREEN + 160, last).expectBytes(BORDER, 0x22, 0x3f);
    }
}
