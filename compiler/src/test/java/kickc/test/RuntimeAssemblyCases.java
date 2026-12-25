package kickc.test;

import java.util.Map;

import static kickc.test.RuntimeAlgorithmChecks.screenCode;
import static kickc.test.RuntimeProgramCases.*;

/** Observable results of the inline assembly and KickAssembler tests. */
final class RuntimeAssemblyCases {
    private static final int SCREEN = 0x0400;

    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("addresses/address-5.c", text("cml").expectBytes(0x03, 3));
        cases.put("addresses/address-6.c", text("cml").expectBytes(0x3000, 3).allowWrites(0x3001, 1));

        // The sine table starts with 128 + 128 * sin(0).
        cases.put("arrays/arrays-init-kasm-0.c", bytes(128));
        cases.put("arrays/arrays-init-kasm-1.c", bytes(128).guard(0x1000, 256)
                .expectSnapshot(0x1000, new byte[]{(byte) 128}));

        cases.put("expressions/asm-culling-jmp.c", text("c"));
        cases.put("expressions/asm-mnemonic-names.c", bytes(1, 1));
        cases.put("expressions/inline-asm.c", fourPages());
        cases.put("expressions/inline-asm-clobber.c", screen().expectFill(SCREEN, 101, 100));
        cases.put("expressions/inline-asm-label.c", copyTable());
        cases.put("expressions/inline-asm-ma-var.c", bytes(0x55 ^ (9 * 10 / 2)));
        cases.put("expressions/inline-asm-optimized.c", screen().expectFill(SCREEN, 5, 0));
        cases.put("expressions/inline-asm-param.c", text("a"));
        cases.put("expressions/inline-asm-refout.c", copyTable().expectText(SCREEN + 40, "c"));
        cases.put("expressions/inline-asm-refout-const.c", copyTable());
        cases.put("expressions/inline-asm-refout-var.c", screen().expectFill(SCREEN, 11, screenCode('a')));
        cases.put("expressions/inline-asm-uses-1.c", screen().expectBytes(0x1009, 7 ^ 0x55));
        // The STA changes the low byte of zp2 from $00 to $28 before the second indexed write.
        cases.put("expressions/inline-asm-uses-problem-2.c", screen().expectWord(0xfc, SCREEN + 40)
                .expectBytes(SCREEN + 1, '*').expectBytes(SCREEN + 42, '*'));
        cases.put("expressions/inline-kasm-clobber.c", bytes(0));
        cases.put("expressions/inline-kasm-loop.c", screen().expectFill(SCREEN, 1001, 0)
                .expectUnchanged(SCREEN + 1001, 23));
        cases.put("expressions/inline-kasm-refout.c", copyTable());
    }

    private static RuntimeExpectations copyTable() {
        return screen().expectUnchanged(SCREEN, 1).expectText(SCREEN + 1, "cml!");
    }

    private static RuntimeExpectations fourPages() {
        RuntimeExpectations result = screen();
        // DEX/BNE ends the loop before X=0 is stored in each page.
        for (int page = SCREEN; page < SCREEN + 1024; page += 256)
            result.expectUnchanged(page, 1).expectFill(page + 1, 255, screenCode('a'));
        return result;
    }
}
