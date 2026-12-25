package kickc.runtime.pet;

import static kickc.runtime.pet.PetModel.*;

/** Extra RAM on the 8096, 8296 and SuperPET. The video circuit always sees the base board. */
final class PetExpansion {
   private final boolean superPet;
   private final byte[] banks = new byte[65536];
   private int control;
   private boolean enabled, protectedRam, diagnostic;

   PetExpansion(PetModel model) {
      superPet = model == SUPERPET;
   }

   void reset() {
      control = 0;
      enabled = superPet;
      protectedRam = diagnostic = false;
   }

   void copyStateFrom(PetExpansion source) {
      System.arraycopy(source.banks, 0, banks, 0, banks.length);
      control = source.control;
      enabled = source.enabled;
      protectedRam = source.protectedRam;
      diagnostic = source.diagnostic;
   }

   boolean diagnostic() { return diagnostic; }

   /** Return -1 if the base board drives the bus. */
   int offset(int address) {
      if(!enabled || address < 0x8000) return -1;
      if(superPet) return (address & 0xf000) == 0x9000 ? (control & 15) * 4096 + (address & 4095) : -1;
      if(address < 0x9000 && (control & 0x20) != 0) return -1;
      if((address & 0xf800) == 0xe800 && (control & 0x40) != 0) return -1;
      int select = address < 0xc000 ? 4 : 8;
      return (address & 0x7fff) | ((control & select) == 0 ? 0 : 0x8000);
   }

   int read(int offset) { return banks[offset] & 255; }

   boolean writeProtected(int address) {
      return superPet ? protectedRam : (control & (address < 0xc000 ? 1 : 2)) != 0;
   }

   boolean write(int address, int value) {
      if(superPet && address >= 0xeff8 && address < 0xf000) {
         if(address >= 0xeffe) enabled = (value & 1) == 0;
         else if(address >= 0xeffc) control = value;
         else if((control & 0x80) != 0) {
            protectedRam = (value & 2) == 0;
            diagnostic = (value & 8) != 0;
         }
         return true;
      }
      int offset = offset(address);
      if(offset >= 0 && !writeProtected(address)) banks[offset] = (byte)value;
      // $FFF0 is write-only. A write also reaches the previously selected RAM bank.
      if(!superPet && address == 0xfff0) {
         control = value;
         enabled = (value & 0x80) != 0;
         return true;
      }
      return offset >= 0;
   }
}
