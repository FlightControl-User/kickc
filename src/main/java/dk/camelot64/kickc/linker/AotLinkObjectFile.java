package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.Program;

import javax.json.JsonObject;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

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
     * <p>Called by {@code KickC.loadAotLibAbis()} before the compile loop to pre-populate
     * the {@link AotAbiRegistry} (see [AOT-DISCOVERY-01]).
     *
     * @return map from unqualified function name to its {@link AotProcedureAbi}; only
     *         exported procedures (with an {@code abi} block) are included
     */
    public Map<String, AotProcedureAbi> parseExportedAbis() {
        // TODO(AOT1): Read the object file JSON, iterate procedures, parse only those
        //   with exported=true and an abi block, return the resulting map.
        //   See [AOT-DISCOVERY-01].
        throw new UnsupportedOperationException("AotLinkObjectFile.parseExportedAbis() — not yet implemented (AOT1)");
    }

    /**
     * Reads an {@code abi} JSON object back into an {@link AotProcedureAbi}.
     *
     * <p>See [AOT-ABI-DESCRIPTOR-01] — Target implementation (planned).
     *
     * @param jsonAbi the {@code abi} JSON object from the procedure record
     * @return the parsed ABI descriptor
     */
    public AotProcedureAbi parseAotAbi(JsonObject jsonAbi) {
        // TODO(AOT1): Parse calling_convention (from procedure root, passed separately),
        //   params[], and optional returns using the register enum rules.
        //   ZP bindings require zp_addr; MEM bindings require mem_ref.
        //   See [AOT-ABI-DESCRIPTOR-01].
        throw new UnsupportedOperationException("AotLinkObjectFile.parseAotAbi() — not yet implemented (AOT1)");
    }

    /**
     * Parses the {@code unresolved_externs} top-level array from the object file.
     *
     * <p>See [AOT-UNRESOLVED-01].
     *
     * @return list of unresolved imported-function entries
     */
    public List<LinkObjectFile.UnresolvedExtern> parseAotUnresolvedExterns() {
        // TODO(AOT1): Parse the unresolved_externs JSON array.
        //   Migration-safe: return empty list if section absent.
        //   See [AOT-UNRESOLVED-01].
        throw new UnsupportedOperationException("AotLinkObjectFile.parseAotUnresolvedExterns() — not yet implemented (AOT1)");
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

