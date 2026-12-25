package kickc.runtime.pet;

import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.KeyboardLayout;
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
import java.util.ServiceConfigurationError;
import java.util.concurrent.Callable;

/** Standalone PET runner for 6502 and SuperPET 6809 programs. */
@Command(name = "java -jar KickC-Runtime-PET.jar", mixinStandardHelpOptions = true, version = "KickC-Runtime-PET",
      description = "Boot a Commodore PET. With no frame limit, open the live display.")
public final class PetRunner implements Callable<Integer> {
   @Parameters(index = "0", arity = "0..1", description = "6502 PRG, or native 6809 S19, PRG or BIN.")
   private Path prg;

   @Option(names = {"--model", "-model"}, defaultValue = "pet8032", description =
         "KickC target or PET model (default: ${DEFAULT-VALUE}). Use --list-models to list targets.")
   private String model;

   @Option(names = "--cpu", description = "6502 (default) or 6809 (SuperPET only).")
   private String cpu;

   @Option(names = "--list-models", description = "List PET models and exit.")
   private boolean list;

   @Option(names = "--rom-dir", description = "Directory with BASIC, editor, KERNAL and character ROMs.")
   private Path directory;

   @Option(names = "--start", description = "Hex SYS or 6809 entry address. Required as load address for raw BIN.")
   private String start;

   @Option(names = "--frames", description = "Run headlessly for N frames after reset or PRG injection.")
   private int frames;

   @Option(names = "--show-screen", description = "Also show the live window during a bounded run.")
   private boolean show;

   @Option(names = "--audio", negatable = true, description = "Play VIA CB2 sound (default on for live CRTC models).")
   private Boolean audio;

   @Option(names = "--volume", defaultValue = "100", description = "Speaker volume, 0 to 100 percent.")
   private int volume;

   @Option(names = "--screen-scale", defaultValue = "2", description = "Window pixel scale (1 to 6).")
   private int scale;

   @Option(names = "--keyboard", paramLabel = "us|be", converter = KeyboardLayout.Converter.class,
         description = "Host keyboard layout for the live window.")
   private KeyboardLayout keyboard;

   @Option(names = "--png", description = "Save the last screen to a PNG file.")
   private Path png;

   @Option(names = "--screen", description = "Print the PET text screen at exit.")
   private boolean screen;

   public static void main(String[] args) {
      System.exit(new CommandLine(new PetRunner()).execute(args));
   }

   @Override public Integer call() throws InterruptedException {
      try {
         if(list) {
            for(PetModel pet : PetModel.values())
               System.out.printf("%-9s BASIC %d  %2d KiB main RAM  %dx25  %s keyboard%n",
                     pet.id(), pet.basicVersion(), pet.ramSize() / 1024, pet.columns(),
                     pet.businessKeyboard() ? "business" : "graphics");
            System.out.println("superpet-6809  Waterloo firmware  80x25  business keyboard");
            return 0;
         }
         if(frames < 0) throw new IllegalArgumentException("Invalid frame limit");
         if(scale < 1 || scale > 6) throw new IllegalArgumentException("Screen scale must be 1 to 6");
         if(volume < 0 || volume > 100) throw new IllegalArgumentException("Volume must be 0 to 100");
         if(start != null && prg == null) throw new IllegalArgumentException("--start requires a program");
         boolean waterloo = SuperPet6809.ID.equalsIgnoreCase(model);
         PetModel pet = waterloo ? PetModel.SUPERPET : PetModel.parse(model);
         if(cpu != null && !cpu.equals("6809") && !cpu.equals("6502"))
            throw new IllegalArgumentException("Expected --cpu 6502 or 6809");
         if(waterloo && "6502".equals(cpu)) throw new IllegalArgumentException("Use --model superpet for 6502 mode");
         if("6809".equals(cpu)) waterloo = true;
         if(waterloo && pet != PetModel.SUPERPET) throw new IllegalArgumentException("The 6809 requires --model superpet");
         var sp = waterloo ? new SuperPet6809(directory == null ? WaterlooRoms.discover() : WaterlooRoms.load(directory)) : null;
         var machine = waterloo ? sp.board() : new InProcessPetRuntime(
               directory == null ? PetRoms.discover(pet) : PetRoms.load(pet, directory));
         InProcess6502Runtime.ExecutionResult result;
         boolean live = show || frames == 0;
         boolean play = audio != null ? audio : live && pet.crtc();
         if(prg != null) {
            Integer address = start == null ? null : RuntimeReport.parseHex(start, start);
            if(waterloo) sp.load(prg, address);
            else machine.autostart(Files.readAllBytes(prg), address);
         }
         PetSpeaker speaker = !play ? null : live ? PetSpeaker.live(volume) : openSpeaker();
         try(speaker) {
            machine.setSpeaker(speaker);
            if(live) {
               var layout = keyboard == null ? KeyboardLayout.preferred() : keyboard;
               result = waterloo ? PetWindow.run(sp, scale, frames, layout) : PetWindow.run(machine, scale, frames, layout);
            } else result = waterloo ? sp.runFrames(frames) : machine.runFrames(frames);
         } finally {
            machine.setSpeaker(null);
         }
         if(speaker != null && speaker.error() != null) System.err.println("PET audio: " + speaker.error());
         System.out.printf("%s  PC=$%04X  cycles=%d  frames=%d%n",
               waterloo ? SuperPet6809.ID : pet.id(), result.programCounter(), result.cycles(), machine.frames());
         if(screen) PetDisplay.rows(machine).forEach(System.out::println);
         if(png != null) ImageIO.write(PetDisplay.image(machine), "png", png.toFile());
         if(result.stopReason() == InProcess6502Runtime.StopReason.CYCLE_BUDGET) return 0;
         System.err.println(result.stopReason() + " " + result.detail());
         return 1;
      } catch(ServiceConfigurationError | IOException | IllegalArgumentException | IllegalStateException |
              UnsupportedOperationException ex) {
         System.err.println("PET: " + ex.getMessage());
         return 2;
      }
   }

   private PetSpeaker openSpeaker() {
      try {
         return PetSpeaker.open(volume);
      } catch(LineUnavailableException | IllegalArgumentException ex) {
         System.err.println("PET audio unavailable, continuing silently: " + ex.getMessage());
         return null;
      }
   }
}
