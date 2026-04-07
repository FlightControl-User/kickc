package dk.camelot64.kickc.test;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.linker.LinkObjectFile;
import dk.camelot64.kickc.linker.LinkProcedure;
import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.symbols.Bank;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeProcedure;
import dk.camelot64.kickc.model.values.VariableRef;
import dk.camelot64.kickc.passes.Pass1LinkerExternResolution;
import dk.camelot64.kickc.passes.Pass4RegisterUpliftPotentialInitialize;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Linker3 unit tests — ABI-aware pass4 accommodation (register uplift + coalescing guards).
 *
 * <p>Covers the Linker3 implementation checklist:
 * <ul>
 *   <li>ABI-preferred register hints are integrated into uplift candidate selection via
 *       the declared-register mechanism set by {@link Pass1LinkerExternResolution}.</li>
 *   <li>Coalescing guards are effective for ABI-bound parameter/return variables because
 *       {@link Pass1LinkerExternResolution} now sets {@code isAsmLibraryImport()} on each
 *       variable, enabling {@code Pass4MemoryCoalesce.canCoalesceImport()} to fire.</li>
 *   <li>Non-imported code paths are unaffected (verified by existing test suites).</li>
 * </ul>
 *
 * <p>See also {@code dk.camelot64.kickc.passes.TestLinkerCoalesceGuard} for direct
 * package-private guard tests.
 */
public class TestLinkerPass4Accommodation {

    // -----------------------------------------------------------------------
    // Linker3 gate: import-library marking propagated to parameter variables
    // -----------------------------------------------------------------------

    /**
     * Linker3 checklist — coalescing guard pre-condition:
     * After {@link Pass1LinkerExternResolution}, each parameter variable of an
     * Linker-resolved extern procedure must have {@code isAsmLibraryImport() == true}
     * so that {@code LiveRangeEquivalenceClass.hasImport()} returns {@code true} and
     * {@code Pass4MemoryCoalesce.canCoalesceImport()} rejects coalescing.
     */
    @Test
    public void testLinkerResolvedParamHasAsmImportLibrarySet() throws IOException {
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": [
                        { "name":"a","type":"vbu","register":"X","size":1 },
                        { "name":"b","type":"vbu","register":"A","size":1 }
                      ],
                      "returns": { "name":"return","type":"vbu","register":"A","size":1 }
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp = Files.createTempFile("kickc-Linker3-coalesce", ".o");
        Files.writeString(tmp, json);

        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> registry = new LinkObjectFile(program, tmp).parseExportedAbis();

        // Build extern procedure "plus(byte,byte):byte"
        Procedure proc = buildExternProcedure(program, "plus",
                SymbolType.BYTE, List.of(SymbolType.BYTE, SymbolType.BYTE));

        // Pre-condition: params must NOT have asmImportLibrary set before resolution
        for (Variable param : proc.getParameters()) {
            assertFalse(param.isAsmLibraryImport(),
                    "Pre-condition: param must not have import library set before resolution");
        }

        // Run Linker extern resolution
        new Pass1LinkerExternResolution(program, registry).execute();

        // Post-condition: procedure is resolved
        assertTrue(proc.isAsmImportLibraryProcedure(),
                "Procedure must be resolved as import library");

        // Linker3 gate: each parameter must have asmImportLibrary set on the Variable
        List<Variable> params = proc.getParameters();
        assertEquals(2, params.size(), "Expected 2 parameters");
        for (Variable param : params) {
            assertTrue(param.isAsmLibraryImport(),
                    "Linker3: parameter '" + param.getLocalName()
                            + "' must have isAsmLibraryImport() == true after Pass1LinkerExternResolution "
                            + "(needed for Pass4MemoryCoalesce.canCoalesceImport() guard)");
        }

        // Linker3 gate: return variable must have asmImportLibrary set
        Variable returnVar = proc.getLocalVar("return");
        assertNotNull(returnVar, "Return variable must exist");
        assertTrue(returnVar.isAsmLibraryImport(),
                "Linker3: return variable must have isAsmLibraryImport() == true after Pass1LinkerExternResolution");
    }

    /**
     * Void procedures (no return binding) — only parameters are checked.
     * The pass must not throw when there is no return variable.
     */
    @Test
    public void testLinkerResolvedVoidProcHasParamImportLibrarySet() throws IOException {
        String json = minimalObject("""
                {
                  "init": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": [
                        { "name":"a","type":"vbu","register":"X","size":1 }
                      ]
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp = Files.createTempFile("kickc-Linker3-void", ".o");
        Files.writeString(tmp, json);

        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> registry = new LinkObjectFile(program, tmp).parseExportedAbis();

        Procedure proc = buildExternProcedure(program, "init",
                SymbolType.VOID, List.of(SymbolType.BYTE));

        assertDoesNotThrow(() -> new Pass1LinkerExternResolution(program, registry).execute());

        List<Variable> params = proc.getParameters();
        assertEquals(1, params.size());
        assertTrue(params.get(0).isAsmLibraryImport(),
                "Linker3: single parameter must have isAsmLibraryImport() == true");
    }

    // -----------------------------------------------------------------------
    // Linker3 gate: uplift potential initialization honours declared registers
    // -----------------------------------------------------------------------

    /**
     * Linker3 checklist — register uplift accommodation:
     * When a variable has a declared CPU register (set by {@link Pass1LinkerExternResolution}
     * from the ABI), {@link Pass4RegisterUpliftPotentialInitialize#initPotentialRegisters()}
     * must produce a single-element potential list containing only that declared register.
     *
     * <p>This verifies the existing {@code declaredRegister != null} branch in
     * {@code Pass4RegisterUpliftPotentialInitialize} works correctly for ABI-bound variables.
     */
    @Test
    public void testUpliftPotentialsWithDeclaredCpuRegisterAreSingleElement() {
        Program program = newProgram();
        program.setLiveRangeVariables(new LiveRangeVariables(program));

        // Build procedure and add a PHI_VERSION parameter with declared register A
        Procedure proc = buildMinimalImportProc(program, "plus");
        Variable param = new Variable("a#0", Variable.Kind.PHI_VERSION, SymbolType.BYTE, proc,
                Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
        param.setRegister(Registers.getRegisterA()); // ABI-declared register
        proc.add(param);

        // Build EC set with one EC containing the variable
        LiveRangeEquivalenceClassSet ecSet = new LiveRangeEquivalenceClassSet(program);
        LiveRangeEquivalenceClass ec = ecSet.getOrCreateEquivalenceClass(
                new VariableRef(param.getFullName()));
        program.setLiveRangeEquivalenceClassSet(ecSet);

        // Run potential initialization
        new Pass4RegisterUpliftPotentialInitialize(program).initPotentialRegisters();

        // Declared register A → single-element potential
        List<Registers.Register> potentials = program.getRegisterPotentials().getPotentialRegisters(ec);
        assertNotNull(potentials, "Potentials must be initialized for EC");
        assertEquals(1, potentials.size(),
                "Declared CPU register must produce exactly one potential (ABI constraint)");
        assertEquals(Registers.getRegisterA(), potentials.get(0),
                "The single potential must be register A");
    }

    /**
     * Same as above but for register X — verifies all CPU registers work.
     */
    @Test
    public void testUpliftPotentialsWithDeclaredRegisterXAreSingleElement() {
        Program program = newProgram();
        program.setLiveRangeVariables(new LiveRangeVariables(program));

        Procedure proc = buildMinimalImportProc(program, "plus2");
        Variable param = new Variable("b#0", Variable.Kind.PHI_VERSION, SymbolType.BYTE, proc,
                Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
        param.setRegister(Registers.getRegisterX());
        proc.add(param);

        LiveRangeEquivalenceClassSet ecSet = new LiveRangeEquivalenceClassSet(program);
        LiveRangeEquivalenceClass ec = ecSet.getOrCreateEquivalenceClass(
                new VariableRef(param.getFullName()));
        program.setLiveRangeEquivalenceClassSet(ecSet);

        new Pass4RegisterUpliftPotentialInitialize(program).initPotentialRegisters();

        List<Registers.Register> potentials = program.getRegisterPotentials().getPotentialRegisters(ec);
        assertNotNull(potentials);
        assertEquals(1, potentials.size());
        assertEquals(Registers.getRegisterX(), potentials.get(0));
    }

    /**
     * When a ZP address is declared as hardcoded ({@code declared=true}), the uplift
     * must also produce a single-element potential. This mirrors ABI ZP binding
     * from {@link Pass1LinkerExternResolution} where
     * {@code new Registers.RegisterZpMem(zpAddr, size, true)} is used.
     */
    @Test
    public void testUpliftPotentialsWithDeclaredZpRegisterAreSingleElement() {
        Program program = newProgram();
        program.setLiveRangeVariables(new LiveRangeVariables(program));

        Procedure proc = buildMinimalImportProc(program, "plus3");
        Variable param = new Variable("c#0", Variable.Kind.PHI_VERSION, SymbolType.BYTE, proc,
                Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
        // ZP binding with hardcoded address (declared=true), as produced by toCompilerRegister()
        param.setRegister(new Registers.RegisterZpMem(6, 1, true));
        proc.add(param);

        LiveRangeEquivalenceClassSet ecSet = new LiveRangeEquivalenceClassSet(program);
        LiveRangeEquivalenceClass ec = ecSet.getOrCreateEquivalenceClass(
                new VariableRef(param.getFullName()));
        program.setLiveRangeEquivalenceClassSet(ecSet);

        new Pass4RegisterUpliftPotentialInitialize(program).initPotentialRegisters();

        List<Registers.Register> potentials = program.getRegisterPotentials().getPotentialRegisters(ec);
        assertNotNull(potentials);
        assertEquals(1, potentials.size(),
                "Declared ZP register (hardcoded address) must produce a single potential");
        Registers.Register potential = potentials.get(0);
        assertTrue(potential instanceof Registers.RegisterZpMem,
                "Potential must be a ZP register");
        assertEquals(6, ((Registers.RegisterZpMem) potential).getZp(),
                "ZP address must be preserved from declaration");
        assertTrue(potential.isAddressHardcoded(),
                "ZP declared register must retain hardcoded flag");
    }

    // -----------------------------------------------------------------------
    // findAbiRegister() utility
    // -----------------------------------------------------------------------

    /**
     * {@link Pass4RegisterUpliftPotentialInitialize#findAbiRegister} returns the
     * CPU register when the variable has a declared CPU register (A/X/Y/Z).
     */
    @Test
    public void testFindAbiRegisterReturnsCpuRegister() {
        Variable v = buildBareVariable("v#0", SymbolType.BYTE);

        assertNull(Pass4RegisterUpliftPotentialInitialize.findAbiRegister(v),
                "No declared register → null");

        v.setRegister(Registers.getRegisterA());
        assertEquals(Registers.getRegisterA(),
                Pass4RegisterUpliftPotentialInitialize.findAbiRegister(v),
                "Declared A → returns A");

        v.setRegister(Registers.getRegisterX());
        assertEquals(Registers.getRegisterX(),
                Pass4RegisterUpliftPotentialInitialize.findAbiRegister(v),
                "Declared X → returns X");

        v.setRegister(Registers.getRegisterY());
        assertEquals(Registers.getRegisterY(),
                Pass4RegisterUpliftPotentialInitialize.findAbiRegister(v),
                "Declared Y → returns Y");
    }

    /**
     * {@link Pass4RegisterUpliftPotentialInitialize#findAbiRegister} returns
     * {@code null} for ZP bindings — they are remapped by the linker and are not
     * CPU-register uplift candidates.
     */
    @Test
    public void testFindAbiRegisterReturnsNullForZp() {
        Variable v = buildBareVariable("d#0", SymbolType.BYTE);
        v.setRegister(new Registers.RegisterZpMem(6, 1, true));
        assertNull(Pass4RegisterUpliftPotentialInitialize.findAbiRegister(v),
                "ZP binding is not a CPU-register uplift candidate → null");
    }

    /**
     * {@link Pass4RegisterUpliftPotentialInitialize#mapAbiStringToRegister} correctly
     * maps ABI register string values to compiler register instances.
     */
    @Test
    public void testMapAbiStringToRegister() {
        assertEquals(Registers.getRegisterA(),
                Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister("A"));
        assertEquals(Registers.getRegisterX(),
                Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister("X"));
        assertEquals(Registers.getRegisterY(),
                Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister("Y"));
        assertEquals(Registers.getRegisterZ(),
                Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister("Z"));
        // Case-insensitive
        assertEquals(Registers.getRegisterA(),
                Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister("a"));
        // ZP and MEM are linker-side; not CPU-register candidates
        assertNull(Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister("ZP"),
                "ZP is not a CPU-register uplift target");
        assertNull(Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister("MEM"),
                "MEM is not a CPU-register uplift target");
        assertNull(Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister(null));
        assertNull(Pass4RegisterUpliftPotentialInitialize.mapAbiStringToRegister("UNKNOWN"));
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static Program newProgram() {
        Program program = new Program();
        program.setLog(new CompileLog());
        return program;
    }

    private static String minimalObject(String proceduresJson) {
        return """
                {
                  "target_platform": { "platform": "c64", "cpu": "mos6502x" },
                  "asm_upstart": "", "zp_reserved": [], "call_graph": {},
                  "globals": { "fields": [], "zp": { "zp_fields": {} },
                    "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "" },
                  "procedures": %s,
                  "unresolved_externs": [], "resources": []
                }
                """.formatted(proceduresJson);
    }

    /**
     * Builds a minimal extern {@link Procedure} and registers it in the program scope.
     * Parameters are added as PHI_MASTER variables. A {@code "return"} variable is added
     * for non-void procedures.
     */
    private static Procedure buildExternProcedure(Program program, String name,
                                                   SymbolType returnType,
                                                   List<SymbolType> paramTypes) {
        SymbolTypeProcedure procType = new SymbolTypeProcedure(returnType, paramTypes);
        Procedure proc = new Procedure(name, procType, program.getScope(), "Code", "Data",
                Procedure.CallingConvention.PHI_CALL, Bank.COMMON);
        proc.setDeclaredExtern(true);

        List<String> paramNames = new ArrayList<>();
        char c = 'a';
        for (SymbolType paramType : paramTypes) {
            String pname = String.valueOf(c++);
            Variable pv = new Variable(pname, Variable.Kind.PHI_MASTER, paramType, proc,
                    Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
            proc.add(pv);
            paramNames.add(pname);
        }
        proc.setParameterNames(paramNames);

        if (!SymbolType.VOID.equals(returnType)) {
            Variable retVar = new Variable("return", Variable.Kind.PHI_MASTER, returnType, proc,
                    Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
            proc.add(retVar);
        }

        program.getScope().add(proc);
        return proc;
    }

    /**
     * Builds a minimal import-library procedure and registers it in the program scope.
     * Used for Pass4 uplift tests that need a scope-accessible procedure.
     */
    private static Procedure buildMinimalImportProc(Program program, String name) {
        SymbolTypeProcedure procType = new SymbolTypeProcedure(SymbolType.BYTE, List.of());
        Procedure proc = new Procedure(name, procType, program.getScope(), "Code", "Data",
                Procedure.CallingConvention.VAR_CALL, Bank.COMMON);
        proc.setAsmImportLibrary("calc");
        program.getScope().add(proc);
        return proc;
    }

    /**
     * Builds a bare PHI_VERSION variable in the root program scope (for utility method tests
     * that don't need a full scope hierarchy).
     */
    private static Variable buildBareVariable(String name, SymbolType type) {
        Program program = newProgram();
        return new Variable(name, Variable.Kind.PHI_VERSION, type, program.getScope(),
                Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
    }
}


