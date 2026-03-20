package dk.camelot64.kickc.test;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;

/**
 * Runtime emulator tests — each source file is its own @Test method.
 * Extends TestPrograms to reuse the compile/assemble/bin-dir infrastructure.
 */
public class TestRuntime extends TestPrograms {

    // Reference files live in src/test/ref/ with .runtime.log / .runtime.png suffix
    private static final String REF_PATH = "src/test/ref/";

    // ── Configuration types ───────────────────────────────────────────────────

    /**
     * Describes an arbitrary memory region to be included in the {@code .runtime.state} dump.
     *
     * @param start inclusive start address (0x0000–0xFFFF)
     * @param end   inclusive end address
     * @param label human-readable section heading used in the state file; when {@code null}
     *              a heading of the form {@code "$XXXX-$XXXX"} is generated automatically.
     */
    public record MemoryRegion(int start, int end, String label) {
        /** Convenience constructor — auto-generates a {@code "$XXXX-$XXXX"} label. */
        public MemoryRegion(int start, int end) {
            this(start, end, null);
        }
        /** Returns the label to use in the state dump header. */
        public String effectiveLabel() {
            return label != null ? label : String.format("$%04X-$%04X", start, end);
        }
    }

    /**
     * Fluent options object for a {@link #compileAndRuntime(String, RuntimeOptions)} run.
     * All setter methods return {@code this} so calls can be chained:
     * <pre>
     *   compileAndRuntime("myprog.c", new RuntimeOptions()
     *       .illegalOpcodes()
     *       .clockSpeedKhz(985)
     *       .addRegion(0x0400, 0x07FF, "Screen RAM"));
     * </pre>
     */
    public static class RuntimeOptions {

        private boolean illegalOpcodes  = dk.camelot64.kickc.runtime.RuntimeOptionsDefaults.ILLEGAL_OPCODES;
        private int     clockSpeedKhz   = dk.camelot64.kickc.runtime.RuntimeOptionsDefaults.CLOCK_SPEED_KHZ;
        private int     maxInstructions = dk.camelot64.kickc.runtime.RuntimeOptionsDefaults.MAX_INSTRUCTIONS;
        private boolean showScreen      = dk.camelot64.kickc.runtime.RuntimeOptionsDefaults.SHOW_SCREEN;
        private int     screenScale     = dk.camelot64.kickc.runtime.RuntimeOptionsDefaults.SCREEN_SCALE;
        private int     autoCloseMs     = dk.camelot64.kickc.runtime.RuntimeOptionsDefaults.AUTO_CLOSE_MS;
        private final ArrayList<MemoryRegion> extraRegions = new ArrayList<>();

        /**
         * Allow undocumented / illegal NMOS 6502 opcodes.
         * Equivalent to targeting {@code MOS6502X} / {@code rtx.tgt}.
         */
        public RuntimeOptions illegalOpcodes() {
            this.illegalOpcodes = true;
            return this;
        }

        /**
         * Set whether illegal opcodes are allowed.
         *
         * @param value {@code true} → MOS6502X (rtx.tgt); {@code false} → MOS6502 (rt.tgt)
         */
        public RuntimeOptions illegalOpcodes(boolean value) {
            this.illegalOpcodes = value;
            return this;
        }

        /**
         * Set the emulated clock speed.
         *
         * @param khz target speed in KHz (e.g. 1000 = 1 MHz, 985 = PAL C64, 500 = 0.5 MHz);
         *            0 (default) = run as fast as possible, no throttling.
         */
        public RuntimeOptions clockSpeedKhz(int khz) {
            this.clockSpeedKhz = khz;
            return this;
        }

        /**
         * Set the maximum number of instructions before the emulator raises a TIMEOUT stop.
         * Defaults to {@link dk.camelot64.kickc.runtime.RuntimeOptionsDefaults#MAX_INSTRUCTIONS}.
         *
         * @param max maximum instruction count; must be &gt; 0
         */
        public RuntimeOptions maxInstructions(int max) {
            this.maxInstructions = max;
            return this;
        }

        /**
         * Append an auto-labelled memory region to the {@code .runtime.state} hex dump.
         *
         * @param start inclusive start address
         * @param end   inclusive end address
         */
        public RuntimeOptions addRegion(int start, int end) {
            extraRegions.add(new MemoryRegion(start, end));
            return this;
        }

        /**
         * Append a labelled memory region to the {@code .runtime.state} hex dump.
         *
         * @param start inclusive start address
         * @param end   inclusive end address
         * @param label section heading used in the state file
         */
        public RuntimeOptions addRegion(int start, int end, String label) {
            extraRegions.add(new MemoryRegion(start, end, label));
            return this;
        }

        /**
         * Append a pre-built {@link MemoryRegion} to the {@code .runtime.state} hex dump.
         */
        public RuntimeOptions addRegion(MemoryRegion region) {
            extraRegions.add(region);
            return this;
        }

        /**
         * Open a live Swing window that shows the C64 screen updating in real-time
         * while the PRG executes.  The window repaints at ~50 Hz in a background thread.
         * Pixel scale is controlled by {@link #screenScale(int)}.
         */
        public RuntimeOptions showScreen() {
            this.showScreen = true;
            return this;
        }

        /**
         * Set the pixel scale for the live screen window.
         * <ul>
         *   <li>1 (default) = single pixel per C64 pixel — full frame 384×270</li>
         *   <li>2            = double pixel per C64 pixel — full frame 768×540</li>
         * </ul>
         *
         * @param scale pixel multiplier; must be ≥ 1
         */
        public RuntimeOptions screenScale(int scale) {
            this.screenScale = scale;
            return this;
        }

        // ── Accessors (package-private, used by compileAndRuntime) ────────

        boolean isIllegalOpcodes()                { return illegalOpcodes; }
        int     getClockSpeedKhz()                { return clockSpeedKhz; }
        int     getMaxInstructions()              { return maxInstructions; }
        boolean isShowScreen()                    { return showScreen; }
        int     getScreenScale()                  { return screenScale; }
        int     getAutoCloseMs()                  { return autoCloseMs; }
        ArrayList<MemoryRegion> getExtraRegions() { return extraRegions; }

        /**
         * Override how long (ms) the screen window stays open after execution ends.
         * {@code 0} = wait for user to close manually.
         */
        public RuntimeOptions autoCloseMs(int ms) {
            this.autoCloseMs = ms;
            return this;
        }
    }

    // ── Individual test cases ─────────────────────────────────────────────────

    @Test public void testFillscreen1()          throws Exception { compileAndRuntime("fillscreen-1.c"); }
    @Test public void testFillscreen2()          throws Exception { compileAndRuntime("fillscreen-2.c"); }
    @Test public void testFillscreen3()          throws Exception { compileAndRuntime("fillscreen-3.c"); }
    @Test public void testHelloworld0()          throws Exception { compileAndRuntime("helloworld0.c"); }
    @Test public void testHelloworld2()          throws Exception { compileAndRuntime("helloworld2.c"); }
    @Test public void testLoopBreakContinue()    throws Exception { compileAndRuntime("loop-break-continue.c"); }
    @Test public void testLoopBreakNested()      throws Exception { compileAndRuntime("loop-break-nested.c"); }
    @Test public void testLoopBreak()            throws Exception { compileAndRuntime("loop-break.c"); }
    @Test public void testLoopContinue()         throws Exception { compileAndRuntime("loop-continue.c"); }
    @Test public void testLoopForContinue()      throws Exception { compileAndRuntime("loop-for-continue.c"); }
    @Test public void testLoopForEmptyBody()     throws Exception { compileAndRuntime("loop-for-empty-body.c", new RuntimeOptions().illegalOpcodes()); }
    @Test public void testLoopForSideeffect()    throws Exception { compileAndRuntime("loop-for-sideeffect.c"); }
    @Test public void testLoopMemsetMin()        throws Exception { compileAndRuntime("loop-memset-min.c"); }
    @Test public void testLoopProblem()          throws Exception { compileAndRuntime("loop-problem.c"); }
    @Test public void testLoopProblem2()         throws Exception { compileAndRuntime("loop-problem2.c"); }
    @Test public void testLoopProblem3()         throws Exception { compileAndRuntime("loop-problem3.c"); }
    @Test public void testLoopWhileContinue()    throws Exception { compileAndRuntime("loop-while-continue.c"); }
    @Test public void testLoopWhileMin()         throws Exception { compileAndRuntime("loop-while-min.c"); }
    @Test public void testLoopWhileSideeffect()  throws Exception { compileAndRuntime("loop-while-sideeffect.c"); }
    @Test public void testLoop100()              throws Exception { compileAndRuntime("loop100.c"); }
    @Test public void testLoopheadProblem()      throws Exception { compileAndRuntime("loophead-problem.c"); }
    @Test public void testLoopheadTrivial1()     throws Exception { compileAndRuntime("loophead-trivial-1.c"); }
    @Test public void testLoopmin()              throws Exception { compileAndRuntime("loopmin.c"); }
    @Test public void testLoopnest()             throws Exception { compileAndRuntime("loopnest.c"); }
    @Test public void testLoopnest2()            throws Exception { compileAndRuntime("loopnest2.c"); }
    @Test public void testLoopnest3()            throws Exception { compileAndRuntime("loopnest3.c"); }
    @Test public void testLoopsplit()            throws Exception { compileAndRuntime("loopsplit.c"); }
    @Test public void testKnightTour()           throws Exception { compileAndRuntime("knight-tour.c", new RuntimeOptions().showScreen().screenScale(2).clockSpeedKhz(100)); }
    @Test public void testEightQueens()          throws Exception { compileAndRuntime("examples/rt/eightqueens.c", new RuntimeOptions().showScreen().screenScale(2).addRegion(0x0400, 0x07FF, "Screen RAM")); }

    // ── Core runtime helpers ──────────────────────────────────────────────────

    /** Compile and run with all default options (official opcodes, unlimited speed, no extra regions). */
    protected void compileAndRuntime(String cFile) throws Exception {
        compileAndRuntime(cFile, new RuntimeOptions());
    }

    /**
     * Compile and run the given .c file in the in-process 6502 emulator.
     *
     * <p>All behaviour is controlled through {@code options}:
     * <ul>
     *   <li>{@link RuntimeOptions#illegalOpcodes()} — target MOS6502X (rtx.tgt)</li>
     *   <li>{@link RuntimeOptions#clockSpeedKhz(int)} — throttle to a specific KHz</li>
     *   <li>{@link RuntimeOptions#addRegion(int, int, String)} — extra memory regions in the state dump</li>
     * </ul>
     *
     * @param cFile   source file name (relative, looked up via the test include path)
     * @param options run-time configuration; use {@code new RuntimeOptions()} for all defaults
     */
    protected void compileAndRuntime(String cFile, RuntimeOptions options) throws Exception {
        String platformName = options.isIllegalOpcodes() ? "rtx" : "rt";
        String platformFile = platformName + ".tgt";

        // Compile with the chosen platform
        ArrayList<java.nio.file.Path> makeFiles = new ArrayList<>();
        makeFiles.add(java.nio.file.Paths.get(cFile));
        java.io.File tgtFile = dk.camelot64.kickc.SourceLoader.loadFile(
                platformFile, makeFiles.get(0), List.of("src/main/kc/target"));
        dk.camelot64.kickc.model.TargetPlatform rtPlatform =
                dk.camelot64.kickc.parser.CTargetPlatformParser.parseTargetPlatformFile(
                        platformName, tgtFile, makeFiles.get(0), List.of("src/main/kc/target"));
        testFile(null, makeFiles, null, null, null, true, rtPlatform);

        String baseFileName = cFile.substring(0, cFile.lastIndexOf('.'));
        java.io.File prgFile = getBinFile(baseFileName, ".prg");
        if (!prgFile.exists() || prgFile.length() == 0) {
            System.err.println("Skipping runtime test for " + prgFile.getAbsolutePath() + ": .prg not found or empty.");
            return;
        }

        // Load .prg into emulator memory and run
        byte[] prg = java.nio.file.Files.readAllBytes(prgFile.toPath());
        dk.camelot64.kickc.runtime.InProcess6502Runtime runtime =
                new dk.camelot64.kickc.runtime.InProcess6502Runtime();
        dk.camelot64.kickc.runtime.PrgLoader.LoadedPrg loadedPrg =
                dk.camelot64.kickc.runtime.PrgLoader.loadToMemory(prg, runtime.getMemory());
        runtime.resetTo(loadedPrg.startAddress());
        writeBootScreen(runtime.getMemory(), prg);
        if (options.getClockSpeedKhz() > 0)
            runtime.setClockSpeedKhz(options.getClockSpeedKhz());
        dk.camelot64.kickc.runtime.InProcess6502Runtime.ExecutionResult result;
        if (options.isShowScreen()) {
            result = dk.camelot64.kickc.runtime.C64ScreenViewer.runInteractive(
                    runtime,
                    options.getMaxInstructions(),
                    /* frameMillis= */ 20,
                    options.getScreenScale(),
                    options.getAutoCloseMs(),
                    "TestRuntime – " + cFile);
        } else {
            result = runtime.runUntilStop(options.getMaxInstructions());
        }

        // Verify stop reason
        dk.camelot64.kickc.runtime.InProcess6502Runtime.StopReason stopReason = result.stopReason();
        if (stopReason == dk.camelot64.kickc.runtime.InProcess6502Runtime.StopReason.UNSUPPORTED_OPCODE) {
            org.junit.jupiter.api.Assertions.fail(
                    "Unsupported opcode at PC=$" + Integer.toHexString(result.programCounter())
                    + " for " + cFile + ": " + result.detail());
        }
        if (stopReason != dk.camelot64.kickc.runtime.InProcess6502Runtime.StopReason.BRK
         && stopReason != dk.camelot64.kickc.runtime.InProcess6502Runtime.StopReason.TIMEOUT) {
            org.junit.jupiter.api.Assertions.fail(
                    "Emulator did not stop as expected for " + cFile + ": " + stopReason);
        }

        // Capture screen content as text (25 rows of 40 chars)
        String[] screenRows = dk.camelot64.kickc.runtime.C64MemoryMap.screenRows(runtime.getMemory());
        String runtimeLog = String.join("\n", screenRows);

        // Write runtime log to bin dir BEFORE comparison
        java.io.File runtimeLogFile = getBinFile(baseFileName, ".runtime.log");
        try (java.io.FileWriter w = new java.io.FileWriter(runtimeLogFile)) {
            w.write(runtimeLog);
        }
        System.out.println("Writing     " + runtimeLogFile.getAbsolutePath() + " - (runtime log)");

        // Write screen PNG to bin dir BEFORE comparison
        java.io.File runtimePngFile = getBinFile(baseFileName, ".runtime.png");
        dk.camelot64.kickc.runtime.C64ScreenViewer.saveScreenPng(
                runtime.getMemory(), runtimePngFile.toPath());
        System.out.println("Writing     " + runtimePngFile.getAbsolutePath() + " - (runtime screen png)");

        // ── Build & write memory-state dump ──────────────────────────────────
        String runtimeState = buildRuntimeState(result, runtime.getMemory(), options.getExtraRegions());
        java.io.File runtimeStateFile = getBinFile(baseFileName, ".runtime.state");
        try (java.io.FileWriter w = new java.io.FileWriter(runtimeStateFile)) {
            w.write(runtimeState);
        }
        System.out.println("Writing     " + runtimeStateFile.getAbsolutePath() + " - (runtime state)");

        // Compare log against reference in src/test/ref/
        java.io.File refLogFile = new java.io.File(REF_PATH + baseFileName + ".runtime.log");
        if (refLogFile.exists()) {
            String refLog = new String(java.nio.file.Files.readAllBytes(refLogFile.toPath()));
            if (!runtimeLog.equals(refLog))
                org.junit.jupiter.api.Assertions.fail(
                        "Runtime screen content does not match reference for " + cFile);
        } else {
            System.out.println("No reference log for " + baseFileName + " - skipping log comparison");
        }

        // Compare PNG against reference in src/test/ref/
        java.io.File refPngFile = new java.io.File(REF_PATH + baseFileName + ".runtime.png");
        if (!runtimePngFile.exists())
            org.junit.jupiter.api.Assertions.fail("Generated PNG does not exist for " + cFile);
        if (refPngFile.exists()) {
            byte[] pngBytes    = java.nio.file.Files.readAllBytes(runtimePngFile.toPath());
            byte[] refPngBytes = java.nio.file.Files.readAllBytes(refPngFile.toPath());
            if (!java.util.Arrays.equals(pngBytes, refPngBytes))
                org.junit.jupiter.api.Assertions.fail(
                        "PNG screen output does not match reference for " + cFile);
        } else {
            System.out.println("No reference PNG for " + baseFileName + " - skipping PNG comparison");
        }

        // Compare state (ZP / stack / exec stats) against reference in src/test/ref/
        java.io.File refStateFile = new java.io.File(REF_PATH + baseFileName + ".runtime.state");
        if (refStateFile.exists()) {
            String refState = new String(java.nio.file.Files.readAllBytes(refStateFile.toPath()));
            if (!runtimeState.equals(refState))
                org.junit.jupiter.api.Assertions.fail(
                        "Runtime state (ZP/stack/exec) does not match reference for " + cFile);
        } else {
            System.out.println("No reference state for " + baseFileName + " - skipping state comparison");
        }
    }

    // ── State builder ─────────────────────────────────────────────────────────

    /**
     * Builds a human-readable, diffable snapshot of the runtime state after execution.
     * <p>Sections:
     * <ol>
     *   <li><b>EXECUTION</b> — instruction count, cycle count, stop reason, final PC/SP</li>
     *   <li><b>ZERO PAGE</b> — hex+ASCII dump of $0000–$00FF</li>
     *   <li><b>STACK</b>     — hex+ASCII dump of the live stack ($0100+SP+1 … $01FF)</li>
     *   <li><b>EXTRA</b>     — one section per entry in {@code extraRegions}, in list order</li>
     * </ol>
     */
    private static String buildRuntimeState(
            dk.camelot64.kickc.runtime.InProcess6502Runtime.ExecutionResult result,
            byte[] memory,
            ArrayList<MemoryRegion> extraRegions) {
        StringBuilder sb = new StringBuilder();

        // ── Execution stats ────────────────────────────────────────────────
        sb.append("=== EXECUTION ===\n");
        sb.append(String.format("instructions : %d%n", result.executedInstructions()));
        sb.append(String.format("cycles       : %d%n", result.cycles()));
        sb.append(String.format("stop         : %s%n", result.stopReason()));
        sb.append(String.format("pc           : $%04X%n", result.programCounter()));
        sb.append(String.format("sp           : $%02X (%s)%n",
                result.stackPointer(),
                result.stackPointer() == 0xff ? "stack clean" : "stack not empty!"));
        if (result.detail() != null)
            sb.append(String.format("detail       : %s%n", result.detail()));

        // ── Default regions: zero page + live stack ────────────────────────
        int zpStart    = dk.camelot64.kickc.runtime.C64MemoryMap.ZERO_PAGE_START;
        int zpEnd      = dk.camelot64.kickc.runtime.C64MemoryMap.ZERO_PAGE_END;
        int stackStart = dk.camelot64.kickc.runtime.C64MemoryMap.STACK_START;
        int stackEnd   = dk.camelot64.kickc.runtime.C64MemoryMap.STACK_END;
        int liveStack  = (result.stackPointer() + 1) & 0xff;

        sb.append(String.format("%n=== Zero Page ($%04X-$%04X) ===%n", zpStart, zpEnd));
        sb.append(dk.camelot64.kickc.runtime.C64MemoryMap.hexDump(memory, zpStart, zpEnd));

        String stackTitle = String.format("Stack (sp=$%02X)", result.stackPointer());
        int liveStart = stackStart + liveStack;
        sb.append(String.format("%n=== %s ($%04X-$%04X) ===%n", stackTitle, liveStart, stackEnd));
        if (liveStart > stackEnd) {
            sb.append("(empty)\n");
        } else {
            sb.append(dk.camelot64.kickc.runtime.C64MemoryMap.hexDump(memory, liveStart, stackEnd));
        }

        // ── Extra caller-specified regions ─────────────────────────────────
        for (MemoryRegion region : extraRegions) {
            sb.append(String.format("%n=== %s ($%04X-$%04X) ===%n",
                    region.effectiveLabel(), region.start(), region.end()));
            sb.append(dk.camelot64.kickc.runtime.C64MemoryMap.hexDump(memory, region.start(), region.end()));
        }

        return sb.toString();
    }

    // ── Boot screen helpers ───────────────────────────────────────────────────

    /**
     * Clears screen RAM to spaces then writes two boot lines:
     *   Line 0: "KICKC COMPILER RUNTIME TEST PLATFORM"
     *   Line 1: "<N> BYTES FREE"
     */
    private static void writeBootScreen(byte[] memory, byte[] prg) {
        int screenSize = dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_WIDTH
                       * dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_HEIGHT;
        for (int i = 0; i < screenSize; i++)
            memory[(dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_RAM_START + i) & 0xffff] = 0x20;
        writeScreenText(memory, 0, "KICKC COMPILER RUNTIME TEST PLATFORM");
        int freeBytes = 0xA000 - (0x0801 + (prg.length - 2));
        writeScreenText(memory, 1, freeBytes + " BYTES FREE");
    }

    /** Writes ASCII text to a screen RAM row as C64 screen codes. */
    private static void writeScreenText(byte[] memory, int row, String text) {
        int addr = dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_RAM_START
                 + row * dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_WIDTH;
        int cols = Math.min(text.length(), dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_WIDTH);
        for (int i = 0; i < cols; i++)
            memory[(addr + i) & 0xffff] = (byte) toC64ScreenCode(text.charAt(i));
    }

    /** A-Z → 1-26, a-z → same, digits/space/punctuation same as ASCII. */
    private static int toC64ScreenCode(char c) {
        if (c >= 'A' && c <= 'Z') return c - 64;
        if (c >= 'a' && c <= 'z') return c - 96;
        return c & 0xff;
    }
}
