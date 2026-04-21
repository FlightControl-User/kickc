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

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorAluOp.*;
import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage M2 — Phase 5b multi-byte ALU micro-op wiring tests.
 * <p>
 * Verifies that {@link AsmFragmentTableGenerator#generateMultiByteAluBodyViaOps} produces
 * byte-for-byte identical output to the legacy {@link AsmFragmentTableGenerator#generateMultiByteAluBody}
 * for {@code mos6502} across every multi-byte ALU pattern.
 * <p>
 * In Stage M2 Phase 5b, no CPU-specific peepholes are applied:
 * {@code mos6502x} and {@code wdc65c02} produce the same output as {@code mos6502}.
 * The micro-op IR scaffolding is wired here so future peepholes
 * (e.g. {@code mos6502x ISC/DCP} composite ops) can be added without changing callers.
 * <p>
 * Key scenarios:
 * <ul>
 *   <li>PLUS / MINUS (carry-chain: {@code clc;adc} / {@code sec;sbc}).</li>
 *   <li>BAND / BOR / BXOR (bitwise: no carry setup).</li>
 *   <li>Word (2-byte), tword (3-byte), dword (4-byte) widths.</li>
 *   <li>MEMORY × MEMORY, MEMORY × ZEROPAGE, MEMORY × CONSTANT operand combinations.</li>
 * </ul>
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] Phase 5b and [FRAG-MICROOP-CPU-OPTIMS-P5B].
 */
class TestMicroOpPhase5bMultiByteAlu {

    private static final CpuTargetMos6502  M6502  = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x M6502X = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02 W65C02 = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // PLUS (clc; adc carry-chain) — spot checks
    // =========================================================================

    @Test
    void word_plus_mem_mem() {
        assertAllCpus(PLUS, MEMORY, "m1", MEMORY, "m2", MEMORY, "m3", 2,
                "lda {m2}\nclc\nadc {m3}\nsta {m1}\nlda {m2}+1\nadc {m3}+1\nsta {m1}+1");
    }

    @Test
    void word_plus_mem_const() {
        assertAllCpus(PLUS, MEMORY, "m1", MEMORY, "m2", CONSTANT, "c1", 2,
                "lda {m2}\nclc\nadc #<{c1}\nsta {m1}\nlda {m2}+1\nadc #>{c1}\nsta {m1}+1");
    }

    @Test
    void word_plus_zp_zp() {
        assertAllCpus(PLUS, ZEROPAGE, "z1", ZEROPAGE, "z2", ZEROPAGE, "z3", 2,
                "lda {z2}\nclc\nadc {z3}\nsta {z1}\nlda {z2}+1\nadc {z3}+1\nsta {z1}+1");
    }

    @Test
    void dword_plus_mem_mem() {
        assertAllCpus(PLUS, MEMORY, "m1", MEMORY, "m2", MEMORY, "m3", 4,
                "lda {m2}\nclc\nadc {m3}\nsta {m1}\n" +
                "lda {m2}+1\nadc {m3}+1\nsta {m1}+1\n" +
                "lda {m2}+2\nadc {m3}+2\nsta {m1}+2\n" +
                "lda {m2}+3\nadc {m3}+3\nsta {m1}+3");
    }

    @Test
    void dword_plus_mem_const() {
        assertAllCpus(PLUS, MEMORY, "m1", MEMORY, "m2", CONSTANT, "c1", 4,
                "lda {m2}\nclc\nadc #<{c1}\nsta {m1}\n" +
                "lda {m2}+1\nadc #>{c1}\nsta {m1}+1\n" +
                "lda {m2}+2\nadc #<{c1}>>$10\nsta {m1}+2\n" +
                "lda {m2}+3\nadc #>{c1}>>$10\nsta {m1}+3");
    }

    // =========================================================================
    // MINUS (sec; sbc carry-chain) — spot checks
    // =========================================================================

    @Test
    void word_minus_mem_mem() {
        assertAllCpus(MINUS, MEMORY, "m1", MEMORY, "m2", MEMORY, "m3", 2,
                "lda {m2}\nsec\nsbc {m3}\nsta {m1}\nlda {m2}+1\nsbc {m3}+1\nsta {m1}+1");
    }

    @Test
    void word_minus_mem_const() {
        assertAllCpus(MINUS, MEMORY, "m1", MEMORY, "m2", CONSTANT, "c1", 2,
                "lda {m2}\nsec\nsbc #<{c1}\nsta {m1}\nlda {m2}+1\nsbc #>{c1}\nsta {m1}+1");
    }

    @Test
    void tword_minus_mem_mem() {
        assertAllCpus(MINUS, MEMORY, "m1", MEMORY, "m2", MEMORY, "m3", 3,
                "lda {m2}\nsec\nsbc {m3}\nsta {m1}\n" +
                "lda {m2}+1\nsbc {m3}+1\nsta {m1}+1\n" +
                "lda {m2}+2\nsbc {m3}+2\nsta {m1}+2");
    }

    // =========================================================================
    // BAND / BOR / BXOR (no carry setup — bitwise, byte-independent)
    // =========================================================================

    @Test
    void word_band_mem_mem() {
        assertAllCpus(BAND, MEMORY, "m1", MEMORY, "m2", MEMORY, "m3", 2,
                "lda {m2}\nand {m3}\nsta {m1}\nlda {m2}+1\nand {m3}+1\nsta {m1}+1");
    }

    @Test
    void word_bor_mem_const() {
        assertAllCpus(BOR, MEMORY, "m1", MEMORY, "m2", CONSTANT, "c1", 2,
                "lda {m2}\nora #<{c1}\nsta {m1}\nlda {m2}+1\nora #>{c1}\nsta {m1}+1");
    }

    @Test
    void word_bxor_zp_zp() {
        assertAllCpus(BXOR, ZEROPAGE, "z1", ZEROPAGE, "z2", ZEROPAGE, "z3", 2,
                "lda {z2}\neor {z3}\nsta {z1}\nlda {z2}+1\neor {z3}+1\nsta {z1}+1");
    }

    @Test
    void dword_band_mem_const() {
        assertAllCpus(BAND, MEMORY, "m1", MEMORY, "m2", CONSTANT, "c1", 4,
                "lda {m2}\nand #<{c1}\nsta {m1}\n" +
                "lda {m2}+1\nand #>{c1}\nsta {m1}+1\n" +
                "lda {m2}+2\nand #<{c1}>>$10\nsta {m1}+2\n" +
                "lda {m2}+3\nand #>{c1}>>$10\nsta {m1}+3");
    }

    // =========================================================================
    // Micro-op parity with legacy path for mos6502
    // =========================================================================

    static Stream<Arguments> multiByteAluPatterns() {
        return Stream.of(
                // PLUS — word
                a(PLUS, MEMORY,   "m1", MEMORY,   "m2", MEMORY,   "m3", 2),
                a(PLUS, MEMORY,   "m1", MEMORY,   "m2", ZEROPAGE,  "z3", 2),
                a(PLUS, MEMORY,   "m1", MEMORY,   "m2", CONSTANT,  "c1", 2),
                a(PLUS, ZEROPAGE, "z1", ZEROPAGE, "z2", ZEROPAGE,  "z3", 2),
                a(PLUS, ZEROPAGE, "z1", ZEROPAGE, "z2", CONSTANT,  "c1", 2),
                // PLUS — dword
                a(PLUS, MEMORY,   "m1", MEMORY,   "m2", MEMORY,   "m3", 4),
                a(PLUS, MEMORY,   "m1", MEMORY,   "m2", CONSTANT,  "c1", 4),
                // MINUS — word
                a(MINUS, MEMORY,  "m1", MEMORY,   "m2", MEMORY,   "m3", 2),
                a(MINUS, MEMORY,  "m1", MEMORY,   "m2", CONSTANT,  "c1", 2),
                a(MINUS, ZEROPAGE,"z1", ZEROPAGE, "z2", ZEROPAGE,  "z3", 2),
                // MINUS — tword / dword
                a(MINUS, MEMORY,  "m1", MEMORY,   "m2", MEMORY,   "m3", 3),
                a(MINUS, MEMORY,  "m1", MEMORY,   "m2", MEMORY,   "m3", 4),
                // BAND — word / dword
                a(BAND, MEMORY,   "m1", MEMORY,   "m2", MEMORY,   "m3", 2),
                a(BAND, MEMORY,   "m1", MEMORY,   "m2", CONSTANT,  "c1", 2),
                a(BAND, MEMORY,   "m1", MEMORY,   "m2", CONSTANT,  "c1", 4),
                // BOR — word
                a(BOR,  MEMORY,   "m1", MEMORY,   "m2", MEMORY,   "m3", 2),
                a(BOR,  MEMORY,   "m1", MEMORY,   "m2", CONSTANT,  "c1", 2),
                // BXOR — word / tword
                a(BXOR, MEMORY,   "m1", MEMORY,   "m2", MEMORY,   "m3", 2),
                a(BXOR, ZEROPAGE, "z1", ZEROPAGE, "z2", ZEROPAGE,  "z3", 2),
                a(BXOR, MEMORY,   "m1", MEMORY,   "m2", MEMORY,   "m3", 3)
        );
    }

    @ParameterizedTest(name = "{0} dst={1}:{2} left={3}:{4} right={5}:{6} w={7}")
    @MethodSource("multiByteAluPatterns")
    void microop_matches_legacy_mos6502(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc,   String dstBinding,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        String legacy  = AsmFragmentTableGenerator.generateMultiByteAluBody(
                aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width);
        String microOp = gen(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502);

        assertNotNull(legacy,  "legacy body must not be null");
        assertNotNull(microOp, "micro-op body must not be null");
        assertEquals(legacy, microOp, "micro-op path must match legacy for mos6502");
    }

    @ParameterizedTest(name = "{0} dst={1}:{2} left={3}:{4} right={5}:{6} w={7}")
    @MethodSource("multiByteAluPatterns")
    void mos6502x_matches_mos6502(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc,   String dstBinding,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        String mos  = gen(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502);
        String mosx = gen(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502X);
        assertEquals(mos, mosx, "mos6502x has no Phase 5b peepholes — must match mos6502");
    }

    @ParameterizedTest(name = "{0} dst={1}:{2} left={3}:{4} right={5}:{6} w={7}")
    @MethodSource("multiByteAluPatterns")
    void wdc65c02_matches_mos6502(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc,   String dstBinding,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        String mos = gen(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502);
        String wdc = gen(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, W65C02);
        assertEquals(mos, wdc, "wdc65c02 has no Phase 5b ALU peepholes — must match mos6502");
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static String gen(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc,   String dstBinding,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, CpuTarget cpu) {
        return AsmFragmentTableGenerator.generateMultiByteAluBodyViaOps(
                aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, cpu);
    }

    private static void assertAllCpus(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc,   String dstBinding,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, String expectedBody) {

        assertEquals(expectedBody, gen(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502),  "mos6502");
        assertEquals(expectedBody, gen(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, M6502X), "mos6502x");
        assertEquals(expectedBody, gen(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width, W65C02), "wdc65c02");
    }

    private static Arguments a(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc,   String dstBinding,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {
        return Arguments.of(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width);
    }
}

