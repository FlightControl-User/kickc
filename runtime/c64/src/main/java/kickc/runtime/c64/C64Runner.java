package kickc.runtime.c64;

import kickc.runtime.C64MemoryMap;
import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.RuntimeReport;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import javax.imageio.ImageIO;
import javax.sound.sampled.LineUnavailableException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/** Standalone PAL C64 launcher. */
@Command(name = "java -jar KickC-Runtime-C64.jar", mixinStandardHelpOptions = true, version = "KickC-Runtime-C64",
      description = "Boot a PAL Commodore 64. With no frame limit, open the live display.")
public final class C64Runner implements Callable<Integer> {
   @Parameters(index = "0", arity = "0..1", description = "PRG to load when BASIC is ready.")
   private Path prg;

   @Option(names = "--rom-dir", description = "Directory containing BASIC, KERNAL and chargen ROMs.")
   private Path directory;

   @Option(names = "--start", description = "SYS address in hex. Defaults to RUN for $0801 or SYS to the PRG load address.")
   private String start;

   @Option(names = "--frames", description = "Run headlessly for N PAL frames after reset or PRG injection.")
   private int frames;

   @Option(names = "--show-screen", description = "Also show the live window during a bounded run.")
   private boolean show;

   @Option(names = "--screen-scale", defaultValue = "2", description = "Window pixel scale (1 to 6).")
   private int scale;

   @Option(names = "--audio", negatable = true, description = "Play the SID through Java Sound (default on for live windows).")
   private Boolean audio;

   @Option(names = "--volume", defaultValue = "100", description = "SID playback volume, 0 to 100 percent.")
   private int volume;

   @Option(names = "--png", description = "Save the last VIC-II frame to a PNG file.")
   private Path png;

   @Option(names = "--screen", description = "Print the default $0400 text screen at exit.")
   private boolean screen;

   public static void main(String[] args) {
      System.exit(new CommandLine(new C64Runner()).execute(args));
   }

   @Override
   public Integer call() throws InterruptedException {
      try {
         if(frames < 0 || frames > Integer.MAX_VALUE / C64VicII.CYCLES_PER_FRAME)
            throw new IllegalArgumentException("Invalid frame limit");
         if(scale < 1 || scale > 6) throw new IllegalArgumentException("Screen scale must be 1 to 6");
         if(start != null && prg == null) throw new IllegalArgumentException("--start requires a PRG");
         C64Audio.Controls playback = new C64Audio.Controls();
         playback.setVolume(volume);
         C64Roms roms = directory == null ? C64Roms.discover() : C64Roms.load(directory);
         InProcessC64Runtime machine = new InProcessC64Runtime(roms);
         if(prg != null) {
            Integer address = start == null ? null : RuntimeReport.parseHex(start, start);
            machine.autostart(Files.readAllBytes(prg), address);
         }
         InProcess6502Runtime.ExecutionResult result;
         boolean window = show || frames == 0;
         boolean audible = audio != null ? audio : window;
         try(C64Audio sound = audible ? play(machine.sid(), playback) : null) {
            if(window) {
               result = C64Window.run(machine, scale, frames);
            } else {
               long limit = (machine.vic().frames() + frames) * C64VicII.CYCLES_PER_FRAME;
               result = machine.runUntilStopOrCycles(Integer.MAX_VALUE, limit);
            }
         }
         if(playback.error() != null) System.err.println("C64 audio: " + playback.error());
         System.out.printf("PAL C64  PC=$%04X  cycles=%d  frames=%d%n",
               result.programCounter(), result.cycles(), machine.vic().frames());
         if(screen) {
            for(String row : C64MemoryMap.screenRows(machine.getMemory())) System.out.println(row);
         }
         if(png != null) ImageIO.write(machine.vic().image(), "png", png.toFile());
         if(result.stopReason() == InProcess6502Runtime.StopReason.CYCLE_BUDGET) return 0;
         System.err.println(result.stopReason() + " " + result.detail());
         return 1;
      } catch(IOException | IllegalArgumentException | IllegalStateException | UnsupportedOperationException ex) {
         System.err.println("C64: " + ex.getMessage());
         return 2;
      }
   }

   private static C64Audio play(C64Sid sid, C64Audio.Controls controls) {
      try {
         return C64Audio.open(sid, controls);
      } catch(LineUnavailableException ex) {
         System.err.println("C64 audio unavailable, continuing silently: " + ex.getMessage());
         return null;
      }
   }
}
