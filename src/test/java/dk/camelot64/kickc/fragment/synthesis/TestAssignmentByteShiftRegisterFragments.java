package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class TestAssignmentByteShiftRegisterFragments {

    @Test
    public void accumulatorShiftByYUsesCountdownLoop() {
        assertEquals("cpy #0\nbeq !e+\n!:\nrol\ndey\nbne !-\n!e:", generate("vbuaa=vbuaa_rol_vbuyy"));
    }

    @Test
    public void accumulatorShiftByXUsesCountdownLoop() {
        assertEquals("cpx #0\nbeq !e+\n!:\nrol\ndex\nbne !-\n!e:", generate("vbuaa=vbuaa_rol_vbuxx"));
    }

    @Test
    public void accumulatorRotateRightByYUsesCountdownLoop() {
        assertEquals("cpy #0\nbeq !e+\n!:\nror\ndey\nbne !-\n!e:", generate("vbuaa=vbuaa_ror_vbuyy"));
    }

    @Test
    public void accumulatorRotateRightByXUsesCountdownLoop() {
        assertEquals("cpx #0\nbeq !e+\n!:\nror\ndex\nbne !-\n!e:", generate("vbuaa=vbuaa_ror_vbuxx"));
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}

