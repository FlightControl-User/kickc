package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.kickc.model.TargetCpu;

/** Stateless assembly renderers. ROM targets share the corresponding CPU instruction set. */
public final class CpuTargetRegistry {
    private static final CpuTarget CSG65CE02 = new CpuTargetWdc65c02(TargetCpu.CSG65CE02);
    private static final CpuTarget HUC6280 = new CpuTargetWdc65c02(TargetCpu.HUC6280);
    private static final CpuTarget MEGA45GS02 = new CpuTargetWdc65c02(TargetCpu.MEGA45GS02);

    private CpuTargetRegistry() {}

    public static CpuTarget of(TargetCpu targetCpu) {
        return switch (targetCpu) {
            case MOS6502, ROM6502 -> CpuTargetMos6502.INSTANCE;
            case MOS6502X, ROM6502X -> CpuTargetMos6502x.INSTANCE;
            case WDC65C02 -> CpuTargetWdc65c02.INSTANCE;
            case CSG65CE02 -> CSG65CE02;
            case HUC6280 -> HUC6280;
            case MEGA45GS02 -> MEGA45GS02;
        };
    }
}

