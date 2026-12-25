package kickc.ic.rom6502;

import kickc.cpu.Cpu65xx;
import kickc.cpu.cpus.Cpu6502Official;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.cpu.Mos6502Engine;

public final class Rom6502 implements CpuModule {
   @Override public String id() { return "rom6502"; }
   @Override public Cpu65xx instructionSet() { return Cpu6502Official.INSTANCE; }
   @Override public CpuEngine create(CpuBus bus) { return new Mos6502Engine(bus); }
}
