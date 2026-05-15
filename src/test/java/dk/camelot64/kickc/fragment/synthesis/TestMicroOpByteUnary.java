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
 * Stage M2 — Phase 4 byte-unary (inc/dec) micro-op wiring tests.
 * <p>
 * Verifies that {@link AsmFragmentByteAssignmentGenerator#generateByteIncDecBodyViaOps} produces:
 * <ul>
 *   <li>The {@code wdc65c02}-specific {@code INC A} / {@code DEC A} substitution for
 *       self-increment / self-decrement on the accumulator:
 *       <ul>
 *         <li>{@code mos6502}: {@code clc\nadc #1} / {@code sec\nsbc #1} (4 bytes)</li>
 *         <li>{@code wdc65c02}: {@code inc} / {@code dec} (1 byte)</li>
 *       </ul>
 *   </li>
 *   <li>Byte-for-byte identical output to the legacy generator for all other patterns
 *       ({@code inx}/{@code iny}/{@code dex}/{@code dey}, memory/zp, cross-location)
 *       across all three CPU targets.</li>
 *   <li>{@code mos6502x} is identical to {@code mos6502} (no Phase 4 peepholes).</li>
 * </ul>
 * <p>
 * The biggest single-byte saving in the entire micro-op rollout is the {@code INC A}/
 * {@code DEC A} substitution: every {@code vbuaa=_inc_vbuaa} fragment shrinks from
 * 4 bytes ({@code clc; adc #1}) to 1 byte ({@code inc}) on {@code wdc65c02}.
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] Phase 4 and [FRAG-MICROOP-CPU-OPTIMS-P4].
 */
class TestMicroOpByteUnary {

    private static final CpuTargetMos6502  M6502  = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x M6502X = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02 W65C02 = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // wdc65c02 INC A / DEC A substitution — the key Phase 4 optimization
    // =========================================================================

    @Test
    void wdc65c02_inc_a_emits_single_inc_not_clc_adc() {
        // vbuaa = _inc_vbuaa  (self-increment in accumulator)
        // mos6502:  "clc\nadc #1"  (4 bytes, 4 cycles)
        // wdc65c02: "inc"          (1 byte,  2 cycles)
        String mos = inc(REG_A, "m0_unused", REG_A, "m0_unused", M6502);
        String wdc = inc(REG_A, "m0_unused", REG_A, "m0_unused", W65C02);

        assertEquals("clc\nadc #1", mos, "mos6502 REG_A self-inc must use clc/adc");
        assertEquals("inc",         wdc, "wdc65c02 REG_A self-inc must use INC A");
    }

    @Test
    void wdc65c02_dec_a_emits_single_dec_not_sec_sbc() {
        // vbuaa = _dec_vbuaa  (self-decrement in accumulator)
        // mos6502:  "sec\nsbc #1"  (4 bytes, 4 cycles)
        // wdc65c02: "dec"          (1 byte,  2 cycles)
        String mos = dec(REG_A, "m0_unused", REG_A, "m0_unused", M6502);
        String wdc = dec(REG_A, "m0_unused", REG_A, "m0_unused", W65C02);

        assertEquals("sec\nsbc #1", mos, "mos6502 REG_A self-dec must use sec/sbc");
        assertEquals("dec",         wdc, "wdc65c02 REG_A self-dec must use DEC A");
    }

    @Test
    void mos6502x_inc_a_matches_mos6502() {
        String mos  = inc(REG_A, "m0_unused", REG_A, "m0_unused", M6502);
        String mosx = inc(REG_A, "m0_unused", REG_A, "m0_unused", M6502X);
        assertEquals(mos, mosx, "mos6502x has no Phase 4 INC A peephole — must match mos6502");
    }

    @Test
    void mos6502x_dec_a_matches_mos6502() {
        String mos  = dec(REG_A, "m0_unused", REG_A, "m0_unused", M6502);
        String mosx = dec(REG_A, "m0_unused", REG_A, "m0_unused", M6502X);
        assertEquals(mos, mosx, "mos6502x has no Phase 4 DEC A peephole — must match mos6502");
    }

    // =========================================================================
    // Register-indexed self-inc/dec: INX/INY/DEX/DEY — same on all CPUs
    // =========================================================================

    @Test void inc_x_all_cpus() { assertAllCpus_inc(REG_X, "m0", REG_X, "m0", "inx"); }
    @Test void dec_x_all_cpus() { assertAllCpus_dec(REG_X, "m0", REG_X, "m0", "dex"); }
    @Test void inc_y_all_cpus() { assertAllCpus_inc(REG_Y, "m0", REG_Y, "m0", "iny"); }
    @Test void dec_y_all_cpus() { assertAllCpus_dec(REG_Y, "m0", REG_Y, "m0", "dey"); }

    // =========================================================================
    // Memory/ZP self-inc/dec: INC {m} / DEC {m} — same on all CPUs
    // =========================================================================

    @Test void inc_mem_all_cpus() { assertAllCpus_inc(MEMORY,   "m1", MEMORY,   "m1", "inc {m1}"); }
    @Test void dec_mem_all_cpus() { assertAllCpus_dec(MEMORY,   "m1", MEMORY,   "m1", "dec {m1}"); }
    @Test void inc_zp_all_cpus()  { assertAllCpus_inc(ZEROPAGE, "z1", ZEROPAGE, "z1", "inc {z1}"); }
    @Test void dec_zp_all_cpus()  { assertAllCpus_dec(ZEROPAGE, "z1", ZEROPAGE, "z1", "dec {z1}"); }

    // =========================================================================
    // Cross-location: store operand to dst, then inc/dec in place — same on all CPUs
    // =========================================================================

    @Test void inc_cross_x_to_mem() { assertAllCpus_inc(MEMORY, "m1", REG_X, "m1", "stx {m1}\ninc {m1}"); }
    @Test void inc_cross_y_to_mem() { assertAllCpus_inc(MEMORY, "m1", REG_Y, "m1", "sty {m1}\ninc {m1}"); }
    @Test void inc_cross_a_to_mem() { assertAllCpus_inc(MEMORY, "m1", REG_A, "m1", "sta {m1}\ninc {m1}"); }
    @Test void dec_cross_x_to_mem() { assertAllCpus_dec(MEMORY, "m1", REG_X, "m1", "stx {m1}\ndec {m1}"); }
    @Test void dec_cross_a_to_zp()  { assertAllCpus_dec(ZEROPAGE, "z1", REG_A, "z1", "sta {z1}\ndec {z1}"); }

    // =========================================================================
    // Parameterized: mos6502 output; mos6502x == mos6502; wdc65c02 differs only on REG_A self
    // =========================================================================

    static Stream<Arguments> byteIncDecPatterns() {
        return Stream.of(
                // REG_A self — the only wdc65c02 divergence point
                a(true,  REG_A, "m0", REG_A, "m0"),
                a(false, REG_A, "m0", REG_A, "m0"),
                // REG_X / REG_Y self
                a(true,  REG_X, "m0", REG_X, "m0"),
                a(false, REG_X, "m0", REG_X, "m0"),
                a(true,  REG_Y, "m0", REG_Y, "m0"),
                a(false, REG_Y, "m0", REG_Y, "m0"),
                // Memory/ZP self
                a(true,  MEMORY,   "m1", MEMORY,   "m1"),
                a(false, MEMORY,   "m1", MEMORY,   "m1"),
                a(true,  ZEROPAGE, "z1", ZEROPAGE, "z1"),
                a(false, ZEROPAGE, "z1", ZEROPAGE, "z1"),
                // Cross: register → memory
                a(true,  MEMORY, "m1", REG_X, "m1"),
                a(false, MEMORY, "m1", REG_X, "m1"),
                a(true,  MEMORY, "m1", REG_Y, "m1"),
                a(false, MEMORY, "m1", REG_Y, "m1"),
                a(true,  MEMORY, "m1", REG_A, "m1"),
                a(false, MEMORY, "m1", REG_A, "m1"),
                // Cross: register → zeropage
                a(true,  ZEROPAGE, "z1", REG_X, "z1"),
                a(false, ZEROPAGE, "z1", REG_X, "z1"),
                a(true,  ZEROPAGE, "z1", REG_A, "z1"),
                a(false, ZEROPAGE, "z1", REG_A, "z1")
        );
    }

    @ParameterizedTest(name = "isInc={0} dst={1}:{2} operand={3}:{4}")
    @MethodSource("byteIncDecPatterns")
    void mos6502x_matches_mos6502(
            boolean isInc,
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding) {

        String mos  = gen(dstLoc, dstBinding, operandLoc, operandBinding, isInc, M6502);
        String mosx = gen(dstLoc, dstBinding, operandLoc, operandBinding, isInc, M6502X);
        assertEquals(mos, mosx, "mos6502x has no Phase 4 peepholes — must match mos6502");
    }

    @ParameterizedTest(name = "isInc={0} dst={1}:{2} operand={3}:{4}")
    @MethodSource("byteIncDecPatterns")
    void wdc65c02_only_differs_for_reg_a_self(
            boolean isInc,
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding) {

        String mos = gen(dstLoc, dstBinding, operandLoc, operandBinding, isInc, M6502);
        String wdc = gen(dstLoc, dstBinding, operandLoc, operandBinding, isInc, W65C02);

        boolean isRegASelf = (dstLoc == REG_A && operandLoc == REG_A);
        if (isRegASelf) {
            if (isInc) {
                assertEquals("clc\nadc #1", mos, "mos6502 REG_A self-inc");
                assertEquals("inc",         wdc, "wdc65c02 REG_A self-inc");
            } else {
                assertEquals("sec\nsbc #1", mos, "mos6502 REG_A self-dec");
                assertEquals("dec",         wdc, "wdc65c02 REG_A self-dec");
            }
        } else {
            assertEquals(mos, wdc, "wdc65c02 must match mos6502 for all non-REG_A-self patterns");
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static String gen(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            boolean isInc, CpuTarget cpu) {
        return AsmFragmentByteAssignmentGenerator.generateByteIncDecBodyViaOps(
                dstLoc, dstBinding, operandLoc, operandBinding, isInc, cpu);
    }

    private static String inc(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            CpuTarget cpu) {
        return gen(dstLoc, dstBinding, operandLoc, operandBinding, true, cpu);
    }

    private static String dec(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            CpuTarget cpu) {
        return gen(dstLoc, dstBinding, operandLoc, operandBinding, false, cpu);
    }

    private static void assertAllCpus_inc(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            String expectedBody) {
        assertEquals(expectedBody, inc(dstLoc, dstBinding, operandLoc, operandBinding, M6502),  "mos6502");
        assertEquals(expectedBody, inc(dstLoc, dstBinding, operandLoc, operandBinding, M6502X), "mos6502x");
        assertEquals(expectedBody, inc(dstLoc, dstBinding, operandLoc, operandBinding, W65C02), "wdc65c02");
    }

    private static void assertAllCpus_dec(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            String expectedBody) {
        assertEquals(expectedBody, dec(dstLoc, dstBinding, operandLoc, operandBinding, M6502),  "mos6502");
        assertEquals(expectedBody, dec(dstLoc, dstBinding, operandLoc, operandBinding, M6502X), "mos6502x");
        assertEquals(expectedBody, dec(dstLoc, dstBinding, operandLoc, operandBinding, W65C02), "wdc65c02");
    }

    private static Arguments a(
            boolean isInc,
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding) {
        return Arguments.of(isInc, dstLoc, dstBinding, operandLoc, operandBinding);
    }
}

