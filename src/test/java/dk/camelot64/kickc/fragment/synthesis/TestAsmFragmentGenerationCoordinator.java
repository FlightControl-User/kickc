package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestAsmFragmentGenerationCoordinator {

    @Test
    void usesTypedSignatureWithoutReparsingRawText() {
        AsmFragmentSignature typed = AsmFragmentSignature.parse("vbuaa=vbuxx");

        AsmFragmentGenerationCoordinator.Generation generation =
                new AsmFragmentGenerationCoordinator(TargetCpu.MOS6502X)
                        .generate("vbuaa=vbuaa", typed);

        assertNotNull(generation);
        assertEquals("vbuaa=vbuxx", generation.template().getSignature());
    }

    @Test
    void returnsNullForParseableButUnsupportedSignature() {
        AsmFragmentGenerationCoordinator.Generation generation =
                new AsmFragmentGenerationCoordinator(TargetCpu.MOS6502X)
                        .generate("call_vbuaa", null);

        assertNull(generation);
    }

    @Test
    void synthesizerUsesCoordinatorForSynthesisGraphPopulation() {
        AsmFragmentTemplateSynthesizer synthesizer =
                new AsmFragmentTemplateSynthesizer(TargetCpu.MOS6502X, null, null, new CompileLog());

        AsmFragmentSynthesis synthesis = synthesizer.getOrCreateSynthesis("vbuaa=vbuxx", new CompileLog());

        assertEquals(1, synthesis.getBestTemplates().size());
        assertEquals("vbuaa=vbuxx", synthesis.getBestTemplates().iterator().next().getSignature());
    }
}




