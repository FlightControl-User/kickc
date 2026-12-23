package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.SignatureInputs.address;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Execute the selected alternatives with both initial carry values and real page crossings. */
class TestWideValueSchedules {
    // KickAssembler may still have the assembly files open when JUnit cleans up on Windows.
    private static final Path OUTPUT = Path.of("target/fragment-verification/wide-schedules");

    @Test
    void indexedByteCountsShiftAllFourBytes() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "vduz1=vduz2_rol_pbuc1_derefidx_vbuz3",
                "vduz1=vduz2_ror_pbuc1_derefidx_vbuz3"
        ), OUTPUT.resolve("indexed-shifts"), false, in -> {
            // Cross a page and keep the count independent of the array index.
            int table = 0x60f0;
            in.bindPointer(1, table);
            int index = in.before[address("z3")] & 0xff;
            in.before[table + index] = (byte) (in.sample == Mos6502CorpusVerifier.SAMPLES - 1 ? 255 : in.sample);
        });
    }

    @Test
    void preserveBothIndicesUntilTheCountAndSourceAreRead() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "vwsm1=pwsz2_derefidx_vbuxx_ror_pbuc1_derefidx_vbuyy",
                "vdum1=pdum2_derefidx_vbuyy_rol_pbum3_derefidx_vbuaa",
                "vdum1=pduc2_derefidx_vbuaa_ror_pbuz3_derefidx_vbuxx",
                "vwsz1=pwsm2_derefidx_vbuxx_ror_pbum3_derefidx_vbuxx",
                "vduz1=pduz2_derefidx_vbuyy_rol_pbuc1_derefidx_vbuyy"
        ), OUTPUT.resolve("indexed-source-and-count"), false, TestWideValueSchedules::seedCountTable);
    }

    private static void seedCountTable(SignatureInputs in) {
        int table = 0x70f8;
        in.bindPointer(1, table);
        for (String pointer : List.of("z3", "m3")) {
            in.before[address(pointer)] = (byte) table;
            in.before[address(pointer) + 1] = (byte) (table >>> 8);
        }
        int index = in.signature.endsWith("vbuaa") ? in.a : in.signature.endsWith("vbuxx") ? in.x : in.y;
        in.before[table + index] = (byte) (in.sample == Mos6502CorpusVerifier.SAMPLES - 1 ? 255 : in.sample);
    }

    @Test
    void generateInPlaceShiftsWithRuntimeCounts() {
        for (String type : List.of("pwu", "pds"))
            for (String base : List.of("c2", "z2", "m2"))
                for (String index : List.of("aa", "xx", "yy", "z4", "m4"))
                    for (String count : List.of("pbuc1_derefidx_vbuyy", "pbum3_derefidx_vbuaa", "pbuz3_derefidx_vbuxx",
                            "vbuaa", "vbuxx", "vbuyy", "vbuz3", "vbum3")) {
                        String dst = type + base + "_derefidx_vbu" + index;
                        String name = dst + "=" + dst + "_ror_" + count;
                        assertNotNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), TargetCpu.MOS6502), name);
                    }
    }

    @Test
    void keepTheInPlaceAddressLiveThroughTheShiftLoop() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "pwsz1_derefidx_vbuxx=pwsz1_derefidx_vbuxx_ror_pbuc1_derefidx_vbuyy",
                "pwum2_derefidx_vbuyy=pwum2_derefidx_vbuyy_rol_pbum3_derefidx_vbuaa",
                "pduc2_derefidx_vbuxx=pduc2_derefidx_vbuxx_ror_pbuz3_derefidx_vbuxx",
                "pdsc2_derefidx_vbuyy=pdsc2_derefidx_vbuyy_ror_pbum3_derefidx_vbuaa",
                "pduz2_derefidx_vbuaa=pduz2_derefidx_vbuaa_rol_pbuc1_derefidx_vbuyy",
                "pdsm2_derefidx_vbuxx=pdsm2_derefidx_vbuxx_ror_pbum3_derefidx_vbuxx",
                "pdum2_derefidx_vbuyy=pdum2_derefidx_vbuyy_ror_pbuz3_derefidx_vbuaa"
        ), OUTPUT.resolve("indexed-in-place"), false, TestWideValueSchedules::seedCountTable);
    }

    @Test
    void directCountsShareTheIndexedShiftWorkArea() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "pdsz1_derefidx_vbuxx=pdsz1_derefidx_vbuxx_ror_1",
                "pdum1_derefidx_vbuaa=pdum1_derefidx_vbuaa_rol_8",
                "pdsz1_derefidx_vbuyy=pdsz1_derefidx_vbuyy_ror_31",
                "pdsz1_derefidx_vbuxx=pdsz1_derefidx_vbuxx_ror_vbuz2",
                "pdum1_derefidx_vbuaa=pdum1_derefidx_vbuaa_rol_vbum2",
                "pdsz1_derefidx_vbuyy=pdsz1_derefidx_vbuyy_ror_vbuxx",
                "pduz1_derefidx_vbuxx=pduz1_derefidx_vbuxx_ror_vbuyy",
                "pdum1_derefidx_vbuyy=pdum1_derefidx_vbuyy_rol_vbuaa",
                "pdsc1_derefidx_vbuxx=pdsc1_derefidx_vbuxx_ror_vbuxx"
        ), OUTPUT.resolve("direct-in-place"));
    }

    @Test
    void readIndexedCountBeforeOverwritingItsTable() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "vduz1=vduz2_rol_pbuc1_derefidx_vbuxx",
                "vduz1=vduz2_ror_pbuc1_derefidx_vbuyy"
        ), OUTPUT.resolve("overlapping-counts"), false, in -> {
            int table = address("z1");
            in.bindPointer(1, table);
            in.x &= 3;
            in.y &= 3;
            for (int i = 0; i < 4; i++) in.before[table + i] = (byte) (i + 1);
        });
    }

    @Test
    void overlappingReadsSurviveCarryAndShiftPasses() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "vdum1=_deref_pduz2_ror_1", "vdum1=_deref_pduz2_rol_3", "vdum1=_deref_pduz2_rol_9",
                "vdsm1=_deref_pdsz2_ror_9", "vdsm1=_deref_pdsz2_ror_17",
                "vdsm1=_sdword__deref_pwsz2", "vdum1=vdum1_minus__deref_pwuz2",
                "vdum1=vdum1_plus__deref_pwuz2", "vdum1=_deref_pwuz2_plus_vdum1",
                "vwum1=_deref_pbuz2_rol_1", "vwum1=vwum1_bor__deref_pbuz2",
                "vwum1=_deref_pbuz2_band_vwum1"
        ), OUTPUT.resolve("overlap"), false, in -> {
            int target = address("m1") + in.sample % 7 - 3;
            in.before[address("z2")] = (byte) target;
            in.before[address("z2") + 1] = (byte) (target >>> 8);
        });
    }

    @Test
    void twoMemoryPointersCanShareYAcrossAPageBoundary() throws IOException {
        var cases = List.of(
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_band_vbuc1",
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_bor_vbuc1",
                "pbum1_derefidx_vbuyy_eq_pbum2_derefidx_vbuyy_then_la1",
                "pbum1_derefidx_vbuc1=pbum1_derefidx_vbuyy");
        Mos6502CorpusVerifier.verifyGenerated(cases, OUTPUT.resolve("shared-index"));
    }

    @Test
    void capturesRegistersAndShiftCountsBeforeWriting() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vwum1=vwum1_plus_vbuaa", "vwum1=vwum1_minus_vbum2", "vwum1=vbuaa_plus_vbuyy",
                "vdum1=vdum1_minus_vwum2", "vdum1=vdum1_plus_vwum2", "vdum1=vwum2_plus_vwum3",
                "vdum1=vdum2_minus_1", "vdum1=vdum2_plus_1", "vdum1=vdum2_plus_vbuaa",
                "vwsm1=_sword_vbsaa", "vwsm1=vwsm2_ror_1", "vdum1=vdum2_rol_9",
                "vwum1=vwum2_rol_vbum1", "vwum1=vbuxx_rol_vbum1", "vwum1=vbuaa_ror_vbuaa",
                "vwum1=pwuc1_derefidx_vbuxx", "pwuc1_derefidx_vbuxx=_inc_pwuc1_derefidx_vbuxx",
                "pwuc1_derefidx_vbuxx=_dec_pwuc1_derefidx_vbuxx", "vwum1=_word_pbum1_derefidx_vbuyy",
                "(_deref_qwuc1)_derefidx_vbuyy=vwum1"
        ), OUTPUT.resolve("counts"));
    }
}
