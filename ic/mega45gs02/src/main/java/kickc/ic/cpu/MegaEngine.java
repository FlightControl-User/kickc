package kickc.ic.cpu;

import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;

public final class MegaEngine extends Ce02Engine {
   public MegaEngine(CpuBus bus) {
      super(bus);
   }

   @Override public void execute(CpuOpcode opcode) {
      if(opcode.getOpcode().length >= 3) QuadInstructions.execute(this, opcode);
      else super.execute(opcode);
   }

   @Override protected ResolvedAddress resolveAddress(CpuAddressingMode mode) {
      if(mode == CpuAddressingMode.LIN || mode == CpuAddressingMode.LIZ) {
         // Only the low 16 bits of long pointers reach RT's flat address bus.
         int base = read16Zp(fetch8());
         return new ResolvedAddress((base + (mode == CpuAddressingMode.LIZ ? z : 0)) & 0xffff, false);
      }
      return super.resolveAddress(mode);
   }
}
