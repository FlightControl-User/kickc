package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.asm.AsmProgram;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestStructFragmentConstruction {
    @Test
    void classicStructAssignmentsCarryTheActualSizeToTheFragment(@TempDir Path dir) throws IOException {
        var program = FragmentCompilation.compile(dir, """
                #pragma struct_model(classic)
                #pragma var_model(struct_mem)
                typedef struct Triple { unsigned char a, b, c; } Triple;
                typedef struct Page { unsigned char bytes[256]; } Page;
                unsigned char * const out = (unsigned char *)0x0400;

                void main() {
                    Triple a, b;
                    Page p, q;
                    a.c = out[3];
                    b = a;
                    p.bytes[255] = out[4];
                    q = p;
                    out[0] = b.c;
                    out[1] = q.bytes[255];
                }
                """);
        String asm = program.getAsm().toString(new AsmProgram.AsmPrintState(true), program);
        assertTrue(asm.lines().anyMatch(line -> line.contains("SIZEOF_STRUCT_TRIPLE")
                && line.contains("_deref_pssc1=_deref_pssc2_memcpy_vbuc3")), asm);
        assertTrue(asm.lines().anyMatch(line -> line.contains("SIZEOF_STRUCT_PAGE")
                && line.contains("_deref_pssc1=_deref_pssc2_memcpy_vwuc3")), asm);
        assertFalse(asm.contains("vssm1=vssm2"), asm);
    }
}
