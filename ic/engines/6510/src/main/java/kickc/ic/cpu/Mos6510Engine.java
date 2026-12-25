package kickc.ic.cpu;

import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.ProcessorPort;

/** NMOS-compatible CPU with an integrated port. The package determines which inputs are bonded. */
public final class Mos6510Engine extends Mos6502XCycles implements ProcessorPort {
   private final int inputMask;
   private final int registerMask;
   private int direction;
   private int latch;

   Mos6510Engine(CpuBus bus, CpuOpcode[] decode, int inputMask, int registerMask) {
      super(bus, decode);
      this.inputMask = inputMask;
      this.registerMask = registerMask;
   }

   @Override public void reset(int start) {
      super.reset(start);
      direction = latch = 0;
   }

   @Override public void startFromResetVector() {
      // The reset sequence performs three stack reads instead of pushing the interrupt frame.
      sp = 0xfd;
      p = FLAG_UNUSED | FLAG_INTERRUPT_DISABLE;
      bus.advance(7);
      super.startFromResetVector();
   }

   @Override public void copyStateFrom(CpuEngine source) {
      var other = (Mos6510Engine)source;
      if(inputMask != other.inputMask || registerMask != other.registerMask)
         throw new IllegalArgumentException("CPU port models differ");
      super.copyStateFrom(other);
      direction = other.direction;
      latch = other.latch;
   }

   @Override public int readPort(int register, int inputs) {
      return switch(register) {
         case 0 -> direction;
         case 1 -> (direction & latch) | (~direction & inputs & inputMask);
         default -> throw new IllegalArgumentException("Invalid processor port register " + register);
      };
   }

   @Override public void writePort(int register, int value) {
      switch(register) {
         case 0 -> direction = value & registerMask;
         case 1 -> latch = value & registerMask;
         default -> throw new IllegalArgumentException("Invalid processor port register " + register);
      }
   }
}
