package dk.camelot64.kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Execute representative producer combinations without relying on a handwritten fragment. */
class TestMos6502CorpusSemantics {
    private static final Path OUTPUT = Path.of("target/fragment-verification/regressions");

    @Test
    void castsComparisonsAndAddressing() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "vdum1=_dword_vwsm2", "vwum1=_word_vbsaa", "vwsm1=_sword_vbuaa",
                "vdum1=_dword_pwuc1_derefidx_vbuxx", "pssc1_derefidx_vbuxx=_deref_qssz1",
                "vdum1=_makelong4_(vbum2)_(vbum3)_(vbum4)_(vbuaa)",
                "vwsm1_lt_vwum2_then_la1", "vwsm1_gt_vwum2_then_la1", "vwsm1_lt_vwuc1_then_la1",
                "vbuaa_gt_vbum1_then_la1", "vboaa=vbuaa_neq_vbum1", "pvoc1_le_pvoc2_then_la1"
        ), OUTPUT.resolve("operands"), false);
    }

    @Test
    void movesWholeBytesBeforeShiftingTheRemainingBits() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "vdum1=vdum1_rol_8", "vdum1=vdum2_ror_24", "vdum1=vdum1_rol_9",
                "vdsm1=vdsm1_ror_9", "vdsm1=vdsm2_ror_32", "vwsm1=vwsm1_ror_8",
                "vwum1=vwum2_ror_9", "vdum1=vdum2_rol_32"
        ), OUTPUT.resolve("shifts"), false);
    }

    @Test
    void copiesWordLengthsAcrossMultiplePages() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "_deref_pvoc1=_deref_pvoc2_memcpy_vwuc3", "_deref_pvoc1=_deref_pvoz1_memcpy_vwuc2",
                "_deref_pvoc1=_deref_pvoz1_memcpy_vwum2", "_deref_pvoc1=_deref_pvoz1_memcpy_vwuz2"
        ), OUTPUT.resolve("copies"), false);
    }

    @Test
    void fieldStoresPreserveAllOtherBytes() throws IOException {
        var references = new ArrayList<String>();
        var upperWords = new ArrayList<String>();
        for (String register : List.of("vbuaa", "vbuxx", "vbuyy")) {
            references.add("vwum1=vwum1_setbyte1_" + register);
            references.add("vdum1=vdum1_setbyte2_" + register);
            references.add("vdum1=vdum1_setbyte3_" + register);
            upperWords.add("vdum1=vdum1_setword1_" + register);
        }
        Mos6502CorpusVerifier.verifyBoth(references, OUTPUT.resolve("field-stores"), input -> {});
        Mos6502CorpusVerifier.verifyGenerated(upperWords, OUTPUT.resolve("upper-words"));
    }

    @Test
    void indexedAssignmentsUseTheBoundSourceAndDestination() throws IOException {
        Mos6502CorpusVerifier.verifyBoth(List.of(
                "pvoz1_derefidx_vbuyy=_deref_pvoc1_memcpy_vbuc2",
                "pwuc1_derefidx_vbuyy=vbuaa", "vwsm1=vwsm1_plus_pbsz2_derefidx_vbuyy",
                "vwuz1=pwuz1_derefidx_vbuyy_minus_vwum2"
        ), OUTPUT.resolve("indexed-assignments"), input -> {});
        Mos6502CorpusVerifier.verifyGenerated(List.of("pvoz1_derefidx_vbuyy=_deref_pvoz2_memcpy_vbuc1"),
                OUTPUT.resolve("indexed-pointer-copy"));
    }

    @Test
    void signedIndexedAddReadsTheSourceBeforeOverwritingItsLowByte() throws IOException {
        Mos6502CorpusVerifier.verifyBoth(List.of("vwsm1=vwsm1_plus_pbsz2_derefidx_vbuyy"),
                OUTPUT.resolve("indexed-add-alias"), input -> {
                    int target = SignatureInputs.address("m1");
                    int base = target - input.y;
                    int pointer = SignatureInputs.address("z2");
                    input.before[pointer] = (byte) base;
                    input.before[pointer + 1] = (byte) (base >>> 8);
                    input.before[target] = (byte) (input.sample % 2 == 0 ? 0x7f : 0x80);
                });
    }
}
