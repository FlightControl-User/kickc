package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.ScratchLayout;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentSolution;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Byte assignment / data movement equivalence tests.
 * <p>
 * For every simple byte assignment .asm file in mos6502-common/,
 * verifies that the table generator produces identical output.
 * <p>
 * See [FRAG-PHASES] byte assignment / data movement and [FRAG-VALIDATION].
 */
@ExtendWith(TimingExtension.class)
public class TestFragmentTableGeneratorByteAssign {

    private static final Path FRAGMENT_DIR = FragmentTestHelper.MOS6502_COMMON_DIR;
    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    // ========================================================
    // Individual known-good tests (sanity checks)
    // ========================================================

    @Test
    public void testRegAFromConst() {
        assertGenerates("vbuaa=vbuc1", "lda #{c1}");
    }

    @Test
    public void testRegXFromConst() {
        assertGenerates("vbuxx=vbuc1", "ldx #{c1}");
    }

    @Test
    public void testRegYFromConst() {
        assertGenerates("vbuyy=vbuc1", "ldy #{c1}");
    }

    @Test
    public void testRegAFromX() {
        assertGenerates("vbuaa=vbuxx", "txa");
    }

    @Test
    public void testRegAFromY() {
        assertGenerates("vbuaa=vbuyy", "tya");
    }

    @Test
    public void testRegXFromA() {
        assertGenerates("vbuxx=vbuaa", "tax");
    }

    @Test
    public void testRegYFromA() {
        assertGenerates("vbuyy=vbuaa", "tay");
    }

    @Test
    public void testRegXFromY() {
        // Graph solver prefers Y -> A -> X over Y -> X via temp (cheaper: 2 bytes vs 4 bytes)
        assertGenerates("vbuxx=vbuyy", "tya\ntax");
    }

    @Test
    public void testRegYFromX() {
        // Graph solver prefers X -> A -> Y over X -> Y via temp (cheaper: 2 bytes vs 4 bytes)
        assertGenerates("vbuyy=vbuxx", "txa\ntay");
    }

    @Test
    public void testRegAFromMem() {
        assertGenerates("vbuaa=vbum1", "lda {m1}");
    }

    @Test
    public void testRegAFromWideSignedDwordMemUsesAStarLowByte() {
        assertGenerates("vbuaa=vdsm1", "lda {m1}", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testRegAFromWideUnsignedDwordMemUsesAStarLowByte() {
        assertGenerates("vbuaa=vdum1", "lda {m1}", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testRegAFromWideWordConstUsesAStarLowByte() {
        assertGenerates("vbuaa=vwuc1", "lda #{c1}", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testRegAFromWideWordMemUsesAStarLowByte() {
        assertGenerates("vbuaa=vwum1", "lda {m1}", TargetCpu.MOS6502, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testRegAFromIdxConstX() {
        assertGenerates("vbuaa=pbuc1_derefidx_vbuxx", "lda {c1},x");
    }

    @Test
    public void testRegAFromDerefZp() {
        assertGenerates("vbuaa=_deref_pbuz1", "ldy #0\nlda ({z1}),y");
    }

    @Test
    public void testRegAFromDerefMem() {
        assertGenerates("vbuaa=_deref_pbum1", "ldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy #0\nlda ($fe),y");
    }

    @Test
    public void testRegAFromNestedDerefIdxKeepsYIndex() {
        AsmFragmentSignature.Assignment assignment = (AsmFragmentSignature.Assignment)
                AsmFragmentSignature.parse("vbuaa=pbuc1_derefidx_(pbuz1_derefidx_vbuyy)");
        FragmentGoal goal = FragmentGoal.byteAssignExpr(
                ResourceNode.A,
                null,
                assignment.getRValue(),
                ResourceSetFactory.from(TargetCpu.MOS6502.getCpu65xx()),
                TargetCpu.MOS6502.getCpu65xx());

        ByteArrayOutputStream traceBuffer = new ByteArrayOutputStream();
        PrintStream previousVerboseOut = FragmentAStarSolver.verboseOut;
        FragmentAStarSolver.resetThreadDiagnostics();
        FragmentSolution solution;
        try {
            FragmentAStarSolver.verboseOut = new PrintStream(traceBuffer, true, StandardCharsets.US_ASCII);
            solution = FragmentAStarSolver.solveGoal(goal);
        } finally {
            FragmentAStarSolver.verboseOut = previousVerboseOut;
        }
        assertNotNull(solution,
                "A* solver returned null for nested dereference Y-index regression\n"
                        + FragmentAStarSolver.lastStats() + "\n"
                        + traceBuffer.toString(StandardCharsets.US_ASCII));

        String generated = CpuTargetRegistry.of(TargetCpu.MOS6502)
                .lowerAll(solution.sequence(), ScratchLayout.fromSolution(solution.sequence(), 0xff))
                .toAsmBody();
        assertEquals("lda ({z1}),y\ntay\nlda {c1},y", generated);
    }

    @Test
    public void testMemFromDerefMemY() {
        assertGenerates("vbum2=pbum1_derefidx_vbuyy",
                "sty $fd\nldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy $fd\nlda ($fe),y\nsta {m2}");
    }

    @Test
    public void testRegXFromMem() {
        assertGenerates("vbuxx=vbum1", "ldx {m1}");
    }

    @Test
    public void testRegYFromMem() {
        assertGenerates("vbuyy=vbum1", "ldy {m1}");
    }

    @Test
    public void testMemFromRegA() {
        assertGenerates("vbum1=vbuaa", "sta {m1}");
    }

    @Test
    public void testMemFromRegX() {
        assertGenerates("vbum1=vbuxx", "stx {m1}");
    }

    @Test
    public void testMemFromRegY() {
        assertGenerates("vbum1=vbuyy", "sty {m1}");
    }

    @Test
    public void testMemFromXPlusOneUsesStoreThenInc() {
        assertGenerates("vbum1=vbuxx_plus_1", "stx {m1}\ninc {m1}", TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testMemFromYPlusOneUsesStoreThenInc() {
        assertGenerates("vbum1=vbuyy_plus_1", "sty {m1}\ninc {m1}", TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testIndexedLoadMinusOneKeepsLegacyImmediateAndCarryOrder() {
        assertGenerates("vbuaa=pbuz1_derefidx_vbuyy_minus_1", "sec\nlda ({z1}),y\nsbc #1", TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test
    public void testRegAFromA_noop() {
        assertGenerates("vbuaa=vbuaa", "");
    }

    // ========================================================
    // Parameterized equivalence test against .asm files
    // ========================================================

    /**
     * Provides all simple byte assignment signatures found in the fragment directory.
     */
    static Stream<String> simpleByteAssignSignatures() {
        return FragmentTestHelper.listSimpleByteAssignmentSignatures(FRAGMENT_DIR).stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("simpleByteAssignSignatures")
    public void testEquivalenceWithAsmFile(String signature) {
        String expectedBody = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, signature);
        assertNotNull(expectedBody, "Expected .asm file body for: " + signature);

        String generatedBody = FragmentTestHelper.generateFromTable(signature, CPU);
        if (generatedBody == null) {
            // Table generator doesn't handle this one yet — skip (not fail).
            // This test class targets the byte assignment / data movement workstream only.
            return;
        }

        assertEquals(expectedBody, generatedBody,
                "Table generator output differs from .asm file for: " + signature);
    }

    // ========================================================
    // Clobber consistency test
    // ========================================================

    @Test
    public void testClobberConsistency() {
        // Verify table-computed clobber matches ASM-parsed clobber for generated fragments
        List<String> signatures = FragmentTestHelper.listSimpleByteAssignmentSignatures(FRAGMENT_DIR);
        List<String> mismatches = new ArrayList<>();

        for (String sigStr : signatures) {
            AsmFragmentSignature sig = AsmFragmentSignature.parse(sigStr);
            AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(sig, CPU);
            if (template == null) continue;

            // Get clobber from ASM parsing
            AsmFragmentClobber asmClobber = template.getClobber();

            // Compute expected clobber from table
            String[] parts = sigStr.split("=", 2);
            AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(parts[0]);
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(parts[1]);
            if (dstLoc == null || srcLoc == null) continue;
            AsmFragmentClobber tableClobber = AsmFragmentTableGenerator.computeByteAssignClobber(dstLoc, srcLoc);

            if (!asmClobber.equals(tableClobber)) {
                mismatches.add(sigStr + ": ASM=" + asmClobber + " Table=" + tableClobber);
            }
        }

        if (!mismatches.isEmpty()) {
            fail("Clobber mismatches:\n" + String.join("\n", mismatches));
        }
    }

    // ========================================================
    // Coverage report
    // ========================================================

    @Test
    public void testCoverageReport() {
        List<String> signatures = FragmentTestHelper.listSimpleByteAssignmentSignatures(FRAGMENT_DIR);
        int total = signatures.size();
        int generated = 0;
        int skipped = 0;
        List<String> skippedList = new ArrayList<>();

        for (String sig : signatures) {
            String body = FragmentTestHelper.generateFromTable(sig, CPU);
            if (body != null) {
                generated++;
            } else {
                skipped++;
                skippedList.add(sig);
            }
        }

        System.out.println("=== Byte Assignment / Data Movement Coverage ===");
        System.out.println("Total .asm files: " + total);
        System.out.println("Generated by table: " + generated + " (" + (total > 0 ? (100 * generated / total) : 0) + "%)");
        System.out.println("Not yet covered: " + skipped);
        if (!skippedList.isEmpty()) {
            System.out.println("Skipped signatures:");
            for (String s : skippedList) {
                System.out.println("  " + s);
            }
        }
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

