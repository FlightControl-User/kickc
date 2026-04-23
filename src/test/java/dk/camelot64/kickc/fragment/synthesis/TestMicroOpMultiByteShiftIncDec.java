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

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage M2 — Phase 5c (multi-byte shifts) and Phase 5d (multi-byte inc/dec) micro-op wiring tests.
 * <p>
 * Both phases are pure scaffolding: the micro-op macro-ops ({@code ShlWide}/{@code ShrWide},
 * {@code IncWide}/{@code DecWide}) produce byte-for-byte identical output to the legacy
 * string-template generators across all three CPU targets. No CPU-specific peepholes apply
 * (the P5C/P5D optimization tables are empty for mos6502x and wdc65c02).
 * <p>
 * The micro-op macro-ops are wired here to enable future native wide-op lowerings
 * (e.g. 65CE02's {@code ASW}/{@code INW}/{@code DEW}) without changing callers.
 * <p>
 * <b>Phase 5c — Shifts:</b>
 * <ul>
 *   <li>LEFT (unsigned): {@code asl lo; rol lo+1; …; rol hi} (lo→hi)</li>
 *   <li>RIGHT unsigned:  {@code lsr hi; ror hi-1; …; ror lo} (hi→lo)</li>
 *   <li>RIGHT signed:    {@code lda hi; cmp #$80; ror hi; ror hi-1; …; ror lo}</li>
 * </ul>
 * <p>
 * <b>Phase 5d — Inc/Dec:</b>
 * <ul>
 *   <li>INCREMENT: {@code inc lo; bne !e+; inc mid; …; inc hi; !e:}</li>
 *   <li>DECREMENT: check-phase lo→hi, then dec-phase hi→lo with per-byte labels.</li>
 * </ul>
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] Phases 5c/5d and
 * [FRAG-MICROOP-CPU-OPTIMS-P5C] / [FRAG-MICROOP-CPU-OPTIMS-P5D].
 */
class TestMicroOpMultiByteShiftIncDec {

    private static final CpuTargetMos6502  M6502  = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x M6502X = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02 W65C02 = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // Phase 5c: Shifts — spot checks (exact body expectations)
    // =========================================================================

    @Test void shl_word_mem()   { assertAllCpus_shl(MEMORY,   "m1", 2, false, "asl {m1}\nrol {m1}+1"); }
    @Test void shl_tword_mem()  { assertAllCpus_shl(MEMORY,   "m1", 3, false, "asl {m1}\nrol {m1}+1\nrol {m1}+2"); }
    @Test void shl_dword_mem()  { assertAllCpus_shl(MEMORY,   "m1", 4, false, "asl {m1}\nrol {m1}+1\nrol {m1}+2\nrol {m1}+3"); }
    @Test void shl_word_zp()    { assertAllCpus_shl(ZEROPAGE, "z1", 2, false, "asl {z1}\nrol {z1}+1"); }
    @Test void shl_word_signed(){ assertAllCpus_shl(MEMORY,   "m1", 2, true,  "asl {m1}\nrol {m1}+1"); } // signed left == unsigned

    @Test void shr_word_mem_unsigned()  { assertAllCpus_shr(MEMORY,   "m1", 2, false, "lsr {m1}+1\nror {m1}"); }
    @Test void shr_tword_mem_unsigned() { assertAllCpus_shr(MEMORY,   "m1", 3, false, "lsr {m1}+2\nror {m1}+1\nror {m1}"); }
    @Test void shr_dword_mem_unsigned() { assertAllCpus_shr(MEMORY,   "m1", 4, false, "lsr {m1}+3\nror {m1}+2\nror {m1}+1\nror {m1}"); }
    @Test void shr_word_zp_unsigned()   { assertAllCpus_shr(ZEROPAGE, "z1", 2, false, "lsr {z1}+1\nror {z1}"); }

    @Test void shr_word_mem_signed()  { assertAllCpus_shr(MEMORY, "m1", 2, true, "lda {m1}+1\ncmp #$80\nror {m1}+1\nror {m1}"); }
    @Test void shr_tword_mem_signed() { assertAllCpus_shr(MEMORY, "m1", 3, true, "lda {m1}+2\ncmp #$80\nror {m1}+2\nror {m1}+1\nror {m1}"); }

    // =========================================================================
    // Phase 5d: Inc/Dec — spot checks (exact body expectations)
    // =========================================================================

    @Test void inc_word_mem()  { assertAllCpus_inc(MEMORY,   "m1", 2, "inc {m1}\nbne !e+\ninc {m1}+1\n!e:"); }
    @Test void inc_tword_mem() { assertAllCpus_inc(MEMORY,   "m1", 3, "inc {m1}\nbne !e+\ninc {m1}+1\nbne !e+\ninc {m1}+2\n!e:"); }
    @Test void inc_dword_mem() { assertAllCpus_inc(MEMORY,   "m1", 4, "inc {m1}\nbne !e+\ninc {m1}+1\nbne !e+\ninc {m1}+2\nbne !e+\ninc {m1}+3\n!e:"); }
    @Test void inc_word_zp()   { assertAllCpus_inc(ZEROPAGE, "z1", 2, "inc {z1}\nbne !e+\ninc {z1}+1\n!e:"); }

    @Test void dec_word_mem()  { assertAllCpus_dec(MEMORY, "m1", 2, "lda {m1}\nbne !a+\ndec {m1}+1\n!a:\ndec {m1}"); }
    @Test void dec_tword_mem() { assertAllCpus_dec(MEMORY, "m1", 3,
            "lda {m1}\nbne !a+\nlda {m1}+1\nbne !b+\ndec {m1}+2\n!b:\ndec {m1}+1\n!a:\ndec {m1}"); }
    @Test void dec_word_zp()   { assertAllCpus_dec(ZEROPAGE, "z1", 2, "lda {z1}\nbne !a+\ndec {z1}+1\n!a:\ndec {z1}"); }

    // =========================================================================
    // Parameterized: micro-op parity with legacy path for mos6502
    // =========================================================================

    static Stream<Arguments> shiftPatterns() {
        return Stream.of(
                // Left shifts
                as(MEMORY,   "m1", 2, true,  false),
                as(MEMORY,   "m1", 3, true,  false),
                as(MEMORY,   "m1", 4, true,  false),
                as(ZEROPAGE, "z1", 2, true,  false),
                // Right shifts — unsigned
                as(MEMORY,   "m1", 2, false, false),
                as(MEMORY,   "m1", 3, false, false),
                as(MEMORY,   "m1", 4, false, false),
                as(ZEROPAGE, "z1", 2, false, false),
                // Right shifts — signed
                as(MEMORY,   "m1", 2, false, true),
                as(MEMORY,   "m1", 3, false, true),
                as(MEMORY,   "m1", 4, false, true)
        );
    }

    @ParameterizedTest(name = "isLeft={2} signed={3} loc={0}:{1} w={2}")
    @MethodSource("shiftPatterns")
    void shift_microop_matches_legacy(
            AsmFragmentGeneratorLocation loc, String binding,
            int width, boolean isLeft, boolean isSigned) {

        AsmFragmentGeneratorMultiByteShift strategy =
                AsmFragmentGeneratorMultiByteShift.fromShiftParams(isLeft, isSigned);
        String legacy  = strategy.generateShiftSequence(binding, width);
        String mos     = genShift(loc, binding, width, isLeft, isSigned, M6502);
        String mosx    = genShift(loc, binding, width, isLeft, isSigned, M6502X);
        String wdc     = genShift(loc, binding, width, isLeft, isSigned, W65C02);

        assertEquals(legacy, mos,  "mos6502 must match legacy");
        assertEquals(legacy, mosx, "mos6502x must match legacy");
        assertEquals(legacy, wdc,  "wdc65c02 must match legacy");
    }

    static Stream<Arguments> incDecPatterns() {
        return Stream.of(
                ai(MEMORY,   "m1", 2, true),
                ai(MEMORY,   "m1", 3, true),
                ai(MEMORY,   "m1", 4, true),
                ai(ZEROPAGE, "z1", 2, true),
                ai(MEMORY,   "m1", 2, false),
                ai(MEMORY,   "m1", 3, false),
                ai(MEMORY,   "m1", 4, false),
                ai(ZEROPAGE, "z1", 2, false)
        );
    }

    @ParameterizedTest(name = "isInc={2} loc={0}:{1} w={3}")
    @MethodSource("incDecPatterns")
    void incdec_microop_matches_legacy(
            AsmFragmentGeneratorLocation loc, String binding,
            boolean isInc, int width) {

        AsmFragmentGeneratorMultiByteIncDec strategy =
                AsmFragmentGeneratorMultiByteIncDec.fromIsIncrement(isInc);
        String legacy  = strategy.generateSequence(binding, width);
        String mos     = genIncDec(loc, binding, width, isInc, M6502);
        String mosx    = genIncDec(loc, binding, width, isInc, M6502X);
        String wdc     = genIncDec(loc, binding, width, isInc, W65C02);

        assertEquals(legacy, mos,  "mos6502 must match legacy");
        assertEquals(legacy, mosx, "mos6502x must match legacy");
        assertEquals(legacy, wdc,  "wdc65c02 must match legacy");
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static String genShift(
            AsmFragmentGeneratorLocation loc, String binding, int width,
            boolean isLeft, boolean isSigned, CpuTarget cpu) {
        dk.camelot64.kickc.fragment.microop.MicroOp op = isLeft
                ? new dk.camelot64.kickc.fragment.microop.MicroOp.ShlWide(binding, width)
                : new dk.camelot64.kickc.fragment.microop.MicroOp.ShrWide(binding, width, isSigned);
        return cpu.lower(op).toAsmBody();
    }

    private static String genIncDec(
            AsmFragmentGeneratorLocation loc, String binding, int width,
            boolean isInc, CpuTarget cpu) {
        dk.camelot64.kickc.fragment.microop.MicroOp op = isInc
                ? new dk.camelot64.kickc.fragment.microop.MicroOp.IncWide(binding, width)
                : new dk.camelot64.kickc.fragment.microop.MicroOp.DecWide(binding, width);
        return cpu.lower(op).toAsmBody();
    }

    private static void assertAllCpus_shl(
            AsmFragmentGeneratorLocation loc, String binding, int width, boolean isSigned,
            String expected) {
        assertEquals(expected, genShift(loc, binding, width, true,  isSigned, M6502),  "mos6502");
        assertEquals(expected, genShift(loc, binding, width, true,  isSigned, M6502X), "mos6502x");
        assertEquals(expected, genShift(loc, binding, width, true,  isSigned, W65C02), "wdc65c02");
    }

    private static void assertAllCpus_shr(
            AsmFragmentGeneratorLocation loc, String binding, int width, boolean isSigned,
            String expected) {
        assertEquals(expected, genShift(loc, binding, width, false, isSigned, M6502),  "mos6502");
        assertEquals(expected, genShift(loc, binding, width, false, isSigned, M6502X), "mos6502x");
        assertEquals(expected, genShift(loc, binding, width, false, isSigned, W65C02), "wdc65c02");
    }

    private static void assertAllCpus_inc(
            AsmFragmentGeneratorLocation loc, String binding, int width, String expected) {
        assertEquals(expected, genIncDec(loc, binding, width, true,  M6502),  "mos6502");
        assertEquals(expected, genIncDec(loc, binding, width, true,  M6502X), "mos6502x");
        assertEquals(expected, genIncDec(loc, binding, width, true,  W65C02), "wdc65c02");
    }

    private static void assertAllCpus_dec(
            AsmFragmentGeneratorLocation loc, String binding, int width, String expected) {
        assertEquals(expected, genIncDec(loc, binding, width, false, M6502),  "mos6502");
        assertEquals(expected, genIncDec(loc, binding, width, false, M6502X), "mos6502x");
        assertEquals(expected, genIncDec(loc, binding, width, false, W65C02), "wdc65c02");
    }

    private static Arguments as(
            AsmFragmentGeneratorLocation loc, String binding, int width,
            boolean isLeft, boolean isSigned) {
        return Arguments.of(loc, binding, width, isLeft, isSigned);
    }

    private static Arguments ai(
            AsmFragmentGeneratorLocation loc, String binding, int width, boolean isInc) {
        return Arguments.of(loc, binding, isInc, width);
    }
}

