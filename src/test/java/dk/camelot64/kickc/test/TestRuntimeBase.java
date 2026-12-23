package dk.camelot64.kickc.test;

import dk.camelot64.kickc.FileNameUtils;
import dk.camelot64.kickc.MetricsFile;
import dk.camelot64.kickc.runtime.RuntimeTestResult;
import dk.camelot64.kickc.runtime.RuntimeMemoryMonitor;
import dk.camelot64.kickc.runtime.PrgLoader;
import dk.camelot64.kickc.runtime.RuntimeTestResult.Observation;
import java.nio.file.Files;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * Base class providing all runtime test infrastructure (compile, execute, compare, metrics)
 * without declaring any {@code @Test}, {@code @BeforeAll} or {@code @AfterAll} methods.
 *
 * <p>The three concrete subclass trees are:
 * <ul>
 *   <li>{@link TestRuntime} — single compile-mode tests (has {@code @Test} methods)</li>
 *   <li>{@link TestRuntimeAll} / {@link TestRuntimeAllTests} — four-mode batch tests (has {@code @Test} methods)</li>
 *   <li>{@link TestRuntimeAll} / {@link TestAotLinker} — AOT multi-source batch (no RT {@code @Test} methods)</li>
 * </ul>
 */
public abstract class TestRuntimeBase extends TestPrograms implements RuntimeTestMode {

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
            long runtimeCycles, RuntimeTestResult report) {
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
            java.util.Set<Integer> linkedZeroPage,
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
     */
    @Override
    public java.io.File getBinFile(String fileName, String extension) {
        String routedPrefix = null;
        String mode = runtimeArtifactTag();
        if (runtimeExt("json").equals(extension) || runtimeExt("state").equals(extension)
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

        private RuntimeExpectations expectations;
        private boolean saveScreen = true;

        RuntimeOptions skipScreenImage() {
            saveScreen = false;
            return this;
        }

        RuntimeOptions expect(RuntimeExpectations expectations) {
            this.expectations = java.util.Objects.requireNonNull(expectations);
            return this;
        }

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
         * {@code .runtime.state} / {@code .runtime.png} files.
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
    public void compileAndRuntime(String cFile, RuntimeOptions options) throws Exception {
        RuntimeArtifacts artifacts = compileAndRunArtifacts(cFile, options);
        compareRuntimeArtifacts(cFile, artifacts);
    }

    protected void compareRuntimeArtifacts(String cFile, RuntimeArtifacts artifacts) throws Exception {

        for (Observation observation : artifacts.report().observations()) {
            if (!observation.matches()) {
                String where = observation.address() == null ? "" : " at $%04X".formatted(observation.address());
                failWithMessageOnly(cFile + " [" + runtimeArtifactTag() + "] " + observation.name() + where
                        + " expected " + observation.expected() + ", got " + observation.actual());
            }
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
        testFile(null, makeFiles, Map.of("__KICKC__", "1"), null, null, true, rtPlatform);
        long compileMillis = (System.nanoTime() - compileStartNs) / 1_000_000L;

        String baseFileName = cFile.substring(0, cFile.lastIndexOf('.'));
        ZpUsageMetrics zp = getLastCompiledSourceZpMetrics(cFile);
        CompileZpMetrics compileZpMetrics = zp == null ? readCompileZpMetrics(baseFileName)
                : new CompileZpMetrics(zp.maxRegister(), zp.bytes());
        LinkZpMetrics linkZpMetrics = readLinkZpMetrics(baseFileName);
        java.io.File prgFile = getLinkArtifactFile(baseFileName, ".prg");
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
                getLastBuildResult().linker().getLinkedZpAddresses(),
                runnable);
    }

    private static RuntimeMemoryMonitor monitorProgram(PrgLoader.LoadedPrg prg, ParsedKickAsmSegments map,
                                                        java.util.Set<Integer> zeroPage, RuntimeExpectations fixture,
                                                        List<MemoryRegion> result) {
        RuntimeMemoryMonitor monitor = new RuntimeMemoryMonitor();
        // All other locations start read-only. Only the linked storage and this
        // fixture's outputs may be written. Protect code even if a fixture overlaps it.
        for (String type : List.of("ENTRY", "CODE", "DATA")) {
            List<SegmentRange> ranges = segmentsOfType(map, type);
            if (ranges.isEmpty() && !type.equals("DATA"))
                throw new AssertionError("Missing linked " + type + " range in the KickAssembler memory map");
            for (SegmentRange range : ranges) {
                if (range.start() < prg.startAddress() || range.end() > prg.endAddress())
                    throw new AssertionError("Segment outside PRG: " + range);
                int size = range.end() - range.start() + 1;
                if (type.equals("DATA")) monitor.allow(range.start(), size);
                else monitor.protectCode(range.start(), size);
            }
        }
        for (int address : zeroPage)
            monitor.allow(address, 1);
        monitor.allowFragmentScratch();
        fixture.configure(monitor, result);
        return monitor;
    }

    protected RuntimeArtifacts runRuntimeProgram(CompiledRuntimeProgram compiled, RuntimeOptions options) throws Exception {
        String cFile = compiled.cFile();
        String baseFileName = compiled.baseFileName();
        java.io.File prgFile = compiled.prgFile();
        long compileMillis = compiled.compileMillis();
        Integer compileZpMaxRegister = compiled.compileZpMaxRegister();
        Integer compileZpRootBytes = compiled.compileZpRootBytes();

        if (!compiled.runnable() || !prgFile.isFile() || prgFile.length() < 3)
            failWithMessageOnly("Missing or incomplete PRG for " + cFile + " at " + prgFile);
        verbose("Executing", FileNameUtils.clickablePath(prgFile) + " (program.prg)");

        // Load .prg into emulator memory and run
        byte[] prg = java.nio.file.Files.readAllBytes(prgFile.toPath());
        dk.camelot64.kickc.runtime.InProcess6502Runtime runtime =
                new dk.camelot64.kickc.runtime.InProcess6502Runtime();
        dk.camelot64.kickc.runtime.PrgLoader.LoadedPrg loadedPrg =
                dk.camelot64.kickc.runtime.PrgLoader.loadToMemory(prg, runtime.getMemory());
        runtime.resetTo(loadedPrg.startAddress());
        runtime.enableCbmKernal();
        ParsedKickAsmSegments parsedSegments = parseSegmentsFromAsmLog(baseFileName);
        List<MemoryRegion> ranges = segmentsOfType(parsedSegments, "RESULT").stream()
                .map(s -> new MemoryRegion(s.start(), s.end(), s.label())).toList();
        writeBootScreen(runtime.getMemory());
        RuntimeExpectations expectations = options.expectations == null ? null
                : options.expectations.resolve(getLinkArtifactFile(baseFileName, ".sym"));
        RuntimeMemoryMonitor monitor = null;
        if (expectations != null) {
            expectations.seed(runtime.getMemory());
            monitor = monitorProgram(loadedPrg, parsedSegments, compiled.linkedZeroPage(), expectations, ranges);
            for (SegmentRange segment : parsedSegments.segments()) {
                if (!segment.type().equals("CODE") && !segment.type().equals("ENTRY")) continue;
                int start = segment.start();
                int offset = 2 + start - loadedPrg.startAddress();
                int mismatch = java.util.Arrays.mismatch(runtime.getMemory(), start, segment.end() + 1,
                        prg, offset, offset + segment.end() - start + 1);
                if (mismatch >= 0)
                    failWithMessageOnly("%s fixture overwrote code at $%04X".formatted(cFile, start + mismatch));
            }
            runtime.setMemoryMonitor(monitor);
        }
        byte[] before = runtime.getMemory().clone();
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

        // Write screen PNG to bin dir BEFORE comparison
        java.io.File runtimePngFile = getBinFile(baseFileName, runtimeExt("png"));
        if (options.saveScreen) {
            dk.camelot64.kickc.runtime.C64ScreenViewer.saveScreenPng(
                    runtime.getMemory(), runtimePngFile.toPath());
            System.out.println("Writing     " + FileNameUtils.clickablePath(runtimePngFile) + " - (runtime screen png)");
        }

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

        // rt.ld starts with JSR entry, followed by the return sentinel.
        int returnPc = loadedPrg.startAddress() + 3;
        List<Observation> checks = new ArrayList<>();
        RuntimeMemoryMonitor.Summary memory = monitor == null ? null : monitor.summary();
        if (memory != null) {
            checks.add(new Observation("memory protection", memory.fault() == null ? null : memory.fault().address(),
                    "clean", memory.violation() == null ? "clean" : memory.violation()));
        }
        String expectedExit = "RTS to $%04X with SP=$FF".formatted(returnPc);
        checks.add(new Observation("exit", null, expectedExit, result.returnedTo(returnPc) ? expectedExit : result.toString()));
        if (expectations != null) {
            checks.add(new Observation("final stack depth", null, "0", Integer.toString(memory.stackDepth())));
            checks.add(new Observation("missing output writes", memory.firstMissingWrite(), "0",
                    Integer.toString(memory.missingBytes())));
            checks.addAll(expectations.evaluate(before, runtime.getMemory(), ranges));
        } else {
            checkReference(baseFileName, runtimeResult, checks);
        }
        List<SegmentRange> code = segmentsOfType(parsedSegments, "CODE");
        Integer codeBytes = code.isEmpty() ? null : code.stream().mapToInt(s -> s.end() - s.start() + 1).sum();
        RuntimeTestResult report = new RuntimeTestResult(cFile, runtimeArtifactTag(), result,
                loadedPrg.payloadSize(), codeBytes,
                compiled.linkZpBytes() != null ? compiled.linkZpBytes() : compileZpRootBytes, checks, memory);
        java.io.File json = getBinFile(baseFileName, runtimeExt("json"));
        Files.writeString(json.toPath(), report.toJson().toString());
        System.out.println("Writing     " + FileNameUtils.clickablePath(json) + " - (runtime checks)");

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
                result.cycles(), report);
    }

    /** Legacy cases require a reference unless a suite explicitly verifies other variants. */
    protected void checkReference(String baseFileName, String actual, List<Observation> checks) throws java.io.IOException {
        java.io.File ref = runtimeRefFile(baseFileName, "result");
        String outcome = ref.isFile() ? computeDiff(ref.toString(), baseFileName, Files.readString(ref.toPath()), actual)
                : "Missing reference " + ref;
        checks.add(new Observation("reference", null, "match", outcome.isEmpty() ? "match" : outcome));
    }

    /**
     * Fail a test with a concise message only.
     * <p>Clears stack trace elements to keep runtime diff output readable in test logs.
     */
    static void failWithMessageOnly(String message) {
        AssertionError error = new AssertionError(message);
        error.setStackTrace(new StackTraceElement[0]);
        throw error;
    }

    // ── State builder ─────────────────────────────────────────────────────────

    /**
     * Builds a human-readable, diffable snapshot of the runtime state after execution.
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
    @SuppressWarnings("unused")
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
