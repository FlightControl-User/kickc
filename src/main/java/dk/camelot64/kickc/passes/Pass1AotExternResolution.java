package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.linker.AotAbiRegistry;
import dk.camelot64.kickc.linker.AotAbiValidator;
import dk.camelot64.kickc.linker.AotProcedureAbi;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Pass 1 step that resolves consumer-side imported function declarations against the
 * loaded AOT ABI registry and writes the resolved ABI data into the matching
 * {@link Procedure} objects.
 *
 * <p>This pass implements the ABI-first import path described in [AOT-COMPILER-COMPAT-01]
 * and [AOT-EXTERN-01]. It runs after {@code Pass1AssertProcedureDefined} in the pass-1
 * sequence (see [AOT-EXTERN-01] — Target implementation (planned)).
 *
 * <p>The handoff from this pass to the rest of the compiler (passes 2–5) works as follows:
 * <ol>
 *   <li>{@code Pass0GenerateStatementSequence} parses the consumer source and creates
 *       {@link Procedure} objects for every visible declaration; imported procedures
 *       arrive with {@code isDeclaredExtern() == true}.</li>
 *   <li>This pass ({@code Pass1AotExternResolution}) looks up the matching
 *       {@link AotProcedureAbi} from {@link AotAbiRegistry} and writes the existing
 *       {@link Procedure} fields from the ABI data:
 *       <ul>
 *         <li>{@code setCallingConvention()} — from {@code calling_convention} at procedure root</li>
 *         <li>parameter register allocations — from {@code abi.params[].register}</li>
 *         <li>return register allocation — from {@code abi.returns.register}</li>
 *       </ul>
 *   </li>
 *   <li>After this pass, the {@link Procedure} is indistinguishable from one annotated via
 *       the legacy {@code .p} / {@code __lib_import} path — passes 2–5 are unchanged.</li>
 * </ol>
 *
 * <p>Enforces the single-prototype rule: each imported function name may have only one
 * visible prototype instance in the consumer compile (see [AOT-EXTERN-01]).
 *
 * <p>Part of the pass-1 sequence; the class name carries no {@code Aot} prefix because
 * it is a {@code Pass1*} pass step, but it is exclusively part of the AOT import path
 * (see [AOT-NAMING-01]).
 */
public class Pass1AotExternResolution extends Pass1Base {

    private final AotAbiRegistry abiRegistry;
    private final AotAbiValidator abiValidator;

    /**
     * Constructs a {@code Pass1AotExternResolution} step.
     *
     * @param program     the program being compiled
     * @param abiRegistry the registry of loaded library ABIs (populated before the compile loop)
     */
    public Pass1AotExternResolution(Program program, AotAbiRegistry abiRegistry) {
        super(program);
        this.abiRegistry = abiRegistry;
        this.abiValidator = new AotAbiValidator();
    }

    /**
     * Executes the ABI resolution step once.
     *
     * <p>Iterates all procedures in the current program scope. For each procedure that is
     * declared extern and not yet resolved via the legacy {@code __lib_import} path,
     * looks up the matching {@link AotProcedureAbi} in the registry,
     * validates signature compatibility, and writes the resolved ABI data into the
     * {@link Procedure} fields.
     *
     * <p>If the registry is empty (no {@code .o} files in the process list) the pass is
     * a no-op, preserving full backward compatibility with the legacy path.
     *
     * @return {@code false} — this step does not need to be repeated
     * @throws CompileError if a signature mismatch is detected for a procedure that
     *                      has a matching entry in the registry
     */
    @Override
    public boolean step() {
        if (abiRegistry == null || abiRegistry.size() == 0) {
            return false;
        }

        Collection<Procedure> allProcedures = getProgramScope().getAllProcedures(false);
        for (Procedure procedure : allProcedures) {
            // Only process extern declarations not already handled by the legacy __lib_import path
            if (!procedure.isDeclaredExtern()) continue;
            if (procedure.isAsmImportLibraryProcedure()) continue;

            String procName = procedure.getLocalName();
            Optional<AotProcedureAbi> abiOpt = abiRegistry.lookup(procName);
            if (abiOpt.isEmpty()) {
                // Not in registry — skip (may be resolved by other means or will fail at link time)
                continue;
            }

            AotProcedureAbi abi = abiOpt.get();

            // Validate signature compatibility before applying
            abiValidator.validate(procedure, abi);

            // Apply ABI fields to the Procedure
            applyAbiToProcedure(procedure, abi);
        }

        return false;
    }

    /**
     * Applies the resolved {@link AotProcedureAbi} data to the existing {@link Procedure} fields.
     *
     * <p>After this method returns the {@link Procedure} carries the same register allocations
     * that passes 2–5 already know how to process (see [AOT-COMPILER-COMPAT-01]).
     *
     * @param procedure the consumer-side extern procedure to update
     * @param abi       the resolved ABI from the library {@code .o}
     */
    private void applyAbiToProcedure(Procedure procedure, AotProcedureAbi abi) {
        // 1. Set calling convention
        String ccName = abi.getCallingConvention();
        if (ccName != null) {
            Procedure.CallingConvention cc = Procedure.CallingConvention.getCallingConvention("__" + ccName);
            if (cc != null) {
                procedure.setCallingConvention(cc);
            }
        }

        // 2. Mark as ASM import library procedure (so passes 2-5 handle it correctly)
        String libraryName = abi.getLibraryName() != null ? abi.getLibraryName() : procedure.getLocalName();
        procedure.setAsmImportLibrary(libraryName);
        dk.camelot64.kickc.asm.AsmImportLibrary asmImportLibrary =
                getProgram().addAsmImportLibrary(libraryName);
        getProgram().addAsmImportProcedure(asmImportLibrary,
                procedure.getCallingConvention(), procedure.getLocalName());

        // 3. Set hardcoded register on each parameter variable.
        //    Also mark each parameter as an ASM import library variable so that
        //    LiveRangeEquivalenceClass.hasImport() returns true, enabling the
        //    canCoalesceImport() guard in Pass4MemoryCoalesce to protect these
        //    ABI-bound variables from memory coalescing (AOT3).
        List<Variable> params = procedure.getParameters();
        List<AotProcedureAbi.AotRegisterBinding> abiParams = abi.getParams();
        for (int i = 0; i < params.size() && i < abiParams.size(); i++) {
            Variable param = params.get(i);
            AotProcedureAbi.AotRegisterBinding binding = abiParams.get(i);
            Registers.Register register = toCompilerRegister(binding);
            if (register != null) {
                param.setRegister(register);
            }
            // Propagate import-library identity to the variable so the coalescing
            // guard fires correctly in Pass4MemoryCoalesce.canCoalesceImport().
            param.setAsmImportLibrary(libraryName);
        }

        // 4. Set hardcoded register on the return variable (if non-void).
        //    Same import-library marking for the coalescing guard.
        AotProcedureAbi.AotRegisterBinding returnsBinding = abi.getReturns();
        if (returnsBinding != null) {
            Variable returnVar = procedure.getLocalVar("return");
            if (returnVar != null) {
                Registers.Register register = toCompilerRegister(returnsBinding);
                if (register != null) {
                    returnVar.setRegister(register);
                }
                returnVar.setAsmImportLibrary(libraryName);
            }
        }
    }

    /**
     * Converts an {@link AotProcedureAbi.AotRegisterBinding} to the corresponding
     * compiler {@link Registers.Register} instance.
     *
     * @param binding the ABI register binding
     * @return the compiler register, or {@code null} if the binding cannot be mapped
     */
    private static Registers.Register toCompilerRegister(AotProcedureAbi.AotRegisterBinding binding) {
        return switch (binding.getRegister()) {
            case A   -> Registers.getRegisterA();
            case X   -> Registers.getRegisterX();
            case Y   -> Registers.getRegisterY();
            case Z   -> Registers.getRegisterZ();
            case ZP  -> new Registers.RegisterZpMem(binding.getZpAddr(), binding.getSize(), true);
            case MEM -> new Registers.RegisterMainMem(null, binding.getSize(), null, false);
        };
    }
}

