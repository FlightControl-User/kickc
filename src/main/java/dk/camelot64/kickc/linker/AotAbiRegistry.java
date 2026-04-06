package dk.camelot64.kickc.linker;

import java.util.*;

/**
 * Registry of AOT ABI descriptors loaded from pre-built {@code .o} object files.
 * Populated by {@link AotLinker#loadAotLibAbis} before the compile loop starts.
 *
 * <p>Entries are keyed by unqualified procedure name (without library prefix).
 * The registry is consulted during {@code Pass0GenerateStatementSequence} to
 * configure extern procedure declarations (see [AOT-EXTERN-01]).
 */
public class AotAbiRegistry {

    private final Map<String, AotProcedureAbi> registry;

    public AotAbiRegistry() {
        this.registry = new LinkedHashMap<>();
    }

    private AotAbiRegistry(Map<String, AotProcedureAbi> registry) {
        this.registry = new LinkedHashMap<>(registry);
    }

    /**
     * Returns the {@link AotProcedureAbi} for the given procedure name, if present.
     *
     * @param procedureName unqualified procedure name
     * @return an Optional containing the ABI, or empty if not found
     */
    public Optional<AotProcedureAbi> lookup(String procedureName) {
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
     * @param newAbis map from procedure name to {@link LinkProcedure.ProcedureAbi}
     */
    public void merge(Map<String, LinkProcedure.ProcedureAbi> newAbis) {
        for (Map.Entry<String, LinkProcedure.ProcedureAbi> entry : newAbis.entrySet()) {
            registry.put(entry.getKey(), toAotProcedureAbi(entry.getValue()));
        }
    }

    /**
     * Creates an {@code AotAbiRegistry} pre-populated from a map of
     * {@link LinkProcedure.ProcedureAbi} objects (as returned by
     * {@link LinkObjectFile#parseExportedAbis()}).
     *
     * @param abis the source map
     * @return the populated registry
     */
    public static AotAbiRegistry fromProcedureAbis(Map<String, LinkProcedure.ProcedureAbi> abis) {
        AotAbiRegistry reg = new AotAbiRegistry();
        reg.merge(abis);
        return reg;
    }

    // ── Conversion helpers ───────────────────────────────────────────────────

    private static AotProcedureAbi toAotProcedureAbi(LinkProcedure.ProcedureAbi abi) {
        List<AotProcedureAbi.AotRegisterBinding> params = new ArrayList<>();
        for (LinkProcedure.ProcedureAbi.AbiBinding binding : abi.getParams()) {
            AotProcedureAbi.AotRegisterBinding converted = toAotBinding(binding);
            if (converted != null) params.add(converted);
        }
        AotProcedureAbi.AotRegisterBinding returns = null;
        if (abi.getReturns() != null) {
            returns = toAotBinding(abi.getReturns());
        }
        return new AotProcedureAbi(abi.getCallingConvention(), abi.getLibraryName(), params, returns);
    }

    private static AotProcedureAbi.AotRegisterBinding toAotBinding(LinkProcedure.ProcedureAbi.AbiBinding binding) {
        if (binding.getRegister() == null) return null;
        AotProcedureAbi.RegisterType regType = switch (binding.getRegister().toUpperCase(Locale.ENGLISH)) {
            case "A"   -> AotProcedureAbi.RegisterType.A;
            case "X"   -> AotProcedureAbi.RegisterType.X;
            case "Y"   -> AotProcedureAbi.RegisterType.Y;
            case "Z"   -> AotProcedureAbi.RegisterType.Z;
            case "ZP"  -> AotProcedureAbi.RegisterType.ZP;
            case "MEM" -> AotProcedureAbi.RegisterType.MEM;
            default    -> null;
        };
        if (regType == null) return null;
        int zpAddr = binding.getZpAddr() != null ? binding.getZpAddr() : 0;
        return new AotProcedureAbi.AotRegisterBinding(regType, zpAddr, binding.getSize());
    }
}

