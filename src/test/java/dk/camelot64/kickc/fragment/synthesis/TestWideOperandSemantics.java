package dk.camelot64.kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Execute generated MOS6502 fragments with both initial carry states and boundary operands. */
class TestWideOperandSemantics {
    private static final Path OUTPUT = Path.of("target/fragment-verification/wide-operands");

    @Test
    void largeResidualShiftsPreserveBoundaryBitsAndSign() throws IOException {
        List<String> signatures = new ArrayList<>();
        for (String type : List.of("vwu", "vdu", "vws", "vds")) {
            for (String source : List.of("m1", "m2")) {
                for (int count = 5; count <= 7; count++) {
                    if (type.endsWith("u"))
                        signatures.add(type + "m1=" + type + source + "_rol_" + count);
                    signatures.add(type + "m1=" + type + source + "_ror_" + count);
                }
            }
        }
        signatures.add("vwuz1=vwuz2_rol_7");
        signatures.add("vwsz1=vwsz1_ror_6");
        for (int count = 5; count <= 7; count++) {
            signatures.add("vdum1=vwum2_rol_" + count);
            signatures.add("vdum1=vwum2_ror_" + count);
            signatures.add("vdum1=vwum1_rol_" + count);
            signatures.add("vdum1=vwum1_ror_" + count);
        }
        signatures.add("vwum1=vbuaa_rol_6");
        signatures.add("vdum1=vwsm2_ror_7");
        Mos6502CorpusVerifier.verifyGenerated(signatures, OUTPUT.resolve("reverse-shift"));
    }

    @Test
    void zeroComparisonsAndCarryBooleansUseBothOutcomes() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vwum1_eq_0_then_la1", "0_neq_vwum1_then_la1",
                "vdum1_eq_0_then_la1", "vdum1_neq_0_then_la1",
                "vwsm1_lt_0_then_la1", "vwsm1_ge_0_then_la1",
                "vdsm1_lt_0_then_la1", "vdsm1_ge_0_then_la1",
                "vboaa=vbuaa_ge_vbuc1", "vboaa=vbuxx_lt_vbuc1",
                "vbom1=vbuyy_ge_vbum2", "vboxx=vbuaa_lt_vbuc1"
        ), OUTPUT.resolve("zero-and-carry"));
    }

    @Test
    void arithmeticExtendsEachInputBeforeAddingOrSubtracting() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vdsm1=vdsm2_minus_vwsm3", "vdum1=vdum1_plus_vwsm2",
                "vdum1=vduc1_minus_vdum1", "vdum1=vwum2_plus_vwum3",
                "vwsm1=vbsaa_minus_vbsm2", "vwum1=vwum2_minus_vbsaa",
                "vwum1=vbuaa_plus_vbum2", "vwum1=vwuc1_minus_vbuxx"
        ), OUTPUT.resolve("arithmetic"));
    }

    @Test
    void comparisonsIncludeEqualityAndReversedOperands() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vbsc1_eq_vwsm2_then_la1", "vwum1_neq_vbum2_then_la1",
                "vwum1_gt_vbsc1_then_la1", "vwsm1_lt_vbuaa_then_la1",
                "vbuaa_ge_vwum1_then_la1", "pwsm1_derefidx_vbuyy_gt_vbsc1_then_la1",
                "pwuc1_derefidx_vbuxx_eq_vwuc2_then_la1", "_deref_pwuz1_neq_pwuz2_derefidx_vbuyy_then_la1",
                "vwsm1_ge__deref_pwsz2_then_la1", "pwuz1_derefidx_vbuyy_lt_vdum2_then_la1"
        ), OUTPUT.resolve("comparison"));
    }

    @Test
    void readsBothOperandsBeforeOverwritingAliasedStorage() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vwuz1=_deref_pwuz1_plus_vwum2", "vwum1=pwuz2_derefidx_vbuyy_minus_vwum1",
                "vwum1=pwuc1_derefidx_vbuxx_plus_pwuc2_derefidx_vbuyy",
                "vwsm1=vwsm1_plus_pbsz2_derefidx_vbuyy",
                "vwum1=pwum2_derefidx_vbuyy_minus_vwum3",
                "vwum1=_deref_(_deref_qwuz1)_plus_vwum2",
                "vwum1=(qwuz1_derefidx_vbuyy)_derefidx_vbuxx_minus_vwum2"
        ), OUTPUT.resolve("indirect"));
    }

    @Test
    void signExtensionWaitsForBothPointerAddresses() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vwum1=_deref_pbsz2_plus_pbum3_derefidx_vbuyy",
                "vwum1=_deref_pbsz2_plus_(qbuz3_derefidx_vbuyy)_derefidx_vbuxx",
                "vdum1=_deref_pbsz2_plus_pbum3_derefidx_vbuyy",
                "vdum1=_deref_pwsz2_plus_pwum3_derefidx_vbuyy",
                "_deref_pbsz2_lt_pwum3_derefidx_vbuyy_then_la1"
        ), OUTPUT.resolve("pointer-sign"));
    }

    @Test
    void shiftsExtendBeforeShiftingAndKeepTheSourceSign() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vdum1=vwum2_rol_5", "vwum1=vbuaa_rol_8",
                "vdum1=vdum1_ror_vbuxx", "vwsm1=vwsm2_ror_vbuyy",
                "vwum1=vwum2_rol_vbum3", "vwsm1=pwsz2_derefidx_vbuyy_ror_vbuxx",
                "vwsz1=_deref_pwsz1_ror_2", "_deref_pwsz1=_deref_pwsz1_rol_1",
                "_deref_pwsz1=_deref_pwsz1_rol_3"
        ), OUTPUT.resolve("shift"));
    }

    @Test
    void countersDoNotDestroyAnIndexNeededForTheStore() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_rol_vbuxx",
                "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_rol_vbum2",
                "pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_rol_vbuyy",
                "vwum1=vwum2_rol_vbuaa"
        ), OUTPUT.resolve("counters"));
    }

    @Test
    void indirectDestinationsReadAllInputsBeforeOverlappingWrites() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "_deref_pwsz1=_deref_pwsz2_minus_vwsm3",
                "_deref_pwuz1=_deref_pwuz1_plus_pwuz1_derefidx_vbuyy",
                "pwsm1_derefidx_vbuyy=pwsm2_derefidx_vbuyy_minus_vwsm3",
                "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuyy_plus_vbuc2",
                "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_rol_1",
                "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_rol_5",
                "pdsm1_derefidx_vbuc1=pdsm1_derefidx_vbuc2",
                "(qwuz1_derefidx_vbuyy)_derefidx_vbuc2=pwuz1_derefidx_vbuc2",
                "_deref_qvoz1=_ptr_vbuaa", "_deref_qvoc1=_inc__deref_qvoc1",
                "vwuz1=_deref_pwuz1", "vdum1=pduz2_derefidx_vbuyy"
        ), OUTPUT.resolve("destinations"));
    }

    @Test
    void indexedBranchUsesTheRequestedIndexAndBothControlFlowOutcomes() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vbuaa_ge_pbuc1_derefidx_(pbuc2_derefidx_vbuyy)_then_la1",
                "0_neq_(qbuz1_derefidx_vbuyy)_derefidx_vbuxx_then_la1",
                "pbum1_derefidx_vbuyy_eq_pbum2_derefidx_vbuyy_then_la1",
                "vbuxx_neq_pbum1_derefidx_vbuyy_then_la1",
                "pboc1_derefidx_vbuxx_then_la1", "vboyy_then_la1",
                "vboaa=pbuc1_derefidx_vbuxx_eq_vbuaa", "vboaa=pbuc1_derefidx_vbuyy_neq_vbuaa",
                "vboaa=pbuz1_derefidx_vbuyy_eq_vbuaa"
        ), OUTPUT.resolve("indexed-branch"));
    }

    @Test
    void wideUnaryAndCastsUseTheSameByteSuppliers() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vdsm1=_neg_vdsm2", "vdum1=_bnot_vdum2", "vwsm1=_neg_pwsc1_derefidx_vbuyy",
                "vwsm1=_neg_vwsm1", "vwum1=_bnot_vwum2", "pwsz1_derefidx_vbuyy=_sword_vbum2",
                "pvom1=_ptr_vbuxx", "pwuc1_derefidx_vbuxx=_word_vbuaa", "vdum1=_dword_pwuz2_derefidx_vbuc1"
        ), OUTPUT.resolve("unary"));
    }

    @Test
    void projectionsApplyTheByteOffsetAfterIndexing() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vwum1=_byte1_pwuz2_derefidx_vbuyy", "vwum1=_byte1_pwuc2_derefidx_vbuyy",
                "vwum1=_byte2_pduz2_derefidx_vbuyy", "vwum1=_byte3_pduz2_derefidx_vbuyy",
                "vwum1=vwum2_plus__byte1_pwuz3_derefidx_vbuyy", "vwum1=_byte1_pwuz2_derefidx_vbuxx",
                "vwum1=vbuaa_word__byte1_pwuz2_derefidx_vbuyy",
                "pwuz1_derefidx_vbuyy=_byte1_pwuz2_derefidx_vbuyy",
                "vwum1=_word1_pduz2_derefidx_vbuyy", "vwum1=_byte1__deref_pwuz2"
        ), OUTPUT.resolve("indexed-projection"));
    }

    @Test
    void oracleExtendsSignedOperandsAtTheirOriginalWidths() {
        assertEquals(0x10000L, SignatureArithmetic.binary("_plus_", 0xffff, 1, 2, false, 1, false, 4));
        assertEquals(0x100L, SignatureArithmetic.binary("_minus_", 255, 255, 2, false, 1, true, 2));
        assertEquals(1, SignatureArithmetic.binary("_eq_", 255, 65535, 1, true, 2, true, 1));
        assertEquals(1, SignatureArithmetic.binary("_lt_", 255, 1, 1, true, 2, false, 1));
        assertEquals(0xff00L, SignatureArithmetic.binary("_rol_", 255, 8, 1, false, 1, false, 2));
        assertEquals(-1L, SignatureArithmetic.binary("_ror_", 0x8000, 255, 2, true, 1, false, 4));
    }
}
