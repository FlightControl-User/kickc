package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class TestWideBooleanResults {
    @Test
    void testWholeValuesBeforeNarrowing(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vboaa=_bool_vdum1", "vboxx=_not_vdsz1", "vboyy=_bool_vwsm1",
                "vboz1=_not_vwuz2", "vbom1=_bool_vduz2", "vboaa=_not_vduc1",
                "vboaa=_not__deref_pwuz1", "vboaa=_bool_pdsc1_derefidx_vbuxx",
                "vwum1_then_la1", "vdsz1_then_la1"
        ), output);
    }

    @Test
    void produceNormalizedResultsForEveryComparison(@TempDir Path output) throws IOException {
        var signatures = new ArrayList<String>();
        for (String op : List.of("_eq_", "_neq_", "_lt_", "_ge_", "_gt_", "_le_")) {
            signatures.add("vboaa=vdum1" + op + "vduz2");
            signatures.add("vboxx=vwsz1" + op + "vwsm2");
            signatures.add("vboyy=vdsm1" + op + "vdsc1");
            signatures.add("vboz1=vbsxx" + op + "vdum2");
            signatures.add("vbom1=vduz2" + op + "vwsm3");
            signatures.add("vboaa=pwuz1_derefidx_vbuyy" + op + "vwum2");
            signatures.add("vboaa=pwum2_derefidx_vbuaa" + op + "pwum3_derefidx_vbuxx");
            signatures.add("pwsm2_derefidx_vbuaa" + op + "pduz3_derefidx_vbuaa_then_la1");
            signatures.add("vbom1=pdum2_derefidx_vbuyy" + op + "pwsz3_derefidx_vbuaa");
            signatures.add("vboyy=pwsz2_derefidx_vbuaa" + op + "pdsm3_derefidx_vbuaa");
            signatures.add("vboxx=pwsc1_derefidx_vbuyy" + op + "pdum2_derefidx_vbuaa");
        }
        Mos6502CorpusVerifier.verifyGenerated(signatures, output);
    }

    @Test
    void onlyByteResultsUseTheNativeZRegister() {
        for (String name : List.of("vbozz=_not_vwsz1", "vbozz=vdsm1_lt_vbszz", "vbozz=_bool_vduc1")) {
            var signature = AsmFragmentSignature.parse(name);
            assertNotNull(AsmFragmentTableGenerator.generate(signature, TargetCpu.CSG65CE02), name);
            assertNull(AsmFragmentTableGenerator.generate(signature, TargetCpu.MOS6502), name);
        }
        assertNull(AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse("vboaa=vwuzz_lt_vwsm1"), TargetCpu.CSG65CE02));
    }
}
