package kickc.ic.cpu;

import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;

/** CMOS instructions shared by the WDC, CSG, Hudson and MEGA variants. */
public class CmosEngine extends Mos6502Engine {
   public CmosEngine(CpuBus bus) {
      super(bus);
   }

   @Override protected boolean nmos() { return false; }

   @Override protected ResolvedAddress resolveAddress(CpuAddressingMode mode) {
      if(mode == CpuAddressingMode.INZ) return new ResolvedAddress(read16Zp(fetch8()), false);
      return super.resolveAddress(mode);
   }

   protected void bitUpdateFlags(int old, int value) {
      setFlag(FLAG_ZERO, (old & a) == 0);
   }

   @Override protected void executeExtended(CpuOpcode opcode) {
      String mnemonic = opcode.getMnemonic();
      CpuAddressingMode mode = opcode.getAddressingMode();
      int code = opcode.getOpcode()[0];
      if(mode == CpuAddressingMode.REZ || (code & 15) == 7) {
         int address = basePage | fetch8();
         int mask = 1 << ((code >>> 4) & 7);
         boolean set = (code & 0x80) != 0;
         int value = read8(address);
         if(mode == CpuAddressingMode.REZ) branch(((value & mask) != 0) == set);
         else write8(address, set ? value | mask : value & ~mask);
         return;
      }
      switch(mnemonic) {
         case "bra" -> {
            int offset = (byte)fetch8();
            int target = (pc + offset) & 0xffff;
            if(pageCrossed(pc, target)) bus.advance(1);
            pc = target;
         }
         case "tsb", "trb" -> {
            int address = resolveWriteAddress(mode);
            int old = read8(address);
            int value = mnemonic.equals("tsb") ? old | a : old & ~a;
            bitUpdateFlags(old, value);
            write8(address, value);
         }
         case "phx" -> push8(x);
         case "phy" -> push8(y);
         case "plx" -> setZN(x = pop8());
         case "ply" -> setZN(y = pop8());
         case "stz" -> write8(resolveWriteAddress(mode), 0);
         default -> super.executeExtended(opcode);
      }
   }
}
