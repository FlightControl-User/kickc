package dk.camelot64.kickc.runtime;

/**
 * Loads a C64-style PRG into memory. First two bytes are little-endian load address.
 */
public final class PrgLoader {

   private PrgLoader() {
   }

   public static LoadedPrg loadToMemory(byte[] prg, byte[] memory) {
      if(memory.length != C64MemoryMap.MEMORY_SIZE) {
         throw new IllegalArgumentException("Memory must be exactly 64K");
      }
      if(prg == null || prg.length < 3) {
         throw new IllegalArgumentException("PRG must contain load address and at least one data byte");
      }

      int loadAddress = (prg[0] & 0xff) | ((prg[1] & 0xff) << 8);
      int bytesToCopy = prg.length - 2;
      if(loadAddress + bytesToCopy > C64MemoryMap.MEMORY_SIZE) {
         throw new IllegalArgumentException("PRG does not fit in 64K memory");
      }

      System.arraycopy(prg, 2, memory, loadAddress, bytesToCopy);
      return new LoadedPrg(loadAddress, (loadAddress + bytesToCopy - 1) & 0xffff, bytesToCopy);
   }

   public record LoadedPrg(int startAddress, int endAddress, int payloadSize) {
   }
}

