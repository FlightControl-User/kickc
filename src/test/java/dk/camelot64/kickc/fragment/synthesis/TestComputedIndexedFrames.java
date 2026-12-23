package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class TestComputedIndexedFrames {
    @Test
    void computedComparisonsAndProjectedStores() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vbuz1_ge_pbuc1_derefidx_(pbuc2_derefidx_vbuz2)_then_la1",
                "vbuz1_lt_pbuc1_derefidx_(pbuc2_derefidx_vbuz2)_then_la1",
                "vbuaa_lt_pbum1_derefidx_(pbum2_derefidx_vbuaa)_then_la1",
                "vbuxx_neq_pbuz1_derefidx_(pbum2_derefidx_vbuyy)_then_la1",
                "pbuc1_derefidx_(pbuz2_derefidx_vbuxx)_eq_vbuyy_then_la1",
                "vbsm1_ge_pbsz2_derefidx_(pbuc1_derefidx_vbum3)_then_la1",
                "vbuaa_lt__byte1_pwum1_derefidx_vbuyy_then_la1",
                "vbuz1_ge__byte3_pduc1_derefidx_vbum2_then_la1",
                "pbuc1_derefidx_vbuz1=_byte_pwuc2_derefidx_vbuz2",
                "pbuz1_derefidx_vbuaa=_byte_pwum2_derefidx_vbuyy",
                "pbum1_derefidx_vbuyy=_byte_pwuz2_derefidx_vbuxx",
                "pbuz1_derefidx_vbuyy=_byte1_pwum2_derefidx_vbuxx",
                "pbum1_derefidx_vbuyy=_byte3_pduz2_derefidx_vbuxx",
                "pbum1_derefidx_vbuxx=_byte_pwum2_derefidx_vbuaa"
        ), Path.of("target/fragment-verification/computed-indexed"));
    }

    @Test
    void addressingMatrix() {
        for (String outer : List.of("c1", "m1", "z1"))
            for (String inner : List.of("c2", "m2", "z2"))
                for (String left : List.of("c3", "m3", "z3", "aa", "xx", "yy", "zz"))
                    for (String input : List.of("c4", "m4", "z4", "aa", "xx", "yy", "zz")) {
                        TargetCpu cpu = left.equals("zz") || input.equals("zz")
                                ? TargetCpu.CSG65CE02 : TargetCpu.MOS6502;
                        check("vbu" + left + "_ge_pbu" + outer + "_derefidx_(pbu" + inner
                                + "_derefidx_vbu" + input + ")_then_la1", cpu);
                        check("pbu" + outer + "_derefidx_vbu" + left + "=_byte_pwu" + inner
                                + "_derefidx_vbu" + input, cpu);
                    }
        check("pbuc1_derefidx_vbuzz=vbuzz", TargetCpu.CSG65CE02);
    }

    private static void check(String signature, TargetCpu cpu) {
        assertNotNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), cpu), signature);
    }
}
