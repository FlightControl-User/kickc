package kickc.ic.pla;

import kickc.ic.C64Pla;

/** C64 PLA with GAME and EXROM held high. Writes under ROM reach physical RAM. */
public final class Mos906114 implements C64Pla {
   @Override public String id() { return "mos906114"; }

   @Override public Target cpu(int address, int port, boolean write) {
      if((address & 0xf000) == 0xd000 && (port & 3) != 0) {
         if((port & 4) != 0) return Target.IO;
         if(!write) return Target.CHARGEN;
      }
      if(write) return Target.RAM;
      if(address >= 0xe000 && (port & 2) != 0) return Target.KERNAL;
      if(address >= 0xa000 && address < 0xc000 && (port & 3) == 3) return Target.BASIC;
      return Target.RAM;
   }

   @Override public Target vic(int address) {
      return (address & 0x7000) == 0x1000 ? Target.CHARGEN : Target.RAM;
   }
}
