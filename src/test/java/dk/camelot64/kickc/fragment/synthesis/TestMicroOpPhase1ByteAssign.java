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
 * Stage M2 — Phase 1 byte-assignment micro-op wiring tests.
 * <p>
 * Verifies that {@link AsmFragmentTableGenerator#generateByteAssignBodyViaOps} produces
 * byte-for-byte identical output to the legacy {@link AsmFragmentTableGenerator#generateByteAssignBody}
 * for {@code mos6502} and {@code mos6502x} across all byte-assignment patterns.
 * <p>
 * For {@code wdc65c02}, byte assignments produce the same output as {@code mos6502} because
 * the 65C02 {@code STZ} optimization only applies to multi-byte zero-fill tails (Phase 5a).
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] Phase 1 and per-phase acceptance criteria.
 */
class TestMicroOpPhase1ByteAssign {

    // =========================================================================
    // Parameterized equivalence: mos6502 micro-op == legacy string-based output
    // =========================================================================

    static Stream<Arguments> byteAssignPatterns() {
        return Stream.of(
                // src reg → dst reg
                Arguments.of(REG_A, null,   REG_X, null,   "txa"),
                Arguments.of(REG_A, null,   REG_Y, null,   "tya"),
                Arguments.of(REG_X, null,   REG_A, null,   "tax"),
                Arguments.of(REG_Y, null,   REG_A, null,   "tay"),
                Arguments.of(REG_X, null,   REG_Y, null,   "sty $ff\nldx $ff"),
                Arguments.of(REG_Y, null,   REG_X, null,   "stx $ff\nldy $ff"),

                // src mem/zp/const → dst reg A
                Arguments.of(REG_A, null,   MEMORY,   "m1", "lda {m1}"),
                Arguments.of(REG_A, null,   ZEROPAGE, "z1", "lda {z1}"),
                Arguments.of(REG_A, null,   CONSTANT, "c1", "lda #{c1}"),

                // src mem/zp/const → dst reg X
                Arguments.of(REG_X, null,   MEMORY,   "m1", "ldx {m1}"),
                Arguments.of(REG_X, null,   ZEROPAGE, "z1", "ldx {z1}"),
                Arguments.of(REG_X, null,   CONSTANT, "c1", "ldx #{c1}"),

                // src mem/zp/const → dst reg Y
                Arguments.of(REG_Y, null,   MEMORY,   "m1", "ldy {m1}"),
                Arguments.of(REG_Y, null,   ZEROPAGE, "z1", "ldy {z1}"),
                Arguments.of(REG_Y, null,   CONSTANT, "c1", "ldy #{c1}"),

                // src reg → dst mem
                Arguments.of(MEMORY,   "m1", REG_A, null,  "sta {m1}"),
                Arguments.of(MEMORY,   "m1", REG_X, null,  "stx {m1}"),
                Arguments.of(MEMORY,   "m1", REG_Y, null,  "sty {m1}"),

                // src reg → dst zp
                Arguments.of(ZEROPAGE, "z1", REG_A, null,  "sta {z1}"),
                Arguments.of(ZEROPAGE, "z1", REG_X, null,  "stx {z1}"),
                Arguments.of(ZEROPAGE, "z1", REG_Y, null,  "sty {z1}"),

                // src mem → dst mem (through A)
                Arguments.of(MEMORY,   "m1", MEMORY,   "m2", "lda {m2}\nsta {m1}"),
                Arguments.of(MEMORY,   "m1", ZEROPAGE, "z1", "lda {z1}\nsta {m1}"),
                Arguments.of(MEMORY,   "m1", CONSTANT, "c1", "lda #{c1}\nsta {m1}"),

                // src zp → dst zp (through A)
                Arguments.of(ZEROPAGE, "z1", ZEROPAGE, "z2", "lda {z2}\nsta {z1}"),
                Arguments.of(ZEROPAGE, "z1", MEMORY,   "m1", "lda {m1}\nsta {z1}"),
                Arguments.of(ZEROPAGE, "z1", CONSTANT, "c1", "lda #{c1}\nsta {z1}"),

                // src reg A → dst mem/zp (no-load needed)
                Arguments.of(MEMORY,   "m2", REG_A,    null,  "sta {m2}"),
                Arguments.of(ZEROPAGE, "z2", REG_A,    null,  "sta {z2}"),

                // no-op: same location and binding
                Arguments.of(REG_A,    null, REG_A,    null,  ""),
                Arguments.of(MEMORY,   "m1", MEMORY,   "m1",  ""),
                Arguments.of(ZEROPAGE, "z1", ZEROPAGE, "z1",  "")
        );
    }

    @ParameterizedTest(name = "{0}:{1} ← {2}:{3}")
    @MethodSource("byteAssignPatterns")
    void mos6502_microop_matches_legacy(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding,
            String expectedBody) {

        String legacy  = AsmFragmentTableGenerator.generateByteAssignBody(dstLoc, dstBinding, srcLoc, srcBinding);
        String microOp = AsmFragmentTableGenerator.generateByteAssignBodyViaOps(
                dstLoc, dstBinding, srcLoc, srcBinding, CpuTargetMos6502.INSTANCE);

        // Legacy and micro-op must agree
        assertEquals(legacy, microOp, "mos6502 micro-op output should match legacy");
        // And both must match the expected body
        assertEquals(expectedBody, microOp, "mos6502 micro-op output");
    }

    @ParameterizedTest(name = "{0}:{1} ← {2}:{3}")
    @MethodSource("byteAssignPatterns")
    void mos6502x_matches_mos6502(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding,
            String expectedBody) {

        String mos6502  = AsmFragmentTableGenerator.generateByteAssignBodyViaOps(
                dstLoc, dstBinding, srcLoc, srcBinding, CpuTargetMos6502.INSTANCE);
        String mos6502x = AsmFragmentTableGenerator.generateByteAssignBodyViaOps(
                dstLoc, dstBinding, srcLoc, srcBinding, CpuTargetMos6502x.INSTANCE);

        assertEquals(mos6502, mos6502x,
                "mos6502x should produce identical output to mos6502 (no peepholes in Stage M2 Phase 1)");
    }

    @ParameterizedTest(name = "{0}:{1} ← {2}:{3}")
    @MethodSource("byteAssignPatterns")
    void wdc65c02_matches_mos6502_for_byte_assign(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding,
            String expectedBody) {

        // WDC 65C02 STZ optimization only applies to multi-byte zero-fill tails (Phase 5a).
        // For single-byte assignment, output is identical to mos6502.
        String mos6502  = AsmFragmentTableGenerator.generateByteAssignBodyViaOps(
                dstLoc, dstBinding, srcLoc, srcBinding, CpuTargetMos6502.INSTANCE);
        String wdc65c02 = AsmFragmentTableGenerator.generateByteAssignBodyViaOps(
                dstLoc, dstBinding, srcLoc, srcBinding, CpuTargetWdc65c02.INSTANCE);

        assertEquals(mos6502, wdc65c02,
                "wdc65c02 byte assignment should be identical to mos6502 (no single-byte STZ applicable)");
    }

    // =========================================================================
    // Individual spot-checks for clarity
    // =========================================================================

    @Test
    void reg_A_from_mem() {
        assertViaOpsBody(REG_A, null, MEMORY, "m1", "lda {m1}");
    }

    @Test
    void reg_A_from_zp() {
        assertViaOpsBody(REG_A, null, ZEROPAGE, "z1", "lda {z1}");
    }

    @Test
    void reg_A_from_const() {
        assertViaOpsBody(REG_A, null, CONSTANT, "c1", "lda #{c1}");
    }

    @Test
    void mem_from_reg_A() {
        assertViaOpsBody(MEMORY, "m1", REG_A, null, "sta {m1}");
    }

    @Test
    void mem_from_reg_X() {
        assertViaOpsBody(MEMORY, "m1", REG_X, null, "stx {m1}");
    }

    @Test
    void mem_from_reg_Y() {
        assertViaOpsBody(MEMORY, "m1", REG_Y, null, "sty {m1}");
    }

    @Test
    void mem_from_mem_through_A() {
        assertViaOpsBody(MEMORY, "m1", MEMORY, "m2", "lda {m2}\nsta {m1}");
    }

    @Test
    void reg_X_from_mem() {
        assertViaOpsBody(REG_X, null, MEMORY, "m1", "ldx {m1}");
    }

    @Test
    void reg_Y_from_zp() {
        assertViaOpsBody(REG_Y, null, ZEROPAGE, "z1", "ldy {z1}");
    }

    @Test
    void txa_transfer() {
        assertViaOpsBody(REG_A, null, REG_X, null, "txa");
    }

    @Test
    void tay_transfer() {
        assertViaOpsBody(REG_Y, null, REG_A, null, "tay");
    }

    @Test
    void x_to_y_via_temp() {
        // REG_Y ← REG_X: stx $ff (store X), ldy $ff (load Y)
        assertViaOpsBody(REG_Y, null, REG_X, null, "stx $ff\nldy $ff");
        // REG_X ← REG_Y: sty $ff (store Y), ldx $ff (load X)
        assertViaOpsBody(REG_X, null, REG_Y, null, "sty $ff\nldx $ff");
        // wdc65c02 also has no direct X↔Y transfer: identical fallback
        String wdc = AsmFragmentTableGenerator.generateByteAssignBodyViaOps(
                REG_Y, null, REG_X, null, CpuTargetWdc65c02.INSTANCE);
        assertEquals("stx $ff\nldy $ff", wdc, "wdc65c02 x→y also uses temp fallback");
    }

    @Test
    void noop_same_location() {
        assertViaOpsBody(REG_A, null, REG_A, null, "");
        assertViaOpsBody(MEMORY, "m1", MEMORY, "m1", "");
    }

    @Test
    void buildByteAssignSequence_returns_null_for_constant_dst() {
        // Cannot store a constant (store to CONSTANT makes no sense)
        // CONSTANT destination: null because CONSTANT has no storeFromA
        // The sequence builder returns null for unsupported combos
        assertNull(AsmFragmentTableGenerator.buildByteAssignSequence(
                CONSTANT, "c1", MEMORY, "m1"),
                "Cannot assign to a CONSTANT binding");
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static void assertViaOpsBody(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding,
            String expectedBody) {
        String result = AsmFragmentTableGenerator.generateByteAssignBodyViaOps(
                dstLoc, dstBinding, srcLoc, srcBinding, CpuTargetMos6502.INSTANCE);
        assertEquals(expectedBody, result,
                "mos6502 micro-op: " + dstLoc + ":" + dstBinding + " ← " + srcLoc + ":" + srcBinding);
    }
}



