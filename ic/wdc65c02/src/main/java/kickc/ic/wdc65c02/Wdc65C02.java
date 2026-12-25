package kickc.ic.wdc65c02;

import kickc.cpu.Cpu65xx;
import kickc.cpu.cpus.Cpu65C02;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.cpu.CmosEngine;

import java.util.List;

public final class Wdc65C02 implements CpuModule {
   @Override public String id() { return "wdc65c02"; }
   @Override public List<String> aliases() { return List.of("65c02"); }
   @Override public Cpu65xx instructionSet() { return Cpu65C02.INSTANCE; }
   @Override public CpuEngine create(CpuBus bus) { return new CmosEngine(bus); }
}
