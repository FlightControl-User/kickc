package kickc.ic.csg65ce02;

import kickc.cpu.Cpu65xx;
import kickc.cpu.cpus.Cpu65CE02;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.cpu.Ce02Engine;

import java.util.List;

public final class Csg65CE02 implements CpuModule {
   @Override public String id() { return "csg65ce02"; }
   @Override public List<String> aliases() { return List.of("65ce02"); }
   @Override public Cpu65xx instructionSet() { return Cpu65CE02.INSTANCE; }
   @Override public CpuEngine create(CpuBus bus) { return new Ce02Engine(bus); }
}
