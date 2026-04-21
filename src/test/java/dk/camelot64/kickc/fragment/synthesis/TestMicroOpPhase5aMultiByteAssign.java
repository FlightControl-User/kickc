package dk.camelot64.kickc.fragment.synthesis;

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
 * Stage M2 — Phase 5a multi-byte assignment micro-op wiring tests.
 * <p>
 * This is the most important Stage M2 test class because it demonstrates the first
 * <em>concrete CPU-specific optimization</em>: on {@code wdc65c02}, zero-fill tail bytes
 * use {@code stz} instead of {@code lda #0; sta}, saving 1 instruction and 1 byte per
 * zero-filled byte.
 * <p>
 * Key scenarios:
 * <ul>
 *   <li>Same-width copy (word→word): all three CPUs produce identical output.</li>
 *   <li>Zero-extend copy (word→dword): {@code wdc65c02} uses {@code stz} for bytes 2 and 3;
 *       {@code mos6502} and {@code mos6502x} use {@code lda #0; sta; sta}.</li>
 *   <li>Narrow-truncate copy (dword→word): only low 2 bytes copied; no zero-fill.</li>
 * </ul>
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] Phase 5a and [FRAG-MICROOP-PEEPHOLES] wdc65c02 table.
 */
class TestMicroOpPhase5aMultiByteAssign {

    // Convenience aliases
    private static final CpuTargetMos6502  M6502  = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x M6502X = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02 W65C02 = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // Same-width copy (no zero-fill): all CPUs identical — matches legacy
    // =========================================================================

    static Stream<Arguments> sameWidthCopyPatterns() {
        return Stream.of(
                // word MEM → MEM (2 bytes)
                Arguments.of(MEMORY, "m1", 2, MEMORY, "m2", 2,
                        "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1"),
                // word ZP → MEM
                Arguments.of(MEMORY, "m1", 2, ZEROPAGE, "z1", 2,
                        "lda {z1}\nsta {m1}\nlda {z1}+1\nsta {m1}+1"),
                // word MEM → ZP
                Arguments.of(ZEROPAGE, "z1", 2, MEMORY, "m1", 2,
                        "lda {m1}\nsta {z1}\nlda {m1}+1\nsta {z1}+1"),
                // word CONST → MEM
                Arguments.of(MEMORY, "m1", 2, CONSTANT, "c1", 2,
                        "lda #<{c1}\nsta {m1}\nlda #>{c1}\nsta {m1}+1"),
                // dword MEM → MEM (4 bytes)
                Arguments.of(MEMORY, "m1", 4, MEMORY, "m2", 4,
                        "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda {m2}+2\nsta {m1}+2\nlda {m2}+3\nsta {m1}+3"),
                // tword MEM → MEM (3 bytes)
                Arguments.of(MEMORY, "m1", 3, MEMORY, "m2", 3,
                        "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda {m2}+2\nsta {m1}+2")
        );
    }

    @ParameterizedTest(name = "{0}({2}B) ← {3}({5}B) same-width")
    @MethodSource("sameWidthCopyPatterns")
    void sameWidth_microop_matches_legacy(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth,
            String expectedBody) {

        String legacy  = AsmFragmentTableGenerator.generateMultiByteAssignBody(
                dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth);
        String mos6502 = gen(M6502,  dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth);
        String mos6502x = gen(M6502X, dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth);
        String wdc65c02 = gen(W65C02,  dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth);

        assertEquals(legacy,  mos6502,  "mos6502 same-width copy should match legacy");
        assertEquals(mos6502, mos6502x, "mos6502x should match mos6502 (no peepholes for same-width copy)");
        assertEquals(mos6502, wdc65c02, "wdc65c02 same-width copy should match mos6502 (no zero-fill)");
        assertEquals(expectedBody, mos6502);
    }

    // =========================================================================
    // Zero-extend copy: the key CPU difference
    // =========================================================================

    /** Word (2B) → dword (4B): zero-fill bytes 2 and 3. */
    @Test
    void zeroExtend_word_to_dword_mos6502_uses_lda0() {
        // Expected: 2-byte copy + lda #0 shared for 2 zero stores
        String body = gen(M6502, MEMORY, "m1", 4, MEMORY, "m2", 2);
        assertEquals(
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda #0\nsta {m1}+2\nsta {m1}+3",
                body, "mos6502 word→dword: shared lda #0 before multiple sta");
    }

    @Test
    void zeroExtend_word_to_dword_wdc65c02_uses_stz() {
        // Expected: 2-byte copy + stz for each zero byte (saves 1 byte, frees A)
        String body = gen(W65C02, MEMORY, "m1", 4, MEMORY, "m2", 2);
        assertEquals(
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nstz {m1}+2\nstz {m1}+3",
                body, "wdc65c02 word→dword: stz for zero-fill bytes 2 and 3");
    }

    @Test
    void zeroExtend_word_to_dword_mos6502x_matches_mos6502() {
        String mos6502  = gen(M6502,  MEMORY, "m1", 4, MEMORY, "m2", 2);
        String mos6502x = gen(M6502X, MEMORY, "m1", 4, MEMORY, "m2", 2);
        assertEquals(mos6502, mos6502x,
                "mos6502x word→dword: no peepholes applied yet — identical to mos6502");
    }

    /** Byte (1B) → word (2B): zero-fill byte 1. */
    @Test
    void zeroExtend_byte_to_word_mos6502_uses_lda0_sta() {
        // Note: MEMORY+width=1 is handled as a multi-byte assignment with srcWidth=1
        String body = gen(M6502, MEMORY, "m1", 2, MEMORY, "m2", 1);
        assertEquals("lda {m2}\nsta {m1}\nlda #0\nsta {m1}+1", body,
                "mos6502 byte→word: lda #0; sta for single zero byte");
    }

    @Test
    void zeroExtend_byte_to_word_wdc65c02_uses_stz() {
        String body = gen(W65C02, MEMORY, "m1", 2, MEMORY, "m2", 1);
        assertEquals("lda {m2}\nsta {m1}\nstz {m1}+1", body,
                "wdc65c02 byte→word: stz for single zero byte");
    }

    /** Word (2B) → tword (3B): zero-fill byte 2. */
    @Test
    void zeroExtend_word_to_tword_mos6502() {
        String body = gen(M6502, MEMORY, "m1", 3, MEMORY, "m2", 2);
        assertEquals(
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda #0\nsta {m1}+2",
                body, "mos6502 word→tword");
    }

    @Test
    void zeroExtend_word_to_tword_wdc65c02() {
        String body = gen(W65C02, MEMORY, "m1", 3, MEMORY, "m2", 2);
        assertEquals(
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nstz {m1}+2",
                body, "wdc65c02 word→tword: stz for single zero byte");
    }

    /** tword (3B) → dword (4B): zero-fill byte 3 only. */
    @Test
    void zeroExtend_tword_to_dword_mos6502() {
        String body = gen(M6502, MEMORY, "m1", 4, MEMORY, "m2", 3);
        assertEquals(
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda {m2}+2\nsta {m1}+2\nlda #0\nsta {m1}+3",
                body, "mos6502 tword→dword");
    }

    @Test
    void zeroExtend_tword_to_dword_wdc65c02() {
        String body = gen(W65C02, MEMORY, "m1", 4, MEMORY, "m2", 3);
        assertEquals(
                "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1\nlda {m2}+2\nsta {m1}+2\nstz {m1}+3",
                body, "wdc65c02 tword→dword: stz for byte 3");
    }

    /** Zero-page source matched by micro-op ZP addressing. */
    @Test
    void zeroExtend_word_to_dword_zp_src_wdc65c02() {
        String body = gen(W65C02, MEMORY, "m1", 4, ZEROPAGE, "z1", 2);
        assertEquals(
                "lda {z1}\nsta {m1}\nlda {z1}+1\nsta {m1}+1\nstz {m1}+2\nstz {m1}+3",
                body, "wdc65c02 zp-src word→dword");
    }

    /** ZP destination: stz works on ZP addresses too. */
    @Test
    void zeroExtend_word_to_dword_zp_dst_wdc65c02() {
        String body = gen(W65C02, ZEROPAGE, "z1", 4, MEMORY, "m1", 2);
        assertEquals(
                "lda {m1}\nsta {z1}\nlda {m1}+1\nsta {z1}+1\nstz {z1}+2\nstz {z1}+3",
                body, "wdc65c02 zp-dst word→dword");
    }

    /** Constant source + zero-extend: bytes from constant table, zeros for tail. */
    @Test
    void zeroExtend_const_word_to_dword_mos6502() {
        String body = gen(M6502, MEMORY, "m1", 4, CONSTANT, "c1", 2);
        assertEquals(
                "lda #<{c1}\nsta {m1}\nlda #>{c1}\nsta {m1}+1\nlda #0\nsta {m1}+2\nsta {m1}+3",
                body, "mos6502 const-word→dword");
    }

    @Test
    void zeroExtend_const_word_to_dword_wdc65c02() {
        String body = gen(W65C02, MEMORY, "m1", 4, CONSTANT, "c1", 2);
        assertEquals(
                "lda #<{c1}\nsta {m1}\nlda #>{c1}\nsta {m1}+1\nstz {m1}+2\nstz {m1}+3",
                body, "wdc65c02 const-word→dword: stz for tail");
    }

    // =========================================================================
    // Truncate (dstWidth < srcWidth): only copy low bytes, no zero-fill
    // =========================================================================

    @Test
    void truncate_dword_to_word_all_cpus_identical() {
        String mos6502  = gen(M6502,  MEMORY, "m1", 2, MEMORY, "m2", 4);
        String mos6502x = gen(M6502X, MEMORY, "m1", 2, MEMORY, "m2", 4);
        String wdc65c02 = gen(W65C02, MEMORY, "m1", 2, MEMORY, "m2", 4);

        String expected = "lda {m2}\nsta {m1}\nlda {m2}+1\nsta {m1}+1";
        assertEquals(expected, mos6502,  "mos6502 dword→word truncate");
        assertEquals(mos6502,  mos6502x, "mos6502x dword→word truncate == mos6502");
        assertEquals(mos6502,  wdc65c02, "wdc65c02 dword→word truncate == mos6502 (no zero-fill)");
    }

    // =========================================================================
    // Legacy equivalence: mos6502 micro-op == legacy string-based for all widths
    // =========================================================================

    static Stream<Arguments> legacyEquivalencePatterns() {
        return Stream.of(
                // Same width copies
                Arguments.of(MEMORY, "m1", 2, MEMORY, "m2", 2),
                Arguments.of(MEMORY, "m1", 3, MEMORY, "m2", 3),
                Arguments.of(MEMORY, "m1", 4, MEMORY, "m2", 4),
                Arguments.of(MEMORY, "m1", 2, CONSTANT, "c1", 2),
                Arguments.of(MEMORY, "m1", 4, CONSTANT, "c1", 4),
                // Zero extends
                Arguments.of(MEMORY, "m1", 2, MEMORY, "m2", 1),
                Arguments.of(MEMORY, "m1", 3, MEMORY, "m2", 1),
                Arguments.of(MEMORY, "m1", 4, MEMORY, "m2", 1),
                Arguments.of(MEMORY, "m1", 3, MEMORY, "m2", 2),
                Arguments.of(MEMORY, "m1", 4, MEMORY, "m2", 2),
                Arguments.of(MEMORY, "m1", 4, MEMORY, "m2", 3),
                // ZP variants
                Arguments.of(ZEROPAGE, "z1", 2, MEMORY, "m1", 1),
                Arguments.of(ZEROPAGE, "z1", 4, MEMORY, "m1", 2),
                Arguments.of(MEMORY, "m1", 4, ZEROPAGE, "z1", 2),
                // Const with zero extends
                Arguments.of(MEMORY, "m1", 4, CONSTANT, "c1", 2),
                Arguments.of(MEMORY, "m1", 4, CONSTANT, "c1", 3),
                // Truncates
                Arguments.of(MEMORY, "m1", 2, MEMORY, "m2", 4),
                Arguments.of(MEMORY, "m1", 1, MEMORY, "m2", 4)
        );
    }

    @ParameterizedTest(name = "dst({2}B) ← src({5}B)")
    @MethodSource("legacyEquivalencePatterns")
    void mos6502_microop_matches_legacy_for_all_width_combos(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth) {

        String legacy  = AsmFragmentTableGenerator.generateMultiByteAssignBody(
                dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth);
        String microOp = gen(M6502, dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth);

        assertEquals(legacy, microOp, String.format(
                "mos6502 multi-byte assign micro-op should match legacy: dst=%s(%dB) src=%s(%dB)",
                dstLoc, dstWidth, srcLoc, srcWidth));
    }

    // =========================================================================
    // Savings quantification: wdc65c02 vs mos6502
    // =========================================================================

    @Test
    void wdc65c02_saves_bytes_on_dword_zero_extension() {
        String mos6502  = gen(M6502,  MEMORY, "m1", 4, MEMORY, "m2", 2);
        String wdc65c02 = gen(W65C02, MEMORY, "m1", 4, MEMORY, "m2", 2);

        // WDC 65C02 should be shorter: saves "lda #0\n" (7 chars when split to 1 line)
        // mos6502:  ...lda #0\nsta {m1}+2\nsta {m1}+3
        // wdc65c02: ...stz {m1}+2\nstz {m1}+3
        assertTrue(mos6502.contains("lda #0"),  "mos6502 should contain 'lda #0'");
        assertFalse(wdc65c02.contains("lda #0"), "wdc65c02 should NOT contain 'lda #0'");
        assertTrue(wdc65c02.contains("stz"),     "wdc65c02 should use 'stz'");

        // Count ASM lines (each \n separates a line)
        int mos6502Lines  = mos6502.split("\n").length;
        int wdc65c02Lines = wdc65c02.split("\n").length;
        assertEquals(mos6502Lines - 1, wdc65c02Lines,
                "wdc65c02 word→dword should be 1 line shorter than mos6502 (the 'lda #0')");
    }

    @Test
    void wdc65c02_saves_lines_on_tword_to_dword_zero_extension() {
        String mos6502  = gen(M6502,  MEMORY, "m1", 4, MEMORY, "m2", 3);
        String wdc65c02 = gen(W65C02, MEMORY, "m1", 4, MEMORY, "m2", 3);

        // tword→dword: only 1 zero byte; mos6502 = "lda #0\nsta {m1}+3" (still 2 lines)
        // wdc65c02: "stz {m1}+3" (1 line)
        assertTrue(mos6502.endsWith("lda #0\nsta {m1}+3"));
        assertTrue(wdc65c02.endsWith("stz {m1}+3"));
    }

    // =========================================================================
    // Helper
    // =========================================================================

    private static String gen(
            dk.camelot64.kickc.fragment.microop.CpuTarget target,
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth) {
        return AsmFragmentTableGenerator.generateMultiByteAssignBodyViaOps(
                dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth, target);
    }
}

