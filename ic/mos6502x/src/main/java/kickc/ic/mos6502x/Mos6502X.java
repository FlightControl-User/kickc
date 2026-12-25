package kickc.ic.mos6502x;

import kickc.cpu.Cpu65xx;
import kickc.cpu.CpuOpcode;
import kickc.cpu.cpus.Cpu6502Illegal;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.cpu.Mos6502XCycles;
import kickc.ic.cpu.Mos6502XInstructions;

import java.util.List;

public final class Mos6502X implements CpuModule {
   @Override public String id() { return "mos6502x"; }
   @Override public List<String> aliases() { return List.of("6502x"); }
   @Override public Cpu65xx instructionSet() { return INSTRUCTIONS; }
   @Override public CpuEngine create(CpuBus bus) { return new Mos6502XCycles(bus, DECODE); }

   private static final Cpu65xx INSTRUCTIONS = new Mos6502XInstructions(Cpu6502Illegal.NAME);
   private static final CpuOpcode[] DECODE = new CpuOpcode[256];
   static {
      for(CpuOpcode op : INSTRUCTIONS.getAllOpcodes()) DECODE[op.getOpcode()[0]] = op;
   }
}
