package kickc.runtime;

import kickc.runtime.c64.C64Audio;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ServiceConfigurationError;
import java.util.concurrent.Callable;

/** Shared PAL launcher, including bounded execution, audio and image capture. */
public abstract class PalRunner<T extends PalMachine> implements Callable<Integer> {
   private final String name;
   protected String name() { return name; }

   protected PalRunner(String name) { this.name = name; }

   protected abstract T create(Path directory) throws IOException;
   protected abstract PalWindow window(T machine);
   protected boolean driveSound() { return true; }
   protected java.awt.image.BufferedImage image(T machine) { return machine.displayImage(); }
   protected String[] rows(T machine) { return C64MemoryMap.screenRows(machine.getMemory()); }

   @Parameters(index = "0", arity = "0..1", description = "PRG to load when BASIC is ready.")
   private Path prg;

   protected final boolean hasProgram() { return prg != null; }

   @Option(names = "--keyboard", paramLabel = "us|be", converter = KeyboardLayout.Converter.class,
         description = "Host keyboard layout for the live window (US QWERTY or Belgian AZERTY).")
   private KeyboardLayout keyboard;

   @Option(names = "--rom-dir", description = "Directory containing the machine ROMs.")
   private Path directory;

   @Option(names = "--start", description = "SYS address in hex. Defaults to RUN for a BASIC PRG or SYS to the PRG load address.")
   private String start;

   @Option(names = "--frames", description = "Run headlessly for N frames after reset or PRG injection.")
   private int frames;

   @Option(names = "--show-screen", description = "Also show the live window during a bounded run.")
   private boolean show;

   @Option(names = "--screen-scale", defaultValue = "2", description = "Window pixel scale (1 to 6).")
   private int scale;

   @Option(names = "--audio", negatable = true, description = "Play audio through Java Sound (default on for live windows).")
   private Boolean audio;

   @Option(names = "--volume", defaultValue = "100", description = "Audio playback volume, 0 to 100 percent.")
   private int volume;

   @Option(names = "--png", description = "Save the last display frame to a PNG file.")
   private Path png;

   @Option(names = "--screen", description = "Print the text screen at exit.")
   private boolean screen;

   @Override
   public Integer call() throws InterruptedException {
      try {
         if(frames < 0)
            throw new IllegalArgumentException("Invalid frame limit");
         if(scale < 1 || scale > 6) throw new IllegalArgumentException("Screen scale must be 1 to 6");
         if(start != null && prg == null) throw new IllegalArgumentException("--start requires a PRG");
         C64Audio.Controls playback = new C64Audio.Controls();
         playback.setVolume(volume);
         T machine = create(directory);
         if(prg != null) {
            Integer address = start == null ? null : RuntimeReport.parseHex(start, start);
            machine.autostart(Files.readAllBytes(prg), address);
         }
         InProcess6502Runtime.ExecutionResult result;
         boolean window = show || frames == 0;
         boolean audible = audio != null ? audio : window;
         try(C64Audio sound = !audible ? null : window ? C64Audio.live(playback) : C64Audio.paced(playback)) {
            IecDriveSound mix = sound != null && machine instanceof IecMachine board && !board.drives().isEmpty()
                  ? new IecDriveSound(sound, board.drives(), driveSound()) : null;
            machine.audio(mix == null ? sound : mix);
            if(window) {
               result = window(machine).run(scale, frames, keyboard == null ? KeyboardLayout.preferred() : keyboard, sound, mix);
            } else {
               result = machine.runFrames(frames);
            }
         } finally {
            machine.audio(null);
            if(machine instanceof IecMachine board) board.flushDrives();
         }
         if(playback.error() != null) System.err.println(name() + " audio: " + playback.error());
         System.out.printf("%s %s  PC=$%04X  cycles=%d  frames=%d%n",
               machine.videoStandard(), name(), result.programCounter(), result.cycles(), machine.palClocks() / machine.clocksPerFrame());
         if(screen) {
            for(String row : rows(machine)) System.out.println(row);
         }
         if(png != null) ImageIO.write(image(machine), "png", png.toFile());
         if(result.stopReason() == InProcess6502Runtime.StopReason.CYCLE_BUDGET) return 0;
         System.err.println(result.stopReason() + " " + result.detail());
         return 1;
      } catch(ServiceConfigurationError | IOException | IllegalArgumentException | IllegalStateException | UnsupportedOperationException ex) {
         System.err.println(name() + ": " + ex.getMessage());
         return 2;
      }
   }
}
