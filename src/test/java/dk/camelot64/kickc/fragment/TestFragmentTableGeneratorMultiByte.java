package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 5b: multi-byte ALU operation fragment tests (word / tword / dword).
 * <p>
 * Covers PLUS, MINUS, BAND, BOR, BXOR for all three widths (2, 3, 4 bytes),
 * signed and unsigned variants, memory and zeropage destinations/sources, and
 * constant right operands.
 * <p>
 * Pattern rules (table-driven by {@link dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorAluOp}):
 * <ul>
 *   <li>Carry-chain ops (PLUS/MINUS): carry setup emitted after first {@code lda} (byte 0).</li>
 *   <li>Bitwise ops (AND/OR/XOR): no carry setup; each byte operated independently.</li>
 *   <li>Constant right operand: uses {@code #<{c}}, {@code #>{c}}, {@code #<{c}>>$10}, {@code #>{c}>>$10}.</li>
 * </ul>
 * <p>
 * See [FRAG-MULTIBYTE-TABLES] Table D in fragment.md.
 */
public class TestFragmentTableGeneratorMultiByte {

    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    // ========================================================
    // WORD (2-byte) — PLUS
    // ========================================================

    @Test
    public void testWordPlusMemMem() {
        assertGenerates("vwum1=vwum1_plus_vwum2",
                "lda {m1}\nclc\nadc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nadc {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testWordPlusMemConst() {
        assertGenerates("vwum1=vwum1_plus_vwuc1",
                "lda {m1}\nclc\nadc #<{c1}\nsta {m1}\n" +
                "lda {m1}+1\nadc #>{c1}\nsta {m1}+1");
    }

    @Test
    public void testWordPlusZpZp() {
        assertGenerates("vwuz1=vwuz1_plus_vwuz2",
                "lda {z1}\nclc\nadc {z2}\nsta {z1}\n" +
                "lda {z1}+1\nadc {z2}+1\nsta {z1}+1");
    }

    @Test
    public void testWordPlusZpConst() {
        assertGenerates("vwuz1=vwuz1_plus_vwuc1",
                "lda {z1}\nclc\nadc #<{c1}\nsta {z1}\n" +
                "lda {z1}+1\nadc #>{c1}\nsta {z1}+1");
    }

    // ========================================================
    // WORD (2-byte) — MINUS
    // ========================================================

    @Test
    public void testWordMinusMemMem() {
        assertGenerates("vwum1=vwum1_minus_vwum2",
                "lda {m1}\nsec\nsbc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nsbc {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testWordMinusMemConst() {
        assertGenerates("vwum1=vwum1_minus_vwuc1",
                "lda {m1}\nsec\nsbc #<{c1}\nsta {m1}\n" +
                "lda {m1}+1\nsbc #>{c1}\nsta {m1}+1");
    }

    // ========================================================
    // WORD (2-byte) — Bitwise (BAND / BOR / BXOR)
    // ========================================================

    @Test
    public void testWordBandMemMem() {
        assertGenerates("vwum1=vwum1_band_vwum2",
                "lda {m1}\nand {m2}\nsta {m1}\n" +
                "lda {m1}+1\nand {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testWordBorMemMem() {
        assertGenerates("vwum1=vwum1_bor_vwum2",
                "lda {m1}\nora {m2}\nsta {m1}\n" +
                "lda {m1}+1\nora {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testWordBxorMemMem() {
        assertGenerates("vwum1=vwum1_bxor_vwum2",
                "lda {m1}\neor {m2}\nsta {m1}\n" +
                "lda {m1}+1\neor {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testWordBandMemConst() {
        assertGenerates("vwum1=vwum1_band_vwuc1",
                "lda {m1}\nand #<{c1}\nsta {m1}\n" +
                "lda {m1}+1\nand #>{c1}\nsta {m1}+1");
    }

    // ========================================================
    // WORD (2-byte) — Signed variants (identical ASM)
    // ========================================================

    @Test
    public void testSignedWordPlusMemMem() {
        // Signed dst — two's complement, same byte pattern as unsigned
        assertGenerates("vwsm1=vwsm1_plus_vwsm2",
                "lda {m1}\nclc\nadc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nadc {m2}+1\nsta {m1}+1");
    }

    @Test
    public void testSignedWordMinusMemMem() {
        assertGenerates("vwsm1=vwsm1_minus_vwsm2",
                "lda {m1}\nsec\nsbc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nsbc {m2}+1\nsta {m1}+1");
    }

    // ========================================================
    // TWORD (3-byte) — PLUS
    // ========================================================

    @Test
    public void testTwordPlusMemMem() {
        assertGenerates("vtum1=vtum1_plus_vtum2",
                "lda {m1}\nclc\nadc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nadc {m2}+1\nsta {m1}+1\n" +
                "lda {m1}+2\nadc {m2}+2\nsta {m1}+2");
    }

    @Test
    public void testTwordPlusMemConst() {
        assertGenerates("vtum1=vtum1_plus_vtuc1",
                "lda {m1}\nclc\nadc #<{c1}\nsta {m1}\n" +
                "lda {m1}+1\nadc #>{c1}\nsta {m1}+1\n" +
                "lda {m1}+2\nadc #<{c1}>>$10\nsta {m1}+2");
    }

    @Test
    public void testTwordMinusMemMem() {
        assertGenerates("vtum1=vtum1_minus_vtum2",
                "lda {m1}\nsec\nsbc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nsbc {m2}+1\nsta {m1}+1\n" +
                "lda {m1}+2\nsbc {m2}+2\nsta {m1}+2");
    }

    @Test
    public void testTwordBandMemMem() {
        assertGenerates("vtum1=vtum1_band_vtum2",
                "lda {m1}\nand {m2}\nsta {m1}\n" +
                "lda {m1}+1\nand {m2}+1\nsta {m1}+1\n" +
                "lda {m1}+2\nand {m2}+2\nsta {m1}+2");
    }

    @Test
    public void testTwordBorMemConst() {
        assertGenerates("vtum1=vtum1_bor_vtuc1",
                "lda {m1}\nora #<{c1}\nsta {m1}\n" +
                "lda {m1}+1\nora #>{c1}\nsta {m1}+1\n" +
                "lda {m1}+2\nora #<{c1}>>$10\nsta {m1}+2");
    }

    @Test
    public void testSignedTwordPlusMemMem() {
        assertGenerates("vtsm1=vtsm1_plus_vtsm2",
                "lda {m1}\nclc\nadc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nadc {m2}+1\nsta {m1}+1\n" +
                "lda {m1}+2\nadc {m2}+2\nsta {m1}+2");
    }

    // ========================================================
    // DWORD (4-byte) — PLUS
    // ========================================================

    @Test
    public void testDwordPlusMemMem() {
        assertGenerates("vdum1=vdum1_plus_vdum2",
                "lda {m1}\nclc\nadc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nadc {m2}+1\nsta {m1}+1\n" +
                "lda {m1}+2\nadc {m2}+2\nsta {m1}+2\n" +
                "lda {m1}+3\nadc {m2}+3\nsta {m1}+3");
    }

    @Test
    public void testDwordPlusMemConst() {
        assertGenerates("vdum1=vdum1_plus_vduc1",
                "lda {m1}\nclc\nadc #<{c1}\nsta {m1}\n" +
                "lda {m1}+1\nadc #>{c1}\nsta {m1}+1\n" +
                "lda {m1}+2\nadc #<{c1}>>$10\nsta {m1}+2\n" +
                "lda {m1}+3\nadc #>{c1}>>$10\nsta {m1}+3");
    }

    @Test
    public void testDwordMinusMemMem() {
        assertGenerates("vdum1=vdum1_minus_vdum2",
                "lda {m1}\nsec\nsbc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nsbc {m2}+1\nsta {m1}+1\n" +
                "lda {m1}+2\nsbc {m2}+2\nsta {m1}+2\n" +
                "lda {m1}+3\nsbc {m2}+3\nsta {m1}+3");
    }

    @Test
    public void testDwordBxorMemConst() {
        assertGenerates("vdum1=vdum1_bxor_vduc1",
                "lda {m1}\neor #<{c1}\nsta {m1}\n" +
                "lda {m1}+1\neor #>{c1}\nsta {m1}+1\n" +
                "lda {m1}+2\neor #<{c1}>>$10\nsta {m1}+2\n" +
                "lda {m1}+3\neor #>{c1}>>$10\nsta {m1}+3");
    }

    @Test
    public void testSignedDwordPlusMemMem() {
        // Signed dword — two's complement, identical bytes
        assertGenerates("vdsm1=vdsm1_plus_vdsm2",
                "lda {m1}\nclc\nadc {m2}\nsta {m1}\n" +
                "lda {m1}+1\nadc {m2}+1\nsta {m1}+1\n" +
                "lda {m1}+2\nadc {m2}+2\nsta {m1}+2\n" +
                "lda {m1}+3\nadc {m2}+3\nsta {m1}+3");
    }

    // ========================================================
    // Zeropage + mixed-location ALU
    // ========================================================

    @Test
    public void testDwordPlusZpZp() {
        assertGenerates("vduz1=vduz1_plus_vduz2",
                "lda {z1}\nclc\nadc {z2}\nsta {z1}\n" +
                "lda {z1}+1\nadc {z2}+1\nsta {z1}+1\n" +
                "lda {z1}+2\nadc {z2}+2\nsta {z1}+2\n" +
                "lda {z1}+3\nadc {z2}+3\nsta {z1}+3");
    }

    @Test
    public void testWordPlusMemZp() {
        // Destination mem, right operand zp
        assertGenerates("vwum1=vwum1_plus_vwuz2",
                "lda {m1}\nclc\nadc {z2}\nsta {m1}\n" +
                "lda {m1}+1\nadc {z2}+1\nsta {m1}+1");
    }

    // ========================================================
    // Non-commutative: different dst and left operand slots
    // ========================================================

    @Test
    public void testWordPlusDifferentSlots() {
        // dst=m1, left=m2, right=m3 — all different slots
        assertGenerates("vwum1=vwum2_plus_vwum3",
                "lda {m2}\nclc\nadc {m3}\nsta {m1}\n" +
                "lda {m2}+1\nadc {m3}+1\nsta {m1}+1");
    }

    @Test
    public void testTwordMinusDifferentSlots() {
        assertGenerates("vtum1=vtum2_minus_vtum3",
                "lda {m2}\nsec\nsbc {m3}\nsta {m1}\n" +
                "lda {m2}+1\nsbc {m3}+1\nsta {m1}+1\n" +
                "lda {m2}+2\nsbc {m3}+2\nsta {m1}+2");
    }

    // ========================================================
    // WORD (2-byte) — Shifts
    // ========================================================

    @Test
    public void testWordLeftShiftMem() {
        // asl lo, rol hi
        assertGenerates("vwum1=vwum1_rol_1",
                "asl {m1}\nrol {m1}+1");
    }

    @Test
    public void testWordRightShiftUnsignedMem() {
        // lsr hi, ror lo
        assertGenerates("vwum1=vwum1_ror_1",
                "lsr {m1}+1\nror {m1}");
    }

    @Test
    public void testWordRightShiftSignedMem() {
        // lda hi; cmp #$80 (set carry from sign); ror hi; ror lo
        assertGenerates("vwsm1=vwsm1_ror_1",
                "lda {m1}+1\ncmp #$80\nror {m1}+1\nror {m1}");
    }

    @Test
    public void testWordLeftShiftZp() {
        assertGenerates("vwuz1=vwuz1_rol_1",
                "asl {z1}\nrol {z1}+1");
    }

    @Test
    public void testWordRightShiftUnsignedZp() {
        assertGenerates("vwuz1=vwuz1_ror_1",
                "lsr {z1}+1\nror {z1}");
    }

    @Test
    public void testWordRightShiftSignedZp() {
        assertGenerates("vwsz1=vwsz1_ror_1",
                "lda {z1}+1\ncmp #$80\nror {z1}+1\nror {z1}");
    }

    // ========================================================
    // TWORD (3-byte) — Shifts
    // ========================================================

    @Test
    public void testTwordLeftShiftMem() {
        assertGenerates("vtum1=vtum1_rol_1",
                "asl {m1}\nrol {m1}+1\nrol {m1}+2");
    }

    @Test
    public void testTwordRightShiftUnsignedMem() {
        assertGenerates("vtum1=vtum1_ror_1",
                "lsr {m1}+2\nror {m1}+1\nror {m1}");
    }

    @Test
    public void testTwordRightShiftSignedMem() {
        assertGenerates("vtsm1=vtsm1_ror_1",
                "lda {m1}+2\ncmp #$80\nror {m1}+2\nror {m1}+1\nror {m1}");
    }

    // ========================================================
    // DWORD (4-byte) — Shifts
    // ========================================================

    @Test
    public void testDwordLeftShiftMem() {
        assertGenerates("vdum1=vdum1_rol_1",
                "asl {m1}\nrol {m1}+1\nrol {m1}+2\nrol {m1}+3");
    }

    @Test
    public void testDwordRightShiftUnsignedMem() {
        assertGenerates("vdum1=vdum1_ror_1",
                "lsr {m1}+3\nror {m1}+2\nror {m1}+1\nror {m1}");
    }

    @Test
    public void testDwordRightShiftSignedMem() {
        assertGenerates("vdsm1=vdsm1_ror_1",
                "lda {m1}+3\ncmp #$80\nror {m1}+3\nror {m1}+2\nror {m1}+1\nror {m1}");
    }

    @Test
    public void testSignedDwordLeftShiftIsSameAsUnsigned() {
        // Left shift is identical for signed and unsigned (no sign-bit preservation needed)
        assertGenerates("vdsm1=vdsm1_rol_1",
                "asl {m1}\nrol {m1}+1\nrol {m1}+2\nrol {m1}+3");
    }

    // ========================================================
    // WORD (2-byte) — Increment / Decrement
    // ========================================================

    @Test
    public void testWordIncrementMem() {
        // inc lo; bne !e+; inc hi; !e:
        assertGenerates("vwum1=_inc_vwum1",
                "inc {m1}\nbne !e+\ninc {m1}+1\n!e:");
    }

    @Test
    public void testWordDecrementMem() {
        // lda lo; bne !a+; dec hi; !a:; dec lo
        assertGenerates("vwum1=_dec_vwum1",
                "lda {m1}\nbne !a+\ndec {m1}+1\n!a:\ndec {m1}");
    }

    @Test
    public void testWordIncrementZp() {
        assertGenerates("vwuz1=_inc_vwuz1",
                "inc {z1}\nbne !e+\ninc {z1}+1\n!e:");
    }

    @Test
    public void testWordDecrementZp() {
        assertGenerates("vwuz1=_dec_vwuz1",
                "lda {z1}\nbne !a+\ndec {z1}+1\n!a:\ndec {z1}");
    }

    @Test
    public void testSignedWordIncrementMem() {
        // Signed — two's complement, identical byte pattern
        assertGenerates("vwsm1=_inc_vwsm1",
                "inc {m1}\nbne !e+\ninc {m1}+1\n!e:");
    }

    // ========================================================
    // TWORD (3-byte) — Increment / Decrement
    // ========================================================

    @Test
    public void testTwordIncrementMem() {
        // inc b0; bne !e+; inc b1; bne !e+; inc b2; !e:
        assertGenerates("vtum1=_inc_vtum1",
                "inc {m1}\nbne !e+\ninc {m1}+1\nbne !e+\ninc {m1}+2\n!e:");
    }

    @Test
    public void testTwordDecrementMem() {
        // lda b0; bne !a+; lda b1; bne !b+; dec b2; !b:; dec b1; !a:; dec b0
        assertGenerates("vtum1=_dec_vtum1",
                "lda {m1}\nbne !a+\nlda {m1}+1\nbne !b+\ndec {m1}+2\n!b:\ndec {m1}+1\n!a:\ndec {m1}");
    }

    // ========================================================
    // DWORD (4-byte) — Increment / Decrement
    // ========================================================

    @Test
    public void testDwordIncrementMem() {
        // inc b0; bne !e+; inc b1; bne !e+; inc b2; bne !e+; inc b3; !e:
        assertGenerates("vdum1=_inc_vdum1",
                "inc {m1}\nbne !e+\ninc {m1}+1\nbne !e+\ninc {m1}+2\nbne !e+\ninc {m1}+3\n!e:");
    }

    @Test
    public void testDwordDecrementMem() {
        // lda b0; bne !a+; lda b1; bne !b+; lda b2; bne !c+; dec b3; !c:; dec b2; !b:; dec b1; !a:; dec b0
        assertGenerates("vdum1=_dec_vdum1",
                "lda {m1}\nbne !a+\nlda {m1}+1\nbne !b+\nlda {m1}+2\nbne !c+\n" +
                "dec {m1}+3\n!c:\ndec {m1}+2\n!b:\ndec {m1}+1\n!a:\ndec {m1}");
    }

    @Test
    public void testSignedDwordIncrementMem() {
        assertGenerates("vdsm1=_inc_vdsm1",
                "inc {m1}\nbne !e+\ninc {m1}+1\nbne !e+\ninc {m1}+2\nbne !e+\ninc {m1}+3\n!e:");
    }

    // ========================================================
    // WORD (2-byte) — Comparisons (EQ / NEQ / LT / GE)
    // ========================================================

    @Test
    public void testWordEqMemMem() {
        // lo→hi: bne !+ on intermediate, beq {la1} on final, !: at end
        assertGenerates("vwum1_eq_vwum2_then_la1",
                "lda {m1}\ncmp {m2}\nbne !+\nlda {m1}+1\ncmp {m2}+1\nbeq {la1}\n!:");
    }

    @Test
    public void testWordNeqMemMem() {
        // hi→lo: bne {la1} every byte
        assertGenerates("vwum1_neq_vwum2_then_la1",
                "lda {m1}+1\ncmp {m2}+1\nbne {la1}\nlda {m1}\ncmp {m2}\nbne {la1}");
    }

    @Test
    public void testWordLtMemMem() {
        // hi→lo: bcc {la1}; bne !+ on intermediate, bcc {la1} on final, !:
        assertGenerates("vwum1_lt_vwum2_then_la1",
                "lda {m1}+1\ncmp {m2}+1\nbcc {la1}\nbne !+\nlda {m1}\ncmp {m2}\nbcc {la1}\n!:");
    }

    @Test
    public void testWordGeMemMem() {
        // hi→lo: bcc !+; bne {la1} on intermediate, bcs {la1} on final, !:
        assertGenerates("vwum1_ge_vwum2_then_la1",
                "lda {m1}+1\ncmp {m2}+1\nbcc !+\nbne {la1}\nlda {m1}\ncmp {m2}\nbcs {la1}\n!:");
    }

    @Test
    public void testWordLtMemConst() {
        assertGenerates("vwum1_lt_vwuc1_then_la1",
                "lda {m1}+1\ncmp #>{c1}\nbcc {la1}\nbne !+\nlda {m1}\ncmp #<{c1}\nbcc {la1}\n!:");
    }

    @Test
    public void testWordGeMemConst() {
        assertGenerates("vwum1_ge_vwuc1_then_la1",
                "lda {m1}+1\ncmp #>{c1}\nbcc !+\nbne {la1}\nlda {m1}\ncmp #<{c1}\nbcs {la1}\n!:");
    }

    @Test
    public void testWordEqZpZp() {
        assertGenerates("vwuz1_eq_vwuz2_then_la1",
                "lda {z1}\ncmp {z2}\nbne !+\nlda {z1}+1\ncmp {z2}+1\nbeq {la1}\n!:");
    }

    @Test
    public void testSignedWordEqMemMem() {
        // Signed EQ — identical bit pattern check, same as unsigned
        assertGenerates("vwsm1_eq_vwsm2_then_la1",
                "lda {m1}\ncmp {m2}\nbne !+\nlda {m1}+1\ncmp {m2}+1\nbeq {la1}\n!:");
    }

    @Test
    public void testSignedWordNeqMemMem() {
        assertGenerates("vwsm1_neq_vwsm2_then_la1",
                "lda {m1}+1\ncmp {m2}+1\nbne {la1}\nlda {m1}\ncmp {m2}\nbne {la1}");
    }

    // ========================================================
    // TWORD (3-byte) — Comparisons
    // ========================================================

    @Test
    public void testTwordEqMemMem() {
        assertGenerates("vtum1_eq_vtum2_then_la1",
                "lda {m1}\ncmp {m2}\nbne !+\n" +
                "lda {m1}+1\ncmp {m2}+1\nbne !+\n" +
                "lda {m1}+2\ncmp {m2}+2\nbeq {la1}\n!:");
    }

    @Test
    public void testTwordNeqMemMem() {
        assertGenerates("vtum1_neq_vtum2_then_la1",
                "lda {m1}+2\ncmp {m2}+2\nbne {la1}\n" +
                "lda {m1}+1\ncmp {m2}+1\nbne {la1}\n" +
                "lda {m1}\ncmp {m2}\nbne {la1}");
    }

    @Test
    public void testTwordLtMemMem() {
        assertGenerates("vtum1_lt_vtum2_then_la1",
                "lda {m1}+2\ncmp {m2}+2\nbcc {la1}\nbne !+\n" +
                "lda {m1}+1\ncmp {m2}+1\nbcc {la1}\nbne !+\n" +
                "lda {m1}\ncmp {m2}\nbcc {la1}\n!:");
    }

    // ========================================================
    // DWORD (4-byte) — Comparisons
    // ========================================================

    @Test
    public void testDwordEqMemMem() {
        assertGenerates("vdum1_eq_vdum2_then_la1",
                "lda {m1}\ncmp {m2}\nbne !+\n" +
                "lda {m1}+1\ncmp {m2}+1\nbne !+\n" +
                "lda {m1}+2\ncmp {m2}+2\nbne !+\n" +
                "lda {m1}+3\ncmp {m2}+3\nbeq {la1}\n!:");
    }

    @Test
    public void testDwordNeqMemMem() {
        assertGenerates("vdum1_neq_vdum2_then_la1",
                "lda {m1}+3\ncmp {m2}+3\nbne {la1}\n" +
                "lda {m1}+2\ncmp {m2}+2\nbne {la1}\n" +
                "lda {m1}+1\ncmp {m2}+1\nbne {la1}\n" +
                "lda {m1}\ncmp {m2}\nbne {la1}");
    }

    @Test
    public void testDwordLtMemMem() {
        assertGenerates("vdum1_lt_vdum2_then_la1",
                "lda {m1}+3\ncmp {m2}+3\nbcc {la1}\nbne !+\n" +
                "lda {m1}+2\ncmp {m2}+2\nbcc {la1}\nbne !+\n" +
                "lda {m1}+1\ncmp {m2}+1\nbcc {la1}\nbne !+\n" +
                "lda {m1}\ncmp {m2}\nbcc {la1}\n!:");
    }

    @Test
    public void testDwordGeMemMem() {
        assertGenerates("vdum1_ge_vdum2_then_la1",
                "lda {m1}+3\ncmp {m2}+3\nbcc !+\nbne {la1}\n" +
                "lda {m1}+2\ncmp {m2}+2\nbcc !+\nbne {la1}\n" +
                "lda {m1}+1\ncmp {m2}+1\nbcc !+\nbne {la1}\n" +
                "lda {m1}\ncmp {m2}\nbcs {la1}\n!:");
    }

    // ========================================================
    // Helpers
    // ========================================================

    private void assertGenerates(String signature, String expectedBody) {
        String generated = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedBody, generated, "Mismatch for: " + signature);
    }
}




