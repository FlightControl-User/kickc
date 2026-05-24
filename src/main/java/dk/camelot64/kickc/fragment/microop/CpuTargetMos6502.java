package dk.camelot64.kickc.fragment.microop;

/**
 * Baseline MOS 6502 CPU target.
 * <p>
 * Lowers each {@link MicroOp} to the canonical MOS 6502 assembly template using
 * only official opcodes.  This implementation is the <strong>semantic oracle</strong>:
 * all other {@link CpuTarget} implementations must produce code that is
 * semantically equivalent to what this class would emit.
 * <p>
 * Protected helper methods ({@link #fmtAddr}, {@link #lowerInc}, …) are intentionally
 * non-final so that subclasses ({@link CpuTargetMos6502x}, {@link CpuTargetWdc65c02})
 * can override individual lowerings without reimplementing the whole dispatch.
 * <p>
 * See [FRAG-MICROOP-SELECTOR] and [FRAG-MICROOP-PEEPHOLES].
 */
public class CpuTargetMos6502 implements CpuTarget {

    /** Singleton instance. */
    public static final CpuTargetMos6502 INSTANCE = new CpuTargetMos6502();

    /**
     * Temporary Stage-6/Stage-7 bridge: lowering still threads scratch layout through mutable
     * target state. Stage 7 removes this field by routing all lowering through the dedicated
     * solution-lowering coordinator.
     */
    private ScratchLayout currentScratchLayout = ScratchLayout.EMPTY;

    protected CpuTargetMos6502() {}

    @Override
    public String getId() {
        return "mos6502";
    }

    @Override
    public AsmLines lowerAll(MicroOps sequence, ScratchLayout scratchLayout) {
        ScratchLayout previousLayout = this.currentScratchLayout;
        this.currentScratchLayout = scratchLayout == null ? ScratchLayout.EMPTY : scratchLayout;
        try {
            AsmLines.Builder out = AsmLines.builder();
            for (MicroOp op : sequence.getOps()) {
                out.addAll(lower(op));
            }
            return out.build();
        } finally {
            this.currentScratchLayout = previousLayout;
        }
    }

    // =========================================================================
    // Main dispatch — Java 17 compatible (if-instanceof chains)
    // =========================================================================

    @Override
    public AsmLines lower(MicroOp op) {
        // ---- Loads and stores ----
        if (op instanceof MicroOp.Load l)
            return AsmLines.of(loadMnemonic(l.reg()) + " " + fmtAddr(l.addr()));
        if (op instanceof MicroOp.LoadImm l)
            return AsmLines.of(loadMnemonic(l.reg()) + " " + l.imm());
        if (op instanceof MicroOp.Store s)
            return AsmLines.of(storeMnemonic(s.reg()) + " " + fmtAddr(s.addr()));
        if (op instanceof MicroOp.StoreZero z)
            return lowerStoreZero(z.addr());

        // ---- ALU ----
        if (op instanceof MicroOp.Adc a) return AsmLines.of("adc " + fmtAddr(a.addr()));
        if (op instanceof MicroOp.Sbc s) return AsmLines.of("sbc " + fmtAddr(s.addr()));
        if (op instanceof MicroOp.And a) return AsmLines.of("and " + fmtAddr(a.addr()));
        if (op instanceof MicroOp.Ora o) return AsmLines.of("ora " + fmtAddr(o.addr()));
        if (op instanceof MicroOp.Eor e) return AsmLines.of("eor " + fmtAddr(e.addr()));

        // ---- Shifts / rotates ----
        if (op instanceof MicroOp.Asl s) return AsmLines.of(fmtShift("asl", s.target()));
        if (op instanceof MicroOp.Lsr s) return AsmLines.of(fmtShift("lsr", s.target()));
        if (op instanceof MicroOp.Rol s) return AsmLines.of(fmtShift("rol", s.target()));
        if (op instanceof MicroOp.Ror s) return AsmLines.of(fmtShift("ror", s.target()));

        // ---- Transfer ----
        if (op instanceof MicroOp.Transfer t)
            return AsmLines.of(transferMnemonic(t.src(), t.dst()));

        // ---- Stack ----
        if (op instanceof MicroOp.Push p)    return lowerPush(p.reg());
        if (op instanceof MicroOp.Pull p)    return lowerPull(p.reg());
        if (op instanceof MicroOp.PushFlags) return AsmLines.of("php");
        if (op instanceof MicroOp.PullFlags) return AsmLines.of("plp");

        // ---- Flag ops ----
        if (op instanceof MicroOp.Clc) return AsmLines.of("clc");
        if (op instanceof MicroOp.Sec) return AsmLines.of("sec");
        if (op instanceof MicroOp.Cld) return AsmLines.of("cld");
        if (op instanceof MicroOp.Sed) return AsmLines.of("sed");
        if (op instanceof MicroOp.Cli) return AsmLines.of("cli");
        if (op instanceof MicroOp.Sei) return AsmLines.of("sei");
        if (op instanceof MicroOp.Clv) return AsmLines.of("clv");

        // ---- Compare ----
        if (op instanceof MicroOp.Cmp c)
            return AsmLines.of(cmpMnemonic(c.reg()) + " " + fmtAddr(c.addr()));

        // ---- Branch / Label ----
        if (op instanceof MicroOp.Branch b)
            return AsmLines.of(branchMnemonic(b.cond()) + " " + b.label());
        if (op instanceof MicroOp.Label l)
            return AsmLines.of(l.name());

        // ---- Inc / Dec ----
        if (op instanceof MicroOp.Inc i) return lowerInc(i.target());
        if (op instanceof MicroOp.Dec d) return lowerDec(d.target());
        if (op instanceof MicroOp.IncReg i) return lowerIncReg(i.reg());
        if (op instanceof MicroOp.DecReg d) return lowerDecReg(d.reg());

        // ---- Raw ASM pass-through ----
        if (op instanceof MicroOp.RawAsm r) return AsmLines.of(r.asm());

        // ---- Composite wide macro-ops ----
        if (op instanceof MicroOp.IncWide   iw) return lowerIncWide(iw.binding(), iw.byteWidth());
        if (op instanceof MicroOp.DecWide   dw) return lowerDecWide(dw.binding(), dw.byteWidth());
        if (op instanceof MicroOp.LoadWide  lw) return lowerLoadWide(lw.dst(), lw.src(), lw.byteWidth());
        if (op instanceof MicroOp.StoreWide sw) return lowerStoreWide(sw.dst(), sw.constBinding(), sw.byteWidth());
        if (op instanceof MicroOp.AddWide   aw) return lowerAddWide(aw.dst(), aw.rhs(), aw.byteWidth());
        if (op instanceof MicroOp.SubWide   sw) return lowerSubWide(sw.dst(), sw.rhs(), sw.byteWidth());
        if (op instanceof MicroOp.ShlWide   sh) return lowerShlWide(sh.binding(), sh.byteWidth());
        if (op instanceof MicroOp.ShrWide   sh) return lowerShrWide(sh.binding(), sh.byteWidth(), sh.signed());
        if (op instanceof MicroOp.ZeroFillRun z) return lowerZeroFillRun(z.binding(), z.isZp(), z.startByte(), z.count());

        // ---- Mem-to-ZP pointer-prep composite ----
        if (op instanceof MicroOp.BuildZpPtrFromMem p) return lowerBuildZpPtrFromMem(p.memBinding(), p.via(), p.ptrSlot());

        throw new UnsupportedOperationException("Unhandled MicroOp: " + op.getClass().getSimpleName() + " — " + op);
    }

    // =========================================================================
    // Addressing-mode formatting
    // =========================================================================

    /**
     * Format an {@link Addr} descriptor to a KickC fragment template operand string.
     * Overridable so subclasses can add addressing modes not present on NMOS 6502.
     */
    protected String fmtAddr(Addr addr) {
        if (addr instanceof Addr.Abs a)    return "{" + a.binding() + "}";
        if (addr instanceof Addr.AbsOff a) return "{" + a.binding() + "}+" + a.offset();
        if (addr instanceof Addr.Zp z)     return "{" + z.binding() + "}";
        if (addr instanceof Addr.ZpOff z)  return "{" + z.binding() + "}+" + z.offset();
        if (addr instanceof Addr.ImmStr i) return i.value();
        if (addr instanceof Addr.ImmInt i) {
            int v = i.value();
            if (v < 0) return "#-" + (-v);
            return String.format("#$%02x", v);
        }
        if (addr instanceof Addr.AbsIdxX a) return "{" + a.binding() + "},x";
        if (addr instanceof Addr.AbsIdxY a) return "{" + a.binding() + "},y";
        if (addr instanceof Addr.AbsIdxXOff a) return "{" + a.binding() + "}+" + a.offset() + ",x";
        if (addr instanceof Addr.AbsIdxYOff a) return "{" + a.binding() + "}+" + a.offset() + ",y";
        if (addr instanceof Addr.ZpIndY z)  return "({" + z.binding() + "}),y";
        if (addr instanceof Addr.ZpIndIdx z) return "({" + z.binding() + "})," + z.reg().name().toLowerCase();
        if (addr instanceof Addr.ZpInd z)   return "({" + z.binding() + "})";  // 65C02+
        if (addr instanceof Addr.ZpScratch z) return formatScratchAddress(currentScratchLayout.addressOf(z.slot()));
        if (addr instanceof Addr.ZpScratchOff z) return formatScratchAddress(currentScratchLayout.addressOf(z.slot(), z.offset()));
        if (addr instanceof Addr.ZpScratchIndIdx z)
            return "(" + formatScratchAddress(currentScratchLayout.addressOf(z.slot())) + ")," + z.reg().name().toLowerCase();
        if (addr instanceof Addr.Acc)       return "a";
        throw new UnsupportedOperationException("Unknown Addr type: " + addr.getClass().getSimpleName());
    }

    private String formatScratchAddress(int addr) {
        return String.format("$%02x", addr & 0xff);
    }

    // =========================================================================
    // Mnemonic helpers
    // =========================================================================

    protected String loadMnemonic(RegisterId reg) {
        switch (reg) {
            case A: return "lda";
            case X: return "ldx";
            case Y: return "ldy";
            case Z: return "ldz";
            default: throw new IllegalArgumentException("Unknown register: " + reg);
        }
    }

    protected String storeMnemonic(RegisterId reg) {
        switch (reg) {
            case A: return "sta";
            case X: return "stx";
            case Y: return "sty";
            case Z: return "stz";
            default: throw new IllegalArgumentException("Unknown register: " + reg);
        }
    }

    protected String cmpMnemonic(RegisterId reg) {
        switch (reg) {
            case A: return "cmp";
            case X: return "cpx";
            case Y: return "cpy";
            case Z: return "cpz";
            default: throw new IllegalArgumentException("Unknown register: " + reg);
        }
    }

    protected String transferMnemonic(RegisterId src, RegisterId dst) {
        if (src == RegisterId.A && dst == RegisterId.X) return "tax";
        if (src == RegisterId.A && dst == RegisterId.Y) return "tay";
        if (src == RegisterId.A && dst == RegisterId.Z) return "taz";
        if (src == RegisterId.X && dst == RegisterId.A) return "txa";
        if (src == RegisterId.Y && dst == RegisterId.A) return "tya";
        if (src == RegisterId.Z && dst == RegisterId.A) return "tza";
        throw new IllegalArgumentException("No transfer " + src + "→" + dst + " on mos6502");
    }

    protected String branchMnemonic(BranchCond cond) {
        switch (cond) {
            case EQ:    return "beq";
            case NEQ:   return "bne";
            case LT_U:  return "bcc";
            case GE_U:  return "bcs";
            case LT_S:  // fall-through: bmi after signed-compare setup
            case MINUS: return "bmi";
            case GE_S:  // fall-through: bpl after signed-compare setup
            case PLUS:  return "bpl";
            case V_SET: return "bvs";
            case V_CLR: return "bvc";
            case JUMP:  return "jmp";
            default: throw new IllegalArgumentException("Unknown BranchCond: " + cond);
        }
    }

    /**
     * Format a shift/rotate mnemonic with its target.
     * Accumulator target emits bare mnemonic ({@code asl}); memory target appends the operand.
     */
    protected String fmtShift(String mnemonic, Addr target) {
        if (target instanceof Addr.Acc) return mnemonic;
        return mnemonic + " " + fmtAddr(target);
    }

    // =========================================================================
    // StoreZero — base 6502: lda #0; sta addr
    // =========================================================================

    /**
     * Lower {@link MicroOp.StoreZero}.
     * Base 6502 needs two instructions; WDC 65C02 overrides to {@code stz}.
     */
    protected AsmLines lowerStoreZero(Addr addr) {
        return AsmLines.of("lda #0", "sta " + fmtAddr(addr));
    }

    // =========================================================================
    // Stack operations
    // =========================================================================

    /** Base 6502 push X/Y via transfer + pha. */
    protected AsmLines lowerPush(RegisterId reg) {
        switch (reg) {
            case A: return AsmLines.of("pha");
            case X: return AsmLines.of("txa", "pha");
            case Y: return AsmLines.of("tya", "pha");
            default: throw new IllegalArgumentException("Unknown register: " + reg);
        }
    }

    /** Base 6502 pull X/Y via pla + transfer. */
    protected AsmLines lowerPull(RegisterId reg) {
        switch (reg) {
            case A: return AsmLines.of("pla");
            case X: return AsmLines.of("pla", "tax");
            case Y: return AsmLines.of("pla", "tay");
            default: throw new IllegalArgumentException("Unknown register: " + reg);
        }
    }

    // =========================================================================
    // Inc / Dec
    // =========================================================================

    /**
     * Lower {@link MicroOp.Inc}.
     * Base 6502 has no {@code INC A}; accumulator increment uses {@code clc; adc #1}.
     * Memory inc uses {@code inc addr}; X uses {@code inx}; Y uses {@code iny}.
     */
    protected AsmLines lowerInc(Addr target) {
        if (target instanceof Addr.Acc)    return AsmLines.of("clc", "adc #1");
        if (target instanceof Addr.Abs a)  return AsmLines.of("inc {" + a.binding() + "}");
        if (target instanceof Addr.AbsOff a) return AsmLines.of("inc {" + a.binding() + "}+" + a.offset());
        if (target instanceof Addr.Zp z)   return AsmLines.of("inc {" + z.binding() + "}");
        if (target instanceof Addr.ZpOff z) return AsmLines.of("inc {" + z.binding() + "}+" + z.offset());
        // Indexed memory inc: native `inc {b},x` is valid; `inc {b},y` is NOT
        // a 6502 addressing mode (only X-indexed inc exists). Callers must decompose
        // IDX_CONST_Y in-place inc into load-modify-store.
        if (target instanceof Addr.AbsIdxX a) return AsmLines.of("inc {" + a.binding() + "},x");
        // Fallback: generic form
        return AsmLines.of("inc " + fmtAddr(target));
    }

    /**
     * Lower {@link MicroOp.Dec}.
     * Base 6502 has no {@code DEC A}; accumulator decrement uses {@code sec; sbc #1}.
     * Memory dec uses {@code dec addr}; X uses {@code dex}; Y uses {@code dey}.
     */
    protected AsmLines lowerDec(Addr target) {
        if (target instanceof Addr.Acc)      return AsmLines.of("sec", "sbc #1");
        if (target instanceof Addr.Abs a)    return AsmLines.of("dec {" + a.binding() + "}");
        if (target instanceof Addr.AbsOff a) return AsmLines.of("dec {" + a.binding() + "}+" + a.offset());
        if (target instanceof Addr.Zp z)     return AsmLines.of("dec {" + z.binding() + "}");
        if (target instanceof Addr.ZpOff z)  return AsmLines.of("dec {" + z.binding() + "}+" + z.offset());
        // Indexed memory dec: native `dec {b},x` only (no abs,y form on 6502)
        if (target instanceof Addr.AbsIdxX a) return AsmLines.of("dec {" + a.binding() + "},x");
        return AsmLines.of("dec " + fmtAddr(target));
    }

    protected AsmLines lowerIncReg(RegisterId reg) {
        return switch (reg) {
            case X -> AsmLines.of("inx");
            case Y -> AsmLines.of("iny");
            case Z -> AsmLines.of("inz");
            default -> throw new IllegalArgumentException("Unsupported inc register: " + reg);
        };
    }

    protected AsmLines lowerDecReg(RegisterId reg) {
        return switch (reg) {
            case X -> AsmLines.of("dex");
            case Y -> AsmLines.of("dey");
            case Z -> AsmLines.of("dez");
            default -> throw new IllegalArgumentException("Unsupported dec register: " + reg);
        };
    }

    // =========================================================================
    // Pointer-prep composite lowering
    // =========================================================================

    /**
     * Lower {@link MicroOp.BuildZpPtrFromMem}: copy a 2-byte pointer from
     * absolute memory {@code {m}/{m}+1} into the resolved scratch slot using
     * the specified carrier register. See micro-op javadoc for policy.
     */
    protected AsmLines lowerBuildZpPtrFromMem(String memBinding, RegisterId via, ScratchSlot ptrSlot) {
        String load  = loadMnemonic(via);
        String store = storeMnemonic(via);
        String slotLow = formatScratchAddress(currentScratchLayout.addressOf(ptrSlot, 0));
        String slotHigh = formatScratchAddress(currentScratchLayout.addressOf(ptrSlot, 1));
        return AsmLines.of(
                load  + " {" + memBinding + "}",
                store + " " + slotLow,
                load  + " {" + memBinding + "}+1",
                store + " " + slotHigh);
    }

    // =========================================================================
    // Composite wide macro-op lowerings
    // =========================================================================

    /**
     * Lower {@link MicroOp.IncWide}: {@code inc+bne} chain lo→hi with a single {@code !e:} end-label.
     * Uses the Z flag set by {@code inc} (wraps $FF→$00) to decide whether to propagate carry.
     * <p>
     * Note: this uses Z flag, NOT carry — see fragment.md design note.
     */
    protected AsmLines lowerIncWide(String binding, int byteWidth) {
        AsmLines.Builder b = AsmLines.builder();
        for (int i = 0; i < byteWidth - 1; i++) {
            b.add("inc " + memRef(binding, i));
            b.add("bne !e+");
        }
        b.add("inc " + memRef(binding, byteWidth - 1));
        b.add("!e:");
        return b.build();
    }

    /**
     * Lower {@link MicroOp.DecWide}: check lo→hi, then dec hi→lo with sequential labels.
     * Label chars start at {@code 'a'}: {@code !a:}, {@code !b:}, {@code !c:} …
     */
    protected AsmLines lowerDecWide(String binding, int byteWidth) {
        AsmLines.Builder b = AsmLines.builder();
        // Check phase lo→hi: if byte_i != 0, non-zero → skip straight to dec
        for (int i = 0; i < byteWidth - 1; i++) {
            char lbl = (char) ('a' + i);
            b.add("lda " + memRef(binding, i));
            b.add("bne !" + lbl + "+");
        }
        // Dec phase hi→lo
        for (int i = byteWidth - 1; i > 0; i--) {
            b.add("dec " + memRef(binding, i));
            char lbl = (char) ('a' + (i - 1));
            b.add("!" + lbl + ":");
        }
        b.add("dec " + memRef(binding, 0));
        return b.build();
    }

    /**
     * Lower {@link MicroOp.LoadWide}: byte-by-byte copy (or zero fill when {@code src == null}).
     * Zero-fill bytes use {@code lda #0; sta dst+i}; WDC 65C02 overrides to {@code stz dst+i}.
     */
    protected AsmLines lowerLoadWide(String dst, String src, int byteWidth) {
        AsmLines.Builder b = AsmLines.builder();
        for (int i = 0; i < byteWidth; i++) {
            if (src != null) {
                b.add("lda " + memRef(src, i));
                b.add("sta " + memRef(dst, i));
            } else {
                // zero-fill: lda #0 + sta (base 6502)
                b.add("lda #0");
                b.add("sta " + memRef(dst, i));
            }
        }
        return b.build();
    }

    /**
     * Lower {@link MicroOp.StoreWide}: constant bytes lo→hi via KickC constant-byte-immediate templates.
     */
    protected AsmLines lowerStoreWide(String dst, String constBinding, int byteWidth) {
        // Constant-byte-immediate templates (see [FRAG-MULTIBYTE-TABLES] Table B)
        final String[] immTpl = {
                "#<{%s}",           // byte 0: low byte
                "#>{%s}",           // byte 1: high byte (bits 8-15)
                "#<{%s}>>$10",      // byte 2: bits 16-23
                "#>{%s}>>$10",      // byte 3: bits 24-31
        };
        AsmLines.Builder b = AsmLines.builder();
        for (int i = 0; i < byteWidth; i++) {
            b.add("lda " + String.format(immTpl[i], constBinding));
            b.add("sta " + memRef(dst, i));
        }
        return b.build();
    }

    /**
     * Lower {@link MicroOp.AddWide}: {@code clc; lda/adc/sta} chain lo→hi with carry propagation.
     */
    protected AsmLines lowerAddWide(String dst, String rhs, int byteWidth) {
        AsmLines.Builder b = AsmLines.builder();
        b.add("clc");
        for (int i = 0; i < byteWidth; i++) {
            b.add("lda " + memRef(dst, i));
            b.add("adc " + memRef(rhs, i));
            b.add("sta " + memRef(dst, i));
        }
        return b.build();
    }

    /**
     * Lower {@link MicroOp.SubWide}: {@code sec; lda/sbc/sta} chain lo→hi with borrow propagation.
     */
    protected AsmLines lowerSubWide(String dst, String rhs, int byteWidth) {
        AsmLines.Builder b = AsmLines.builder();
        b.add("sec");
        for (int i = 0; i < byteWidth; i++) {
            b.add("lda " + memRef(dst, i));
            b.add("sbc " + memRef(rhs, i));
            b.add("sta " + memRef(dst, i));
        }
        return b.build();
    }

    /**
     * Lower {@link MicroOp.ShlWide}: {@code asl} lo byte, then {@code rol} each higher byte lo→hi.
     */
    protected AsmLines lowerShlWide(String binding, int byteWidth) {
        AsmLines.Builder b = AsmLines.builder();
        b.add("asl " + memRef(binding, 0));
        for (int i = 1; i < byteWidth; i++) {
            b.add("rol " + memRef(binding, i));
        }
        return b.build();
    }

    /**
     * Lower {@link MicroOp.ShrWide}.
     * <ul>
     *   <li>Logical (unsigned): {@code lsr} hi byte, then {@code ror} each lower byte hi→lo.</li>
     *   <li>Arithmetic (signed): {@code lda hi; cmp #$80; ror hi}, then {@code ror} lower bytes hi→lo.</li>
     * </ul>
     */
    protected AsmLines lowerShrWide(String binding, int byteWidth, boolean signed) {
        AsmLines.Builder b = AsmLines.builder();
        if (signed) {
            b.add("lda " + memRef(binding, byteWidth - 1));
            b.add("cmp #$80");
            b.add("ror " + memRef(binding, byteWidth - 1));
        } else {
            b.add("lsr " + memRef(binding, byteWidth - 1));
        }
        for (int i = byteWidth - 2; i >= 0; i--) {
            b.add("ror " + memRef(binding, i));
        }
        return b.build();
    }

    /**
     * Lower {@link MicroOp.ZeroFillRun}: fill {@code count} consecutive bytes with zero.
     * <p>
     * Base MOS 6502: one {@code lda #0} followed by {@code count} individual {@code sta} instructions.
     * This matches the hand-optimized multi-byte zero-extension pattern in the legacy generator.
     * WDC 65C02 overrides to {@code stz} per byte (no A-register load needed).
     *
     * @param binding   destination binding name
     * @param isZp      true if zero-page binding (formatting is identical; reserved for future peepholes)
     * @param startByte byte offset of first zero byte
     * @param count     number of bytes to zero
     */
    protected AsmLines lowerZeroFillRun(String binding, boolean isZp, int startByte, int count) {
        AsmLines.Builder b = AsmLines.builder();
        b.add("lda #0");
        for (int i = 0; i < count; i++) {
            b.add("sta " + memRef(binding, startByte + i));
        }
        return b.build();
    }

    // =========================================================================
    // Internal static helpers
    // =========================================================================

    /**
     * Format a memory reference with byte offset — same contract as the table
     * generator's memory-reference formatter.
     */
    protected static String memRef(String binding, int offset) {
        if (offset == 0) return "{" + binding + "}";
        return "{" + binding + "}+" + offset;
    }
}



