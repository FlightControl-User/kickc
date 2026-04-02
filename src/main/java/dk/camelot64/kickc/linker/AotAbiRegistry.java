package dk.camelot64.kickc.linker;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registry of exported procedure ABIs loaded from library {@code .o} files at compile time.
 *
 * <p>Keyed by unqualified function name. Used during compile-time ABI discovery
 * (see [AOT-DISCOVERY-01]) to resolve imported function declarations against available
 * library exports before the compile loop runs.
 *
 * <p>If two libraries export the same unqualified name, {@link #register} throws a
 * {@link dk.camelot64.kickc.model.CompileError} (see [AOT-KNOWN-ISSUES]).
 *
 * <p>Part of the {@code Aot*} naming scope (see [AOT-NAMING-01]).
 */
public class AotAbiRegistry {

    private final Map<String, AotProcedureAbi> registry = new LinkedHashMap<>();

    /**
     * Registers an exported ABI under the given unqualified function name.
     *
     * @param name the unqualified function name
     * @param abi  the ABI descriptor
     * @throws dk.camelot64.kickc.model.CompileError if a different ABI is already registered
     *         under {@code name} (ambiguous export — see [AOT-KNOWN-ISSUES])
     */
    public void register(String name, AotProcedureAbi abi) {
        if (registry.containsKey(name)) {
            throw new dk.camelot64.kickc.model.CompileError(
                    "AOT ABI registry: ambiguous export — '" + name + "' is exported by more than one library.");
        }
        registry.put(name, abi);
    }

    /**
     * Looks up the ABI for the given unqualified function name.
     *
     * @param name the unqualified function name
     * @return the ABI descriptor, or {@link Optional#empty()} if not registered
     */
    public Optional<AotProcedureAbi> lookup(String name) {
        return Optional.ofNullable(registry.get(name));
    }

    /**
     * Returns {@code true} if the registry contains an ABI for the given name.
     *
     * @param name the unqualified function name
     */
    public boolean contains(String name) {
        return registry.containsKey(name);
    }

    /**
     * Returns the number of registered ABIs.
     */
    public int size() {
        return registry.size();
    }
}

