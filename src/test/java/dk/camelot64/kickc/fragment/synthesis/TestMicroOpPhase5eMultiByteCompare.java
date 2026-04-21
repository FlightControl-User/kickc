package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502x;
import dk.camelot64.kickc.fragment.microop.CpuTargetWdc65c02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorCompareBranch.*;
import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage M2 — Phase 5e multi-byte comparison/conditional-jump micro-op wiring tests.
 * <p>
 * Verifies that {@link AsmFragmentTableGenerator#generateMultiByteCompareBodyViaOps} produces
 * byte-for-byte identical output to the legacy
 * {@link AsmFragmentTableGenerator#generateMultiByteCompareBody} for all three CPU targets
 * across all handled comparison patterns (EQ, NEQ, LT, GE — unsigned; EQ/NEQ signed).
 * <p>
 * In Stage M2 Phase 5e no CPU-specific peepholes are applied:
 * {@code mos6502x} and {@code wdc65c02} produce the same output as {@code mos6502}.
 * The micro-op scaffolding is wired here so future peepholes
 * (e.g. {@code wdc65c02} BRA for multi-byte GE-zero, BIT-optimised EQ/NEQ)
 * can be added without changing callers.
 * <p>
 * Pattern coverage:
 * <ul>
 *   <li><b>EQ</b>:  lo→hi; intermediate {@code lda/cmp/bne !+}, final {@code lda/cmp/beq {la1}; !:}</li>
 *   <li><b>NEQ</b>: hi→lo; every byte {@code lda/cmp/bne {la1}}</li>
 *   <li><b>LT</b>:  hi→lo; {@code lda/cmp/bcc {la1}; bne !+} per intermediate, {@code bcc {la1}; !:}</li>
 *   <li><b>GE</b>:  hi→lo; {@code lda/cmp/bcc !+; bne {la1}} per intermediate, {@code bcs {la1}; !:}</li>
 * </ul>
 * Word (2-byte), tword (3-byte), dword (4-byte); MEMORY/ZEROPAGE left, MEMORY/CONSTANT right.
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] Phase 5e and [FRAG-MICROOP-CPU-OPTIMS-P5E].
 */
class TestMicroOpPhase5eMultiByteCompare {

    private static final CpuTargetMos6502  M6502  = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x M6502X = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02 W65C02 = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // EQ — spot checks (exact body expectations)
    // =========================================================================

    @Test
    void word_eq_mem_mem() {
        assertAllCpus(EQ, MEMORY, "m1", MEMORY, "m2", 2,
                "lda {m1}\ncmp {m2}\nbne !+\nlda {m1}+1\ncmp {m2}+1\nbeq {la1}\n!:");
    }

    @Test
    void word_eq_mem_const() {
        assertAllCpus(EQ, MEMORY, "m1", CONSTANT, "c1", 2,
                "lda {m1}\ncmp #<{c1}\nbne !+\nlda {m1}+1\ncmp #>{c1}\nbeq {la1}\n!:");
    }

    @Test
    void tword_eq_mem_mem() {
        assertAllCpus(EQ, MEMORY, "m1", MEMORY, "m2", 3,
                "lda {m1}\ncmp {m2}\nbne !+\nlda {m1}+1\ncmp {m2}+1\nbne !+\nlda {m1}+2\ncmp {m2}+2\nbeq {la1}\n!:");
    }

    @Test
    void word_eq_zp_zp() {
        assertAllCpus(EQ, ZEROPAGE, "z1", ZEROPAGE, "z2", 2,
                "lda {z1}\ncmp {z2}\nbne !+\nlda {z1}+1\ncmp {z2}+1\nbeq {la1}\n!:");
    }

    // =========================================================================
    // NEQ — spot checks
    // =========================================================================

    @Test
    void word_neq_mem_mem() {
        assertAllCpus(NEQ, MEMORY, "m1", MEMORY, "m2", 2,
                "lda {m1}+1\ncmp {m2}+1\nbne {la1}\nlda {m1}\ncmp {m2}\nbne {la1}");
    }

    @Test
    void word_neq_mem_const() {
        assertAllCpus(NEQ, MEMORY, "m1", CONSTANT, "c1", 2,
                "lda {m1}+1\ncmp #>{c1}\nbne {la1}\nlda {m1}\ncmp #<{c1}\nbne {la1}");
    }

    // =========================================================================
    // LT (unsigned) — spot checks
    // =========================================================================

    @Test
    void word_lt_mem_mem() {
        assertAllCpus(LT, MEMORY, "m1", MEMORY, "m2", 2,
                "lda {m1}+1\ncmp {m2}+1\nbcc {la1}\nbne !+\nlda {m1}\ncmp {m2}\nbcc {la1}\n!:");
    }

    @Test
    void word_lt_mem_const() {
        assertAllCpus(LT, MEMORY, "m1", CONSTANT, "c1", 2,
                "lda {m1}+1\ncmp #>{c1}\nbcc {la1}\nbne !+\nlda {m1}\ncmp #<{c1}\nbcc {la1}\n!:");
    }

    @Test
    void tword_lt_mem_mem() {
        assertAllCpus(LT, MEMORY, "m1", MEMORY, "m2", 3,
                "lda {m1}+2\ncmp {m2}+2\nbcc {la1}\nbne !+\nlda {m1}+1\ncmp {m2}+1\nbcc {la1}\nbne !+\nlda {m1}\ncmp {m2}\nbcc {la1}\n!:");
    }

    // =========================================================================
    // GE (unsigned) — spot checks
    // =========================================================================

    @Test
    void word_ge_mem_mem() {
        assertAllCpus(GE, MEMORY, "m1", MEMORY, "m2", 2,
                "lda {m1}+1\ncmp {m2}+1\nbcc !+\nbne {la1}\nlda {m1}\ncmp {m2}\nbcs {la1}\n!:");
    }

    @Test
    void word_ge_zp_zp() {
        assertAllCpus(GE, ZEROPAGE, "z1", ZEROPAGE, "z2", 2,
                "lda {z1}+1\ncmp {z2}+1\nbcc !+\nbne {la1}\nlda {z1}\ncmp {z2}\nbcs {la1}\n!:");
    }

    @Test
    void dword_ge_mem_mem() {
        assertAllCpus(GE, MEMORY, "m1", MEMORY, "m2", 4,
                "lda {m1}+3\ncmp {m2}+3\nbcc !+\nbne {la1}\n" +
                "lda {m1}+2\ncmp {m2}+2\nbcc !+\nbne {la1}\n" +
                "lda {m1}+1\ncmp {m2}+1\nbcc !+\nbne {la1}\n" +
                "lda {m1}\ncmp {m2}\nbcs {la1}\n!:");
    }

    // =========================================================================
    // Parameterized: micro-op path vs legacy path, all three CPUs
    // =========================================================================

    static Stream<Arguments> multiByteComparePatterns() {
        return Stream.of(
                // EQ — word/tword, mem×mem, mem×const, zp×zp
                p(EQ, MEMORY,   "m1", MEMORY,   "m2", 2),
                p(EQ, MEMORY,   "m1", MEMORY,   "m2", 3),
                p(EQ, MEMORY,   "m1", MEMORY,   "m2", 4),
                p(EQ, MEMORY,   "m1", CONSTANT, "c1", 2),
                p(EQ, MEMORY,   "m1", CONSTANT, "c1", 4),
                p(EQ, ZEROPAGE, "z1", ZEROPAGE, "z2", 2),
                // NEQ
                p(NEQ, MEMORY,   "m1", MEMORY,   "m2", 2),
                p(NEQ, MEMORY,   "m1", MEMORY,   "m2", 3),
                p(NEQ, MEMORY,   "m1", CONSTANT, "c1", 2),
                p(NEQ, ZEROPAGE, "z1", ZEROPAGE, "z2", 2),
                // LT — unsigned
                p(LT, MEMORY,   "m1", MEMORY,   "m2", 2),
                p(LT, MEMORY,   "m1", MEMORY,   "m2", 3),
                p(LT, MEMORY,   "m1", MEMORY,   "m2", 4),
                p(LT, MEMORY,   "m1", CONSTANT, "c1", 2),
                p(LT, ZEROPAGE, "z1", ZEROPAGE, "z2", 2),
                // GE — unsigned
                p(GE, MEMORY,   "m1", MEMORY,   "m2", 2),
                p(GE, MEMORY,   "m1", MEMORY,   "m2", 3),
                p(GE, MEMORY,   "m1", MEMORY,   "m2", 4),
                p(GE, MEMORY,   "m1", CONSTANT, "c1", 2),
                p(GE, ZEROPAGE, "z1", ZEROPAGE, "z2", 2)
        );
    }

    @ParameterizedTest(name = "{0} left={1}:{2} right={3}:{4} w={5}")
    @MethodSource("multiByteComparePatterns")
    void microop_matches_legacy_mos6502(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        String legacy  = AsmFragmentTableGenerator.generateMultiByteCompareBody(
                cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width);
        String microOp = gen(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502);

        assertNotNull(legacy,  "legacy body must not be null");
        assertNotNull(microOp, "micro-op body must not be null");
        assertEquals(legacy, microOp, "micro-op path must match legacy for mos6502");
    }

    @ParameterizedTest(name = "{0} left={1}:{2} right={3}:{4} w={5}")
    @MethodSource("multiByteComparePatterns")
    void all_cpus_produce_identical_output(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        String mos  = gen(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502);
        String mosx = gen(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502X);
        String wdc  = gen(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width, W65C02);

        assertEquals(mos, mosx, "mos6502x has no Phase 5e peepholes — must match mos6502");
        assertEquals(mos, wdc,  "wdc65c02 has no Phase 5e peepholes yet — must match mos6502");
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static String gen(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, CpuTarget cpu) {
        return AsmFragmentTableGenerator.generateMultiByteCompareBodyViaOps(
                cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width, cpu);
    }

    private static void assertAllCpus(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, String expectedBody) {

        assertEquals(expectedBody, gen(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502),  "mos6502");
        assertEquals(expectedBody, gen(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502X), "mos6502x");
        assertEquals(expectedBody, gen(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width, W65C02), "wdc65c02");
    }

    private static Arguments p(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {
        return Arguments.of(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width);
    }
}

