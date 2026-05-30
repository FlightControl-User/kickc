package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;

/**
 * A single semantic step in a micro-op IR sequence.
 * <p>
 * All subtypes are sealed records grouped by operation class. Micro-ops model
 * <em>what</em> the fragment generator wants to do; {@link CpuTarget} lowering
 * decides <em>how</em> a specific CPU expresses it.
 * <p>
 * Composite macro-ops ({@link IncWide}, {@link DecWide}, etc.) represent common
 * N-byte idioms; each {@link CpuTarget} implementation is responsible for
 * expanding them into primitive micro-ops (or native wide instructions where available).
 * <p>
 * See [FRAG-MICROOP-IR] for the full vocabulary and rationale.
 */
public sealed interface MicroOp
        permits
        // Loads and stores
        MicroOp.Load, MicroOp.LoadImm, MicroOp.Store, MicroOp.StoreZero,
        // ALU (accumulator-targeted)
        MicroOp.Adc, MicroOp.Sbc, MicroOp.And, MicroOp.Ora, MicroOp.Eor,
        // Shifts / rotates
        MicroOp.Asl, MicroOp.Lsr, MicroOp.Rol, MicroOp.Ror,
        // Register transfer
        MicroOp.Transfer,
        // Stack
        MicroOp.Push, MicroOp.Pull, MicroOp.PushFlags, MicroOp.PullFlags,
        // Flag-only ops
        MicroOp.Clc, MicroOp.Sec, MicroOp.Cld, MicroOp.Sed,
        MicroOp.Cli, MicroOp.Sei, MicroOp.Clv,
        // Compare
        MicroOp.Cmp,
        // Branches and labels
        MicroOp.Branch, MicroOp.Label,
        // Inc / Dec (register, memory, or accumulator)
        MicroOp.Inc, MicroOp.Dec, MicroOp.IncReg, MicroOp.DecReg,
        // Raw ASM escape hatch
        MicroOp.RawAsm,
        // Composite / wide macro-ops
        MicroOp.IncWide, MicroOp.DecWide,
        MicroOp.LoadWide, MicroOp.StoreWide,
        MicroOp.AddWide, MicroOp.SubWide,
        MicroOp.ShlWide, MicroOp.ShrWide,
        MicroOp.ZeroFillRun,
        MicroOp.BuildZpPtrFromMem {

    /**
     * CPU-resolved cost metadata: byte size, cycle count, and register-clobber mask.
     * Returned by {@link #info(Cpu65xx)} as a CPU-abstract alternative to {@link CpuOpcode}.
     */
    record OpcodeInfo(int bytes, double cycles, CpuClobber clobber) {}

    /**
     * Resolve cost metadata for this micro-op on the given CPU.
     *
     * <p>Returns {@code null} when this op has no 1:1 native opcode on the target CPU
     * (e.g. composite/virtual ops such as {@link RawAsm}, wide macros).
     * This is the CPU-abstract entry point; callers that only need bytes/cycles/clobber
     * should prefer this over {@link #opcode(Cpu65xx)}.
     */
    default OpcodeInfo info(Cpu65xx cpu) {
        if (this instanceof Push push) {
            RegisterId reg = push.reg();
            if (reg == RegisterId.A) {
                CpuOpcode pha = cpu.getOpcode("pha", CpuAddressingMode.NON, false);
                return pha == null ? null : new OpcodeInfo(pha.getBytes(), pha.getCycles(), pha.getClobber());
            }
            String nativeMnemonic = pushMnemonic(reg);
            if (nativeMnemonic != null) {
                CpuOpcode nativePush = cpu.getOpcode(nativeMnemonic, CpuAddressingMode.NON, false);
                if (nativePush != null) return new OpcodeInfo(nativePush.getBytes(), nativePush.getCycles(), nativePush.getClobber());
            }
            String transferMnemonic = transferMnemonic(reg, RegisterId.A);
            CpuOpcode transfer = transferMnemonic == null ? null : cpu.getOpcode(transferMnemonic, CpuAddressingMode.NON, false);
            CpuOpcode pha = cpu.getOpcode("pha", CpuAddressingMode.NON, false);
            if (transfer != null && pha != null) {
                return new OpcodeInfo(
                        transfer.getBytes() + pha.getBytes(),
                        transfer.getCycles() + pha.getCycles(),
                        new CpuClobber(transfer.getClobber(), pha.getClobber()));
            }
            return null;
        }
        if (this instanceof Pull pull) {
            RegisterId reg = pull.reg();
            if (reg == RegisterId.A) {
                CpuOpcode pla = cpu.getOpcode("pla", CpuAddressingMode.NON, false);
                return pla == null ? null : new OpcodeInfo(pla.getBytes(), pla.getCycles(), pla.getClobber());
            }
            String nativeMnemonic = pullMnemonic(reg);
            if (nativeMnemonic != null) {
                CpuOpcode nativePull = cpu.getOpcode(nativeMnemonic, CpuAddressingMode.NON, false);
                if (nativePull != null) return new OpcodeInfo(nativePull.getBytes(), nativePull.getCycles(), nativePull.getClobber());
            }
            CpuOpcode pla = cpu.getOpcode("pla", CpuAddressingMode.NON, false);
            String transferMnemonic = transferMnemonic(RegisterId.A, reg);
            CpuOpcode transfer = transferMnemonic == null ? null : cpu.getOpcode(transferMnemonic, CpuAddressingMode.NON, false);
            if (pla != null && transfer != null) {
                return new OpcodeInfo(
                        pla.getBytes() + transfer.getBytes(),
                        pla.getCycles() + transfer.getCycles(),
                        new CpuClobber(pla.getClobber(), transfer.getClobber()));
            }
            return null;
        }
        if (this instanceof PushFlags) {
            CpuOpcode php = cpu.getOpcode("php", CpuAddressingMode.NON, false);
            return php == null ? null : new OpcodeInfo(php.getBytes(), php.getCycles(), php.getClobber());
        }
        if (this instanceof PullFlags) {
            CpuOpcode plp = cpu.getOpcode("plp", CpuAddressingMode.NON, false);
            return plp == null ? null : new OpcodeInfo(plp.getBytes(), plp.getCycles(), plp.getClobber());
        }
        if (this instanceof StoreZero sz) {
            // Prefers stz (WDC65C02 / MEGA65) if available; falls back to lda #0 + sta (NMOS 6502).
            CpuOpcode stz = opcodeForAddressed(cpu, "stz", sz.addr());
            if (stz != null) return new OpcodeInfo(stz.getBytes(), stz.getCycles(), stz.getClobber());
            CpuOpcode ldaImm = cpu.getOpcode("lda", CpuAddressingMode.IMM, false);
            CpuOpcode sta    = opcodeForAddressed(cpu, "sta", sz.addr());
            if (ldaImm != null && sta != null)
                return new OpcodeInfo(
                        ldaImm.getBytes() + sta.getBytes(),
                        ldaImm.getCycles() + sta.getCycles(),
                        new CpuClobber(ldaImm.getClobber(), sta.getClobber()));
            return null;
        }
        if (this instanceof Label) {
            return new OpcodeInfo(0, 0.0, CpuClobber.CLOBBER_NONE);
        }
        CpuOpcode op = opcode(cpu);
        return op == null ? null : new OpcodeInfo(op.getBytes(), op.getCycles(), op.getClobber());
    }

    /**
     * Resolve this micro-op to the concrete CPU opcode metadata when supported.
     *
     * <p>Returns {@code null} for composite/virtual ops that do not map 1:1 to a
     * concrete instruction (eg. {@link StoreZero}, {@link RawAsm}, wide macros).
     * Prefer {@link #info(Cpu65xx)} when only bytes/cycles/clobber are needed.
     */
    default CpuOpcode opcode(Cpu65xx cpu) {
        if (this instanceof Load load)
            return opcodeForAddressed(cpu, loadMnemonic(load.reg()), load.addr());
        if (this instanceof LoadImm loadImm)
            return cpu.getOpcode(loadMnemonic(loadImm.reg()), CpuAddressingMode.IMM, false);
        if (this instanceof Store store)
            return opcodeForAddressed(cpu, storeMnemonic(store.reg()), store.addr());
        if (this instanceof Adc adc)
            return opcodeForAddressed(cpu, "adc", adc.addr());
        if (this instanceof Sbc sbc)
            return opcodeForAddressed(cpu, "sbc", sbc.addr());
        if (this instanceof And and)
            return opcodeForAddressed(cpu, "and", and.addr());
        if (this instanceof Ora ora)
            return opcodeForAddressed(cpu, "ora", ora.addr());
        if (this instanceof Eor eor)
            return opcodeForAddressed(cpu, "eor", eor.addr());
        if (this instanceof Asl asl)
            return opcodeForAddressed(cpu, "asl", asl.target());
        if (this instanceof Lsr lsr)
            return opcodeForAddressed(cpu, "lsr", lsr.target());
        if (this instanceof Rol rol)
            return opcodeForAddressed(cpu, "rol", rol.target());
        if (this instanceof Ror ror)
            return opcodeForAddressed(cpu, "ror", ror.target());
        if (this instanceof Cmp cmp)
            return opcodeForAddressed(cpu, cmpMnemonic(cmp.reg()), cmp.addr());
        if (this instanceof Branch branch) {
            CpuAddressingMode mode = branch.cond() == BranchCond.JUMP ? CpuAddressingMode.ABS : CpuAddressingMode.REL;
            return cpu.getOpcode(branchMnemonic(branch.cond()), mode, false);
        }
        if (this instanceof Transfer t) {
            String mnemonic = transferMnemonic(t.src(), t.dst());
            return mnemonic != null ? cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false) : null;
        }
        if (this instanceof Push push) {
            String mnemonic = push.reg() == RegisterId.A ? "pha" : pushMnemonic(push.reg());
            return mnemonic != null ? cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false) : null;
        }
        if (this instanceof Pull pull) {
            String mnemonic = pull.reg() == RegisterId.A ? "pla" : pullMnemonic(pull.reg());
            return mnemonic != null ? cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false) : null;
        }
        if (this instanceof PushFlags)
            return cpu.getOpcode("php", CpuAddressingMode.NON, false);
        if (this instanceof PullFlags)
            return cpu.getOpcode("plp", CpuAddressingMode.NON, false);
        if (this instanceof Clc)
            return cpu.getOpcode("clc", CpuAddressingMode.NON, false);
        if (this instanceof Sec)
            return cpu.getOpcode("sec", CpuAddressingMode.NON, false);
        if (this instanceof IncReg incReg) {
            String mnemonic = switch (incReg.reg()) {
                case X -> "inx";
                case Y -> "iny";
                case Z -> "inz";
                default -> null;
            };
            return mnemonic == null ? null : cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
        }
        if (this instanceof DecReg decReg) {
            String mnemonic = switch (decReg.reg()) {
                case X -> "dex";
                case Y -> "dey";
                case Z -> "dez";
                default -> null;
            };
            return mnemonic == null ? null : cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
        }
        // Inc/Dec on absolute/ZP addresses (e.g. "inc {m1}", "dec {z1}").
        // Accumulator form is WDC65C02-only and returns null on MOS6502.
        if (this instanceof Inc inc) {
            if (inc.target() instanceof Addr.Acc)
                return cpu.getOpcode("inc", CpuAddressingMode.NON, false);
            return opcodeForAddressed(cpu, "inc", inc.target());
        }
        if (this instanceof Dec dec) {
            if (dec.target() instanceof Addr.Acc)
                return cpu.getOpcode("dec", CpuAddressingMode.NON, false);
            return opcodeForAddressed(cpu, "dec", dec.target());
        }
        return null;
    }

    private static String transferMnemonic(RegisterId src, RegisterId dst) {
        if (src == RegisterId.A && dst == RegisterId.X) return "tax";
        if (src == RegisterId.A && dst == RegisterId.Y) return "tay";
        if (src == RegisterId.X && dst == RegisterId.A) return "txa";
        if (src == RegisterId.Y && dst == RegisterId.A) return "tya";
        if (src == RegisterId.X && dst == RegisterId.Y) return "txy";
        if (src == RegisterId.Y && dst == RegisterId.X) return "tyx";
        if (src == RegisterId.A && dst == RegisterId.Z) return "taz";
        if (src == RegisterId.Z && dst == RegisterId.A) return "tza";
        if (src == RegisterId.A && dst == RegisterId.B) return "tab";
        if (src == RegisterId.B && dst == RegisterId.A) return "tba";
        return null;
    }

    private static String pushMnemonic(RegisterId reg) {
        if (reg == RegisterId.X) return "phx";
        if (reg == RegisterId.Y) return "phy";
        return null;
    }

    private static String pullMnemonic(RegisterId reg) {
        if (reg == RegisterId.X) return "plx";
        if (reg == RegisterId.Y) return "ply";
        return null;
    }

    private static CpuOpcode opcodeForAddressed(Cpu65xx cpu, String mnemonic, Addr addr) {
        return cpu.getOpcode(mnemonic, modeFor(addr), zpFlagFor(addr));
    }

    private static CpuAddressingMode modeFor(Addr addr) {
        if (addr instanceof Addr.Abs || addr instanceof Addr.AbsOff || addr instanceof Addr.Zp || addr instanceof Addr.ZpOff)
            return CpuAddressingMode.ABS;
        if (addr instanceof Addr.ImmStr || addr instanceof Addr.ImmInt)
            return CpuAddressingMode.IMM;
        if (addr instanceof Addr.AbsIdxX || addr instanceof Addr.AbsIdxXOff)
            return CpuAddressingMode.ABX;
        if (addr instanceof Addr.AbsIdxY || addr instanceof Addr.AbsIdxYOff)
            return CpuAddressingMode.ABY;
        if (addr instanceof Addr.ZpIndY)
            return CpuAddressingMode.IZY;
        if (addr instanceof Addr.ZpIndIdx idx)
            return idx.reg() == RegisterId.Z ? CpuAddressingMode.IZZ : CpuAddressingMode.IZY;
        if (addr instanceof Addr.ZpScratchIndIdx)
            return CpuAddressingMode.IZY;
        if (addr instanceof Addr.ZpInd)
            return CpuAddressingMode.INZ;
        if (addr instanceof Addr.ZpScratch || addr instanceof Addr.ZpScratchOff)
            return CpuAddressingMode.ZP;
        if (addr instanceof Addr.Acc)
            return CpuAddressingMode.NON;
        throw new IllegalArgumentException("Unsupported Addr for opcode lookup: " + addr);
    }

    private static boolean zpFlagFor(Addr addr) {
        return addr instanceof Addr.Zp
                || addr instanceof Addr.ZpOff
                || addr instanceof Addr.ZpScratch
                || addr instanceof Addr.ZpScratchOff;
    }

    private static String loadMnemonic(RegisterId reg) {
        return switch (reg) {
            case A -> "lda";
            case X -> "ldx";
            case Y -> "ldy";
            case Z -> "ldz";
            default -> throw new IllegalArgumentException("Unsupported load register " + reg);
        };
    }

    private static String storeMnemonic(RegisterId reg) {
        return switch (reg) {
            case A -> "sta";
            case X -> "stx";
            case Y -> "sty";
            // Note: on CSG 4510 / MEGA65 the "stz" mnemonic stores the Z register.
            // On wdc65c02 the same mnemonic stores the immediate constant zero — that
            // CPU does not expose the Z register, so {@link MicroOp.Store} with
            // reg == Z is never constructed there.
            case Z -> "stz";
            default -> throw new IllegalArgumentException("Unsupported store register " + reg);
        };
    }

    private static String cmpMnemonic(RegisterId reg) {
        return switch (reg) {
            case A -> "cmp";
            case X -> "cpx";
            case Y -> "cpy";
            case Z -> "cpz";
            default -> throw new IllegalArgumentException("Unsupported compare register " + reg);
        };
    }

    private static String branchMnemonic(BranchCond cond) {
        return switch (cond) {
            case EQ -> "beq";
            case NEQ -> "bne";
            case LT_U -> "bcc";
            case GE_U -> "bcs";
            case LT_S, MINUS -> "bmi";
            case GE_S, PLUS -> "bpl";
            case V_SET -> "bvs";
            case V_CLR -> "bvc";
            case JUMP -> "jmp";
        };
    }

    // =========================================================================
    // Loads and stores
    // =========================================================================

    /** {@code lda/ldx/ldy addr} */
    record Load(RegisterId reg, Addr addr) implements MicroOp {}

    /**
     * Load immediate value into register.
     * {@code lda/ldx/ldy #imm}
     * The {@code imm} string is already in KickC template syntax, e.g. {@code "#0"},
     * {@code "#$ff"}, {@code "#<{c1}"}.
     */
    record LoadImm(RegisterId reg, String imm) implements MicroOp {}

    /** {@code sta/stx/sty addr} */
    record Store(RegisterId reg, Addr addr) implements MicroOp {}

    /**
     * Store zero to memory.
     * On {@code mos6502} lowers to {@code lda #0; sta addr}.
     * On {@code wdc65c02} lowers to {@code stz addr} (saves 2 bytes).
     * See [FRAG-MICROOP-PEEPHOLES] wdc65c02 table.
     */
    record StoreZero(Addr addr) implements MicroOp {}

    // =========================================================================
    // ALU operations — always {@code A ← A op addr}
    // =========================================================================

    /** {@code adc addr} */
    record Adc(Addr addr) implements MicroOp {}

    /** {@code sbc addr} */
    record Sbc(Addr addr) implements MicroOp {}

    /** {@code and addr} */
    record And(Addr addr) implements MicroOp {}

    /** {@code ora addr} */
    record Ora(Addr addr) implements MicroOp {}

    /** {@code eor addr} */
    record Eor(Addr addr) implements MicroOp {}

    // =========================================================================
    // Shift and rotate — target = {@link Addr.Acc} for accumulator, or a memory Addr
    // =========================================================================

    /** {@code asl} (accumulator) or {@code asl addr} */
    record Asl(Addr target) implements MicroOp {}

    /** {@code lsr} (accumulator) or {@code lsr addr} */
    record Lsr(Addr target) implements MicroOp {}

    /** {@code rol} (accumulator) or {@code rol addr} */
    record Rol(Addr target) implements MicroOp {}

    /** {@code ror} (accumulator) or {@code ror addr} */
    record Ror(Addr target) implements MicroOp {}

    // =========================================================================
    // Register transfer
    // =========================================================================

    /**
     * Register-to-register transfer.
     * {@code tax / tay / txa / tya}
     * (Transfers between X and Y are not available on NMOS 6502.)
     */
    record Transfer(RegisterId src, RegisterId dst) implements MicroOp {}

    // =========================================================================
    // Stack operations
    // =========================================================================

    /**
     * Push register onto stack.
     * {@code mos6502}: A→{@code pha}; X→{@code txa; pha}; Y→{@code tya; pha}.
     * {@code wdc65c02}: X→{@code phx}; Y→{@code phy}.
     */
    record Push(RegisterId reg) implements MicroOp {}

    /**
     * Pull register from stack.
     * {@code mos6502}: A→{@code pla}; X→{@code pla; tax}; Y→{@code pla; tay}.
     * {@code wdc65c02}: X→{@code plx}; Y→{@code ply}.
     */
    record Pull(RegisterId reg) implements MicroOp {}

    /** {@code php} — push processor status */
    record PushFlags() implements MicroOp {}

    /** {@code plp} — pull processor status */
    record PullFlags() implements MicroOp {}

    // =========================================================================
    // Flag-only operations
    // =========================================================================

    record Clc() implements MicroOp {}
    record Sec() implements MicroOp {}
    record Cld() implements MicroOp {}
    record Sed() implements MicroOp {}
    record Cli() implements MicroOp {}
    record Sei() implements MicroOp {}
    record Clv() implements MicroOp {}

    // =========================================================================
    // Compare — sets N/Z/C; does not modify the register
    // =========================================================================

    /** {@code cmp/cpx/cpy addr} */
    record Cmp(RegisterId reg, Addr addr) implements MicroOp {}

    // =========================================================================
    // Branch and label
    // =========================================================================

    /** Conditional or unconditional branch/jump. */
    record Branch(BranchCond cond, String label) implements MicroOp {}

    /** Emits a label line (e.g. {@code "!e:"} or {@code "!a:"}). */
    record Label(String name) implements MicroOp {}

    // =========================================================================
    // Increment / Decrement
    // =========================================================================

    /**
     * Increment target by 1.
     * <ul>
     *   <li>{@code mos6502}: accumulator → {@code clc; adc #1}; mem → {@code inc addr};
     *       X → {@code inx}; Y → {@code iny}.</li>
     *   <li>{@code wdc65c02}: accumulator → {@code inc} (1 byte!).</li>
     * </ul>
     */
    record Inc(Addr target) implements MicroOp {}

    /**
     * Decrement target by 1.
     * <ul>
     *   <li>{@code mos6502}: accumulator → {@code sec; sbc #1}; mem → {@code dec addr};
     *       X → {@code dex}; Y → {@code dey}.</li>
     *   <li>{@code wdc65c02}: accumulator → {@code dec} (1 byte!).</li>
     * </ul>
     */
    record Dec(Addr target) implements MicroOp {}

    /** Register increment ({@code inx}/{@code iny}). */
    record IncReg(RegisterId reg) implements MicroOp {}

    /** Register decrement ({@code dex}/{@code dey}). */
    record DecReg(RegisterId reg) implements MicroOp {}

    // =========================================================================
    // Raw ASM escape hatch
    // =========================================================================

    /**
     * Emit a verbatim ASM line (or multi-line string with embedded {@code \n}).
     * Use sparingly; prefer structured micro-ops so the selector can optimise.
     * This is a fallback for idioms not yet modelled in the IR.
     */
    record RawAsm(String asm) implements MicroOp {}

    // =========================================================================
    // Composite / wide macro-ops (expanded by CpuTarget.lower())
    // =========================================================================

    /**
     * N-byte increment-in-place using Z-flag chain.
     * {@code inc {b}; bne !e+; inc {b}+1; [bne !e+; …]; !e:}
     */
    record IncWide(String binding, int byteWidth) implements MicroOp {}

    /**
     * N-byte decrement-in-place using Z-flag chain.
     * Checks each low byte (lo→hi), then decrements each high byte (hi→lo),
     * with sequential {@code !a:} / {@code !b:} labels.
     */
    record DecWide(String binding, int byteWidth) implements MicroOp {}

    /**
     * N-byte copy: {@code lda {src}+i; sta {dst}+i} for i in 0..byteWidth-1.
     * When {@code src == null}, emits {@code lda #0; sta {dst}+i} (zero-fill);
     * on {@code wdc65c02} zero-fill bytes use {@code stz {dst}+i} instead.
     */
    record LoadWide(String dst, String src, int byteWidth) implements MicroOp {}

    /**
     * Store a constant's bytes to memory (lo→hi).
     * Each byte uses the appropriate constant-byte-immediate template
     * ({@code #<{c}}, {@code #>{c}}, {@code #<{c}>>$10}, {@code #>{c}>>$10}).
     */
    record StoreWide(String dst, String constBinding, int byteWidth) implements MicroOp {}

    /**
     * N-byte addition with carry propagation.
     * {@code clc; lda {dst}; adc {rhs}; sta {dst}; lda {dst}+1; adc {rhs}+1; …}
     */
    record AddWide(String dst, String rhs, int byteWidth) implements MicroOp {}

    /**
     * N-byte subtraction with borrow propagation.
     * {@code sec; lda {dst}; sbc {rhs}; sta {dst}; …}
     */
    record SubWide(String dst, String rhs, int byteWidth) implements MicroOp {}

    /**
     * N-byte logical left shift.
     * {@code asl {m}; rol {m}+1; …; rol {m}+N-1}
     */
    record ShlWide(String binding, int byteWidth) implements MicroOp {}

    /**
     * N-byte right shift.
     *
     * @param signed If {@code true}, arithmetic shift preserving sign bit (MSB preserved);
     *               if {@code false}, logical shift (zero-fill from MSB).
     */
    record ShrWide(String binding, int byteWidth, boolean signed) implements MicroOp {}

    // -------------------------------------------------------------------------

    /**
     * Fill {@code count} consecutive memory bytes with zero, starting at
     * {@code {binding}+startByte}.
     * <p>
     * This is the key multi-byte optimization hook:
     * <ul>
     *   <li>{@code mos6502}: {@code lda #0; sta {b}+startByte; sta {b}+startByte+1; …}
     *       (one load, {@code count} stores — matches the hand-optimized pattern).</li>
     *   <li>{@code wdc65c02}: {@code stz {b}+startByte; stz {b}+startByte+1; …}
     *       (one STZ per byte — no A-register needed, saves {@code count} bytes).</li>
     * </ul>
     * Use this instead of a {@link LoadImm}/{@link Store} pair for zero-fill tails in
     * multi-byte zero-extension (Phase 5a).
     *
     * @param binding   the destination binding name (e.g. {@code "m1"}, {@code "z1"})
     * @param isZp      {@code true} if the binding is a zero-page slot ({@code z*})
     * @param startByte byte offset of the first zero byte (0 = no previous copy bytes)
     * @param count     number of consecutive bytes to fill with zero (≥ 1)
     */
    record ZeroFillRun(String binding, boolean isZp, int startByte, int count) implements MicroOp {}

    // -------------------------------------------------------------------------
    // Indexed/indirect dereference pointer-prep composite
    // -------------------------------------------------------------------------

    /**
     * Copy a 2-byte memory pointer ({@code {memBinding}/{memBinding}+1}) into the
     * supplied ZP scratch slot, using {@code via} as the carrier register.
     * <p>
     * On 6502 there is no {@code (abs),y} addressing mode — pointers stored in
     * absolute memory must first be copied to a zero-page location before they
     * can be dereferenced via {@code (zp),y}. This composite encapsulates that
     * unavoidable preamble for {@code DEREF_MEM} / {@code DEREF_MEM_Y}.
     * <p>
     * Carrier register choice (caller policy):
     * <ul>
     *   <li>{@link RegisterId#A}: emits {@code lda {m}; sta scratch; lda {m}+1; sta scratch+1}.
     *       Use when A is dead at the prep point.</li>
     *   <li>{@link RegisterId#Y}: emits {@code ldy {m}; sty scratch; ldy {m}+1; sty scratch+1}.
     *       Use when A is live (e.g. holds the value to be stored). Y is clobbered.</li>
     * </ul>
     */
    record BuildZpPtrFromMem(String memBinding, RegisterId via, ScratchSlot ptrSlot) implements MicroOp {}
}



