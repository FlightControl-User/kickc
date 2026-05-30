package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 6 equivalence tests: type-cast and byte/word extraction fragment generation.
 * <p>
 * Tests both:
 * <ul>
 *   <li><b>Byte extraction</b>: {@code BYTE0}–{@code BYTE3} applied to word/dword source.</li>
 *   <li><b>Word extraction</b>: {@code WORD0}/{@code WORD1} applied to dword source.</li>
 *   <li><b>Widening unsigned cast</b>: {@code CAST_WORD}/{@code CAST_DWORD} zero-extending.</li>
 *   <li><b>Widening signed cast</b>: {@code CAST_SWORD}/{@code CAST_SDWORD} sign-extending.</li>
 * </ul>
 * <p>
 * See [FRAG-VALIDATION] §6 and fragment.md Phase 6 checklist.
 */
@ExtendWith(TimingExtension.class)
public class TestFragmentTableGeneratorCast {

    private static final Path FRAGMENT_DIR = FragmentTestHelper.MOS6502_COMMON_DIR;
    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    // ────────────────────────────────────────────────────────────────────────
    // Byte extraction from word/dword (BYTE0–BYTE3)
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testByte0FromWordMem() {
        assertEquivalentToFile("vbuaa=_byte0_vwum1");
    }

    @Test
    public void testByte1FromWordMem() {
        assertEquivalentToFile("vbuaa=_byte1_vwum1");
    }

    @Test
    public void testByte0FromDwordMem() {
        assertEquivalentToFile("vbuaa=_byte0_vdum1");
    }

    @Test
    public void testByte2FromDwordMem() {
        assertEquivalentToFile("vbuaa=_byte2_vdum1");
    }

    @Test
    public void testByte3FromDwordMem() {
        assertEquivalentToFile("vbuaa=_byte3_vdum1");
    }

    @Test
    public void testByte0FromWordMem_generated() {
        assertGenerates("vbuaa=_byte0_vwum1", "lda {m1}");
    }

    @Test
    public void testByte1FromWordMem_generated() {
        assertGenerates("vbuaa=_byte1_vwum1", "lda {m1}+1");
    }

    @Test
    public void testByte2FromDwordMem_generated() {
        assertGenerates("vbuaa=_byte2_vdum1", "lda {m1}+2");
    }

    @Test
    public void testByte3FromDwordMem_generated() {
        assertGenerates("vbuaa=_byte3_vdum1", "lda {m1}+3");
    }

    @Test
    public void testByte0FromByteAUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vbuaa", "");
    }

    @Test
    public void testByte0FromSignedByteAUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vbsaa", "");
    }

    @Test
    public void testByte0FromSignedByteXUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vbsxx", "txa");
    }

    @Test
    public void testByte0FromSignedByteYUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vbsyy", "tya");
    }

    @Test
    public void testByte0FromByteXUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vbuxx", "txa");
    }

    @Test
    public void testByte0FromByteYUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vbuyy", "tya");
    }

    @Test
    public void testByte0FromSignedDwordMemUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vdsm1", "lda {m1}");
    }

    @Test
    public void testByte0FromUnsignedDwordMemUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vdum1", "lda {m1}");
    }

    @Test
    public void testByte1FromUnsignedDwordMemUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte1_vdum1", "lda {m1}+1");
    }

    @Test
    public void testByte0FromSignedWordMemUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vwsm1", "lda {m1}");
    }

    @Test
    public void testByte0FromUnsignedWordMemUsesAStarPath() {
        assertGeneratesAStar("vbuaa=_byte0_vwum1", "lda {m1}");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Byte extraction into X/Y registers
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testByte0FromWordMem_toX() {
        assertEquivalentToFile("vbuxx=_byte0_vwum1");
    }

    @Test
    public void testByte1FromWordMem_toX() {
        assertEquivalentToFile("vbuxx=_byte1_vwum1");
    }

    @Test
    public void testByte0FromDwordMem_toX() {
        assertEquivalentToFile("vbuxx=_byte0_vdum1");
    }

    @Test
    public void testByte2FromDwordMem_toX() {
        assertEquivalentToFile("vbuxx=_byte2_vdum1");
    }

    @Test
    public void testByte3FromDwordMem_toX() {
        assertEquivalentToFile("vbuxx=_byte3_vdum1");
    }

    @Test
    public void testByte0FromWordMem_toX_generated() {
        assertGenerates("vbuxx=_byte0_vwum1", "ldx {m1}");
    }

    @Test
    public void testByte1FromWordMem_toX_generated() {
        assertGenerates("vbuxx=_byte1_vwum1", "ldx {m1}+1");
    }

    @Test
    public void testByte2FromDwordMem_toX_generated() {
        assertGenerates("vbuxx=_byte2_vdum1", "ldx {m1}+2");
    }

    @Test
    public void testByte0FromWordMem_toY() {
        assertEquivalentToFile("vbuyy=_byte0_vwum1");
    }

    @Test
    public void testByte1FromWordMem_toY() {
        assertEquivalentToFile("vbuyy=_byte1_vwum1");
    }

    @Test
    public void testByte0FromDwordMem_toY() {
        assertEquivalentToFile("vbuyy=_byte0_vdum1");
    }

    @Test
    public void testByte3FromDwordMem_toY() {
        assertEquivalentToFile("vbuyy=_byte3_vdum1");
    }

    @Test
    public void testByte0FromWordMem_toY_generated() {
        assertGenerates("vbuyy=_byte0_vwum1", "ldy {m1}");
    }

    @Test
    public void testByte1FromWordMem_toY_generated() {
        assertGenerates("vbuyy=_byte1_vwum1", "ldy {m1}+1");
    }

    @Test
    public void testByte2FromDwordMem_toY_generated() {
        assertGenerates("vbuyy=_byte2_vdum1", "ldy {m1}+2");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Word extraction from dword (WORD0 / WORD1)
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testWord0FromDwordMem() {
        // _word0_vdum2 → copy bytes 0–1
        assertGenerates("vwum1=_word0_vdum2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testWord1FromDwordMem() {
        // _word1_vdum2 → copy bytes 2–3 into dst[0..1]
        assertGenerates("vwum1=_word1_vdum2",
                "lda {m2}+2\nsta {m1}\nlda {m2}+3\nsta {m1}+1");
    }

    @Test
    public void testWord0FromDwordMem_equivalence() {
        assertEquivalentToFile("vwum1=_word0_vdum2");
    }

    @Test
    public void testWord0FromDwordMem_usesAStarPath() {
        assertGeneratesAStar("vwum1=_word0_vdum2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Unsigned widening cast to word (CAST_WORD)
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testWordFromByteA() {
        // _word_ of unsigned byte in A → sta byte0, lda #0, sta byte1
        assertEquivalentToFile("vwum1=_word_vbuaa");
    }

    @Test
    public void testWordFromByteA_generated() {
        assertGenerates("vwum1=_word_vbuaa",
                "sta {m1}\nlda #0\nsta {m1}+1");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Signed widening cast to sword (CAST_SWORD)
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testSwordFromSbyteA() {
        // _sword_ of signed byte in A → store, sign-extend
        assertEquivalentToFile("vwsm1=_sword_vbsaa");
    }

    @Test
    public void testSwordFromSbyteA_generated() {
        assertGenerates("vwsm1=_sword_vbsaa",
                "sta {m1}\nora #$7f\nbmi !+\nlda #0\n!:\nsta {m1}+1");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Unsigned widening cast to dword (CAST_DWORD from byte A)
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testDwordFromByteA() {
        assertEquivalentToFile("vdum1=_dword_vbuaa");
    }

    @Test
    public void testDwordFromByteA_generated() {
        assertGenerates("vdum1=_dword_vbuaa",
                "sta {m1}\nlda #0\nsta {m1}+1\nsta {m1}+2\nsta {m1}+3");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Unsigned widening cast to dword (CAST_DWORD from word mem)
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testDwordFromWordMem() {
        assertEquivalentToFile("vdum1=_dword_vwum2");
    }

    @Test
    public void testDwordFromWordMem_generated() {
        assertGenerates("vdum1=_dword_vwum2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda #0\nsta {m1}+2\nsta {m1}+3");
    }

    @Test
    public void testDwordFromWordMem_usesAStarPath() {
        assertGeneratesAStar("vdum1=_dword_vwum2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda #0\nsta {m1}+2\nsta {m1}+3");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Signed widening cast to dword (CAST_DWORD from signed word mem)
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testDwordFromSignedWordMem() {
        assertEquivalentToFile("vdum1=_dword_vwsm2");
    }

    @Test
    public void testDwordFromSignedWordMem_generated() {
        assertGenerates("vdum1=_dword_vwsm2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nora #$7f\nbmi !+\nlda #0\n!:\nsta {m1}+2\nsta {m1}+3");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Same-width cast (CAST_DWORD of signed dword → unsigned dword = plain copy)
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testDwordFromSignedDwordMem_sameWidth() {
        // _dword_vdsm2 is a same-width plain copy (4 bytes)
        assertEquivalentToFile("vdum1=_dword_vdsm2");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Coverage report
    // ────────────────────────────────────────────────────────────────────────

    @Test
    public void testCoverageReport() {
        List<String> all = listCastSignatures();
        int total = all.size();
        int generated = 0, mismatched = 0, skipped = 0;

        for (String sig : all) {
            String expected = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, sig);
            if (expected == null) continue; // no .asm file to compare
            String actual = FragmentTestHelper.generateFromTable(sig, CPU);
            if (actual == null) {
                skipped++;
            } else if (actual.equals(expected)) {
                generated++;
            } else {
                mismatched++;
                System.out.println("  Mismatch for: " + sig);
                System.out.println("    expected: " + expected.replace("\n", "\\n"));
                System.out.println("    actual  : " + actual.replace("\n", "\\n"));
            }
        }

        System.out.println("=== Phase 6 Cast/Extraction Coverage ===");
        System.out.println("Total .asm files: " + total);
        System.out.println("Matched: " + generated + " (" + (total > 0 ? (100 * generated / total) : 0) + "%)");
        System.out.println("Mismatched: " + mismatched);
        System.out.println("Not yet covered: " + skipped);
    }

    // ─── helpers ────────────────────────────────────────────────────────────

    /** Enumerate known cast/extraction signatures with .asm files in mos6502-common. */
    private static List<String> listCastSignatures() {
        List<String> result = new ArrayList<>();
        // byte-extraction from multi-byte — destinations: A (lda), X (ldx), Y (ldy)
        for (String base : new String[]{"vbuaa", "vbuxx", "vbuyy"}) {
            for (String src : new String[]{"vwum", "vwsm", "vdum", "vdsm"}) {
                for (int b = 0; b < 4; b++) {
                    String op = (b == 0 ? "_byte0_" : b == 1 ? "_byte1_" : b == 2 ? "_byte2_" : "_byte3_");
                    // Only BYTE0/1 valid for word, 0-3 for dword
                    boolean isWord = src.startsWith("vwu") || src.startsWith("vws");
                    if (isWord && b >= 2) continue;
                    result.add(base + "=" + op + src + "1");
                }
            }
        }
        // word-extraction from dword (only vwum1 dst has .asm files)
        result.add("vwum1=_word0_vdum2");
        result.add("vwum1=_word1_vdum2");
        // widening casts
        result.add("vwum1=_word_vbuaa");
        result.add("vwsm1=_sword_vbsaa");
        result.add("vdum1=_dword_vbuaa");
        result.add("vdum1=_dword_vwum2");
        result.add("vdum1=_dword_vwsm2");
        result.add("vdum1=_dword_vdsm2");
        return result;
    }

    /**
     * Assert that the table generator produces output identical to the .asm file.
     */
    private void assertEquivalentToFile(String signature) {
        String expected = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, signature);
        assertNotNull(expected, "No .asm file found for: " + signature);
        String actual = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(actual, "Table generator returned null for: " + signature);
        assertEquals(expected, actual, "Mismatch for: " + signature);
    }

    /**
     * Assert that the table generator produces exactly the given ASM body.
     */
    private void assertGenerates(String signature, String expectedBody) {
        String generated = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedBody, generated, "Mismatch for: " + signature);
    }

    private void assertGeneratesAStar(String signature, String expectedBody) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String generated = FragmentTestHelper.generateFromTable(signature, TargetCpu.MOS6502);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedBody, generated, "Mismatch for: " + signature);
        assertEquals(AsmFragmentTableGenerator.GenerationPath.ASTAR, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }
}

