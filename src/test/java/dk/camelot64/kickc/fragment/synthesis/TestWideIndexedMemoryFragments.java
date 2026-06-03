package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestWideIndexedMemoryFragments {

    @Test
    public void wideIndexedAndIndirectStoresAndRmwSolve() {
        List<String> signatures = List.of(
                "_deref_pwuz1=vwum2",
                "pwuz1_derefidx_vbuyy=vwum2",
                "pwuz1_derefidx_vbuyy=pwuz2_derefidx_vbuyy",
                "pwuz1_derefidx_vbuyy=pwuz1_derefidx_vbuyy_plus_vwum2",
                "pwuz1_derefidx_vbuyy=_inc_pwuz1_derefidx_vbuyy",
                "pwuz1_derefidx_vbuyy=_dec_pwuz1_derefidx_vbuyy");

        for (String signatureText : signatures) {
            AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                    AsmFragmentSignature.parse(signatureText),
                    TargetCpu.MOS6502);
            assertNotNull(template, signatureText);
            String asm = template.getBody();
            assertTrue(asm.contains("sta ({z1}),y"), signatureText + "\n" + asm);
            assertFalse(asm.contains("sta $fe"), signatureText + "\n" + asm);
            assertFalse(asm.contains("sty $fd"), signatureText + "\n" + asm);
        }
    }

    @Test
    public void wideIndexedRmwUsesCarryChainAcrossBytes() {
        String plusAsm = generate("pwuz1_derefidx_vbuyy=pwuz1_derefidx_vbuyy_plus_vwum2");
        assertTrue(plusAsm.contains("clc"), plusAsm);
        assertTrue(plusAsm.contains("adc {m2}"), plusAsm);
        assertTrue(plusAsm.contains("adc {m2}+1"), plusAsm);

        String incAsm = generate("pwuz1_derefidx_vbuyy=_inc_pwuz1_derefidx_vbuyy");
        assertTrue(incAsm.contains("adc #$01"), incAsm);
        assertTrue(incAsm.contains("adc #$00"), incAsm);

        String decAsm = generate("pwuz1_derefidx_vbuyy=_dec_pwuz1_derefidx_vbuyy");
        assertTrue(decAsm.contains("sec"), decAsm);
        assertTrue(decAsm.contains("sbc #$01"), decAsm);
        assertTrue(decAsm.contains("sbc #$00"), decAsm);
        assertFalse(decAsm.contains("sty $fd"), decAsm);
    }

    @Test
    public void wideIndexedCopyUsesDirectIndirectY() {
        String copyAsm = generate("pwuz1_derefidx_vbuyy=pwuz2_derefidx_vbuyy");
        assertTrue(copyAsm.contains("lda ({z2}),y"), copyAsm);
        assertTrue(copyAsm.contains("sta ({z1}),y"), copyAsm);
        assertFalse(copyAsm.contains("$fc"), copyAsm);
        assertFalse(copyAsm.contains("$fe"), copyAsm);
        assertFalse(copyAsm.contains("$fd"), copyAsm);
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}



