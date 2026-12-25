package kickc.runtime.cbm2;

import kickc.runtime.diskdrive.c1001.C1001;
import kickc.runtime.diskdrive.c2031.C2031;
import kickc.runtime.diskdrive.c4040.C4040;
import kickc.runtime.diskdrive.c8050.C8050;
import kickc.runtime.diskdrive.c8250.C8250;
import kickc.runtime.diskdrive.ieee.IeeeBus;
import kickc.runtime.diskdrive.ieee.IeeeDrive;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/** Board policy for selecting independently packaged IEEE drives and assigning media. */
public final class IeeeDrives {
   private IeeeDrives() {}

   public static String detect(Path file) {
      String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
      if(name.endsWith(".d80")) return "8050";
      if(name.endsWith(".d82")) return "8250";
      return "4040";
   }

   public static IeeeDrive attach(IeeeBus bus, int device, String model, Path disk, Path second, boolean writable)
         throws IOException {
      if(model == null) {
         if(disk == null && second == null) throw new IllegalArgumentException("Expected an IEEE drive model or disk");
         model = detect(disk == null ? second : disk);
      }
      IeeeDrive drive = switch(model.toLowerCase(Locale.ROOT)) {
         case "2031" -> new C2031(device);
         case "4040" -> new C4040(device);
         case "8050" -> new C8050(device);
         case "8250" -> new C8250(device);
         case "1001", "sfd1001", "sfd-1001" -> new C1001(device);
         default -> throw new IllegalArgumentException("Unknown IEEE drive " + model);
      };
      if(second != null && drive.units() < 2)
         throw new IllegalArgumentException("Drive " + model + " has only unit 0");
      if(disk != null) drive.mount(0, disk, writable);
      if(second != null) drive.mount(1, second, writable);
      bus.attach(drive);
      return drive;
   }
}
