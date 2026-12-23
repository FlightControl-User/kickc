package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class TestAssignmentWideShiftFragments {

    @Test
    void compile32BitRolsInStrictMode(@TempDir Path output) throws IOException {
        var program = FragmentCompilation.compile(output, Path.of("src/test/kc/32bit-rols.c"), "c64", false);
        assertFalse(program.isWarnFragmentMissing());
    }

    @Test
    public void zeroCountWideShiftRoutesAsCopy() {
        assertEquals("lda {z2}\nsta {z1}\nlda {z2}+1\nsta {z1}+1", generate("vwuz1=vwuz2_rol_0"));
        assertEquals("lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda {m2}+2\nsta {m1}+2\nlda {m2}+3\nsta {m1}+3", generate("vdum1=vdum2_ror_0"));
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}
