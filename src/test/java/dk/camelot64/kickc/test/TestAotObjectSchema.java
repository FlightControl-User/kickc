package dk.camelot64.kickc.test;

import dk.camelot64.kickc.linker.*;
import dk.camelot64.kickc.model.Program;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
                        "zp": { "zp_fields": {} },
                        "asm_begin": "",
                        "asm_constants": "",
                        "asm_variables": "",
                        "asm_end": ""
                      },
                      "procedures": {
                        "plus": {
                          "zp": { "zp_fields": {} },
                          "exported": true,
                          "asm_begin": "",
                          "asm_constants": "",
                          "asm_variables": "",
                          "asm_end": "",
                          "abi": {
                            "calling_convention": "varcall",
                            "params": [
                              { "name": "a", "type": "vbu", "register": "X", "size": 1 },
                              { "name": "b", "type": "vbu", "register": "zp(1)", "size": 1 }
                            ],
                            "returns": { "name": "return", "type": "vbu", "register": "A", "size": 1 }
                          }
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
        assertEquals("varcall", plus.getAbi().getCallingConvention());
        assertEquals(2, plus.getAbi().getParams().size());
        assertEquals("zp(1)", plus.getAbi().getParams().get(1).getRegister());
        assertNotNull(plus.getAbi().getReturns());
        assertEquals("A", plus.getAbi().getReturns().getRegister());
    }
}

