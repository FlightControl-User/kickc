package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.SourceLoader;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;

import javax.json.*;
import javax.json.stream.JsonParsingException;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.LinkedHashMap;

/**
 * AOT object-file serialiser/deserialiser.
 *
 * <p>Produces and consumes the AOT {@code .o} JSON format described in [AOT-FORMAT-01] and
 * [AOT-FORMAT-02]. This is the {@code Aot*}-prefix counterpart to the transitional
 * {@link LinkObjectFile} class, which continues to serve the legacy link path during
 * the migration window (see [AOT-MIGRATION-01]).
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>{@link #generateAotObjectFile} — write a complete AOT {@code .o} file after pass 5.</li>
 *   <li>{@link #parseExportedAbis} — lightweight compile-time read of only the
 *       {@code procedures}/{@code abi} sections (see [AOT-DISCOVERY-01]).</li>
 *   <li>{@link #parseAotAbi} — read a full {@code abi} block into an {@link AotProcedureAbi}.</li>
 *   <li>{@link #getAotRegisterBinding} — convert a compiler register allocation to the
 *       {@code register} enum value plus optional {@code zp_addr}/{@code mem_ref}.</li>
 *   <li>{@link #getRegisterSize} — extract the byte size from a
 *       {@link dk.camelot64.kickc.model.Registers.Register}.</li>
 * </ul>
 *
 * <p>Schema changes introduced by AOT1 (see [AOT-CHANGES-01]):
 * <ul>
 *   <li>{@code calling_convention} at procedure root (not inside {@code abi}).</li>
 *   <li>Per-procedure {@code abi} block for exported procedures.</li>
 *   <li>{@code local} section (replacing {@code zp}) as an object with a {@code fields[]} array.</li>
 *   <li>Top-level {@code unresolved_externs} array.</li>
 * </ul>
 *
 * <p>Part of the {@code Aot*} naming scope (see [AOT-NAMING-01]).
 */
public class AotLinkObjectFile extends LinkBase {

    /** The path to the AOT object file. */
    private final Path objectFile;

    /**
     * Constructs an {@code AotLinkObjectFile} instance.
     *
     * @param program    the program being compiled or linked
     * @param objectFile path to the {@code .o} file
     */
    public AotLinkObjectFile(Program program, Path objectFile) {
        super(program);
        this.objectFile = objectFile;
    }

    // ---------------------------------------------------------------------------
    // Write path
    // ---------------------------------------------------------------------------

    /**
     * Generates a complete AOT {@code .o} file after pass 5.
     *
     * <p>Writes all sections defined in [AOT-FORMAT-01]:
     * {@code target_platform}, {@code library}, {@code asm_upstart}, {@code zp_reserved},
     * {@code call_graph}, {@code globals}, {@code procedures} (with {@code abi} and
     * {@code local}), {@code resources}, and {@code unresolved_externs}.
     *
     * <p>See [AOT-FORMAT-01], [AOT-FORMAT-02], [AOT-ABI-DESCRIPTOR-01].
     *
     * @param asm the assembled output from pass 5
     */
    public void generateAotObjectFile(dk.camelot64.kickc.asm.AsmProgram asm) {
        // TODO(AOT1): Implement full AOT .o write path including:
        //   - calling_convention at procedure root
        //   - abi block for exported procedures (via jsonProcedureAotAbi)
        //   - local.fields[] replacing zp.zp_fields
        //   - top-level unresolved_externs
        //   See [AOT-FORMAT-01], [AOT-FORMAT-02], [AOT-ABI-DESCRIPTOR-01], [AOT-UNRESOLVED-01].
        throw new UnsupportedOperationException("AotLinkObjectFile.generateAotObjectFile() — not yet implemented (AOT1)");
    }

    /**
     * Writes the {@code abi} JSON block and {@code calling_convention} at the procedure root.
     *
     * <p>See [AOT-ABI-DESCRIPTOR-01] — Target implementation (planned).
     *
     * @param procedure the procedure to describe
     * @return a JSON object builder containing {@code calling_convention} and {@code abi}
     */
    public javax.json.JsonObjectBuilder jsonProcedureAotAbi(dk.camelot64.kickc.model.symbols.Procedure procedure) {
        // TODO(AOT1): Write calling_convention at root, then abi.params[] and abi.returns
        //   using getAotRegisterBinding() and getRegisterSize().
        //   See [AOT-ABI-DESCRIPTOR-01].
        throw new UnsupportedOperationException("AotLinkObjectFile.jsonProcedureAotAbi() — not yet implemented (AOT1)");
    }

    /**
     * Converts a compiler register allocation to the {@code register} enum value plus
     * optional {@code zp_addr} or {@code mem_ref} fields.
     *
     * <p>See [AOT-ABI-DESCRIPTOR-01] — Register Enum and Binding Rules.
     *
     * @param register the compiler register allocation
     * @return an {@link AotProcedureAbi.AotRegisterBinding} with kind, size, and payload
     */
    public AotProcedureAbi.AotRegisterBinding getAotRegisterBinding(dk.camelot64.kickc.model.Registers.Register register) {
        // TODO(AOT1): Map RegisterType → RegisterKind enum;
        //   extract zp_addr for ZP_MEM, mem_ref for MA_MEM.
        //   See [AOT-ABI-DESCRIPTOR-01].
        throw new UnsupportedOperationException("AotLinkObjectFile.getAotRegisterBinding() — not yet implemented (AOT1)");
    }

    /**
     * Extracts the byte size from a {@link dk.camelot64.kickc.model.Registers.Register}.
     *
     * <p>See [AOT-ABI-DESCRIPTOR-01] — Size and Type Fields.
     *
     * @param register the register whose byte size to extract
     * @return byte count (1, 2, or 4)
     */
    public int getRegisterSize(dk.camelot64.kickc.model.Registers.Register register) {
        // TODO(AOT1): Return register.getBytes() or derive from RegisterType.
        //   See [AOT-ABI-DESCRIPTOR-01].
        throw new UnsupportedOperationException("AotLinkObjectFile.getRegisterSize() — not yet implemented (AOT1)");
    }

    // ---------------------------------------------------------------------------
    // Read path
    // ---------------------------------------------------------------------------

    /**
     * Lightweight compile-time read: loads only the {@code procedures}/{@code abi} sections
     * from the object file and returns the exported ABIs indexed by function name.
     *
     * <p>Called by {@code AotLinker.loadAotLibAbis()} before the compile loop to pre-populate
     * the {@link AotAbiRegistry} (see [AOT-DISCOVERY-01]).
     *
     * @return map from unqualified function name to its {@link AotProcedureAbi}; only
     *         exported procedures (with an {@code abi} block) are included
     */
    public Map<String, AotProcedureAbi> parseExportedAbis() {
        Map<String, AotProcedureAbi> result = new LinkedHashMap<>();
        try {
            File objectFileFound = SourceLoader.loadFile(objectFile.toFile().toString(), null, null);
            if (objectFileFound == null) {
                return result;
            }
            JsonObject jsonRoot;
            try (JsonReader reader = Json.createReader(new BufferedInputStream(new FileInputStream(objectFileFound)))) {
                jsonRoot = reader.readObject();
            }

            // Read optional library name from the top-level "library" field
            String libraryName = jsonRoot.getString("library", null);

            JsonObject jsonProcedures = jsonRoot.getJsonObject("procedures");
            if (jsonProcedures == null) return result;

            for (String procedureName : jsonProcedures.keySet()) {
                JsonObject jsonProc = jsonProcedures.getJsonObject(procedureName);
                boolean exported = jsonProc.getBoolean("exported", false);
                if (!exported) continue;
                if (!jsonProc.containsKey("abi") || jsonProc.isNull("abi")) continue;

                String callingConvention = jsonProc.getString("calling_convention", null);
                JsonObject jsonAbi = jsonProc.getJsonObject("abi");
                AotProcedureAbi abi = parseAotAbi(jsonAbi, callingConvention, libraryName);
                result.put(procedureName, abi);
            }
            return result;
        } catch (IOException | CompileError | JsonParsingException e) {
            throw new CompileError("Error reading AOT object file " + objectFile + ": " + e.getMessage());
        }
    }

    /**
     * Reads an {@code abi} JSON object back into an {@link AotProcedureAbi}.
     *
     * <p>See [AOT-ABI-DESCRIPTOR-01].
     *
     * @param jsonAbi           the {@code abi} JSON object from the procedure record
     * @param callingConvention the calling convention string from the procedure root (may be null)
     * @param libraryName       the library name from the .o file's top-level {@code library} field (may be null)
     * @return the parsed ABI descriptor
     */
    public AotProcedureAbi parseAotAbi(JsonObject jsonAbi, String callingConvention, String libraryName) {
        List<AotProcedureAbi.AotRegisterBinding> params = new ArrayList<>();
        JsonArray jsonParams = jsonAbi.getJsonArray("params");
        if (jsonParams != null) {
            for (int i = 0; i < jsonParams.size(); i++) {
                params.add(parseAotBinding(jsonParams.getJsonObject(i)));
            }
        }
        AotProcedureAbi.AotRegisterBinding returns = null;
        if (jsonAbi.containsKey("returns") && !jsonAbi.isNull("returns")) {
            returns = parseAotBinding(jsonAbi.getJsonObject("returns"));
        }
        return new AotProcedureAbi(callingConvention, params, returns, libraryName);
    }

    /**
     * Reads an {@code abi} JSON object back into an {@link AotProcedureAbi} (no library name).
     *
     * @param jsonAbi           the {@code abi} JSON object from the procedure record
     * @return the parsed ABI descriptor
     */
    public AotProcedureAbi parseAotAbi(JsonObject jsonAbi) {
        return parseAotAbi(jsonAbi, null, null);
    }

    /**
     * Parses a single ABI register binding JSON object into an {@link AotProcedureAbi.AotRegisterBinding}.
     */
    private AotProcedureAbi.AotRegisterBinding parseAotBinding(JsonObject jsonBinding) {
        String name = jsonBinding.getString("name", null);
        String type = jsonBinding.getString("type", null);
        String registerStr = jsonBinding.getString("register", null);
        int size = jsonBinding.getInt("size", 1);
        AotProcedureAbi.RegisterKind kind = parseRegisterKind(registerStr);
        Integer zpAddr = jsonBinding.containsKey("zp_addr") ? jsonBinding.getInt("zp_addr") : null;
        String memRef = jsonBinding.getString("mem_ref", null);
        return new AotProcedureAbi.AotRegisterBinding(name, type, kind, size, zpAddr, memRef);
    }

    /**
     * Maps a JSON {@code register} string to its {@link AotProcedureAbi.RegisterKind} enum value.
     */
    private AotProcedureAbi.RegisterKind parseRegisterKind(String registerStr) {
        if (registerStr == null)
            throw new CompileError("AOT ABI binding is missing 'register' field");
        return switch (registerStr.toUpperCase(java.util.Locale.ENGLISH)) {
            case "A"   -> AotProcedureAbi.RegisterKind.A;
            case "X"   -> AotProcedureAbi.RegisterKind.X;
            case "Y"   -> AotProcedureAbi.RegisterKind.Y;
            case "Z"   -> AotProcedureAbi.RegisterKind.Z;
            case "ZP"  -> AotProcedureAbi.RegisterKind.ZP;
            case "MEM" -> AotProcedureAbi.RegisterKind.MEM;
            default    -> throw new CompileError("Unknown AOT ABI register kind: " + registerStr);
        };
    }

    /**
     * Parses the {@code unresolved_externs} top-level array from the object file.
     *
     * <p>See [AOT-UNRESOLVED-01].
     *
     * @return list of unresolved imported-function entries; empty if section is absent
     */
    public List<LinkObjectFile.UnresolvedExtern> parseAotUnresolvedExterns() {
        List<LinkObjectFile.UnresolvedExtern> result = new ArrayList<>();
        try {
            File objectFileFound = SourceLoader.loadFile(objectFile.toFile().toString(), null, null);
            if (objectFileFound == null) return result;
            JsonObject jsonRoot;
            try (JsonReader reader = Json.createReader(new BufferedInputStream(new FileInputStream(objectFileFound)))) {
                jsonRoot = reader.readObject();
            }
            JsonArray jsonArray = jsonRoot.getJsonArray("unresolved_externs");
            if (jsonArray == null) return result;
            for (int i = 0; i < jsonArray.size(); i++) {
                JsonObject entry = jsonArray.getJsonObject(i);
                result.add(new LinkObjectFile.UnresolvedExtern(
                        entry.getString("name"),
                        entry.getString("type_signature", null)));
            }
            return result;
        } catch (IOException | CompileError | JsonParsingException e) {
            throw new CompileError("Error reading AOT unresolved externs from " + objectFile + ": " + e.getMessage());
        }
    }

    /**
     * Returns the object file path.
     *
     * @return path to the {@code .o} file
     */
    public Path getObjectFile() {
        return objectFile;
    }
}

