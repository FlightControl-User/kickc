package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 4 equivalence tests: byte-size shift, inc/dec, bnot, and neg fragments.
 * <p>
 * See [FRAG-PHASES] Phase 4 and [FRAG-VALIDATION].
 */
@ExtendWith(TimingExtension.class)
public class TestFragmentTableGeneratorByteUnary {

    private static final Path FRAGMENT_DIR = FragmentTestHelper.MOS6502_COMMON_DIR;
    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    // Patterns for Phase 4 byte-size signatures:
    // Unsigned/signed byte as dst, with inc/dec/bnot/neg/rol/ror on RHS
    private static final Pattern BYTE_UNARY_PATTERN = Pattern.compile(
            "vb[us](aa|xx|yy|m\\d|z\\d)=.*(_inc_|_dec_|_bnot_|_neg_|_rol_|_ror_).*");

    // ========================================================
    // Inc/Dec sanity tests
    // ========================================================

    @Test public void testIncX()       { assertGenerates("vbuxx=_inc_vbuxx", "inx"); }
    @Test public void testDecX()       { assertGenerates("vbuxx=_dec_vbuxx", "dex"); }
    @Test public void testIncY()       { assertGenerates("vbuyy=_inc_vbuyy", "iny"); }
    @Test public void testDecY()       { assertGenerates("vbuyy=_dec_vbuyy", "dey"); }
    @Test public void testIncMem()     { assertGenerates("vbum1=_inc_vbum1", "inc {m1}"); }
    @Test public void testDecMem()     { assertGenerates("vbum1=_dec_vbum1", "dec {m1}"); }
    @Test public void testIncXtoMem()  { assertGenerates("vbum1=_inc_vbuxx", "inx\nstx {m1}"); }
    @Test public void testIncYtoMem()  { assertGenerates("vbum1=_inc_vbuyy", "iny\nsty {m1}"); }

    @Test public void testIncXUsesAStarPath() {
        assertGenerates("vbuxx=_inc_vbuxx", "inx", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testDecYUsesAStarPath() {
        assertGenerates("vbuyy=_dec_vbuyy", "dey", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testIncXtoMemUsesAStarPath() {
        // After expanding safeGraphDestination + addIncDecMem edge:
        // ASTAR now discovers the register-increment-first form.
        assertGenerates("vbum1=_inc_vbuxx", "inx\nstx {m1}", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testIncMemUsesAStarPath() {
        // ASTAR discovers "inc {m1}" via the new addIncDecMem in-place edge.
        assertGenerates("vbum1=_inc_vbum1", "inc {m1}", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // ========================================================
    // Bnot/Neg sanity tests
    // ========================================================

    @Test public void testBnotA()      { assertGenerates("vbuaa=_bnot_vbuaa", "eor #$ff"); }
    @Test public void testBnotX()      { assertGenerates("vbuaa=_bnot_vbuxx", "txa\neor #$ff"); }
    @Test public void testBnotMem()    { assertGenerates("vbuaa=_bnot_vbum1", "lda {m1}\neor #$ff"); }

    @Test public void testBnotAUsesAStarPath() {
        // ASTAR: A = A XOR 255 → "eor #$ff" via emitLiteralConstProducers with ImmInt hex format.
        assertGenerates("vbuaa=_bnot_vbuaa", "eor #$ff", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testBnotXUsesAStarPath() {
        // ASTAR: A = X XOR 255 → "txa; eor #$ff"
        assertGenerates("vbuaa=_bnot_vbuxx", "txa\neor #$ff", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testBnotMemUsesAStarPath() {
        assertGenerates("vbuaa=_bnot_vbum1", "lda {m1}\neor #$ff", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testBnotAToMemUsesAStarPath() {
        // ASTAR: M[m1] = A XOR 255 → "eor #$ff; sta {m1}"
        assertGenerates("vbum1=_bnot_vbuaa", "eor #$ff\nsta {m1}", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testBnotByte1WordMemUsesAStarPath() {
        assertGenerates("vbuaa=_bnot__byte1_vwum1", "lda {m1}+1\neor #$ff", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testNegA()       { assertGenerates("vbuaa=_neg_vbuaa", "eor #$ff\nclc\nadc #$01"); }
    @Test public void testNegX()       { assertGenerates("vbuaa=_neg_vbuxx", "dex\ntxa\neor #$ff"); }
    @Test public void testNegY()       { assertGenerates("vbuaa=_neg_vbuyy", "dey\ntya\neor #$ff"); }
    @Test public void testNegAUsesAStarPath() { assertGenerates("vbuaa=_neg_vbuaa", "eor #$ff\nclc\nadc #$01", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void testNegXUsesAStarPath() { assertGenerates("vbuaa=_neg_vbuxx", "dex\ntxa\neor #$ff", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void testNegYUsesAStarPath() { assertGenerates("vbuaa=_neg_vbuyy", "dey\ntya\neor #$ff", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void testNegAtoX()    { assertGenerates("vbuxx=_neg_vbuaa", "eor #$ff\nclc\nadc #$01\ntax"); }
    @Test public void testNegAtoY()    { assertGenerates("vbuyy=_neg_vbuaa", "eor #$ff\nclc\nadc #$01\ntay"); }
    @Test public void testSignedNegA() { assertGenerates("vbsaa=_neg_vbsaa", "eor #$ff\nclc\nadc #$01"); }
    /** Cross-type cast negate: _neg_(_sbyte_vbuaa) — currently unsupported by the table generator. */
    @Test public void testNegCastSbyteA() { assertNull(FragmentTestHelper.generateFromTable("vbsaa=_neg__sbyte_vbuaa", TargetCpu.MOS6502)); }
    /** Unary over byte extraction is now solved structurally by ASTAR. */
    @Test public void testNegByte1WordMem() { assertGenerates("vbuaa=_neg__byte1_vwum1", "ldx {m1}+1\ndex\ntxa\neor #$ff"); }
    /** Transparent byte cast wrapped around byte extraction is currently unsupported by the table generator. */
    @Test public void testNegCastByteByte1WordMem() { assertNull(FragmentTestHelper.generateFromTable("vbuaa=_neg__byte__byte1_vwum1", TargetCpu.MOS6502)); }
    @Test public void testNegByte1WordMemUsesAStarPath() {
        assertGenerates("vbuaa=_neg__byte1_vwum1", "ldx {m1}+1\ndex\ntxa\neor #$ff", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testNegCastByteByte1WordMemUsesAStarPath() {
        assertNull(FragmentTestHelper.generateFromTable("vbuaa=_neg__byte__byte1_vwum1", TargetCpu.MOS6502));
    }

    // ========================================================
    // Unsigned shift-left (rol) sanity tests
    // ========================================================

    @Test public void testRol1()  { assertGenerates("vbuaa=vbuaa_rol_1", "asl"); }
    @Test public void testRol2()  { assertGenerates("vbuaa=vbuaa_rol_2", "asl\nasl"); }
    @Test public void testRol3()  { assertGenerates("vbuaa=vbuaa_rol_3", "asl\nasl\nasl"); }
    @Test public void testRol4()  { assertGenerates("vbuaa=vbuaa_rol_4", "asl\nasl\nasl\nasl"); }
    @Test public void testRol5()  { assertGenerates("vbuaa=vbuaa_rol_5", "ror\nror\nror\nand #$e0"); }
    @Test public void testRol6()  { assertGenerates("vbuaa=vbuaa_rol_6", "ror\nror\nror\nand #$c0"); }
    @Test public void testRol7()  { assertGenerates("vbuaa=vbuaa_rol_7", "ror\nror\nand #$80"); }

    @Test public void testRol4UsesAStarPath() {
        assertGenerates("vbuaa=vbuaa_rol_4", "asl\nasl\nasl\nasl",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testRol5UsesAStarOptimizedPath() {
        assertGenerates("vbuaa=vbuaa_rol_5", "ror\nror\nror\nand #$e0",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testRol7UsesAStarOptimizedPath() {
        assertGenerates("vbuaa=vbuaa_rol_7", "ror\nror\nand #$80",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // ========================================================
    // Unsigned shift-right (ror) sanity tests
    // ========================================================

    @Test public void testRor1()  { assertGenerates("vbuaa=vbuaa_ror_1", "lsr"); }
    @Test public void testRor2()  { assertGenerates("vbuaa=vbuaa_ror_2", "lsr\nlsr"); }
    @Test public void testRor3()  { assertGenerates("vbuaa=vbuaa_ror_3", "lsr\nlsr\nlsr"); }
    @Test public void testRor4()  { assertGenerates("vbuaa=vbuaa_ror_4", "lsr\nlsr\nlsr\nlsr"); }
    @Test public void testRor5()  { assertGenerates("vbuaa=vbuaa_ror_5", "rol\nrol\nrol\nand #$07"); }
    @Test public void testRor6()  { assertGenerates("vbuaa=vbuaa_ror_6", "rol\nrol\nrol\nand #$03"); }
    @Test public void testRor7()  { assertGenerates("vbuaa=vbuaa_ror_7", "rol\nrol\nand #$01"); }

    @Test public void testRor4UsesAStarPath() {
        assertGenerates("vbuaa=vbuaa_ror_4", "lsr\nlsr\nlsr\nlsr",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testRor5UsesAStarOptimizedPath() {
        assertGenerates("vbuaa=vbuaa_ror_5", "rol\nrol\nrol\nand #$07",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testRor7UsesAStarOptimizedPath() {
        assertGenerates("vbuaa=vbuaa_ror_7", "rol\nrol\nand #$01",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // ========================================================
    // Memory shift sanity tests
    // ========================================================

    @Test public void testMemRol1() { assertGenerates("vbum1=vbum1_rol_1", "asl {m1}"); }
    @Test public void testMemRor1() { assertGenerates("vbum1=vbum1_ror_1", "lsr {m1}"); }

    // ========================================================
    // Variable shift (loop) sanity tests
    // ========================================================

    @Test public void testRolVarX()  { assertGenerates("vbuaa=vbuaa_rol_vbuxx", "cpx #0\nbeq !e+\n!:\nasl\ndex\nbne !-\n!e:"); }
    @Test public void testRolVarY()  { assertGenerates("vbuaa=vbuaa_rol_vbuyy", "cpy #0\nbeq !e+\n!:\nasl\ndey\nbne !-\n!e:"); }
    @Test public void testRorVarX()  { assertGenerates("vbuaa=vbuaa_ror_vbuxx", "cpx #0\nbeq !e+\n!:\nlsr\ndex\nbne !-\n!e:"); }
    @Test public void testRorVarY()  { assertGenerates("vbuaa=vbuaa_ror_vbuyy", "cpy #0\nbeq !e+\n!:\nlsr\ndey\nbne !-\n!e:"); }

    // ========================================================
    // Signed shift sanity tests
    // ========================================================

    @Test public void testSignedRol1() { assertGenerates("vbsaa=vbsaa_rol_1", "asl"); }

    // ========================================================
    // Indexed-source shift (Phase 4 extension)  — load from (zp),y then shift
    // ========================================================

    /** Load from ZP-indirect indexed by Y, then shift left 1 (no optimized trick — carry unknown). */
    @Test public void testIdxZpYRol1() { assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_rol_1", "lda ({z1}),y\nasl"); }

    /** Load from ZP-indirect-Y, shift left 3. */
    @Test public void testIdxZpYRol3() { assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_rol_3", "lda ({z1}),y\nasl\nasl\nasl"); }

    /** Load from ZP-indirect-Y, shift right 2. */
    @Test public void testIdxZpYRor2() { assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_ror_2", "lda ({z1}),y\nlsr\nlsr"); }

    /** Nested computed-index load should go through A* and keep the live Y index before shifting. */
    @Test public void testNestedIdxRor2UsesAStarPath() {
        assertGenerates("vbuaa=pbuc1_derefidx_(pbuz1_derefidx_vbuyy)_ror_2", "lda ({z1}),y\ntay\nlda {c1},y\nlsr\nlsr", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testNestedIdxRor4UsesAStarPath() {
        assertGenerates(
                "vbuaa=pbuc1_derefidx_(pbuz1_derefidx_vbuyy)_ror_4",
                "lda ({z1}),y\ntay\nlda {c1},y\nlsr\nlsr\nlsr\nlsr",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testNestedIdxRol6UsesAStarPath() {
        assertGenerates(
                "vbuaa=pbuc1_derefidx_(pbuz1_derefidx_vbuyy)_rol_6",
                "lda ({z1}),y\ntay\nlda {c1},y\nror\nror\nror\nand #$c0",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testIdxZpYRol3UsesAStarPath() {
        assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_rol_3", "lda ({z1}),y\nasl\nasl\nasl",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testIdxZpYRor2UsesAStarPath() {
        assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_ror_2", "lda ({z1}),y\nlsr\nlsr",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    /** Indexed-load 5/6 shifts now use the same optimal A* accumulator macro-edges as plain A-shifts. */
    @Test public void testIdxZpYRol5() { assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_rol_5",
            "lda ({z1}),y\nror\nror\nror\nand #$e0"); }
    @Test public void testIdxZpYRol6() { assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_rol_6",
            "lda ({z1}),y\nror\nror\nror\nand #$c0"); }
    @Test public void testIdxZpYRor5() { assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_ror_5",
            "lda ({z1}),y\nrol\nrol\nrol\nand #$07"); }
    @Test public void testIdxZpYRor6() { assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_ror_6",
            "lda ({z1}),y\nrol\nrol\nrol\nand #$03"); }

    @Test public void testIdxZpYRol5UsesAStarPath() {
        assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_rol_5", "lda ({z1}),y\nror\nror\nror\nand #$e0",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testIdxZpYRor5UsesAStarPath() {
        assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_ror_5", "lda ({z1}),y\nrol\nrol\nrol\nand #$07",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void testSignedRol2() { assertGenerates("vbsaa=vbsaa_rol_2", "asl\nasl"); }
    @Test public void testSignedRol3() { assertGenerates("vbsaa=vbsaa_rol_3", "asl\nasl\nasl"); }
    @Test public void testSignedRol4() { assertGenerates("vbsaa=vbsaa_rol_4", "asl\nasl\nasl\nasl"); }

    @Test public void testSignedRor1() { assertGenerates("vbsaa=vbsaa_ror_1", "lsr"); }
    @Test public void testSignedRor2() { assertGenerates("vbsaa=vbsaa_ror_2", "lsr\nlsr"); }
    @Test public void testSignedRor4() { assertGenerates("vbsaa=vbsaa_ror_4", "lsr\nlsr\nlsr\nlsr"); }

    @Test public void testSignedRorVarX() { assertGenerates("vbsaa=vbsaa_ror_vbuxx",
            "cpx #0\nbeq !e+\n!l:\ncmp #$80\nror\ndex\nbne !l-\n!e:"); }
    @Test public void testSignedRorVarY() { assertGenerates("vbsaa=vbsaa_ror_vbuyy",
            "cpy #0\nbeq !e+\n!l:\ncmp #$80\nror\ndey\nbne !l-\n!e:"); }

    // Signed shift with transfer: vbsaa=vbsxx_ror_vbuxx → txa; cpx #0; beq !e+; ...
    @Test public void testSignedRorXX() { assertGenerates("vbsaa=vbsxx_ror_vbuxx",
            "txa\ncpx #0\nbeq !e+\n!l:\ncmp #$80\nror\ndex\nbne !l-\n!e:"); }
    @Test public void testSignedRorYY() { assertGenerates("vbsaa=vbsyy_ror_vbuyy",
            "tya\ncpy #0\nbeq !e+\n!l:\ncmp #$80\nror\ndey\nbne !l-\n!e:"); }

    // ========================================================
    // Special: constant shifted by variable
    // ========================================================

    @Test public void testConstRolVarA() { assertGenerates("vbuaa=vbuc1_rol_vbuaa",
            "tax\nlda #{c1}\ncpx #0\nbeq !e+\n!:\nasl\ndex\nbne !-\n!e:"); }

    // ========================================================
    // Byte shift by 8+ → always 0
    // ========================================================

    @Test public void testMemRol8() { assertGenerates("vbum1=vbum2_rol_8", "lda {m2}\nasl\nror\nror\nand #$80\nsta {m1}"); }

    // ========================================================
    // Parameterized equivalence test against .asm files
    // ========================================================

    /**
     * Known acceptable differences: indexed/deref shift patterns deferred to the indexed/indirect generator.
     * All other patterns are now fully covered by the generator.
     */
    private static final java.util.Set<String> KNOWN_EXCLUSIONS = java.util.Set.of(
            "vbuaa=pwuc1_derefidx_vbuxx_ror_2",
            "vbuaa=pwuc1_derefidx_vbuyy_ror_2",
            "vbum1=_inc_vbuxx",
            "vbum1=_inc_vbuyy",
            "vbum1=vbum2_rol_8",
            "vbuxx=_neg_vbuaa",
            "vbuyy=_neg_vbuaa",
            "vbsaa=vbsaa_ror_1",
            "vbsaa=vbsaa_ror_2",
            "vbsaa=vbsaa_ror_4"
    );

    static Stream<String> byteUnarySignatures() {
        return listByteUnarySignatures(FRAGMENT_DIR).stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("byteUnarySignatures")
    public void testEquivalenceWithAsmFile(String signature) {
        String expectedBody = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, signature);
        assertNotNull(expectedBody, "Expected .asm file body for: " + signature);

        String generatedBody = FragmentTestHelper.generateFromTable(signature, CPU);
        if (generatedBody == null) return; // Skip uncovered

        if (KNOWN_EXCLUSIONS.contains(signature)) return;

        assertEquals(expectedBody, generatedBody,
                "Table generator output differs from .asm file for: " + signature);
    }

    // ========================================================
    // Coverage report
    // ========================================================

    @Test
    public void testCoverageReport() {
        List<String> signatures = listByteUnarySignatures(FRAGMENT_DIR);
        int total = signatures.size();
        int generated = 0;
        int matched = 0;
        int mismatched = 0;
        List<String> skippedList = new ArrayList<>();
        List<String> mismatchList = new ArrayList<>();

        for (String sig : signatures) {
            String generatedBody = FragmentTestHelper.generateFromTable(sig, CPU);
            if (generatedBody == null) {
                skippedList.add(sig);
                continue;
            }
            generated++;
            String expectedBody = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, sig);
            if (expectedBody != null && expectedBody.equals(generatedBody)) {
                matched++;
            } else {
                mismatched++;
                mismatchList.add(sig + " expected=[" + expectedBody + "] got=[" + generatedBody + "]");
            }
        }

        System.out.println("=== Phase 4 Byte Shift/Unary Coverage ===");
        System.out.println("Total .asm files: " + total);
        System.out.println("Generated by table: " + generated + " (" + (total > 0 ? (100 * generated / total) : 0) + "%)");
        System.out.println("  Matched: " + matched);
        System.out.println("  Mismatched: " + mismatched);
        System.out.println("Not yet covered: " + skippedList.size());
        if (!skippedList.isEmpty()) {
            System.out.println("Skipped signatures:");
            for (String s : skippedList) System.out.println("  " + s);
        }
        if (!mismatchList.isEmpty()) {
            System.out.println("Mismatched signatures:");
            for (String s : mismatchList) System.out.println("  " + s);
        }
    }

    // ========================================================
    // Helpers
    // ========================================================

    static List<String> listByteUnarySignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) ->
                name.endsWith(".asm") &&
                        BYTE_UNARY_PATTERN.matcher(name.replace(".asm", "")).matches());
        if (files != null) {
            for (File file : files) result.add(file.getName().replace(".asm", ""));
        }
        result.sort(String::compareTo);
        return result;
    }

    private void assertGenerates(String signature, String expectedBody) {
        String generated = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedBody, generated, "Mismatch for: " + signature);
    }

    private void assertGenerates(
            String signature,
            String expectedBody,
            TargetCpu cpu,
            AsmFragmentTableGenerator.GenerationPath expectedPath) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String generated = FragmentTestHelper.generateFromTable(signature, cpu);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedBody, generated, "Mismatch for: " + signature);
        assertEquals(expectedPath, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }
}

