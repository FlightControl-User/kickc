package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502x;
import dk.camelot64.kickc.fragment.microop.CpuTargetWdc65c02;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage M2 — byte-ALU graph synthesis tests.
 * <p>
 * Verifies that {@link AsmFragmentTableGenerator#generateByteAluBodyViaGraph} produces
 * non-null, correct output for every byte-ALU pattern across all three CPU targets.
 * <p>
 * In this Stage M2 byte-ALU slice, no CPU-specific peepholes are applied: {@code mos6502x} and
 * {@code wdc65c02} produce the same output as {@code mos6502}.
 * <p>
 * Key scenarios:
 * <ul>
 *   <li>Regular operands (MEMORY, ZEROPAGE, CONSTANT): carry + ALU micro-ops.</li>
 *   <li>X / Y register operands: temp-$ff idiom via graph.</li>
 *   <li>Self-operations (A OP A): graph-solved (asl acc / lda #0 / trivial).</li>
 *   <li>Indexed / indirect operands (IDX_CONST_X, IDX_CONST_Y, IDX_ZP_Y, IDX_ZP_X, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y).</li>
 * </ul>
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] byte-ALU synthesis.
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
    void graph_plus_const_clc_adc() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, CONSTANT, "c1", null, M6502, TargetCpu.MOS6502);
        assertEquals("clc\nadc #{c1}", viaGraph);
    }

    @Test
    void plus_mem_clc_adc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, MEMORY, "m1", null,
                "clc\nadc {m1}");
    }

    @Test
    void graph_plus_mem_clc_adc() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, MEMORY, "m1", null, M6502, TargetCpu.MOS6502);
        assertEquals("clc\nadc {m1}", viaGraph);
    }

    @Test
    void plus_zp_clc_adc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, ZEROPAGE, "z1", null,
                "clc\nadc {z1}");
    }

    @Test
    void graph_plus_zp_clc_adc() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, ZEROPAGE, "z1", null, M6502, TargetCpu.MOS6502);
        assertEquals("clc\nadc {z1}", viaGraph);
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
    void graph_plus_reg_x_uses_temp_ff() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, REG_X, null, null, M6502, TargetCpu.MOS6502);
        assertEquals("stx $ff\nclc\nadc $ff", viaGraph);
    }

    @Test
    void graph_plus_reg_y_uses_temp_ff() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, REG_Y, null, null, M6502, TargetCpu.MOS6502);
        assertEquals("sty $ff\nclc\nadc $ff", viaGraph);
    }

    @Test
    void plus_self_asl() {
        // A + A = asl (shift left = multiply by 2) — solved via asl acc edge in graph
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, REG_A, null, null, "asl");
    }

    @Test
    void graph_plus_self_asl() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, REG_A, null, null, M6502, TargetCpu.MOS6502);
        assertEquals("asl", viaGraph);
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
    void plus_idx_zp_x_uses_temp_ff_to_y() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_X, "z1", null,
                "stx $ff\nldy $ff\nclc\nadc ({z1}),y");
    }

    @Test
    void graph_plus_idx_const_x_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, IDX_CONST_X, "c1", null, M6502, TargetCpu.MOS6502);
        assertEquals("clc\nadc {c1},x", viaGraph);
    }

    @Test
    void graph_plus_idx_const_y_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, IDX_CONST_Y, "c1", null, M6502, TargetCpu.MOS6502);
        assertEquals("clc\nadc {c1},y", viaGraph);
    }

    @Test
    void graph_plus_idx_zp_y_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_Y, "z1", null, M6502, TargetCpu.MOS6502);
        assertEquals("clc\nadc ({z1}),y", viaGraph);
    }

    @Test
    void graph_plus_idx_zp_x_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_X, "z1", null, M6502, TargetCpu.MOS6502);
        assertEquals("stx $ff\nldy $ff\nclc\nadc ({z1}),y", viaGraph);
    }

    @Test
    void plus_deref_zp_injects_ldy0() {
        // deref via (z1),y: must inject ldy #0
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, DEREF_ZP, "z1", null,
                "ldy #0\nclc\nadc ({z1}),y");
    }

    @Test
    void graph_plus_deref_zp_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, DEREF_ZP, "z1", null, M6502, TargetCpu.MOS6502);
        assertEquals("ldy #0\nclc\nadc ({z1}),y", viaGraph);
    }

    @Test
    void plus_deref_mem_carry_before_adc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, DEREF_MEM, "m1", null,
                "ldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy #0\nclc\nadc ($fe),y");
    }

    @Test
    void graph_plus_deref_mem_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, DEREF_MEM, "m1", null, M6502, TargetCpu.MOS6502);
        assertEquals("ldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy #0\nclc\nadc ($fe),y", viaGraph);
    }

    @Test
    void plus_deref_mem_y_preserves_y_and_carry_before_adc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, DEREF_MEM_Y, "m1", null,
                "sty $fd\nldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy $fd\nclc\nadc ($fe),y");
    }

    @Test
    void graph_plus_deref_mem_y_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, DEREF_MEM_Y, "m1", null, M6502, TargetCpu.MOS6502);
        assertEquals("sty $fd\nldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy $fd\nclc\nadc ($fe),y", viaGraph);
    }

    @Test
    void plus_literal_immediate() {
        // numeric literal (e.g. vbuaa=vbuaa_plus_1) → clc; adc #1
        assertAllCpus(AsmFragmentGeneratorAluOp.PLUS, CONSTANT, null, "1",
                "clc\nadc #1");
    }

    @Test
    void graph_plus_literal_immediate_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, CONSTANT, null, "1", M6502, TargetCpu.MOS6502);
        assertEquals("clc\nadc #1", viaGraph);
    }

    @Test
    void graph_plus_literal_semantic_access_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, new AsmFragmentLiteralAccess("1"), M6502, TargetCpu.MOS6502);
        assertEquals("clc\nadc #1", viaGraph);
    }

    @Test
    void graph_plus_semantic_access_with_non_clobbering_preamble_owned() {
        AsmFragmentSemanticAccess rhs = new AsmFragmentIndexedAccess(
                IDX_CONST_Y,
                "c1",
                CONSTANT,
                MEMORY,
                "m1",
                MicroOps.of(new MicroOp.Load(RegisterId.Y, Addr.abs("m1"))));
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, rhs, M6502, TargetCpu.MOS6502);
        assertEquals("ldy {m1}\nclc\nadc {c1},y", viaGraph);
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
    void graph_minus_const_sec_sbc() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, CONSTANT, "c1", null, M6502, TargetCpu.MOS6502);
        assertEquals("sec\nsbc #{c1}", viaGraph);
    }

    @Test
    void graph_minus_literal_immediate_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, CONSTANT, null, "1", M6502, TargetCpu.MOS6502);
        assertEquals("sec\nsbc #1", viaGraph);
    }

    @Test
    void graph_minus_idx_const_y_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, IDX_CONST_Y, "c1", null, M6502, TargetCpu.MOS6502);
        assertEquals("sec\nsbc {c1},y", viaGraph);
    }

    @Test
    void minus_mem_sec_sbc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, MEMORY, "m1", null,
                "sec\nsbc {m1}");
    }

    @Test
    void graph_minus_mem_sec_sbc() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, MEMORY, "m1", null, M6502, TargetCpu.MOS6502);
        assertEquals("sec\nsbc {m1}", viaGraph);
    }

    @Test
    void minus_reg_x_uses_temp_ff() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, REG_X, null, null,
                "stx $ff\nsec\nsbc $ff");
    }

    @Test
    void graph_minus_reg_x_uses_temp_ff() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, REG_X, null, null, M6502, TargetCpu.MOS6502);
        assertEquals("stx $ff\nsec\nsbc $ff", viaGraph);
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
    void graph_minus_self_lda0() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, REG_A, null, null, M6502, TargetCpu.MOS6502);
        assertEquals("lda #0", viaGraph);
    }    @Test
    void minus_deref_zp_injects_ldy0() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, DEREF_ZP, "z1", null,
                "ldy #0\nsec\nsbc ({z1}),y");
    }

    @Test
    void graph_minus_deref_zp_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, DEREF_ZP, "z1", null, M6502, TargetCpu.MOS6502);
        assertEquals("ldy #0\nsec\nsbc ({z1}),y", viaGraph);
    }

    @Test
    void minus_deref_mem_carry_before_sbc() {
        assertAllCpus(AsmFragmentGeneratorAluOp.MINUS, DEREF_MEM, "m1", null,
                "ldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy #0\nsec\nsbc ($fe),y");
    }

    @Test
    void graph_minus_deref_mem_y_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, DEREF_MEM_Y, "m1", null, M6502, TargetCpu.MOS6502);
        assertEquals("sty $fd\nldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy $fd\nsec\nsbc ($fe),y", viaGraph);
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
    void graph_band_self_noop() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.BAND, REG_A, null, null, M6502, TargetCpu.MOS6502);
        assertEquals("", viaGraph);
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
    void graph_band_idx_const_y_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.BAND, IDX_CONST_Y, "c1", null, M6502, TargetCpu.MOS6502);
        assertEquals("and {c1},y", viaGraph);
    }

    @Test
    void graph_band_idx_zp_y_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.BAND, IDX_ZP_Y, "z1", null, M6502, TargetCpu.MOS6502);
        assertEquals("and ({z1}),y", viaGraph);
    }

    @Test
    void band_deref_zp_injects_ldy0() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, DEREF_ZP, "z1", null,
                "ldy #0\nand ({z1}),y");
    }

    @Test
    void band_deref_mem_has_no_carry_setup() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BAND, DEREF_MEM, "m1", null,
                "ldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy #0\nand ($fe),y");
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
    void graph_bor_self_noop() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.BOR, REG_A, null, null, M6502, TargetCpu.MOS6502);
        assertEquals("", viaGraph);
    }

    @Test
    void bor_idx_const_x() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, IDX_CONST_X, "c1", null,
                "ora {c1},x");
    }

    @Test
    void graph_bor_idx_zp_x_owned() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.BOR, IDX_ZP_X, "z1", null, M6502, TargetCpu.MOS6502);
        assertEquals("stx $ff\nldy $ff\nora ({z1}),y", viaGraph);
    }

    @Test
    void bor_deref_zp_injects_ldy0() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, DEREF_ZP, "z1", null,
                "ldy #0\nora ({z1}),y");
    }

    @Test
    void bor_deref_mem_y_has_no_carry_setup() {
        assertAllCpus(AsmFragmentGeneratorAluOp.BOR, DEREF_MEM_Y, "m1", null,
                "sty $fd\nldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy $fd\nora ($fe),y");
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
    void graph_bxor_self_lda0() {
        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.BXOR, REG_A, null, null, M6502, TargetCpu.MOS6502);
        assertEquals("lda #0", viaGraph);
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
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_X,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, DEREF_ZP,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, DEREF_MEM,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.PLUS, DEREF_MEM_Y, "m1", null),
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
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, IDX_ZP_X,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, DEREF_ZP,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, DEREF_MEM,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, DEREF_MEM_Y, "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.MINUS, CONSTANT, null, "1"),
                // BAND
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, CONSTANT, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, MEMORY,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, ZEROPAGE, "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, REG_X,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, REG_Y,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, REG_A,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, IDX_CONST_X, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, IDX_CONST_Y, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, IDX_ZP_X,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, DEREF_ZP,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, DEREF_MEM,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BAND, DEREF_MEM_Y, "m1", null),
                // BOR
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, CONSTANT, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, MEMORY,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, ZEROPAGE, "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, REG_X,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, REG_Y,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, REG_A,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, IDX_CONST_X, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, IDX_CONST_Y, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, IDX_ZP_X,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, DEREF_ZP,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, DEREF_MEM,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BOR, DEREF_MEM_Y, "m1", null),
                // BXOR
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, CONSTANT, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, MEMORY,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, ZEROPAGE, "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, REG_X,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, REG_Y,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, REG_A,    null, null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, IDX_CONST_X, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, IDX_CONST_Y, "c1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, IDX_ZP_X,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, IDX_ZP_Y,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, DEREF_ZP,    "z1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, DEREF_MEM,   "m1", null),
                Arguments.of(AsmFragmentGeneratorAluOp.BXOR, DEREF_MEM_Y, "m1", null)
        );
    }

    @ParameterizedTest(name = "{0} {1}:{2} imm={3}")
    @MethodSource("byteAluPatterns")
    void graph_path_is_non_null_for_all_owned_families(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue) {

        String viaGraph = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, M6502, TargetCpu.MOS6502);

        assertNotNull(viaGraph,
                "graph path must return non-null for owned family " + aluOp + " " + rightLoc + ":" + rightBinding);
    }

    @ParameterizedTest(name = "{0} {1}:{2} imm={3}")
    @MethodSource("byteAluPatterns")
    void mos6502x_matches_mos6502(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue) {

        String mos6502  = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, M6502, TargetCpu.MOS6502);
        String mos6502x = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, M6502X, TargetCpu.MOS6502X);

        assertEquals(mos6502, mos6502x,
                "mos6502x should produce identical output to mos6502 (no Stage M2 byte-ALU peepholes)");
    }

    @ParameterizedTest(name = "{0} {1}:{2} imm={3}")
    @MethodSource("byteAluPatterns")
    void wdc65c02_matches_mos6502(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue) {

        String mos6502  = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, M6502, TargetCpu.MOS6502);
        String wdc65c02 = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, W65C02, TargetCpu.WDC65C02);

        assertEquals(mos6502, wdc65c02,
                "wdc65c02 byte ALU should be identical to mos6502 (STZ optimization only applies to Phase 5a zero-fills)");
    }

    // =========================================================================
    // Self-operation correctness: no CPU differences expected
    // =========================================================================

    @Test
    void self_ops_all_cpus_agree() {
        for (AsmFragmentGeneratorAluOp aluOp : AsmFragmentGeneratorAluOp.values()) {
            String mos6502  = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                    aluOp, REG_A, null, null, M6502, TargetCpu.MOS6502);
            String mos6502x = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                    aluOp, REG_A, null, null, M6502X, TargetCpu.MOS6502X);
            String wdc65c02 = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                    aluOp, REG_A, null, null, W65C02, TargetCpu.WDC65C02);
            assertNotNull(mos6502,  "graph must handle self-op " + aluOp);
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
        String plus = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.PLUS, MEMORY, "m1", null, M6502, TargetCpu.MOS6502);
        assertNotNull(plus);
        assertTrue(plus.startsWith("clc\n"), "PLUS must start with clc; got: " + plus);

        // MINUS → sec prefix
        String minus = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                AsmFragmentGeneratorAluOp.MINUS, MEMORY, "m1", null, M6502, TargetCpu.MOS6502);
        assertNotNull(minus);
        assertTrue(minus.startsWith("sec\n"), "MINUS must start with sec; got: " + minus);
    }

    @Test
    void bitwise_ops_have_no_carry_setup() {
        for (AsmFragmentGeneratorAluOp aluOp : new AsmFragmentGeneratorAluOp[]{
                AsmFragmentGeneratorAluOp.BAND,
                AsmFragmentGeneratorAluOp.BOR,
                AsmFragmentGeneratorAluOp.BXOR }) {
            String body = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                    aluOp, MEMORY, "m1", null, M6502, TargetCpu.MOS6502);
            assertNotNull(body, aluOp + " returned null");
            assertFalse(body.contains("clc"),
                    aluOp + " body should NOT contain 'clc': " + body);
            assertFalse(body.contains("sec"),
                    aluOp + " body should NOT contain 'sec': " + body);
        }
    }

    @Test
    void a_conflict_non_commutative_sequence_regression() {
        MicroOps loadLeft = MicroOps.of(new MicroOp.Load(RegisterId.A, Addr.abs("m1")));
        MicroOps seq = MicroOps.builder()
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                .addAll(loadLeft)
                .add(new MicroOp.Sec())
                .add(new MicroOp.Sbc(new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                .build();
        String asm = M6502.lowerAll(seq).toAsmBody();
        assertEquals("sta $ff\nlda {m1}\nsec\nsbc $ff", asm);
    }

    @Test
    void carry_setup_is_immediately_before_carry_alu_in_graph() {
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.PLUS, MEMORY, "m1", null, M6502, TargetCpu.MOS6502),
                "clc", "adc");
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.MINUS, CONSTANT, "c1", null, M6502, TargetCpu.MOS6502),
                "sec", "sbc");
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.PLUS, DEREF_ZP, "z1", null, M6502, TargetCpu.MOS6502),
                "clc", "adc");
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.PLUS, DEREF_MEM, "m1", null, M6502, TargetCpu.MOS6502),
                "clc", "adc");
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.MINUS, DEREF_MEM_Y, "m1", null, M6502, TargetCpu.MOS6502),
                "sec", "sbc");
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_X, "z1", null, M6502, TargetCpu.MOS6502),
                "clc", "adc");
        // Extended: cover remaining indexed forms
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.PLUS, IDX_CONST_X, "c1", null, M6502, TargetCpu.MOS6502),
                "clc", "adc");
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.PLUS, IDX_CONST_Y, "c1", null, M6502, TargetCpu.MOS6502),
                "clc", "adc");
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.PLUS, IDX_ZP_Y, "z1", null, M6502, TargetCpu.MOS6502),
                "clc", "adc");
        // REG_X / REG_Y scratch path
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.PLUS, REG_X, null, null, M6502, TargetCpu.MOS6502),
                "clc", "adc");
        assertCarryImmediatelyBeforeAlu(
                AsmFragmentTableGenerator.generateByteAluBodyViaGraph(AsmFragmentGeneratorAluOp.MINUS, REG_Y, null, null, M6502, TargetCpu.MOS6502),
                "sec", "sbc");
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

        String mos6502  = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, M6502, TargetCpu.MOS6502);
        String mos6502x = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, M6502X, TargetCpu.MOS6502X);
        String wdc65c02 = AsmFragmentTableGenerator.generateByteAluBodyViaGraph(
                aluOp, rightLoc, rightBinding, immediateValue, W65C02, TargetCpu.WDC65C02);

        assertEquals(expectedBody, mos6502,
                "mos6502 body for " + aluOp + " " + rightLoc + ":" + rightBinding);
        assertEquals(mos6502, mos6502x,
                "mos6502x should match mos6502 (no byte-ALU peepholes)");
        assertEquals(mos6502, wdc65c02,
                "wdc65c02 should match mos6502 for byte ALU (no STZ applicable)");
    }

    private static void assertCarryImmediatelyBeforeAlu(String body, String carryInstr, String aluInstr) {
        assertNotNull(body);
        String[] lines = body.split("\\n");
        int aluIdx = -1;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].startsWith(aluInstr + " ")) {
                aluIdx = i;
                break;
            }
        }
        assertTrue(aluIdx > 0, "Expected " + aluInstr + " line in body: " + body);
        assertEquals(carryInstr, lines[aluIdx - 1],
                "Carry setup must appear immediately before " + aluInstr + " in body: " + body);
    }
}

