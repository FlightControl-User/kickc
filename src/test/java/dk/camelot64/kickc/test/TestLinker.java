package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Build;
import dk.camelot64.kickc.FileNameUtils;
import dk.camelot64.kickc.Make;
import dk.camelot64.kickc.SourceLoader;
import dk.camelot64.kickc.model.TargetPlatform;
import dk.camelot64.kickc.parser.CTargetPlatformParser;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Linker runtime harness based on {@link TestRuntimeAll} with multi-source support.
 *
 * <p>This class is intentionally abstract to provide shared helpers for concrete Linker test suites
 * without automatically executing the inherited large runtime matrix from {@link TestRuntime}.
 * By extending {@link TestRuntimeAll} directly (rather than via {@link TestRuntimeAllOnce}),
 * this class and its subclasses do <em>not</em> inherit the standard RT {@code @Test} methods
 * declared in {@link TestRuntimeAllTests}.
 */
public abstract class TestLinker extends TestRuntimeAll {

    /** Active source set for the current compilation, ordered least-dependent first and main file last. */
    private List<String> activeSourceFiles = List.of();

    /** Active defines parsed from a .m file for the current compilation. */
    private Map<String, String> activeDefines = Map.of();

    /**
     * When an Linker multi-source compilation is active, expose the compile-output directory
     * that holds the generated {@code .i} header files so that subsequent source files in the
     * same pass can {@code #include} them.
     *
     * <p>The directory is computed from the <em>first</em> source file (the leaf library, which
     * produces the {@code .i} that all later files depend on).  It follows the same
     * {@code toRelativeBaseFileName} path-normalisation that {@link TestPrograms#testFile} applies
     * internally when writing compile artefacts.
     */
    @Override
    protected List<String> additionalIncludePaths() {
        if (activeSourceFiles.isEmpty()) {
            return Collections.emptyList();
        }
        // Replicate toRelativeBaseFileName logic (private in TestPrograms):
        //   strip leading "../" / "..\\" components, then remove the file extension.
        String firstSource = activeSourceFiles.get(0);
        String baseFileName = FileNameUtils.removeExtension(
                firstSource.replace("../", "").replace("..\\", ""));
        // getCompileArtifactFile routes into the mode-specific compile sub-directory.
        File iFile = getCompileArtifactFile(baseFileName, ".i");
        return Collections.singletonList(iFile.getParent());
    }

    /**
     * Compile and run a multi-source case in all runtime modes inherited from {@link TestRuntimeAll}.
     *
     * @param cFiles ordered source files where the last file is the executable consumer/main source
     */
    protected void compileAndRuntime(List<String> cFiles) throws Exception {
        compileAndRuntime(cFiles, Map.of(), new RuntimeOptions());
    }

    /**
     * Compile and run a multi-source case in all runtime modes inherited from {@link TestRuntimeAll}.
     *
     * @param cFiles ordered source files where the last file is the executable consumer/main source
     * @param options runtime options
     */
    protected void compileAndRuntime(List<String> cFiles, RuntimeOptions options) throws Exception {
        compileAndRuntime(cFiles, Map.of(), options);
    }

    /**
     * Compile and run a multi-source case with explicit defines in all runtime modes.
     */
    protected void compileAndRuntime(List<String> cFiles, Map<String, String> defines, RuntimeOptions options) throws Exception {
        if (cFiles == null || cFiles.isEmpty()) {
            throw new IllegalArgumentException("At least one source file must be supplied.");
        }
        for (String cFile : cFiles) {
            Path sourcePath = Paths.get(cFile);
            if (!sourcePath.toFile().exists()) {
                throw new IllegalArgumentException("Source file not found: " + sourcePath.toAbsolutePath());
            }
        }
        this.activeSourceFiles = List.copyOf(cFiles);
        this.activeDefines = defines == null ? Map.of() : Map.copyOf(defines);
        try {
            String mainSource = this.activeSourceFiles.get(this.activeSourceFiles.size() - 1);
            super.compileAndRuntime(mainSource, options);
        } finally {
            this.activeSourceFiles = List.of();
            this.activeDefines = Map.of();
        }
    }

    /**
     * Compile and run sources listed in a KickC .m file.
     *
     * @param makeFile absolute or workspace-relative path to a .m file
     */
    protected void compileAndRuntimeMakefile(String makeFile) throws Exception {
        compileAndRuntimeMakefile(makeFile, new RuntimeOptions());
    }

    /**
     * Compile and run sources listed in a KickC .m file with runtime options.
     */
    protected void compileAndRuntimeMakefile(String makeFile, RuntimeOptions options) throws Exception {
        Path makePath = Paths.get(makeFile);
        if (!makePath.toFile().exists()) {
            throw new IllegalArgumentException("Makefile not found: " + makePath.toAbsolutePath());
        }

        Make make = new Make(makeFile);
        String sourceDir = makePath.getParent().toString().replace('\\', '/');
        List<Path> parsedFiles = make.Parse(sourceDir);
        if (parsedFiles == null || parsedFiles.isEmpty()) {
            throw new IllegalArgumentException("No source files parsed from makefile: " + makePath.toAbsolutePath());
        }

        ArrayList<String> sources = new ArrayList<>();
        for (Path parsedFile : parsedFiles) {
            sources.add(parsedFile.toString().replace('\\', '/'));
        }
        // Keep same ordering convention used by TestPrograms.makeAndCompare().
        Collections.reverse(sources);
        Map<String, String> defines = new HashMap<>(make.getDefines());
        compileAndRuntime(sources, defines, options);
    }

    @Override
    protected CompiledRuntimeProgram compileRuntimeProgram(String cFile, RuntimeOptions options) throws Exception {
        if (activeSourceFiles.isEmpty()) {
            return super.compileRuntimeProgram(cFile, options);
        }

        String platformName = options.isIllegalOpcodes() ? "rtx" : "rt";
        String platformFile = platformName + ".tgt";

        // activeSourceFiles is in compile order (least-dependent first).
        // Build.run() expects natural order (entry-point first), so reverse.
        ArrayList<Path> makeFiles = new ArrayList<>();
        for (int i = activeSourceFiles.size() - 1; i >= 0; i--) {
            makeFiles.add(Paths.get(activeSourceFiles.get(i)));
        }

        File tgtFile = SourceLoader.loadFile(platformFile, makeFiles.get(0), List.of("src/main/kc/target"));
        TargetPlatform rtPlatform = CTargetPlatformParser.parseTargetPlatformFile(
                platformName, tgtFile, makeFiles.get(0), List.of("src/main/kc/target"));

        long compileStartNs = System.nanoTime();
        testFile(null, makeFiles, activeDefines, null, null, true, rtPlatform);
        long compileMillis = (System.nanoTime() - compileStartNs) / 1_000_000L;
        Build.BuildResult buildResult = getLastBuildResult();

        String mainSource = activeSourceFiles.get(activeSourceFiles.size() - 1);
        String baseFileName = FileNameUtils.removeExtension(
            mainSource.replace("../", "").replace("..\\", ""));

        File prgFile = getLinkArtifactFile(baseFileName, ".prg");
        if (!prgFile.exists() || prgFile.length() == 0) {
            File fallbackPrgFile = super.getLinkArtifactFile(baseFileName, ".prg");
            if (fallbackPrgFile.exists() && fallbackPrgFile.length() > 0) {
                prgFile = fallbackPrgFile;
            }
        }

        boolean runnable = prgFile.exists() && prgFile.length() > 0;
        List<CompileSectionMetrics> compileSections = new ArrayList<>();
        long perSourceMillis = Math.max(1L, compileMillis / Math.max(1, activeSourceFiles.size()));
        Integer compileZpMaxRegister = null;
        Integer compileZpBytes = null;
        for (String sourceFile : activeSourceFiles) {
            ZpUsageMetrics sourceZpMetrics = getLastCompiledSourceZpMetrics(sourceFile);
            Integer sourceZpMax = sourceZpMetrics == null ? null : sourceZpMetrics.maxRegister();
            Integer sourceZpBytes = sourceZpMetrics == null ? null : sourceZpMetrics.bytes();
            compileSections.add(new CompileSectionMetrics(sourceFile, perSourceMillis, sourceZpMax, sourceZpBytes));
            compileZpMaxRegister = maxNullable(compileZpMaxRegister, sourceZpMax);
            compileZpBytes = maxNullable(compileZpBytes, sourceZpBytes);
        }

        Integer linkZpMaxRegister = null;
        Integer linkZpBytes = null;
        if (buildResult != null && buildResult.linker() != null) {
            linkZpMaxRegister = buildResult.linker().getLinkedZpMaxRegister();
            linkZpBytes = buildResult.linker().getLinkedZpBytes();
        }

        return new CompiledRuntimeProgram(
                mainSource,
                baseFileName,
                prgFile,
                compileMillis,
                compileZpMaxRegister,
                compileZpBytes,
                null,
                linkZpBytes,
                null,
                linkZpMaxRegister,
                Collections.unmodifiableList(compileSections),
                new LinkSectionMetrics(0L, linkZpMaxRegister, linkZpBytes),
                runnable);
    }

    private static Integer maxNullable(Integer left, Integer right) {
        if (left == null) return right;
        if (right == null) return left;
        return Math.max(left, right);
    }
}



