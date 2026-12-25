package kickc.runtime;

import kickc.runtime.diskdrive.c1541.C1541;
import kickc.runtime.diskdrive.c1541.C1541Roms;
import kickc.runtime.diskdrive.c1571.C1571;
import kickc.runtime.diskdrive.c1571.C1571Roms;
import kickc.runtime.diskdrive.c1581.C1581;
import kickc.runtime.diskdrive.c1581.C1581Roms;
import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Predicate;

/** Host policy for choosing one of the independently packaged IEC boards. */
final class DriveModels {
   private DriveModels() {}

   /** Both raw MFM suffixes describe the same format. Unrecognized names can still use D64/G64 detection. */
   static String format(Path path) {
      String name = path == null ? "" : path.toString().toLowerCase(Locale.ROOT);
      int dot = name.lastIndexOf('.');
      if(dot < 0) return "";
      String suffix = name.substring(dot + 1);
      return switch(suffix) {
         case "img", "mfm" -> "mfm";
         case "d64", "g64", "d71", "d81" -> suffix;
         default -> "";
      };
   }

   static String model(Path path) {
      return switch(format(path)) {
         case "d71", "mfm" -> "1571";
         case "d81" -> "1581";
         default -> "1541";
      };
   }

   static boolean compatible(String drive, Path path) {
      String format = model(path);
      return drive.equals(format) || drive.equals("1571") && format.equals("1541");
   }

   static String extension(DiskImage disk) {
      if(disk instanceof MfmImage) return "mfm";
      if(disk instanceof D81Image) return "d81";
      if(disk instanceof D71Image) return "d71";
      return disk instanceof G64Image ? "g64" : "d64";
   }

   /** A copy must reopen with the original format and, for raw MFM, the same sector layout. */
   record Recovery(String suggestedName, Predicate<Path> accepts) {}

   static Recovery recovery(DiskImage image) {
      if(image instanceof MfmImage mfm)
         return new Recovery(mfm.suggestedName(), path -> format(path).equals("mfm") && mfm.compatible(path));
      String extension = extension(image);
      boolean detectable = extension.equals("d64") || extension.equals("g64");
      return new Recovery("recovered." + extension, path -> {
         String format = format(path);
         return format.equals(extension) || detectable && format.isEmpty();
      });
   }

   static DiskImage load(Path path) throws IOException {
      return switch(format(path)) {
         case "mfm" -> MfmImage.load(path);
         case "d71" -> D71Image.load(path);
         case "d81" -> D81Image.load(path);
         default -> DiskImage.load(path);
      };
   }

   static DiskImage blank(Path path) {
      return switch(format(path)) {
         case "mfm" -> MfmImage.blank(path);
         case "d71" -> D71Image.blank("KICKC", "KC");
         case "d81" -> D81Image.blank("KICKC", "KC");
         case "g64" -> G64Image.blank("KICKC", "KC");
         default -> D64Image.blank("KICKC", "KC");
      };
   }

   static IecDrive create(String model, int device, Path directory) throws IOException {
      if(directory == null) directory = switch(model) {
         case "1541" -> C1541Roms.findDirectory();
         case "1571" -> C1571Roms.findDirectory();
         case "1581" -> C1581Roms.findDirectory();
         default -> throw new IllegalArgumentException("Unknown drive model " + model);
      };
      if(directory == null) throw new IOException("Missing " + model + " DOS ROM. Supply --drive-rom-dir DIR or set C" + model + "_ROM_DIR.");
      return switch(model) {
         case "1541" -> new C1541(C1541Roms.load(directory), device);
         case "1571" -> new C1571(C1571Roms.load(directory), device);
         case "1581" -> new C1581(C1581Roms.load(directory), device);
         default -> throw new IllegalArgumentException("Unknown drive model " + model);
      };
   }
}
