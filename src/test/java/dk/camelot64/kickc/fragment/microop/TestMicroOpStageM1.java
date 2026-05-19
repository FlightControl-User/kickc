package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Stage M1 micro-op infrastructure.
 * <p>
 * Verifies that:
 * <ul>
 *   <li>Every {@link MicroOp} type lowers without throwing on {@link CpuTargetMos6502}.</li>
 *   <li>{@link CpuTargetWdc65c02} produces shorter code for the key overridden micro-ops.</li>
 *   <li>{@link CpuTargetMos6502x} produces code identical to the mos6502 baseline (no peepholes yet).</li>
 *   <li>{@link CpuTargetRegistry} resolves each {@link TargetCpu} to the correct implementation.</li>
 *   <li>{@link MicroOps} builder chains correctly and produces ordered output.</li>
 *   <li>{@link AsmLines} joins lines with {@code \n} and strips blanks.</li>
 * </ul>
 * Stage M1 does not wire the IR into {@link dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator};
 * these tests exercise the micro-op types in isolation.
 * <p>
 * See [FRAG-MICROOP-MIGRATION] step 1 and per-phase acceptance criteria in [FRAG-MICROOP-PHASE-REWORK].
 */
class TestMicroOpStageM1 {

    private static final CpuTargetMos6502   MOS6502   = CpuTargetMos6502.INSTANCE;
    private static final CpuTargetMos6502x  MOS6502X  = CpuTargetMos6502x.INSTANCE;
    private static final CpuTargetWdc65c02  WDC65C02  = CpuTargetWdc65c02.INSTANCE;

    // =========================================================================
    // CpuTargetRegistry
    // =========================================================================

    @Test
    void registry_resolves_all_TargetCpu_values() {
        for (TargetCpu cpu : TargetCpu.values()) {
            CpuTarget target = CpuTargetRegistry.of(cpu);
            assertNotNull(target, "No CpuTarget registered for " + cpu);
        }
    }

    @Test
    void registry_mos6502_maps_to_baseline() {
        assertSame(CpuTargetMos6502.INSTANCE, CpuTargetRegistry.of(TargetCpu.MOS6502));
        assertSame(CpuTargetMos6502.INSTANCE, CpuTargetRegistry.of(TargetCpu.ROM6502));
    }

    @Test
    void registry_mos6502x_maps_to_undoc() {
        assertSame(CpuTargetMos6502x.INSTANCE, CpuTargetRegistry.of(TargetCpu.MOS6502X));
        assertSame(CpuTargetMos6502x.INSTANCE, CpuTargetRegistry.of(TargetCpu.ROM6502X));
    }

    @Test
    void registry_wdc65c02_maps_to_65c02() {
        assertSame(CpuTargetWdc65c02.INSTANCE, CpuTargetRegistry.of(TargetCpu.WDC65C02));
    }

    // =========================================================================
    // CpuTarget IDs
    // =========================================================================

    @Test
    void ids_are_correct() {
        assertEquals("mos6502",  MOS6502.getId());
        assertEquals("mos6502x", MOS6502X.getId());
        assertEquals("wdc65c02", WDC65C02.getId());
    }

    // =========================================================================
    // AsmLines helpers
    // =========================================================================

    @Test
    void asmLines_toAsmBody_joins_with_newline() {
        AsmLines lines = AsmLines.of("lda #0", "sta {m1}");
        assertEquals("lda #0\nsta {m1}", lines.toAsmBody());
    }

    @Test
    void asmLines_toAsmBody_skips_blank_lines() {
        AsmLines lines = AsmLines.of("lda {m1}", "", "sta {m2}");
        assertEquals("lda {m1}\nsta {m2}", lines.toAsmBody());
    }

    @Test
    void asmLines_of_splits_embedded_newlines() {
        AsmLines lines = AsmLines.of("lda {m1}\nsta {m2}");
        assertEquals(2, lines.getLines().size());
        assertEquals("lda {m1}", lines.getLines().get(0));
        assertEquals("sta {m2}", lines.getLines().get(1));
    }

    // =========================================================================
    // MicroOps builder
    // =========================================================================

    @Test
    void sequence_preserves_order() {
        MicroOps seq = MicroOps.builder()
                .add(new MicroOp.Clc())
                .add(new MicroOp.Load(RegisterId.A, Addr.abs("m1")))
                .add(new MicroOp.Adc(Addr.abs("m2")))
                .add(new MicroOp.Store(RegisterId.A, Addr.abs("m3")))
                .build();
        assertEquals(4, seq.getOps().size());
        assertInstanceOf(MicroOp.Clc.class,   seq.getOps().get(0));
        assertInstanceOf(MicroOp.Load.class,  seq.getOps().get(1));
        assertInstanceOf(MicroOp.Adc.class,   seq.getOps().get(2));
        assertInstanceOf(MicroOp.Store.class, seq.getOps().get(3));
    }

    @Test
    void sequence_lowerAll_produces_expected_body() {
        MicroOps seq = MicroOps.builder()
                .add(new MicroOp.Clc())
                .add(new MicroOp.Load(RegisterId.A, Addr.abs("m1")))
                .add(new MicroOp.Adc(Addr.abs("m2")))
                .add(new MicroOp.Store(RegisterId.A, Addr.abs("m3")))
                .build();
        String body = MOS6502.lowerAll(seq).toAsmBody();
        assertEquals("clc\nlda {m1}\nadc {m2}\nsta {m3}", body);
    }

    // =========================================================================
    // Addr formatting
    // =========================================================================

    @Test
    void fmtAddr_abs()       { assertEquals("{m1}",        MOS6502.fmtAddr(Addr.abs("m1"))); }
    @Test
    void fmtAddr_absOff()    { assertEquals("{m1}+2",      MOS6502.fmtAddr(Addr.absOff("m1", 2))); }
    @Test
    void fmtAddr_absOff_0()  { assertEquals("{m1}",        MOS6502.fmtAddr(Addr.absOff("m1", 0))); }
    @Test
    void fmtAddr_zp()        { assertEquals("{z1}",        MOS6502.fmtAddr(Addr.zp("z1"))); }
    @Test
    void fmtAddr_zpOff()     { assertEquals("{z1}+1",      MOS6502.fmtAddr(Addr.zpOff("z1", 1))); }
    @Test
    void fmtAddr_immStr()    { assertEquals("#0",          MOS6502.fmtAddr(Addr.imm("#0"))); }
    @Test
    void fmtAddr_immInt_0()  { assertEquals("#$00",        MOS6502.fmtAddr(Addr.imm(0))); }
    @Test
    void fmtAddr_immInt_ff() { assertEquals("#$ff",        MOS6502.fmtAddr(Addr.imm(255))); }
    @Test
    void fmtAddr_immInt_7f() { assertEquals("#$7f",        MOS6502.fmtAddr(Addr.imm(0x7f))); }
    @Test
    void fmtAddr_absIdxX()   { assertEquals("{c1},x",      MOS6502.fmtAddr(new Addr.AbsIdxX("c1"))); }
    @Test
    void fmtAddr_absIdxY()   { assertEquals("{c1},y",      MOS6502.fmtAddr(new Addr.AbsIdxY("c1"))); }
    @Test
    void fmtAddr_zpIndY()    { assertEquals("({z1}),y",    MOS6502.fmtAddr(new Addr.ZpIndY("z1"))); }
    @Test
    void fmtAddr_zpInd()     { assertEquals("({z1})",      MOS6502.fmtAddr(new Addr.ZpInd("z1"))); }
    @Test
    void fmtAddr_acc()       { assertEquals("a",           MOS6502.fmtAddr(Addr.acc())); }

    // =========================================================================
    // Loads and stores — mos6502 baseline
    // =========================================================================

    @Test
    void load_a_abs()   { assertEmits(MOS6502, new MicroOp.Load(RegisterId.A, Addr.abs("m1")), "lda {m1}"); }
    @Test
    void load_x_abs()   { assertEmits(MOS6502, new MicroOp.Load(RegisterId.X, Addr.abs("m1")), "ldx {m1}"); }
    @Test
    void load_y_zp()    { assertEmits(MOS6502, new MicroOp.Load(RegisterId.Y, Addr.zp("z1")),  "ldy {z1}"); }
    @Test
    void loadImm_a()    { assertEmits(MOS6502, new MicroOp.LoadImm(RegisterId.A, "#0"),         "lda #0"); }
    @Test
    void store_a_abs()  { assertEmits(MOS6502, new MicroOp.Store(RegisterId.A, Addr.abs("m1")), "sta {m1}"); }
    @Test
    void store_x_zp()   { assertEmits(MOS6502, new MicroOp.Store(RegisterId.X, Addr.zp("z1")), "stx {z1}"); }

    @Test
    void storeZero_mos6502_emits_lda_then_sta() {
        assertEmitsBody(MOS6502, new MicroOp.StoreZero(Addr.abs("m1")), "lda #0\nsta {m1}");
    }

    @Test
    void storeZero_wdc65c02_emits_stz() {
        assertEmits(WDC65C02, new MicroOp.StoreZero(Addr.abs("m1")), "stz {m1}");
    }

    @Test
    void storeZero_mos6502x_same_as_base() {
        assertEquals(
                MOS6502.lower(new MicroOp.StoreZero(Addr.abs("m1"))).toAsmBody(),
                MOS6502X.lower(new MicroOp.StoreZero(Addr.abs("m1"))).toAsmBody());
    }

    // =========================================================================
    // ALU — mos6502 baseline
    // =========================================================================

    @Test
    void adc_abs()  { assertEmits(MOS6502, new MicroOp.Adc(Addr.abs("m1")), "adc {m1}"); }
    @Test
    void sbc_zp()   { assertEmits(MOS6502, new MicroOp.Sbc(Addr.zp("z1")),  "sbc {z1}"); }
    @Test
    void and_imm()  { assertEmits(MOS6502, new MicroOp.And(Addr.imm("#$ff")), "and #$ff"); }
    @Test
    void ora_abs()  { assertEmits(MOS6502, new MicroOp.Ora(Addr.abs("m1")), "ora {m1}"); }
    @Test
    void eor_imm()  { assertEmits(MOS6502, new MicroOp.Eor(Addr.imm("#$ff")), "eor #$ff"); }

    // =========================================================================
    // Shifts / rotates
    // =========================================================================

    @Test
    void asl_acc()  { assertEmits(MOS6502, new MicroOp.Asl(Addr.acc()), "asl"); }
    @Test
    void lsr_acc()  { assertEmits(MOS6502, new MicroOp.Lsr(Addr.acc()), "lsr"); }
    @Test
    void rol_acc()  { assertEmits(MOS6502, new MicroOp.Rol(Addr.acc()), "rol"); }
    @Test
    void ror_acc()  { assertEmits(MOS6502, new MicroOp.Ror(Addr.acc()), "ror"); }
    @Test
    void asl_mem()  { assertEmits(MOS6502, new MicroOp.Asl(Addr.abs("m1")), "asl {m1}"); }
    @Test
    void lsr_zp()   { assertEmits(MOS6502, new MicroOp.Lsr(Addr.zp("z1")), "lsr {z1}"); }

    // =========================================================================
    // Register transfers
    // =========================================================================

    @Test
    void transfer_a_to_x() { assertEmits(MOS6502, new MicroOp.Transfer(RegisterId.A, RegisterId.X), "tax"); }
    @Test
    void transfer_a_to_y() { assertEmits(MOS6502, new MicroOp.Transfer(RegisterId.A, RegisterId.Y), "tay"); }
    @Test
    void transfer_x_to_a() { assertEmits(MOS6502, new MicroOp.Transfer(RegisterId.X, RegisterId.A), "txa"); }
    @Test
    void transfer_y_to_a() { assertEmits(MOS6502, new MicroOp.Transfer(RegisterId.Y, RegisterId.A), "tya"); }

    // =========================================================================
    // Stack — base 6502 vs 65C02
    // =========================================================================

    @Test
    void push_a_mos6502()          { assertEmits(MOS6502,  new MicroOp.Push(RegisterId.A), "pha"); }
    @Test
    void push_x_mos6502_via_txa()  { assertEmitsBody(MOS6502, new MicroOp.Push(RegisterId.X), "txa\npha"); }
    @Test
    void push_y_mos6502_via_tya()  { assertEmitsBody(MOS6502, new MicroOp.Push(RegisterId.Y), "tya\npha"); }
    @Test
    void push_x_wdc65c02_phx()     { assertEmits(WDC65C02, new MicroOp.Push(RegisterId.X), "phx"); }
    @Test
    void push_y_wdc65c02_phy()     { assertEmits(WDC65C02, new MicroOp.Push(RegisterId.Y), "phy"); }

    @Test
    void pull_a_mos6502()          { assertEmits(MOS6502,  new MicroOp.Pull(RegisterId.A), "pla"); }
    @Test
    void pull_x_mos6502_via_tax()  { assertEmitsBody(MOS6502, new MicroOp.Pull(RegisterId.X), "pla\ntax"); }
    @Test
    void pull_y_mos6502_via_tay()  { assertEmitsBody(MOS6502, new MicroOp.Pull(RegisterId.Y), "pla\ntay"); }
    @Test
    void pull_x_wdc65c02_plx()     { assertEmits(WDC65C02, new MicroOp.Pull(RegisterId.X), "plx"); }
    @Test
    void pull_y_wdc65c02_ply()     { assertEmits(WDC65C02, new MicroOp.Pull(RegisterId.Y), "ply"); }

    @Test
    void push_pull_info_available_on_mos6502() {
        assertNotNull(new MicroOp.Push(RegisterId.A).info(TargetCpu.MOS6502.getCpu65xx()));
        assertNotNull(new MicroOp.Push(RegisterId.X).info(TargetCpu.MOS6502.getCpu65xx()));
        assertNotNull(new MicroOp.Push(RegisterId.Y).info(TargetCpu.MOS6502.getCpu65xx()));
        assertNotNull(new MicroOp.Pull(RegisterId.A).info(TargetCpu.MOS6502.getCpu65xx()));
        assertNotNull(new MicroOp.Pull(RegisterId.X).info(TargetCpu.MOS6502.getCpu65xx()));
        assertNotNull(new MicroOp.Pull(RegisterId.Y).info(TargetCpu.MOS6502.getCpu65xx()));
        assertNotNull(new MicroOp.PushFlags().info(TargetCpu.MOS6502.getCpu65xx()));
        assertNotNull(new MicroOp.PullFlags().info(TargetCpu.MOS6502.getCpu65xx()));
    }

    // =========================================================================
    // Flag ops
    // =========================================================================

    @Test void clc() { assertEmits(MOS6502, new MicroOp.Clc(), "clc"); }
    @Test void sec() { assertEmits(MOS6502, new MicroOp.Sec(), "sec"); }
    @Test void cld() { assertEmits(MOS6502, new MicroOp.Cld(), "cld"); }
    @Test void sed() { assertEmits(MOS6502, new MicroOp.Sed(), "sed"); }
    @Test void cli() { assertEmits(MOS6502, new MicroOp.Cli(), "cli"); }
    @Test void sei() { assertEmits(MOS6502, new MicroOp.Sei(), "sei"); }
    @Test void clv() { assertEmits(MOS6502, new MicroOp.Clv(), "clv"); }

    // =========================================================================
    // Compare and branch
    // =========================================================================

    @Test
    void cmp_a_abs()  { assertEmits(MOS6502, new MicroOp.Cmp(RegisterId.A, Addr.abs("m1")), "cmp {m1}"); }
    @Test
    void cmp_x_imm()  { assertEmits(MOS6502, new MicroOp.Cmp(RegisterId.X, Addr.imm("#0")), "cpx #0"); }
    @Test
    void cmp_y_zp()   { assertEmits(MOS6502, new MicroOp.Cmp(RegisterId.Y, Addr.zp("z1")),  "cpy {z1}"); }

    @Test void branch_eq()   { assertEmits(MOS6502, new MicroOp.Branch(BranchCond.EQ,   "{la1}"), "beq {la1}"); }
    @Test void branch_neq()  { assertEmits(MOS6502, new MicroOp.Branch(BranchCond.NEQ,  "{la1}"), "bne {la1}"); }
    @Test void branch_ltu()  { assertEmits(MOS6502, new MicroOp.Branch(BranchCond.LT_U, "{la1}"), "bcc {la1}"); }
    @Test void branch_geu()  { assertEmits(MOS6502, new MicroOp.Branch(BranchCond.GE_U, "{la1}"), "bcs {la1}"); }
    @Test void branch_jump() { assertEmits(MOS6502, new MicroOp.Branch(BranchCond.JUMP, "{la1}"), "jmp {la1}"); }
    @Test void branch_bmi()  { assertEmits(MOS6502, new MicroOp.Branch(BranchCond.MINUS,"{la1}"), "bmi {la1}"); }
    @Test void branch_bpl()  { assertEmits(MOS6502, new MicroOp.Branch(BranchCond.PLUS, "{la1}"), "bpl {la1}"); }

    @Test
    void label() { assertEmits(MOS6502, new MicroOp.Label("!e:"), "!e:"); }

    // =========================================================================
    // Inc / Dec — mos6502 vs wdc65c02
    // =========================================================================

    @Test
    void inc_acc_mos6502_clc_adc()     { assertEmitsBody(MOS6502,  new MicroOp.Inc(Addr.acc()), "clc\nadc #1"); }
    @Test
    void inc_acc_wdc65c02_inc()        { assertEmits(WDC65C02, new MicroOp.Inc(Addr.acc()), "inc"); }
    @Test
    void dec_acc_mos6502_sec_sbc()     { assertEmitsBody(MOS6502,  new MicroOp.Dec(Addr.acc()), "sec\nsbc #1"); }
    @Test
    void dec_acc_wdc65c02_dec()        { assertEmits(WDC65C02, new MicroOp.Dec(Addr.acc()), "dec"); }
    @Test
    void inc_mem_abs()                 { assertEmits(MOS6502, new MicroOp.Inc(Addr.abs("m1")),   "inc {m1}"); }
    @Test
    void inc_mem_absOff()              { assertEmits(MOS6502, new MicroOp.Inc(Addr.absOff("m1",1)), "inc {m1}+1"); }
    @Test
    void dec_mem_zp()                  { assertEmits(MOS6502, new MicroOp.Dec(Addr.zp("z1")),    "dec {z1}"); }

    // =========================================================================
    // Raw ASM pass-through
    // =========================================================================

    @Test
    void rawAsm_passthrough() {
        assertEmits(MOS6502, new MicroOp.RawAsm("nop"), "nop");
    }

    // =========================================================================
    // Composite wide macro-ops
    // =========================================================================

    @Test
    void incWide_word() {
        // word inc: inc {m1}; bne !e+; inc {m1}+1; !e:
        assertEmitsBody(MOS6502, new MicroOp.IncWide("m1", 2),
                "inc {m1}\nbne !e+\ninc {m1}+1\n!e:");
    }

    @Test
    void incWide_dword() {
        String body = MOS6502.lower(new MicroOp.IncWide("m1", 4)).toAsmBody();
        // Should contain 3 bne !e+ and 1 final !e:
        assertEquals(3, countOccurrences(body, "bne !e+"), "Expected 3 bne !e+ for dword inc");
        assertTrue(body.endsWith("!e:"), "Should end with !e: label");
    }

    @Test
    void decWide_word() {
        // word dec: lda {m1}; bne !a+; dec {m1}+1; !a:; dec {m1}
        assertEmitsBody(MOS6502, new MicroOp.DecWide("m1", 2),
                "lda {m1}\nbne !a+\ndec {m1}+1\n!a:\ndec {m1}");
    }

    @Test
    void decWide_tword_has_correct_labels() {
        String body = MOS6502.lower(new MicroOp.DecWide("m1", 3)).toAsmBody();
        assertTrue(body.contains("!a+"), "tword dec should use !a+ label");
        assertTrue(body.contains("!b+"), "tword dec should use !b+ label");
        assertTrue(body.contains("!a:"), "tword dec should define !a: label");
        assertTrue(body.contains("!b:"), "tword dec should define !b: label");
    }

    @Test
    void loadWide_zero_fill_mos6502() {
        // Zero-fill word: lda #0; sta {m1}; lda #0; sta {m1}+1
        assertEmitsBody(MOS6502, new MicroOp.LoadWide("m1", null, 2),
                "lda #0\nsta {m1}\nlda #0\nsta {m1}+1");
    }

    @Test
    void loadWide_zero_fill_wdc65c02_uses_stz() {
        // WDC 65C02 zero-fill: stz {m1}; stz {m1}+1
        assertEmitsBody(WDC65C02, new MicroOp.LoadWide("m1", null, 2),
                "stz {m1}\nstz {m1}+1");
    }

    @Test
    void loadWide_copy() {
        assertEmitsBody(MOS6502, new MicroOp.LoadWide("m2", "m1", 2),
                "lda {m1}\nsta {m2}\nlda {m1}+1\nsta {m2}+1");
    }

    @Test
    void storeWide_const_word() {
        assertEmitsBody(MOS6502, new MicroOp.StoreWide("m1", "c1", 2),
                "lda #<{c1}\nsta {m1}\nlda #>{c1}\nsta {m1}+1");
    }

    @Test
    void addWide_word() {
        assertEmitsBody(MOS6502, new MicroOp.AddWide("m1", "m2", 2),
                "clc\nlda {m1}\nadc {m2}\nsta {m1}\nlda {m1}+1\nadc {m2}+1\nsta {m1}+1");
    }

    @Test
    void subWide_word() {
        assertEmitsBody(MOS6502, new MicroOp.SubWide("m1", "m2", 2),
                "sec\nlda {m1}\nsbc {m2}\nsta {m1}\nlda {m1}+1\nsbc {m2}+1\nsta {m1}+1");
    }

    @Test
    void shlWide_word() {
        assertEmitsBody(MOS6502, new MicroOp.ShlWide("m1", 2),
                "asl {m1}\nrol {m1}+1");
    }

    @Test
    void shlWide_dword() {
        String body = MOS6502.lower(new MicroOp.ShlWide("m1", 4)).toAsmBody();
        assertTrue(body.startsWith("asl {m1}"), "dword shl should start with asl");
        assertEquals(3, countOccurrences(body, "rol"), "dword shl should have 3 rol");
    }

    @Test
    void shrWide_word_unsigned() {
        assertEmitsBody(MOS6502, new MicroOp.ShrWide("m1", 2, false),
                "lsr {m1}+1\nror {m1}");
    }

    @Test
    void shrWide_word_signed() {
        assertEmitsBody(MOS6502, new MicroOp.ShrWide("m1", 2, true),
                "lda {m1}+1\ncmp #$80\nror {m1}+1\nror {m1}");
    }

    // =========================================================================
    // mos6502x produces same output as mos6502 in Stage M1 (no peepholes yet)
    // =========================================================================

    @Test
    void mos6502x_matches_mos6502_for_all_basic_ops() {
        MicroOp[] ops = {
                new MicroOp.Load(RegisterId.A, Addr.abs("m1")),
                new MicroOp.Store(RegisterId.A, Addr.abs("m1")),
                new MicroOp.StoreZero(Addr.abs("m1")),
                new MicroOp.Adc(Addr.abs("m2")),
                new MicroOp.Clc(),
                new MicroOp.Sec(),
                new MicroOp.Transfer(RegisterId.A, RegisterId.X),
                new MicroOp.Branch(BranchCond.EQ, "{la1}"),
                new MicroOp.Inc(Addr.abs("m1")),
                new MicroOp.Dec(Addr.abs("m1")),
                new MicroOp.IncWide("m1", 2),
                new MicroOp.DecWide("m1", 2),
        };
        for (MicroOp op : ops) {
            assertEquals(
                    MOS6502.lower(op).toAsmBody(),
                    MOS6502X.lower(op).toAsmBody(),
                    "mos6502x should match mos6502 for: " + op);
        }
    }


    // =========================================================================
    // Helpers
    // =========================================================================

    /** Assert that lowering {@code op} with {@code target} produces exactly one line: {@code expected}. */
    private static void assertEmits(CpuTarget target, MicroOp op, String expected) {
        AsmLines lines = target.lower(op);
        assertEquals(1, lines.getLines().size(),
                "Expected 1 line from " + target.getId() + " for " + op + ", got: " + lines.getLines());
        assertEquals(expected, lines.getLines().get(0),
                target.getId() + " lowering of " + op.getClass().getSimpleName());
    }

    /** Assert that lowering {@code op} with {@code target} produces the multi-line body {@code expected}. */
    private static void assertEmitsBody(CpuTarget target, MicroOp op, String expected) {
        String actual = target.lower(op).toAsmBody();
        assertEquals(expected, actual,
                target.getId() + " lowering of " + op.getClass().getSimpleName());
    }

    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) != -1) {
            count++;
            idx += needle.length();
        }
        return count;
    }
}

