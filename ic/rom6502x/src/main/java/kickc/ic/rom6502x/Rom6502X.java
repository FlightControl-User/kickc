package kickc.ic.rom6502x;

import kickc.cpu.Cpu65xx;
import kickc.cpu.cpus.Cpu6502Illegal;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.cpu.Mos6502XEngine;

public final class Rom6502X implements CpuModule {
   @Override public String id() { return "rom6502x"; }
   @Override public Cpu65xx instructionSet() { return Cpu6502Illegal.INSTANCE; }
   @Override public CpuEngine create(CpuBus bus) { return new Mos6502XEngine(bus); }
}
