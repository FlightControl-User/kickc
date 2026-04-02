package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.linker.AotAbiRegistry;
import dk.camelot64.kickc.linker.AotAbiValidator;
import dk.camelot64.kickc.linker.AotProcedureAbi;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.symbols.Procedure;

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
     * declared extern, looks up the matching {@link AotProcedureAbi} in the registry,
     * validates signature compatibility, and writes the resolved ABI data into the
     * {@link Procedure} fields.
     *
     * @return {@code false} — this step does not need to be repeated
     * @throws CompileError if an imported function has no matching export, ambiguous matches,
     *                      or a signature mismatch
     */
    @Override
    public boolean step() {
        // TODO(AOT2): Implement:
        //   For each Procedure p in program.getScope().getAllProcedures(false)
        //     where p.isDeclaredExtern():
        //       1. Enforce single-prototype rule (see [AOT-EXTERN-01]).
        //       2. Look up abiRegistry.lookup(p.getLocalName()).
        //       3. If absent → CompileError (no matching export).
        //       4. abiValidator.validate(p, abi) — throws on mismatch.
        //       5. Apply ABI to existing Procedure fields:
        //            p.setCallingConvention(...)
        //            set parameter register allocations from abi.params[]
        //            set return register allocation from abi.returns
        //   Return false (single-pass).
        //   See [AOT-COMPILER-COMPAT-01], [AOT-EXTERN-01].
        throw new UnsupportedOperationException("Pass1AotExternResolution.step() — not yet implemented (AOT2)");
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
        // TODO(AOT2): Write calling convention, parameter register allocations,
        //   and return register allocation into the Procedure fields.
        //   See [AOT-COMPILER-COMPAT-01], table of Procedure fields set.
        throw new UnsupportedOperationException("Pass1AotExternResolution.applyAbiToProcedure() — not yet implemented (AOT2)");
    }
}

