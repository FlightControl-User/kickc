package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class TestAssignmentWidthGuards {

    @Test
    void wideStoresConsumeEverySourceByteAndExtendNarrowInputs() throws java.io.IOException {
        Mos6502CorpusVerifier.verifyGenerated(java.util.List.of(
                "_deref_pwuz1=vbuaa", "_deref_qvoz1=vbuaa", "pwuc1_derefidx_vbuxx=vbuaa",
                "pdsm1_derefidx_vbuyy=vbsaa", "pwuz1_derefidx_vbuyy=pwuz1_derefidx_vbuyy_plus_vbuaa",
                "pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_minus_vbuxx",
                "pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_minus_vbuyy"
        ), java.nio.file.Path.of("target/fragment-verification/width-guards"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "vwuaa=vbuxx", "vwum1=vwuaa", "vbuaa=vwuxx"
    })
    void unsupportedWidthDoesNotEmitPartialResult(String name) {
        AsmFragmentSignature signature = AsmFragmentSignature.parse(name);
        assertNotNull(signature);
        assertNull(AsmFragmentTableGenerator.generate(signature, TargetCpu.MOS6502), name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"_deref_pvoc1=_memset_vbuxx", "_deref_pvoc1=_memset_vbuyy", "_deref_pvoc1=_memset_vwuc2"})
    void memoryEffectsCannotBecomeScalarStoreOperands(String name) {
        var assignment = (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse(name);
        assertNull(new FragmentGoalBuilder(TargetCpu.MOS6502)
                .buildIndexedDerefStoreGoal(assignment.getLValue(), assignment.getRValue()));
        assertNotNull(AsmFragmentTableGenerator.generate(assignment, TargetCpu.MOS6502));
    }

    @Test
    void missingRightOperandIsRejectedBeforeReadingSignatureName() {
        // Parser recovery on an unsupported stack-pull type can leave the RHS absent.
        var assignment = new AsmFragmentSignature.Assignment(
                new AsmFragmentSignatureExpr.Variable("vboaa", null), null);
        assertNull(AsmFragmentTableGenerator.generate(assignment, TargetCpu.MOS6502));
    }
}
