package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Phase 3a equivalence tests: compare→bool materialisation.
 * <p>
 * For every in-scope Phase 3a fragment, verifies that the micro-op-driven
 * table generator produces byte-for-byte identical output to the hand-written
 * {@code .asm} file.
 * <p>
 * Scope:
 * <ul>
 *   <li>Unsigned A left: {@code vboaa=vbuaa_OP_vbuc1}, {@code vboaa=vbuaa_neq_vbum1}</li>
 *   <li>Unsigned X left: {@code vboaa=vbuxx_OP_vbuc1}</li>
 *   <li>Unsigned Y left: {@code vboaa=vbuyy_OP_vbuc1}</li>
 *   <li>Signed A left: {@code vboaa=vbsaa_OP_vbsc1}</li>
 *   <li>Reversed EOR: {@code vboaa=pvom1_neq_vbuaa}</li>
 * </ul>
 * <p>
 * Indexed / indirect LHS patterns are deferred to the indexed/indirect generator.
 * <p>
 * See [FRAG-VALIDATION] Phase 3a.
 */
@ExtendWith(TimingExtension.class)
public class TestFragmentTableGeneratorCompareBool {

    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    private static void assertGenerates(String signature, String expected) {
        String actual = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expected, actual, "Signature: " + signature);
    }

    private static void assertMatchesDiskFragment(String signature) {
        String expected = FragmentTestHelper.loadFragmentBody(
                FragmentTestHelper.MOS6502_COMMON_DIR, signature);
        assertNotNull(expected, ".asm file not found for signature: " + signature);
        String actual = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expected, actual, "Signature: " + signature);
    }

    // =========================================================================
    // Unsigned A left × constant right
    // =========================================================================

    @Test
    void unsigned_a_eq_const() {
        assertMatchesDiskFragment("vboaa=vbuaa_eq_vbuc1");
    }

    @Test
    void unsigned_a_neq_const() {
        assertMatchesDiskFragment("vboaa=vbuaa_neq_vbuc1");
    }

    @Test
    void unsigned_a_lt_const() {
        assertMatchesDiskFragment("vboaa=vbuaa_lt_vbuc1");
    }

    @Test
    void unsigned_a_ge_const() {
        assertMatchesDiskFragment("vboaa=vbuaa_ge_vbuc1");
    }

    @Test
    void unsigned_a_gt_const() {
        assertMatchesDiskFragment("vboaa=vbuaa_gt_vbuc1");
    }

    // =========================================================================
    // Unsigned A left × memory right
    // =========================================================================

    @Test
    void unsigned_a_neq_mem() {
        assertMatchesDiskFragment("vboaa=vbuaa_neq_vbum1");
    }

    /** A EQ memory — no .asm golden; verify inline. */
    @Test
    void unsigned_a_eq_mem() {
        assertGenerates("vboaa=vbuaa_eq_vbum1",
                "eor {m1}\nbeq !+\nlda #1\n!:\neor #1");
    }

    /** A EQ zero-page — no .asm golden; verify inline. */
    @Test
    void unsigned_a_eq_zp() {
        assertGenerates("vboaa=vbuaa_eq_vbuz1",
                "eor {z1}\nbeq !+\nlda #1\n!:\neor #1");
    }

    // =========================================================================
    // Unsigned X left × constant right
    // =========================================================================

    @Test
    void unsigned_x_eq_const() {
        assertMatchesDiskFragment("vboaa=vbuxx_eq_vbuc1");
    }

    @Test
    void unsigned_x_neq_const() {
        assertMatchesDiskFragment("vboaa=vbuxx_neq_vbuc1");
    }

    @Test
    void unsigned_x_lt_const() {
        assertMatchesDiskFragment("vboaa=vbuxx_lt_vbuc1");
    }

    // =========================================================================
    // Unsigned Y left × constant right
    // =========================================================================

    @Test
    void unsigned_y_eq_const() {
        assertMatchesDiskFragment("vboaa=vbuyy_eq_vbuc1");
    }

    @Test
    void unsigned_y_neq_const() {
        assertMatchesDiskFragment("vboaa=vbuyy_neq_vbuc1");
    }

    @Test
    void unsigned_y_lt_const() {
        assertMatchesDiskFragment("vboaa=vbuyy_lt_vbuc1");
    }

    // =========================================================================
    // Signed A left × signed constant right
    // =========================================================================

    @Test
    void signed_a_eq_const() {
        assertMatchesDiskFragment("vboaa=vbsaa_eq_vbsc1");
    }

    @Test
    void signed_a_lt_const() {
        assertMatchesDiskFragment("vboaa=vbsaa_lt_vbsc1");
    }

    @Test
    void signed_a_gt_const() {
        assertMatchesDiskFragment("vboaa=vbsaa_gt_vbsc1");
    }

    // =========================================================================
    // Reversed EOR: memory/pointer left, A right
    // =========================================================================

    @Test
    void reversed_pvom1_neq_vbuaa() {
        assertMatchesDiskFragment("vboaa=pvom1_neq_vbuaa");
    }

    // =========================================================================
    // Cross-CPU: mos6502 == mos6502x == wdc65c02 for compare→bool
    // =========================================================================

    @Test
    void all_cpus_match_for_non_ge_patterns() {
        // These patterns do not contain an unconditional jmp, so all three CPU
        // variants should produce identical output.
        String[] signatures = {
                "vboaa=vbuaa_eq_vbuc1",
                "vboaa=vbuaa_neq_vbuc1",
                "vboaa=vbuaa_lt_vbuc1",
                "vboaa=vbuaa_gt_vbuc1",
                "vboaa=vbuxx_eq_vbuc1",
                "vboaa=vbuxx_lt_vbuc1",
                "vboaa=vbuyy_neq_vbuc1",
                "vboaa=vbsaa_lt_vbsc1",
                "vboaa=vbsaa_gt_vbsc1",
        };
        for (String sig : signatures) {
            String mos   = FragmentTestHelper.generateFromTable(sig, TargetCpu.MOS6502);
            String mosx  = FragmentTestHelper.generateFromTable(sig, TargetCpu.MOS6502X);
            String wdc   = FragmentTestHelper.generateFromTable(sig, TargetCpu.WDC65C02);
            assertNotNull(mos,  sig + ": mos6502 returned null");
            assertEquals(mos, mosx, sig + ": mos6502x should match mos6502");
            assertEquals(mos, wdc,  sig + ": wdc65c02 should match mos6502");
        }
    }

    /**
     * GE bool uses an unconditional jump: WDC65C02 emits {@code bra} instead of
     * {@code jmp} (2 bytes vs 3 bytes).  Verify the mos6502 golden matches the
     * disk fragment and the wdc65c02 variant differs only in that one instruction.
     */
    @Test
    void ge_bool_wdc65c02_uses_bra() {
        String mos = FragmentTestHelper.generateFromTable("vboaa=vbuaa_ge_vbuc1", TargetCpu.MOS6502);
        String wdc = FragmentTestHelper.generateFromTable("vboaa=vbuaa_ge_vbuc1", TargetCpu.WDC65C02);
        assertNotNull(mos, "mos6502 returned null for vboaa=vbuaa_ge_vbuc1");
        assertNotNull(wdc, "wdc65c02 returned null for vboaa=vbuaa_ge_vbuc1");
        assertEquals(mos.replace("jmp !e+", "bra !e+"), wdc,
                "wdc65c02 GE bool should differ only in jmp→bra");
    }
}


