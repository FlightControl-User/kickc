package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.kickc.model.TargetCpu;

/** Undocumented instructions are selected and costed by the graph before rendering. */
public final class CpuTargetMos6502x extends CpuTargetMos6502 {
    public static final CpuTargetMos6502x INSTANCE = new CpuTargetMos6502x();

    private CpuTargetMos6502x() {
        super(TargetCpu.MOS6502X);
    }
}

