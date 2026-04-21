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
 * Stage M2 — Phase 3 byte-compare/conditional-jump micro-op wiring tests.
 * <p>
 * Verifies that {@link AsmFragmentTableGenerator#generateByteCompareBodyViaOps} produces:
 * <ul>
 *   <li>Byte-for-byte identical output to the legacy generators for {@code mos6502}
 *       across every comparison pattern.</li>
 *   <li>The {@code wdc65c02}-specific BRA substitution: the unconditional-jump case
 *       ({@code GE 0} = always true) emits {@code bra {la1}} instead of
 *       {@code jmp {la1}}.</li>
 *   <li>{@code mos6502x} is identical to {@code mos6502} (no Phase 3 peepholes).</li>
 * </ul>
 * <p>
 * Key scenarios:
 * <ul>
 *   <li>GE 0: unconditional jump — only pattern where wdc65c02 differs.</li>
 *   <li>Unsigned vs signed compare bodies (REG_A/REG_X/REG_Y × CONSTANT/MEMORY/ZEROPAGE/0).</li>
 *   <li>Complex multi-instruction branches (GT, LE, signed non-zero).</li>
 * </ul>
 * <p>
 * The test passes {@link AsmFragmentSignatureExpr} values directly; the method under test
 * resolves operand location internally.
 * <p>
 * See [FRAG-MICROOP-PHASE-REWORK] Phase 3 and [FRAG-MICROOP-CPU-OPTIMS-P3].
 */
class TestMicroOpPhase3ByteCompare {

    private static final CpuTargetMos6502  M6502  = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x M6502X = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02 W65C02 = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // wdc65c02 BRA substitution — the key Phase 3 optimization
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

        assertEquals(mos, mosx, "mos6502x GE 0 must also use jmp (no Phase 3 peepholes)");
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
    void mos6502_microop_matches_legacy(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {

        String microOp = gen(isSigned, leftLoc, leftName, cmpBranch, rightExpr, M6502);
        String legacy  = AsmFragmentTableGenerator.generateByteCompareLegacyBody(
                isSigned, leftLoc, leftName, cmpBranch, rightExpr);

        assertNotNull(microOp, "micro-op path must not return null for mos6502");
        // Both paths must produce identical output for mos6502 (the semantic oracle).
        assertEquals(legacy, microOp,
                "mos6502 micro-op path must match legacy for: "
                        + isSigned + " " + leftLoc + ":" + leftName
                        + " " + cmpBranch + " right=" + rightExpr);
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
        assertEquals(mos, mosx, "mos6502x has no Phase 3 peepholes — must match mos6502");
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
        return AsmFragmentTableGenerator.generateByteCompareBodyViaOps(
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
}

