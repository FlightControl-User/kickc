package kickc.fragment.synthesis;

import kickc.fragment.AsmFragmentTemplate;
import kickc.fragment.signature.AsmFragmentSignature;
import kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class TestAssignmentCompareBranchFragments {

    @Test
    public void compareAgainstIndirectZeroPagePointerUsesIndexedCompare() {
        assertEquals("ldy #0\ncmp ({z1}),y\nbeq {la1}", generate("vbuaa_eq__deref_pbuz1_then_la1"));
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}

