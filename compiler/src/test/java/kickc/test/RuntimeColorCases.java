package kickc.test;

import java.util.Arrays;
import java.util.Map;

import static kickc.test.RuntimeAlgorithmChecks.screenCode;
import static kickc.test.RuntimeProgramCases.*;

/** Programs that use the RT text display, color RAM, border and background. */
final class RuntimeColorCases {
    private static final int SCREEN = 0x0400;
    private static final int COLORS = 0xd800;
    private static final int BORDER = 0xd020;
    private static final int BACKGROUND = 0xd021;
    private static final int WIDTH = 40;
    private static final int GREEN = 5;

    static void register(Map<String, RuntimeExpectations> cases) {
        int[] sequence = {3, 4, 3, 18, 9, 1, 4, 2, 4, 5, 1};
        cases.put("expressions/assignment-compound.c", bytes(sequence)
                .expectBytes(SCREEN + WIDTH, sequence).expectFill(COLORS, sequence.length, GREEN));
        cases.put("types/cast-precedence-problem.c", bytes(106, 106).expectBytes(BACKGROUND, GREEN));
        cases.put("types/int-conversion.c", integerConversions());
        cases.put("screen/chessboard.c", chessboard());
        cases.put("pointers/comparison-rewriting-pointer.c", screen()
                .expectFill(SCREEN, 1000, screenCode('a')).expectFill(COLORS, 1000, 2));
        cases.put("optimization/consolidate-array-index-problem.c", screen()
                .expectFill(SCREEN + 12, 11, screenCode('a')).expectFill(COLORS + 12, 11, 0));
        // Both the function call and the post-increment on discarded expressions change b.
        cases.put("optimization/unused-vars.c", screen().expectFill(SCREEN, 101, 3).expectFill(COLORS, 101, 2));
        cases.put("optimization/true-inline-words.c", screen().expectText(0x0501, "m").expectBytes(BACKGROUND, GREEN));
        cases.put("constants/constantmin.c", bytes(81).expectBytes(BACKGROUND, 2).expectFill(SCREEN + WIDTH, WIDTH, 82));

        int[] colors = new int[WIDTH];
        int[] cycle = {1, 2, GREEN};
        for (int i = 0; i < WIDTH; i++) colors[i] = cycle[i % cycle.length];
        cases.put("arrays/inmem-const-array.c", screen().expectFill(SCREEN, WIDTH, '*').expectBytes(COLORS, colors));

        var even = screen().expectBytes(BORDER, 0);
        for (int i = 0; i < 128; i += 2) even.expectBytes(SCREEN + i, screenCode('a'));
        cases.put("loops/simple-loop.c", even);

        var sine = screen();
        for (int row = 0; row < 25; row++) {
            int column = (int) (20 + 20 * Math.sin(Math.toRadians(row * 360.0 / 25)));
            int offset = row * WIDTH + column;
            sine.expectBytes(SCREEN + offset, '*').expectBytes(COLORS + offset, 1);
        }
        cases.put("screen/inline-kasm-data.c", sine);
        cases.put("screen/textbox.c", textBoxes());
        cases.put("algorithms/voronoi.c", voronoi());
        cases.put("arrays/double-indexing-arrays.c", indexedColors());
        cases.put("register-allocation/problem-ma-var-overwrite.c", bytes(1));
        cases.put("zero-page/forced-zeropage.c", screen()
                .initialize(0xa0, 0x58, 2).initialize(0xd1, 0, 4)
                .expectUnchanged(0xa0, 2).expectUnchanged(0xd1, 2)
                .expectWord(SCREEN, 600 - 555).expectWord(0xf3, COLORS));
    }

    private static RuntimeExpectations indexedColors() {
        byte[] chars = new byte[1000];
        byte[] colors = new byte[1000];
        for (int i = 0; i < chars.length; i++) {
            chars[i] = (byte) i;
            colors[i] = (byte) (i < 600 ? i & 15 : 15 - (i & 15));
        }
        return screen().expectBytes(SCREEN, chars).expectBytes(COLORS, colors);
    }

    private static RuntimeExpectations voronoi() {
        // Second frame. The first four sites have moved once, ties go to the first site.
        int[][] sites = {{6, 6, 1}, {14, 8, 2}, {6, 15, 3}, {34, 1, 4}, {21, 17, 5}, {31, 22, 7}};
        byte[] colors = new byte[1000];
        for (int i = 0; i < colors.length; i++) {
            int best = Integer.MAX_VALUE;
            for (int[] site : sites) {
                int distance = Math.abs(i % WIDTH - site[0]) + Math.abs(i / WIDTH - site[1]);
                if (distance < best) {
                    best = distance;
                    colors[i] = (byte) (distance == 0 ? 0 : site[2]);
                }
            }
        }
        return screen().expectFill(SCREEN, 1000, 230).expectBytes(COLORS, colors);
    }

    private static RuntimeExpectations textBoxes() {
        // Uppercase letters encode the frame glyphs. Tildes mark untouched screen cells.
        String[] rows = {
                "UI~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~",
                "BB~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~",
                "BBUCCI~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~",
                "BBBUCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCI~~",
                "BBBBthis is a small test with word   B~~",
                "BBBBwrap, if a word is too long it   B~~",
                "BBBBmoves it to the next line. isn't B~~",
                "BBBBthat supercalifragilisticexpialidB~~",
                "BBBBocious? i think it's cool!UCCCCCCCCI",
                "BBBJCCCCCCCCCCCCCCCCCCCCCCCCCCBthis is B",
                "JKBnBdBoBbUCCCCCCCCCCI~~~~~~~~Ba small B",
                "~~BoBrBdBoBtextbox byB~~~~~~~~Btest    B",
                "UCCCCCCCCCCCCCCCCCCCICCCCI~~~~Bwith    B",
                "Bthis is a small    Bby  B~~~~Bword    B",
                "Btest with word     BCCCCCCCCIBwrap, ifB",
                "Bwrap, if a word is Bx by    BB a word B",
                "Btoo long it moves  Bf desireBBis too  B",
                "Bit to the next     B        BBlong it B",
                "Bline. isn't that suB        BBmoves itB",
                "BpercalifragilisticeB        BB to the B",
                "Bxpialidocious? i   B        BBnext    B",
                "Bthink it's cool!   B        BBline.   B",
                "B                   B        BBisn't   B",
                "B                   B        BBthat supB",
                "JCCCCCCCCCCCCCCCCCCCKCCCCCCCCKJCCCCCCCCK"
        };
        var fixture = screen();
        for (int row = 0; row < rows.length; row++) {
            var runs = java.util.regex.Pattern.compile("[^~]+").matcher(rows[row]);
            while (runs.find()) fixture.expectText(SCREEN + WIDTH * row + runs.start(), runs.group());
        }
        return fixture;
    }

    private static RuntimeExpectations chessboard() {
        var board = screen();
        for (int row = 0; row < 8; row++) {
            int[] colors = new int[8];
            for (int col = 0; col < 8; col++) colors[col] = (row + col + 1) & 1;
            board.expectFill(SCREEN + WIDTH * row, 8, 0xa0).expectBytes(COLORS + WIDTH * row, colors);
        }
        return board;
    }

    private static RuntimeExpectations integerConversions() {
        // KickC type IDs in operand order are unsigned/signed byte, word and dword.
        // The first group checks negation. Each subsequent group checks one left operand of addition.
        byte[][] ids = {
                {1, 2, 3, 4, 5, 6},
                {1, 1, 3, 4, 5, 6},
                {1, 2, 3, 4, 5, 6},
                {3, 3, 3, 3, 5, 6},
                {4, 4, 3, 4, 5, 6},
                {5, 5, 5, 5, 5, 5},
                {6, 6, 6, 6, 5, 6}
        };
        int[] offsets = {0, 40, 47, 54, 80, 87, 94};
        byte[] expected = new byte[1000];
        Arrays.fill(expected, (byte) ' ');
        var fixture = screen();
        for (int i = 0; i < ids.length; i++) {
            System.arraycopy(ids[i], 0, expected, offsets[i], ids[i].length);
            fixture.expectFill(COLORS + offsets[i], ids[i].length, GREEN);
        }
        return fixture.expectBytes(SCREEN, expected);
    }
}
