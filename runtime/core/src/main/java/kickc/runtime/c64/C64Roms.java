package kickc.runtime.c64;

import kickc.runtime.BasicV2Roms;
import kickc.runtime.CbmRoms;

import java.io.IOException;
import java.nio.file.Path;

/** A complete C64 ROM set. No firmware is patched or copied over physical RAM. */
public final class C64Roms extends BasicV2Roms {
   public C64Roms(byte[] basic, byte[] kernal, byte[] chargen) {
      super(basic, kernal, chargen);
   }

   /** Accept a single directory containing the three raw dumps, including VICE names. */
   public static C64Roms load(Path directory) throws IOException {
      return new C64Roms(
            CbmRoms.load(directory, "basic", "901226-01"),
            CbmRoms.load(directory, "kernal", "901227-03"),
            CbmRoms.load(directory, "chargen", "901225-01"));
   }

   public static C64Roms discover() throws IOException {
      return load(CbmRoms.directory("C64", "x64sc"));
   }
}
