package kickc.ic.mega45gs02;

import kickc.cpu.Cpu65xx;
import kickc.cpu.cpus.Cpu45GS02;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.cpu.MegaEngine;

import java.util.List;

public final class Mega45GS02 implements CpuModule {
   @Override public String id() { return "mega45gs02"; }
   @Override public List<String> aliases() { return List.of("45gs02"); }
   @Override public Cpu65xx instructionSet() { return Cpu45GS02.INSTANCE; }
   @Override public CpuEngine create(CpuBus bus) { return new MegaEngine(bus); }
}
