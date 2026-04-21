package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.kickc.model.TargetCpu;

/**
 * Maps {@link TargetCpu} enum values to their {@link CpuTarget} lowering implementations.
 * <p>
 * CPUs that share an instruction profile (e.g., ROM6502 vs MOS6502) resolve to the
 * same {@link CpuTarget} instance.  Targets beyond Stage M1 scope (CSG65CE02, HUC6280,
 * MEGA45GS02) fall back to the nearest ancestor until their own target is implemented.
 * <p>
 * See [FRAG-MICROOP-SELECTOR] and [FRAG-MICROOP-65CE02] for the deferred targets.
 */
public final class CpuTargetRegistry {

    private CpuTargetRegistry() {}

    /**
     * Return the {@link CpuTarget} for the given {@link TargetCpu}.
     *
     * @param targetCpu the compile-time CPU target
     * @return the corresponding lowering implementation (never {@code null})
     */
    public static CpuTarget of(TargetCpu targetCpu) {
        switch (targetCpu) {
            case MOS6502:
            case ROM6502:
                return CpuTargetMos6502.INSTANCE;
            case MOS6502X:
            case ROM6502X:
                return CpuTargetMos6502x.INSTANCE;
            case WDC65C02:
                return CpuTargetWdc65c02.INSTANCE;
            // CSG65CE02 and later descendants fall back to wdc65c02 until
            // CpuTargetWdc65ce02 is implemented (see [FRAG-MICROOP-65CE02]).
            case CSG65CE02:
            case HUC6280:
            case MEGA45GS02:
                return CpuTargetWdc65c02.INSTANCE;
            default:
                throw new IllegalArgumentException("No CpuTarget registered for: " + targetCpu);
        }
    }
}

