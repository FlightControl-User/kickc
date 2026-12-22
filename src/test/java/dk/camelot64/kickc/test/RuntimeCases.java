package dk.camelot64.kickc.test;

import dk.camelot64.kickc.test.TestRuntimeBase.RuntimeOptions;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static dk.camelot64.kickc.test.RuntimeAlgorithmChecks.screenCode;

/** The same independent expectations run in each single-mode suite and the four-mode suites. */
interface RuntimeCases {
    int SCREEN = 0x0400;
    int COLORS = 0xd800;
    int PAGE_SIZE = 1024;
    int SENTINEL = 0xa5;

    void compileAndRuntime(String source, RuntimeOptions options) throws Exception;

    private void run(String name, RuntimeExpectations expectations) throws Exception {
        compileAndRuntime("rt/" + name + ".c", new RuntimeOptions().expect(expectations));
    }

    private static RuntimeExpectations guardedScreen() {
        // loop-problem3 intentionally writes the entire 1 KiB, including the 24 off-screen bytes.
        return new RuntimeExpectations().limitStack(16).guard(SCREEN - 1, 1).guard(SCREEN + PAGE_SIZE, 1);
    }

    private static RuntimeExpectations screen() {
        return guardedScreen().fillMemory(SCREEN, PAGE_SIZE, SENTINEL);
    }

    private static RuntimeExpectations filled(int count, int value) {
        return screen().expectFill(SCREEN, count, value).expectUnchanged(SCREEN + count, PAGE_SIZE - count);
    }

    private static RuntimeExpectations text(String value) {
        int[] codes = value.chars().map(c -> screenCode((char) c)).toArray();
        return screen().expectBytes(SCREEN, codes).expectUnchanged(SCREEN + codes.length, PAGE_SIZE - codes.length);
    }

    @Test default void testFillscreen1() throws Exception { run("screen/variants/fillscreen-1", filled(1000, ' ')); }
    @Test default void testFillscreen2() throws Exception { run("screen/variants/fillscreen-2", filled(1000, ' ')); }
    @Test default void testFillscreen3() throws Exception { run("screen/variants/fillscreen-3", filled(1000, ' ')); }
    @Test default void testHelloworld0() throws Exception { run("screen/variants/helloworld0", text("hello world!")); }

    @Test default void testHelloworld2() throws Exception {
        byte[] expected = new byte[PAGE_SIZE];
        Arrays.fill(expected, (byte) SENTINEL);
        String msg = "hello world!";
        RuntimeExpectations fixture = screen();
        for (int i = 0; i < msg.length(); i++) {
            expected[2 * i] = expected[80 + 2 * i] = (byte) screenCode(msg.charAt(i));
            fixture.requireWrites(SCREEN + 2 * i, 1).requireWrites(SCREEN + 80 + 2 * i, 1);
        }
        run("screen/helloworld2", fixture.expectSnapshot(SCREEN, expected));
    }

    @Test default void testLoopBreakContinue() throws Exception { run("loops/variants/loop-break-continue", text("hellobravenewworld")); }

    @Test default void testLoopBreakNested() throws Exception {
        int a = screenCode('a');
        run("loops/variants/loop-break-nested", screen().initialize(SCREEN + 13, a).initialize(SCREEN + 80, a)
                .expectFill(SCREEN, 13, a).expectUnchanged(SCREEN + 13, 27)
                .expectFill(SCREEN + 40, 40, a).expectUnchanged(SCREEN + 80, PAGE_SIZE - 80));
    }

    @Test default void testLoopBreak() throws Exception {
        int a = screenCode('a');
        run("loops/variants/loop-break", filled(13, a).initialize(SCREEN + 13, a));
    }

    private static RuntimeExpectations incrementNonSpaces(int from, int until) {
        byte[] seed = new byte[PAGE_SIZE];
        Arrays.fill(seed, (byte) SENTINEL);
        seed[1] = ' ';
        seed[3] = (byte) 0xff;
        seed[239] = ' ';
        byte[] expected = seed.clone();
        RuntimeExpectations fixture = guardedScreen().initialize(SCREEN, seed);
        for (int i = from; i < until; i++) {
            if (seed[i] == ' ') continue;
            expected[i]++;
            fixture.requireWrites(SCREEN + i, 1);
        }
        return fixture.expectSnapshot(SCREEN, expected);
    }

    @Test default void testLoopContinue() throws Exception { run("loops/variants/loop-continue", incrementNonSpaces(0, 241)); }
    @Test default void testLoopWhileContinue() throws Exception { run("loops/variants/loop-while-continue", incrementNonSpaces(1, 240)); }
    @Test default void testLoopForContinue() throws Exception { run("loops/variants/loop-for-continue", text("hellobravenewworld!")); }

    @Test default void testLoopForEmptyBody() throws Exception {
        compileAndRuntime("rt/loops/variants/loop-for-empty-body.c", new RuntimeOptions().illegalOpcodes().expect(text("6")));
    }

    private static RuntimeExpectations sideEffect() {
        return screen().expectUnchanged(SCREEN, 8).expectBytes(SCREEN + 8, screenCode('x'))
                .expectUnchanged(SCREEN + 9, PAGE_SIZE - 9);
    }

    @Test default void testLoopForSideeffect() throws Exception { run("loops/variants/loop-for-sideeffect", sideEffect()); }
    @Test default void testLoopWhileSideeffect() throws Exception { run("loops/variants/loop-while-sideeffect", sideEffect()); }
    @Test default void testLoopMemsetMin() throws Exception { run("loops/variants/loop-memset-min", filled(1000, screenCode('c'))); }
    @Test default void testLoopProblem() throws Exception { run("loops/variants/loop-problem", text("5")); }

    @Test default void testLoopProblem2() throws Exception {
        run("loops/loop-problem2", filled(1000, ' ').initialize(0xd020, 0xff).expectBytes(0xd020, 2)
                .guard(0xd01f, 1).guard(0xd021, 1));
    }

    @Test default void testLoopProblem3() throws Exception {
        run("loops/loop-problem3", screen().initialize(SCREEN + 1000, 0xff)
                .expectFill(SCREEN, 1000, SENTINEL + 1).expectBytes(SCREEN + 1000, 0)
                .expectFill(SCREEN + 1001, 23, SENTINEL + 1));
    }

    @Test default void testLoopWhileMin() throws Exception {
        byte[] expected = new byte[100];
        for (int i = 0; i < expected.length; i++) expected[i] = (byte) i;
        run("loops/variants/loop-while-min", screen().expectBytes(SCREEN, expected).expectUnchanged(SCREEN + 100, PAGE_SIZE - 100));
    }

    @Test default void testLoop100() throws Exception { run("loops/loop100", new RuntimeExpectations().limitStack(16).expectResult(100)); }
    @Test default void testLoopmin() throws Exception { run("loops/loopmin", new RuntimeExpectations().limitStack(16).expectResult(40)); }

    @Test default void testLoopheadProblem() throws Exception {
        run("loops/variants/loophead-problem", screen().expectFill(SCREEN, 3, screenCode('b')).expectUnchanged(SCREEN + 3, 37)
                .expectBytes(SCREEN + 40, screenCode('a'), screenCode('b')).expectUnchanged(SCREEN + 42, PAGE_SIZE - 42));
    }

    @Test default void testLoopheadProblem2() throws Exception {
        // Minimum at index 2, signed word -200, with a one-byte gap.
        run("loops/variants/loophead-problem-2", screen().expectBytes(SCREEN, 2).expectUnchanged(SCREEN + 1, 1)
                .expectBytes(SCREEN + 2, 0x38, 0xff)
                .expectUnchanged(SCREEN + 4, PAGE_SIZE - 4));
    }

    @Test default void testLoopheadProblem3() throws Exception {
        // 4 * 123 in the emulated border and background registers.
        run("loops/loophead-problem-3", screen().expectBytes(0xd020, 0xec, 1).expectUnchanged(SCREEN, PAGE_SIZE)
                .guard(0xd01f, 1).guard(0xd022, 1));
    }

    @Test default void testLoopheadTrivial1() throws Exception { run("loops/variants/loophead-trivial-1", filled(40, '*')); }
    @Test default void testLoopnest() throws Exception { run("loops/variants/loopnest", filled(1, 1)); }
    @Test default void testLoopnest2() throws Exception { run("loops/variants/loopnest2", filled(1, 1)); }
    @Test default void testLoopnest3() throws Exception { run("loops/variants/loopnest3", filled(101, 100)); }
    @Test default void testLoopsplit() throws Exception { run("loops/variants/loopsplit", filled(1, 0xff)); }

    @Test default void testCoalesceZpNearLimit() throws Exception {
        run("register-allocation/coalesce-zp-near-limit", guardedScreen()
                .requireWrites(SCREEN, 12).requireWrites(SCREEN + 40, 20).requireWrites(SCREEN + 80, 28)
                .checkResult("16-byte coalescing result", 16, RuntimeAlgorithmChecks::coalesceZp));
    }

    @Test default void testCoalesceSpeedLongPhase() throws Exception {
        // Clear six rows, then print DONE on the seventh.
        run("register-allocation/coalesce-speed-long-phase", guardedScreen().requireWrites(SCREEN, 244)
                .expectUnchanged(SCREEN + 244, PAGE_SIZE - 244)
                .check("four sums and mix", RuntimeAlgorithmChecks::coalesceSpeed));
    }

    @Test default void testKnightTour() throws Exception {
        RuntimeExpectations fixture = guardedScreen();
        for (int base : new int[]{SCREEN, COLORS}) {
            fixture.requireWrites(base + 80, 29).requireWrites(base + 520, 30);
            for (int row = 0; row < 8; row++) fixture.requireWrites(base + 172 + 40 * row, 16);
            fixture.expectUnchanged(base + 550, PAGE_SIZE - 550);
        }
        run("algorithms/knight-tour", fixture.check("64 legal moves and colors", RuntimeAlgorithmChecks::knightTour));
    }

    @Test default void testEightQueens() throws Exception {
        // clrscr() writes both matrices, including cells outside the board.
        run("algorithms/eightqueens", guardedScreen().limitStack(32).requireWrites(SCREEN, 1000).requireWrites(COLORS, 1000)
                .expectUnchanged(SCREEN + 1000, 24).expectUnchanged(COLORS + 1000, 24)
                .check("92 solutions and legal board", RuntimeAlgorithmChecks::eightQueens));
    }
}
