package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.Program;

import java.nio.file.Path;
import java.util.*;

/**
 * Registry of ABI descriptors loaded from pre-built {@code .o} object files.
 * Populated before the compile loop starts and updated after each new {@code .o} is written.
 *
 * <p>Entries are keyed by unqualified procedure name (without library prefix).
 * The registry is consulted during {@code Pass0GenerateStatementSequence} to
 * configure extern procedure declarations (see [AOT-EXTERN-01]).
 */
public class AbiRegistry {

    private final Map<String, ProcedureAbi> registry;

    public AbiRegistry() {
        this.registry = new LinkedHashMap<>();
    }

    private AbiRegistry(Map<String, ProcedureAbi> registry) {
        this.registry = new LinkedHashMap<>(registry);
    }

    /**
     * Returns the {@link ProcedureAbi} for the given procedure name, if present.
     *
     * @param procedureName unqualified procedure name
     * @return an Optional containing the ABI, or empty if not found
     */
    public Optional<ProcedureAbi> lookup(String procedureName) {
        return Optional.ofNullable(registry.get(procedureName));
    }

    /**
     * Returns {@code true} if the registry contains no ABI entries.
     */
    public boolean isEmpty() {
        return registry.isEmpty();
    }

    /**
     * Merges new ABI entries from a freshly compiled or loaded object file.
     * Entries from {@code newAbis} overwrite existing entries with the same name.
     *
     * @param newAbis map from procedure name to {@link LinkProcedure.JsonAbi}
     */
    public void merge(Map<String, LinkProcedure.JsonAbi> newAbis) {
        for (Map.Entry<String, LinkProcedure.JsonAbi> entry : newAbis.entrySet()) {
            registry.put(entry.getKey(), toProcedureAbi(entry.getValue()));
        }
    }

    /**
     * Creates an {@code AbiRegistry} pre-populated from a map of
     * {@link LinkProcedure.JsonAbi} objects (as returned by
     * {@link LinkObjectFile#parseExportedAbis()}).
     *
     * @param abis the source map
     * @return the populated registry
     */
    // ── Factory / load ────────────────────────────────────────────────────────

    /**
     * Loads exported ABI descriptors from all pre-built {@code .o} files in {@code sourceFiles}
     * and returns an {@link AbiRegistry} pre-populated with the results.
     *
     * <p>Non-{@code .o} files are silently skipped.
     *
     * @param sourceFiles the source/object file list for the build
     * @param program     the program context (used by {@link LinkObjectFile})
     * @return the populated registry; never {@code null}
     */
    public static AbiRegistry fromObjectFiles(List<Path> sourceFiles, Program program) {
        AbiRegistry reg = new AbiRegistry();
        for (Path sourceFile : sourceFiles) {
            if (!sourceFile.getFileName().toString().endsWith(".o")) continue;
            Map<String, LinkProcedure.JsonAbi> abis =
                    new LinkObjectFile(program, sourceFile).parseExportedAbis();
            if (!abis.isEmpty()) reg.merge(abis);
        }
        return reg;
    }

    /**
     * Adds exported ABI descriptors from a freshly compiled {@code .o} file into this registry.
     *
     * <p>Called after each source file is compiled so that subsequent compilations in the
     * same build can see the newly exported ABIs [AOT-EXTERN-01].
     *
     * @param program        the program context (used by {@link LinkObjectFile})
     * @param objectFilePath the path to the freshly written {@code .o} file
     */
    public void addFromObjectFile(Program program, Path objectFilePath) {
        Map<String, LinkProcedure.JsonAbi> abis =
                new LinkObjectFile(program, objectFilePath).parseExportedAbis();
        if (!abis.isEmpty()) merge(abis);
    }

    public static AbiRegistry fromProcedureAbis(Map<String, LinkProcedure.JsonAbi> abis) {
        AbiRegistry reg = new AbiRegistry();
        reg.merge(abis);
        return reg;
    }

    // ── Conversion helpers ───────────────────────────────────────────────────

    private static ProcedureAbi toProcedureAbi(LinkProcedure.JsonAbi abi) {
        List<ProcedureAbi.RegisterBinding> params = new ArrayList<>();
        for (LinkProcedure.JsonAbi.Binding binding : abi.getParams()) {
            ProcedureAbi.RegisterBinding converted = toBinding(binding);
            if (converted != null) params.add(converted);
        }
        ProcedureAbi.RegisterBinding returns = null;
        if (abi.getReturns() != null) {
            returns = toBinding(abi.getReturns());
        }
        return new ProcedureAbi(abi.getCallingConvention(), abi.getLibraryName(), params, returns);
    }

    private static ProcedureAbi.RegisterBinding toBinding(LinkProcedure.JsonAbi.Binding binding) {
        if (binding.getRegister() == null) return null;
        ProcedureAbi.RegisterType regType = switch (binding.getRegister().toUpperCase(Locale.ENGLISH)) {
            case "A"   -> ProcedureAbi.RegisterType.A;
            case "X"   -> ProcedureAbi.RegisterType.X;
            case "Y"   -> ProcedureAbi.RegisterType.Y;
            case "Z"   -> ProcedureAbi.RegisterType.Z;
            case "ZP"  -> ProcedureAbi.RegisterType.ZP;
            case "MEM" -> ProcedureAbi.RegisterType.MEM;
            default    -> null;
        };
        if (regType == null) return null;
        int zpAddr = binding.getZpAddr() != null ? binding.getZpAddr() : 0;
        return new ProcedureAbi.RegisterBinding(regType, zpAddr, binding.getSize());
    }
}

