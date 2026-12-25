package kickc.runtime.vic20;

import kickc.ic.VicI;
import kickc.runtime.BasicV2Roms;
import kickc.runtime.CbmRoms;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Vic20Roms extends BasicV2Roms {
   public Vic20Roms(byte[] basic, byte[] kernal, byte[] chargen) {
      super(basic, kernal, chargen);
   }

   public static Vic20Roms discover(Vic20Model model) throws IOException {
      return load(CbmRoms.directory("VIC20", "xvic"), model);
   }

   public static Vic20Roms load(Path directory, Vic20Model model) throws IOException {
      boolean pal = model.standard() == VicI.Standard.PAL;
      Path regional = directory.resolve(pal ? "kernal-pal.rom" : "kernal-ntsc.rom");
      return new Vic20Roms(CbmRoms.load(directory, "basic", "901486-01"),
            Files.isRegularFile(regional) ? Files.readAllBytes(regional)
                  : CbmRoms.load(directory, "kernal", pal ? "901486-07" : "901486-06"),
            CbmRoms.load(directory, "chargen", "901460-03"));
   }
}
