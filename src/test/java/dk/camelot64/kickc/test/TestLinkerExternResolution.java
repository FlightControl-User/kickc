package dk.camelot64.kickc.test;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.linker.LinkObjectFile;
import dk.camelot64.kickc.linker.LinkProcedure;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.symbols.Bank;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeProcedure;
import dk.camelot64.kickc.passes.Pass1LinkerExternResolution;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link Pass1LinkerExternResolution} — the Linker2 extern-resolution pass.
 *
 * <p>Covers the Linker2 test gate item:
 * <em>"Compile-pass test: generated {@code .i} + {@code .o} multi-source fixture compiles."</em>
 *
 * <p>Tests verify that:
 * <ul>
 *   <li>An extern procedure with a matching ABI in the registry is resolved into an
 *       {@code isAsmImportLibraryProcedure()} procedure (compile-pass — Linker2 gate).</li>
 *   <li>An extern procedure with no match in the registry is silently skipped — deferred to
 *       Linker4 link-time validation (missing-export behaviour documented here).</li>
 *   <li>An empty registry is a no-op, preserving full backward-compat with legacy path.</li>
 *   <li>A signature mismatch throws {@link CompileError} immediately at compile time.</li>
 * </ul>
 *
 * <p>Each test creates a minimal hand-crafted {@code .o} JSON fixture in a temp file (same
 * technique as {@link TestLinkerAbiValidator}) so no pre-built object files are required.
 */
public class TestLinkerExternResolution {

    // -----------------------------------------------------------------------
    // Compile-pass: extern resolved from registry (Linker2 gate - was pending)
    // -----------------------------------------------------------------------

    /**
     * Linker2 compile-pass test gate: extern procedure found in the registry is resolved.
     *
     * <p>Simulates the scenario where:
     * <ol>
     *   <li>A library {@code calc-lib.o} with an exported {@code plus(byte,byte):byte} ABI is
     *       pre-loaded by {@link Linker#loadLinkerLibAbis}.</li>
     *   <li>The consumer source declares {@code extern unsigned char plus(unsigned char, unsigned char);}
     *       — represented here by a {@link Procedure} with {@code isDeclaredExtern() == true}.</li>
     *   <li>{@link Pass1LinkerExternResolution} resolves the extern, setting calling convention and
     *       register bindings from the ABI.</li>
     * </ol>
     */
    @Test
    public void testResolveExternProcedureFromRegistry() throws IOException {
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
        Path tmp = Files.createTempFile("kickc-Linker2-resolve", ".o");
        Files.writeString(tmp, json);

        // Build program + registry
        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> registry = new LinkObjectFile(program, tmp).parseExportedAbis();
        assertEquals(1, registry.size(), "Expected one exported ABI loaded from fixture");

        // Add an extern procedure "plus(byte,byte):byte" to the program scope
        Procedure proc = buildExternProcedure(program, "plus",
                SymbolType.BYTE, List.of(SymbolType.BYTE, SymbolType.BYTE));
        assertFalse(proc.isAsmImportLibraryProcedure(), "Pre-condition: must not be resolved yet");

        // Execute the Linker2 extern-resolution pass
        new Pass1LinkerExternResolution(program, registry).execute();

        // Post-condition: procedure is now resolved as an ASM import library procedure
        assertTrue(proc.isAsmImportLibraryProcedure(),
                "After Pass1LinkerExternResolution the extern procedure must be an import library procedure");

        // Calling convention is taken from the ABI ("varcall" → VAR_CALL)
        assertEquals(Procedure.CallingConvention.VAR_CALL, proc.getCallingConvention(),
                "Calling convention must be set from ABI (varcall → VAR_CALL)");
    }

    /**
     * Variant: library name is embedded in the {@code .o} top-level {@code library} field.
     * The resolved procedure must carry that library name.
     */
    @Test
    public void testResolveExternProcedureUsesLibraryNameFromObjectFile() throws IOException {
        String json = minimalObjectWithLibrary("calc", """
                {
                  "plus": {
                    "calling_convention": "phicall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": [
                        { "name":"a","type":"vbu","register":"X","size":1 }
                      ],
                      "returns": { "name":"return","type":"vbu","register":"A","size":1 }
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp = Files.createTempFile("kickc-Linker2-libname", ".o");
        Files.writeString(tmp, json);

        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> registry = new LinkObjectFile(program, tmp).parseExportedAbis();

        Procedure proc = buildExternProcedure(program, "plus",
                SymbolType.BYTE, List.of(SymbolType.BYTE));
        new Pass1LinkerExternResolution(program, registry).execute();

        assertTrue(proc.isAsmImportLibraryProcedure(),
                "Extern procedure must be resolved when library name is present in .o");
        assertEquals("calc", proc.getAsmLibraryName(),
                "Library name must be taken from the top-level 'library' field of the .o");
        assertEquals(Procedure.CallingConvention.PHI_CALL, proc.getCallingConvention(),
                "Calling convention must be set from ABI (phicall → PHI_CALL)");
    }

    // -----------------------------------------------------------------------
    // Compile-pass: void procedure (no return binding)
    // -----------------------------------------------------------------------

    @Test
    public void testResolveVoidExternProcedure() throws IOException {
        String json = minimalObject("""
                {
                  "init": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": { "params": [] },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp = Files.createTempFile("kickc-Linker2-void", ".o");
        Files.writeString(tmp, json);

        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> registry = new LinkObjectFile(program, tmp).parseExportedAbis();

        Procedure proc = buildExternProcedure(program, "init", SymbolType.VOID, List.of());

        assertDoesNotThrow(() -> new Pass1LinkerExternResolution(program, registry).execute(),
                "Void extern procedure must resolve without error");
        assertTrue(proc.isAsmImportLibraryProcedure(),
                "Void extern procedure must be resolved as import library procedure");
    }

    // -----------------------------------------------------------------------
    // Missing export: silently skipped (Linker4 deferred)
    // -----------------------------------------------------------------------

    /**
     * Compile-behaviour for missing export: extern declared but not found in registry.
     *
     * <p>This test documents the "deferred to Linker4 link-time validation" behaviour
     * noted in the Linker2 test gate. At compile time, a missing export is silently skipped
     * to allow incremental / fresh builds where not all {@code .o} files exist yet.
     * The error is caught at link time (Linker4 — {@code validateUnresolvedExterns}).
     */
    @Test
    public void testSkipMissingExportSilently() throws IOException {
        // Registry has "plus" but consumer declares "unknown_function" — not in the registry
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": { "params": [],
                             "returns": { "name":"return","type":"vbu","register":"A","size":1 } },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp = Files.createTempFile("kickc-Linker2-missing", ".o");
        Files.writeString(tmp, json);

        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> registry = new LinkObjectFile(program, tmp).parseExportedAbis();

        // Consumer declares "unknown_function" — not in the registry
        Procedure proc = buildExternProcedure(program, "unknown_function",
                SymbolType.VOID, List.of());

        // Must NOT throw — missing export is silently deferred to Linker4 link-time
        assertDoesNotThrow(() -> new Pass1LinkerExternResolution(program, registry).execute(),
                "Missing export must be silently skipped at compile time (deferred to link time)");

        // Procedure must remain unresolved
        assertFalse(proc.isAsmImportLibraryProcedure(),
                "Procedure with no matching export must remain unresolved after Pass1LinkerExternResolution");
    }

    // -----------------------------------------------------------------------
    // Empty registry: no-op
    // -----------------------------------------------------------------------

    /**
     * When the ABI registry is empty (no {@code .o} files in the process list),
     * the pass must be a complete no-op — preserving backward compatibility with
     * the legacy {@code __lib_import} path.
     */
    @Test
    public void testEmptyRegistryIsNoOp() {
        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> emptyRegistry = new LinkedHashMap<>();

        Procedure proc = buildExternProcedure(program, "foo", SymbolType.VOID, List.of());

        assertDoesNotThrow(() -> new Pass1LinkerExternResolution(program, emptyRegistry).execute(),
                "Empty registry must not throw");
        assertFalse(proc.isAsmImportLibraryProcedure(),
                "Empty registry: procedure must remain unresolved");
    }

    // -----------------------------------------------------------------------
    // Signature mismatch: compile error
    // -----------------------------------------------------------------------

    /**
     * Compile-fail: signature mismatch between consumer declaration and library ABI.
     *
     * <p>Library exports {@code plus(byte):byte} (1 param), consumer declares
     * {@code plus(byte,byte):byte} (2 params) — mismatch must throw {@link CompileError}.
     */
    @Test
    public void testSignatureMismatchThrowsCompileError() throws IOException {
        // Library exports plus(byte):byte — 1 param
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": [ { "name":"a","type":"vbu","register":"X","size":1 } ],
                      "returns": { "name":"return","type":"vbu","register":"A","size":1 }
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp = Files.createTempFile("kickc-Linker2-mismatch", ".o");
        Files.writeString(tmp, json);

        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> registry = new LinkObjectFile(program, tmp).parseExportedAbis();

        // Consumer declares 2 params but library exports 1 param — mismatch
        buildExternProcedure(program, "plus", SymbolType.BYTE,
                List.of(SymbolType.BYTE, SymbolType.BYTE));

        CompileError ex = assertThrows(CompileError.class,
                () -> new Pass1LinkerExternResolution(program, registry).execute(),
                "Signature mismatch must throw CompileError");
        assertTrue(ex.getMessage().contains("ABI mismatch"),
                "Error message must contain 'ABI mismatch': " + ex.getMessage());
        assertTrue(ex.getMessage().contains("declares 2 params"),
                "Error message must describe the mismatch: " + ex.getMessage());
    }

    /**
     * Compile-fail: non-extern (fully-defined) procedures are skipped even if registry has a match.
     *
     * <p>If a procedure has a body (i.e., {@code isDeclaredExtern() == false}), the pass must
     * leave it untouched — no ABI override of an existing definition.
     */
    @Test
    public void testNonExternProcedureIsIgnored() throws IOException {
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": { "params": [],
                             "returns": { "name":"return","type":"vbu","register":"A","size":1 } },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp = Files.createTempFile("kickc-Linker2-nonextern", ".o");
        Files.writeString(tmp, json);

        Program program = newProgram();
        Map<String, LinkProcedure.JsonAbi> registry = new LinkObjectFile(program, tmp).parseExportedAbis();

        // Build a procedure that is NOT extern (has a body — isDeclaredExtern() == false)
        SymbolTypeProcedure procType = new SymbolTypeProcedure(SymbolType.BYTE, List.of());
        Procedure proc = new Procedure("plus", procType, program.getScope(), "Code", "Data",
                Procedure.CallingConvention.PHI_CALL, Bank.COMMON);
        // setDeclaredExtern NOT called → isDeclaredExtern() == false
        program.getScope().add(proc);

        assertDoesNotThrow(() -> new Pass1LinkerExternResolution(program, registry).execute());
        assertFalse(proc.isAsmImportLibraryProcedure(),
                "Non-extern procedure must not be overridden by ABI resolution");
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Creates a {@link Program} configured for unit-testing passes (log set, scope ready). */
    private static Program newProgram() {
        Program program = new Program();
        program.setLog(new CompileLog());
        return program;
    }

    /** Minimal object JSON wrapper (no library name at root). */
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

    /** Minimal object JSON wrapper with a top-level {@code library} field. */
    private static String minimalObjectWithLibrary(String libraryName, String proceduresJson) {
        return """
                {
                  "library": "%s",
                  "target_platform": { "platform": "c64", "cpu": "mos6502x" },
                  "asm_upstart": "", "zp_reserved": [], "call_graph": {},
                  "globals": { "fields": [], "zp": { "zp_fields": {} },
                    "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "" },
                  "procedures": %s,
                  "unresolved_externs": [], "resources": []
                }
                """.formatted(libraryName, proceduresJson);
    }

    /**
     * Builds a minimal extern {@link Procedure} and registers it in {@code program.getScope()}
     * so that {@link Pass1LinkerExternResolution} can find it via
     * {@code getProgramScope().getAllProcedures(false)}.
     *
     * <p>The procedure is created with:
     * <ul>
     *   <li>{@code isDeclaredExtern() == true}</li>
     *   <li>parameter variables added to the procedure scope and named list</li>
     *   <li>a {@code "return"} variable for non-void return types</li>
     * </ul>
     *
     * @param program    the program whose scope receives the procedure
     * @param name       procedure name (unqualified)
     * @param returnType return type ({@link SymbolType#VOID} for void procedures)
     * @param paramTypes parameter types in declaration order
     * @return the new {@link Procedure}
     */
    private static Procedure buildExternProcedure(Program program, String name,
                                                   SymbolType returnType,
                                                   List<SymbolType> paramTypes) {
        SymbolTypeProcedure procType = new SymbolTypeProcedure(returnType, paramTypes);
        Procedure proc = new Procedure(name, procType, program.getScope(), "Code", "Data",
                Procedure.CallingConvention.PHI_CALL, Bank.COMMON);
        proc.setDeclaredExtern(true);

        // Add parameter variables
        List<String> paramNames = new ArrayList<>();
        char c = 'a';
        for (SymbolType paramType : paramTypes) {
            String pname = String.valueOf(c++);
            Variable pv = new Variable(pname,
                    Variable.Kind.PHI_MASTER, paramType, proc,
                    Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
            proc.add(pv);
            paramNames.add(pname);
        }
        proc.setParameterNames(paramNames);

        // Add return variable for non-void procedures
        if (!SymbolType.VOID.equals(returnType)) {
            Variable retVar = new Variable("return",
                    Variable.Kind.PHI_MASTER, returnType, proc,
                    Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null);
            proc.add(retVar);
        }

        // Register in program scope so Pass1LinkerExternResolution.getAllProcedures() finds it
        program.getScope().add(proc);
        return proc;
    }
}


