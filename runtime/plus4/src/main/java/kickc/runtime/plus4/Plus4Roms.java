package kickc.runtime.plus4;

import kickc.runtime.CbmRoms;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** The KERNAL includes both character sets. The Plus/4 has two extra function ROM sockets. */
public final class Plus4Roms {
   private final byte[] basic, kernal, low, high;

   public Plus4Roms(byte[] basic, byte[] kernal) {
      this(basic, kernal, null, null);
   }

   public Plus4Roms(byte[] basic, byte[] kernal, byte[] low, byte[] high) {
      this.basic = CbmRoms.checked(basic, 16384, "BASIC");
      this.kernal = CbmRoms.checked(kernal, 16384, "KERNAL");
      this.low = low == null ? null : CbmRoms.checked(low, 16384, "Function low");
      this.high = high == null ? null : CbmRoms.checked(high, 16384, "Function high");
   }

   public static Plus4Roms discover(Plus4Model model) throws IOException {
      return load(CbmRoms.directory("PLUS4", "xplus4"), model);
   }

   public static Plus4Roms load(Path directory, Plus4Model model) throws IOException {
      byte[] basic = CbmRoms.load(directory, "basic", "318006-01");
      byte[] kernal = CbmRoms.load(directory, "kernal", "318004-05");
      if(model == Plus4Model.C16) return new Plus4Roms(basic, kernal);
      return new Plus4Roms(basic, kernal, function(directory, "low", "317053-01"),
            function(directory, "high", "317054-01"));
   }

   private static byte[] function(Path directory, String name, String part) throws IOException {
      for(String file : new String[]{"function-" + name + ".rom", "3plus1-" + part + ".bin", part + ".bin"}) {
         Path path = directory.resolve(file);
         if(Files.isRegularFile(path)) return Files.readAllBytes(path);
      }
      return null;
   }

   int read(int address, int bank, Plus4Model model) {
      boolean upper = address >= 0xc000;
      int selection = (upper ? bank >> 2 : bank) & 3;
      byte[] rom = switch(selection) {
         case 0 -> upper ? kernal : basic;
         case 1 -> model == Plus4Model.PLUS4 ? (upper ? high : low) : null;
         default -> null; // No cartridges attached.
      };
      return rom == null ? 255 : rom[address & 0x3fff] & 255;
   }
}
