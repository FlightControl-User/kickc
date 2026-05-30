package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Byte ALU synthesis equivalence tests.
 * <p>
 * For every byte ALU .asm file in mos6502-common/ matching
 * vbuaa=vbuaa_{plus|minus|band|bor|bxor}_*, verifies identical output.
 * <p>
 * See [FRAG-PHASES] byte ALU synthesis and [FRAG-VALIDATION].
 */
@ExtendWith(TimingExtension.class)
public class TestFragmentTableGeneratorByteAlu {

    private static final Path FRAGMENT_DIR = FragmentTestHelper.MOS6502_COMMON_DIR;
    private static final Path UNDOC_DIR = Paths.get("src/main/fragment/mos6502-undoc");
    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    // Pattern for byte ALU signatures: vbuaa=vbuaa_{op}_{operand}
    private static final Pattern ALU_PATTERN = Pattern.compile(
            "vbuaa=vbuaa_(plus|minus|band|bor|bxor)_.+");

    // ========================================================
    // Individual known-good tests (sanity checks)
    // ========================================================

    // --- Plus ---
    @Test
    public void testPlusConst() {
        assertGenerates("vbuaa=vbuaa_plus_vbuc1", "clc\nadc #{c1}");
    }

    @Test
    public void testPlusMem() {
        assertGenerates("vbuaa=vbuaa_plus_vbum1", "clc\nadc {m1}");
    }

    @Test
    public void testPlusX() {
        assertGenerates("vbuaa=vbuaa_plus_vbuxx", "stx $ff\nclc\nadc $ff");
    }

    @Test
    public void testPlusY() {
        assertGenerates("vbuaa=vbuaa_plus_vbuyy", "sty $ff\nclc\nadc $ff");
    }

    @Test
    public void testPlusSelf() {
        assertGenerates("vbuaa=vbuaa_plus_vbuaa", "asl");
    }

    @Test
    public void testPlusOneFromXPrefersIncTransfer() {
        assertGenerates("vbuaa=vbuxx_plus_1", "inx\ntxa");
    }

    @Test
    public void testPlusOneXtoXPrefersInx() {
        assertGenerates("vbuxx=vbuxx_plus_1", "inx", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testPlusTwoXtoXPrefersDoubleInx() {
        assertGenerates("vbuxx=vbuxx_plus_2", "inx\ninx", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testPlusTwoYtoYPrefersDoubleIny() {
        assertGenerates("vbuyy=vbuyy_plus_2", "iny\niny", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testPlusOneXtoYPrefersTransferThenIny() {
        assertGenerates("vbuyy=vbuxx_plus_1", "txa\ntay\niny", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testPlusOneYtoXPrefersTransferThenInx() {
        assertGenerates("vbuxx=vbuyy_plus_1", "tya\ntax\ninx", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testPlusOneXtoYVerboseTracingDoesNotFallBack() {
        ByteArrayOutputStream traceBuffer = new ByteArrayOutputStream();
        PrintStream previousVerboseOut = FragmentAStarSolver.verboseOut;
        try {
            FragmentAStarSolver.verboseOut = new PrintStream(traceBuffer, true, StandardCharsets.US_ASCII);
            FragmentAStarSolver.resetThreadDiagnostics();
            AsmFragmentTableGenerator.resetThreadDiagnostics();

            String generated = FragmentTestHelper.generateFromTable("vbuyy=vbuxx_plus_1", TargetCpu.MOS6502);

            assertNotNull(generated, "Table generator returned null for: vbuyy=vbuxx_plus_1");
            assertEquals("txa\ntay\niny", generated, "Mismatch for: vbuyy=vbuxx_plus_1");
            assertEquals(0, FragmentAStarSolver.threadTimeoutCount(),
                    "Verbose tracing caused an avoidable solver timeout:\n"
                            + traceBuffer.toString(StandardCharsets.US_ASCII));
            assertEquals(AsmFragmentTableGenerator.GenerationPath.ASTAR,
                    AsmFragmentTableGenerator.lastGenerationPath(),
                    "Unexpected generation path for: vbuyy=vbuxx_plus_1");
        } finally {
            FragmentAStarSolver.verboseOut = previousVerboseOut;
        }
    }

    @Test
    public void testPlusIdxConstX() {
        assertGenerates("vbuaa=vbuaa_plus_pbuc1_derefidx_vbuxx", "clc\nadc {c1},x");
    }

    @Test
    public void testPlusIdxConstY() {
        assertGenerates("vbuaa=vbuaa_plus_pbuc1_derefidx_vbuyy", "clc\nadc {c1},y");
    }

    @Test
    public void testPlusIdxZpY() {
        assertGenerates("vbuaa=vbuaa_plus_pbuz1_derefidx_vbuyy", "clc\nadc ({z1}),y");
    }

    @Test
    public void testPlusIdxZpYUsesAStarPath() {
        assertGenerates(
                "vbuaa=vbuaa_plus_pbuz1_derefidx_vbuyy",
                "clc\nadc ({z1}),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testPlusDerefZp() {
        assertGenerates("vbuaa=vbuaa_plus__deref_pbuz1", "ldy #0\nclc\nadc ({z1}),y");
    }

    /** IDX_ZP_X: ZP-indirect indexed by X (copy X → Y via $ff, then use (zp),y). */
    @Test
    public void testBorIdxZpX() {
        assertGenerates("vbuaa=vbuaa_bor_pbuz1_derefidx_vbuxx", "stx $ff\nldy $ff\nora ({z1}),y");
    }

    // --- Minus ---
    @Test
    public void testMinusConst() {
        assertGenerates("vbuaa=vbuaa_minus_vbuc1", "sec\nsbc #{c1}");
    }

    @Test
    public void testMinusMem() {
        assertGenerates("vbuaa=vbuaa_minus_vbum1", "sec\nsbc {m1}");
    }

    @Test
    public void testMinusX() {
        assertGenerates("vbuaa=vbuaa_minus_vbuxx", "stx $ff\nsec\nsbc $ff");
    }

    @Test
    public void testMinusY() {
        assertGenerates("vbuaa=vbuaa_minus_vbuyy", "sty $ff\nsec\nsbc $ff");
    }

    @Test
    public void testMinusSelf() {
        assertGenerates("vbuaa=vbuaa_minus_vbuaa", "lda #0");
    }

    @Test
    public void testConstMinusAUsesTwosComplementAddIdentity() {
        assertGenerates("vbuaa=vbuc1_minus_vbuaa", "eor #$ff\nsec\nadc #{c1}",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testMemMinusAUsesTwosComplementAddIdentity() {
        assertGenerates("vbuaa=vbum1_minus_vbuaa", "eor #$ff\nsec\nadc {m1}",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testXMinusAUsesAStarConflictMinusEdge() {
        assertGenerates("vbuaa=vbuxx_minus_vbuaa", "sta $ff\ntxa\nsec\nsbc $ff",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testYMinusAUsesAStarConflictMinusEdge() {
        assertGenerates("vbuaa=vbuyy_minus_vbuaa", "sta $ff\ntya\nsec\nsbc $ff",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testSelfMinusUsesAStarZeroSolve() {
        assertGenerates("vbuaa=vbuaa_minus_vbuaa", "lda #0",
                TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testMinusDerefZp() {
        assertGenerates("vbuaa=vbuaa_minus__deref_pbuz1", "ldy #0\nsec\nsbc ({z1}),y");
    }

    @Test
    public void testUnsignedNestedIdxPlusUsesAStarPath() {
        assertGenerates(
                "vbuaa=pbuz1_derefidx_vbuyy_plus_pbuz2_derefidx_(pbuz3_derefidx_vbuyy)",
                "lda ({z1}),y\nsta $ff\nlda ({z3}),y\ntay\nlda ({z2}),y\nclc\nadc $ff",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testDeepUnsignedNestedIdxPlusUsesAStarPath() {
        assertGenerates(
                "vbuaa=pbuz1_derefidx_(pbuz2_derefidx_vbuyy)_plus_pbuz3_derefidx_(pbuz4_derefidx_vbuyy)",
                "lda ({z4}),y\nsta $ff\nlda ({z2}),y\ntay\nlda ({z1}),y\nldy $ff\nclc\nadc ({z3}),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testSignedIdxPlusUsesAStarPath() {
        assertGenerates(
                "vbsaa=pbsz1_derefidx_vbuyy_plus_pbsz1_derefidx_vbuc1",
                "lda ({z1}),y\nldy #{c1}\nclc\nadc ({z1}),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testSignedIndexedPairPlusUsesAStarPath() {
        assertGenerates(
                "vbsaa=pbsc1_derefidx_vbuyy_plus_pbsc2_derefidx_vbuyy",
                "lda {c1},y\nclc\nadc {c2},y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testMinusOneXtoXPrefersDex() {
        assertGenerates("vbuxx=vbuxx_minus_1", "dex", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testMinusTwoXtoXPrefersDoubleDex() {
        assertGenerates("vbuxx=vbuxx_minus_2", "dex\ndex", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testMinusTwoYtoYPrefersDoubleDey() {
        assertGenerates("vbuyy=vbuyy_minus_2", "dey\ndey", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testMinusOneXtoYPrefersTransferThenDey() {
        assertGenerates("vbuyy=vbuxx_minus_1", "txa\ntay\ndey", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testMinusOneYtoXPrefersTransferThenDex() {
        assertGenerates("vbuxx=vbuyy_minus_1", "tya\ntax\ndex", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // --- Band (AND) ---
    @Test
    public void testBandConst() {
        assertGenerates("vbuaa=vbuaa_band_vbuc1", "and #{c1}");
    }

    @Test
    public void testBandMem() {
        assertGenerates("vbuaa=vbuaa_band_vbum1", "and {m1}");
    }

    @Test
    public void testNestedIdxBandConstUsesAStarPath() {
        assertGenerates(
                "vbuaa=pbuc1_derefidx_(pbuz1_derefidx_vbuyy)_band_vbuc2",
                "lda ({z1}),y\ntay\nlda {c1},y\nand #{c2}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testNestedIdxBorAccUsesAStarPath() {
        assertGenerates(
                "vbuaa=vbuaa_bor_pbuc1_derefidx_(pbuz1_derefidx_vbuyy)",
                "sta $ff\nlda ({z1}),y\ntay\nlda {c1},y\nora $ff",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testNestedIdxBorZpLeftUsesAStarPath() {
        assertGenerates(
                "vbuaa=vbuz1_bor_pbuc1_derefidx_(pbuz2_derefidx_vbuyy)",
                "lda ({z2}),y\ntay\nlda {c1},y\nora {z1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testDoubleNestedIdxBorUsesAStarPath() {
        assertGenerates(
                "vbuaa=pbuc1_derefidx_(pbuz1_derefidx_vbuc2)_bor_pbuc3_derefidx_(pbuz1_derefidx_vbuc4)",
                "ldy #{c2}\nlda ({z1}),y\ntay\nlda {c1},y\nsta $ff\nldy #{c4}\nlda ({z1}),y\ntay\nlda {c3},y\nora $ff",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testNestedQDerefBandUsesAStarPath() {
        assertGenerates(
                "vbuaa=vbuaa_band__deref_(_deref_qbuc1)",
                "ldy {c1}\nsty $fe\nldy {c1}+1\nsty $ff\nldy #0\nand ($fe),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testNestedQDerefBxorConstUsesAStarPath() {
        assertGenerates(
                "vbuaa=_deref_(_deref_qbuc1)_bxor_vbuc2",
                "ldy {c1}\nsty $fe\nldy {c1}+1\nsty $ff\nldy #0\nlda ($fe),y\neor #{c2}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testBandX() {
        assertGenerates("vbuaa=vbuaa_band_vbuxx", "stx $ff\nand $ff");
    }

    @Test
    public void testBandY() {
        assertGenerates("vbuaa=vbuaa_band_vbuyy", "sty $ff\nand $ff");
    }

    @Test
    public void testBandIdxConstX() {
        assertGenerates("vbuaa=vbuaa_band_pbuc1_derefidx_vbuxx", "and {c1},x");
    }

    @Test
    public void testBandIdxZpY() {
        assertGenerates("vbuaa=vbuaa_band_pbuz1_derefidx_vbuyy", "and ({z1}),y");
    }

    @Test
    public void testBandXWithAUsesUndocumentedAxsMatchesDisk() {
        String signature = "vbuxx=vbuxx_band_vbuaa";
        String expectedBody = FragmentTestHelper.loadFragmentBody(UNDOC_DIR, signature);
        assertNotNull(expectedBody, "Expected .asm file body for: " + signature);
        assertGenerates(signature, expectedBody, TargetCpu.MOS6502X, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testBandDerefZp() {
        assertGenerates("vbuaa=vbuaa_band__deref_pbuz1", "ldy #0\nand ({z1}),y");
    }

    // --- Bor (OR) ---
    @Test
    public void testBorConst() {
        assertGenerates("vbuaa=vbuaa_bor_vbuc1", "ora #{c1}");
    }

    @Test
    public void testBorMem() {
        assertGenerates("vbuaa=vbuaa_bor_vbum1", "ora {m1}");
    }

    @Test
    public void testBorX() {
        assertGenerates("vbuaa=vbuaa_bor_vbuxx", "stx $ff\nora $ff");
    }

    @Test
    public void testBorSelf() {
        assertGenerates("vbuaa=vbuaa_bor_vbuaa", "");
    }

    @Test
    public void testBorIdxConstX() {
        assertGenerates("vbuaa=vbuaa_bor_pbuc1_derefidx_vbuxx", "ora {c1},x");
    }

    @Test
    public void testBorDerefZp() {
        assertGenerates("vbuaa=vbuaa_bor__deref_pbuz1", "ldy #0\nora ({z1}),y");
    }

    // --- Bxor (XOR) ---
    @Test
    public void testBxorConst() {
        assertGenerates("vbuaa=vbuaa_bxor_vbuc1", "eor #{c1}");
    }

    @Test
    public void testBxorMem() {
        assertGenerates("vbuaa=vbuaa_bxor_vbum1", "eor {m1}");
    }

    @Test
    public void testBxorX() {
        assertGenerates("vbuaa=vbuaa_bxor_vbuxx", "stx $ff\neor $ff");
    }

    @Test
    public void testBxorIdxConstX() {
        assertGenerates("vbuaa=vbuaa_bxor_pbuc1_derefidx_vbuxx", "eor {c1},x");
    }

    @Test
    public void testBxorDerefZp() {
        assertGenerates("vbuaa=vbuaa_bxor__deref_pbuz1", "ldy #0\neor ({z1}),y");
    }

    // ========================================================
    // Byte-extraction operand tests (A op BYTE1/BYTE0 of multi-byte mem)
    // ========================================================

    @Test public void testBorByte1WordMem()   { assertGenerates("vbuaa=vbuaa_bor__byte1_vwum1",  "ora {m1}+1"); }
    @Test public void testBorByte1SWordMem()  { assertGenerates("vbuaa=vbuaa_bor__byte1_vwsm1",  "ora {m1}+1"); }
    @Test public void testBorByte0PtrMem()    { assertGenerates("vbuaa=vbuaa_bor__byte0_pvom1",  "ora {m1}"); }
    @Test public void testPlusByte1WordMem()  { assertGenerates("vbuaa=vbuaa_plus__byte1_vwum1", "clc\nadc {m1}+1"); }
    @Test public void testPlusByte1SWordMem() { assertGenerates("vbuaa=vbuaa_plus__byte1_vwsm1", "clc\nadc {m1}+1"); }



    /**
     * Provides all byte ALU signatures found in the fragment directory.
     */
    static Stream<String> byteAluSignatures() {
        return listByteAluSignatures(FRAGMENT_DIR).stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("byteAluSignatures")
    public void testEquivalenceWithAsmFile(String signature) {
        String expectedBody = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, signature);
        assertNotNull(expectedBody, "Expected .asm file body for: " + signature);

        String generatedBody = FragmentTestHelper.generateFromTable(signature, CPU);
        if (generatedBody == null) {
            // Not yet covered by the table generator — skip (not fail)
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
        List<String> signatures = listByteAluSignatures(FRAGMENT_DIR);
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
                mismatchList.add(sig);
            }
        }

        System.out.println("=== Byte ALU Synthesis Coverage ===");
        System.out.println("Total .asm files: " + total);
        System.out.println("Generated by table: " + generated + " (" + (total > 0 ? (100 * generated / total) : 0) + "%)");
        System.out.println("  Matched: " + matched);
        System.out.println("  Mismatched: " + mismatched);
        System.out.println("Not yet covered: " + skippedList.size());
        if (!skippedList.isEmpty()) {
            System.out.println("Skipped signatures:");
            for (String s : skippedList) {
                System.out.println("  " + s);
            }
        }
        if (!mismatchList.isEmpty()) {
            System.out.println("Mismatched signatures:");
            for (String s : mismatchList) {
                System.out.println("  " + s);
            }
        }
    }

    // ========================================================
    // Helpers
    // ========================================================

    /**
     * List all byte ALU signatures (vbuaa=vbuaa_{op}_*) from the fragment directory.
     */
    static List<String> listByteAluSignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) -> name.endsWith(".asm") && ALU_PATTERN.matcher(name.replace(".asm", "")).matches());
        if (files != null) {
            for (File file : files) {
                result.add(file.getName().replace(".asm", ""));
            }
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

