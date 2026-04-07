package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.symbols.Bank;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeProcedure;
import dk.camelot64.kickc.model.values.VariableRef;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Linker3 unit tests for the {@link Pass4MemoryCoalesce} coalescing guard.
 *
 * <p>This test class lives in {@code dk.camelot64.kickc.passes} (same package as
 * {@link Pass4MemoryCoalesce}) to access the package-private
 * {@link Pass4MemoryCoalesce#canCoalesceImport} guard method directly.
 *
 * <p>See also {@link dk.camelot64.kickc.test.TestLinkerPass4Accommodation} for higher-level
 * Linker3 tests (import-library marking, uplift potential initialization).
 */
public class TestLinkerCoalesceGuard {

    // -----------------------------------------------------------------------
    // Linker3 gate: canCoalesceImport blocks import-library variables
    // -----------------------------------------------------------------------

    /**
     * {@link Pass4MemoryCoalesce#canCoalesceImport} must return {@code false} when
     * either equivalence class contains an ABI-bound import-library variable.
     *
     * <p>After {@link Pass1LinkerExternResolution} runs (Linker3 fix), parameter variables
     * of Linker-resolved extern procedures have {@code isAsmLibraryImport() == true},
     * which causes {@link LiveRangeEquivalenceClass#hasImport(Program)} to return {@code true}
     * and this guard to fire.
     */
    @Test
    public void testCanCoalesceImportBlocksImportLibraryVariable() {
        Program program = newProgram();

        // Import-library variable (ABI-bound — as set by Pass1LinkerExternResolution)
        Variable importVar = buildVariable(program, "importProc", "a#0", SymbolType.BYTE);
        importVar.setAsmImportLibrary("calc");   // Linker3 fix propagates this
        importVar.setRegister(Registers.getRegisterA());

        // Regular (non-import) variable
        Variable normalVar = buildVariable(program, "myProc", "b#0", SymbolType.BYTE);

        // Build ECs
        LiveRangeEquivalenceClassSet ecSet = buildEcSet(program, importVar, normalVar);
        LiveRangeEquivalenceClass ec1 = ecSet.getEquivalenceClass(
                new VariableRef(importVar.getFullName()));
        LiveRangeEquivalenceClass ec2 = ecSet.getEquivalenceClass(
                new VariableRef(normalVar.getFullName()));

        ec1.setRegister(new Registers.RegisterZpMem(2, 1, false));
        ec2.setRegister(new Registers.RegisterZpMem(4, 1, false));

        // ec1 contains import variable → coalescing must be blocked
        assertFalse(Pass4MemoryCoalesce.canCoalesceImport(ec1, ec2, program),
                "EC with import-library variable must not be coalesced with any other EC");
        assertFalse(Pass4MemoryCoalesce.canCoalesceImport(ec2, ec1, program),
                "Guard must fire symmetrically (import variable in ec1, coalescing with ec2)");
    }

    /**
     * {@link Pass4MemoryCoalesce#canCoalesceImport} must return {@code true} when
     * neither equivalence class contains an import-library variable.
     * (Regression guard — non-Linker code paths are unaffected.)
     */
    @Test
    public void testCanCoalesceImportAllowsNonImportVariables() {
        Program program = newProgram();

        Variable var1 = buildVariable(program, "procA", "x#0", SymbolType.BYTE);
        Variable var2 = buildVariable(program, "procB", "y#0", SymbolType.BYTE);

        LiveRangeEquivalenceClassSet ecSet = buildEcSet(program, var1, var2);
        LiveRangeEquivalenceClass ec1 = ecSet.getEquivalenceClass(
                new VariableRef(var1.getFullName()));
        LiveRangeEquivalenceClass ec2 = ecSet.getEquivalenceClass(
                new VariableRef(var2.getFullName()));

        ec1.setRegister(new Registers.RegisterZpMem(2, 1, false));
        ec2.setRegister(new Registers.RegisterZpMem(4, 1, false));

        // Neither has import-library → guard allows coalescing (import check only)
        assertTrue(Pass4MemoryCoalesce.canCoalesceImport(ec1, ec2, program),
                "Two non-import ECs must pass the import guard");
    }

    /**
     * An EC containing no variables (empty class) must pass the import guard.
     * This verifies the guard doesn't throw on edge cases.
     */
    @Test
    public void testCanCoalesceImportEmptyEcPassesGuard() {
        Program program = newProgram();

        Variable var1 = buildVariable(program, "procX", "x#0", SymbolType.BYTE);
        Variable var2 = buildVariable(program, "procY", "y#0", SymbolType.BYTE);
        LiveRangeEquivalenceClassSet ecSet = buildEcSet(program, var1, var2);
        LiveRangeEquivalenceClass ec1 = ecSet.getEquivalenceClass(
                new VariableRef(var1.getFullName()));
        LiveRangeEquivalenceClass ec2 = ecSet.getEquivalenceClass(
                new VariableRef(var2.getFullName()));

        // No import → guard passes (regression: must not throw for any non-import pair)
        assertDoesNotThrow(() -> Pass4MemoryCoalesce.canCoalesceImport(ec1, ec2, program));
    }

    // -----------------------------------------------------------------------
    // Linker3: canCoalesceCompatible blocks hardcoded ZP addresses
    // -----------------------------------------------------------------------

    /**
     * A ZP register with {@code isAddressHardcoded() == true} (the flag set by
     * {@link Pass1LinkerExternResolution} for ABI ZP bindings) must be rejected by
     * {@link Pass4MemoryCoalesce#canCoalesceCompatible} independently of the import guard.
     *
     * <p>This is the belt-and-suspenders protection for ZP ABI bindings: even if
     * the import-library guard were somehow bypassed, a hardcoded ZP address cannot
     * be moved by memory coalescing.
     */
    @Test
    public void testCanCoalesceCompatibleBlocksHardcodedZpRegister() {
        Program program = newProgram();

        Variable zpAbiVar = buildVariable(program, "libProc", "zpParam#0", SymbolType.BYTE);
        Variable normalZpVar = buildVariable(program, "consumer", "localVar#0", SymbolType.BYTE);

        LiveRangeEquivalenceClassSet ecSet = buildEcSet(program, zpAbiVar, normalZpVar);
        LiveRangeEquivalenceClass ecAbi = ecSet.getEquivalenceClass(
                new VariableRef(zpAbiVar.getFullName()));
        LiveRangeEquivalenceClass ecNormal = ecSet.getEquivalenceClass(
                new VariableRef(normalZpVar.getFullName()));

        // ABI ZP binding — hardcoded=true, as produced by Pass1LinkerExternResolution.toCompilerRegister()
        ecAbi.setRegister(new Registers.RegisterZpMem(6, 1, true));
        ecNormal.setRegister(new Registers.RegisterZpMem(4, 1, false));

        assertFalse(Pass4MemoryCoalesce.canCoalesceCompatible(ecAbi, ecNormal, program),
                "Hardcoded ZP address (ABI ZP binding) must be rejected by canCoalesceCompatible");
        assertFalse(Pass4MemoryCoalesce.canCoalesceCompatible(ecNormal, ecAbi, program),
                "Hardcoded ZP address must be rejected symmetrically");
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static Program newProgram() {
        Program program = new Program();
        program.setLog(new CompileLog());
        program.setLiveRangeVariables(new LiveRangeVariables(program));
        return program;
    }

    /**
     * Builds a PHI_VERSION variable inside a freshly-created procedure.
     * The procedure and variable are added to the program scope so that
     * {@code program.getScope().getVariable(varRef)} finds them.
     */
    private static Variable buildVariable(Program program, String procName,
                                          String varName, SymbolType type) {
        // Reuse existing procedure if already in scope (for multi-variable tests)
        Procedure proc = program.getScope().getLocalProcedure(procName);
        if (proc == null) {
            SymbolTypeProcedure procType = new SymbolTypeProcedure(type, List.of());
            proc = new Procedure(procName, procType, program.getScope(), "Code", "Data",
                    Procedure.CallingConvention.PHI_CALL, Bank.COMMON);
            program.getScope().add(proc);
        }
        Variable v = new Variable(varName, Variable.Kind.PHI_VERSION, type, proc,
                Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
        proc.add(v);
        return v;
    }

    /**
     * Builds a {@link LiveRangeEquivalenceClassSet} and creates one EC per variable.
     */
    private static LiveRangeEquivalenceClassSet buildEcSet(Program program,
                                                            Variable... variables) {
        LiveRangeEquivalenceClassSet ecSet = new LiveRangeEquivalenceClassSet(program);
        for (Variable v : variables) {
            ecSet.getOrCreateEquivalenceClass(new VariableRef(v.getFullName()));
        }
        return ecSet;
    }
}


