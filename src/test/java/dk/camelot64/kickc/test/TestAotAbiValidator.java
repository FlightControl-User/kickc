package dk.camelot64.kickc.test;

import dk.camelot64.kickc.linker.*;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.types.SymbolType;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link AotAbiValidator} — AOT2 signature validation.
 *
 * <p>Tests validate that parameter count, parameter types, return type and
 * calling-convention checks work correctly against hand-crafted {@code .o} fixtures
 * loaded via {@link AotLinkObjectFile}.
 */
public class TestAotAbiValidator {

    // -----------------------------------------------------------------------
    // Helper: load a single exported ABI from an inline JSON string
    // -----------------------------------------------------------------------

    private AotProcedureAbi loadAbi(String procedureName, String json) throws IOException {
        Path tmp = Files.createTempFile("kickc-aot-validator", ".o");
        Files.writeString(tmp, json);
        Program program = new Program();
        AotLinkObjectFile lof = new AotLinkObjectFile(program, tmp);
        var abis = lof.parseExportedAbis();
        assertFalse(abis.isEmpty(), "Expected at least one exported ABI in fixture");
        AotProcedureAbi abi = abis.get(procedureName);
        assertNotNull(abi, "Expected ABI for procedure '" + procedureName + "'");
        return abi;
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

    // -----------------------------------------------------------------------
    // parseExportedAbis — basic round-trip
    // -----------------------------------------------------------------------

    @Test
    public void testParseExportedAbisReturnsOnlyExported() throws IOException {
        String json = minimalObject("""
                {
                  "exported_fn": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": { "params": [ { "name":"a","type":"vbu","register":"X","size":1 } ],
                             "returns": { "name":"return","type":"vbu","register":"A","size":1 } },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  },
                  "internal_fn": {
                    "calling_convention": "varcall", "exported": false,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp = Files.createTempFile("kickc-aot-exported", ".o");
        Files.writeString(tmp, json);
        Program program = new Program();
        AotLinkObjectFile lof = new AotLinkObjectFile(program, tmp);
        var abis = lof.parseExportedAbis();
        assertEquals(1, abis.size(), "Only exported_fn should be in map");
        assertTrue(abis.containsKey("exported_fn"));
        assertFalse(abis.containsKey("internal_fn"));
    }

    @Test
    public void testParseExportedAbisCallingConventionAndBindings() throws IOException {
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": [
                        { "name":"a", "type":"vbu", "register":"X", "size":1 },
                        { "name":"b", "type":"vbu", "register":"ZP", "zp_addr":6, "size":1 }
                      ],
                      "returns": { "name":"return", "type":"vbu", "register":"A", "size":1 }
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        AotProcedureAbi abi = loadAbi("plus", json);
        assertEquals("varcall", abi.getCallingConvention());
        assertEquals(2, abi.getParams().size());
        assertEquals(AotProcedureAbi.RegisterKind.X,  abi.getParams().get(0).getRegister());
        assertEquals(AotProcedureAbi.RegisterKind.ZP, abi.getParams().get(1).getRegister());
        assertEquals(Integer.valueOf(6), abi.getParams().get(1).getZpAddr());
        assertNotNull(abi.getReturns());
        assertEquals(AotProcedureAbi.RegisterKind.A, abi.getReturns().getRegister());
    }

    // -----------------------------------------------------------------------
    // AotAbiRegistry — duplicate export detection
    // -----------------------------------------------------------------------

    @Test
    public void testRegistryDuplicateExportThrows() throws IOException {
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": { "params": [], "returns": { "name":"return","type":"vbu","register":"A","size":1 } },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        Path tmp1 = Files.createTempFile("kickc-aot-dup1", ".o");
        Files.writeString(tmp1, json);
        Path tmp2 = Files.createTempFile("kickc-aot-dup2", ".o");
        Files.writeString(tmp2, json);

        Program program = new Program();
        AotAbiRegistry registry = new AotAbiRegistry();
        AotLinkObjectFile lof1 = new AotLinkObjectFile(program, tmp1);
        for (var e : lof1.parseExportedAbis().entrySet())
            registry.register(e.getKey(), e.getValue());

        AotLinkObjectFile lof2 = new AotLinkObjectFile(program, tmp2);
        assertThrows(CompileError.class, () -> {
            for (var e : lof2.parseExportedAbis().entrySet())
                registry.register(e.getKey(), e.getValue());
        }, "Registering the same name twice must throw");
    }

    // -----------------------------------------------------------------------
    // AotAbiValidator.validate() — pass cases
    // -----------------------------------------------------------------------

    @Test
    public void testValidatePassExactMatch() throws IOException {
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": [
                        { "name":"a", "type":"vbu", "register":"X", "size":1 },
                        { "name":"b", "type":"vbu", "register":"A", "size":1 }
                      ],
                      "returns": { "name":"return", "type":"vbu", "register":"A", "size":1 }
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        AotProcedureAbi abi = loadAbi("plus", json);

        // Build a consumer-side procedure that matches exactly
        Procedure proc = buildProcedure("plus", SymbolType.BYTE,
                List.of(SymbolType.BYTE, SymbolType.BYTE));

        assertDoesNotThrow(() -> new AotAbiValidator().validate(proc, abi));
    }

    @Test
    public void testValidatePassVoidProcedure() throws IOException {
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
        AotProcedureAbi abi = loadAbi("init", json);
        Procedure proc = buildProcedure("init", SymbolType.VOID, List.of());
        assertDoesNotThrow(() -> new AotAbiValidator().validate(proc, abi));
    }

    // -----------------------------------------------------------------------
    // AotAbiValidator.validate() — fail cases
    // -----------------------------------------------------------------------

    @Test
    public void testValidateFailParamCountMismatch() throws IOException {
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
        AotProcedureAbi abi = loadAbi("plus", json);
        // Consumer declares 2 params but library exports 1
        Procedure proc = buildProcedure("plus", SymbolType.BYTE,
                List.of(SymbolType.BYTE, SymbolType.BYTE));
        CompileError ex = assertThrows(CompileError.class,
                () -> new AotAbiValidator().validate(proc, abi));
        assertTrue(ex.getMessage().contains("ABI mismatch"), "Expected 'ABI mismatch' in: " + ex.getMessage());
        assertTrue(ex.getMessage().contains("declares 2 params"), ex.getMessage());
    }

    @Test
    public void testValidateFailParamTypeMismatch() throws IOException {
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
        AotProcedureAbi abi = loadAbi("plus", json);
        // Consumer declares 1 SIGNED byte param but library exports UNSIGNED byte
        Procedure proc = buildProcedure("plus", SymbolType.BYTE,
                List.of(SymbolType.SBYTE));
        CompileError ex = assertThrows(CompileError.class,
                () -> new AotAbiValidator().validate(proc, abi));
        assertTrue(ex.getMessage().contains("ABI mismatch"), ex.getMessage());
        assertTrue(ex.getMessage().contains("type"), ex.getMessage());
    }

    @Test
    public void testValidateFailReturnTypeMismatch() throws IOException {
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": [],
                      "returns": { "name":"return","type":"vwu","register":"A","size":2 }
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        AotProcedureAbi abi = loadAbi("plus", json);
        // Consumer declares byte return but library exports word return
        Procedure proc = buildProcedure("plus", SymbolType.BYTE, List.of());
        CompileError ex = assertThrows(CompileError.class,
                () -> new AotAbiValidator().validate(proc, abi));
        assertTrue(ex.getMessage().contains("return type"), ex.getMessage());
    }

    @Test
    public void testValidateFailVoidVsNonVoidReturn() throws IOException {
        String json = minimalObject("""
                {
                  "plus": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": []
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        AotProcedureAbi abi = loadAbi("plus", json);
        // Consumer declares non-void return but library is void
        Procedure proc = buildProcedure("plus", SymbolType.BYTE, List.of());
        CompileError ex = assertThrows(CompileError.class,
                () -> new AotAbiValidator().validate(proc, abi));
        assertTrue(ex.getMessage().contains("return type"), ex.getMessage());
    }

    // -----------------------------------------------------------------------
    // buildTypeSignature helper
    // -----------------------------------------------------------------------

    @Test
    public void testBuildTypeSignatureVoid() {
        Procedure proc = buildProcedure("init", SymbolType.VOID, List.of());
        assertEquals("vvo()", AotAbiValidator.buildTypeSignature(proc));
    }

    @Test
    public void testBuildTypeSignatureNonVoid() {
        Procedure proc = buildProcedure("plus", SymbolType.BYTE,
                List.of(SymbolType.BYTE, SymbolType.BYTE));
        assertEquals("vbu(vbu,vbu)", AotAbiValidator.buildTypeSignature(proc));
    }

    // -----------------------------------------------------------------------
    // MEM binding round-trip
    // -----------------------------------------------------------------------

    @Test
    public void testParseMemBinding() throws IOException {
        String json = minimalObject("""
                {
                  "draw": {
                    "calling_convention": "varcall", "exported": true,
                    "asm_begin":"","asm_constants":"","asm_variables":"","asm_end":"",
                    "abi": {
                      "params": [
                        { "name":"x","type":"vbu","register":"MEM","mem_ref":"draw__x","size":1 }
                      ]
                    },
                    "local": { "fields": [] }, "zp": { "zp_fields": {} }
                  }
                }
                """);
        AotProcedureAbi abi = loadAbi("draw", json);
        assertEquals(1, abi.getParams().size());
        AotProcedureAbi.AotRegisterBinding p = abi.getParams().get(0);
        assertEquals(AotProcedureAbi.RegisterKind.MEM, p.getRegister());
        assertEquals("draw__x", p.getMemRef());
        assertNull(p.getZpAddr());
    }

    // -----------------------------------------------------------------------
    // Test helper: construct a minimal consumer-side Procedure
    // -----------------------------------------------------------------------

    private static Procedure buildProcedure(String name, SymbolType returnType,
                                             List<SymbolType> paramTypes) {
        dk.camelot64.kickc.model.types.SymbolTypeProcedure procType =
                new dk.camelot64.kickc.model.types.SymbolTypeProcedure(returnType, paramTypes);
        dk.camelot64.kickc.model.symbols.ProgramScope scope =
                new dk.camelot64.kickc.model.symbols.ProgramScope();
        dk.camelot64.kickc.model.symbols.Bank bank = dk.camelot64.kickc.model.symbols.Bank.COMMON;
        Procedure proc = new Procedure(name, procType, scope, "Code", "Data",
                Procedure.CallingConvention.PHI_CALL, bank);

        // Add parameter variables to the procedure scope and parameter list
        List<String> paramNames = new java.util.ArrayList<>();
        char paramName = 'a';
        for (SymbolType paramType : paramTypes) {
            String pname = String.valueOf(paramName++);
            dk.camelot64.kickc.model.symbols.Variable pv =
                    new dk.camelot64.kickc.model.symbols.Variable(
                            pname,
                            dk.camelot64.kickc.model.symbols.Variable.Kind.PHI_MASTER,
                            paramType, proc,
                            dk.camelot64.kickc.model.symbols.Variable.MemoryArea.ZEROPAGE_MEMORY,
                            "Data", null);
            proc.add(pv);
            paramNames.add(pname);
        }
        proc.setParameterNames(paramNames);

        return proc;
    }
}


