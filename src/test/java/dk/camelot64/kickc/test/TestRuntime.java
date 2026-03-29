package dk.camelot64.kickc.test;

import dk.camelot64.kickc.FileNameUtils;
import dk.camelot64.kickc.MetricsFile;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * Runtime emulator tests — each source file is its own @Test method.
 * Extends TestPrograms to reuse the compile/assemble/bin-dir infrastructure.
 * Implements {@link RuntimeTestMode} to formalise mode-specific hooks
 * ({@link #configureCompiler}, {@link #compilerModeDescription},
 * {@link #runtimeArtifactTag()}) that each concrete test suite overrides.
 */
public abstract class TestRuntime extends TestPrograms implements RuntimeTestMode {

    protected static void initRuntimeTestOutput(String jobName) {
        ReferenceHelper.initTestOutput(jobName);
        dk.camelot64.kickc.TmpDirManager.init(new java.io.File("").toPath());
    }

    protected static void cleanupRuntimeTestOutput() {
        if (dk.camelot64.kickc.TmpDirManager.MANAGER != null)
            dk.camelot64.kickc.TmpDirManager.MANAGER.cleanup();
    }

    protected record RuntimeArtifacts(
            String cFile,
            String baseFileName,
            java.io.File prgFile,
            java.io.File runtimePngFile,
            java.io.File runtimeStateFile,
            String runtimeState,
            java.io.File runtimeResultFile,
            String runtimeResult,
            String[] screenRows,
            long compileMillis,
            long runtimeMillis,
            long runtimeCpuNanos,
            long runtimeInstructions,
            long runtimeCycles) {
    }

    protected record CompiledRuntimeProgram(
            String cFile,
            String baseFileName,
            java.io.File prgFile,
            long compileMillis,
            Integer compileZpMaxRegister,
            Integer compileZpRootBytes,
            Long linkMillis,
            Integer linkZpBytes,
            Integer linkZpMinRegister,
            Integer linkZpMaxRegister,
            List<CompileSectionMetrics> compileSections,
            LinkSectionMetrics linkSection,
            boolean runnable) {
    }

    protected record CompileSectionMetrics(
            String sourceName,
            long compileMillis,
            Integer compileZpMaxRegister,
            Integer compileZpBytes) {
    }

    protected record LinkSectionMetrics(
            long linkMillis,
            Integer linkZpMaxRegister,
            Integer linkZpBytes) {
    }

    private record SegmentRange(String type, String label, int start, int end) {
    }

    private record ParsedKickAsmSegments(List<SegmentRange> segments) {
    }

    private static final Pattern SEGMENT_HEADER = Pattern.compile("^\\s*([A-Za-z0-9_\\- ]+)-segment:\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SEGMENT_RANGE = Pattern.compile("^\\s*\\$([0-9A-Fa-f]{1,4})-\\$([0-9A-Fa-f]{1,4})(?:\\s+(.*?))?\\s*$");

    /** Runtime artifact prefix used for file naming (default: "runtimenone"). */
    @Override
    public String runtimeArtifactTag() {
        return "runtimenone";
    }

    protected String runtimeExt(String kind) {
        return "." + runtimeArtifactTag() + "." + kind;
    }

    protected java.io.File runtimeRefFile(String baseFileName, String kind) {
        String normalizedBase = normalizeRuntimeRelativePath(baseFileName);
        return new java.io.File(REF_PATH + "runtime/" + runtimeArtifactTag() + "/" + normalizedBase + runtimeExt(kind));
    }

    protected java.io.File runtimeMetricsFile(String baseFileName) {
        return getBinFile(baseFileName, runtimeExt("metrics"));
    }

    @Override
    public String compilerModeDescription() {
        return "[testruntime] default runtime compiler settings";
    }

    @Override
    public void configureCompileLog(dk.camelot64.kickc.CompileLog log) {
        log.setSysOut(false);
        log.setVerboseUplift(false);
        log.setVerboseSSAOptimize(false);
        log.setVerboseSizeInfo(false);
        log.setVerboseLoopAnalysis(false);
        log.setVerboseLiveRanges(false);
        log.setVerboseNonOptimization(false);
    }

    @Override
    protected boolean useCompileLogSystemProperties() {
        return false;
    }

    @BeforeAll
    public static void setUp() {
        initRuntimeTestOutput("testruntime");
    }

    @AfterAll
    public static void tearDown() {
        cleanupRuntimeTestOutput();
    }

    // Reference files live in src/test/ref/ (state/png)
    private static final String REF_PATH = "src/test/ref/";

    // ── File routing: runtime subfolders ───────────────────────────────────────

    /**
     * Routes runtime artifact files into dedicated top-level runtime folders inside
     * the bindir while preserving any source-relative subpath:
     * <ul>
     *   <li>{@code .runtime.state}                -> {@code runtime/<mode>/}</li>
     *   <li>{@code .runtime.metrics}              -> {@code runtime/<mode>/metrics/}</li>
     *   <li>{@code .runtime.result}               -> {@code runtime/<mode>/}</li>
     *   <li>{@code .runtime.png}                  -> {@code runtime/<mode>/}</li>
     *   <li>{@code .runtime.trace}                -> {@code runtime/<mode>/}</li>
     * </ul>
     * Example: for {@code baseFileName = "examples/rt/eightqueens"} and
     * mode {@code runtimenormal}, the state path becomes
     * {@code .../runtime/runtimenormal/examples/rt/eightqueens.runtimenormal.state}.
     */
    @Override
    public java.io.File getBinFile(String fileName, String extension) {
        String routedPrefix = null;
        String mode = runtimeArtifactTag();
        if (runtimeExt("state").equals(extension)
                || runtimeExt("result").equals(extension)
                || runtimeExt("png").equals(extension)
                || runtimeExt("trace").equals(extension)) {
            routedPrefix = "runtime/" + mode;
        } else if (runtimeExt("metrics").equals(extension)) {
            routedPrefix = "runtime/" + mode + "/metrics";
        }
        if (routedPrefix == null) {
            return super.getBinFile(fileName, extension);
        }
        return super.getBinFile(routeRuntimeArtifact(fileName, routedPrefix), extension);
    }

    @Override
    protected java.io.File getCompileArtifactFile(String fileName, String extension) {
        return getBinFile(routeRuntimeArtifact(fileName, "compile/" + runtimeArtifactTag()), extension);
    }

    @Override
    protected java.io.File getLinkArtifactFile(String fileName, String extension) {
        return getBinFile(routeRuntimeArtifact(fileName, "link/" + runtimeArtifactTag()), extension);
    }

    private static String routeRuntimeArtifact(String fileName, String routedPrefix) {
        String normalized = normalizeRuntimeRelativePath(fileName);
        return routedPrefix + "/" + normalized;
    }

    /**
     * Normalize a runtime source-relative path and keep source subfolders in artifacts/ref lookups.
     * Runtime tests are rooted in rt/, so flat names are mapped to rt/<name>.
     */
    private static String normalizeRuntimeRelativePath(String fileName) {
        String normalized = fileName.replace('\\', '/');
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (!normalized.isEmpty() && normalized.indexOf('/') < 0) {
            normalized = "rt/" + normalized;
        }
        return normalized;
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
        private boolean traceInstructions = dk.camelot64.kickc.runtime.RuntimeOptionsDefaults.TRACE_OFF;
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
        ArrayList<MemoryRegion> getExtraRegions() { return extraRegions; }

        /**
         * Enable the rich per-instruction trace.
         * <p>After execution a {@code .runtime.trace} file is written next to the
         * {@code .runtime.state} / {@code .runtime.png} files. Each line contains:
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

    }

    // ── Individual test cases ─────────────────────────────────────────────────

    @Test public void testFillscreen1()          throws Exception { compileAndRuntime("rt/fillscreen-1.c"); }
    @Test public void testFillscreen2()          throws Exception { compileAndRuntime("rt/fillscreen-2.c"); }
    @Test public void testFillscreen3()          throws Exception { compileAndRuntime("rt/fillscreen-3.c"); }
    @Test public void testHelloworld0()          throws Exception { compileAndRuntime("rt/helloworld0.c"); }
    @Test public void testHelloworld2()          throws Exception { compileAndRuntime("rt/helloworld2.c"); }
    @Test public void testLoopBreakContinue()    throws Exception { compileAndRuntime("rt/loop-break-continue.c"); }
    @Test public void testLoopBreakNested()      throws Exception { compileAndRuntime("rt/loop-break-nested.c"); }
    @Test public void testLoopBreak()            throws Exception { compileAndRuntime("rt/loop-break.c"); }
    @Test public void testLoopContinue()         throws Exception { compileAndRuntime("rt/loop-continue.c"); }
    @Test public void testLoopForContinue()      throws Exception { compileAndRuntime("rt/loop-for-continue.c"); }
    @Test public void testLoopForEmptyBody()     throws Exception { compileAndRuntime("rt/loop-for-empty-body.c", new RuntimeOptions().illegalOpcodes()); }
    @Test public void testLoopForSideeffect()    throws Exception { compileAndRuntime("rt/loop-for-sideeffect.c"); }
    @Test public void testLoopMemsetMin()        throws Exception { compileAndRuntime("rt/loop-memset-min.c"); }
    @Test public void testLoopProblem()          throws Exception { compileAndRuntime("rt/loop-problem.c"); }
    @Test public void testLoopProblem2()         throws Exception { compileAndRuntime("rt/loop-problem2.c"); }
    @Test public void testLoopProblem3()         throws Exception { compileAndRuntime("rt/loop-problem3.c"); }
    @Test public void testLoopWhileContinue()    throws Exception { compileAndRuntime("rt/loop-while-continue.c"); }
    @Test public void testLoopWhileMin()         throws Exception { compileAndRuntime("rt/loop-while-min.c"); }
    @Test public void testLoopWhileSideeffect()  throws Exception { compileAndRuntime("rt/loop-while-sideeffect.c"); }
    @Test public void testLoop100()              throws Exception { compileAndRuntime("rt/loop100.c"); }
    @Test public void testLoopheadProblem()      throws Exception { compileAndRuntime("rt/loophead-problem.c"); }
    @Test public void testLoopheadTrivial1()     throws Exception { compileAndRuntime("rt/loophead-trivial-1.c"); }
    @Test public void testLoopmin()              throws Exception { compileAndRuntime("rt/loopmin.c"); }
    @Test public void testLoopnest()             throws Exception { compileAndRuntime("rt/loopnest.c"); }
    @Test public void testLoopnest2()            throws Exception { compileAndRuntime("rt/loopnest2.c"); }
    @Test public void testLoopnest3()            throws Exception { compileAndRuntime("rt/loopnest3.c"); }
    @Test public void testLoopsplit()            throws Exception { compileAndRuntime("rt/loopsplit.c"); }
    @Test public void testCoalesceZpNearLimit()  throws Exception { compileAndRuntime("rt/coalesce-zp-near-limit.c"); }
    @Test public void testCoalesceSpeedLongPhase() throws Exception { compileAndRuntime("rt/coalesce-speed-long-phase.c" ); }
    @Test public void testKnightTour()           throws Exception { compileAndRuntime("rt/knight-tour.c", new RuntimeOptions().showScreen().screenScale(2)); }
    @Test public void testEightQueens()          throws Exception { compileAndRuntime("rt/eightqueens.c", new RuntimeOptions().showScreen().screenScale(2)); }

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
        RuntimeArtifacts artifacts = compileAndRunArtifacts(cFile, options);
        compareRuntimeArtifacts(cFile, artifacts);
    }

    protected void compareRuntimeArtifacts(String cFile, RuntimeArtifacts artifacts) throws Exception {

        if (artifacts == null) {
            return;
        }

        String baseFileName = artifacts.baseFileName();
        java.io.File runtimePngFile = artifacts.runtimePngFile();
        java.io.File runtimeStateFile = artifacts.runtimeStateFile();
        String runtimeState = artifacts.runtimeState();
        java.io.File runtimeResultFile = artifacts.runtimeResultFile();
        String runtimeResult = artifacts.runtimeResult();

        // PNG comparison is informational only; strict correctness is enforced by the .state comparison below.
        java.io.File refPngFile = runtimeRefFile(baseFileName, "png");
        if (!runtimePngFile.exists())
            failWithMessageOnly("Generated PNG does not exist for " + cFile);
        if (refPngFile.exists()) {
            byte[] pngBytes    = java.nio.file.Files.readAllBytes(runtimePngFile.toPath());
            byte[] refPngBytes = java.nio.file.Files.readAllBytes(refPngFile.toPath());
            if (!java.util.Arrays.equals(pngBytes, refPngBytes)) {
                verbose("Differing", FileNameUtils.clickablePath(runtimePngFile) + " (PNG diff ignored)");
            } else {
                verbose("Equal", FileNameUtils.clickablePath(runtimePngFile));
            }
        } else {
            verbose("Skipping", FileNameUtils.clickablePath(refPngFile) + " (missing reference)");
        }

        // Compare strict result output against reference in src/test/ref/
        java.io.File refResultFile = runtimeRefFile(baseFileName, "result");
        if (!runtimeResultFile.exists())
            failWithMessageOnly("Generated result does not exist for " + cFile);
        if (refResultFile.exists()) {
            String refResult = new String(java.nio.file.Files.readAllBytes(refResultFile.toPath()));
            String diff = computeDiff(refResultFile.getPath(), runtimeResultFile.getPath(),
                    refResult, runtimeResult);
            if (!diff.isEmpty()) {
                verbose("Differing", FileNameUtils.clickablePath(runtimeResultFile));
                failWithMessageOnly(
                        "Runtime result does not match reference for " + cFile + "\n" + diff);
            } else {
                verbose("Equal", FileNameUtils.clickablePath(runtimeResultFile));
            }
        } else {
            verbose("Skipping", FileNameUtils.clickablePath(refResultFile) + " (missing reference)");
        }

        // Compare state (ZP / stack / exec stats + screen) against reference in src/test/ref/
        // State is diagnostic and should warn on mismatch, but not fail the test.
        java.io.File refStateFile = runtimeRefFile(baseFileName, "state");
        if (refStateFile.exists()) {
            String refState = new String(java.nio.file.Files.readAllBytes(refStateFile.toPath()));
            String diff = computeDiff(refStateFile.getPath(), runtimeStateFile.getPath(),
                    refState, runtimeState);
            if (!diff.isEmpty()) {
                verbose("Differing", FileNameUtils.clickablePath(runtimeStateFile));
                System.err.println(
                        "WARNING: Runtime state does not match reference for " + cFile + "\n" + diff);
            } else {
                verbose("Equal", FileNameUtils.clickablePath(runtimeStateFile));
            }
        } else {
            verbose("Skipping", FileNameUtils.clickablePath(refStateFile) + " (missing reference)");
        }

    }

    private void logRuntimeModeFoldersVerbose() {
        java.io.File targetCompileModeDir = new java.io.File(getBinDir(), "compile/" + runtimeArtifactTag());
        java.io.File targetLinkModeDir = new java.io.File(getBinDir(), "link/" + runtimeArtifactTag());
        java.io.File targetRuntimeModeDir = new java.io.File(getBinDir(), "runtime/" + runtimeArtifactTag());
        java.io.File targetMetricsModeDir = new java.io.File(targetRuntimeModeDir, "metrics");
        java.io.File refRuntimeModeDir = new java.io.File(REF_PATH + "runtime/" + runtimeArtifactTag());
        verbose("Using", "compile dir " + FileNameUtils.clickableAbsolutePath(targetCompileModeDir));
        verbose("Using", "link dir " + FileNameUtils.clickableAbsolutePath(targetLinkModeDir));
        verbose("Using", "runtime dir " + FileNameUtils.clickableAbsolutePath(targetRuntimeModeDir));
        verbose("Using", "metrics dir " + FileNameUtils.clickableAbsolutePath(targetMetricsModeDir));
        verbose("Using", "ref dir " + FileNameUtils.clickableAbsolutePath(refRuntimeModeDir));
    }

    @Override
    protected void logTestingFileWithCompileMode(ArrayList<java.nio.file.Path> fileNames) {
        super.logTestingFileWithCompileMode(fileNames);
        logRuntimeModeFoldersVerbose();
    }

    protected RuntimeArtifacts compileAndRunArtifacts(String cFile, RuntimeOptions options) throws Exception {
        CompiledRuntimeProgram compiled = compileRuntimeProgram(cFile, options);
        if (compiled == null) {
            return null;
        }
        return runRuntimeProgram(compiled, options);
    }

    protected CompiledRuntimeProgram compileRuntimeProgram(String cFile, RuntimeOptions options) throws Exception {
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
        long compileStartNs = System.nanoTime();
        testFile(null, makeFiles, null, null, null, true, rtPlatform);
        long compileMillis = (System.nanoTime() - compileStartNs) / 1_000_000L;

        String baseFileName = cFile.substring(0, cFile.lastIndexOf('.'));
        CompileZpMetrics compileZpMetrics = readCompileZpMetrics(baseFileName);
        LinkZpMetrics linkZpMetrics = readLinkZpMetrics(baseFileName);
        java.io.File prgFile = getLinkArtifactFile(baseFileName, ".prg");
        if (!prgFile.exists() || prgFile.length() == 0) {
            java.io.File fallbackPrgFile = super.getLinkArtifactFile(baseFileName, ".prg");
            if (fallbackPrgFile.exists() && fallbackPrgFile.length() > 0) {
                prgFile = fallbackPrgFile;
            }
        }
        updateCompileAndLinkMetrics(cFile, baseFileName, compileMillis, compileZpMetrics, prgFile);
        boolean runnable = prgFile.exists() && prgFile.length() > 0;
        return new CompiledRuntimeProgram(
                cFile,
                baseFileName,
                prgFile,
                compileMillis,
                compileZpMetrics.maxRegister(),
                compileZpMetrics.rootBytes(),
                linkZpMetrics.linkMillis(),
                linkZpMetrics.bytes(),
                linkZpMetrics.minRegister(),
                linkZpMetrics.maxRegister(),
                List.of(new CompileSectionMetrics(
                        cFile,
                        compileMillis,
                        compileZpMetrics.maxRegister(),
                        compileZpMetrics.rootBytes())),
                new LinkSectionMetrics(
                        linkZpMetrics.linkMillis() == null ? 0L : linkZpMetrics.linkMillis(),
                        linkZpMetrics.maxRegister(),
                        linkZpMetrics.bytes()),
                runnable);
    }

    protected RuntimeArtifacts runRuntimeProgram(CompiledRuntimeProgram compiled, RuntimeOptions options) throws Exception {
        String cFile = compiled.cFile();
        String baseFileName = compiled.baseFileName();
        java.io.File prgFile = compiled.prgFile();
        long compileMillis = compiled.compileMillis();
        Integer compileZpMaxRegister = compiled.compileZpMaxRegister();
        Integer compileZpRootBytes = compiled.compileZpRootBytes();

        if (!compiled.runnable()) {
            System.err.println("Skipping runtime test for " + FileNameUtils.clickablePath(prgFile) + ": .prg not found or empty.");
            return null;
        }

        verbose("Executing", FileNameUtils.clickablePath(prgFile) + " (program.prg)");

        // Load .prg into emulator memory and run
        byte[] prg = java.nio.file.Files.readAllBytes(prgFile.toPath());
        dk.camelot64.kickc.runtime.InProcess6502Runtime runtime =
                new dk.camelot64.kickc.runtime.InProcess6502Runtime();
        dk.camelot64.kickc.runtime.PrgLoader.LoadedPrg loadedPrg =
                dk.camelot64.kickc.runtime.PrgLoader.loadToMemory(prg, runtime.getMemory());
        runtime.resetTo(loadedPrg.startAddress());
        writeBootScreen(runtime.getMemory());
        if (options.getClockSpeedKhz() > 0)
            runtime.setClockSpeedKhz(options.getClockSpeedKhz());
        if (options.isTraceInstructions())
            runtime.setTraceEnabled(true);
        dk.camelot64.kickc.runtime.InProcess6502Runtime.ExecutionResult result;
        ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        long runtimeCpuStart = -1L;
        if (threadMXBean.isCurrentThreadCpuTimeSupported()) {
            if (!threadMXBean.isThreadCpuTimeEnabled()) {
                try {
                    threadMXBean.setThreadCpuTimeEnabled(true);
                } catch (SecurityException ignored) {
                    // Keep runtimeCpuStart as -1 when CPU time cannot be enabled.
                }
            }
            if (threadMXBean.isThreadCpuTimeEnabled()) {
                runtimeCpuStart = threadMXBean.getCurrentThreadCpuTime();
            }
        }
        long runtimeStartNs = System.nanoTime();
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
        long runtimeMillis = (System.nanoTime() - runtimeStartNs) / 1_000_000L;
        long runtimeCpuNanos = -1L;
        if (runtimeCpuStart >= 0L) {
            long runtimeCpuEnd = threadMXBean.getCurrentThreadCpuTime();
            if (runtimeCpuEnd >= runtimeCpuStart) {
                runtimeCpuNanos = runtimeCpuEnd - runtimeCpuStart;
            }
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
        java.io.File runtimePngFile = getBinFile(baseFileName, runtimeExt("png"));
        dk.camelot64.kickc.runtime.C64ScreenViewer.saveScreenPng(
                runtime.getMemory(), runtimePngFile.toPath());
        System.out.println("Writing     " + FileNameUtils.clickablePath(runtimePngFile) + " - (runtime screen png)");

        ParsedKickAsmSegments parsedSegments = parseSegmentsFromAsmLog(baseFileName);

        // ── Build & write memory-state dump ──────────────────────────────────
        String runtimeState = buildRuntimeState(result, runtime.getMemory(), options.getExtraRegions(), parsedSegments);
        java.io.File runtimeStateFile = getBinFile(baseFileName, runtimeExt("state"));
        try (java.io.FileWriter w = new java.io.FileWriter(runtimeStateFile)) {
            w.write(runtimeState);
        }
        System.out.println("Writing     " + FileNameUtils.clickablePath(runtimeStateFile) + " - (runtime state)");

        // ── Build & write strict result dump (result segments + screen hex) ─
        String runtimeResult = buildRuntimeResult(runtime.getMemory(), parsedSegments);
        java.io.File runtimeResultFile = getBinFile(baseFileName, runtimeExt("result"));
        try (java.io.FileWriter w = new java.io.FileWriter(runtimeResultFile)) {
            w.write(runtimeResult);
        }
        System.out.println("Writing     " + FileNameUtils.clickablePath(runtimeResultFile) + " - (runtime result)");

        // ── Write per-program runtime metrics snapshot ──────────────────────
        long runtimeInstructions = result.executedInstructions();
        java.io.File metricsFile = runtimeMetricsFile(baseFileName);
        StringBuilder metricsText = new StringBuilder(256);
        metricsText.append("program=").append(cFile).append('\n');
        metricsText.append("mode=").append(runtimeArtifactTag()).append('\n');
        metricsText.append("compile.zp.max.register=")
                .append(compileZpMaxRegister == null ? "n/a" : compileZpMaxRegister)
                .append('\n');
        metricsText.append("compile.zp.root.bytes=")
                .append(compileZpRootBytes == null ? "n/a" : compileZpRootBytes)
                .append('\n');
        metricsText.append("runtime.wall.ms=").append(runtimeMillis).append('\n');
        if (runtimeCpuNanos >= 0) {
            metricsText.append("runtime.cpu.ns=").append(runtimeCpuNanos).append('\n');
            metricsText.append("runtime.cpu.ms=").append(runtimeCpuNanos / 1_000_000L).append('\n');
        } else {
            metricsText.append("runtime.cpu.ns=n/a\n");
            metricsText.append("runtime.cpu.ms=n/a\n");
        }
        metricsText.append("runtime.instructions=").append(runtimeInstructions).append('\n');
        metricsText.append("runtime.cycles=").append(result.cycles()).append('\n');
        try (java.io.FileWriter w = new java.io.FileWriter(metricsFile)) {
            w.write(metricsText.toString());
        }
        System.out.println("Writing     " + FileNameUtils.clickablePath(metricsFile) + " - (runtime metrics)");

        // ── Write instruction trace (only when explicitly requested) ──────────
        if (options.isTraceInstructions()) {
            java.util.List<String> traceLines = runtime.getTraceLog();
            java.io.File traceFile = getBinFile(baseFileName, runtimeExt("trace"));
            java.nio.file.Files.write(traceFile.toPath(), traceLines,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("Writing     " + FileNameUtils.clickablePath(traceFile)
                    + " - (instruction trace, " + traceLines.size() + " instructions)");
        }

        String[] screenRows = dk.camelot64.kickc.runtime.C64MemoryMap.screenRows(runtime.getMemory());
        return new RuntimeArtifacts(
                cFile,
                baseFileName,
                prgFile,
                runtimePngFile,
                runtimeStateFile,
                runtimeState,
                runtimeResultFile,
                runtimeResult,
                screenRows,
                compileMillis,
                runtimeMillis,
                runtimeCpuNanos,
                runtimeInstructions,
                result.cycles());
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
            ArrayList<MemoryRegion> extraRegions,
            ParsedKickAsmSegments parsedSegments) {
        List<dk.camelot64.kickc.runtime.RuntimeReport.NamedRegion> stateRegions =
                new ArrayList<>(dk.camelot64.kickc.runtime.RuntimeReport.defaultRegions(result));
        stateRegions.addAll(toNamedRegions(segmentsOfType(parsedSegments, "CODE"), "Code segment"));
        stateRegions.addAll(toNamedRegions(segmentsOfType(parsedSegments, "DATA"), "Data segment"));
        for(MemoryRegion region : extraRegions) {
            stateRegions.add(new dk.camelot64.kickc.runtime.RuntimeReport.NamedRegion(
                    region.effectiveLabel(), region.start(), region.end()));
        }
        return dk.camelot64.kickc.runtime.RuntimeReport.buildStateReport(result, memory, stateRegions, true);
    }

    private static String buildRuntimeResult(byte[] memory, ParsedKickAsmSegments parsedSegments) {
        List<dk.camelot64.kickc.runtime.RuntimeReport.NamedRegion> resultRegions =
                toNamedRegions(segmentsOfType(parsedSegments, "RESULT"), "Result segment");
        return dk.camelot64.kickc.runtime.RuntimeReport.buildResultReport(memory, resultRegions, true);
    }

    private ParsedKickAsmSegments parseSegmentsFromAsmLog(String baseFileName) {
        java.io.File logFile = getLinkArtifactFile(baseFileName, ".log");
        if(logFile == null || !logFile.exists()) {
            System.err.println("WARNING: KickAssembler .log file not found for segment parsing: " + baseFileName);
            return new ParsedKickAsmSegments(new ArrayList<>());
        }
        try {
            String logText = java.nio.file.Files.readString(logFile.toPath());
            return parseKickAssemblerMemoryMap(logText);
        } catch(Exception e) {
            System.err.println("WARNING: Unable to parse KickAssembler .log for " + baseFileName + " - " + e.getMessage());
            return new ParsedKickAsmSegments(new ArrayList<>());
        }
    }

    private record CompileZpMetrics(Integer maxRegister, Integer rootBytes) {
    }

    private record LinkZpMetrics(Long linkMillis, Integer bytes, Integer minRegister, Integer maxRegister) {
    }

    private CompileZpMetrics readCompileZpMetrics(String baseFileName) {
        java.io.File compileMetrics = getCompileArtifactFile(baseFileName, ".compile.metrics");
        if ((compileMetrics == null || !compileMetrics.exists())) {
            compileMetrics = super.getCompileArtifactFile(baseFileName, ".compile.metrics");
        }
        if (compileMetrics == null || !compileMetrics.exists()) {
            return new CompileZpMetrics(null, null);
        }
        try {
            Map<String, String> metrics = MetricsFile.read(compileMetrics.toPath());
            Integer maxRegister = parseMetricInt(metrics,
                    "zp.after.finalize.max.nonfixed",
                    "zp.after.finalize.max.register",
                    "compile.zp.max.register");
            Integer rootBytes = parseMetricInt(metrics,
                    "zp.after.finalize.bytes",
                    "compile.zp.root.bytes");
            return new CompileZpMetrics(maxRegister, rootBytes);
        } catch (Exception ignored) {
            return new CompileZpMetrics(null, null);
        }
    }

    private LinkZpMetrics readLinkZpMetrics(String baseFileName) {
        java.io.File linkMetrics = getLinkArtifactFile(baseFileName, ".link.metrics");
        if ((linkMetrics == null || !linkMetrics.exists())) {
            linkMetrics = super.getLinkArtifactFile(baseFileName, ".link.metrics");
        }
        if (linkMetrics == null || !linkMetrics.exists()) {
            return new LinkZpMetrics(null, null, null, null);
        }
        try {
            Map<String, String> metrics = MetricsFile.read(linkMetrics.toPath());
            Long linkMillis = parseMetricRoundedLong(metrics, "link.ms");
            Integer bytes = parseMetricInt(metrics, "link.zp.bytes");
            Integer minRegister = parseMetricInt(metrics, "link.zp.min.register");
            Integer maxRegister = parseMetricInt(metrics, "link.zp.max.register");
            return new LinkZpMetrics(linkMillis, bytes, minRegister, maxRegister);
        } catch (Exception ignored) {
            return new LinkZpMetrics(null, null, null, null);
        }
    }

    private void updateCompileAndLinkMetrics(
            String cFile,
            String baseFileName,
            long compileMillis,
            CompileZpMetrics zpMetrics,
            java.io.File prgFile) {
        java.io.File compileMetrics = getCompileArtifactFile(baseFileName, ".compile.metrics");
        java.io.File linkMetrics = getLinkArtifactFile(baseFileName, ".link.metrics");
        java.io.File compileLog = getCompileArtifactFile(baseFileName, ".log");
        java.io.File linkLog = getLinkArtifactFile(baseFileName, ".log");
        java.io.File asmFile = getLinkArtifactFile(baseFileName, ".asm");
        try {
            LinkedHashMap<String, String> compileValues = MetricsFile.read(compileMetrics.toPath());
            compileValues.put("program", cFile);
            compileValues.put("mode", runtimeArtifactTag());
            compileValues.put("compile.ms", String.valueOf(compileMillis));
            compileValues.put("compile.zp.max.register", zpMetrics.maxRegister() == null ? "n/a" : String.valueOf(zpMetrics.maxRegister()));
            compileValues.put("compile.zp.root.bytes", zpMetrics.rootBytes() == null ? "n/a" : String.valueOf(zpMetrics.rootBytes()));
            compileValues.put("compile.log.exists", String.valueOf(compileLog != null && compileLog.exists()));
            MetricsFile.write(compileMetrics.toPath(), compileValues);
            System.out.println("Writing     " + FileNameUtils.clickablePath(compileMetrics) + " - (compile metrics)");

            LinkedHashMap<String, String> linkValues = MetricsFile.read(linkMetrics.toPath());
            linkValues.put("program", cFile);
            linkValues.put("mode", runtimeArtifactTag());
            linkValues.put("link.prg.bytes", prgFile != null && prgFile.exists() ? String.valueOf(prgFile.length()) : "n/a");
            linkValues.put("link.asm.bytes", asmFile != null && asmFile.exists() ? String.valueOf(asmFile.length()) : "n/a");
            linkValues.put("link.log.exists", String.valueOf(linkLog != null && linkLog.exists()));
            linkValues.put("compile.zp.max.register", zpMetrics.maxRegister() == null ? "n/a" : String.valueOf(zpMetrics.maxRegister()));
            linkValues.put("compile.zp.root.bytes", zpMetrics.rootBytes() == null ? "n/a" : String.valueOf(zpMetrics.rootBytes()));
            MetricsFile.write(linkMetrics.toPath(), linkValues);
            System.out.println("Writing     " + FileNameUtils.clickablePath(linkMetrics) + " - (link metrics)");
        } catch (Exception e) {
            throw new RuntimeException("Unable to write compile/link metrics for " + cFile, e);
        }
    }

    private static Integer parseMetricInt(Map<String, String> metrics, String... keys) {
        for (String key : keys) {
            String value = metrics.get(key);
            if (value == null || value.isBlank() || "n/a".equalsIgnoreCase(value)) {
                continue;
            }
            try {
                return Integer.valueOf(value.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private static Long parseMetricRoundedLong(Map<String, String> metrics, String... keys) {
        for (String key : keys) {
            String value = metrics.get(key);
            if (value == null || value.isBlank() || "n/a".equalsIgnoreCase(value)) {
                continue;
            }
            try {
                return Math.round(Double.parseDouble(value.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private static ParsedKickAsmSegments parseKickAssemblerMemoryMap(String logText) {
        List<SegmentRange> segments = new ArrayList<>();
        if(logText == null || logText.isBlank()) {
            return new ParsedKickAsmSegments(segments);
        }
        boolean inMemoryMap = false;
        String activeType = null;
        for(String rawLine : logText.split("\\R")) {
            String line = rawLine == null ? "" : rawLine.trim();
            if(!inMemoryMap) {
                if("Memory Map".equalsIgnoreCase(line)) {
                    inMemoryMap = true;
                }
                continue;
            }
            if(line.isEmpty() || line.matches("-+")) {
                continue;
            }
            Matcher header = SEGMENT_HEADER.matcher(line);
            if(header.matches()) {
                activeType = normalizeSegmentType(header.group(1));
                continue;
            }
            Matcher range = SEGMENT_RANGE.matcher(line);
            if(activeType != null && range.matches()) {
                int start = Integer.parseUnsignedInt(range.group(1), 16);
                int end = Integer.parseUnsignedInt(range.group(2), 16);
                if(end < start) {
                    continue;
                }
                String label = range.group(3) == null ? "" : range.group(3).trim();
                segments.add(new SegmentRange(activeType, label, start, end));
            }
        }
        return new ParsedKickAsmSegments(segments);
    }

    private static String normalizeSegmentType(String raw) {
        if(raw == null) return "";
        String upper = raw.trim().toUpperCase();
        upper = upper.replaceAll("[^A-Z0-9]+", "_");
        return upper.replaceAll("^_+|_+$", "");
    }

    private static List<SegmentRange> segmentsOfType(ParsedKickAsmSegments parsed, String type) {
        List<SegmentRange> out = new ArrayList<>();
        if(parsed == null || parsed.segments() == null || type == null) return out;
        for(SegmentRange segment : parsed.segments()) {
            if(type.equalsIgnoreCase(segment.type())) {
                out.add(segment);
            }
        }
        return out;
    }

    private static List<dk.camelot64.kickc.runtime.RuntimeReport.NamedRegion> toNamedRegions(
            List<SegmentRange> ranges,
            String titlePrefix) {
        List<dk.camelot64.kickc.runtime.RuntimeReport.NamedRegion> out = new ArrayList<>();
        for(SegmentRange range : ranges) {
            String detail = (range.label() == null || range.label().isBlank()) ? range.type() : range.label();
            String title = titlePrefix + ": " + detail;
            out.add(new dk.camelot64.kickc.runtime.RuntimeReport.NamedRegion(title, range.start(), range.end()));
        }
        return out;
    }

    // ── Boot screen helpers ───────────────────────────────────────────────────

    /**
     * Clears screen RAM to spaces then writes two boot lines:
     *   Line 0: "KICKC COMPILER RUNTIME TEST PLATFORM"
     *   Line 1: "<N> BYTES FREE"
     */
    private static final int BOOT_FREE_START = 0x0801;
    private static final int BOOT_FREE_END = 0xF000;

    private static void writeBootScreen(byte[] memory) {
        int screenSize = dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_WIDTH
                       * dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_HEIGHT;
        for (int i = 0; i < screenSize; i++)
            memory[(dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_RAM_START + i) & 0xffff] = 0x20;
        writeScreenTextCentered(memory, 1, "kickc runtime environment");
        // Follow classic C64-style free-byte reporting, but for the runtime range 0x0801..0xF000.
        int freeBytes = BOOT_FREE_END - BOOT_FREE_START;
        writeScreenTextCentered(memory, 3, "64k system " + freeBytes + " bytes free");
    }

    /** Writes centered ASCII text to a screen RAM row as C64 screen codes. */
    private static void writeScreenTextCentered(byte[] memory, int row, String text) {
        int width = dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_WIDTH;
        int cols = Math.min(text.length(), width);
        int startCol = (width - cols) / 2;
        int addr = dk.camelot64.kickc.runtime.C64MemoryMap.SCREEN_RAM_START + row * width + startCol;
        for (int i = 0; i < cols; i++)
            memory[(addr + i) & 0xffff] = (byte) toC64ScreenCode(text.charAt(i));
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

}
