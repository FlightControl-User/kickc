package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Focused regression tests for csg65ce02 Z-register fragment generation.
 *
 * <p>These cases exercise the legacy generator-location bridge that now routes
 * {@code vb*zz} signatures into the shared A* graph and compare helpers.
 */
class TestFragmentTableGeneratorCsg65ce02Z {

    private static final TargetCpu CPU = TargetCpu.CSG65CE02;

    private static void assertGenerates(String signature, String expected) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String actual = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expected, actual, "Signature: " + signature);
        assertEquals(AsmFragmentTableGenerator.GenerationPath.ASTAR, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }

    private static void assertGeneratesViaAStar(String signature) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String actual = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(AsmFragmentTableGenerator.GenerationPath.ASTAR, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }

    private static void assertGeneratesNonNull(String signature) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String actual = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
    }

    @Test
    void zFromA_usesTazViaGraph() {
        assertGenerates("vbuzz=vbuaa", "taz");
    }

    @Test
    void aFromZ_usesTzaViaGraph() {
        assertGenerates("vbuaa=vbuzz", "tza");
    }

    @Test
    void zFromConst_usesLdzViaGraph() {
        assertGenerates("vbuzz=vbuc1", "ldz #{c1}");
    }

    @Test
    void zIncSelf_stillGeneratesDuringBridgeMigration() {
        String actual = FragmentTestHelper.generateFromTable("vbuzz=_inc_vbuzz", CPU);
        assertNotNull(actual, "Generator returned null for signature: vbuzz=_inc_vbuzz");
    }

    @Test
    void zCompareZero_usesCpzViaComparePathAndAStarPrelude() {
        assertGenerates("vbuzz_eq_0_then_la1", "cpz #0\nbeq {la1}");
    }

    @Test
    void zCompareConst_usesCpzImmediate() {
        assertGenerates("vbuzz_lt_vbuc1_then_la1", "cpz #{c1}\nbcc {la1}");
    }

    @Test
    void aCompareAgainstZ_isGeneratedViaAStar() {
        assertGenerates("vbuaa_lt_vbuzz_then_la1", "stz $ff\ncmp $ff\nbcc {la1}");
    }

    @Test
    void aCompareAgainstIndexedZ_usesSharedIndexedCompareOperand() {
        assertGenerates("vbuaa_eq_pbuz1_derefidx_vbuzz_then_la1", "cmp ({z1}),z\nbeq {la1}");
    }

    @Test
    void boolAssignFromIndexedZCompare_commutesToSharedACompareLogic() {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String actual = FragmentTestHelper.generateFromTable("vboaa=pbuz1_derefidx_vbuzz_eq_vbuaa", CPU);
        assertNotNull(actual, "Generator returned null for signature: vboaa=pbuz1_derefidx_vbuzz_eq_vbuaa");
        assertEquals("eor ({z1}),z\nbeq !+\nlda #1\n!:\neor #1", actual,
                "Signature: vboaa=pbuz1_derefidx_vbuzz_eq_vbuaa");
    }

    @Test
    void xToZ_assignment_noLongerFallsBackToNull() {
        assertGeneratesViaAStar("vbuzz=vbuxx");
    }

    @Test
    void wordFromIndexedZByte_noLongerFallsBackToNull() {
        assertGeneratesViaAStar("vwum1=_word_pbuz2_derefidx_vbuzz");
    }

    @Test
    void dwordFromIndexedZByte_noLongerFallsBackToNull() {
        assertGeneratesViaAStar("vdum1=_word_pbuz2_derefidx_vbuzz");
    }

    @Test
    void signedWordFromIndexedZByte_noLongerFallsBackToNull() {
        assertGeneratesViaAStar("vwsm1=_sword_pbsz2_derefidx_vbuzz");
    }
}


