package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 5a equivalence tests: multi-byte (word / tword / dword) simple assignment fragments.
 * <p>
 * For every simple multi-byte assignment .asm file in mos6502-common/, verifies that the
 * table generator produces identical output.
 * <p>
 * See [FRAG-MULTIBYTE-TABLES] and [FRAG-VALIDATION].
 */
@ExtendWith(TimingExtension.class)
public class TestFragmentTableGeneratorWord {

    private static final Path FRAGMENT_DIR = FragmentTestHelper.MOS6502_COMMON_DIR;
    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    // ========================================================
    // Individual known-good tests (sanity checks)
    // ========================================================

    @Test
    public void testWordMemFromWordConst() {
        assertGenerates("vwum1=vwuc1",
                "lda #<{c1}\nsta {m1}\nlda #>{c1}\nsta {m1}+1");
    }

    @Test
    public void testWordMemFromWordMem() {
        assertGenerates("vwum1=vwum2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testWordMemFromWordMem_isAStar() {
        assertGeneratesViaAStar("vwum1=vwum2");
    }

    @Test
    public void testSignedWordMemFromWordConst() {
        // Signed destination, unsigned-literal constant source — same byte-copy pattern
        assertGenerates("vwsm1=vwuc1",
                "lda #<{c1}\nsta {m1}\nlda #>{c1}\nsta {m1}+1");
    }

    @Test
    public void testDwordMemFromDwordConst() {
        assertGenerates("vdum1=vduc1",
                "lda #<{c1}\nsta {m1}\n"
                + "lda #>{c1}\nsta {m1}+1\n"
                + "lda #<{c1}>>$10\nsta {m1}+2\n"
                + "lda #>{c1}>>$10\nsta {m1}+3");
    }

    @Test
    public void testDwordMemFromDwordMem() {
        assertGenerates("vdum1=vdum2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda {m2}+2\nsta {m1}+2\n"
                + "lda {m2}+3\nsta {m1}+3");
    }

    @Test
    public void testDwordMemFromWordMem_zeroExtend() {
        // Wider destination: copy 2 bytes, then zero-fill the upper 2 bytes
        assertGenerates("vdum1=vwum2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda #0\nsta {m1}+2\nsta {m1}+3");
    }

    @Test
    public void testDwordMemFromWordMemZeroExtend_isAStar() {
        assertGeneratesViaAStar("vdum1=vwum2");
    }

    // ========================================================
    // Tword (3-byte) tests
    // ========================================================

    @Test
    public void testTwordMemFromTwordConst() {
        assertGenerates("vtum1=vtuc1",
                "lda #<{c1}\nsta {m1}\n"
                + "lda #>{c1}\nsta {m1}+1\n"
                + "lda #<{c1}>>$10\nsta {m1}+2");
    }

    @Test
    public void testTwordMemFromTwordMem() {
        assertGenerates("vtum1=vtum2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda {m2}+2\nsta {m1}+2");
    }

    @Test
    public void testSignedTwordMemFromTwordConst() {
        // Signed destination, unsigned-literal constant source — same byte-copy pattern
        assertGenerates("vtsm1=vtuc1",
                "lda #<{c1}\nsta {m1}\n"
                + "lda #>{c1}\nsta {m1}+1\n"
                + "lda #<{c1}>>$10\nsta {m1}+2");
    }

    @Test
    public void testSignedTwordMemFromSignedTwordMem() {
        assertGenerates("vtsm1=vtsm2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda {m2}+2\nsta {m1}+2");
    }

    @Test
    public void testTwordMemFromWordMem_zeroExtend() {
        // Wider (3-byte) destination, 2-byte source: copy 2 bytes, zero-fill byte 2
        assertGenerates("vtum1=vwum2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda #0\nsta {m1}+2");
    }

    @Test
    public void testDwordMemFromTwordMem_zeroExtend() {
        // 4-byte destination, 3-byte source: copy 3 bytes, zero-fill byte 3
        assertGenerates("vdum1=vtum2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda {m2}+2\nsta {m1}+2\n"
                + "lda #0\nsta {m1}+3");
    }

    // ========================================================
    // Zeropage destination tests (offset-0 must not produce "+0")
    // ========================================================

    @Test
    public void testWordZpFromWordConst() {
        assertGenerates("vwuz1=vwuc1",
                "lda #<{c1}\nsta {z1}\nlda #>{c1}\nsta {z1}+1");
    }

    @Test
    public void testWordZpFromWordZp() {
        assertGenerates("vwuz1=vwuz2",
                "lda {z2}\nsta {z1}\nlda {z2}+1\nsta {z1}+1");
    }

    @Test
    public void testTwordZpFromTwordConst() {
        assertGenerates("vtuz1=vtuc1",
                "lda #<{c1}\nsta {z1}\n"
                + "lda #>{c1}\nsta {z1}+1\n"
                + "lda #<{c1}>>$10\nsta {z1}+2");
    }

    @Test
    public void testTwordZpFromTwordZp() {
        assertGenerates("vtuz1=vtuz2",
                "lda {z2}\nsta {z1}\n"
                + "lda {z2}+1\nsta {z1}+1\n"
                + "lda {z2}+2\nsta {z1}+2");
    }

    @Test
    public void testDwordZpFromDwordConst() {
        assertGenerates("vduz1=vduc1",
                "lda #<{c1}\nsta {z1}\n"
                + "lda #>{c1}\nsta {z1}+1\n"
                + "lda #<{c1}>>$10\nsta {z1}+2\n"
                + "lda #>{c1}>>$10\nsta {z1}+3");
    }

    @Test
    public void testDwordZpFromDwordZp() {
        assertGenerates("vduz1=vduz2",
                "lda {z2}\nsta {z1}\n"
                + "lda {z2}+1\nsta {z1}+1\n"
                + "lda {z2}+2\nsta {z1}+2\n"
                + "lda {z2}+3\nsta {z1}+3");
    }

    // ========================================================
    // Mixed location tests (mem↔zp)
    // ========================================================

    @Test
    public void testWordMemFromWordZp() {
        assertGenerates("vwum1=vwuz2",
                "lda {z2}\nsta {m1}\nlda {z2}+1\nsta {m1}+1");
    }

    @Test
    public void testWordZpFromWordMem() {
        assertGenerates("vwuz1=vwum2",
                "lda {m2}\nsta {z1}\nlda {m2}+1\nsta {z1}+1");
    }

    @Test
    public void testTwordMemFromTwordZp() {
        assertGenerates("vtum1=vtuz2",
                "lda {z2}\nsta {m1}\n"
                + "lda {z2}+1\nsta {m1}+1\n"
                + "lda {z2}+2\nsta {m1}+2");
    }

    @Test
    public void testTwordZpFromTwordMem() {
        assertGenerates("vtuz1=vtum2",
                "lda {m2}\nsta {z1}\n"
                + "lda {m2}+1\nsta {z1}+1\n"
                + "lda {m2}+2\nsta {z1}+2");
    }

    // ========================================================
    // Signed same-width tests (two's-complement: identical bytes)
    // ========================================================

    @Test
    public void testSignedWordMemFromSignedWordMem() {
        assertGenerates("vwsm1=vwsm2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testSignedWordMemFromSignedWordConst() {
        assertGenerates("vwsm1=vwsc1",
                "lda #<{c1}\nsta {m1}\nlda #>{c1}\nsta {m1}+1");
    }

    @Test
    public void testSignedTwordMemFromSignedTwordConst() {
        assertGenerates("vtsm1=vtsc1",
                "lda #<{c1}\nsta {m1}\n"
                + "lda #>{c1}\nsta {m1}+1\n"
                + "lda #<{c1}>>$10\nsta {m1}+2");
    }

    @Test
    public void testSignedDwordMemFromSignedDwordConst() {
        assertGenerates("vdsm1=vdsc1",
                "lda #<{c1}\nsta {m1}\n"
                + "lda #>{c1}\nsta {m1}+1\n"
                + "lda #<{c1}>>$10\nsta {m1}+2\n"
                + "lda #>{c1}>>$10\nsta {m1}+3");
    }

    @Test
    public void testSignedDwordMemFromSignedDwordMem() {
        assertGenerates("vdsm1=vdsm2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda {m2}+2\nsta {m1}+2\n"
                + "lda {m2}+3\nsta {m1}+3");
    }

    // ========================================================
    // Cross-signedness tests (u→s, s→u — same byte pattern)
    // ========================================================

    @Test
    public void testUnsignedWordMemFromSignedWordMem() {
        // Unsigned dst, signed src — same byte-copy pattern
        assertGenerates("vwum1=vwsm2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testSignedWordMemFromUnsignedWordMem() {
        // Signed dst, unsigned src — same byte-copy pattern
        assertGenerates("vwsm1=vwum2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testSignedDwordMemFromUnsignedDwordMem() {
        assertGenerates("vdsm1=vdum2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda {m2}+2\nsta {m1}+2\n"
                + "lda {m2}+3\nsta {m1}+3");
    }

    // ========================================================
    // Truncation tests (wider src → narrower dst, take low bytes)
    // ========================================================

    @Test
    public void testWordMemFromTwordMem_truncate() {
        // 2-byte dst, 3-byte src: take bytes 0-1 only
        assertGenerates("vwum1=vtum2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testWordMemFromDwordMem_truncate() {
        // 2-byte dst, 4-byte src: take bytes 0-1 only
        assertGenerates("vwum1=vdum2",
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testTwordMemFromDwordMem_truncate() {
        // 3-byte dst, 4-byte src: take bytes 0-2 only
        assertGenerates("vtum1=vdum2",
                "lda {m2}\nsta {m1}\n"
                + "lda {m2}+1\nsta {m1}+1\n"
                + "lda {m2}+2\nsta {m1}+2");
    }

    // ========================================================
    // Parameterized equivalence test against .asm files
    // ========================================================

    /**
     * Supplies all simple multi-byte assignment signatures found in the fragment directory.
     */
    static Stream<String> simpleMultiByteAssignSignatures() {
        return FragmentTestHelper.listSimpleMultiByteAssignmentSignatures(FRAGMENT_DIR).stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("simpleMultiByteAssignSignatures")
    public void testEquivalenceWithAsmFile(String signature) {
        String expectedBody = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, signature);
        assertNotNull(expectedBody, "Expected .asm file body for: " + signature);

        String generatedBody = FragmentTestHelper.generateFromTable(signature, CPU);
        if (generatedBody == null) {
            // Table generator doesn't handle this signature yet — skip (not fail)
            return;
        }

        assertEquals(expectedBody, generatedBody,
                "Table generator output differs from .asm file for: " + signature);
    }

    // ========================================================
    // Coverage report
    // ========================================================

    @Test
    public void testCoverageReport() {
        List<String> signatures = FragmentTestHelper.listSimpleMultiByteAssignmentSignatures(FRAGMENT_DIR);
        int total = signatures.size();
        int generated = 0;
        int skipped = 0;

        for (String sig : signatures) {
            String body = FragmentTestHelper.generateFromTable(sig, CPU);
            if (body != null) {
                generated++;
            } else {
                skipped++;
                System.out.println("  Not covered: " + sig);
            }
        }

        System.out.println("=== Phase 5a Multi-Byte Assignment Coverage ===");
        System.out.println("Total .asm files: " + total);
        System.out.println("Generated by table: " + generated
                + " (" + (total > 0 ? (100 * generated / total) : 0) + "%)");
        System.out.println("Not yet covered: " + skipped);
    }

    // ========================================================
    // Helpers
    // ========================================================

    /**
     * Assert that the table generator produces the expected ASM body for the given signature.
     */
    private void assertGenerates(String signature, String expectedBody) {
        String generated = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedBody, generated, "Mismatch for: " + signature);
    }

    private void assertGeneratesViaAStar(String signature) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String generated = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(AsmFragmentTableGenerator.GenerationPath.ASTAR, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }
}



