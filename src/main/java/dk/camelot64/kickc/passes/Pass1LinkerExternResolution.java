package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.linker.LinkProcedure;
import dk.camelot64.kickc.linker.ProcedureAbiValidator;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Pass 1 step that resolves consumer-side imported function declarations against the
 * loaded ABI registry and writes the resolved ABI data into the matching
 * {@link Procedure} objects.
 *
 * <p>This pass implements the ABI-first import path. It runs <em>before</em>
 * {@code Pass1AssertProcedureDefined} in the pass-1 sequence so that extern flags are
 * fully set before the assert checks for missing procedure bodies.
 *
 * <p>The handoff from this pass to the rest of the compiler (passes 2–5) works as follows:
 * <ol>
 *   <li>{@code Pass0GenerateStatementSequence} parses the consumer source and creates
 *       {@link Procedure} objects for every visible declaration; imported procedures
 *       arrive with {@code isDeclaredExtern() == true}.</li>
 *   <li>This pass looks up the matching {@link LinkProcedure.JsonAbi} from the registry
 *       and writes the existing {@link Procedure} fields from the ABI data:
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
 * visible prototype instance in the consumer compile.
 */
public class Pass1LinkerExternResolution extends Pass1Base {

    private final Map<String, LinkProcedure.JsonAbi> abiRegistry;
    private final ProcedureAbiValidator abiValidator;

    /**
     * Constructs a {@code Pass1LinkerExternResolution} step.
     *
     * @param program     the program being compiled
     * @param abiRegistry the registry of loaded library ABIs (populated before the compile loop)
     */
    public Pass1LinkerExternResolution(Program program, Map<String, LinkProcedure.JsonAbi> abiRegistry) {
        super(program);
        this.abiRegistry = abiRegistry;
        this.abiValidator = new ProcedureAbiValidator();
    }

    /**
     * Executes the ABI resolution step once.
     *
     * <p>Iterates all procedures in the current program scope. For each procedure that is
     * declared extern and not yet resolved via the legacy {@code __lib_import} path,
     * looks up the matching {@link LinkProcedure.JsonAbi} in the registry,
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
        if (abiRegistry == null || abiRegistry.isEmpty()) {
            return false;
        }

        Collection<Procedure> allProcedures = getProgramScope().getAllProcedures(false);
        for (Procedure procedure : allProcedures) {
            // Only process extern declarations not already handled by the legacy __lib_import path
            if (!procedure.isDeclaredExtern()) continue;
            if (procedure.isAsmImportLibraryProcedure()) continue;

            String procName = procedure.getLocalName();
            LinkProcedure.JsonAbi abi = abiRegistry.get(procName);
            if (abi == null) {
                // Not in registry — skip (may be resolved by other means or will fail at link time)
                continue;
            }

            // Validate signature compatibility before applying
            abiValidator.validate(procedure, abi);

            // Apply ABI fields to the Procedure
            applyAbiToProcedure(procedure, abi);
        }

        return false;
    }

    /**
     * Applies the resolved {@link LinkProcedure.JsonAbi} data to the existing {@link Procedure} fields.
     *
     * <p>After this method returns the {@link Procedure} carries the same register allocations
     * that passes 2–5 already know how to process.
     *
     * @param procedure the consumer-side extern procedure to update
     * @param abi       the resolved ABI from the library {@code .o}
     */
    private void applyAbiToProcedure(Procedure procedure, LinkProcedure.JsonAbi abi) {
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
        //    ABI-bound variables from memory coalescing.
        List<Variable> params = procedure.getParameters();
        List<LinkProcedure.JsonAbi.Binding> abiParams = abi.getParams();
        for (int i = 0; i < params.size() && i < abiParams.size(); i++) {
            Variable param = params.get(i);
            LinkProcedure.JsonAbi.Binding binding = abiParams.get(i);
            Registers.Register register = toCompilerRegister(binding);
            if (register != null) {
                param.setRegister(register);
            }
            param.setAsmImportLibrary(libraryName);
        }

        // 4. Set hardcoded register on the return variable (if non-void).
        //    Same import-library marking for the coalescing guard.
        LinkProcedure.JsonAbi.Binding returnsBinding = abi.getReturns();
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
     * Converts an {@link LinkProcedure.JsonAbi.Binding} to the corresponding
     * compiler {@link Registers.Register} instance.
     *
     * @param binding the ABI register binding
     * @return the compiler register, or {@code null} if the binding cannot be mapped
     */
    private static Registers.Register toCompilerRegister(LinkProcedure.JsonAbi.Binding binding) {
        if (binding.getRegister() == null) return null;
        return switch (binding.getRegister().toUpperCase(java.util.Locale.ENGLISH)) {
            case "A"   -> Registers.getRegisterA();
            case "X"   -> Registers.getRegisterX();
            case "Y"   -> Registers.getRegisterY();
            case "Z"   -> Registers.getRegisterZ();
            case "ZP"  -> new Registers.RegisterZpMem(binding.getZpAddr(), binding.getSize(), true);
            case "MEM" -> new Registers.RegisterMainMem(null, binding.getSize(), null, false);
            default    -> null;
        };
    }
}

