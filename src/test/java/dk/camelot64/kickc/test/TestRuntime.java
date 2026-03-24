package dk.camelot64.kickc.test;

import dk.camelot64.kickc.FileNameUtils;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;

/**
 * Runtime emulator tests — each source file is its own @Test method.
 * Extends TestPrograms to reuse the compile/assemble/bin-dir infrastructure.
 */
public class TestRuntime extends TestPrograms {

    @BeforeAll
    public static void setUp() {
        ReferenceHelper.initTestOutput("testruntime");
        dk.camelot64.kickc.TmpDirManager.init(new java.io.File("").toPath());
    }

    @AfterAll
    public static void tearDown() {
        if (dk.camelot64.kickc.TmpDirManager.MANAGER != null)
            dk.camelot64.kickc.TmpDirManager.MANAGER.cleanup();
    }

    // Reference files live in src/test/ref/ (state/watch/png)
    private static final String REF_PATH = "src/test/ref/";

    // ── File routing: state/result subfolders ─────────────────────────────────

    /**
     * Routes runtime artifact files into dedicated subfolders inside the same
     * directory that would normally contain the file:
     * <ul>
     *   <li>{@code .runtime.state}  → {@code state/}</li>
     *   <li>{@code .runtime.result} → {@code result/}</li>
     *   <li>{@code .asm}            → {@code asm/}</li>
     *   <li>{@code .prg}            → {@code asm/}</li>
     *   <li>{@code .vs}             → {@code asm/}</li>
     *   <li>{@code .log}            → {@code log/}</li>
     *   <li>{@code .runtime.png}    → {@code png/}</li>
     *   <li>{@code .runtime.meta}   → {@code meta/}</li>
     * </ul>
     * Example: for {@code baseFileName = "examples/rt/eightqueens"} the ASM path becomes
     * {@code …/bin/examples/rt/asm/eightqueens.asm}.
     */
    @Override
    public java.io.File getBinFile(String fileName, String extension) {
        String subDir = null;
        if (".runtime.state".equals(extension))  subDir = "state";
        else if (".runtime.result".equals(extension)) subDir = "result";
        else if (".asm".equals(extension))           subDir = "asm";
        else if (".prg".equals(extension))           subDir = "asm";
        else if (".vs".equals(extension))            subDir = "asm";
        else if (".log".equals(extension))           subDir = "log";
        else if (".runtime.png".equals(extension))   subDir = "png";
        else if (".runtime.meta".equals(extension))  subDir = "meta";
        if (subDir != null) {
            int lastSep = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
            String newName = (lastSep >= 0)
                    ? fileName.substring(0, lastSep + 1) + subDir + "/" + fileName.substring(lastSep + 1)
                    : subDir + "/" + fileName;
            return super.getBinFile(newName, extension);
        }
        return super.getBinFile(fileName, extension);
    }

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
        private boolean traceInstructions = dk.camelot64.kickc.runtime.RuntimeOptionsDefaults.TRACE_INSTRUCTIONS;
        private boolean runtimeMetaEnabled = true;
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
        boolean isTraceInstructions()             { return traceInstructions; }
        boolean isRuntimeMetaEnabled()            { return runtimeMetaEnabled; }
        ArrayList<MemoryRegion> getExtraRegions() { return extraRegions; }

        /**
         * Enable the rich per-instruction trace.
         * <p>After execution a {@code .runtime.trace} file is written next to the
         * {@code .runtime.state} / {@code .runtime.result} files.  Each line contains:
         * <ul>
         *   <li>PC, raw instruction bytes (opcode, op1, op2 as applicable)</li>
         *   <li>Decoded mnemonic + operand</li>
         *   <li>All registers <em>after</em> the instruction (A, X, Y, SP, P with
         *       named flags {@code NV-BDIZC}, updated PC, delta cycles)</li>
         *   <li>Every data-memory read:  {@code R:$addr=$value}</li>
         *   <li>Every data-memory write: {@code W:$addr=$before->$after}</li>
         * </ul>
         * Stack reads and writes (push/pop) are included in the memory-access list.
         */
        public RuntimeOptions traceInstructions() {
            this.traceInstructions = true;
            return this;
        }

        /**
         * Override how long (ms) the screen window stays open after execution ends.
         * {@code 0} = wait for user to close manually.
         */
        public RuntimeOptions autoCloseMs(int ms) {
            this.autoCloseMs = ms;
            return this;
        }

        /**
         * Enable/disable use of compiler-emitted .runtime.meta for default symbol typing
         * when no reference .runtime.result is present.
         */
        public RuntimeOptions runtimeMeta(boolean enabled) {
            this.runtimeMetaEnabled = enabled;
            return this;
        }

        /** Enable .runtime.meta usage (default). */
        public RuntimeOptions runtimeMeta() {
            this.runtimeMetaEnabled = true;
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
    @Test public void testCoalesceSpeedLongPhase() throws Exception {
        compileAndRuntime("coalesce-speed-long-phase.c", new RuntimeOptions()
                .maxInstructions(1500000)
                .addRegion(0x0400, 0x04ff, "Screen RAM"));
    }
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
        if (options.isTraceInstructions())
            runtime.setTraceEnabled(true);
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
            failWithMessageOnly(
                    "Unsupported opcode at PC=$" + Integer.toHexString(result.programCounter())
                    + " for " + cFile + ": " + result.detail());
        }
        if (stopReason != dk.camelot64.kickc.runtime.InProcess6502Runtime.StopReason.BRK
         && stopReason != dk.camelot64.kickc.runtime.InProcess6502Runtime.StopReason.TIMEOUT) {
            failWithMessageOnly(
                    "Emulator did not stop as expected for " + cFile + ": " + stopReason);
        }

        // Write screen PNG to bin dir BEFORE comparison
        java.io.File runtimePngFile = getBinFile(baseFileName, ".runtime.png");
        dk.camelot64.kickc.runtime.C64ScreenViewer.saveScreenPng(
                runtime.getMemory(), runtimePngFile.toPath());
        System.out.println("Writing     " + FileNameUtils.clickablePath(runtimePngFile) + " - (runtime screen png)");

        // ── Build & write memory-state dump ──────────────────────────────────
        String runtimeState = buildRuntimeState(result, runtime.getMemory(), options.getExtraRegions());
        java.io.File runtimeStateFile = getBinFile(baseFileName, ".runtime.state");
        try (java.io.FileWriter w = new java.io.FileWriter(runtimeStateFile)) {
            w.write(runtimeState);
        }
        System.out.println("Writing     " + FileNameUtils.clickablePath(runtimeStateFile) + " - (runtime state)");

        // ── Build & write symbol watch output (.runtime.result) ─────────────
        java.io.File refResultFile = new java.io.File(REF_PATH + baseFileName + ".runtime.result");
        java.io.File runtimeOutFile = getBinFile(baseFileName, ".runtime.result");
        java.io.File vsFile = getBinFile(baseFileName, ".vs");

        dk.camelot64.kickc.runtime.VsSymbolTable symbolTable =
                dk.camelot64.kickc.runtime.VsSymbolTable.parse(vsFile.toPath());

        List<dk.camelot64.kickc.runtime.RuntimeWatchFile.Entry> outputEntries;
        if (refResultFile.exists()) {
            List<dk.camelot64.kickc.runtime.RuntimeWatchFile.Entry> watched =
                    dk.camelot64.kickc.runtime.RuntimeWatchFile.parseWatchFile(refResultFile.toPath());
            outputEntries = new ArrayList<>(watched.size());
            for (dk.camelot64.kickc.runtime.RuntimeWatchFile.Entry entry : watched) {
                outputEntries.add(entry.withAddress(symbolTable.address(entry.name())));
            }
        } else {
            java.util.Map<String, dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType> inferredTypes =
                    new java.util.LinkedHashMap<>();

            if (options.isRuntimeMetaEnabled()) {
                java.io.File runtimeMetaFile = getBinFile(baseFileName, ".runtime.meta");
                if (runtimeMetaFile.exists()) {
                    for (dk.camelot64.kickc.runtime.RuntimeMetaFile.Entry entry
                            : dk.camelot64.kickc.runtime.RuntimeMetaFile.read(runtimeMetaFile.toPath())) {
                        inferredTypes.put(entry.name(), entry.watchType());
                    }
                }
            }

            if (inferredTypes.isEmpty()) {
                inferredTypes.putAll(inferWatchTypesFromC(cFile));
            }

            outputEntries = new ArrayList<>();
            if (!inferredTypes.isEmpty()) {
                for (java.util.Map.Entry<String, dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType> inferred
                        : inferredTypes.entrySet()) {
                    int address = symbolTable.address(inferred.getKey());
                    if (address < 0) {
                        continue;
                    }
                    outputEntries.add(new dk.camelot64.kickc.runtime.RuntimeWatchFile.Entry(
                            inferred.getKey(),
                            inferred.getValue(),
                            address));
                }
            } else {
                for (java.util.Map.Entry<String, Integer> sym : symbolTable.dataCandidates()) {
                    outputEntries.add(new dk.camelot64.kickc.runtime.RuntimeWatchFile.Entry(
                            sym.getKey(),
                            dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.UCHAR,
                            sym.getValue()));
                }
            }
        }

        List<dk.camelot64.kickc.runtime.RuntimeWatchFile.Entry> resolvedEntries =
                dk.camelot64.kickc.runtime.RuntimeWatchFile.resolveStructRegions(outputEntries, runtime.getMemory());
        String runtimeOutput = dk.camelot64.kickc.runtime.RuntimeWatchFile
                .buildOutput(resolvedEntries, runtime.getMemory());
        try (java.io.FileWriter w = new java.io.FileWriter(runtimeOutFile)) {
            w.write(runtimeOutput);
        }
        System.out.println("Writing     " + FileNameUtils.clickablePath(runtimeOutFile) + " - (runtime result)");

        // ── Write instruction trace (only when explicitly requested) ──────────
        if (options.isTraceInstructions()) {
            java.util.List<String> traceLines = runtime.getTraceLog();
            java.io.File traceFile = getBinFile(baseFileName, ".runtime.trace");
            java.nio.file.Files.write(traceFile.toPath(), traceLines,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("Writing     " + FileNameUtils.clickablePath(traceFile)
                    + " - (instruction trace, " + traceLines.size() + " instructions)");
        }

        // Compare PNG against reference in src/test/ref/
        java.io.File refPngFile = new java.io.File(REF_PATH + baseFileName + ".runtime.png");
        if (!runtimePngFile.exists())
            failWithMessageOnly("Generated PNG does not exist for " + cFile);
        if (refPngFile.exists()) {
            byte[] pngBytes    = java.nio.file.Files.readAllBytes(runtimePngFile.toPath());
            byte[] refPngBytes = java.nio.file.Files.readAllBytes(refPngFile.toPath());
            if (!java.util.Arrays.equals(pngBytes, refPngBytes))
                failWithMessageOnly(
                        "PNG screen output does not match reference for " + cFile
                        + "\n  ref: " + refPngFile.getAbsolutePath()
                        + "\n  act: " + runtimePngFile.getAbsolutePath());
        } else {
            System.out.println("No reference PNG for " + baseFileName + " - skipping PNG comparison");
        }

        // Compare state (ZP / stack / exec stats + screen) against reference in src/test/ref/
        java.io.File refStateFile = new java.io.File(REF_PATH + baseFileName + ".runtime.state");
        System.out.println(String.format("%-12s%s", "Comparing", FileNameUtils.clickablePath(runtimeStateFile)));
        if (refStateFile.exists()) {
            String refState = new String(java.nio.file.Files.readAllBytes(refStateFile.toPath()));
            String diff = computeDiff(refStateFile.getPath(), runtimeStateFile.getPath(),
                    refState, runtimeState);
            if (!diff.isEmpty()) {
                System.out.println(String.format("%-12s%s", "Different", FileNameUtils.clickablePath(runtimeStateFile)));
                failWithMessageOnly(
                        "Runtime state does not match reference for " + cFile + "\n" + diff);
            } else {
                System.out.println(String.format("%-12s%s", "Equal", FileNameUtils.clickablePath(runtimeStateFile)));
            }
        } else {
            System.out.println("No reference state for " + baseFileName + " - skipping state comparison");
        }

        // Compare runtime.result against reference runtime.result (if present in ref/)
        if (refResultFile.exists()) {
            if (!runtimeOutFile.exists()) {
                System.out.println("WARNING: " + refResultFile.getPath()
                        + " found but " + runtimeOutFile.getPath()
                        + " was not generated — skipping watch comparison");
            } else {
                String refWatch  = new String(java.nio.file.Files.readAllBytes(refResultFile.toPath()));
                String actOutput = new String(java.nio.file.Files.readAllBytes(runtimeOutFile.toPath()));
                String diff = compareWatchLines(refResultFile.getPath(), runtimeOutFile.getPath(),
                        refWatch, actOutput);
                if (!diff.isEmpty()) {
                    System.out.println("DIFF runtime.result vs ref runtime.result for " + cFile + ":\n" + diff);
                    failWithMessageOnly(
                            "Runtime result does not match result reference for " + cFile + "\n" + diff);
                }
            }
        } else {
            System.out.println("No runtime.result reference for " + baseFileName + " - skipping result comparison");
        }
    }

    /**
     * Fail a test with a concise message only.
     * <p>Clears stack trace elements to keep runtime diff output readable in test logs.
     */
    private static void failWithMessageOnly(String message) {
        AssertionError error = new AssertionError(message);
        error.setStackTrace(new StackTraceElement[0]);
        throw error;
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
     *   <li><b>SCREEN</b>    — decoded 25x40 screen text</li>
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

        // ── Screen section (replaces legacy .runtime.log) ─────────────────
        sb.append(String.format("%n=== Screen ($%04X-$%04X) ===%n",
                dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_RAM_START,
                dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_RAM_END));
        String[] rows = dk.camelot64.kickc.runtime.C64MemoryMap.screenRows(memory);
        for (int i = 0; i < rows.length; i++) {
            sb.append(String.format("%2d: %s%n", i, rows[i]));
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

    // ── C declaration type inference for default runtime.result ─────────────

    /**
     * Infer watch types from top-level C declarations in src/test/kc/<cFile>.
     * This is used only when no reference .runtime.result exists.
     */
    private static java.util.Map<String, dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType>
    inferWatchTypesFromC(String cFile) {
        java.util.LinkedHashMap<String, dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType> types =
                new java.util.LinkedHashMap<>();
        java.nio.file.Path source = java.nio.file.Paths.get("src/test/kc").resolve(cFile).normalize();
        if (!java.nio.file.Files.exists(source)) {
            return types;
        }
        try {
            String src = java.nio.file.Files.readString(source);
            // Strip block and line comments.
            src = src.replaceAll("(?s)/\\*.*?\\*/", " ");
            src = src.replaceAll("//.*", " ");

            java.util.List<String> topLevelStatements = splitTopLevelStatements(src);
            for (String stmt : topLevelStatements) {
                parseTopLevelDeclaration(stmt, types);
            }
        } catch (Exception ignored) {
            // If inference fails, caller falls back to byte defaults.
        }
        return types;
    }

    /** Split source into top-level statements (brace depth == 0) terminated by ';'. */
    private static java.util.List<String> splitTopLevelStatements(String src) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int depth = 0;
        boolean inStr = false;
        char prev = 0;
        for (int i = 0; i < src.length(); i++) {
            char ch = src.charAt(i);
            if (ch == '"' && prev != '\\') inStr = !inStr;
            if (!inStr) {
                if (ch == '{') depth++;
                else if (ch == '}') depth = Math.max(0, depth - 1);
            }
            if (depth == 0) cur.append(ch);
            if (depth == 0 && ch == ';') {
                out.add(cur.toString());
                cur.setLength(0);
            }
            prev = ch;
        }
        return out;
    }

    /** Parse one top-level declaration statement and append inferred symbol types. */
    private static void parseTopLevelDeclaration(
            String stmt,
            java.util.Map<String, dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType> out) {
        String s = stmt.trim();
        if (s.isEmpty()) return;
        // Ignore function prototypes/declarations (but allow casts in initializers).
        if (s.contains("(") && s.contains(")") && !s.contains("=")) return;

        // String literal byte array: byte msg[] = "...";
        java.util.regex.Matcher mString = java.util.regex.Pattern
                .compile("(?i)^\\s*byte\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\[\\s*(\\d+)?\\s*\\]\\s*=\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*;\\s*$")
                .matcher(s);
        if (mString.matches()) {
            String name = mString.group(1);
            int initLen = decodeCStringLength(mString.group(3)) + 1;
            String explicit = mString.group(2);
            int maxLen = explicit != null && !explicit.isBlank()
                    ? Integer.parseInt(explicit.trim())
                    : initLen;
            maxLen = Math.max(1, Math.min(255, maxLen));
            out.put(name, new dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.StringType(maxLen));
            return;
        }

        // Pointer declaration: <type>* name ...;  -> ptr
        java.util.regex.Matcher mPtr = java.util.regex.Pattern
                .compile("^\\s*[A-Za-z_][A-Za-z0-9_\\s]*\\*\\s*([A-Za-z_][A-Za-z0-9_]*)\\b.*;\\s*$")
                .matcher(s);
        if (mPtr.matches()) {
            out.put(mPtr.group(1), dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.PTR);
            return;
        }

        // Typed scalar declaration: <type> name ...;
        java.util.regex.Matcher mScalar = java.util.regex.Pattern
                .compile("^\\s*(?:const\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s+([A-Za-z_][A-Za-z0-9_]*)\\b.*;\\s*$")
                .matcher(s);
        if (mScalar.matches()) {
            String type = mScalar.group(1).toLowerCase(java.util.Locale.ROOT);
            String name = mScalar.group(2);
            dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType watchType = switch (type) {
                case "byte", "char", "uchar", "bool" -> dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.UCHAR;
                case "schar", "signed" -> new dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.Numeric(true, 1, "schar");
                case "word", "uint" -> new dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.Numeric(false, 2, "uint");
                case "int", "sint", "signedint" -> new dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.Numeric(true, 2, "sint");
                case "dword", "ulong" -> new dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.Numeric(false, 4, "ulong");
                case "long", "slong" -> new dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.Numeric(true, 4, "slong");
                default -> null;
            };
            if (watchType != null) {
                out.put(name, watchType);
                return;
            }
        }

        // Generic array declaration fallback: type name[N] ...; -> mem,N
        java.util.regex.Matcher mArray = java.util.regex.Pattern
                .compile("^\\s*[A-Za-z_][A-Za-z0-9_]*\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\[\\s*(\\d+)\\s*\\].*;\\s*$")
                .matcher(s);
        if (mArray.matches()) {
            int n = Math.max(1, Math.min(255, Integer.parseInt(mArray.group(2))));
            out.put(mArray.group(1), new dk.camelot64.kickc.runtime.RuntimeWatchFile.WatchType.MemType(n));
        }
    }

    /** Minimal C-string length decoder (handles escaped quotes/backslashes as one character). */
    private static int decodeCStringLength(String s) {
        int len = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' && i + 1 < s.length()) {
                i++;
            }
            len++;
        }
        return len;
    }

    // ── Diff helpers ──────────────────────────────────────────────────────────

    /**
     * Produces a unified-style diff of {@code ref} vs {@code act}.
     * Returns an empty string when both texts are identical.
     * Uses an LCS-based edit-script algorithm; suitable for files up to ~500 lines.
     * Three lines of context are emitted around each changed region.
     * No Java types or class names appear in the output.
     *
     * @param refLabel label for the reference text (e.g. file path)
     * @param actLabel label for the actual text
     * @param ref      reference text
     * @param act      actual text
     */
    static String computeDiff(String refLabel, String actLabel, String ref, String act) {
        String[] A = ref.split("\n", -1);
        String[] B = act.split("\n", -1);
        if (java.util.Arrays.equals(A, B)) return "";

        // Build LCS DP table (suffix-length variant)
        int n = A.length, m = B.length;
        int[][] dp = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--)
            for (int j = m - 1; j >= 0; j--)
                dp[i][j] = A[i].equals(B[j]) ? dp[i + 1][j + 1] + 1
                                              : Math.max(dp[i + 1][j], dp[i][j + 1]);

        // Trace the edit script.
        // Each element: [op, aIdx, bIdx]  op: 0=keep  1=delete(-)  2=insert(+)
        java.util.List<int[]> edits = new java.util.ArrayList<>(n + m);
        for (int i = 0, j = 0; i < n || j < m; ) {
            if      (i < n && j < m && A[i].equals(B[j]))         { edits.add(new int[]{0, i, j}); i++; j++; }
            else if (j < m && (i >= n || dp[i][j + 1] >= dp[i + 1][j])) { edits.add(new int[]{2, -1, j}); j++; }
            else                                                    { edits.add(new int[]{1, i, -1}); i++; }
        }

        boolean[] changed = new boolean[edits.size()];
        for (int k = 0; k < edits.size(); k++) changed[k] = edits.get(k)[0] != 0;

        final int CTX = 3;
        StringBuilder sb = new StringBuilder();
        sb.append("--- ").append(refLabel).append('\n');
        sb.append("+++ ").append(actLabel).append('\n');

        int k = 0;
        while (k < edits.size()) {
            if (!changed[k]) { k++; continue; }

            // Expand hunk with context
            int hs = Math.max(0, k - CTX);
            int he = k + 1;
            while (he < edits.size() && (changed[he] || he - k < CTX)) he++;
            he = Math.min(he + CTX, edits.size());

            // Compute @@ line counts
            int aFirst = -1, aCnt = 0, bFirst = -1, bCnt = 0;
            for (int p = hs; p < he; p++) {
                int[] e = edits.get(p);
                if (e[0] != 2) { if (aFirst < 0) aFirst = e[1]; aCnt++; }
                if (e[0] != 1) { if (bFirst < 0) bFirst = e[2]; bCnt++; }
            }
            sb.append(String.format("@@ -%d,%d +%d,%d @@%n",
                    aFirst + 1, aCnt, bFirst + 1, bCnt));

            for (int p = hs; p < he; p++) {
                int[] e = edits.get(p);
                sb.append((char)(e[0] == 0 ? ' ' : e[0] == 1 ? '-' : '+'))
                  .append(e[0] == 2 ? B[e[2]] : A[e[1]])
                  .append('\n');
            }
            k = he;
        }
        return sb.toString();
    }

    /**
     * Compares {@code refText} (reference runtime.result) against {@code actText} (generated runtime.result)
     * line by line according to the watch-file format:
     * <pre>
     *   ADDR: name (type) = HH... (decoded)
     * </pre>
     * <ul>
     *   <li>Lines that differ <em>only</em> in the {@code ADDR} field (before the first
     *       {@code :}) print a {@code WARNING} to stdout and are <b>not</b> treated as
     *       failures.</li>
     *   <li>All other differences (name, type, hex bytes, decoded value) are collected
     *       and returned as a unified-style diff string.  A non-empty return value means
     *       the test should fail.</li>
     * </ul>
     *
     * @param refLabel label for the reference file (e.g. file path)
     * @param actLabel label for the actual file
     * @param refText  contents of the reference runtime.result file
     * @param actText  contents of the generated runtime.result file
     * @return diff string (empty if files are functionally identical)
     */
    static String compareWatchLines(String refLabel, String actLabel,
                                    String refText, String actText) {
        String[] refLines = refText.split("\n", -1);
        String[] actLines = actText.split("\n", -1);

        StringBuilder failDiff = new StringBuilder();
        boolean anyDataDiff = false;

        int maxLines = Math.max(refLines.length, actLines.length);
        for (int i = 0; i < maxLines; i++) {
            String refLine = i < refLines.length ? refLines[i] : "";
            String actLine = i < actLines.length ? actLines[i] : "";
            if (refLine.equals(actLine)) continue;
            if (refLine.isBlank() && actLine.isBlank()) continue;

            String refNormalized = normalizeWatchTypeAliases(refLine);
            String actNormalized = normalizeWatchTypeAliases(actLine);
            if (refNormalized.equals(actNormalized)) continue;

            // Check whether only the address prefix (before first ':') differs
            int rc = refLine.indexOf(':');
            int ac = actLine.indexOf(':');
            if (rc > 0 && ac > 0
                    && normalizeWatchTypeAliases(refLine.substring(rc)).equals(normalizeWatchTypeAliases(actLine.substring(ac)))) {
                String refAddr = refLine.substring(0, rc).trim();
                String actAddr = actLine.substring(0, ac).trim();
                // Extract the symbol name from the rest (second token)
                String symName = actLine.substring(ac + 1).trim().split("\\s+")[0];
                System.out.println("WARNING: address changed for '" + symName
                        + "': ref=$" + refAddr + " act=$" + actAddr);
                continue;
            }

            // Data difference
            anyDataDiff = true;
            failDiff.append('-').append(refLine).append('\n');
            failDiff.append('+').append(actLine).append('\n');
        }

        if (!anyDataDiff) return "";
        return "--- " + refLabel + "\n"
             + "+++ " + actLabel + "\n"
             + failDiff;
    }

    private static String normalizeWatchTypeAliases(String line) {
        return line.replace("(byte)", "(uchar)")
                .replace("(char)", "(uchar)");
    }
}
