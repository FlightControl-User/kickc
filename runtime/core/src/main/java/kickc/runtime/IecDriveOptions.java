package kickc.runtime;

import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.DiskImage;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;

/** Drive options shared by launchers with a serial bus. */
public final class IecDriveOptions {
   @Option(names = "--drive8", description = "Attach IEC device 8 (default model 1541).")
   private boolean drive8;

   @Option(names = "--drive9", description = "Attach IEC device 9 (default model 1541).")
   private boolean drive9;

   @Option(names = "--drive10", description = "Attach IEC device 10 (default model 1541).")
   private boolean drive10;

   @Option(names = "--drive11", description = "Attach IEC device 11 (default model 1541).")
   private boolean drive11;

   @Option(names = "--drive8-model", paramLabel = "1541|1571|1581", description = "Override automatic drive 8 model selection.")
   private String model8;
   @Option(names = "--drive9-model", paramLabel = "1541|1571|1581", description = "Override automatic drive 9 model selection.")
   private String model9;
   @Option(names = "--drive10-model", paramLabel = "1541|1571|1581", description = "Override automatic drive 10 model selection.")
   private String model10;
   @Option(names = "--drive11-model", paramLabel = "1541|1571|1581", description = "Override automatic drive 11 model selection.")
   private String model11;

   private static final String MOUNT = "Mount a D64, G64, D71, D81 or raw MFM image (.img or .mfm) on drive ";
   private static final String CREATE = "Create a writable D64, G64, D71, D81 or raw CP/M data disk (.img or .mfm) for drive ";

   @Option(names = "--disk8", paramLabel = "IMAGE", description = MOUNT + "8. Read-only by default.")
   private Path disk8;
   @Option(names = "--disk9", paramLabel = "IMAGE", description = MOUNT + "9. Read-only by default.")
   private Path disk9;
   @Option(names = "--disk10", paramLabel = "IMAGE", description = MOUNT + "10. Read-only by default.")
   private Path disk10;
   @Option(names = "--disk11", paramLabel = "IMAGE", description = MOUNT + "11. Read-only by default.")
   private Path disk11;

   @Option(names = {"--writable", "--writable8"}, description = "Write changes back to the file selected by --disk8.")
   private boolean writable8;
   @Option(names = "--writable9", description = "Write changes back to the file selected by --disk9.")
   private boolean writable9;
   @Option(names = "--writable10", description = "Write changes back to the file selected by --disk10.")
   private boolean writable10;
   @Option(names = "--writable11", description = "Write changes back to the file selected by --disk11.")
   private boolean writable11;

   @Option(names = "--new-disk8", paramLabel = "IMAGE", description = CREATE + "8. Requires a new file.")
   private Path newDisk8;
   @Option(names = "--new-disk9", paramLabel = "IMAGE", description = CREATE + "9. Requires a new file.")
   private Path newDisk9;
   @Option(names = "--new-disk10", paramLabel = "IMAGE", description = CREATE + "10. Requires a new file.")
   private Path newDisk10;
   @Option(names = "--new-disk11", paramLabel = "IMAGE", description = CREATE + "11. Requires a new file.")
   private Path newDisk11;

   @Option(names = "--drive-rom-dir", paramLabel = "DIR",
         description = "Load drive firmware from DIR. Defaults to drive 8 when no drives are selected.")
   private Path directory;

   @Option(names = "--no-drive-sound", description = "Mute drive motors and head movement without muting the computer.")
   private boolean muteDrives;

   public boolean soundEnabled() { return !muteDrives; }

   private record Unit(int number, boolean attach, String model, Path disk, Path newDisk, boolean writable) {
      boolean enabled() { return attach || model != null || disk != null || newDisk != null || writable; }
      Path path() { return newDisk != null ? newDisk : disk; }
      String selectedModel() { return model == null ? DriveModels.model(path()) : model; }

      void validate() {
         if(newDisk != null && disk != null)
            throw new IllegalArgumentException("Select either --disk" + number + " or --new-disk" + number);
         if(writable && disk == null && newDisk == null)
            throw new IllegalArgumentException("--writable" + (number == 8 ? "" : number) + " requires --disk" + number);
         if(model != null && !List.of("1541", "1571", "1581").contains(model))
            throw new IllegalArgumentException("Expected 1541, 1571 or 1581 for --drive" + number + "-model");
         if(path() != null && !DriveModels.compatible(selectedModel(), path()))
            throw new IllegalArgumentException("Drive " + number + " (" + selectedModel() + ") cannot mount " + path());
      }
   }

   private List<Unit> units(Path disk) {
      return List.of(new Unit(8, drive8, model8, disk, newDisk8, writable8),
            new Unit(9, drive9, model9, disk9, newDisk9, writable9),
            new Unit(10, drive10, model10, disk10, newDisk10, writable10),
            new Unit(11, drive11, model11, disk11, newDisk11, writable11));
   }

   public boolean enabled() { return directory != null || units(disk8).stream().anyMatch(Unit::enabled); }

   public void attach(IecMachine machine) throws IOException {
      attach(machine, null);
   }

   /** A native boot can supply the device 8 image without altering the parsed options. */
   public void attach(IecMachine machine, Path bootDisk) throws IOException {
      attach(machine, bootDisk, null);
   }

   /** Create a supplied boot image only after validating all drive options. Its mount still honors --writable. */
   public void attach(IecMachine machine, Path bootDisk, DiskImage newBootImage) throws IOException {
      if(bootDisk != null && (disk8 != null || newDisk8 != null))
         throw new IllegalArgumentException("Select only one disk for device 8");
      if(newBootImage != null && (bootDisk == null || !DriveModels.recovery(newBootImage).accepts().test(bootDisk)))
         throw new IllegalArgumentException("Incompatible boot disk filename " + bootDisk +
               ". Choose a name like " + DriveModels.recovery(newBootImage).suggestedName());
      var units = units(bootDisk != null ? bootDisk : disk8);
      var selected = units.stream().filter(Unit::enabled).toList();
      if(selected.isEmpty()) {
         if(directory == null) return;
         selected = List.of(units.getFirst());
      }
      // Check the whole selection before creating any new images. A duplicate
      // target may not exist yet, so Files.isSameFile alone cannot catch it.
      var writers = new HashMap<Path, Integer>();
      for(var unit : selected) {
         unit.validate();
         if(unit.newDisk != null && Files.exists(unit.newDisk)) throw new FileAlreadyExistsException(unit.newDisk.toString());
         if(unit.newDisk == null && !unit.writable && !(unit.number == 8 && newBootImage != null)) continue;
         Path target = unit.path();
         Integer previous = writers.put(target.toAbsolutePath().normalize(), unit.number);
         if(previous != null) throw new IOException(target + " is already writable in drive " + previous);
      }
      for(var unit : selected) {
         var drive = DriveModels.create(unit.selectedModel(), unit.number, directory);
         if(unit.newDisk != null) {
            DiskImage image = DriveModels.blank(unit.newDisk);
            image.create(unit.newDisk);
            drive.mountWritable(image, unit.newDisk);
         } else if(unit.disk != null) {
            DiskImage image;
            if(unit.number == 8 && newBootImage != null) {
               newBootImage.create(unit.disk);
               image = newBootImage;
            } else image = DriveModels.load(unit.disk);
            mount(machine.drives(), drive, image, unit.disk, unit.writable);
         }
         machine.attachDrive(drive);
      }
   }

   static void mount(List<IecDrive> drives, IecDrive drive, DiskImage image, Path path, boolean writable) throws IOException {
      if(!DriveModels.compatible(drive.model(), path))
         throw new IOException("Drive " + drive.deviceNumber() + " (" + drive.model() + ") cannot mount " + path);
      if(!writable) {
         drive.mount(image);
         return;
      }
      for(var other : drives) {
         if(other != drive && other.backingFile() != null && Files.isSameFile(path, other.backingFile()))
            throw new IOException(path + " is already writable in drive " + other.deviceNumber());
      }
      drive.mountWritable(image, path);
   }
}
