package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.symbols.Procedure;

/**
 * Validates that a consumer-side imported {@link Procedure} declaration is compatible with
 * the library {@link AotProcedureAbi} loaded from the library {@code .o} file.
 *
 * <p>Checked at compile time, inside {@code Pass1AotExternResolution}, after
 * {@code Pass0GenerateStatementSequence} has created the consumer {@link Procedure} objects
 * (see [AOT-ABI-VALIDATION-01]).
 *
 * <p>Checks:
 * <ul>
 *   <li>Parameter count must match exactly.</li>
 *   <li>Parameter types must match (using {@code AsmFragmentBindings.getTypePrefix()} encoding).</li>
 *   <li>Return type must match.</li>
 *   <li>Calling convention must be compatible.</li>
 * </ul>
 *
 * <p>Error message patterns (see [AOT-ABI-VALIDATION-01]):
 * <pre>
 *   "ABI mismatch: imported function '%s' declares %d params, library exports %d"
 *   "ABI mismatch: imported function '%s' param '%s' type '%s' vs library '%s'"
 *   "ABI mismatch: imported function '%s' return type '%s' vs library '%s'"
 * </pre>
 *
 * <p>Part of the {@code Aot*} naming scope (see [AOT-NAMING-01]).
 */
public class AotAbiValidator {

    /**
     * Validates that the consumer-side imported {@code procedure} is compatible with
     * the library {@code abi}.
     *
     * <p>Throws {@link CompileError} on any mismatch.
     *
     * @param procedure the consumer-side imported procedure declaration
     * @param abi       the ABI loaded from the library {@code .o}
     * @throws CompileError if any aspect of the ABI does not match the declaration
     */
    public void validate(Procedure procedure, AotProcedureAbi abi) {
        // TODO(AOT2): Implement full param-count, param-type, return-type and
        //             calling-convention validation using AsmFragmentBindings.getTypePrefix().
        //             See [AOT-ABI-VALIDATION-01].
        throw new UnsupportedOperationException("AotAbiValidator.validate() — not yet implemented (AOT2)");
    }

    // ---------------------------------------------------------------------------
    // Internal helpers (planned for AOT2)
    // ---------------------------------------------------------------------------

    /**
     * Builds the type-signature string for an imported procedure using the
     * {@code AsmFragmentBindings.getTypePrefix()} encoding.
     *
     * <p>Format: {@code "returnType(param1Type,param2Type,...)"}.
     * Void return is encoded as {@code "vvo"}.
     *
     * @param procedure the procedure whose signature to encode
     * @return a compact type-signature string
     */
    static String buildTypeSignature(Procedure procedure) {
        // TODO(AOT2): Implement using AsmFragmentBindings.getTypePrefix() for each
        //             parameter and the return type. See [AOT-UNRESOLVED-01].
        throw new UnsupportedOperationException("AotAbiValidator.buildTypeSignature() — not yet implemented (AOT2)");
    }
}

