package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;

/**
 * Typed fragment instruction. The graph and the renderer use the same opcode
 * lookup and, where required, the same expansion into native instructions.
 */
public sealed interface MicroOp
        permits
        // Loads and stores
        MicroOp.Load, MicroOp.LoadImm, MicroOp.Store, MicroOp.StoreZero,
        // ALU (accumulator-targeted)
        MicroOp.Adc, MicroOp.Sbc, MicroOp.And, MicroOp.Ora, MicroOp.Eor,
        MicroOp.Tsb, MicroOp.Trb, MicroOp.Neg,
        // Shifts / rotates
        MicroOp.Asl, MicroOp.Lsr, MicroOp.Asr, MicroOp.Rol, MicroOp.Ror, MicroOp.Asw, MicroOp.Row,
        // 45GS02 quad instructions
        MicroOp.QOp,
        // Register transfer
        MicroOp.Transfer, MicroOp.Tsx, MicroOp.Txs, MicroOp.Clear, MicroOp.Swap,
        // Stack
        MicroOp.Push, MicroOp.Pull, MicroOp.PushFlags, MicroOp.PullFlags,
        // Flag-only ops
        MicroOp.Clc, MicroOp.Sec, MicroOp.Cld, MicroOp.Sed,
        MicroOp.Cli, MicroOp.Sei, MicroOp.Clv, MicroOp.Cle, MicroOp.See,
        // Compare
        MicroOp.Cmp,
        // Branches and labels
        MicroOp.Branch, MicroOp.Label, MicroOp.Jsr, MicroOp.Jump, MicroOp.Rti,
        MicroOp.Tagged, MicroOp.DataByte,
        // Inc / Dec (register, memory, or accumulator)
        MicroOp.Inc, MicroOp.Dec, MicroOp.IncReg, MicroOp.DecReg,
        MicroOp.Inw, MicroOp.Dew,
        // Stable undocumented MOS 6502 instructions
        MicroOp.Axs, MicroOp.Lax, MicroOp.Sax, MicroOp.Anc {

    /** Size, estimated cycle count and clobbers of the emitted instructions. */
    record OpcodeInfo(int bytes, double cycles, CpuClobber clobber) {
        static OpcodeInfo of(CpuOpcode op) {
            return new OpcodeInfo(op.getBytes(), op.getCycles(), op.getClobber());
        }
    }

    /** The operand, if present. Records with an addr component supply it directly. */
    default Addr addr() {
        if (this instanceof Tagged tagged) return tagged.op().addr();
        if (this instanceof Jump jump) return jump.target();
        if (this instanceof Jsr call) return call.target();
        if (this instanceof Asl shift) return shift.target();
        if (this instanceof Lsr shift) return shift.target();
        if (this instanceof Rol shift) return shift.target();
        if (this instanceof Ror shift) return shift.target();
        if (this instanceof Inc inc) return inc.target();
        if (this instanceof Dec dec) return dec.target();
        return null;
    }

    /** Returns null when this operation cannot be emitted on the specified CPU. */
    default OpcodeInfo info(Cpu65xx cpu) {
        if (this instanceof Tagged tagged) return tagged.op().info(cpu);
        if (this instanceof DataByte) return new OpcodeInfo(1, 0, CpuClobber.CLOBBER_NONE);
        if (this instanceof Label) return new OpcodeInfo(0, 0, CpuClobber.CLOBBER_NONE);
        CpuOpcode nativeOp = opcode(cpu);
        if (nativeOp != null) return OpcodeInfo.of(nativeOp);
        Expansion expansion = fallback();
        return expansion == null ? null : expansion.info(cpu);
    }

    /** A two-instruction alternative when no single native instruction is available. */
    record Expansion(MicroOp first, MicroOp second) {
        OpcodeInfo info(Cpu65xx cpu) {
            CpuOpcode a = first.opcode(cpu);
            CpuOpcode b = second.opcode(cpu);
            if (a == null || b == null) return null;
            return new OpcodeInfo(a.getBytes() + b.getBytes(), a.getCycles() + b.getCycles(),
                    new CpuClobber(a.getClobber(), b.getClobber()));
        }
    }

    default Expansion fallback() {
        if (this instanceof Push p && p.reg() != RegisterId.A)
            return new Expansion(new Transfer(p.reg(), RegisterId.A), new Push(RegisterId.A));
        if (this instanceof Pull p && p.reg() != RegisterId.A)
            return new Expansion(new Pull(RegisterId.A), new Transfer(RegisterId.A, p.reg()));
        if (this instanceof StoreZero zero)
            return new Expansion(new LoadImm(RegisterId.A, "#0"), new Store(RegisterId.A, zero.addr()));
        return null;
    }

    /** Returns the native opcode, or null when no single instruction represents this operation. */
    default CpuOpcode opcode(Cpu65xx cpu) {
        if (this instanceof Tagged tagged) return tagged.op().opcode(cpu);
        if (this instanceof Jsr call)
            return plainAddress(call.target()) ? cpu.getOpcode("jsr", CpuAddressingMode.ABS, false) : null;
        if (this instanceof Jump jump) {
            if (!plainAddress(jump.target())) return null;
            return cpu.getOpcode("jmp", jump.indirect() ? CpuAddressingMode.IND : CpuAddressingMode.ABS, false);
        }
        if (this instanceof Rti) return cpu.getOpcode("rti", CpuAddressingMode.NON, false);
        if (this instanceof Load load)
            return opcodeForAddressed(cpu, loadMnemonic(load.reg()), load.addr());
        if (this instanceof LoadImm loadImm) {
            String mnemonic = loadMnemonic(loadImm.reg());
            return mnemonic == null ? null : cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        }
        // On 65CE02 and its descendants STZ writes Z, not a constant.
        if (this instanceof Store store) {
            if (store.reg() == RegisterId.Z && !cpu.hasRegisterZ()) return null;
            return opcodeForAddressed(cpu, storeMnemonic(store.reg()), store.addr());
        }
        if (this instanceof StoreZero zero)
            return cpu.hasRegisterZ() ? null : opcodeForAddressed(cpu, "stz", zero.addr());
        if (this instanceof Axs axs) return opcodeForAddressed(cpu, "axs", axs.addr());
        if (this instanceof Anc anc) return opcodeForAddressed(cpu, "anc", anc.addr());
        if (this instanceof Neg) return cpu.getOpcode("neg", CpuAddressingMode.NON, false);
        if (this instanceof Asr) return cpu.getOpcode("asr", CpuAddressingMode.NON, false);
        // The implied HuC6280 SAX is a Swap, distinct from the addressed NMOS store.
        if (this instanceof Sax sax)
            return sax.addr() instanceof Addr.Acc ? null : opcodeForAddressed(cpu, "sax", sax.addr());
        if (this instanceof Lax lax) {
            // The immediate form is unstable on real NMOS chips.
            if (lax.addr() instanceof Addr.ImmInt || lax.addr() instanceof Addr.ImmStr) return null;
            return opcodeForAddressed(cpu, "lax", lax.addr());
        }
        if (this instanceof Tsb tsb) return opcodeForAddressed(cpu, "tsb", tsb.addr());
        if (this instanceof Trb trb) return opcodeForAddressed(cpu, "trb", trb.addr());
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
        if (this instanceof Asw || this instanceof Row) {
            // These have only an absolute encoding, even for an address below $100.
            if (!plainAddress(addr()) || !fitsStorage(addr(), 2)) return null;
            return cpu.getOpcode(this instanceof Asw ? "asw" : "row", CpuAddressingMode.ABS, false);
        }
        if (this instanceof QOp q) {
            if (!fitsStorage(q.addr(), 4)) return null;
            return opcodeForAddressed(cpu, q.instruction().mnemonic, q.addr());
        }
        if (this instanceof Cmp cmp)
            return opcodeForAddressed(cpu, cmpMnemonic(cmp.reg()), cmp.addr());
        if (this instanceof Branch branch) {
            // Only fragment-local labels are in short-branch range by construction.
            if (branch.cond() == BranchCond.JUMP && branch.label().startsWith("!")) {
                CpuOpcode bra = cpu.getOpcode("bra", CpuAddressingMode.REL, false);
                if (bra != null) return bra;
            }
            CpuAddressingMode mode = branch.cond() == BranchCond.JUMP ? CpuAddressingMode.ABS : CpuAddressingMode.REL;
            return cpu.getOpcode(branchMnemonic(branch.cond()), mode, false);
        }
        if (this instanceof Tsx) return cpu.getOpcode("tsx", CpuAddressingMode.NON, false);
        if (this instanceof Txs) return cpu.getOpcode("txs", CpuAddressingMode.NON, false);
        if (this instanceof Clear clear) {
            String mnemonic = switch (clear.reg()) {
                case A -> "cla";
                case X -> "clx";
                case Y -> "cly";
                default -> null;
            };
            return mnemonic == null ? null : cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
        }
        if (this instanceof Swap swap) {
            String mnemonic = swap.pair(RegisterId.A, RegisterId.X) ? "sax"
                    : swap.pair(RegisterId.A, RegisterId.Y) ? "say"
                    : swap.pair(RegisterId.X, RegisterId.Y) ? "sxy" : null;
            return mnemonic == null ? null : cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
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
        if (this instanceof Cld) return cpu.getOpcode("cld", CpuAddressingMode.NON, false);
        if (this instanceof Sed) return cpu.getOpcode("sed", CpuAddressingMode.NON, false);
        if (this instanceof Cli) return cpu.getOpcode("cli", CpuAddressingMode.NON, false);
        if (this instanceof Sei) return cpu.getOpcode("sei", CpuAddressingMode.NON, false);
        if (this instanceof Cle) return cpu.getOpcode("cle", CpuAddressingMode.NON, false);
        if (this instanceof See) return cpu.getOpcode("see", CpuAddressingMode.NON, false);
        if (this instanceof Clv) return cpu.getOpcode("clv", CpuAddressingMode.NON, false);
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
        if (this instanceof Inc inc) return opcodeForAddressed(cpu, "inc", inc.target());
        if (this instanceof Dec dec) return opcodeForAddressed(cpu, "dec", dec.target());
        if (this instanceof Inw || this instanceof Dew) {
            // A word must fit entirely inside its zero-page allocation.
            Addr operand = addr();
            if (operand instanceof Addr.Fixed a && a.address() >= 0xff) return null;
            if (!fitsStorage(operand, 2)) return null;
            return opcodeForAddressed(cpu, this instanceof Inw ? "inw" : "dew", operand);
        }
        return null;
    }

    /** A direct wide operand needs the full storage width. An indirect slot holds a pointer. */
    private static boolean fitsStorage(Addr addr, int bytes) {
        if (addr instanceof Addr.Fixed fixed) return fixed.address() <= 0x10000 - bytes;
        if (addr instanceof Addr.ZpScratch a) return a.slot().byteSize() >= bytes;
        if (addr instanceof Addr.ZpScratchOff a)
            return a.offset() >= 0 && a.offset() <= a.slot().byteSize() - bytes;
        if (addr instanceof Addr.ZpScratchIndIdx a) return a.slot().byteSize() >= 2;
        return true;
    }

    /** JSR and JMP targets are complete addresses even if the value is below $100. */
    private static boolean plainAddress(Addr target) {
        CpuAddressingMode mode = modeFor(target);
        return mode == CpuAddressingMode.ABS || mode == CpuAddressingMode.ZP;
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
        if (reg == RegisterId.Z) return "phz";
        if (reg == RegisterId.X) return "phx";
        if (reg == RegisterId.Y) return "phy";
        return null;
    }

    private static String pullMnemonic(RegisterId reg) {
        if (reg == RegisterId.Z) return "plz";
        if (reg == RegisterId.X) return "plx";
        if (reg == RegisterId.Y) return "ply";
        return null;
    }

    private static CpuOpcode opcodeForAddressed(Cpu65xx cpu, String mnemonic, Addr addr) {
        if (mnemonic == null) return null;
        CpuAddressingMode mode = modeFor(addr);
        return mode == null ? null : cpu.getOpcode(mnemonic, mode, zpFlagFor(addr));
    }

    private static CpuAddressingMode modeFor(Addr addr) {
        if (addr instanceof Addr.Fixed fixed) return fixed.address() <= 255 ? CpuAddressingMode.ZP : CpuAddressingMode.ABS;
        if (addr instanceof Addr.Symbol) return CpuAddressingMode.ABS;
        if (addr instanceof Addr.Abs || addr instanceof Addr.AbsOff || addr instanceof Addr.Zp || addr instanceof Addr.ZpOff)
            return CpuAddressingMode.ABS;
        if (addr instanceof Addr.ImmStr || addr instanceof Addr.ImmInt)
            return CpuAddressingMode.IMM;
        if (addr instanceof Addr.AbsIdxX || addr instanceof Addr.AbsIdxXOff || addr instanceof Addr.StackPageX)
            return CpuAddressingMode.ABX;
        if (addr instanceof Addr.AbsIdxY || addr instanceof Addr.AbsIdxYOff)
            return CpuAddressingMode.ABY;
        if (addr instanceof Addr.ZpIndY)
            return CpuAddressingMode.IZY;
        if (addr instanceof Addr.ZpIndIdx idx) return indirectMode(idx.reg());
        if (addr instanceof Addr.ZpScratchIndIdx idx) return indirectMode(idx.reg());
        if (addr instanceof Addr.ZpInd)
            return CpuAddressingMode.INZ;
        if (addr instanceof Addr.ZpScratch || addr instanceof Addr.ZpScratchOff)
            return CpuAddressingMode.ZP;
        if (addr instanceof Addr.Acc)
            return CpuAddressingMode.NON;
        throw new IllegalArgumentException("Unsupported Addr for opcode lookup: " + addr);
    }

    private static CpuAddressingMode indirectMode(RegisterId index) {
        return switch (index) {
            case Y -> CpuAddressingMode.IZY;
            case Z -> CpuAddressingMode.IZZ;
            default -> null;
        };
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
            default -> null;
        };
    }

    private static String storeMnemonic(RegisterId reg) {
        return switch (reg) {
            case A -> "sta";
            case X -> "stx";
            case Y -> "sty";
            case Z -> "stz";
            default -> null;
        };
    }

    private static String cmpMnemonic(RegisterId reg) {
        return switch (reg) {
            case A -> "cmp";
            case X -> "cpx";
            case Y -> "cpy";
            case Z -> "cpz";
            default -> null;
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

    /** Store zero with STZ when available, otherwise load zero into A and store A. */
    record StoreZero(Addr addr) implements MicroOp {}

    /** Set memory bits selected by A and test the original byte against A. */
    record Tsb(Addr addr) implements MicroOp {}

    /** Clear memory bits selected by A and test the original byte against A. */
    record Trb(Addr addr) implements MicroOp {}

    /** X receives (A AND X) minus an immediate operand. */
    record Axs(Addr addr) implements MicroOp {}

    /** NMOS AND immediate, copying the resulting sign bit to carry. */
    record Anc(Addr addr) implements MicroOp {}

    /** Load A and X from the same memory byte. */
    record Lax(Addr addr) implements MicroOp {}

    /** Write A AND X to memory. */
    record Sax(Addr addr) implements MicroOp {}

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

    /** 65CE02 signed accumulator operations. */
    record Asr() implements MicroOp {}
    record Neg() implements MicroOp {}

    /** 65CE02 word shifts write the addressed word and update carry, N and Z. */
    record Asw(Addr addr) implements MicroOp {}
    record Row(Addr addr) implements MicroOp {}

    /** Native 45GS02 instructions with the Q prefix. */
    enum QInstruction {
        LDQ, STQ, ADCQ, SBCQ, ANDQ, ORQ, EORQ, CPQ, BITQ,
        ASLQ, LSRQ, ASRQ, ROLQ, RORQ, INQ, DEQ;

        private final String mnemonic = name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Addr.Acc selects the implicit Q register (A, X, Y, Z in low-to-high order). */
    record QOp(QInstruction instruction, Addr addr) implements MicroOp {}

    // =========================================================================
    // Register transfer
    // =========================================================================

    /**
     * Register-to-register transfer.
     * {@code tax / tay / txa / tya}
     * (Transfers between X and Y are not available on NMOS 6502.)
     */
    record Transfer(RegisterId src, RegisterId dst) implements MicroOp {}

    /** HuC6280 register clear and exchange preserve flags. */
    record Clear(RegisterId reg) implements MicroOp {}
    record Swap(RegisterId first, RegisterId second) implements MicroOp {
        private boolean pair(RegisterId a, RegisterId b) {
            return first == a && second == b || first == b && second == a;
        }
    }

    record Tsx() implements MicroOp {}
    record Txs() implements MicroOp {}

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
    record Cle() implements MicroOp {}
    record See() implements MicroOp {}

    // =========================================================================
    // Compare — sets N/Z/C; does not modify the register
    // =========================================================================

    /** {@code cmp/cpx/cpy addr} */
    record Cmp(RegisterId reg, Addr addr) implements MicroOp {}

    // =========================================================================
    // Branch and label
    // =========================================================================

    /** Conditional or unconditional branch/jump. */
    record Branch(BranchCond cond, String label, Double fallThroughRate) implements MicroOp {
        /** General branches have no estimate for the instructions at the fall-through site. */
        public Branch(BranchCond cond, String label) { this(cond, label, null); }

        public Branch {
            if (fallThroughRate != null && (!(fallThroughRate >= 0 && fallThroughRate <= 1)
                    || cond == BranchCond.JUMP || !"!+".equals(label)))
                throw new IllegalArgumentException("Invalid fall-through rate " + fallThroughRate);
        }

        /** A local branch around the next straight-line block, ending at an anonymous label. */
        public static Branch skipNext(BranchCond condition, double fallThroughRate) {
            return new Branch(condition, "!+", fallThroughRate);
        }
    }

    /** Emits a label line (e.g. {@code "!e:"} or {@code "!a:"}). */
    record Label(String name) implements MicroOp {}

    /** Calls and non-local jumps always use a complete 16-bit address. */
    record Jsr(Addr target) implements MicroOp {}
    record Jump(Addr target, boolean indirect) implements MicroOp {}
    record Rti() implements MicroOp {}

    /** Compiler tags apply to every physical instruction produced by this operation. */
    enum Tag { CLOB_NONE, CLOB_A, CLOB_X, CLOB_Y, CLOB_Z, OUTSIDE_FLOW }
    record Tagged(MicroOp op, Tag tag) implements MicroOp {}

    /** An inline byte following a call to a routine that consumes its arguments from code. */
    enum Part { BYTE, LOW, HIGH }
    record DataByte(String binding, Part part) implements MicroOp {}

    // =========================================================================
    // Increment / Decrement
    // =========================================================================

    /** Native increment. A CLC/ADC sequence has different flag effects and must be explicit. */
    record Inc(Addr target) implements MicroOp {}

    /** Native decrement. A SEC/SBC sequence has different flag effects and must be explicit. */
    record Dec(Addr target) implements MicroOp {}

    /** Register increment ({@code inx}/{@code iny}). */
    record IncReg(RegisterId reg) implements MicroOp {}

    /** Register decrement ({@code dex}/{@code dey}). */
    record DecReg(RegisterId reg) implements MicroOp {}

    /** 65CE02 increment of a 16-bit word in zero page. */
    record Inw(Addr addr) implements MicroOp {}

    /** 65CE02 decrement of a 16-bit word in zero page. */
    record Dew(Addr addr) implements MicroOp {}
}



