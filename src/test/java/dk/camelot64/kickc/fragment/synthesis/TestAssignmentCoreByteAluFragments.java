package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestAssignmentCoreByteAluFragments {

    @Test
    public void accumulatorAluWithLiteralRhsSolvesDirectly() {
        assertEquals("clc\nadc #$01", generate("vbuaa=vbuaa_plus_1"));
        assertEquals("clc\nadc #$02", generate("vbuaa=vbuaa_plus_2"));
    }

    @Test
    public void byteMemoryAluDestinationSolves() {
        assertEquals("inc {m1}", generate("vbum1=vbum1_plus_1"));
        assertEquals("inx\nstx {m1}", generate("vbum1=vbuxx_plus_1"));
        assertEquals("iny\nsty {m1}", generate("vbum1=vbuyy_plus_1"));

        String xorAsm = generate("vbum1=vbum1_bxor_vbuc1");
        assertTrue(xorAsm.contains("lda {m1}"), xorAsm);
        assertTrue(xorAsm.contains("eor #{c1}"), xorAsm);
        assertTrue(xorAsm.contains("sta {m1}"), xorAsm);
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}
