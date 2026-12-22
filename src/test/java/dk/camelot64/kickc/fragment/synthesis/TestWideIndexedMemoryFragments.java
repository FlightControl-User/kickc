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
    public void wideIndexedAndIndirectStoresAndRmwSolve() throws java.io.IOException {
        List<String> signatures = List.of(
                "_deref_pwuz1=vwum2",
                "pwuz1_derefidx_vbuyy=vwum2",
                "pwuz1_derefidx_vbuyy=pwuz2_derefidx_vbuyy",
                "pwuz1_derefidx_vbuyy=pwuz1_derefidx_vbuyy_plus_vwum2",
                "pwuz1_derefidx_vbuyy=_inc_pwuz1_derefidx_vbuyy",
                "pwuz1_derefidx_vbuyy=_dec_pwuz1_derefidx_vbuyy");

        Mos6502CorpusVerifier.verifyGenerated(signatures,
                java.nio.file.Path.of("target/fragment-verification/indexed-rmw"));
        for (String name : signatures) {
            String asm = generate(name);
            assertTrue(asm.lines().filter(line -> line.startsWith("sta (") && line.endsWith("),y")).count() == 2, asm);
        }
    }

    @Test
    public void wideIndexedRmwUsesCarryChainAcrossBytes() {
        String plusAsm = generate("pwuz1_derefidx_vbuyy=pwuz1_derefidx_vbuyy_plus_vwum2");
        assertTrue(plusAsm.contains("clc"), plusAsm);
        assertTrue(plusAsm.contains("adc {m2}"), plusAsm);
        assertTrue(plusAsm.contains("adc {m2}+1"), plusAsm);

        String incAsm = generate("pwuz1_derefidx_vbuyy=_inc_pwuz1_derefidx_vbuyy");
        assertTrue(incAsm.contains("adc #1"), incAsm);
        assertTrue(incAsm.contains("adc #0"), incAsm);

        String decAsm = generate("pwuz1_derefidx_vbuyy=_dec_pwuz1_derefidx_vbuyy");
        assertTrue(decAsm.contains("sec"), decAsm);
        assertTrue(decAsm.contains("sbc #1"), decAsm);
        assertTrue(decAsm.contains("sbc #0"), decAsm);
        assertFalse(decAsm.contains("sty $fd"), decAsm);
    }

    @Test
    public void wideIndexedCopyPropagatesPageCarryForEachPointer() {
        String body = generate("pwuz1_derefidx_vbuyy=pwuz2_derefidx_vbuyy");
        assertTrue(body.contains("adc {z1}"), body);
        assertTrue(body.contains("adc {z2}"), body);
        assertTrue(body.lines().filter(line -> line.equals("adc #$00") || line.equals("adc #0")).count() == 2, body);
        // Both pointer values are already safe in scratch. Store the low byte immediately.
        assertTrue(body.indexOf("lda (") < body.indexOf("sta (")
                && body.indexOf("sta (") < body.lastIndexOf("lda ("), body);
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}



