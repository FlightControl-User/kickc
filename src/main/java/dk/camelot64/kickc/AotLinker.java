package dk.camelot64.kickc;

import dk.camelot64.kickc.linker.AotAbiRegistry;
import dk.camelot64.kickc.linker.AotLinkObjectFile;
import dk.camelot64.kickc.linker.AotProcedureAbi;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * AOT Linker — loads, allocates, and stitches AOT {@code .o} files into a final program.
 *
 * <p>Implements the AOT link phase described in [AOT-LINK-PHASE-01]:
 * <ol>
 *   <li>Load all {@code .o} files.</li>
 *   <li>Parse procedures, globals, call graph, resources, and ABI metadata.</li>
 *   <li>Allocate final ZP addresses using call-graph-aware logic
 *       ({@link #allocateProceduresZeroPages()}).</li>
 *   <li>Remap ABI ZP addresses alongside {@code local.fields[]} ZP bindings using the
 *       unified old→new ZP mapping (see [AOT-ZP-ALLOC-01]).</li>
 *   <li>Validate that all unresolved imported functions are satisfied
 *       ({@link #validateUnresolvedExterns()}).</li>
 *   <li>Stitch the frozen assembly into the final output program.</li>
 * </ol>
 *
 * <p>The linker does <em>not</em> recompile procedures and does <em>not</em> perform a general
 * call-site marshaling pass. It performs mapping and composition only.
 *
 * <p>Selective inclusion is preserved: supplying a full library {@code .o} does not force all
 * exported procedures into the linked output — only those reachable from the selected roots
 * through the call graph are included.
 *
 * <p>This is the {@code Aot*}-prefix counterpart to the transitional {@link Linker} class
 * (see [AOT-NAMING-01], [AOT-MIGRATION-01]).
 */
public class AotLinker {

    private final Program program;

    /**
     * Constructs an {@code AotLinker} instance.
     *
     * @param program the program context used for error reporting and configuration
     */
    public AotLinker(Program program) {
        this.program = program;
    }

    // ---------------------------------------------------------------------------
    // Public entry point
    // ---------------------------------------------------------------------------

    /**
     * Executes the complete AOT link phase for the given list of {@code .o} files.
     *
     * <p>See [AOT-LINK-PHASE-01].
     *
     * @param objectFiles ordered list of {@code .o} file paths to link
     * @throws CompileError on any link-time error (missing extern, ambiguous extern, ZP overflow…)
     */
    public void linkFiles(List<Path> objectFiles) {
        // TODO(AOT4): Implement full link phase:
        //   1. Load all .o files via AotLinkObjectFile.
        //   2. Parse procedures, globals, call graph, resources, and ABI metadata.
        //   3. allocateProceduresZeroPages() — call-graph-aware ZP assignment.
        //   4. Remap ABI zp_addr fields alongside local.fields[] ZP bindings.
        //   5. validateUnresolvedExterns() — cross-object extern validation.
        //   6. Stitch frozen ASM into final output.
        //   See [AOT-LINK-PHASE-01].
        throw new UnsupportedOperationException("AotLinker.linkFiles() — not yet implemented (AOT4)");
    }

    // ---------------------------------------------------------------------------
    // ZP allocation
    // ---------------------------------------------------------------------------

    /**
     * Walks the call graph and assigns final ZP addresses to all procedures.
     *
     * <p>Procedures that are never live simultaneously (non-overlapping call paths) may share
     * ZP addresses. The same old→new ZP remap is applied to both ABI {@code zp_addr} fields
     * and {@code local.fields[]} ZP bindings (see [AOT-ZP-ALLOC-01]).
     *
     * <p>{@code MEM} bindings are <em>not</em> remapped.
     */
    public void allocateProceduresZeroPages() {
        // TODO(AOT4): Implement call-graph-aware ZP allocation, reusing the proven algorithm
        //   from the existing Linker.allocateProceduresZeroPages() path.
        //   Apply the resulting old→new mapping to both ABI zp_addr fields and
        //   local.fields[] ZP bindings. MEM bindings pass through unchanged.
        //   See [AOT-ZP-ALLOC-01], [AOT-LINK-PHASE-01].
        throw new UnsupportedOperationException("AotLinker.allocateProceduresZeroPages() — not yet implemented (AOT4)");
    }

    // ---------------------------------------------------------------------------
    // Extern validation
    // ---------------------------------------------------------------------------

    /**
     * Validates that every {@code unresolved_externs} entry across all loaded {@code .o} files
     * is satisfied by exactly one exported function in the loaded libraries.
     *
     * <p>Missing or ambiguous resolutions are link-time errors (see [AOT-UNRESOLVED-01],
     * [AOT-LINK-PHASE-01]).
     *
     * @throws CompileError if any unresolved extern is missing or matched by more than one export
     */
    public void validateUnresolvedExterns() {
        // TODO(AOT4): Iterate all unresolved_externs from all consumer .o files.
        //   For each entry, verify exactly one loaded library exports a matching function name.
        //   Use the type_signature for diagnostic cross-checking.
        //   See [AOT-UNRESOLVED-01].
        throw new UnsupportedOperationException("AotLinker.validateUnresolvedExterns() — not yet implemented (AOT4)");
    }

    // ---------------------------------------------------------------------------
    // Compile-time ABI loading (called from KickC before the compile loop)
    // ---------------------------------------------------------------------------

    /**
     * Scans the given list of process files for {@code .o} entries, loads each one via
     * {@link AotLinkObjectFile#parseExportedAbis()}, and registers the resulting ABIs into
     * {@code registry}.
     *
     * <p>Called by {@code KickC.loadAotLibAbis()} before the compile loop (see [AOT-DISCOVERY-01]).
     *
     * @param processFiles the ordered list of files passed to the KickC invocation
     * @param registry     the registry to populate with loaded ABIs
     */
    public static void loadAotLibAbis(List<Path> processFiles, AotAbiRegistry registry) {
        // TODO(AOT2): Iterate processFiles; for each entry whose name ends with ".o",
        //   create an AotLinkObjectFile, call parseExportedAbis(), and register each
        //   ABI in the registry.
        //   If the .o is not yet present (in-run build order), skip silently — the linker
        //   will catch unresolved references later.
        //   See [AOT-DISCOVERY-01].
        throw new UnsupportedOperationException("AotLinker.loadAotLibAbis() — not yet implemented (AOT2)");
    }
}

