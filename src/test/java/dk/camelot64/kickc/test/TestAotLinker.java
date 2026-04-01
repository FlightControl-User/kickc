package dk.camelot64.kickc.test;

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
 * AOT runtime harness based on {@link TestRuntimeAllOnce} with multi-source support.
 *
 * <p>This class is intentionally abstract to provide shared helpers for concrete AOT test suites
 * without automatically executing the inherited large runtime matrix from {@link TestRuntime}.
 */
public abstract class TestAotLinker extends TestRuntimeAllOnce {

    /** Active source set for the current compilation, ordered least-dependent first and main file last. */
    private List<String> activeSourceFiles = List.of();

    /** Active defines parsed from a .m file for the current compilation. */
    private Map<String, String> activeDefines = Map.of();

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

        ArrayList<Path> makeFiles = new ArrayList<>();
        for (String sourceFile : activeSourceFiles) {
            makeFiles.add(Paths.get(sourceFile));
        }

        File tgtFile = SourceLoader.loadFile(platformFile, makeFiles.get(0), List.of("src/main/kc/target"));
        TargetPlatform rtPlatform = CTargetPlatformParser.parseTargetPlatformFile(
                platformName, tgtFile, makeFiles.get(0), List.of("src/main/kc/target"));

        long compileStartNs = System.nanoTime();
        testFile(null, makeFiles, activeDefines, null, null, true, rtPlatform);
        long compileMillis = (System.nanoTime() - compileStartNs) / 1_000_000L;

        String mainSource = activeSourceFiles.get(activeSourceFiles.size() - 1);
        String baseFileName = mainSource.substring(0, mainSource.lastIndexOf('.'));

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
        for (String sourceFile : activeSourceFiles) {
            compileSections.add(new CompileSectionMetrics(sourceFile, perSourceMillis, null, null));
        }

        return new CompiledRuntimeProgram(
                mainSource,
                baseFileName,
                prgFile,
                compileMillis,
                null,
                null,
                null,
                null,
                null,
                null,
                Collections.unmodifiableList(compileSections),
                new LinkSectionMetrics(0L, null, null),
                runnable);
    }
}



