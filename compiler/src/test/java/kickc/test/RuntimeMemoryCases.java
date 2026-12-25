package kickc.test;

import java.util.Map;

import static kickc.test.RuntimeProgramCases.*;

/** Observable data, pointer and allocation results of standalone memory tests. */
final class RuntimeMemoryCases {
    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("structs/longlong.c", hex("e8 03 00 00 00 00 00 00")
                .expectHex(0x0410, "30 f8 ff ff ff ff ff ff")
                .expectHex(0x0420, "18 fc ff ff ff ff ff ff"));
        cases.put("register-allocation/test1-cross-procedure.c", bytes(1, 2, 3, 4));
        cases.put("register-allocation/ma_coalesce_problem.c", secondFrame());
        cases.put("loops/infloop-error.c", bytes(0, 255, 0));
        cases.put("expressions/inline-kasm-clobbermem.c", screen()
                .expectBytes(2, 2).expectFill(0x0400, 10, 2));
        cases.put("declarations/init-volatiles.c", screen().expectSymbolBytes("x", 0));
        cases.put("pointers/pointer-to-pointer-problem.c", hex("34 12 34 12"));
        cases.put("memory/malloc-problem-0.c", screen()
                .expectUnchanged(0x0400, 1).expectBytes(0x0401, 0, 0));

        byte[] ascending = new byte[256];
        byte[] descending = new byte[256];
        byte[] words = new byte[512];
        for (int i = 0; i < 256; i++) {
            ascending[i] = words[2 * i] = (byte) i;
            descending[i] = (byte) (255 - i);
        }
        cases.put("memory/malloc-0.c", screen().expectBytes(0x9f00, ascending));
        cases.put("memory/malloc-1.c", screen().expectBytes(0x9e00, words));
        cases.put("memory/mem-alignment.c", screen()
                .expectPageAligned("bs").expectSymbolBytes("bs", ascending)
                .expectPageAligned("main.cs").expectSymbolBytes("main.cs", descending));
        cases.put("arrays/array-length-symbolic-min.c", screen()
                .expectSymbolBytes("items", 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15));
        cases.put("arrays/fibmem.c", screen().expectSymbolBytes("fibs",
                0, 1, 1, 2, 3, 5, 8, 13, 21, 34, 55, 89, 144, 233, 121, 98, 219));
        byte[] fives = {5, 0, 5, 0, 5, 0, 5, 0, 5, 0};
        cases.put("arrays/inner-index-problem.c", screen()
                .expectSymbolBytes("v", fives).expectSymbolBytes("x", fives));
        cases.put("types/typeinference-problem.c", screen().expectSymbolFill("table", 127, 129, 0));
        cases.put("types/sizeof-problem.c", screen()
                .expectSymbolFill("ARR1", 0x12f, 1, 0).expectSymbolFill("ARR2", 2, 1, 0));
    }

    private static RuntimeExpectations secondFrame() {
        // The global phase advances by three per frame and the local phase by four per cell.
        byte[] row = new byte[40];
        for (int i = 0; i < row.length; i++) {
            double phase = (3 + 4 * i) * 2 * Math.PI / 256;
            row[i] = (byte) Math.round(127.5 + 127.5 * Math.sin(phase));
        }
        return screen().expectBytes(0x0400, row);
    }
}
