package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.fragment.signature.AsmFragmentBindings;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;

import java.util.List;

/**
 * Validates that a consumer-side {@link Procedure} declaration is compatible with
 * the ABI loaded from the library's {@code .o} file.
 *
 * <p>Checks performed:
 * <ol>
 *   <li>Parameter count must match.</li>
 *   <li>Each parameter type prefix must match (using {@link AsmFragmentBindings#getTypePrefix}).</li>
 *   <li>Return type (void vs non-void, and type prefix) must match.</li>
 * </ol>
 */
public class ProcedureAbiValidator {

    /**
     * Validates signature compatibility between the procedure declaration and the resolved ABI.
     *
     * @param procedure the consumer-side extern procedure
     * @param abi       the ABI loaded from the library {@code .o}
     * @throws CompileError if any mismatch is detected
     */
    public void validate(Procedure procedure, LinkProcedure.ProcedureAbi abi) {
        List<Variable> procParams = procedure.getParameters();
        List<LinkProcedure.ProcedureAbi.AbiBinding> abiParams = abi.getParams();

        // 1. Parameter count check
        if (procParams.size() != abiParams.size()) {
            throw new CompileError(
                    "ABI mismatch for procedure '" + procedure.getLocalName() + "': " +
                    "consumer declares " + procParams.size() + " params but library exports " +
                    abiParams.size() + " params");
        }

        // 2. Parameter type check
        for (int i = 0; i < procParams.size(); i++) {
            String procType = AsmFragmentBindings.getTypePrefix(procParams.get(i).getType());
            String abiType  = abiParams.get(i).getType();
            if (abiType != null && !procType.equals(abiType)) {
                throw new CompileError(
                        "ABI mismatch for procedure '" + procedure.getLocalName() + "': " +
                        "param " + i + " type mismatch: consumer uses '" + procType +
                        "' but library exports '" + abiType + "'");
            }
        }

        // 3. Return type check
        boolean procIsVoid = SymbolType.VOID.equals(procedure.getReturnType());
        boolean abiIsVoid  = abi.getReturns() == null;
        if (procIsVoid != abiIsVoid) {
            throw new CompileError(
                    "ABI mismatch for procedure '" + procedure.getLocalName() + "': " +
                    "return type mismatch: consumer is " + (procIsVoid ? "void" : "non-void") +
                    " but library exports " + (abiIsVoid ? "void" : "non-void"));
        }
        if (!procIsVoid && !abiIsVoid) {
            String procReturnType = AsmFragmentBindings.getTypePrefix(procedure.getReturnType());
            String abiReturnType  = abi.getReturns().getType();
            if (abiReturnType != null && !procReturnType.equals(abiReturnType)) {
                throw new CompileError(
                        "ABI mismatch for procedure '" + procedure.getLocalName() + "': " +
                        "return type mismatch: consumer uses '" + procReturnType +
                        "' but library exports '" + abiReturnType + "'");
            }
        }
    }

    /**
     * Builds a compact type signature string for the procedure in the form
     * {@code return_type(param_type1,param_type2,...)} using the
     * {@link AsmFragmentBindings#getTypePrefix} encoding.
     *
     * @param procedure the procedure
     * @return the compact type signature string
     */
    public static String buildTypeSignature(Procedure procedure) {
        StringBuilder sig = new StringBuilder();
        sig.append(AsmFragmentBindings.getTypePrefix(procedure.getReturnType()));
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
