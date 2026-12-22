package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class TestAssignmentByteWidenFragments {

    @Test
    public void implicitSignedByteToWideSignExtends() {
        assertEquals("sta {m1}\nora #$7f\nbmi !+\nlda #0\n!:\nsta {m1}+1", generate("vwsm1=vbsaa"));
        assertEquals("sta {m1}\nora #$7f\nbmi !+\nlda #0\n!:\nsta {m1}+1\nsta {m1}+2\nsta {m1}+3", generate("vdsm1=vbsaa"));
    }

    @Test
    public void implicitUnsignedByteToWideZeroExtends() {
        assertEquals("sta {m1}\nlda #0\nsta {m1}+1", generate("vwsm1=vbuaa"));
        assertEquals("lda #{c1}\nsta {m1}\nlda #0\nsta {m1}+1", generate("vwum1=vbuc1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"vbuaa", "vbuxx", "vbuyy", "vbsaa", "vbsxx", "vbsyy"})
    void implicitAndExplicitRegisterWideningShareTheSameStores(String input) {
        assertEquals(generate("vwuz1=_word_" + input), generate("vwuz1=" + input));
        assertEquals(generate("vdum1=_dword_" + input), generate("vdum1=" + input));
    }

    @Test
    void passUnsignedByteInXToWordParameter() {
        assertEquals("stx {z1}\nlda #0\nsta {z1}+1", generate("vwuz1=vbuxx"));
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}
