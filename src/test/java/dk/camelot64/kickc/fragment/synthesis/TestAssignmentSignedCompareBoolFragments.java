package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestAssignmentSignedCompareBoolFragments {

    @Test
    public void signedAccumulatorCompareToBoolUsesDirectCompareForEquality() {
        assertEquals("cmp #{c1}\nbne !+\nlda #1\nbne !++\n!:\nlda #0\n!:", generate("vboaa=vbsaa_eq_vbsc1"));
    }

    @Test
    public void signedAccumulatorCompareToBoolUsesOverflowSafeOrderCompare() {
        String ltAsm = generate("vboaa=vbsaa_lt_vbsc1");
        assertTrue(ltAsm.contains("sec\nsbc #{c1}\nbvc !+\neor #$80"), ltAsm);
        assertTrue(ltAsm.contains("bpl !+\nlda #1"), ltAsm);

        String geAsm = generate("vboaa=vbsaa_ge_vbsc1");
        assertTrue(geAsm.contains("sec\nsbc #{c1}\nbvc !+\neor #$80"), geAsm);
        assertTrue(geAsm.contains("bmi !+\nlda #1"), geAsm);
    }

    @Test
    public void signedRegisterCompareToZeroMaterializesBool() {
        assertEquals("cpx #0\nbmi !+\nlda #1\nbne !++\n!:\nlda #0\n!:\ntax", generate("vboxx=vbsxx_ge_0"));
        assertEquals("cpy #0\nbpl !+\nlda #1\nbne !++\n!:\nlda #0\n!:\ntay", generate("vboyy=vbsyy_lt_0"));
    }

    @Test
    public void signedMemoryCompareToZeroUsesLoadFlagsWithoutSubtractingZero() {
        String ltAsm = generate("vboaa=vbsm1_lt_0");
        assertEquals("lda {m1}\nbpl !+\nlda #1\nbne !++\n!:\nlda #0\n!:", ltAsm);
        assertFalse(ltAsm.contains("sbc #0"), ltAsm);

        String geAsm = generate("vboaa=vbsm1_ge_0");
        assertEquals("lda {m1}\nbmi !+\nlda #1\nbne !++\n!:\nlda #0\n!:", geAsm);
        assertFalse(geAsm.contains("sbc #0"), geAsm);
    }

    @Test
    public void signedCompareToBoolCanStoreToMemoryDestination() {
        assertEquals("sec\nsbc #{c1}\nbvc !+\neor #$80\n!:\nbpl !+\nlda #1\nbne !++\n!:\nlda #0\n!:\nsta {m1}",
                generate("vbom1=vbsaa_lt_vbsc1"));
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}
