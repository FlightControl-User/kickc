package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.SignatureInputs.address;
import static org.junit.jupiter.api.Assertions.*;

class TestWideIndexRules {
    private static final String FROM_A = "pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_minus_vbuxx";
    private static final String FROM_X = "pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_minus_vbuaa";
    private static final String FROM_Y = "pwsc1_derefidx_vbuyy=pwsc1_derefidx_vbuyy_minus_vbuaa";
    private static final String SIGNED = "vwsm1=vwsm1_plus_pbsz2_derefidx_vbuyy";
    private static final String BOTH = "pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuyy";

    @Test
    void selectsShortInPlaceSchedules() {
        check(FROM_A, "wide.alu.index-x", 17);
        check(FROM_X, "wide.alu.index-x", 14);
        check(FROM_Y, "wide.alu.index-x", 16);
        check(SIGNED, "wide.alu.signed-byte", 21);
        check(BOTH, "wide.alu.signed-byte", 24);
    }

    private static void check(String signature, String rule, int maxBytes) {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), TargetCpu.MOS6502);
        assertNotNull(template, signature);
        var solution = FragmentAStarSolver.lastSolution();
        assertNotNull(solution);
        assertEquals(rule, solution.edges().get(0).ruleName(), template.getBody());
        assertTrue(solution.bytes() <= maxBytes, template.getBody());
    }

    @Test
    void capturesOriginalRegistersBeforeUsingXForTheAddress(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                FROM_A, FROM_X, FROM_Y,
                "pwuc1_derefidx_vbuyy=vbuaa_plus_pwuc1_derefidx_vbuyy",
                "pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_minus_vbuaa",
                "pduc1_derefidx_vbuyy=pduc1_derefidx_vbuyy_plus_vbuaa",
                "pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_minus_vbuyy",
                "pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_plus_vbuaa",
                "pwuc1_derefidx_vbuyy=vbuxx_plus_pwuc1_derefidx_vbuyy",
                "pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_minus_vbuyy",
                "pduc1_derefidx_vbuaa=pduc1_derefidx_vbuaa_plus_vbuxx",
                "pduc1_derefidx_vbuyy=pduc1_derefidx_vbuyy_minus_vbuaa",
                "pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_minus_pbuc2_derefidx_vbuxx"
        ), output);
    }

    @Test
    void indexedWordAndPointerArithmeticRespectWordBoundaries(@TempDir Path output) throws IOException {
        var cases = List.of(
                "pvom1=_deref_qvoc1_minus_vbuc2",
                "pvom1=qvoc1_derefidx_vbuxx_plus_vbuc2",
                "pvom1=qvoc1_derefidx_vbuyy_plus_vbuc2",
                "vwum1=pwuc1_derefidx_vbuxx_plus_vbuaa",
                "vwum1=pwuc1_derefidx_vbuyy_plus_vbuaa",
                "vwum1=vbuaa_plus_pwuc1_derefidx_vbuxx",
                "vwum1=pwuc1_derefidx_vbuyy_minus_vbuz2");
        TestIndexedArithmeticAliasing.verify(cases, output);
    }

    @Test
    void signedByteMayOverlapEitherDestinationByte(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                SIGNED,
                "vwsm1=vwsm1_minus_pbsz2_derefidx_vbuyy",
                "vwsm1=pbsz2_derefidx_vbuyy_minus_vwsm1",
                "vdsm1=vdsm1_plus_pbsz2_derefidx_vbuyy",
                "vdsm1=vdsm1_minus_pbsz2_derefidx_vbuyy"
        ), output, false, in -> {
            int target = address("m1") + in.sample % 5 - 1;
            int pointer = target - in.y;
            in.before[address("z2")] = (byte) pointer;
            in.before[address("z2") + 1] = (byte) (pointer >>> 8);
        });
    }

    @Test
    void signedExtensionSurvivesCompetingIndicesAndSubtraction(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                BOTH,
                "pwsc1_derefidx_vbuyy=pwsc1_derefidx_vbuyy_minus_pbsc2_derefidx_vbuxx",
                "pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_plus_pbsc1_derefidx_vbuyy",
                "vwum1=vbsaa_plus_vwum2", "vwum1=vwum2_minus_vbsaa",
                "vwum1=vbsxx_minus_vwum2", "vwum1=vwum2_plus_vbsyy",
                "vdum1=vdum2_minus_vbsaa", "vdum1=vbsaa_minus_vdum2",
                "vwsm1=vbsm2_plus_vbuc1", "vwsm1=vwsm1_plus_vbsc1"
        ), output);
    }
}
