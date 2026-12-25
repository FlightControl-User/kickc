package kickc.runtime;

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
      var loaded = inspect(prg);
      System.arraycopy(prg, 2, memory, loaded.startAddress(), loaded.payloadSize());
      return loaded;
   }

   /** Validate the range before a machine checks its physical RAM configuration. */
   public static LoadedPrg inspect(byte[] prg) {
      if(prg == null || prg.length < 3) {
         throw new IllegalArgumentException("PRG must contain load address and at least one data byte");
      }

      int loadAddress = (prg[0] & 0xff) | ((prg[1] & 0xff) << 8);
      int bytesToCopy = prg.length - 2;
      if(bytesToCopy > C64MemoryMap.MEMORY_SIZE - loadAddress) {
         throw new IllegalArgumentException("PRG does not fit in 64K memory");
      }

      return new LoadedPrg(loadAddress, (loadAddress + bytesToCopy - 1) & 0xffff, bytesToCopy);
   }

   @FunctionalInterface
   public interface RamWriter {
      void write(int address, int value);
   }

   /** Set BASIC V2 end pointers and queue RUN or SYS in the editor's keyboard buffer. */
   public static void submitBasicV2(LoadedPrg loaded, Integer entry, int basicStart, RamWriter writer) {
      int end = loaded.endAddress() + 1;
      writer.write(0xae, end);
      writer.write(0xaf, end >>> 8);
      boolean basic = entry == null && loaded.startAddress() == basicStart;
      if(basic) {
         for(int ptr = 0x2d; ptr <= 0x31; ptr += 2) {
            writer.write(ptr, end);
            writer.write(ptr + 1, end >>> 8);
         }
      }
      String command = basic ? "RUN\r" : "SYS" + (entry == null ? loaded.startAddress() : entry) + "\r";
      for(int i = 0; i < command.length(); i++) writer.write(0x277 + i, command.charAt(i));
      writer.write(0xc6, command.length());
   }

   public record LoadedPrg(int startAddress, int endAddress, int payloadSize) {
   }
}

