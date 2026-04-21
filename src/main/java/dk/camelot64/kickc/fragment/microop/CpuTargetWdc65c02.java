package dk.camelot64.kickc.fragment.microop;

/**
 * WDC 65C02 CPU target.
 * <p>
 * Overrides the following micro-ops to use 65C02-specific instructions:
 * <ul>
 *   <li>{@link MicroOp.StoreZero} → {@code stz addr}
 *       (saves 2 bytes over {@code lda #0; sta addr})</li>
 *   <li>{@link MicroOp.Inc} on accumulator → {@code inc}
 *       (1 byte vs 4 bytes {@code clc; adc #1})</li>
 *   <li>{@link MicroOp.Dec} on accumulator → {@code dec}
 *       (1 byte vs 4 bytes {@code sec; sbc #1})</li>
 *   <li>{@link MicroOp.Push} X/Y → {@code phx} / {@code phy}</li>
 *   <li>{@link MicroOp.Pull} X/Y → {@code plx} / {@code ply}</li>
 * </ul>
 * Also overrides {@link #lowerLoadWide} to use {@code stz} for zero-fill bytes
 * instead of {@code lda #0; sta}, giving the largest savings for zero-extend
 * tails in multi-byte assignments (see Phase 5a in [FRAG-MICROOP-PHASE-REWORK]).
 * <p>
 * Additional peepholes ({@code BRA} for short unconditional jumps, {@code (zp)} indirect,
 * {@code TRB}/{@code TSB}) are added during per-phase rework.
 * <p>
 * See [FRAG-MICROOP-PEEPHOLES] wdc65c02 table.
 */
public class CpuTargetWdc65c02 extends CpuTargetMos6502 {

    /** Singleton instance. */
    public static final CpuTargetWdc65c02 INSTANCE = new CpuTargetWdc65c02();

    protected CpuTargetWdc65c02() {}

    @Override
    public String getId() {
        return "wdc65c02";
    }

    // =========================================================================
    // Overrides
    // =========================================================================

    @Override
    protected AsmLines lowerStoreZero(Addr addr) {
        // stz addr — 1 instruction, 2–3 bytes vs 4–5 bytes for lda #0; sta addr
        return AsmLines.of("stz " + fmtAddr(addr));
    }

    @Override
    protected AsmLines lowerInc(Addr target) {
        if (target instanceof Addr.Acc) return AsmLines.of("inc");  // INC A — 1 byte
        return super.lowerInc(target);
    }

    @Override
    protected AsmLines lowerDec(Addr target) {
        if (target instanceof Addr.Acc) return AsmLines.of("dec");  // DEC A — 1 byte
        return super.lowerDec(target);
    }

    @Override
    protected AsmLines lowerPush(RegisterId reg) {
        if (reg == RegisterId.X) return AsmLines.of("phx");
        if (reg == RegisterId.Y) return AsmLines.of("phy");
        return super.lowerPush(reg);
    }

    @Override
    protected AsmLines lowerPull(RegisterId reg) {
        if (reg == RegisterId.X) return AsmLines.of("plx");
        if (reg == RegisterId.Y) return AsmLines.of("ply");
        return super.lowerPull(reg);
    }

    /**
     * Zero-fill bytes use {@code stz} instead of {@code lda #0; sta}.
     * This is the largest per-fragment saving for zero-extend tails:
     * a 4-byte zero-extension saves 4 bytes (8 bytes vs 12 bytes).
     */
    @Override
    protected AsmLines lowerLoadWide(String dst, String src, int byteWidth) {
        if (src != null) {
            // Non-zero source: plain byte copy — no 65C02 advantage
            return super.lowerLoadWide(dst, src, byteWidth);
        }
        // Zero-fill: one stz per byte
        AsmLines.Builder b = AsmLines.builder();
        for (int i = 0; i < byteWidth; i++) {
            b.add("stz " + memRef(dst, i));
        }
        return b.build();
    }

    /**
     * Override branch mnemonic: {@code JUMP} uses {@code bra} (branch always, 65C02)
     * instead of the 3-byte {@code jmp} absolute. Since fragment branch targets are
     * always short-range (within the same generated snippet), the signed 8-bit
     * displacement of {@code bra} is always sufficient.
     * <p>
     * This saves 1 byte per unconditional jump in every fragment that contains one
     * (most notably {@code vbu*_ge_0_then_la1} which becomes a bare {@code bra}).
     * See [FRAG-MICROOP-CPU-OPTIMS-P3].
     */
    @Override
    protected String branchMnemonic(BranchCond cond) {
        if (cond == BranchCond.JUMP) return "bra";
        return super.branchMnemonic(cond);
    }

    /**
     * Override ZeroFillRun: use {@code stz} for each zero byte instead of
     * {@code lda #0; sta; sta; …}. Saves {@code count} bytes and frees A.
     * This is the primary benefit of the micro-op IR for Phase 5a (zero-extend tails).
     */
    @Override
    protected AsmLines lowerZeroFillRun(String binding, boolean isZp, int startByte, int count) {
        AsmLines.Builder b = AsmLines.builder();
        for (int i = 0; i < count; i++) {
            b.add("stz " + memRef(binding, startByte + i));
        }
        return b.build();
    }
}



