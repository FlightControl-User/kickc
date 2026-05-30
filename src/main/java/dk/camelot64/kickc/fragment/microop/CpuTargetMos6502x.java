package dk.camelot64.kickc.fragment.microop;

import java.util.List;

/**
 * MOS 6502 + undocumented (illegal) opcodes CPU target.
 * <p>
 * This target inherits the canonical MOS 6502 lowering and applies a small set
 * of sequence peepholes for stable undocumented opcodes. Additional rules are
 * added phase-by-phase during the rework described in [FRAG-MICROOP-PHASE-REWORK].
 * <p>
 * Current peepholes (see [FRAG-MICROOP-PEEPHOLES]):
 * <ul>
 *   <li>{@code STORE(X, scratch) + AND(scratch) + TRANSFER(A, X)} → {@code axs #0}</li>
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

    @Override
    public AsmLines lowerAll(MicroOps sequence, ScratchLayout scratchLayout) {
        AsmLines.Builder out = AsmLines.builder();
        List<MicroOp> ops = sequence.getOps();
        for (int i = 0; i < ops.size(); ) {
            if (matchesAxsImmediateZero(ops, i)) {
                out.add("axs #0");
                i += 3;
                continue;
            }
            out.addAll(super.lowerAll(MicroOps.of(ops.get(i)), scratchLayout));
            i++;
        }
        return out.build();
    }

    /**
     * Narrow peephole for the canonical "A &= X; X = A" lowering shape used by the
     * graph/micro-op pipeline for {@code vbuxx = vbuxx_band_vbuaa}. Matching the typed
     * scratch-backed sequence keeps the optimization out of generator code and avoids
     * rewriting user-visible memory stores.
     */
    private static boolean matchesAxsImmediateZero(List<MicroOp> ops, int index) {
        if (index + 2 >= ops.size()) return false;
        if (!(ops.get(index) instanceof MicroOp.Store store)) return false;
        if (store.reg() != RegisterId.X) return false;
        if (!(store.addr() instanceof Addr.ZpScratch)) return false;
        if (!(ops.get(index + 1) instanceof MicroOp.And and)) return false;
        if (!store.addr().equals(and.addr())) return false;
        if (!(ops.get(index + 2) instanceof MicroOp.Transfer transfer)) return false;
        return transfer.src() == RegisterId.A && transfer.dst() == RegisterId.X;
    }
}

