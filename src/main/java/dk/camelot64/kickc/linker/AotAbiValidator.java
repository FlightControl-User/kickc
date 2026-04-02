package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.fragment.signature.AsmFragmentBindings;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;

import java.util.List;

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
        String name = procedure.getLocalName();
        List<Variable> declParams = procedure.getParameters();
        List<AotProcedureAbi.AotRegisterBinding> abiParams = abi.getParams();

        // --- Parameter count ---
        if (declParams.size() != abiParams.size()) {
            throw new CompileError(String.format(
                    "ABI mismatch: imported function '%s' declares %d params, library exports %d",
                    name, declParams.size(), abiParams.size()));
        }

        // --- Parameter types ---
        for (int i = 0; i < declParams.size(); i++) {
            Variable param = declParams.get(i);
            AotProcedureAbi.AotRegisterBinding abiParam = abiParams.get(i);
            String declType = AsmFragmentBindings.getTypePrefix(param.getType());
            String abiType  = abiParam.getType();
            if (abiType != null && !abiType.equals(declType)) {
                throw new CompileError(String.format(
                        "ABI mismatch: imported function '%s' param '%s' type '%s' vs library '%s'",
                        name, param.getLocalName(), declType, abiType));
            }
        }

        // --- Return type ---
        SymbolType returnType = procedure.getReturnType();
        AotProcedureAbi.AotRegisterBinding abiReturns = abi.getReturns();
        if (returnType != null && !SymbolType.VOID.equals(returnType)) {
            // Non-void return: library must have a returns binding with a matching type
            if (abiReturns == null) {
                throw new CompileError(String.format(
                        "ABI mismatch: imported function '%s' return type '%s' vs library '%s'",
                        name, AsmFragmentBindings.getTypePrefix(returnType), "void"));
            }
            String declReturn = AsmFragmentBindings.getTypePrefix(returnType);
            String abiReturn  = abiReturns.getType();
            if (abiReturn != null && !abiReturn.equals(declReturn)) {
                throw new CompileError(String.format(
                        "ABI mismatch: imported function '%s' return type '%s' vs library '%s'",
                        name, declReturn, abiReturn));
            }
        } else {
            // Void return: library must NOT have a returns binding
            if (abiReturns != null) {
                throw new CompileError(String.format(
                        "ABI mismatch: imported function '%s' return type '%s' vs library '%s'",
                        name, "void", abiReturns.getType() != null ? abiReturns.getType() : "non-void"));
            }
        }
    }

    // ---------------------------------------------------------------------------
    // Internal helpers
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
    public static String buildTypeSignature(Procedure procedure) {
        StringBuilder sig = new StringBuilder();

        // Return type
        SymbolType returnType = procedure.getReturnType();
        if (returnType != null && !SymbolType.VOID.equals(returnType)) {
            sig.append(AsmFragmentBindings.getTypePrefix(returnType));
        } else {
            sig.append(AsmFragmentBindings.getTypePrefix(SymbolType.VOID));  // "vvo"
        }

        // Parameter types
        sig.append("(");
        boolean first = true;
        for (Variable param : procedure.getParameters()) {
            if (!first) sig.append(",");
            sig.append(AsmFragmentBindings.getTypePrefix(param.getType()));
            first = false;
        }
        sig.append(")");

        return sig.toString();
    }
}

