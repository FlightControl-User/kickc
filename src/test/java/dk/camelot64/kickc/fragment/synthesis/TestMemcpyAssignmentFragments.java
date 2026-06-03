package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestMemcpyAssignmentFragments {

    @Test
    public void zeroPagePointerMemcpyConstantSizeSolvesToTypedLoop() {
        String asm = generate("_deref_pvoz1=_deref_pvoz2_memcpy_vbuc1");
        assertTrue(asm.contains("ldy #0"), asm);
        assertTrue(asm.contains("lda ({z2}),y"), asm);
        assertTrue(asm.contains("sta ({z1}),y"), asm);
        assertTrue(asm.contains("cpy #{c1}"), asm);
        assertTrue(asm.contains("bne !-"), asm);
        assertFalse(asm.contains("$fd"), asm);
        assertFalse(asm.contains("$fe"), asm);
    }

    @Test
    public void zeroPagePointerMemcpyXSizeSolvesToTypedLoop() {
        String asm = generate("_deref_pvoz1=_deref_pvoz2_memcpy_vbuxx");
        assertTrue(asm.contains("ldy #0"), asm);
        assertTrue(asm.contains("lda ({z2}),y"), asm);
        assertTrue(asm.contains("sta ({z1}),y"), asm);
        assertTrue(asm.contains("dex"), asm);
        assertTrue(asm.contains("bne !-"), asm);
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}
