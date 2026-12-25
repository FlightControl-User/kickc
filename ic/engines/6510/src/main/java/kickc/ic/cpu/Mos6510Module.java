package kickc.ic.cpu;

import kickc.cpu.Cpu65xx;
import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;

import java.util.List;

/** Shared instruction decoder and processor port for the 6510, 7501 and 8502. */
public abstract class Mos6510Module implements CpuModule {
   private final String model;
   private final int inputMask;
   private final int registerMask;
   private final Cpu65xx instructions;
   private final CpuOpcode[] decode = new CpuOpcode[256];

   protected Mos6510Module(String model, int inputMask) {
      this(model, inputMask, 0xff);
   }

   protected Mos6510Module(String model, int inputMask, int registerMask) {
      this.model = model;
      this.inputMask = inputMask;
      this.registerMask = registerMask;
      instructions = new Mos6502XInstructions(id());
      for(CpuOpcode op : instructions.getAllOpcodes()) decode[op.getOpcode()[0]] = op;
   }

   @Override public final String id() { return "mos" + model; }
   @Override public List<String> aliases() { return List.of(model); }
   @Override public Cpu65xx instructionSet() { return instructions; }
   @Override public CpuEngine create(CpuBus bus) { return new Mos6510Engine(bus, decode, inputMask, registerMask); }
}
