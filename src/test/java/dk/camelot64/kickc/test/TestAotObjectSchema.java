package dk.camelot64.kickc.test;

import dk.camelot64.kickc.linker.*;
import dk.camelot64.kickc.model.Program;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CS1 scaffold for AOT object schema tests.
 *
 * <p>This class intentionally starts as a fast guard and will be expanded with
 * object write/read round-trip assertions when ABI/unresolved sections are wired.
 */
public class TestAotObjectSchema {

    @Test
    public void testAotFixtureFolderExists() {
        Path aotRoot = Path.of("src/test/kc/aotlinker");
        assertTrue(Files.exists(aotRoot), "Missing AOT fixture root: " + aotRoot.toAbsolutePath());
    }

    @Test
    public void testParseAbiAndUnresolvedExternsFromObjectJson() throws IOException {
        Path tmpObject = Files.createTempFile("kickc-aot-schema", ".o");
        Files.writeString(tmpObject, """
                    {
                      "target_platform": { "platform": "c64", "cpu": "mos6502x" },
                      "asm_upstart": "",
                      "zp_reserved": [0,1],
                      "call_graph": { "plus": [] },
                      "globals": {
                        "fields": [],
                        "zp": { "zp_fields": {} },
                        "asm_begin": "",
                        "asm_constants": "",
                        "asm_variables": "",
                        "asm_end": ""
                      },
                      "procedures": {
                        "plus": {
                          "calling_convention": "varcall",
                          "exported": true,
                          "asm_begin": "",
                          "asm_constants": "",
                          "asm_variables": "",
                          "asm_end": "",
                          "abi": {
                            "params": [
                              { "name": "a", "type": "vbu", "register": "X", "size": 1 },
                              { "name": "b", "type": "vbu", "register": "ZP", "zp_addr": 6, "size": 1 }
                            ],
                            "returns": { "name": "return", "type": "vbu", "register": "A", "size": 1 }
                          },
                          "local": {
                            "fields": [
                              { "name": "b", "type": "vbu", "register": "ZP", "zp_addr": 6, "size": 1 }
                            ]
                          },
                          "zp": { "zp_fields": {} }
                        }
                      },
                      "unresolved_externs": [
                        { "name": "cbm_clear", "type_signature": "vvo()" },
                        { "name": "cbm_plot", "type_signature": "vvo(vbu,vbu,vbu)" }
                      ],
                      "resources": []
                    }
                    """);

        Program program = new Program();
        LinkObjectFile linkObjectFile = new LinkObjectFile(program, tmpObject);
        linkObjectFile.readObjectFile();

        List<LinkObjectFile.UnresolvedExtern> unresolvedExterns = linkObjectFile.parseUnresolvedExterns();
        assertEquals(2, unresolvedExterns.size());
        assertEquals("cbm_clear", unresolvedExterns.get(0).getName());
        assertEquals("vvo(vbu,vbu,vbu)", unresolvedExterns.get(1).getTypeSignature());

        LinkLibrary linkLibrary = new LinkLibrary(null, program);
        LinkProcedures procedures = linkObjectFile.parseProcedures(linkLibrary);
        LinkProcedure plus = procedures.getProcedure("plus", null);
        assertNotNull(plus);
        assertTrue(plus.hasAbi());

        // calling_convention comes from procedure root (not from inside abi)
        assertEquals("varcall", plus.getAbi().getCallingConvention());

        assertEquals(2, plus.getAbi().getParams().size());

        // First param: register=X (CPU register, no zp_addr)
        LinkProcedure.ProcedureAbi.AbiBinding paramA = plus.getAbi().getParams().get(0);
        assertEquals("a", paramA.getName());
        assertEquals("X", paramA.getRegister());
        assertNull(paramA.getZpAddr());
        assertNull(paramA.getMemRef());

        // Second param: register=ZP with zp_addr=6
        LinkProcedure.ProcedureAbi.AbiBinding paramB = plus.getAbi().getParams().get(1);
        assertEquals("b", paramB.getName());
        assertEquals("ZP", paramB.getRegister());
        assertEquals(Integer.valueOf(6), paramB.getZpAddr());
        assertNull(paramB.getMemRef());

        // Return: register=A
        assertNotNull(plus.getAbi().getReturns());
        assertEquals("A", plus.getAbi().getReturns().getRegister());
    }

    // -----------------------------------------------------------------------
    // Additional schema structure tests
    // -----------------------------------------------------------------------

    /** Void procedure must NOT have a returns binding. */
    @Test
    public void testVoidProcedureOmitsReturns() throws IOException {
        Path tmp = Files.createTempFile("kickc-aot-void", ".o");
        Files.writeString(tmp, """
                {
                  "target_platform": { "platform": "c64", "cpu": "mos6502x" },
                  "asm_upstart": "",
                  "zp_reserved": [],
                  "call_graph": { "init": [] },
                  "globals": { "fields": [], "zp": { "zp_fields": {} },
                    "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "" },
                  "procedures": {
                    "init": {
                      "calling_convention": "varcall",
                      "exported": true,
                      "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "",
                      "abi": { "params": [] },
                      "local": { "fields": [] },
                      "zp": { "zp_fields": {} }
                    }
                  },
                  "unresolved_externs": [],
                  "resources": []
                }
                """);
        Program program = new Program();
        LinkObjectFile lof = new LinkObjectFile(program, tmp);
        lof.readObjectFile();
        LinkProcedure init = lof.parseProcedures(new LinkLibrary(null, program)).getProcedure("init", null);
        assertNotNull(init);
        assertTrue(init.hasAbi());
        assertNull(init.getAbi().getReturns(), "Void procedure must not have a returns binding");
        assertEquals(0, init.getAbi().getParams().size());
    }

    /** MEM binding must carry mem_ref and no zp_addr. */
    @Test
    public void testMemBindingHasMemRefAndNoZpAddr() throws IOException {
        Path tmp = Files.createTempFile("kickc-aot-mem", ".o");
        Files.writeString(tmp, """
                {
                  "target_platform": { "platform": "c64", "cpu": "mos6502x" },
                  "asm_upstart": "",
                  "zp_reserved": [],
                  "call_graph": { "draw": [] },
                  "globals": { "fields": [], "zp": { "zp_fields": {} },
                    "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "" },
                  "procedures": {
                    "draw": {
                      "calling_convention": "varcall",
                      "exported": true,
                      "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "",
                      "abi": {
                        "params": [
                          { "name": "x", "type": "vbu", "register": "MEM", "mem_ref": "draw__x", "size": 1 }
                        ]
                      },
                      "local": { "fields": [
                        { "name": "x", "type": "vbu", "register": "MEM", "mem_ref": "draw__x", "size": 1 }
                      ]},
                      "zp": { "zp_fields": {} }
                    }
                  },
                  "unresolved_externs": [],
                  "resources": []
                }
                """);
        Program program = new Program();
        LinkObjectFile lof = new LinkObjectFile(program, tmp);
        lof.readObjectFile();
        LinkProcedure draw = lof.parseProcedures(new LinkLibrary(null, program)).getProcedure("draw", null);
        assertNotNull(draw);
        assertTrue(draw.hasAbi());
        LinkProcedure.ProcedureAbi.AbiBinding paramX = draw.getAbi().getParams().get(0);
        assertEquals("MEM", paramX.getRegister());
        assertEquals("draw__x", paramX.getMemRef());
        assertNull(paramX.getZpAddr(), "MEM binding must not have zp_addr");
    }

    /** Non-exported procedure may omit abi entirely. */
    @Test
    public void testNonExportedProcedureMayOmitAbi() throws IOException {
        Path tmp = Files.createTempFile("kickc-aot-internal", ".o");
        Files.writeString(tmp, """
                {
                  "target_platform": { "platform": "c64", "cpu": "mos6502x" },
                  "asm_upstart": "",
                  "zp_reserved": [],
                  "call_graph": { "helper": [] },
                  "globals": { "fields": [], "zp": { "zp_fields": {} },
                    "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "" },
                  "procedures": {
                    "helper": {
                      "calling_convention": "varcall",
                      "exported": false,
                      "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "",
                      "local": { "fields": [
                        { "name": "tmp", "type": "vbu", "register": "ZP", "zp_addr": 4, "size": 1 }
                      ]},
                      "zp": { "zp_fields": {} }
                    }
                  },
                  "unresolved_externs": [],
                  "resources": []
                }
                """);
        Program program = new Program();
        LinkObjectFile lof = new LinkObjectFile(program, tmp);
        lof.readObjectFile();
        LinkProcedure helper = lof.parseProcedures(new LinkLibrary(null, program)).getProcedure("helper", null);
        assertNotNull(helper);
        assertFalse(helper.hasAbi(), "Non-exported procedure may omit abi");
    }

    /** calling_convention must be read from procedure root, not from inside abi. */
    @Test
    public void testCallingConventionAtProcedureRoot() throws IOException {
        Path tmp = Files.createTempFile("kickc-aot-cc", ".o");
        Files.writeString(tmp, """
                {
                  "target_platform": { "platform": "c64", "cpu": "mos6502x" },
                  "asm_upstart": "",
                  "zp_reserved": [],
                  "call_graph": { "proc": [] },
                  "globals": { "fields": [], "zp": { "zp_fields": {} },
                    "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "" },
                  "procedures": {
                    "proc": {
                      "calling_convention": "stackcall",
                      "exported": true,
                      "asm_begin": "", "asm_constants": "", "asm_variables": "", "asm_end": "",
                      "abi": { "params": [] },
                      "local": { "fields": [] },
                      "zp": { "zp_fields": {} }
                    }
                  },
                  "unresolved_externs": [],
                  "resources": []
                }
                """);
        Program program = new Program();
        LinkObjectFile lof = new LinkObjectFile(program, tmp);
        lof.readObjectFile();
        LinkProcedure proc = lof.parseProcedures(new LinkLibrary(null, program)).getProcedure("proc", null);
        assertNotNull(proc);
        assertTrue(proc.hasAbi());
        // calling_convention read from procedure root ("stackcall" without leading __)
        assertEquals("stackcall", proc.getAbi().getCallingConvention());
    }
}

