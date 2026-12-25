package kickc.test;

import kickc.Compiler;
import kickc.*;
import kickc.asm.AsmProgram;
import kickc.linker.LinkGlobals;
import kickc.linker.LinkLibrary;
import kickc.linker.LinkObjectFile;
import kickc.linker.LinkProcedure;
import kickc.linker.LinkProcedures;
import kickc.linker.LinkZpVariable;
import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.Registers;
import kickc.model.TargetPlatform;
import kickc.model.symbols.Variable;
import kickc.parser.CTargetPlatformParser;
import kickc.Make;
import kickass.KickAssembler65CE02;
import kickass.nonasm.c64.CharToPetsciiConverter;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.opentest4j.AssertionFailedError;

import java.io.*;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Build test programs, optionally comparing generated assembly and logs with snapshots.
 */
public class TestPrograms {

    private static final int VERBOSE_VERB_WIDTH = 12;

    protected record ZpUsageMetrics(Integer maxRegister, Integer bytes) {
    }

    final String stdIncludePath = "src/main/kc/include";
    final String stdLibPath = "src/main/kc/lib";
    final String stdPlatformPath = "src/main/kc/target";
    final String testPath = "src/test/kc";
    final String refPath = "src/test/ref/";

    private Build.BuildResult lastBuildResult;
    private final Map<String, ZpUsageMetrics> lastCompiledSourceZpMetrics = new LinkedHashMap<>();

    protected Build.BuildResult getLastBuildResult() {
        return lastBuildResult;
    }

    protected ZpUsageMetrics getLastCompiledSourceZpMetrics(String sourceFile) {
        String rawKey = normalizeSourceMetricKey(sourceFile);
        ZpUsageMetrics metrics = lastCompiledSourceZpMetrics.get(rawKey);
        if (metrics != null) {
            return metrics;
        }
        return lastCompiledSourceZpMetrics.get(normalizeResolvedSourceMetricKey(sourceFile));
    }

    protected static String normalizeSourceMetricKey(String sourceFile) {
        return sourceFile == null ? "" : sourceFile.replace('\\', '/');
    }

    private static String normalizeResolvedSourceMetricKey(String sourceFile) {
        if (sourceFile == null || sourceFile.isBlank()) return "";
        try {
            return normalizeSourceMetricKey(Paths.get(sourceFile).normalize().toString());
        } catch (Exception ignored) {
            return normalizeSourceMetricKey(sourceFile);
        }
    }

    private static String normalizeSourceMetricKey(Path sourceFile) {
        return sourceFile == null ? "" : normalizeSourceMetricKey(sourceFile.toString());
    }

    private static ZpUsageMetrics captureCompileZpMetrics(Program program, Path objectFile) {
        ZpUsageMetrics objectMetrics = captureCompileZpMetricsFromObjectFile(program, objectFile);
        if (objectMetrics != null) {
            return objectMetrics;
        }
        return captureCompileZpMetricsFromProgram(program);
    }

    private static ZpUsageMetrics captureCompileZpMetricsFromProgram(Program program) {
        if (program == null || program.getScope() == null) {
            return new ZpUsageMetrics(null, null);
        }
        Set<Integer> usedBytes = new LinkedHashSet<>();
        int maxRegister = -1;
        for (Variable variable : program.getScope().getAllVariables(true)) {
            Registers.Register allocation = variable.getAllocation();
            if (!(allocation instanceof Registers.RegisterZpMem zpMem)) {
                continue;
            }
            int zp = zpMem.getZp();
            int bytes = Math.max(0, zpMem.getBytes());
            for (int i = 0; i < bytes; i++) {
                int address = zp + i;
                usedBytes.add(address);
                maxRegister = Math.max(maxRegister, address);
            }
        }
        return new ZpUsageMetrics(maxRegister < 0 ? null : maxRegister, usedBytes.isEmpty() ? null : usedBytes.size());
    }

    private static ZpUsageMetrics captureCompileZpMetricsFromObjectFile(Program program, Path objectFile) {
        if (program == null || objectFile == null || !objectFile.toFile().exists()) {
            return null;
        }
        try {
            LinkObjectFile linkObjectFile = new LinkObjectFile(program, objectFile);
            linkObjectFile.readObjectFile();
            LinkLibrary linkLibrary = linkObjectFile.parseLibrary();
            LinkGlobals globals = linkObjectFile.parseGlobals(linkLibrary);
            LinkProcedures procedures = linkObjectFile.parseProcedures(linkLibrary);

            Set<Integer> usedBytes = new LinkedHashSet<>();
            int maxRegister = -1;
            if (globals != null) {
                for (LinkZpVariable variable : globals.getLinkZpVariables().getLinkZpVariables().values()) {
                    maxRegister = addZpUsage(usedBytes, maxRegister, variable);
                }
            }
            if (procedures != null) {
                for (LinkProcedure procedure : procedures.getLinkProcedures()) {
                    for (LinkZpVariable variable : procedure.getZpVariables().getLinkZpVariables().values()) {
                        maxRegister = addZpUsage(usedBytes, maxRegister, variable);
                    }
                }
            }
            return new ZpUsageMetrics(maxRegister < 0 ? null : maxRegister, usedBytes.isEmpty() ? null : usedBytes.size());
        } catch (Exception ignored) {
            return null;
        }
    }

    private static int addZpUsage(Set<Integer> usedBytes, int currentMaxRegister, LinkZpVariable variable) {
        if (variable == null || variable.getAddress() == null || variable.getSize() == null) {
            return currentMaxRegister;
        }
        int maxRegister = currentMaxRegister;
        for (int i = 0; i < variable.getSize(); i++) {
            int address = variable.getAddress() + i;
            usedBytes.add(address);
            maxRegister = Math.max(maxRegister, address);
        }
        return maxRegister;
    }

    /**
     * Hook for subclasses that need to tweak compiler behavior for a specific test run.
     * Declared {@code public} so it can satisfy the {@link RuntimeTestMode} interface.
     */
    public void configureCompiler(Compiler ignoredCompiler) {
    }

    /**
     * Hook for subclasses that need to add extra include paths for a specific compilation.
     * Called in {@link #testFile} after the standard include paths have been registered.
     * Subclasses can override this to supply paths for generated header files (e.g. AOT {@code .i} files).
     *
     * @return list of additional include path strings to pass to the compiler; never {@code null}
     */
    protected List<String> additionalIncludePaths() {
        return Collections.emptyList();
    }

    /**
     * Hook for subclasses to describe the compiler mode used by the current job.
     * Printed immediately before compiler configuration starts.
     * Declared {@code public} so it can satisfy the {@link RuntimeTestMode} interface.
     */
    public String compilerModeDescription() {
        return null;
    }

    /**
     * Hook for subclasses that need to tune compile-log verbosity for a specific test mode.
     */
    public void configureCompileLog(CompileLog ignoredLog) {
    }

    /**
     * Hook for subclasses that need to ignore compile-log verbosity from system properties.
     */
    protected boolean useCompileLogSystemProperties() {
        return true;
    }

    protected static String verboseLine(String verb, String text) {
        String safeVerb = verb == null ? "" : verb;
        String safeText = text == null ? "" : text;
        StringBuilder sb = new StringBuilder(safeVerb.length() + safeText.length() + 4);
        sb.append(safeVerb);
        if (safeVerb.length() >= VERBOSE_VERB_WIDTH) {
            sb.append(' ');
        } else {
            for (int i = safeVerb.length(); i < VERBOSE_VERB_WIDTH; i++) {
                sb.append(' ');
            }
        }
        sb.append(safeText);
        return sb.toString();
    }

    protected static void verbose(String verb, String text) {
        System.out.println(verboseLine(verb, text));
    }

    protected void logCompilerMode() {
        String description = compilerModeDescription();
        if (description != null && !description.isBlank()) {
            verbose("Compiling", "mode " + description);
        }
    }

    protected void logTestingFileWithCompileMode(ArrayList<Path> fileNames) {
        String fileDisplay = "<no file>";
        if (fileNames != null && !fileNames.isEmpty()) {
            Path input = fileNames.get(0);
            Path displayPath = input;
            // Resolve test-relative sources before creating clickable links.
            if (input != null && !input.isAbsolute() && !Files.exists(input)) {
                Path candidate = Paths.get(testPath).resolve(input).normalize();
                if (Files.exists(candidate)) {
                    displayPath = candidate;
                }
            }
            // Use absolute URI here; some IDE terminals only hyperlink file:// paths.
            fileDisplay = FileNameUtils.clickableAbsolutePath(displayPath);
        }
        System.out.println();
        verbose("Testing", fileDisplay);
        String description = compilerModeDescription();
        if (description != null && !description.isBlank()) {
            verbose("Testing", "mode " + description);
        }
    }


    @BeforeAll
    public static void setUp() {
        ReferenceHelper.initTestOutput("testprograms");
        TmpDirManager.init(new File("").toPath());
    }

    @AfterAll
    public static void tearDown() {
        if (TmpDirManager.MANAGER != null)
            TmpDirManager.MANAGER.cleanup();
        //printGCStats();
    }

    public static void printGCStats() {
        long totalGarbageCollections = 0;
        long garbageCollectionTime = 0;

        for (GarbageCollectorMXBean gc :
                ManagementFactory.getGarbageCollectorMXBeans()) {

            long count = gc.getCollectionCount();

            if (count >= 0) {
                totalGarbageCollections += count;
            }

            long time = gc.getCollectionTime();

            if (time >= 0) {
                garbageCollectionTime += time;
            }
        }

        System.out.println("Total Garbage Collections: "
                + totalGarbageCollections);
        System.out.println("Total Garbage Collection Time (ms): "
                + garbageCollectionTime);

        MemoryUsage heapMemoryUsage = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        MemoryUsage nonHeapMemoryUsage = ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage();
        System.out.println("Heap Memory Usage: "
                + heapMemoryUsage.toString());
        System.out.println("Non-Heap Memory Usage: "
                + nonHeapMemoryUsage.toString());

    }

    protected static CompileLog log() {
        CompileLog log = new CompileLog();
        log.setSysOut(true);
        return log;
    }

    protected void assertError(String kcFile, String expectError) {
        assertError(kcFile, expectError, true);
    }

    protected void assertError(String kcFile, String expectError, boolean expectSource) {
        try {
            compileSuccessfully(kcFile);
        } catch (CompileError e) {
            final String error = e.format();
            System.out.println("Got error: " + error);
            // expecting error!
            assertTrue(error.contains(expectError), "Error message expected  '" + expectError + "' - was:" + error);
            if (expectSource) {
                // expecting a source for the error, so it may be related back to a file/line
                assertNotNull(e.getSource(), "Error source expected");
                assertNotNull(e.getSource().getFileName(), "Error file name expected");
                assertNotNull(e.getSource().getLineNumber(), "Error line number expected");
                assertNotNull(e.getSource().getCharPosInLine(), "Error charpos expected");
            } else {
                assertTrue(e.getSource() == null || e.getSource().getFileName() == null, "No error information expected");
            }
            return;
        }
        fail("Expected compile error.");
    }

    protected void makeAndCompare(List<String> makeFiles) {
        boolean testResult = true;
        for (String makeFile : makeFiles) {
            try {
                TestPrograms tester = new TestPrograms();
                ArrayList<Path> compileFiles = new ArrayList<>();
                Map<String, String> defines = new HashMap<>();
                String sourceDir = makeFile.substring(0, makeFile.lastIndexOf("/"));
                makeFile = "src/test/kc/" + makeFile;
                if (makeFile != null) {
                    Make make = new Make(makeFile);
                    String rootDir = makeFile.substring(0, makeFile.lastIndexOf("/"));
                    List<Path> parseFiles = make.Parse(sourceDir);
                    if (parseFiles != null) {
                        compileFiles.addAll(parseFiles);
                        defines.putAll(make.getDefines());
                    }
                    tester.testFile(Paths.get(makeFile), compileFiles, defines, null, null, false);
                } else {
                    fail("KickC make file (.m) not found! : " + makeFile);
                }
            } catch(AssertionFailedError afe) {
                testResult = false;
                System.err.println(afe.getMessage());
            }
        }
        if(!testResult)
            fail("Test failed for : " + makeFiles);
    }

    /** Build the source for its own target without requiring assembly or log snapshots. */
    protected void compileSuccessfully(String filename) {
        testFile(null, new ArrayList<>(List.of(Paths.get(filename))), null, null, null, true);
    }

    protected void compileAndCompare(String filename) {
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        testFile(null, makeFiles, null, null, null, false);
    }

    protected void compileAndCompare(String filename, CompileLog compileLog) {
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        testFile(null, makeFiles, null, null, compileLog, false);
    }

    protected void compileAndCompare(String filename, int upliftCombinations) {
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        testFile(null, makeFiles, null, upliftCombinations, null, false);
    }

    protected void compileAndCompare(String filename, int upliftCombinations, CompileLog log) {
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        testFile(null, makeFiles, null, upliftCombinations, log, false);
    }

    /**
     * Build for the source's target and optionally compare assembly and log snapshots.
     */
    public void testFile(Path makeFile, ArrayList<Path> fileNames, Map<String, String> defines, Integer upliftCombinations, CompileLog compileLog, boolean skipAsmLogComparison) {
        testFile(makeFile, fileNames, defines, upliftCombinations, compileLog, skipAsmLogComparison, null);
    }

    /**
     * Compile and test source files, with option to skip ASM/log comparison and to override the
     * target platform.
     * <p>Source files must be in <em>natural order</em> (entry-point first). {@link Build#run}
     * handles compile-order reversal and linking internally.
     * <p>Executable programs always go through KickAssembler. Export libraries have
     * object files and headers as their build products.
     */
    public void testFile(Path makeFile, ArrayList<Path> fileNames, Map<String, String> defines, Integer upliftCombinations, CompileLog compileLog, boolean skipAsmLogComparison, TargetPlatform overridePlatform) {
        logTestingFileWithCompileMode(fileNames);
        this.lastBuildResult = null;
        this.lastCompiledSourceZpMetrics.clear();
        Program program = new Program();
        Compiler compiler = new Compiler(program);
        configureCompiler(compiler);
        program.getOutputFileManager().setCurrentDir(getBinDir().toPath());
        program.getOutputFileManager().setOutputDir(getBinDir().toPath());
        if (compileLog == null) {
            compileLog = new CompileLog();
        }
        configureCompileLog(compileLog);
        if (useCompileLogSystemProperties()) {
            configureCompileLogFromSystemProperties(compileLog);
        }
        compiler.setLog(compileLog);
        compiler.setAsmFragmentBaseFolder(new File("src/main/fragment/").toPath());
        program.addIncludePath(testPath);
        program.addIncludePath(stdIncludePath);
        program.addIncludePath(getBinDir().getPath());
        for (String extraPath : additionalIncludePaths()) {
            program.addIncludePath(extraPath);
        }
        program.addLibraryPath(stdLibPath);
        program.addTargetPlatformPath(stdPlatformPath);
        if (upliftCombinations != null) {
            compiler.setUpliftCombinations(upliftCombinations);
        }
        program.initAsmFragmentMasterSynthesizer();

        Path entry = fileNames.getFirst();
        TargetPlatform targetPlatform;
        if (overridePlatform != null) {
            // Multi-target tests intentionally compile the same entry for several machines.
            targetPlatform = overridePlatform;
            program.setIgnoreTargetPragmas(true);
        } else {
            String name = TargetPlatform.DEFAULT_NAME;
            if (entry.startsWith(CompilerTestSources.DIRECTORY)) {
                name = CompilerTestSources.target(Path.of(testPath).resolve(entry));
                assertNotNull(name, "Missing #pragma target in " + entry);
            }
            final File platformFile = SourceLoader.loadFile(name + "." + CTargetPlatformParser.FILE_EXTENSION, entry, program.getTargetPlatformPaths());
            targetPlatform = CTargetPlatformParser.parseTargetPlatformFile(name, platformFile, entry, program.getTargetPlatformPaths());
        }
        // Missing fragments must fail a runtime build even when the assembler could continue.
        compiler.setWarnFragmentMissing(!CompilerTestSources.isRuntime(targetPlatform.getName()));
        program.setTargetPlatform(targetPlatform);
        program.addReservedZps(program.getTargetPlatform().getReservedZps());
        program.getOutputFileManager().setBinaryExtension(program.getTargetPlatform().getOutFileExtension());

        Map<String, String> effectiveDefines = new HashMap<>();
        if (program.getTargetPlatform().getDefines() != null) {
            effectiveDefines.putAll(program.getTargetPlatform().getDefines());
        }
        if (defines != null) {
            effectiveDefines.putAll(defines);
        }

        // Artifact resolver: maps (sourceFile, extension) → test-output path via getBinFile.
        Build.ArtifactResolver resolver = (sourceFile, ext) ->
                getCompileArtifactFile(toRelativeBaseFileName(sourceFile), ext).toPath();

        Build build = new Build(program, compiler, resolver);
        build.onFileCompiled(result -> {
            requireOutput(result.objectFile().toFile());
            // A makefile can put generated .i headers in a nested artifact directory.
            if (makeFile != null && result.program().getAsmExportLibrary() != null) {
                String includeDir = resolver.resolve(result.sourceFile(), ".i").getParent().toString();
                if (!program.getIncludePaths().contains(includeDir)) program.addIncludePath(includeDir);
            }
            ZpUsageMetrics zpUsageMetrics = captureCompileZpMetrics(result.program(), result.objectFile());
            String rawKey = normalizeSourceMetricKey(result.sourceFile());
            String normalizedKey = normalizeResolvedSourceMetricKey(result.sourceFile().toString());
            lastCompiledSourceZpMetrics.put(rawKey, zpUsageMetrics);
            lastCompiledSourceZpMetrics.put(normalizedKey, zpUsageMetrics);
        });
        try {
            this.lastBuildResult = build.run(fileNames, effectiveDefines);
        } catch (CompileError e) {
            System.out.println(e.format());
            throw e;
        }

        for (Path source : fileNames) {
            if (source.toString().endsWith(".c")) {
                assertNotNull(getLastCompiledSourceZpMetrics(source.toString()), "Skipped compilation of " + source);
            }
        }
        String baseFileName = toRelativeBaseFileName(fileNames.get(0));
        if (makeFile == null && fileNames.size() == 1)
            ExpectedCompilerWarnings.verify(baseFileName + ".c", program.getLog().toString());
        try {
            writeFile(getCompileArtifactFile(baseFileName, ".log"), program.getLog().toString(), "compile log");
            if (!lastBuildResult.linker().isExportLibrary()) {
                compileAsm(baseFileName, program);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Error producing build artifacts for " + fileNames, e);
        }

        if (!skipAsmLogComparison) {
            // The original compiler snapshots use flat names, independent of the source category.
            String reference = entry.startsWith(CompilerTestSources.DIRECTORY)
                    ? Path.of(baseFileName).getFileName().toString() : baseFileName;
            compareSnapshots(reference, program);
        }
    }

    private void compareSnapshots(String baseFileName, Program program) {
        ReferenceHelper helper = new ReferenceHelperFolder(refPath);
        ReferenceHelper.OutputComparison asmComparison = helper.compareOutput(
                baseFileName, ".asm", program.getAsm().toString(new AsmProgram.AsmPrintState(false, true, false, false), program));
        // Keep timings and the ranking of slow scopes in the full build log only.
        String snapshotLog = program.getLog().toString()
                .replaceAll("(?m)^REGISTER UPLIFT PROFILE\\n(?:[^\\n]+\\n)++\\n", "");
        ReferenceHelper.OutputComparison logComparison = helper.compareOutput(
                baseFileName, ".log", snapshotLog);
        if (!asmComparison.matches() || !logComparison.matches()) {
            StringBuilder message = new StringBuilder("Output does not match reference!");
            appendDiff(message, asmComparison.diff());
            appendDiff(message, logComparison.diff());
            failWithMessageOnly(message.toString());
        }
    }

    /**
     * Apply optional test-time compile log verbosity from system properties.
     * All flags default to false (no behavior change) unless explicitly enabled.
     */
    private static void configureCompileLogFromSystemProperties(CompileLog compileLog) {
        if(Boolean.getBoolean("kickc.test.log.sysout")) {
            compileLog.setSysOut(true);
        }
        if(Boolean.getBoolean("kickc.test.verbose.uplift")) {
            compileLog.setVerboseUplift(true);
        }
        if(Boolean.getBoolean("kickc.test.verbose.ssa")) {
            compileLog.setVerboseSSAOptimize(true);
        }
        if(Boolean.getBoolean("kickc.test.verbose.size")) {
            compileLog.setVerboseSizeInfo(true);
        }
        if(Boolean.getBoolean("kickc.test.verbose.loop")) {
            compileLog.setVerboseLoopAnalysis(true);
        }
        if(Boolean.getBoolean("kickc.test.verbose.nonopt")) {
            compileLog.setVerboseNonOptimization(true);
        }
    }

    private static void appendDiff(StringBuilder message, String diff) {
        if (diff != null && !diff.isEmpty()) {
            message.append('\n').append(diff);
        }
    }


    /**
     * Fail a test with a concise message only.
     * <p>Clears stack trace elements to keep diff output readable in test logs.
     */
    private static void failWithMessageOnly(String message) {
        AssertionError error = new AssertionError(message);
        error.setStackTrace(new StackTraceElement[0]);
        throw error;
    }

    private static void requireOutput(File file) {
        assertTrue(file.isFile() && file.length() > 0, () -> "Missing or empty build output: " + file);
    }

    private void compileAsm(String baseFileName, Program program) throws IOException {
        File asmFile = getLinkArtifactFile(baseFileName, ".asm");
        writeFile(asmFile, program.getAsm().toString(new AsmProgram.AsmPrintState(false), program), null);
        for (Path asmResourceFile : program.getAsmResourceFiles()) {
            String asmFolder = asmFile.getParent();
            File resFile = new File(asmFolder, asmResourceFile.getFileName().toString());
            mkPath(resFile);
            try {
                Files.copy(asmResourceFile, resFile.toPath());
            } catch (FileAlreadyExistsException e) {
                // Ignore this
            }
        }

        String extension = "." + program.getOutputFileManager().getBinaryExtension();
        assemble(asmFile, getLinkArtifactFile(baseFileName, extension), getLinkArtifactFile(baseFileName, ".log"));
    }

    static void assemble(File asmFile, File binaryFile, File logFile) throws IOException {
        requireOutput(asmFile);
        // A .file directive can write beside the assembly instead of using -o.
        // Neither location may satisfy this build with an earlier run's output.
        File localBinary = new File(asmFile.getParentFile(), binaryFile.getName());
        Files.deleteIfExists(binaryFile.toPath());
        if (!localBinary.equals(binaryFile)) Files.deleteIfExists(localBinary.toPath());

        ByteArrayOutputStream kickAssOut = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        int asmRes;
        try (PrintStream captured = new PrintStream(kickAssOut)) {
            System.setOut(captured);
            CharToPetsciiConverter.setCurrentEncoding("screencode_mixed");
            asmRes = KickAssembler65CE02.main2(new String[]{asmFile.getAbsolutePath(), "-log", logFile.getAbsolutePath(), "-o", binaryFile.getAbsolutePath(), "-showmem", "-bytedump", "-symbolfile"});
        } catch (Exception e) {
            throw new AssertionError("KickAssembler exception for " + asmFile + "\n" + kickAssOut, e);
        } finally {
            System.setOut(originalOut);
        }
        assertEquals(0, asmRes, () -> "KickAssembler failed for " + asmFile + "\n" + kickAssOut);
        if (!binaryFile.exists() && localBinary.isFile()) {
            Files.move(localBinary.toPath(), binaryFile.toPath());
        }
        requireOutput(binaryFile);
    }

    public File writeBinFile(String fileName, String extension, String outputString) throws IOException {
        // Write output file
        File file = getBinFile(fileName, extension);
        FileOutputStream outputStream = new FileOutputStream(file);
        OutputStreamWriter writer = new OutputStreamWriter(outputStream);
        writer.write(outputString);
        writer.close();
        outputStream.close();
        System.out.println("Writing     " + FileNameUtils.clickablePath(file));
        return file;
    }

    protected File getCompileArtifactFile(String fileName, String extension) {
        return getBinFile(fileName, extension);
    }

    protected File getLinkArtifactFile(String fileName, String extension) {
        return getBinFile(fileName, extension);
    }

    protected File writeFile(File file, String outputString, String description) throws IOException {
        FileOutputStream outputStream = new FileOutputStream(file);
        OutputStreamWriter writer = new OutputStreamWriter(outputStream);
        writer.write(outputString);
        writer.close();
        outputStream.close();
        String suffix = (description == null || description.isBlank()) ? "" : " - (" + description + ")";
        System.out.println("Writing     " + FileNameUtils.clickablePath(file) + suffix);
        return file;
    }

    public File getBinFile(String fileName, String extension) {
        File binFile = new File(getBinDir(), fileName + extension);
        mkPath(binFile);
        return binFile;
    }

    private static String toRelativeBaseFileName(Path file) {
        return FileNameUtils.removeExtension(file.toString().replace("../", "").replace("..\\", ""));
    }

    /**
     * Ensures that the path to the passed file is created.
     *
     * @param file The file to create a path for
     */
    private static void mkPath(File file) {
        Path parent = file.toPath().getParent();
        File dir = parent.toFile();
        if (!dir.exists()) {
            mkPath(dir);
            dir.mkdir();
        }
    }

    public static File getBinDir() {
        return ReferenceHelper.getTempDir().toFile();
    }
}
