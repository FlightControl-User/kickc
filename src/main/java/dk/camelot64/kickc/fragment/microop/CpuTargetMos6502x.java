package dk.camelot64.kickc.fragment.microop;

/**
 * MOS 6502 + undocumented (illegal) opcodes CPU target.
 * <p>
 * In Stage M1 this class is a transparent stub that delegates every lowering to
 * the base {@link CpuTargetMos6502}.  Undocumented-opcode peepholes (LAX, SAX,
 * DCP, ISC, ANC, SBX, …) are added phase-by-phase during the rework described
 * in [FRAG-MICROOP-PHASE-REWORK].
 * <p>
 * When peepholes are active this class will override
 * {@link #lowerAll(MicroOpSequence)} to apply a sliding-window peephole pass
 * <em>after</em> the base lowering, with each rule gated behind a per-opcode
 * sub-flag ({@code --mos6502x-stable-only}) to handle silicon variance issues
 * explained in [FRAG-MICROOP-RISKS] item 3.
 * <p>
 * Planned peepholes (see [FRAG-MICROOP-PEEPHOLES]):
 * <ul>
 *   <li>{@code LOAD(A, addr) + TRANSFER(A, X)} → {@code lax addr} — saves 1 instr, 1 byte</li>
 *   <li>{@code STORE(A, addr) + STORE(X, addr)} → {@code sax addr} — saves 1 instr, 2 bytes</li>
 *   <li>{@code DEC(mem) + CMP(A, mem) + BRANCH(NEQ)} → {@code dcp mem; bne} — saves 1 instr, 2 bytes</li>
 *   <li>{@code AND(A, IMM $80) + ROL(A)} → {@code anc #$80; rol} — saves 1 byte (for {@code _ror_7})</li>
 *   <li>{@code SEC + SBC_X_IMM(k)} → {@code sbx #k} — saves 2 bytes</li>
 * </ul>
 */
public class CpuTargetMos6502x extends CpuTargetMos6502 {

    /** Singleton instance. */
    public static final CpuTargetMos6502x INSTANCE = new CpuTargetMos6502x();

    protected CpuTargetMos6502x() {}

    @Override
    public String getId() {
        return "mos6502x";
    }

    // Peephole overrides will be added here during per-phase rework.
    // The base mos6502 lowering is used unchanged for Stage M1.
}

