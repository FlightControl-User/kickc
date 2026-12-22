package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.kickc.model.TargetCpu;

/** Each 65C02-family target uses its own opcode table and register set. */
public final class CpuTargetWdc65c02 extends CpuTargetMos6502 {
    public static final CpuTargetWdc65c02 INSTANCE = new CpuTargetWdc65c02(TargetCpu.WDC65C02);

    CpuTargetWdc65c02(TargetCpu target) {
        super(target);
    }
}



