package dk.camelot64.kickc.fragment.microop;

/**
 * Strategy interface that lowers a {@link MicroOps} sequence to CPU-specific assembly lines.
 * <p>
 * {@link CpuTargetMos6502} is the semantic oracle (baseline MOS 6502 correctness reference).
 * Other targets subclass it and override only the micro-ops where a better instruction exists:
 * <ul>
 *   <li>{@link CpuTargetMos6502x} — adds undocumented-opcode peepholes (LAX, SAX, DCP, …)</li>
 *   <li>{@link CpuTargetWdc65c02} — adds 65C02-specific instructions (STZ, INC A, PHX/PLX, …)</li>
 * </ul>
 * <p>
 * See [FRAG-MICROOP-SELECTOR].
 */
public interface CpuTarget {

    /**
     * Unique identifier matching the
     * {@link dk.camelot64.kickc.model.TargetCpu} name
     * (e.g., {@code "mos6502"}, {@code "mos6502x"}, {@code "wdc65c02"}).
     */
    String getId();

    /**
     * Lower a single {@link MicroOp} to zero or more ASM lines.
     * Called once per micro-op by the default {@link #lowerAll} implementation.
     *
     * @param op the micro-op to lower
     * @return the emitted ASM lines (never {@code null}; may be empty for no-op micro-ops)
     */
    AsmLines lower(MicroOp op);

    /**
     * Lower a complete {@link MicroOps} sequence to a flat list of ASM lines.
     * <p>
     * The default implementation resolves a canonical scratch layout ending at {@code $ff}
     * before lowering. This keeps legacy callers that only pass a {@link MicroOps} sequence
     * on the typed-scratch path instead of silently bypassing {@link ScratchLayout}.
     * Override to apply whole-sequence peephole passes.
     *
     * @param sequence the micro-op sequence
     * @return the lowered ASM lines
     */
    default AsmLines lowerAll(MicroOps sequence) {
        return lowerAll(sequence, ScratchLayout.fromSolution(sequence, 0xff));
    }

    /**
     * Lower a complete {@link MicroOps} sequence using a resolved scratch layout.
     * <p>
     * Implementations that support {@link Addr.ZpScratch}-family operands should override
     * this method. The default lowers the sequence op-by-op with the provided layout already
     * resolved by the caller or the canonical {@link #lowerAll(MicroOps)} path.
     */
    default AsmLines lowerAll(MicroOps sequence, ScratchLayout scratchLayout) {
        AsmLines.Builder out = AsmLines.builder();
        for (MicroOp op : sequence.getOps()) {
            out.addAll(lower(op));
        }
        return out.build();
    }
}
