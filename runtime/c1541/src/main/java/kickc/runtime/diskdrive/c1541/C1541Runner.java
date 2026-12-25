package kickc.runtime.diskdrive.c1541;

import kickc.ic.ClockedCpu;
import kickc.runtime.diskdrive.image.DiskImage;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/** Standalone power-on check for Commodore DOS 2.6. No host computer is required. */
@CommandLine.Command(name = "c1541", mixinStandardHelpOptions = true,
      description = "Boot a standalone 1541 and print the DOS power-on message.")
public final class C1541Runner implements Callable<Integer> {
   @CommandLine.Option(names = "--rom-dir", description = "Directory containing the 1541 DOS ROM.")
   private Path directory;

   @CommandLine.Option(names = "--disk8", paramLabel = "IMAGE", description = "Mount a D64 or G64 read-only.")
   private Path disk;

   public static void main(String[] args) {
      System.exit(new CommandLine(new C1541Runner()).execute(args));
   }

   @Override public Integer call() {
      if(directory == null) directory = C1541Roms.findDirectory();
      if(directory == null) {
         System.err.println("Missing 1541 DOS ROM. Supply --rom-dir DIR or set C1541_ROM_DIR.");
         return 1;
      }
      try {
         var drive = new C1541(C1541Roms.load(directory));
         if(disk != null) drive.mount(DiskImage.load(disk));
         String status = boot(drive);
         if(disk != null) System.out.println("Mounted " + disk + " (read only)");
         System.out.println(status);
         System.out.printf("1541 idle at $%04X after %,d cycles%n", drive.getProgramCounter(), drive.getCycles());
         return 0;
      } catch(IOException | IllegalStateException ex) {
         System.err.println(ex.getMessage());
         return 1;
      }
   }

   // Keep ROM-specific addresses out of the drive hardware. IDL1 scans the
   // command and job queues repeatedly. Observe a full pass and read ERRBUF.
   static String boot(C1541 drive) {
      long limit = drive.getCycles() + 2_000_000;
      int passes = 0;
      while(drive.getCycles() < limit) {
         if(drive.tick() != ClockedCpu.Event.INSTRUCTION || drive.getProgramCounter() != 0xebff) continue;
         if(++passes < 2 || drive.isMotorOn() || drive.isLedOn()) continue;
         var status = new StringBuilder();
         for(int addr = 0x02d5; addr <= 0x02f8; addr++) {
            int ch = drive.peek(addr);
            if(ch == 0 || ch == 13) break;
            status.append((char)ch);
         }
         if(!status.toString().startsWith("73,"))
            throw new IllegalStateException("Missing DOS power-on status in the 1541 error buffer");
         return status.toString();
      }
      throw new IllegalStateException("1541 DOS did not reach idle after %,d cycles (PC=$%04X)"
            .formatted(drive.getCycles(), drive.getProgramCounter()));
   }
}
