package kickc.runtime.c64;

import kickc.runtime.IecDriveOptions;
import kickc.runtime.PalRunner;
import kickc.runtime.PalWindow;
import picocli.CommandLine;
import picocli.CommandLine.Command;

import java.io.IOException;
import java.nio.file.Path;

/** Standalone PAL C64 launcher. */
@Command(name = "java -jar KickC-Runtime-C64.jar", mixinStandardHelpOptions = true, version = "KickC-Runtime-C64",
      description = "Boot a PAL Commodore 64. With no frame limit, open the live display.")
public final class C64Runner extends PalRunner<InProcessC64Runtime> {
   @CommandLine.Mixin
   private final IecDriveOptions drive = new IecDriveOptions();

   public C64Runner() { super("C64"); }
   @Override protected boolean driveSound() { return drive.soundEnabled(); }

   @Override protected InProcessC64Runtime create(Path directory) throws IOException {
      var machine = new InProcessC64Runtime(directory == null ? C64Roms.discover() : C64Roms.load(directory));
      drive.attach(machine);
      return machine;
   }

   @Override protected PalWindow window(InProcessC64Runtime machine) {
      return new PalWindow(machine, name(), new C64Keyboard(machine));
   }

   public static void main(String[] args) {
      System.exit(new CommandLine(new C64Runner()).execute(args));
   }
}
