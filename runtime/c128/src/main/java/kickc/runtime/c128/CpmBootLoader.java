package kickc.runtime.c128;

import java.io.IOException;
import java.io.UncheckedIOException;

/** The 1571 and 1581 loaders both stage CPM+.SYS in bank zero at $4000. */
final class CpmBootLoader {
   private CpmBootLoader() {}

   static byte[] program(String name, int address, int length) {
      try(var input = CpmBootLoader.class.getResourceAsStream(name)) {
         if(input == null) throw new IllegalStateException("Missing CP/M loader " + name);
         byte[] prg = input.readAllBytes();
         if(prg.length != 2 + length || (prg[0] & 255) != (address & 255) || (prg[1] & 255) != (address >>> 8))
            throw new IllegalStateException("Invalid CP/M loader " + name);
         return prg;
      } catch(IOException ex) {
         throw new UncheckedIOException(ex);
      }
   }

   static int systemSectors(byte[] h, int length) {
      // CPM+.SYS describes each segment by its top page and page count.
      // Keep the 8502 and Z80 work areas clear of the $4000 file buffer.
      int common = h[1] & 255, banked = h[3] & 255, bios = h[7] & 255, tables = h[9] & 255;
      if(common == 0 || banked == 0 || bios == 0 || tables == 0
            || (1 + tables + common + banked + bios) * 256 != length
            || (h[0] & 255) - common < 0x40 + length / 256
            || (h[2] & 255) - banked < 0x40 + banked + bios
            || (h[6] & 255) > 0x30 || (h[6] & 255) - bios < (h[8] & 255) + tables)
         throw new IllegalArgumentException("Invalid or unsupported C128 CP/M Plus system header in CPM+.SYS");
      return Math.ceilDiv(length, 512);
   }
}
