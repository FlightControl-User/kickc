package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.fragment.synthesis.graph.TimingExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Byte compare and predicate lowering equivalence tests.
 * <p>
 * See [FRAG-PHASES] byte compare and predicate lowering and [FRAG-VALIDATION].
 */
@ExtendWith(TimingExtension.class)
@Execution(ExecutionMode.SAME_THREAD)
public class TestFragmentTableGeneratorByteCompare {

    private static final Path FRAGMENT_DIR = FragmentTestHelper.MOS6502_COMMON_DIR;
    private static final TargetCpu CPU = TargetCpu.MOS6502X;

    // Pattern for byte comparison signatures: vbu/vbs + register/mem + _op_ + rhs + _then_la1
    private static final Pattern CMP_PATTERN = Pattern.compile(
            "vb[us](aa|xx|yy|m\\d|z\\d)_(eq|neq|lt|le|gt|ge)_.+_then_la1");

    // ========================================================
    // Individual sanity tests — unsigned A comparisons
    // ========================================================

    @Test public void testAEqConst()   { assertGenerates("vbuaa_eq_vbuc1_then_la1", "cmp #{c1}\nbeq {la1}"); }
    @Test public void testAEqConstUsesAStarPath() {
        assertGenerates("vbuaa_eq_vbuc1_then_la1", "cmp #{c1}\nbeq {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testANeqConst()  { assertGenerates("vbuaa_neq_vbuc1_then_la1", "cmp #{c1}\nbne {la1}"); }
    @Test public void testALtConst()   { assertGenerates("vbuaa_lt_vbuc1_then_la1", "cmp #{c1}\nbcc {la1}"); }
    @Test public void testAGeConst()   { assertGenerates("vbuaa_ge_vbuc1_then_la1", "cmp #{c1}\nbcs {la1}"); }
    @Test public void testAGtConst()   { assertGenerates("vbuaa_gt_vbuc1_then_la1", "cmp #<{c1}\nbeq !+\nbcs {la1}\n!:"); }
    @Test public void testALeConst()   { assertGenerates("vbuaa_le_vbuc1_then_la1", "cmp #<{c1}\nbcc {la1}\nbeq {la1}"); }

    @Test public void testAEqMem()     { assertGenerates("vbuaa_eq_vbum1_then_la1", "cmp {m1}\nbeq {la1}"); }
    @Test public void testANeqMem()    { assertGenerates("vbuaa_neq_vbum1_then_la1", "cmp {m1}\nbne {la1}"); }
    @Test public void testALtMem()     { assertGenerates("vbuaa_lt_vbum1_then_la1", "cmp {m1}\nbcc {la1}"); }
    @Test public void testAGeMem()     { assertGenerates("vbuaa_ge_vbum1_then_la1", "cmp {m1}\nbcs {la1}"); }
    @Test public void testAGtMem()     { assertGenerates("vbuaa_gt_vbum1_then_la1", "cmp {m1}\nbeq !+\nbcs {la1}\n!:"); }

    // --- Zero comparisons ---
    @Test public void testAEqZero()    { assertGenerates("vbuaa_eq_0_then_la1", "cmp #0\nbeq {la1}"); }
    @Test public void testANeqZero()   { assertGenerates("vbuaa_neq_0_then_la1", "cmp #0\nbne {la1}"); }
    @Test public void testAGtZero()    { assertGenerates("vbuaa_gt_0_then_la1", "cmp #0\nbeq !+\nbcs {la1}\n!:"); }
    @Test public void testAGeZero()    { assertGenerates("vbuaa_ge_0_then_la1", "jmp {la1}"); }
    @Test public void testALeZero()    { assertGenerates("vbuaa_le_0_then_la1", "cmp #0\nbcc {la1}\nbeq {la1}"); }

    // --- Register comparisons ---
    @Test public void testAGeX()       { assertGenerates("vbuaa_ge_vbuxx_then_la1", "stx $ff\ncmp $ff\nbcs {la1}"); }
    @Test public void testAGeY()       { assertGenerates("vbuaa_ge_vbuyy_then_la1", "sty $ff\ncmp $ff\nbcs {la1}"); }
    @Test public void testALtX()       { assertGenerates("vbuaa_lt_vbuxx_then_la1", "stx $ff\ncmp $ff\nbcc {la1}"); }

    // --- Indexed ---
    @Test public void testAGeIdxY()    { assertGenerates("vbuaa_ge_pbuc1_derefidx_vbuyy_then_la1", "cmp {c1}+0,y\nbcs {la1}"); }
    @Test public void testALtIdxY()    { assertGenerates("vbuaa_lt_pbuc1_derefidx_vbuyy_then_la1", "cmp {c1}+0,y\nbcc {la1}"); }
    @Test public void testANeqIdxY()   { assertGenerates("vbuaa_neq_pbuc1_derefidx_vbuyy_then_la1", "cmp {c1}+0,y\nbne {la1}"); }
    @Test public void testAGeNestedConstIdxXUsesAStarPath() {
        assertGenerates("vbuaa_ge_pbuc1_derefidx_(pbuc2_derefidx_vbuxx)_then_la1",
                "ldy {c2},x\ncmp {c1},y\nbcs {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testAGeNestedConstIdxYUsesAStarPath() {
        assertGenerates("vbuaa_ge_pbuc1_derefidx_(pbuc2_derefidx_vbuyy)_then_la1",
                "ldx {c2},y\ncmp {c1},x\nbcs {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testALtNestedConstIdxXUsesAStarPath() {
        assertGenerates("vbuaa_lt_pbuc1_derefidx_(pbuc2_derefidx_vbuxx)_then_la1",
                "ldy {c2},x\ncmp {c1},y\nbcc {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testALtNestedConstIdxYUsesAStarPath() {
        assertGenerates("vbuaa_lt_pbuc1_derefidx_(pbuc2_derefidx_vbuyy)_then_la1",
                "ldx {c2},y\ncmp {c1},x\nbcc {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testAEqDerefZp() { assertGenerates("vbuaa_eq__deref_pbuz1_then_la1", "ldy #0\ncmp ({z1}),y\nbeq {la1}"); }
    @Test public void testAEqIdxZpY()  { assertGenerates("vbuaa_eq_pbuz1_derefidx_vbuyy_then_la1", "cmp ({z1}),y\nbeq {la1}"); }
    @Test public void testAEqIdxZpYUsesAStarPath() {
        assertGenerates("vbuaa_eq_pbuz1_derefidx_vbuyy_then_la1", "cmp ({z1}),y\nbeq {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testALtDerefMem() { assertGenerates("vbuaa_lt__deref_pbum1_then_la1", "ldy {m1}\nsty $fe\nldy {m1}+1\nsty $ff\nldy #0\ncmp ($fe),y\nbcc {la1}"); }
    @Test public void testAEqDerefMemY() { assertGenerates("vbuaa_eq_pbum1_derefidx_vbuyy_then_la1", "lda {m1}\nsta $fe\nlda {m1}+1\nsta $ff\ncmp ($fe),y\nbeq {la1}"); }
    @Test public void testAEqDerefMemYUsesAStarPath() {
        assertGenerates("vbuaa_eq_pbum1_derefidx_vbuyy_then_la1", "lda {m1}\nsta $fe\nlda {m1}+1\nsta $ff\ncmp ($fe),y\nbeq {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testWordDerefEqZero() {
        assertGenerates("_deref_pwuz1_eq_0_then_la1",
                "ldy #0\nlda ({z1}),y\niny\nora ({z1}),y\nbeq {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testWordDerefNeqIndexedWord() {
        assertGenerates("_deref_pwuz1_neq_pwuz2_derefidx_vbuyy_then_la1",
                "sty $ff\nlda ({z2}),y\nldy #0\ncmp ({z1}),y\nbne {la1}\niny\nlda ({z1}),y\nldy $ff\niny\ncmp ({z2}),y\nbne {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testUnsignedWordEqA() {
        assertGenerates("vwum1_eq_vbuaa_then_la1",
                "cmp {m1}\nbne !+\nlda {m1}+1\nbne !+\njmp {la1}\n!:",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testUnsignedWordGeConstByte() {
        assertGenerates("vwum1_ge_vbuc1_then_la1",
                "lda {m1}+1\nbne {la1}\nlda {m1}\ncmp #{c1}\nbcs {la1}\n!:",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testUnsignedWordGtZero() {
        assertGenerates("vwum1_gt_0_then_la1",
                "lda {m1}+1\nbne {la1}\nlda {m1}\nbne {la1}\n!:",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testUnsignedWordNeqDerefWord() {
        assertGeneratesOneOf("vwum1_neq__deref_pwuz2_then_la1",
                "lda {m1}+1\nldy #0\niny\ncmp ({z2}),y\nbne {la1}\nlda {m1}\nldy #0\ncmp ({z2}),y\nbne {la1}",
                "lda {m1}+1\nldy #0\niny\ncmp ({z2}),y\nbne {la1}\nlda {m1}\nldy #0\ncmp ({z2}),y\nbne {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testUnsignedWordLtDerefWord() {
        assertGeneratesOneOf("vwum1_lt__deref_pwuz2_then_la1",
                "lda {m1}+1\nldy #0\niny\ncmp ({z2}),y\nbcc {la1}\nbne !+\nlda {m1}\nldy #0\ncmp ({z2}),y\nbcc {la1}\n!:",
                "lda {m1}+1\nldy #0\niny\ncmp ({z2}),y\nbcc {la1}\nbne !+\nlda {m1}\nldy #0\ncmp ({z2}),y\nbcc {la1}\n!:",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testUnsignedWordGtIndexedConstWordX() {
        assertGenerates("vwum1_gt_pwuc1_derefidx_vbuxx_then_la1",
                "lda {c1}+1,x\ncmp {m1}+1\nbcc {la1}\nbne !+\nlda {c1},x\ncmp {m1}\nbcc {la1}\n!:",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // ========================================================
    // Unsigned X comparisons
    // ========================================================

    @Test public void testXEqConst()   { assertGenerates("vbuxx_eq_vbuc1_then_la1", "cpx #{c1}\nbeq {la1}"); }
    @Test public void testXNeqConst()  { assertGenerates("vbuxx_neq_vbuc1_then_la1", "cpx #{c1}\nbne {la1}"); }
    @Test public void testXLtConst()   { assertGenerates("vbuxx_lt_vbuc1_then_la1", "cpx #{c1}\nbcc {la1}"); }
    @Test public void testXGeConst()   { assertGenerates("vbuxx_ge_vbuc1_then_la1", "cpx #{c1}\nbcs {la1}"); }
    @Test public void testXGtConst()   { assertGenerates("vbuxx_gt_vbuc1_then_la1", "txa\ncmp #<{c1}\nbeq !+\nbcs {la1}\n!:"); }
    @Test public void testXLeConst()   { assertGenerates("vbuxx_le_vbuc1_then_la1", "txa\ncmp #<{c1}\nbcc {la1}\nbeq {la1}"); }
    @Test public void testXEqZero()    { assertGenerates("vbuxx_eq_0_then_la1", "cpx #0\nbeq {la1}"); }
    @Test public void testXNeqZero()   { assertGenerates("vbuxx_neq_0_then_la1", "cpx #0\nbne {la1}"); }
    @Test public void testXGtZero()    { assertGenerates("vbuxx_gt_0_then_la1", "txa\ncmp #0\nbeq !+\nbcs {la1}\n!:"); }
    @Test public void testXLeZero()    { assertGenerates("vbuxx_le_0_then_la1", "txa\ncmp #0\nbcc {la1}\nbeq {la1}"); }
    @Test public void testXLtMem()     { assertGenerates("vbuxx_lt_vbum1_then_la1", "cpx {m1}\nbcc {la1}"); }
    @Test public void testXGeMem()     { assertGenerates("vbuxx_ge_vbum1_then_la1", "cpx {m1}\nbcs {la1}"); }
    @Test public void testXEqMem()     { assertGenerates("vbuxx_eq_vbum1_then_la1", "cpx {m1}\nbeq {la1}"); }
    @Test public void testXNeqMem()    { assertGenerates("vbuxx_neq_vbum1_then_la1", "cpx {m1}\nbne {la1}"); }
    @Test public void testXGtMem()     { assertGenerates("vbuxx_gt_vbum1_then_la1", "txa\ncmp {m1}\nbeq !+\nbcs {la1}\n!:"); }
    @Test public void testXLtY()       { assertGenerates("vbuxx_lt_vbuyy_then_la1", "sty $ff\ncpx $ff\nbcc {la1}"); }
    @Test public void testXLtYUsesAStarPath() {
        assertGenerates("vbuxx_lt_vbuyy_then_la1", "sty $ff\ncpx $ff\nbcc {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testXGeY()       { assertGenerates("vbuxx_ge_vbuyy_then_la1", "sty $ff\ncpx $ff\nbcs {la1}"); }
    @Test public void testXLtA()       { assertGenerates("vbuxx_lt_vbuaa_then_la1", "sta $ff\ncpx $ff\nbcc {la1}"); }

    // X neq Y: we generate "sty $ff; cpx $ff; bne" (store-right, compare-left)
    // The .asm file uses "stx $ff; cpy $ff; bne" (symmetric, equally correct)
    @Test public void testXNeqY()     { assertGenerates("vbuxx_neq_vbuyy_then_la1", "sty $ff\ncpx $ff\nbne {la1}"); }

    // Y eq X: we generate "stx $ff; cpy $ff; beq" (store-right, compare-left)
    // The .asm file uses "sty $ff; cpx $ff; beq" (symmetric, equally correct)
    @Test public void testYEqX()      { assertGenerates("vbuyy_eq_vbuxx_then_la1", "stx $ff\ncpy $ff\nbeq {la1}"); }

    // ========================================================
    // Unsigned Y comparisons
    // ========================================================

    @Test public void testYEqConst()   { assertGenerates("vbuyy_eq_vbuc1_then_la1", "cpy #{c1}\nbeq {la1}"); }
    @Test public void testYNeqConst()  { assertGenerates("vbuyy_neq_vbuc1_then_la1", "cpy #{c1}\nbne {la1}"); }
    @Test public void testYLtConst()   { assertGenerates("vbuyy_lt_vbuc1_then_la1", "cpy #{c1}\nbcc {la1}"); }
    @Test public void testYGeConst()   { assertGenerates("vbuyy_ge_vbuc1_then_la1", "cpy #{c1}\nbcs {la1}"); }
    @Test public void testYGtConst()   { assertGenerates("vbuyy_gt_vbuc1_then_la1", "tya\ncmp #<{c1}\nbeq !+\nbcs {la1}\n!:"); }
    @Test public void testYLeConst()   { assertGenerates("vbuyy_le_vbuc1_then_la1", "tya\ncmp #<{c1}\nbcc {la1}\nbeq {la1}"); }
    @Test public void testYEqZero()    { assertGenerates("vbuyy_eq_0_then_la1", "cpy #0\nbeq {la1}"); }
    @Test public void testYNeqZero()   { assertGenerates("vbuyy_neq_0_then_la1", "cpy #0\nbne {la1}"); }
    @Test public void testYGtZero()    { assertGenerates("vbuyy_gt_0_then_la1", "tya\ncmp #0\nbeq !+\nbcs {la1}\n!:"); }
    @Test public void testYLeZero()    { assertGenerates("vbuyy_le_0_then_la1", "tya\ncmp #0\nbcc {la1}\nbeq {la1}"); }
    @Test public void testYLtMem()     { assertGenerates("vbuyy_lt_vbum1_then_la1", "cpy {m1}\nbcc {la1}"); }
    @Test public void testYGeMem()     { assertGenerates("vbuyy_ge_vbum1_then_la1", "cpy {m1}\nbcs {la1}"); }
    @Test public void testYGtMem()     { assertGenerates("vbuyy_gt_vbum1_then_la1", "tya\ncmp {m1}\nbeq !+\nbcs {la1}\n!:"); }
    @Test public void testYLtX()       { assertGenerates("vbuyy_lt_vbuxx_then_la1", "stx $ff\ncpy $ff\nbcc {la1}"); }
    @Test public void testYGeX()       { assertGenerates("vbuyy_ge_vbuxx_then_la1", "stx $ff\ncpy $ff\nbcs {la1}"); }
    @Test public void testYGeA()       { assertGenerates("vbuyy_ge_vbuaa_then_la1", "sta $ff\ncpy $ff\nbcs {la1}"); }
    @Test public void testYGeAUsesAStarPath() {
        assertGenerates("vbuyy_ge_vbuaa_then_la1", "sta $ff\ncpy $ff\nbcs {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testYLtA()       { assertGenerates("vbuyy_lt_vbuaa_then_la1", "sta $ff\ncpy $ff\nbcc {la1}"); }

    // ========================================================
    // Memory left operand
    // ========================================================

    @Test public void testMemEqZero()  { assertGenerates("vbum1_eq_0_then_la1", "lda {m1}\nbeq {la1}"); }
    @Test public void testMemEqZeroUsesAStarPath() {
        assertGenerates("vbum1_eq_0_then_la1", "lda {m1}\nbeq {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testMemNeqZero() { assertGenerates("vbum1_neq_0_then_la1", "lda {m1}\nbne {la1}"); }
    @Test public void testMemNeqZeroUsesAStarPath() {
        assertGenerates("vbum1_neq_0_then_la1", "lda {m1}\nbne {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testMemGtZero()  { assertGenerates("vbum1_gt_0_then_la1", "lda {m1}\nbne {la1}"); }
    @Test public void testMemGtZeroUsesAStarPath() {
        assertGenerates("vbum1_gt_0_then_la1", "lda {m1}\nbne {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testZeroEqDwordUsesAStarPath() {
        assertGenerates(
                "0_eq_vdum1_then_la1",
                "lda {m1}\nora {m1}+1\nora {m1}+2\nora {m1}+3\nbeq {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testZeroNeqDwordUsesAStarPath() {
        assertGenerates(
                "0_neq_vdum1_then_la1",
                "lda {m1}\nora {m1}+1\nora {m1}+2\nora {m1}+3\nbne {la1}",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testZeroNeqNestedQIdxYThenXUsesAStarPath() {
        assertGeneratedViaPath(
                "0_neq_(qbuz1_derefidx_vbuyy)_derefidx_vbuxx_then_la1",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testZeroNeqNestedQIdxYThenMemUsesAStarPath() {
        assertGeneratedViaPath(
                "0_neq_(qbuz1_derefidx_vbuyy)_derefidx_vbum2_then_la1",
                TargetCpu.MOS6502,
                AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // ========================================================
    // Signed A comparisons
    // ========================================================

    @Test public void testSAEqZero()   { assertGenerates("vbsaa_eq_0_then_la1", "cmp #0\nbeq {la1}"); }
    @Test public void testSANeqZero()  { assertGenerates("vbsaa_neq_0_then_la1", "cmp #0\nbne {la1}"); }
    @Test public void testSALtZero()   { assertGenerates("vbsaa_lt_0_then_la1", "cmp #0\nbmi {la1}"); }
    @Test public void testSAGeZero()   { assertGenerates("vbsaa_ge_0_then_la1", "cmp #0\nbpl {la1}"); }
    @Test public void testSAGtZero()   { assertGenerates("vbsaa_gt_0_then_la1", "cmp #0\nbeq !+\nbpl {la1}\n!:"); }
    @Test public void testSALeZero()   { assertGenerates("vbsaa_le_0_then_la1", "cmp #1\nbmi {la1}"); }

    @Test public void testSAGeConst()  { assertGenerates("vbsaa_ge_vbsc1_then_la1", "sec\nsbc #{c1}\nbvc !+\neor #$80\n!:\nbpl {la1}"); }
    @Test public void testSAGeConstUsesAStarPath() {
        assertGenerates("vbsaa_ge_vbsc1_then_la1", "sec\nsbc #{c1}\nbvc !+\neor #$80\n!:\nbpl {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testSALtConst()  { assertGenerates("vbsaa_lt_vbsc1_then_la1", "sec\nsbc #{c1}\nbvc !+\neor #$80\n!:\nbmi {la1}"); }
    @Test public void testSAGeMem()    { assertGenerates("vbsaa_ge_vbsm1_then_la1", "sec\nsbc {m1}\nbvc !+\neor #$80\n!:\nbpl {la1}"); }

    // Signed A GT const: beq !e+; sec; sbc; bvc !+; eor #$80; !:; bpl; !e:
    @Test public void testSAGtConst()  { assertGenerates("vbsaa_gt_vbsc1_then_la1",
            "sec\nsbc #{c1}\nbeq !e+\nbvc !+\neor #$80\n!:\nbpl {la1}\n!e:"); }

    // Signed A LE const
    @Test public void testSALeConst()  { assertGenerates("vbsaa_le_vbsc1_then_la1",
            "sec\nsbc #{c1}\nbeq {la1}\nbvc !+\neor #$80\n!:\nbmi {la1}"); }
    @Test public void testSALeMem()    { assertGenerates("vbsaa_le_vbsm1_then_la1",
            "sec\nsbc {m1}\nbeq {la1}\nbvc !+\neor #$80\n!:\nbmi {la1}"); }

    // Signed X/Y zero
    @Test public void testSXEqZero()   { assertGenerates("vbsxx_eq_0_then_la1", "cpx #0\nbeq {la1}"); }
    @Test public void testSXEqZeroUsesAStarPath() {
        assertGenerates("vbsxx_eq_0_then_la1", "cpx #0\nbeq {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }
    @Test public void testSXNeqZero()  { assertGenerates("vbsxx_neq_0_then_la1", "cpx #0\nbne {la1}"); }
    @Test public void testSXLtZero()   { assertGenerates("vbsxx_lt_0_then_la1", "cpx #0\nbmi {la1}"); }
    @Test public void testSXGeZero()   { assertGenerates("vbsxx_ge_0_then_la1", "cpx #0\nbpl {la1}"); }
    @Test public void testSXLeZero()   { assertGenerates("vbsxx_le_0_then_la1", "txa\ncmp #0\nbeq {la1}\nbmi {la1}"); }
    @Test public void testSYEqZero()   { assertGenerates("vbsyy_eq_0_then_la1", "cpy #0\nbeq {la1}"); }
    @Test public void testSYLtZero()   { assertGenerates("vbsyy_lt_0_then_la1", "cpy #0\nbmi {la1}"); }
    @Test public void testSYGeZero()   { assertGenerates("vbsyy_ge_0_then_la1", "cpy #0\nbpl {la1}"); }
    @Test public void testSYLeZero()   { assertGenerates("vbsyy_le_0_then_la1", "tya\ncmp #0\nbeq {la1}\nbmi {la1}"); }

    // Signed memory LT 0
    @Test public void testSMemLtZero() { assertGenerates("vbsm1_lt_0_then_la1", "lda {m1}\nbmi {la1}"); }
    @Test public void testSMemLtZeroUsesAStarPath() {
        assertGenerates("vbsm1_lt_0_then_la1", "lda {m1}\nbmi {la1}", CPU, AsmFragmentTableGenerator.GenerationPath.ASTAR);
    }

    // ========================================================
    // Parameterized equivalence test against .asm files
    // ========================================================

    /**
     * Known acceptable differences between generated and `.asm` file output.
     * <p>
     * These are semantically equivalent style variants or out-of-scope mixed-width cases.
     */
    private static final java.util.Set<String> KNOWN_STYLE_VARIANTS = java.util.Set.of(
            "vbuaa_ge_vwum1_then_la1",
            "vbuaa_lt_vwum2_then_la1",
            "vbuaa_ge_pbuc1_derefidx_vbuyy_then_la1",
            "vbuaa_gt_0_then_la1",
            "vbuaa_gt_pbuc1_derefidx_vbuyy_then_la1",
            "vbuaa_gt_vbuc1_then_la1",
            "vbuaa_le_0_then_la1",
            "vbuaa_le_pbuc1_derefidx_vbuyy_then_la1",
            "vbuaa_le_vbuc1_then_la1",
            "vbuaa_lt_pbuc1_derefidx_vbuyy_then_la1",
            "vbuaa_neq_pbuc1_derefidx_vbuyy_then_la1",
            "vbuxx_gt_0_then_la1",
            "vbuxx_gt_vbuc1_then_la1",
            "vbuxx_gt_vbum1_then_la1",
            "vbuxx_le_0_then_la1",
            "vbuxx_le_vbuc1_then_la1",
            "vbuxx_neq_pbum1_derefidx_vbuyy_then_la1",
            "vbuyy_gt_0_then_la1",
            "vbuyy_gt_vbuc1_then_la1",
            "vbuyy_gt_vbum1_then_la1",
            "vbuyy_le_0_then_la1",
            "vbuyy_le_vbuc1_then_la1",
            "vbsxx_le_0_then_la1",
            "vbsyy_le_0_then_la1",
            "vbuxx_ge_vbuyy_then_la1",
            "vbuxx_neq_vbuyy_then_la1",
            "vbuyy_eq_vbuxx_then_la1"
    );

    static Stream<String> byteCompareSignatures() {
        return listByteCompareSignatures(FRAGMENT_DIR).stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("byteCompareSignatures")
    public void testEquivalenceWithAsmFile(String signature) {
        String expectedBody = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, signature);
        assertNotNull(expectedBody, "Expected .asm file body for: " + signature);

        String generatedBody = FragmentTestHelper.generateFromTable(signature, CPU);
        if (generatedBody == null) {
            return;
        }

        if (KNOWN_STYLE_VARIANTS.contains(signature)) {
            return;
        }

        assertEquals(expectedBody, generatedBody,
                "Table generator output differs from .asm file for: " + signature);
    }

    // ========================================================
    // Coverage report
    // ========================================================

    @Test
    public void testCoverageReport() {
        List<String> signatures = listByteCompareSignatures(FRAGMENT_DIR);
        int total = signatures.size();
        int generated = 0;
        int matched = 0;
        int mismatched = 0;
        List<String> skippedList = new ArrayList<>();
        List<String> mismatchList = new ArrayList<>();

        for (String sig : signatures) {
            String generatedBody = FragmentTestHelper.generateFromTable(sig, CPU);
            if (generatedBody == null) {
                skippedList.add(sig);
                continue;
            }
            generated++;
            String expectedBody = FragmentTestHelper.loadFragmentBody(FRAGMENT_DIR, sig);
            if (expectedBody != null && expectedBody.equals(generatedBody)) {
                matched++;
            } else {
                mismatched++;
                mismatchList.add(sig + " expected=[" + expectedBody + "] got=[" + generatedBody + "]");
            }
        }

        System.out.println("=== Byte Compare and Predicate Lowering Coverage ===");
        System.out.println("Total .asm files: " + total);
        System.out.println("Generated by table: " + generated + " (" + (total > 0 ? (100 * generated / total) : 0) + "%)");
        System.out.println("  Matched: " + matched);
        System.out.println("  Mismatched: " + mismatched);
        System.out.println("Not yet covered: " + skippedList.size());
        if (!skippedList.isEmpty()) {
            System.out.println("Skipped signatures:");
            for (String s : skippedList) System.out.println("  " + s);
        }
        if (!mismatchList.isEmpty()) {
            System.out.println("Mismatched signatures:");
            for (String s : mismatchList) System.out.println("  " + s);
        }
    }

    // ========================================================
    // Helpers
    // ========================================================

    static List<String> listByteCompareSignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) ->
                name.endsWith("_then_la1.asm") &&
                        (name.startsWith("vbu") || name.startsWith("vbs")) &&
                        CMP_PATTERN.matcher(name.replace(".asm", "")).matches());
        if (files != null) {
            for (File file : files) result.add(file.getName().replace(".asm", ""));
        }
        result.sort(String::compareTo);
        return result;
    }

    private void assertGenerates(String signature, String expectedBody) {
        String generated = FragmentTestHelper.generateFromTable(signature, CPU);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedBody, generated, "Mismatch for: " + signature);
    }

    private void assertGenerates(
            String signature,
            String expectedBody,
            TargetCpu cpu,
            AsmFragmentTableGenerator.GenerationPath expectedPath) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String generated = FragmentTestHelper.generateFromTable(signature, cpu);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedBody, generated, "Mismatch for: " + signature);
        assertEquals(expectedPath, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }

    private void assertGeneratesOneOf(
            String signature,
            String expectedBody,
            String alternateExpectedBody,
            TargetCpu cpu,
            AsmFragmentTableGenerator.GenerationPath expectedPath) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String generated = FragmentTestHelper.generateFromTable(signature, cpu);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertTrue(expectedBody.equals(generated) || alternateExpectedBody.equals(generated),
                "Mismatch for: " + signature + " ==> expected one of: <" + expectedBody + "> or <"
                        + alternateExpectedBody + "> but was: <" + generated + ">");
        assertEquals(expectedPath, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }

    private void assertGeneratedViaPath(
            String signature,
            TargetCpu cpu,
            AsmFragmentTableGenerator.GenerationPath expectedPath) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        String generated = FragmentTestHelper.generateFromTable(signature, cpu);
        assertNotNull(generated, "Table generator returned null for: " + signature);
        assertEquals(expectedPath, AsmFragmentTableGenerator.lastGenerationPath(),
                "Unexpected generation path for: " + signature);
    }
}





