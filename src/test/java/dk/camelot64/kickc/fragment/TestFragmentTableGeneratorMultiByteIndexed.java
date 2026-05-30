package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 5a signature-level coverage for indexed/indirect wide assignments.
 * <p>
 * Complements the location-level micro-op tests by exercising the real
 * signature parser + table-generator dispatcher for wide copies that include
 * indexed/indirect addressing families on either side.
 */
@ExtendWith(TimingExtension.class)
public class TestFragmentTableGeneratorMultiByteIndexed {

    private static final Path FRAGMENT_DIR = FragmentTestHelper.MOS6502_COMMON_DIR;
    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    private static void assertGenerates(String signature, String expected) {
        String actual = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expected, actual, "Signature: " + signature);
    }

    private static void assertMatchesDiskFragment(String signature) {
        String expected = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, signature);
        assertNotNull(expected, ".asm file not found for signature: " + signature);
        String actual = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expected, actual, "Signature: " + signature);
    }

    private static void assertMatchesDiskFragment(
            String signature,
            TargetCpu cpu,
            AsmFragmentTableGenerator.GenerationPath expectedPath) {
        String expected = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, signature);
        assertNotNull(expected, ".asm file not found for signature: " + signature);
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String actual = FragmentTestHelper.generateFromTable(signature, cpu);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expected, actual, "Signature: " + signature);
        assertEquals(expectedPath, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }

    @Test
    public void idxConstX_dest_from_wordConst() {
        assertGenerates("pwsc1_derefidx_vbuxx=vwsc2",
                "lda #<{c2}\nsta {c1},x\nlda #>{c2}\nsta {c1}+1,x");
    }

    @Test
    public void idxConstY_dest_from_wordConst() {
        assertGenerates("pwsc1_derefidx_vbuyy=vwsc2",
                "lda #<{c2}\nsta {c1},y\nlda #>{c2}\nsta {c1}+1,y");
    }

    @Test
    public void idxZpY_dest_from_wordMem() {
        assertGenerates("pwsz1_derefidx_vbuyy=vwsm2",
                "lda {m2}\nsta ({z1}),y\nlda {m2}+1\nsty $fd\nldy $fd\niny\nsta ({z1}),y");
    }

    @Test
    public void word_from_idxConstX() {
        assertGenerates("vwum1=pwuc1_derefidx_vbuxx",
                "lda {c1},x\nsta {m1}\nlda {c1}+1,x\nsta {m1}+1");
    }

    @Test
    public void word_from_idxZpY() {
        assertGenerates("vwum1=pwuz2_derefidx_vbuyy",
                "lda ({z2}),y\nsta {m1}\nsty $fd\nldy $fd\niny\nlda ({z2}),y\nsta {m1}+1");
    }

    @Test
    public void word_from_derefZp() {
        assertGenerates("vwum1=_deref_pwuz2",
                "ldy #0\nlda ({z2}),y\nsta {m1}\nldy #1\nlda ({z2}),y\nsta {m1}+1");
    }

    @Test
    public void word_from_derefMem() {
        assertGenerates("vwum1=_deref_pwum2",
                "ldy {m2}\nsty $fe\nldy {m2}+1\nsty $ff\nldy #0\nlda ($fe),y\nsta {m1}\n" +
                        "ldy {m2}\nsty $fe\nldy {m2}+1\nsty $ff\nldy #1\nlda ($fe),y\nsta {m1}+1");
    }

    @Test
    public void word_from_derefMemY() {
        assertGenerates("vwum1=pwum2_derefidx_vbuyy",
                "lda {m2}\nsta $fe\nlda {m2}+1\nsta $ff\nlda ($fe),y\nsta {m1}\n" +
                        "sty $fd\nldy {m2}\nsty $fe\nldy {m2}+1\nsty $ff\nldy $fd\niny\nlda ($fe),y\nsta {m1}+1");
    }

    @Test
    public void dword_idxConstY_dest_from_dwordConst_matchesDisk() {
        assertMatchesDiskFragment("pduc1_derefidx_vbuyy=vduc2");
    }

    @Test
    public void dword_from_deref_qvoc_matchesDisk() {
        assertMatchesDiskFragment("vdum1=_deref_qvoc1");
    }

    @Test
    public void deref_qvoc_from_wordConst_matchesDisk() {
        assertMatchesDiskFragment("_deref_qvoc1=vwuc2");
    }

    @Test
    public void deref_qvoc_from_wordMem_matchesDisk() {
        assertMatchesDiskFragment("_deref_qvoc1=vwum1");
    }

    @Test
    public void deref_qvoc_from_qvoc_idxY_matchesDisk() {
        assertMatchesDiskFragment("_deref_qvoc1=qvoc2_derefidx_vbuyy");
    }

    @Test
    public void ptrWord_from_deref_qvoc_matchesDisk() {
        assertMatchesDiskFragment("pvom1=_deref_qvoc1");
    }

    @Test
    public void ptrWord_from_qvoz_idxY_generates() {
        assertNotNull(FragmentTestHelper.generateFromTable("pvom1=qvoz2_derefidx_vbuyy", CPU));
    }

    @Test
    public void idxConstY_wordDest_from_nestedQDerefIdxY_isAStar() {
        assertMatchesDiskFragment(
                "pwuc1_derefidx_vbuyy=(_deref_qwuc2)_derefidx_vbuyy",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void wordIndexedAlu_bxor_const_matchesDisk() {
        assertMatchesDiskFragment("vwuz1=pwuz1_derefidx_vbuyy_bxor_vwuc1");
    }

    @Test
    public void wordIndexedAlu_minus_const_matchesDisk() {
        assertMatchesDiskFragment("vwuz1=pwuz1_derefidx_vbuyy_minus_vwuc2");
    }

    @Test
    public void wordIndexedAlu_minus_mem_matchesDisk() {
        assertMatchesDiskFragment("vwuz1=pwuz1_derefidx_vbuyy_minus_vwum2");
    }

    @Test
    public void wordIndexedAlu_band_const1_matchesDisk() {
        assertMatchesDiskFragment("vwuz1=pwuz2_derefidx_vbuyy_band_vwuc1");
    }

    @Test
    public void wordIndexedAlu_band_const2_matchesDisk() {
        assertMatchesDiskFragment("vwuz1=pwuz2_derefidx_vbuyy_band_vwuc2");
    }

    @Test
    public void wordIndexedAlu_minus_dstZp_matchesDisk() {
        assertMatchesDiskFragment("vwuz1=pwuz2_derefidx_vbuyy_minus_vwuz1");
    }

    @Test
    public void wordIndexedAlu_minus_otherZp_matchesDisk() {
        assertMatchesDiskFragment("vwuz1=pwuz2_derefidx_vbuyy_minus_vwuz3");
    }

    static Stream<String> wideIndexedIndirectMultiByteAssignSignatures() {
        return FragmentTestHelper.listWideIndexedIndirectMultiByteAssignmentSignatures(FRAGMENT_DIR).stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("wideIndexedIndirectMultiByteAssignSignatures")
    public void wideIndexedIndirect_assignments_discovery(String signature) {
        String generated = FragmentTestHelper.generateFromTable(signature, CPU);
        if (generated == null) {
            System.out.println("  Not covered yet: " + signature);
        }
    }

    @Test
    public void wideIndexedIndirect_coverageReport() {
        List<String> signatures = FragmentTestHelper.listWideIndexedIndirectMultiByteAssignmentSignatures(FRAGMENT_DIR);
        int total = signatures.size();
        int generated = 0;
        for (String sig : signatures) {
            if (FragmentTestHelper.generateFromTable(sig, CPU) != null) {
                generated++;
            }
        }
        System.out.println("=== Phase 5a Wide Indexed/Indirect Coverage ===");
        System.out.println("Total .asm files: " + total);
        System.out.println("Generated by table: " + generated
                + " (" + (total > 0 ? (100 * generated / total) : 0) + "%)");
        int uncovered = total - generated;
        System.out.println("Not yet covered: " + uncovered);
        assertTrue(uncovered == 0, "Phase 5a wide indexed/indirect uncovered signatures: " + uncovered);
    }
}







