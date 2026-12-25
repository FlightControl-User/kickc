package kickc.runtime.c128;

import kickc.runtime.CbmRoms;
import kickc.runtime.c64.C64Roms;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.CRC32;

/** Native C128 ROMs. The 16 KiB KERNAL image also contains the screen editor and Z80 BIOS. */
public final class C128Roms {
   private final byte[] low, high, kernal, chargen;
   private final C64Roms compatibility;

   public C128Roms(byte[] low, byte[] high, byte[] kernal, byte[] chargen) {
      this(low, high, kernal, chargen, null);
   }

   public C128Roms(byte[] low, byte[] high, byte[] kernal, byte[] chargen, C64Roms compatibility) {
      this.low = CbmRoms.checked(low, 16384, "BASIC low");
      this.high = CbmRoms.checked(high, 16384, "BASIC high");
      this.kernal = CbmRoms.checked(kernal, 16384, "KERNAL");
      this.chargen = CbmRoms.checked(chargen, 8192, "Character ROM");
      this.compatibility = compatibility;
   }

   public C64Roms compatibility() { return compatibility; }

   public C128Roms withC64(C64Roms c64) {
      return new C128Roms(low, high, kernal, chargen, c64);
   }

   int basic(int address) { return (address < 0x8000 ? low : high)[address & 0x3fff] & 255; }
   int kernal(int address) { return kernal[address & 0x3fff] & 255; }
   /** The guest MFM loader calls internal entry points of the 318020-05
    * Z80 BIOS. The rest of the KERNAL may differ between localized ROMs. */
   boolean supportsMfmBootstrap() {
      var crc = new CRC32();
      crc.update(kernal, 0x1000, 0x1000);
      return crc.getValue() == 0xc38d83c6L;
   }

   int chargen(int address) { return chargen[0x1000 | (address & 0xfff)] & 255; }

   public static C128Roms load(Path directory) throws IOException {
      byte[] characters = CbmRoms.load(directory, "chargen", "390059-01");
      return new C128Roms(CbmRoms.load(directory, "basiclo", "318018-04"),
            CbmRoms.load(directory, "basichi", "318019-04"),
            CbmRoms.load(directory, "kernal", "318020-05"),
            characters, compatibility(directory, characters));
   }

   /** VICE x128 sets store the C64 firmware beside the native ROMs. The low
    * 4 KiB of the C128 character generator is wired to the C64 character set. */
   private static C64Roms compatibility(Path directory, byte[] characters) throws IOException {
      if(Files.isRegularFile(directory.resolve("basic64-901226-01.bin"))
            || Files.isRegularFile(directory.resolve("basic64.rom")) || Files.isRegularFile(directory.resolve("basic64.bin"))) {
         return new C64Roms(CbmRoms.load(directory, "basic64", "901226-01"),
               CbmRoms.load(directory, "kernal64", "901227-03"), Arrays.copyOf(characters, 4096));
      }
      // The C64 ROM set is optional for native BASIC and CP/M.
      try {
         return C64Roms.discover();
      } catch(IOException | IllegalArgumentException absent) {
         return null;
      }
   }

   public static C128Roms discover() throws IOException {
      return load(CbmRoms.directory("C128", "x128"));
   }
}
