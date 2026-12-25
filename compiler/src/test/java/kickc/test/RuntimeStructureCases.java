package kickc.test;

import java.util.Map;

import static kickc.test.RuntimeProgramCases.*;

/** Observable results of struct, struct pointer and union examples. */
final class RuntimeStructureCases {
    static void register(Map<String, RuntimeExpectations> cases) {
        cases.put("structs/problem-array-struct-init.c", bytes(1, 2, 1, 0, 3, 4, 2, 0, 5, 6, 3, 0));
        cases.put("structs/problem-struct-inline-parameter.c", text("-c-"));
        cases.put("structs/problem-struct-inline-parameter-1.c", text("-c-"));
        cases.put("structs/struct-3.c", bytes(1, 4, 2, 4));
        String people = "4 jesper 7 henriette ";
        cases.put("structs/struct-11.c", text(people));
        cases.put("structs/struct-11b.c", text("jg hg "));
        cases.put("structs/struct-12.c", text(people));
        cases.put("structs/struct-22.c", bytes(4, 5)); // The second call overwrites the first.
        cases.put("structs/struct-44.c", screen()
                .expectText(0x0400 + 40 * 10, "r:0064 c:(00c8,012c) 02")
                .expectText(0x0400 + 40 * 11, "r:0032 c:(0096,015e) 01"));
        cases.put("structs/struct-45.c", screen().expectText(0x8000, "RW"));
        cases.put("structs/struct-46.c", screen().expectText(0x8000, "1"));
        cases.put("structs/struct-47.c", screen().expectUnchanged(0x400, 256).expectBytes(0x500, 1, 2));
        cases.put("structs/struct-48.c", screen().expectText(0x8000, "RW"));
        cases.put("structs/struct-49.c", credits());
        cases.put("structs/struct-pos-fill.c", positions());
        // Each index addresses a two-byte point. Only even indexes are assigned.
        cases.put("structs/struct-unwinding-2.c", bytes(1, 2).expectBytes(0x404, 1, 2)
                .expectBytes(0x408, 3, 4).expectBytes(0x40c, 3, 4));

        cases.put("struct-pointers/struct-pointer-ints.c", screen().expectWord(0x400, 255 + 1000));
        var previousBlocks = screen();
        for (int i = 0; i < 10; i++) previousBlocks.expectWord(0x402 + 6 * i, 0x100 + i);
        cases.put("struct-pointers/struct-pointer-typing.c", previousBlocks);
        cases.put("struct-pointers/struct-ptr-18.c", bytes(1, 2, 3, 4));
        cases.put("struct-pointers/struct-ptr-19.c", bytes(1, 2, 1, 2));
        cases.put("struct-pointers/struct-ptr-23.c", text("1 jgr 8 hbg "));
        cases.put("struct-pointers/struct-ptr-24.c", screen().expectBytes(0x404, 1));
        cases.put("struct-pointers/struct-ptr-28.c", text(people));
        cases.put("struct-pointers/struct-ptr-29.c", text("4 jesper 7 repsej "));
        cases.put("struct-pointers/struct-ptr-30.c", bytes(1).expectWord(0x401, 2111)
                .expectBytes(0x403, ' ', 3).expectWord(0x405, 4222)
                .expectBytes(0x407, ' ', 0, 0, 0, ' ', 0, 0, 0, ' '));
        cases.put("struct-pointers/struct-ptr-31.c", text(people));
        cases.put("struct-pointers/struct-ptr-34.c", text(people));
        cases.put("unions/union-7.c", bytes(0, 0x12, ' ', 0, 0x34, ' '));
    }

    private static RuntimeExpectations credits() {
        String output = "Wolfgang Amadeus Mozart \"Eine kleine Nachtmusik\" (KV 525) "
                + "Ported to the SID in 1987 by Joachim von Bassewitz (joachim@von-bassewitz.de) "
                + "and Ullrich von Bassewitz (ullrich@von-bassewitz.de) C Implementation by "
                + "Ullrich von Bassewitz Press any key to quit... ";
        // '@' is screen code zero, so both C strings stop after the username.
        return text(output.replace("@von-bassewitz.de)", ""));
    }

    private static RuntimeExpectations positions() {
        byte[] points = new byte[64 * 2];
        for (int i = 0; i < 64; i++) {
            // x advances by 20 per point with an extra increment at the start of each row.
            points[2 * i] = (byte) (20 * i + i / 8 + 1);
            points[2 * i + 1] = (byte) (20 * (i / 8));
        }
        return screen().expectSymbolBytes("p", points);
    }
}
