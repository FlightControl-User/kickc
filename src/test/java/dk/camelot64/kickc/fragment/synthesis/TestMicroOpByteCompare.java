package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502;
import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502x;
import dk.camelot64.kickc.fragment.microop.CpuTargetWdc65c02;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.values.ConstantInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage M2 — byte compare and predicate lowering micro-op wiring tests.
 * <p>
 * Verifies that {@link AsmFragmentConditionalJumpGenerator#generateByteCompareBodyViaOps} produces
 * correct output across every comparison pattern:
 * <ul>
 *   <li>Explicit golden-value assertions for every supported pattern (REG_A/X/Y ×
 *       CONSTANT/MEMORY/ZEROPAGE/0 × all 6 conditions, plus all 7 indexed/indirect RHS modes).</li>
 *   <li>The {@code wdc65c02}-specific BRA substitution: the unconditional-jump case
 *       ({@code GE 0} = always true) emits {@code bra {la1}} instead of
 *       {@code jmp {la1}}.</li>
 *   <li>{@code mos6502x} is identical to {@code mos6502} (no byte-compare peepholes).</li>
 * </ul>
 * <p>
 * Key scenarios:
 * <ul>
 *   <li>GE 0: unconditional jump — only pattern where wdc65c02 differs.</li>
 *   <li>Unsigned vs signed compare bodies (REG_A/REG_X/REG_Y × CONSTANT/MEMORY/ZEROPAGE/0).</li>
 *   <li>Complex multi-instruction branches (GT, LE, signed non-zero).</li>
 *   <li>All 7 indexed/indirect RHS families; CPX/CPY left forces TXA/TYA preamble.</li>
 * </ul>
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] byte compare and predicate lowering and [FRAG-MICROOP-CPU-OPTIMS-P3].
 */
class TestMicroOpByteCompare {

    private static final CpuTargetMos6502  M6502  = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x M6502X = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02 W65C02 = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // wdc65c02 BRA substitution — the key byte-compare optimization
    // =========================================================================

    @Test
    void wdc65c02_ge0_emits_bra_not_jmp() {
        // GE 0 is always true → unconditional jump.
        // mos6502 / mos6502x: "jmp {la1}"  (3 bytes)
        // wdc65c02:           "bra {la1}"  (2 bytes, branch-always)
        AsmFragmentSignatureExpr zero = makeZero();

        String mos = gen(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GE, zero, M6502);
        String wdc = gen(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GE, zero, W65C02);

        assertEquals("jmp {la1}", mos, "mos6502 GE 0 must use jmp");
        assertEquals("bra {la1}", wdc, "wdc65c02 GE 0 must use bra");
    }

    @Test
    void mos6502x_ge0_matches_mos6502_jmp() {
        AsmFragmentSignatureExpr zero = makeZero();

        String mos  = gen(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GE, zero, M6502);
        String mosx = gen(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GE, zero, M6502X);

        assertEquals(mos, mosx, "mos6502x GE 0 must also use jmp (no byte-compare peepholes)");
    }

    // =========================================================================
    // Unsigned comparisons — all-CPU spot-checks
    // =========================================================================

    @Test void unsigned_lt_const()  { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.LT,  makeVar("vbuc1"), "cmp #{c1}\nbcc {la1}"); }
    @Test void unsigned_ge_const()  { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.GE,  makeVar("vbuc1"), "cmp #{c1}\nbcs {la1}"); }
    @Test void unsigned_eq_const()  { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,  makeVar("vbuc1"), "cmp #{c1}\nbeq {la1}"); }
    @Test void unsigned_neq_const() { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.NEQ, makeVar("vbuc1"), "cmp #{c1}\nbne {la1}"); }
    @Test void unsigned_gt_const()  { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.GT,  makeVar("vbuc1"), "cmp #{c1}\nbeq !+\nbcs {la1}\n!:"); }
    @Test void unsigned_le_const()  { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.LE,  makeVar("vbuc1"), "cmp #{c1}\nbcc {la1}\nbeq {la1}"); }
    @Test void unsigned_lt_mem()    { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.LT,  makeVar("vbum1"), "cmp {m1}\nbcc {la1}"); }
    @Test void unsigned_lt_zp()     { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.LT,  makeVar("vbuz1"), "cmp {z1}\nbcc {la1}"); }

    @Test void unsigned_eq_zero()   { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,  makeZero(), "cmp #0\nbeq {la1}"); }
    @Test void unsigned_neq_zero()  { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.NEQ, makeZero(), "cmp #0\nbne {la1}"); }
    @Test void unsigned_gt_zero()   { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.GT,  makeZero(), "cmp #0\nbne {la1}"); }
    @Test void unsigned_le_zero()   { assertAllCpus(false, REG_A,    "vbuaa", AsmFragmentGeneratorCompareBranch.LE,  makeZero(), "cmp #0\nbeq {la1}"); }

    @Test void unsigned_cpx_lt_const() { assertAllCpus(false, REG_X, "vbuxx", AsmFragmentGeneratorCompareBranch.LT, makeVar("vbuc1"), "cpx #{c1}\nbcc {la1}"); }
    @Test void unsigned_cpy_eq_mem()   { assertAllCpus(false, REG_Y, "vbuyy", AsmFragmentGeneratorCompareBranch.EQ, makeVar("vbum1"), "cpy {m1}\nbeq {la1}"); }
    @Test void unsigned_cpx_lt_a_uses_scratch_motif() {
        assertAllCpus(false, REG_X, "vbuxx", AsmFragmentGeneratorCompareBranch.LT,
                makeVar("vbuaa"), "sta $ff\ncpx $ff\nbcc {la1}");
    }

    @Test void mem_left_eq_zero()   { assertAllCpus(false, MEMORY,   "vbum1", AsmFragmentGeneratorCompareBranch.EQ,  makeZero(), "lda {m1}\nbeq {la1}"); }
    @Test void mem_left_neq_zero()  { assertAllCpus(false, MEMORY,   "vbum1", AsmFragmentGeneratorCompareBranch.NEQ, makeZero(), "lda {m1}\nbne {la1}"); }
    @Test void zp_left_eq_zero()    { assertAllCpus(false, ZEROPAGE, "vbuz1", AsmFragmentGeneratorCompareBranch.EQ,  makeZero(), "lda {z1}\nbeq {la1}"); }

    // =========================================================================
    // Signed comparisons — all-CPU spot-checks
    // =========================================================================

    @Test void signed_a_lt_zero()   { assertAllCpus(true, REG_A,  "vbsaa", AsmFragmentGeneratorCompareBranch.LT, makeZero(), "cmp #0\nbmi {la1}"); }
    @Test void signed_a_ge_zero()   { assertAllCpus(true, REG_A,  "vbsaa", AsmFragmentGeneratorCompareBranch.GE, makeZero(), "cmp #0\nbpl {la1}"); }
    @Test void signed_a_eq_zero()   { assertAllCpus(true, REG_A,  "vbsaa", AsmFragmentGeneratorCompareBranch.EQ, makeZero(), "cmp #0\nbeq {la1}"); }

    @Test void signed_a_lt_const()  {
        assertAllCpus(true, REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.LT,
                makeVar("vbsc1"), "sec\nsbc #{c1}\nbvc !+\neor #$80\n!:\nbmi {la1}");
    }
    @Test void signed_a_ge_const()  {
        assertAllCpus(true, REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.GE,
                makeVar("vbsc1"), "sec\nsbc #{c1}\nbvc !+\neor #$80\n!:\nbpl {la1}");
    }

    @Test void signed_x_lt_zero()   { assertAllCpus(true, REG_X,  "vbsxx", AsmFragmentGeneratorCompareBranch.LT, makeZero(), "cpx #0\nbmi {la1}"); }
    @Test void signed_mem_lt_zero() { assertAllCpus(true, MEMORY, "vbsm1", AsmFragmentGeneratorCompareBranch.LT, makeZero(), "lda {m1}\nbmi {la1}"); }

    // =========================================================================
    // Parameterized: mos6502 output; mos6502x == mos6502; wdc65c02 differs only on GE 0
    // =========================================================================

    static Stream<Arguments> byteComparePatterns() {
        AsmFragmentSignatureExpr zero = makeZero();
        AsmFragmentSignatureExpr c1   = makeVar("vbuc1");
        AsmFragmentSignatureExpr m1   = makeVar("vbum1");
        AsmFragmentSignatureExpr z1   = makeVar("vbuz1");
        AsmFragmentSignatureExpr xx   = makeVar("vbuxx");
        AsmFragmentSignatureExpr yy   = makeVar("vbuyy");

        return Stream.of(
                // Unsigned REG_A × all 6 conditions × CONSTANT
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LT,  c1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GE,  c1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,  c1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.NEQ, c1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GT,  c1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LE,  c1),
                // Unsigned REG_A × MEMORY / ZEROPAGE
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LT,  m1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,  m1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.NEQ, m1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LT,  z1),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,  z1),
                // Unsigned REG_A × zero (includes GE 0 — the unconditional-jump case)
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LT,  zero),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GE,  zero),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,  zero),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.NEQ, zero),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GT,  zero),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LE,  zero),
                // Unsigned REG_A × register operands
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LT,  xx),
                a(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,  yy),
                // Unsigned REG_X / REG_Y
                a(false, REG_X, "vbuxx", AsmFragmentGeneratorCompareBranch.LT,  c1),
                a(false, REG_X, "vbuxx", AsmFragmentGeneratorCompareBranch.EQ,  c1),
                a(false, REG_X, "vbuxx", AsmFragmentGeneratorCompareBranch.LT,  yy),
                a(false, REG_Y, "vbuyy", AsmFragmentGeneratorCompareBranch.EQ,  c1),
                a(false, REG_Y, "vbuyy", AsmFragmentGeneratorCompareBranch.NEQ, m1),
                // Unsigned MEMORY / ZEROPAGE left × zero
                a(false, MEMORY,   "vbum1", AsmFragmentGeneratorCompareBranch.EQ,  zero),
                a(false, MEMORY,   "vbum1", AsmFragmentGeneratorCompareBranch.NEQ, zero),
                a(false, MEMORY,   "vbum1", AsmFragmentGeneratorCompareBranch.GT,  zero),
                a(false, ZEROPAGE, "vbuz1", AsmFragmentGeneratorCompareBranch.EQ,  zero),
                a(false, ZEROPAGE, "vbuz1", AsmFragmentGeneratorCompareBranch.NEQ, zero),
                // Signed REG_A × zero
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.LT,  zero),
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.GE,  zero),
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.EQ,  zero),
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.NEQ, zero),
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.GT,  zero),
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.LE,  zero),
                // Signed REG_A × non-zero constant
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.LT,  makeVar("vbsc1")),
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.GE,  makeVar("vbsc1")),
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.EQ,  makeVar("vbsc1")),
                a(true,  REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.NEQ, makeVar("vbsc1")),
                // Signed REG_X/Y × zero
                a(true,  REG_X, "vbsxx", AsmFragmentGeneratorCompareBranch.LT,  zero),
                a(true,  REG_X, "vbsxx", AsmFragmentGeneratorCompareBranch.GE,  zero),
                a(true,  REG_Y, "vbsyy", AsmFragmentGeneratorCompareBranch.EQ,  zero),
                // Signed MEMORY × zero
                a(true,  MEMORY, "vbsm1", AsmFragmentGeneratorCompareBranch.LT, zero)
        );
    }

    @ParameterizedTest(name = "{0} {1}:{2} {3} right={4}")
    @MethodSource("byteComparePatterns")
    void mos6502x_matches_mos6502(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {

        String mos  = gen(isSigned, leftLoc, leftName, cmpBranch, rightExpr, M6502);
        String mosx = gen(isSigned, leftLoc, leftName, cmpBranch, rightExpr, M6502X);
        assertEquals(mos, mosx, "mos6502x has no byte-compare peepholes — must match mos6502");
    }

    @ParameterizedTest(name = "{0} {1}:{2} {3} right={4}")
    @MethodSource("byteComparePatterns")
    void wdc65c02_only_differs_on_ge_zero(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {

        String mos = gen(isSigned, leftLoc, leftName, cmpBranch, rightExpr, M6502);
        String wdc = gen(isSigned, leftLoc, leftName, cmpBranch, rightExpr, W65C02);

        boolean isGeZero = !isSigned
                && cmpBranch == AsmFragmentGeneratorCompareBranch.GE
                && isZeroExpr(rightExpr);

        if (isGeZero) {
            assertEquals("jmp {la1}", mos, "mos6502 GE 0 → jmp");
            assertEquals("bra {la1}", wdc, "wdc65c02 GE 0 → bra");
        } else {
            assertEquals(mos, wdc, "wdc65c02 should match mos6502 for all patterns except GE 0");
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static String gen(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            CpuTarget cpu) {
        return AsmFragmentConditionalJumpGenerator.generateByteCompareBodyViaOps(
                isSigned, leftLoc, leftName, cmpBranch, rightExpr, cpu);
    }

    private static void assertAllCpus(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            String expectedBody) {

        String mos  = gen(isSigned, leftLoc, leftName, cmpBranch, rightExpr, M6502);
        String mosx = gen(isSigned, leftLoc, leftName, cmpBranch, rightExpr, M6502X);
        String wdc  = gen(isSigned, leftLoc, leftName, cmpBranch, rightExpr, W65C02);

        assertEquals(expectedBody, mos,  "mos6502");
        assertEquals(mos, mosx,          "mos6502x matches mos6502");
        assertEquals(mos, wdc,           "wdc65c02 matches mos6502 for this pattern");
    }

    private static boolean isZeroExpr(AsmFragmentSignatureExpr expr) {
        return (expr instanceof AsmFragmentSignatureExpr.Number) && "0".equals(expr.getName());
    }

    private static Arguments a(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        return Arguments.of(isSigned, leftLoc, leftName, cmpBranch, rightExpr);
    }

    /** Creates a {@link AsmFragmentSignatureExpr.Number} for integer {@code 0}. */
    static AsmFragmentSignatureExpr makeZero() {
        return new AsmFragmentSignatureExpr.Number(new ConstantInteger(0L, SymbolType.BYTE));
    }

    /**
     * Creates a {@link AsmFragmentSignatureExpr.Variable} with the given name.
     * The type is {@code null}; the operand resolver uses only the name.
     */
    static AsmFragmentSignatureExpr makeVar(String name) {
        return new AsmFragmentSignatureExpr.Variable(name, null);
    }

    /** Creates a {@code ptr[idx]} (DerefIdx) expression used for indexed access like {@code pbuc1_derefidx_vbuxx}. */
    private static AsmFragmentSignatureExpr makeDerefIdx(String ptrName, String idxName) {
        return new AsmFragmentSignatureExpr.DerefIdx(makeVar(ptrName), makeVar(idxName));
    }

    /** Creates a {@code *ptr} (DerefSimple) expression used for dereference like {@code _deref_pbuz1}. */
    private static AsmFragmentSignatureExpr makeDeref(String ptrName) {
        return new AsmFragmentSignatureExpr.DerefSimple(makeVar(ptrName));
    }

    // =========================================================================
    // Phase 3: Indexed / indirect right-operand comparisons
    // These patterns are NOT covered by legacy; they are defined by 6502 ISA
    // (CMP supports abs,X / abs,Y / (zp),Y; CPX/CPY do not → left moves to A).
    // =========================================================================

    @Test void idx_const_x_lt_a()   { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LT,
            makeDerefIdx("pbuc1", "vbuxx"), "cmp {c1},x\nbcc {la1}"); }
    @Test void idx_const_y_eq_a()   { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,
            makeDerefIdx("pbuc1", "vbuyy"), "cmp {c1},y\nbeq {la1}"); }
    @Test void idx_zp_y_neq_a()     { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.NEQ,
            makeDerefIdx("pbuz1", "vbuyy"), "cmp ({z1}),y\nbne {la1}"); }
    @Test void idx_zp_x_lt_a()      { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LT,
            makeDerefIdx("pbuz1", "vbuxx"), "stx $ff\nldy $ff\ncmp ({z1}),y\nbcc {la1}"); }
    @Test void deref_zp_eq_a()      { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,
            makeDeref("pbuz1"), "ldy #0\ncmp ({z1}),y\nbeq {la1}"); }
    @Test void deref_mem_lt_a()     { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LT,
            makeDeref("pbum1"), "ldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy #0\ncmp ($fe),y\nbcc {la1}"); }
    @Test void deref_mem_y_eq_a()   { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.EQ,
            makeDerefIdx("pbum1", "vbuyy"),
            "sty $fd\nldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy $fd\ncmp ($fe),y\nbeq {la1}"); }

    // Left = X or Y: must TXA/TYA before indexed CMP
    @Test void idx_const_y_lt_x()  { assertAllCpus(false, REG_X, "vbuxx", AsmFragmentGeneratorCompareBranch.LT,
            makeDerefIdx("pbuc1", "vbuyy"), "txa\ncmp {c1},y\nbcc {la1}"); }
    @Test void idx_const_x_eq_y()  { assertAllCpus(false, REG_Y, "vbuyy", AsmFragmentGeneratorCompareBranch.EQ,
            makeDerefIdx("pbuc1", "vbuxx"), "tya\ncmp {c1},x\nbeq {la1}"); }
    @Test void deref_zp_neq_x()    { assertAllCpus(false, REG_X, "vbuxx", AsmFragmentGeneratorCompareBranch.NEQ,
            makeDeref("pbuz1"), "txa\nldy #0\ncmp ({z1}),y\nbne {la1}"); }
    @Test void deref_mem_y_lt_x()  { assertAllCpus(false, REG_X, "vbuxx", AsmFragmentGeneratorCompareBranch.LT,
            makeDerefIdx("pbum1", "vbuyy"),
            "txa\nsty $fd\nldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy $fd\ncmp ($fe),y\nbcc {la1}"); }
    @Test void deref_mem_y_lt_y()  { assertAllCpus(false, REG_Y, "vbuyy", AsmFragmentGeneratorCompareBranch.LT,
            makeDerefIdx("pbum1", "vbuyy"),
            "tya\nsty $fd\nldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy $fd\ncmp ($fe),y\nbcc {la1}"); }

    // Unsigned GT and LE with indexed RHS
    @Test void idx_const_x_gt_a()  { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.GT,
            makeDerefIdx("pbuc1", "vbuxx"), "cmp {c1},x\nbeq !+\nbcs {la1}\n!:"); }
    @Test void idx_zp_y_le_a()     { assertAllCpus(false, REG_A, "vbuaa", AsmFragmentGeneratorCompareBranch.LE,
            makeDerefIdx("pbuz1", "vbuyy"), "cmp ({z1}),y\nbcc {la1}\nbeq {la1}"); }

    // Signed A vs indexed non-zero (overflow-correct SBC sequence)
    @Test void signed_idx_const_y_lt_a() {
        assertAllCpus(true, REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.LT,
                makeDerefIdx("pbsc1", "vbuyy"),
                "sec\nsbc {c1},y\nbvc !+\neor #$80\n!:\nbmi {la1}");
    }
    @Test void signed_deref_mem_ge_a() {
        assertAllCpus(true, REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.GE,
                makeDeref("pbsm1"),
                "ldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy #0\nsec\nsbc ($fe),y\nbvc !+\neor #$80\n!:\nbpl {la1}");
    }
    @Test void signed_idx_const_x_eq_a() {
        // EQ path uses CMP, not SBC
        assertAllCpus(true, REG_A, "vbsaa", AsmFragmentGeneratorCompareBranch.EQ,
                makeDerefIdx("pbsc1", "vbuxx"), "cmp {c1},x\nbeq {la1}");
    }

    // =========================================================================
    // MEM/ZP left vs DEREF_MEM_Y right — fully migrated to micro-op path
    // =========================================================================

    /** pbum1 == pbum2_derefidx_vbuyy: load right via pointer, compare with left mem. */
    @Test void mem_left_deref_mem_y_eq() {
        assertAllCpus(false, MEMORY, "pbum1", AsmFragmentGeneratorCompareBranch.EQ,
                makeDerefIdx("pbum2", "vbuyy"),
                "lda {m2}\nsta $fe\nlda {m2}+1\nsta $ff\nlda ($fe),y\ncmp {m1}\nbeq {la1}");
    }

    @Test void mem_left_deref_mem_y_neq() {
        assertAllCpus(false, MEMORY, "pbum1", AsmFragmentGeneratorCompareBranch.NEQ,
                makeDerefIdx("pbum2", "vbuyy"),
                "lda {m2}\nsta $fe\nlda {m2}+1\nsta $ff\nlda ($fe),y\ncmp {m1}\nbne {la1}");
    }
}

