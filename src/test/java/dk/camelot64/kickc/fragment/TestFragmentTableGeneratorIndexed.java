package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Indexed/indirect equivalence tests: byte access patterns.
 * <p>
 * For every in-scope indexed/indirect byte fragment, verifies that the micro-op-driven
 * table generator produces byte-for-byte identical output to the hand-written
 * {@code .asm} file.
 * <p>
 * Out-of-scope (deferred to Phase 20 / separate tickets):
 * <ul>
 *   <li>Cross-pointer mem-mem RMW — hand-tuned per-file ZP slot ordering.</li>
 *   <li>Same-pointer different-index with {@code vbuc1} idx — Y-prep ordering variant.</li>
 *   <li>Nested {@code derefidx_(…)} patterns — Phase 20.</li>
 *   <li>Conditional-jump byte-compare uses of indexed/indirect operands.</li>
 * </ul>
 *
 * See the indexed/indirect fragment validation inventory.
 */
@ExtendWith(TimingExtension.class)
public class TestFragmentTableGeneratorIndexed {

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

    private static void assertMatchesDiskFragment(
            String signature,
            TargetCpu cpu,
            AsmFragmentTableGenerator.GenerationPath expectedPath) {
        String expected = FragmentTestHelper.loadFragmentBody(
                FragmentTestHelper.MOS6502_COMMON_DIR, signature);
        assertNotNull(expected, ".asm file not found for signature: " + signature);
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String actual = FragmentTestHelper.generateFromTable(signature, cpu);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expected, actual, "Signature: " + signature);
        assertEquals(expectedPath, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }

    private static void assertGenerates(
            String signature,
            String expected,
            TargetCpu cpu,
            AsmFragmentTableGenerator.GenerationPath expectedPath) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String actual = FragmentTestHelper.generateFromTable(signature, cpu);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expected, actual, "Signature: " + signature);
        assertEquals(expectedPath, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }

    private static void assertGeneratedViaPath(
            String signature,
            TargetCpu cpu,
            AsmFragmentTableGenerator.GenerationPath expectedPath) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String actual = FragmentTestHelper.generateFromTable(signature, cpu);
        assertNotNull(actual, "Generator returned null for signature: " + signature);
        assertEquals(expectedPath, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }

    // =========================================================================
    // Category 1: Assign-store — LHS is indexed/indirect, RHS is register/constant
    // =========================================================================

    @Test public void idxConstX_fromA()      { assertMatchesDiskFragment("pbuc1_derefidx_vbuxx=vbuaa"); }
    @Test public void idxConstY_fromA()      { assertMatchesDiskFragment("pbuc1_derefidx_vbuyy=vbuaa", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void idxZpY_fromA()         { assertMatchesDiskFragment("pbuz1_derefidx_vbuyy=vbuaa"); }
    @Test public void derefZp_fromA()        { assertMatchesDiskFragment("_deref_pbuz1=vbuaa"); }
    @Test public void derefZpSigned_fromA()  { assertMatchesDiskFragment("_deref_pbsz1=vbsaa"); }
    @Test public void derefMem_fromA()       { assertMatchesDiskFragment("_deref_pbum1=vbuaa"); }
    @Test public void derefMemY_fromA()      { assertMatchesDiskFragment("pbum1_derefidx_vbuyy=vbuaa", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void derefMemY_fromBoolConst_isAStar() {
        assertGenerates(
                "pbom1_derefidx_vbuyy=vboc1",
                "lda {m1}\nsta $fe\nlda {m1}+1\nsta $ff\nlda #{c1}\nsta ($fe),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void idxConstA_fromA()      { assertMatchesDiskFragment("pbuc1_derefidx_vbuaa=vbuaa", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void nestedQDerefIdxY_fromA_isAStar() {
        assertGenerates(
                "(_deref_qbuc1)_derefidx_vbuyy=vbuaa",
                "ldx {c1}\nstx $fe\nldx {c1}+1\nstx $ff\nsta ($fe),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // =========================================================================
    // Category 2: Assign-load — RHS is indexed/indirect, LHS is byte register
    // =========================================================================

    @Test public void aFromIdxConstX()  { assertMatchesDiskFragment("vbuaa=pbuc1_derefidx_vbuxx"); }
    @Test public void aFromIdxConstY()  { assertMatchesDiskFragment("vbuaa=pbuc1_derefidx_vbuyy"); }
    @Test public void aFromIdxZpY()     { assertMatchesDiskFragment("vbuaa=pbuz1_derefidx_vbuyy"); }
    @Test public void aFromDerefZp()    { assertMatchesDiskFragment("vbuaa=_deref_pbuz1"); }
    @Test public void aFromDerefMemY()  { assertMatchesDiskFragment("vbuaa=pbum1_derefidx_vbuyy"); }
    @Test public void aFromNestedQDerefIdxY_isAStar() {
        assertGenerates(
                "vbuaa=(_deref_qbuc1)_derefidx_vbuyy",
                "lda {c1}\nsta $fe\nlda {c1}+1\nsta $ff\nlda ($fe),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void aFromNestedQIdxY_thenMemIdx_isAStar() {
        assertGenerates(
                "vbuaa=(qbuz1_derefidx_vbuyy)_derefidx_vbum2",
                "lda ({z1}),y\nsta $fe\niny\nlda ({z1}),y\nsta $ff\nldy {m2}\nlda ($fe),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void aFromNestedQIdxY_thenXIdx_isAStar() {
        assertGenerates(
                "vbuaa=(qbuz1_derefidx_vbuyy)_derefidx_vbuxx",
                "stx $fd\nlda ({z1}),y\nsta $fe\niny\nlda ({z1}),y\nsta $ff\nldy $fd\nlda ($fe),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void xFromIdxConstY()  { assertMatchesDiskFragment("vbuxx=pbuc1_derefidx_vbuyy"); }
    @Test public void yFromIdxConstX()  { assertMatchesDiskFragment("vbuyy=pbuc1_derefidx_vbuxx"); }

    // =========================================================================
    // Category 3: Assign-cross — both sides indexed/indirect (indexed-const base, swap index reg)
    // =========================================================================

    @Test public void idxConstX_fromIdxConstY() { assertMatchesDiskFragment("pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    // Note: pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuxx.asm has a corrupted leading ", " prefix
    // on disk (pre-existing data defect); verify structural correctness here instead.
    @Test public void idxConstY_fromIdxConstX() {
        assertGenerates("pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuxx",
                "lda {c1},x\nsta {c1},y");
    }

    // =========================================================================
    // Category 4: ALU-RHS — A = A op indexed/indirect operand
    // =========================================================================

    @Test public void aluOraDerefZp()       { assertMatchesDiskFragment("vbuaa=vbuaa_bor__deref_pbuz1"); }
    @Test public void aluAndDerefZp()       { assertMatchesDiskFragment("vbuaa=vbuaa_band__deref_pbuz1"); }
    @Test public void aluEorDerefZp()       { assertMatchesDiskFragment("vbuaa=vbuaa_bxor__deref_pbuz1"); }
    @Test public void aluAdcDerefZp()       { assertMatchesDiskFragment("vbuaa=vbuaa_plus__deref_pbuz1"); }
    @Test public void aluSbcDerefZp()       { assertMatchesDiskFragment("vbuaa=vbuaa_minus__deref_pbuz1"); }

    @Test public void aluOraIdxConstX()     { assertMatchesDiskFragment("vbuaa=vbuaa_bor_pbuc1_derefidx_vbuxx"); }
    @Test public void aluOraIdxConstY()     { assertMatchesDiskFragment("vbuaa=vbuaa_bor_pbuc1_derefidx_vbuyy"); }
    @Test public void aluOraIdxZpY()        { assertMatchesDiskFragment("vbuaa=vbuaa_bor_pbuz1_derefidx_vbuyy"); }
    @Test public void aluOraIdxZpX()        { assertMatchesDiskFragment("vbuaa=vbuaa_bor_pbuz1_derefidx_vbuxx"); }

    @Test public void aluAndIdxConstX()     { assertMatchesDiskFragment("vbuaa=vbuaa_band_pbuc1_derefidx_vbuxx"); }
    @Test public void aluAndIdxConstY()     { assertMatchesDiskFragment("vbuaa=vbuaa_band_pbuc1_derefidx_vbuyy"); }
    @Test public void aluAndIdxZpY()        { assertMatchesDiskFragment("vbuaa=vbuaa_band_pbuz1_derefidx_vbuyy"); }

    @Test public void aluEorIdxConstX()     { assertMatchesDiskFragment("vbuaa=vbuaa_bxor_pbuc1_derefidx_vbuxx"); }
    @Test public void aluEorIdxConstY()     { assertMatchesDiskFragment("vbuaa=vbuaa_bxor_pbuc1_derefidx_vbuyy"); }
    @Test public void aluEorIdxZpY()        { assertMatchesDiskFragment("vbuaa=vbuaa_bxor_pbuz1_derefidx_vbuyy"); }

    @Test public void aluAdcIdxConstX()     { assertMatchesDiskFragment("vbuaa=vbuaa_plus_pbuc1_derefidx_vbuxx"); }
    @Test public void aluAdcIdxConstY()     { assertMatchesDiskFragment("vbuaa=vbuaa_plus_pbuc1_derefidx_vbuyy"); }
    @Test public void aluAdcIdxZpY()        { assertMatchesDiskFragment("vbuaa=vbuaa_plus_pbuz1_derefidx_vbuyy"); }

    @Test public void aluSbcIdxConstX()     { assertMatchesDiskFragment("vbuaa=vbuaa_minus_pbuc1_derefidx_vbuxx"); }
    @Test public void aluSbcIdxConstY()     { assertMatchesDiskFragment("vbuaa=vbuaa_minus_pbuc1_derefidx_vbuyy"); }

    // =========================================================================
    // Category 5: ALU-RMW (single pointer) — indexed/indirect target = same location op register/constant
    // =========================================================================

    @Test public void rmwDerefZp_oraA()  { assertMatchesDiskFragment("_deref_pbuz1=_deref_pbuz1_bor_vbuaa"); }
    @Test public void rmwDerefMem_oraA() { assertMatchesDiskFragment("_deref_pbum1=_deref_pbum1_bor_vbuaa"); }

    // =========================================================================
    // Category 6: In-place inc/dec direct (native `inc {c},x`)
    // =========================================================================

    @Test public void incIdxConstX() { assertMatchesDiskFragment("pbuc1_derefidx_vbuxx=_inc_pbuc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void decIdxConstX() { assertMatchesDiskFragment("pbuc1_derefidx_vbuxx=_dec_pbuc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }

    // =========================================================================
    // Category 7: In-place inc/dec on indirect (load + adc/sbc #1 + store)
    // =========================================================================

    @Test public void incRmwDerefMem()            { assertMatchesDiskFragment("_deref_pbum1=_inc__deref_pbum1"); }
    @Test public void incRmwIdxConstY()           { assertMatchesDiskFragment("pbuc1_derefidx_vbuyy=_inc_pbuc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void decRmwDerefMemY()           { assertMatchesDiskFragment("pbum1_derefidx_vbuyy=_dec_pbum1_derefidx_vbuyy"); }
    @Test public void incPlus1_derefMemY()        { assertMatchesDiskFragment("pbum1_derefidx_vbuyy=pbum1_derefidx_vbuyy_plus_1"); }
    @Test public void decRmwIdxZpY()              { assertMatchesDiskFragment("pbuz1_derefidx_vbuyy=_dec_pbuz1_derefidx_vbuyy"); }
    @Test public void decMinus1_idxZpY()          { assertMatchesDiskFragment("pbuz1_derefidx_vbuyy=pbuz1_derefidx_vbuyy_minus_1"); }
    @Test public void idxZpY_plusA()              { assertMatchesDiskFragment("pbuz1_derefidx_vbuyy=pbuz1_derefidx_vbuyy_plus_vbuaa", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void idxZpY_fromIdxZpY()         { assertMatchesDiskFragment("pbuz1_derefidx_vbuyy=pbuz2_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void idxZpY_fromA_isAStar()      { assertMatchesDiskFragment("pbuz1_derefidx_vbuyy=vbuaa", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void idxZpY_fromByteWord()       { assertMatchesDiskFragment("pbuz1_derefidx_vbuyy=_byte_vwum2", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }

    // =========================================================================
    // Category 8: Byte-extraction RHS over indexed/indirect location
    //   _byte0_/_byte1_ wrapping a DerefIdx — A = byteN(ptr[idx])
    // =========================================================================

    @Test public void byte0_deref_pwsz1() { assertMatchesDiskFragment("vbuaa=_byte0__deref_pwsz1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte0_deref_pwuz1() { assertMatchesDiskFragment("vbuaa=_byte0__deref_pwuz1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte0_deref_qvoz1() { assertMatchesDiskFragment("vbuaa=_byte0__deref_qvoz1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }

    // _byte0 = direct load (no offset)
    @Test public void byte0_pwuc1_idxX()  { assertMatchesDiskFragment("vbuaa=_byte0_pwuc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte0_pwuc1_idxY()  { assertMatchesDiskFragment("vbuaa=_byte0_pwuc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte0_pwsc1_idxX()  { assertMatchesDiskFragment("vbuaa=_byte0_pwsc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte0_pwsc1_idxY()  { assertMatchesDiskFragment("vbuaa=_byte0_pwsc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte0_pwuz1_idxY()  { assertMatchesDiskFragment("vbuaa=_byte0_pwuz1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte0_qvoz1_idxC()  { assertMatchesDiskFragment("vbuaa=_byte0_qvoz1_derefidx_vbuc1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }

    // _byte1 = +1 offset
    @Test public void byte1_pwuc1_idxX()  { assertMatchesDiskFragment("vbuaa=_byte1_pwuc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte1_pwuc1_idxY()  { assertMatchesDiskFragment("vbuaa=_byte1_pwuc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte1_pwsc1_idxX()  { assertMatchesDiskFragment("vbuaa=_byte1_pwsc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte1_pwsc1_idxY()  { assertMatchesDiskFragment("vbuaa=_byte1_pwsc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte1_pwuz1_idxY()  { assertMatchesDiskFragment("vbuaa=_byte1_pwuz1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte1_pwuz1_idxC()  { assertMatchesDiskFragment("vbuaa=_byte1_pwuz1_derefidx_vbuc1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte1_qvoz1_idxC()  { assertMatchesDiskFragment("vbuaa=_byte1_qvoz1_derefidx_vbuc1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }

    @Test public void byte1_deref_pwsz1() { assertMatchesDiskFragment("vbuaa=_byte1__deref_pwsz1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte1_deref_pwuz1() { assertMatchesDiskFragment("vbuaa=_byte1__deref_pwuz1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byte1_deref_qvoz1() { assertMatchesDiskFragment("vbuaa=_byte1__deref_qvoz1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }

    @Test public void byteCast_deref_pwsz1() { assertMatchesDiskFragment("vbuaa=_byte__deref_pwsz1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byteCast_deref_pwuz1() { assertMatchesDiskFragment("vbuaa=_byte__deref_pwuz1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byteCast_pbuc1_idxX() { assertMatchesDiskFragment("vbuaa=_byte_pbuc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byteCast_pbuc1_idxY() { assertMatchesDiskFragment("vbuaa=_byte_pbuc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byteCast_pwsc1_idxX() { assertMatchesDiskFragment("vbuaa=_byte_pwsc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byteCast_pwsc1_idxY() { assertMatchesDiskFragment("vbuaa=_byte_pwsc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byteCast_pwuc1_idxX() { assertMatchesDiskFragment("vbuaa=_byte_pwuc1_derefidx_vbuxx", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void byteCast_pwuc1_idxY() { assertMatchesDiskFragment("vbuaa=_byte_pwuc1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }

    // =========================================================================
    // Category 9: Mem-pointer + constant-Y index store (DEREF_MEM_C LHS)
    //   pbum1_derefidx_vbuc1 = (vbuaa | pbum1_derefidx_vbuyy)
    // =========================================================================

    @Test public void memCStore_fromA()        { assertMatchesDiskFragment("pbum1_derefidx_vbuc1=vbuaa", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void memCStore_fromMemY()     { assertMatchesDiskFragment("pbum1_derefidx_vbuc1=pbum1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void signedMemCStore_fromMemY() { assertMatchesDiskFragment("pbsm1_derefidx_vbuc1=pbsm1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void derefMemY_decUsesAStar() { assertMatchesDiskFragment("pbum1_derefidx_vbuyy=_dec_pbum1_derefidx_vbuyy", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    @Test public void derefMemY_plus1UsesAStar() { assertMatchesDiskFragment("pbum1_derefidx_vbuyy=pbum1_derefidx_vbuyy_plus_1", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR); }
    // =========================================================================
    // Category 10: Cross-pointer mem-mem (Item 1)
    //   pbum1_derefidx_vbuyy = pbum2_derefidx_vbuyy [op c]
    // =========================================================================
    @Test public void crossMemMem_assign() {
        assertGeneratedViaPath(
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void crossMemMem_bandConst() {
        assertGeneratedViaPath(
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_band_vbuc1",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void crossMemMem_borConst() {
        assertGeneratedViaPath(
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_bor_vbuc1",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    // ============================================================
    // Category 11: Cross-pointer mem-mem conditional jump (Item 4)
    // ============================================================

        @Test public void crossMemMem_eqJump() {
            assertMatchesDiskFragment(
                    "pbum1_derefidx_vbuyy_eq_pbum2_derefidx_vbuyy_then_la1",
                    TargetCpu.MOS6502,
                    AsmFragmentTableGenerator.GenerationPath.ASTAR);
        }

    // ============================================================
    // Category 12: Nested computed-index store
    // ============================================================

    @Test public void computedIdxStore_fromZpIdxConst() {
        assertGenerates("pbuc1_derefidx_(pbuz1_derefidx_vbuc2)=pbuz1_derefidx_vbuc3",
                "ldy #{c3}\nlda ({z1}),y\ntax\nldy #{c2}\nlda ({z1}),y\ntay\ntxa\nsta {c1},y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void computedIdxStore_fromA_viaZpIdxY() {
        assertGenerates("pbuc1_derefidx_(pbuz1_derefidx_vbuyy)=vbuaa",
                "pha\nlda ({z1}),y\ntay\npla\nsta {c1},y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // ============================================================
    // Category 13: Phase 7b start — nested deref of q* pointer-of-pointer
    // ============================================================

    @Test public void nestedQDerefStore_fromA() {
        assertGenerates("_deref_(_deref_qbuz1)=vbuaa",
                "pha\nldy #1\nlda ({z1}),y\nsta $ff\ndey\nlda ({z1}),y\nsta $fe\npla\nsta ($fe),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void nestedQConstDerefStore_fromA_isAStar() {
        assertGeneratedViaPath(
                "_deref_(_deref_qbuc1)=vbuaa",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void nestedQConstIndexedPointerStore_fromA_isAStar() {
        assertGeneratedViaPath(
                "_deref_(qbuc1_derefidx_vbuyy)=vbuaa",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void nestedQConstIndexedPointerXStore_fromA_isAStar() {
        assertGeneratedViaPath(
                "_deref_(qbuc1_derefidx_vbuxx)=vbuaa",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void nestedQZpIndexedPointerStore_fromA_isAStar() {
        assertGeneratedViaPath(
                "_deref_(qbuz1_derefidx_vbuyy)=vbuaa",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void regA_fromNestedQDeref() {
        assertGenerates("vbuaa=_deref_(_deref_qbuz1)",
                "ldy #1\nlda ({z1}),y\nsta $ff\ndey\nlda ({z1}),y\nsta $fe\nlda ($fe),y",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    @Test public void mixedNestedQDerefStore_fromComputedConstIdx() {
        assertMatchesDiskFragment("_deref_(qbuc1_derefidx_vbuyy)=pbuc2_derefidx_(pbuc3_derefidx_vbuxx)");
    }
}
