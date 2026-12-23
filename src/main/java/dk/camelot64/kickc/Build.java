package dk.camelot64.kickc;

import dk.camelot64.kickc.asm.AsmExportLibrary;
import dk.camelot64.kickc.linker.AbiRegistry;
import dk.camelot64.kickc.linker.LinkObjectFile;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.runtime.DebugInfoEmitter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Orchestrates the KickC compile-link pipeline alongside {@link Compiler} and {@link Linker}.
 * <p>Drives the full build sequence:
 * <ol>
 *   <li>{@link #initAotRegistry} — pre-populate the AOT ABI registry from pre-built {@code .o} files</li>
 *   <li>{@link #compileAll}      — compile each {@code .c} source to a {@code .o} object file</li>
 *   <li>{@link #link}            — link the {@code .o} files into the final linked program</li>
 * </ol>
 * Call {@link #run} to execute all three phases in a single call.
 * <p>Caller-specific side-effects (e.g. writing intermediate {@code .asm} files in the CLI,
 * configuring linker verbosity) are injected via {@link #onFileCompiled} and
 * {@link #configureLinker} callbacks.
 */
public class Build {

    private final Program program;
    private final Compiler compiler;
    private final Linker linker;
    private final ArtifactResolver resolver;
    private Consumer<CompiledFileResult> onFileCompiled = result -> {};
    private Consumer<Linker> linkerConfigurer = linker -> {};
    private boolean debugInfo;

    public Build withDebugInfo(boolean enabled) {
        this.debugInfo = enabled;
        return this;
    }

    // ── Supporting types ──────────────────────────────────────────────────────

    /**
     * Maps a source file and an artifact extension ({@code .o}, {@code .p}, {@code .i}, …)
     * to the corresponding output {@link Path}.
     * <p>Implementations differ between the CLI ({@link KickC}, uses {@code OutputFileManager})
     * and the test harness ({@code TestPrograms}, uses {@code getBinFile}).
     */
    @FunctionalInterface
    public interface ArtifactResolver {
        Path resolve(Path sourceFile, String extension);
    }

    /**
     * Passed to the {@link #onFileCompiled} callback after each {@code .c} file is compiled
     * and its {@code .o} written, but before {@code program.clean()} is called.
     */
    public record CompiledFileResult(
            Path sourceFile,
            Path objectFile,
            Program program,
            Compiler compiler) {
    }

    /** Returned by {@link #run} after compile and link complete. */
    public record BuildResult(Program program, Compiler compiler, Linker linker) {
    }

    // ── Construction ──────────────────────────────────────────────────────────

    public Build(Program program, Compiler compiler, ArtifactResolver resolver) {
        this.program = program;
        this.compiler = compiler;
        this.linker = new Linker(program);
        this.resolver = resolver;
    }

    /**
     * Register a callback invoked after each {@code .c} file is compiled and its {@code .o}
     * written, but before {@code program.clean()} is called.
     * <p>Use this for caller-specific side-effects such as writing intermediate {@code .asm} files
     * or saving the fragment synthesizer cache.
     *
     * @return {@code this} for chaining
     */
    public Build onFileCompiled(Consumer<CompiledFileResult> hook) {
        this.onFileCompiled = hook;
        return this;
    }

    /**
     * Register a callback to configure the {@link Linker} just before linking starts.
     * <p>Use this to apply verbosity flags or other linker settings that differ per caller.
     *
     * @return {@code this} for chaining
     */
    public Build configureLinker(Consumer<Linker> configurator) {
        this.linkerConfigurer = configurator;
        return this;
    }

    // ── Phase 1: AOT registry ─────────────────────────────────────────────────

    /**
     * Pre-populate the AOT ABI registry from any pre-existing {@code .o} files in the source list.
     * <p>Must be called before {@link #compileAll} so that subsequent compilations can resolve
     * {@code extern} declarations from pre-built libraries [AOT-EXTERN-01].
     */
    public void initAotRegistry(List<Path> sourceFiles) {
        program.setAbiRegistry(AbiRegistry.fromObjectFiles(sourceFiles, program));
    }

    // ── Phase 2: Compilation ──────────────────────────────────────────────────

    /**
     * Compile each {@code .c} file in {@code sourceFiles} (in the given order) to a {@code .o}
     * object file. Non-{@code .c} files are skipped.
     *
     * @return resolved {@code .o} paths in the same order as the {@code .c} inputs
     */
    public List<Path> compileAll(List<Path> sourceFiles, Map<String, String> defines) {
        List<Path> objectFiles = new ArrayList<>();
        for (Path sourceFile : sourceFiles) {
            if (!sourceFile.getFileName().toString().endsWith(".c")) continue;
            objectFiles.add(compileOne(sourceFile, defines));
        }
        return objectFiles;
    }

    private Path compileOne(Path sourceFile, Map<String, String> defines) {
        program.getOutputFileManager().setPrimaryCFile(sourceFile);
        Path objectFilePath = resolver.resolve(sourceFile, ".o");
        // Remove any stale .o so incremental timestamps remain reliable.
        if (objectFilePath.toFile().exists()) {
            System.out.println("Removing    " + FileNameUtils.clickablePath(objectFilePath));
            objectFilePath.toFile().delete();
        }
        boolean compiled = compiler.compile(List.of(sourceFile), defines);
        if (compiled) {
            if (debugInfo) DebugInfoEmitter.annotate(program);
            System.out.println("Writing     " + FileNameUtils.clickablePath(objectFilePath) + " - (object file)");
            new LinkObjectFile(program, objectFilePath).generateObjectFile(program.getAsm());
            AbiRegistry reg = program.getAbiRegistry();
            if (reg != null) reg.addFromObjectFile(program, objectFilePath);
            writeExportHeaders(sourceFile);
            onFileCompiled.accept(new CompiledFileResult(sourceFile, objectFilePath, program, compiler));
        }
        program.clean();
        return objectFilePath;
    }

    private void writeExportHeaders(Path sourceFile) {
        AsmExportLibrary lib = program.getAsmExportLibrary();
        if (lib == null) return;
        lib.writePlainPrototypes(program, resolver.resolve(sourceFile, ".i"));
    }

    // ── Phase 3: Linking ──────────────────────────────────────────────────────

    /**
     * Link the compiled {@code .o} files into the final program.
     * The first file is the primary output; its parent directory is automatically added to the
     * library path so the linker can resolve it.
     *
     * @return the configured {@link Linker} after linking completes (e.g. to query
     *         {@code isExportLibrary()} for post-link decisions)
     */
    public Linker link(List<Path> objectFiles) {
        Path primaryOFile = objectFiles.get(0).toAbsolutePath();
        program.getOutputFileManager().setPrimaryCFile(primaryOFile);
        Path objectDir = objectFiles.get(0).getParent();
        if (objectDir != null) program.addLibraryPath(objectDir.toString());
        Linker linker = new Linker(program);
        linkerConfigurer.accept(linker);
        linker.link(objectFiles, program.getLibraryPaths());
        return linker;
    }

    // ── Convenience: all-in-one ───────────────────────────────────────────────

    /**
     * Run all three phases in sequence.
     * <p>Source files must be in <em>natural order</em> (entry point first, libraries last).
     * The method reverses the list internally for dependency-ordered compilation, then reverses
     * the resulting {@code .o} list back to entry-point-first order for linking.
     *
     * @param sourceFiles source files in natural order (entry point first)
     * @param defines     preprocessor defines to apply
     * @return the program, compiler, and linker after the full build
     */
    public BuildResult run(List<Path> sourceFiles, Map<String, String> defines) {
        List<Path> compileOrder = new ArrayList<>(sourceFiles);
        Collections.reverse(compileOrder);       // least-to-most-dependent
        initAotRegistry(compileOrder);
        List<Path> objectFiles = compileAll(compileOrder, defines);
        Collections.reverse(objectFiles);        // restore entry-point-first for link
        Linker linker = link(objectFiles);
        return new BuildResult(program, compiler, linker);
    }

    public Compiler getCompiler() { return compiler; }
    public Linker getLinker() { return linker; }
}

