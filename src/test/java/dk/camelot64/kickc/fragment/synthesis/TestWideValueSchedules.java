package dk.camelot64.kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.SignatureInputs.address;

/** Execute the selected alternatives with both initial carry values and real page crossings. */
class TestWideValueSchedules {

    @Test
    void overlappingReadsSurviveCarryAndShiftPasses(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "vdum1=_deref_pduz2_ror_1", "vdum1=_deref_pduz2_rol_3", "vdum1=_deref_pduz2_rol_9",
                "vdsm1=_deref_pdsz2_ror_9", "vdsm1=_deref_pdsz2_ror_17",
                "vdsm1=_sdword__deref_pwsz2", "vdum1=vdum1_minus__deref_pwuz2",
                "vdum1=vdum1_plus__deref_pwuz2", "vdum1=_deref_pwuz2_plus_vdum1",
                "vwum1=_deref_pbuz2_rol_1", "vwum1=vwum1_bor__deref_pbuz2",
                "vwum1=_deref_pbuz2_band_vwum1"
        ), output, false, in -> {
            int target = address("m1") + in.sample % 7 - 3;
            in.before[address("z2")] = (byte) target;
            in.before[address("z2") + 1] = (byte) (target >>> 8);
        });
    }

    @Test
    void twoMemoryPointersCanShareYAcrossAPageBoundary(@TempDir Path output) throws IOException {
        var cases = List.of(
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_band_vbuc1",
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_bor_vbuc1",
                "pbum1_derefidx_vbuyy_eq_pbum2_derefidx_vbuyy_then_la1",
                "pbum1_derefidx_vbuc1=pbum1_derefidx_vbuyy");
        Mos6502CorpusVerifier.verifyGenerated(cases, output);
    }

    @Test
    void capturesRegistersAndShiftCountsBeforeWriting(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vwum1=vwum1_plus_vbuaa", "vwum1=vwum1_minus_vbum2", "vwum1=vbuaa_plus_vbuyy",
                "vdum1=vdum1_minus_vwum2", "vdum1=vdum1_plus_vwum2", "vdum1=vwum2_plus_vwum3",
                "vdum1=vdum2_minus_1", "vdum1=vdum2_plus_1", "vdum1=vdum2_plus_vbuaa",
                "vwsm1=_sword_vbsaa", "vwsm1=vwsm2_ror_1", "vdum1=vdum2_rol_9",
                "vwum1=vwum2_rol_vbum1", "vwum1=vbuxx_rol_vbum1", "vwum1=vbuaa_ror_vbuaa",
                "vwum1=pwuc1_derefidx_vbuxx", "pwuc1_derefidx_vbuxx=_inc_pwuc1_derefidx_vbuxx",
                "pwuc1_derefidx_vbuxx=_dec_pwuc1_derefidx_vbuxx", "vwum1=_word_pbum1_derefidx_vbuyy",
                "(_deref_qwuc1)_derefidx_vbuyy=vwum1"
        ), output);
    }
}
