package kickc.ic.huc6280;

import kickc.cpu.Cpu65xx;
import kickc.cpu.cpus.CpuHuc6280;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.cpu.HudsonEngine;

public final class Huc6280 implements CpuModule {
   @Override public String id() { return "huc6280"; }
   @Override public Cpu65xx instructionSet() { return CpuHuc6280.INSTANCE; }
   @Override public CpuEngine create(CpuBus bus) { return new HudsonEngine(bus); }
}
