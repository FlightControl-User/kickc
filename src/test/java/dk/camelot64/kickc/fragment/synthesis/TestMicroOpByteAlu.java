package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502x;
import dk.camelot64.kickc.fragment.microop.CpuTargetWdc65c02;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage M2 — Phase 2 byte-ALU micro-op wiring tests.
 * <p>
 * Verifies that {@link AsmFragmentTableGenerator#generateByteAluBodyViaOps} (staged fallback)
 * and {@link AsmFragmentTableGenerator#generateByteAluBodyViaGraph} (graph-first path) agree
 * byte-for-byte for every byte-ALU pattern supported by both paths.
 * <p>
 * In Stage M2 Phase 2, no CPU-specific peepholes are applied: {@code mos6502x} and
 * {@code wdc65c02} produce the same output as {@code mos6502}.  The micro-op IR path
 * is retained as a fallback so future peepholes can be hooked in without changing callers.
 * <p>
 * Key scenarios:
 * <ul>
 *   <li>Regular operands (MEMORY, ZEROPAGE, CONSTANT): carry + ALU micro-ops.</li>
 *   <li>X / Y register operands: RawAsm fallback for the temp-$ff idiom (staged only).</li>
 *   <li>Self-operations (A OP A): special fixed sequences (asl, lda #0, noop).</li>
 *   <li>Indexed / indirect operands (IDX_CONST_X, IDX_CONST_Y, IDX_ZP_Y, DEREF_ZP).</li>
 * </ul>
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] Phase 2 and [FRAG-MICROOP-PEEPHOLES].
 */
class TestMicroOpByteAlu {

    // Convenience aliases
    private static final CpuTargetMos6502  M6502  = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x M6502X = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02 W65C02 = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // PLUS (adc) — spot checks
    // =========================================================================

    @Test
    void plus_const_clc_adc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, CONSTANT, "c1", null,
                "clc\nadc #{c1}");
    }

    @Test
    void plus_mem_clc_adc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, MEMORY, "m1", null,
                "clc\nadc {m1}");
    }

    @Test
    void plus_zp_clc_adc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, ZEROPAGE, "z1", null,
                "clc\nadc {z1}");
    }

    @Test
    void plus_reg_x_uses_temp_ff() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, REG_X, null, null,
                "stx $ff\nclc\nadc $ff");
    }

    @Test
    void plus_reg_y_uses_temp_ff() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, REG_Y, null, null,
                "sty $ff\nclc\nadc $ff");
    }

    @Test
    void plus_self_asl() {
        // A + A = asl (shift left = multiply by 2)
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, REG_A, null, null, "asl");
    }

    @Test
    void plus_idx_const_x() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, IDX_CONST_X, "c1", null,
                "clc\nadc {c1},x");
    }

    @Test
    void plus_idx_const_y() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, IDX_CONST_Y, "c1", null,
                "clc\nadc {c1},y");
    }

    @Test
    void plus_idx_zp_y() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_Y, "z1", null,
                "clc\nadc ({z1}),y");
    }

    @Test
    void plus_deref_zp_injects_ldy0() {
        // deref via (z1),y: must inject ldy #0
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, DEREF_ZP, "z1", null,
                "clc\nldy #0\nadc ({z1}),y");
    }

    @Test
    void plus_literal_immediate() {
        // numeric literal (e.g. vbuaa=vbuaa_plus_1) → clc; adc #1
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, CONSTANT, null, "1",
                "clc\nadc #1");
    }

    // =========================================================================
    // MINUS (sbc) — carry is SEC
    // =========================================================================

    @Test
    void minus_const_sec_sbc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, CONSTANT, "c1", null,
                "sec\nsbc #{c1}");
    }

    @Test
    void minus_mem_sec_sbc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, MEMORY, "m1", null,
                "sec\nsbc {m1}");
    }

    @Test
    void minus_reg_x_uses_temp_ff() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, REG_X, null, null,
                "stx $ff\nsec\nsbc $ff");
    }

    @Test
    void minus_reg_y_uses_temp_ff() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, REG_Y, null, null,
                "sty $ff\nsec\nsbc $ff");
    }

    @Test
    void minus_self_lda0() {
        // A - A = 0
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, REG_A, null, null, "lda #0");
    }

    @Test
    void minus_deref_zp_injects_ldy0() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, DEREF_ZP, "z1", null,
                "sec\nldy #0\nsbc ({z1}),y");
    }

    // =========================================================================
    // BAND (and) — no carry setup
    // =========================================================================

    @Test
    void band_const_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, CONSTANT, "c1", null,
                "and #{c1}");
    }

    @Test
    void band_mem_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, MEMORY, "m1", null,
                "and {m1}");
    }

    @Test
    void band_zp_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, ZEROPAGE, "z1", null,
                "and {z1}");
    }

    @Test
    void band_reg_x_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, REG_X, null, null,
                "stx $ff\nand $ff");
    }

    @Test
    void band_reg_y_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, REG_Y, null, null,
                "sty $ff\nand $ff");
    }

    @Test
    void band_self_noop() {
        // A & A == A  (no-op: empty body)
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, REG_A, null, null, "");
    }

    @Test
    void band_idx_const_x() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, IDX_CONST_X, "c1", null,
                "and {c1},x");
    }

    @Test
    void band_idx_zp_y() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, IDX_ZP_Y, "z1", null,
                "and ({z1}),y");
    }

    @Test
    void band_deref_zp_injects_ldy0() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, DEREF_ZP, "z1", null,
                "ldy #0\nand ({z1}),y");
    }

    // =========================================================================
    // BOR (ora) — no carry setup
    // =========================================================================

    @Test
    void bor_const_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, CONSTANT, "c1", null,
                "ora #{c1}");
    }

    @Test
    void bor_mem_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, MEMORY, "m1", null,
                "ora {m1}");
    }

    @Test
    void bor_reg_x_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, REG_X, null, null,
                "stx $ff\nora $ff");
    }

    @Test
    void bor_self_noop() {
        // A | A == A  (no-op: empty body)
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, REG_A, null, null, "");
    }

    @Test
    void bor_idx_const_x() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, IDX_CONST_X, "c1", null,
                "ora {c1},x");
    }

    @Test
    void bor_deref_zp_injects_ldy0() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, DEREF_ZP, "z1", null,
                "ldy #0\nora ({z1}),y");
    }

    // =========================================================================
    // BXOR (eor) — no carry setup
    // =========================================================================

    @Test
    void bxor_const_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BXOR, CONSTANT, "c1", null,
                "eor #{c1}");
    }

    @Test
    void bxor_mem_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BXOR, MEMORY, "m1", null,
                "eor {m1}");
    }

    @Test
    void bxor_reg_x_no_carry() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BXOR, REG_X, null, null,
                "stx $ff\neor $ff");
    }

    @Test
    void bxor_self_lda0() {
        // A ^ A = 0
        assertAllCpus(AsmFragmentGeneratorAluOp.BXOR, REG_A, null, null, "lda #0");
    }

    @Test
    void bxor_idx_const_x() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BXOR, IDX_CONST_X, "c1", null,
                "eor {c1},x");
    }

    @Test
    void bxor_deref_zp_injects_ldy0() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BXOR, DEREF_ZP, "z1", null,
                "ldy #0\neor ({z1}),y");
    }

    // =========================================================================
    // Parameterized equivalence: mos6502 micro-op == legacy for all ALU patterns
    // =========================================================================

    static Stream<Arguments> byteAluPatterns() {
        return Stream.of(
                // PLUS
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, CONSTANT, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, MEMORY,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, ZEROPAGE, "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, REG_X,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, REG_Y,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, REG_A,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, IDX_CONST_X, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, IDX_CONST_Y, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, DEREF_ZP,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, CONSTANT, null, "1"),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, CONSTANT, null, "2"),
                // MINUS
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, CONSTANT, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, MEMORY,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, ZEROPAGE, "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, REG_X,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, REG_Y,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, REG_A,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, IDX_CONST_X, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, IDX_CONST_Y, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, DEREF_ZP,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, CONSTANT, null, "1"),
                // BAND
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, CONSTANT, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, MEMORY,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, ZEROPAGE, "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, REG_X,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, REG_Y,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, REG_A,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, IDX_CONST_X, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, DEREF_ZP,    "z1", null),
                // BOR
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, CONSTANT, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, MEMORY,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, ZEROPAGE, "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, REG_X,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, REG_Y,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, REG_A,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, IDX_CONST_X, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, DEREF_ZP,    "z1", null),
                // BXOR
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, CONSTANT, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, MEMORY,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, ZEROPAGE, "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, REG_X,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, REG_Y,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, REG_A,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, IDX_CONST_X, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, DEREF_ZP,    "z1", null)
        );
    }

    @ParameterizedTest(name = "{0} {1}:{2} imm={3}")
    @MethodSource("byteAluPatterns")
    void mos6502_graph_matches_ops_when_supported(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue) {

        String viaOps   = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                aluOp, rightLoc, rightBinding, immediateValue, M6502);
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, M6502, TargetCpu.MOS6502);

        // Graph path may return null for patterns it does not yet model; that is fine.
        // When graph returns non-null it must agree byte-for-byte with the staged ops path.
        if (viaGraph != null) {
            assertNotNull(viaOps, "ops path returned null but graph returned: " + viaGraph);
            assertEquals(viaOps, viaGraph,
                    "graph path must agree with ops for " + aluOp + " " + rightLoc + ":" + rightBinding);
        }
    }

    @ParameterizedTest(name = "{0} {1}:{2} imm={3}")
    @MethodSource("byteAluPatterns")
    void mos6502x_matches_mos6502(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue) {

        String mos6502  = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                aluOp, rightLoc, rightBinding, immediateValue, M6502);
        String mos6502x = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                aluOp, rightLoc, rightBinding, immediateValue, M6502X);

        assertEquals(mos6502, mos6502x,
                "mos6502x should produce identical output to mos6502 (no Stage M2 Phase 2 peepholes)");
    }

    @ParameterizedTest(name = "{0} {1}:{2} imm={3}")
    @MethodSource("byteAluPatterns")
    void wdc65c02_matches_mos6502(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue) {

        String mos6502  = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                aluOp, rightLoc, rightBinding, immediateValue, M6502);
        String wdc65c02 = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                aluOp, rightLoc, rightBinding, immediateValue, W65C02);

        assertEquals(mos6502, wdc65c02,
                "wdc65c02 byte ALU should be identical to mos6502 (STZ optimization only applies to Phase 5a zero-fills)");
    }

    // =========================================================================
    // Self-operation correctness: no CPU differences expected
    // =========================================================================

    @Test
    void self_ops_all_cpus_agree() {
        for (AsmFragmentGeneratorAluOp aluOp : AsmFragmentGeneratorAluOp.values()) {
            String mos6502  = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                    aluOp, REG_A, null, null, M6502);
            String mos6502x = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                    aluOp, REG_A, null, null, M6502X);
            String wdc65c02 = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                    aluOp, REG_A, null, null, W65C02);
            assertEquals(mos6502,  mos6502x,  "Self-op " + aluOp + ": mos6502x != mos6502");
            assertEquals(mos6502,  wdc65c02,  "Self-op " + aluOp + ": wdc65c02 != mos6502");
        }
    }

    // =========================================================================
    // Carry-setup semantics
    // =========================================================================

    @Test
    void plus_and_minus_have_carry_setup() {
        // PLUS → clc prefix
        String plus = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                AsmFragmentGeneratorAluOp.PLUS, MEMORY, "m1", null, M6502);
        assertNotNull(plus);
        assertTrue(plus.startsWith("clc\n"), "PLUS must start with clc; got: " + plus);

        // MINUS → sec prefix
        String minus = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                AsmFragmentGeneratorAluOp.MINUS, MEMORY, "m1", null, M6502);
        assertNotNull(minus);
        assertTrue(minus.startsWith("sec\n"), "MINUS must start with sec; got: " + minus);
    }

    @Test
    void bitwise_ops_have_no_carry_setup() {
        for (AsmFragmentGeneratorAluOp aluOp : new AsmFragmentGeneratorAluOp[]{
                AsmFragmentGeneratorAluOp.BAND,
                AsmFragmentGeneratorAluOp.BOR,
                AsmFragmentGeneratorAluOp.BXOR }) {
            String body = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                    aluOp, MEMORY, "m1", null, M6502);
            assertNotNull(body, aluOp + " returned null");
            assertFalse(body.contains("clc"),
                    aluOp + " body should NOT contain 'clc': " + body);
            assertFalse(body.contains("sec"),
                    aluOp + " body should NOT contain 'sec': " + body);
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /**
     * Assert that all three CPUs produce the expected body for the given ALU pattern,
     * and that all three agree with each other.
     */
    private static void assertAllCpus(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue,
            String expectedBody) {

        String mos6502  = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                aluOp, rightLoc, rightBinding, immediateValue, M6502);
        String mos6502x = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                aluOp, rightLoc, rightBinding, immediateValue, M6502X);
        String wdc65c02 = AsmFragmentTableGenerator.generateByteAluBodyViaOps(
                aluOp, rightLoc, rightBinding, immediateValue, W65C02);

        assertEquals(expectedBody, mos6502,
                "mos6502 body for " + aluOp + " " + rightLoc + ":" + rightBinding);
        assertEquals(mos6502, mos6502x,
                "mos6502x should match mos6502 (no Phase 2 peepholes)");
        assertEquals(mos6502, wdc65c02,
                "wdc65c02 should match mos6502 for byte ALU (no STZ applicable)");
    }
}

