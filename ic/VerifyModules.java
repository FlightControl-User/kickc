import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Run from the repository root with "java ic/VerifyModules.java" after packaging
 * KickC-Runtime-C64 with -am. Use --pet, --vic20, --plus4, --cbm2 or --c128 after packaging that machine.
 * Child JVMs see only the installed JARs.
 */
public class VerifyModules {
   private static final Path CORE = Path.of("runtime/core/target");
   private static final Path C64 = Path.of("runtime/c64/target");
   private static final Path C128 = Path.of("runtime/c128/target");
   private static final Path PET = Path.of("runtime/pet/target");
   private static final List<String> CPUS = List.of("Mos6502", "Mos6502X", "Rom6502", "Rom6502X",
         "Wdc65C02", "Csg65CE02", "Huc6280", "Mega45GS02", "Mos6509", "Mos6510", "Mos7501", "Mos8502");

   public static void main(String[] args) throws Exception {
      Path dir = Files.createTempDirectory("KickC IC test ");
      try {
         if(args.length == 0) {
            verifyCpus(dir);
            verifyC64(dir);
         } else if(args.length == 1 && args[0].equals("--pet")) {
            verifyPet(dir);
         } else if(args.length == 1 && args[0].equals("--vic20")) {
            verifyVic20(dir);
         } else if(args.length == 1 && args[0].equals("--c128")) {
            verifyC128(dir);
         } else if(args.length == 1 && args[0].equals("--plus4")) {
            verifyPlus4(dir);
         } else if(args.length == 1 && args[0].equals("--cbm2")) {
            verifyCbm2(dir);
         } else throw new IllegalArgumentException("Usage: java ic/VerifyModules.java [--pet|--vic20|--plus4|--cbm2|--c128]");
      } finally {
         try(var files = Files.walk(dir)) {
            for(Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
         }
      }
   }

   private static void verifyCpus(Path dir) throws Exception {
      Path host = Files.copy(CORE.resolve("KickC-Runtime-Core.jar"), dir.resolve("rt.jar"));
      // LDA #$2A, STA $0400, BRK
      Path prg = Files.write(dir.resolve("probe.prg"), new byte[]{1, 8, (byte)0xa9, 42, (byte)0x8d, 0, 4, 0});
      checkHelp(host, List.of());
      expect(run(host, null, 2, prg.toString()), "No RT CPU providers");
      Path modules = Files.createDirectory(dir.resolve("ic"));
      for(String model : CPUS) {
         String id = model.toLowerCase(Locale.ROOT);
         Path jar = install(CORE, modules, model);
         checkHelp(host, List.of(model));
         String output = run(host, null, 0, "--cpu", id, "--json", "--screen=false", "--state=false",
               "--no-default-regions", "-n", "4", prg.toString());
         expect(output, "cpu=" + id);
         Path report = dir.resolve("probe.runtime.json");
         expect(Files.readString(report), "\"actual\":\"2A ");
         Files.delete(report);
         Files.delete(jar);
         System.out.println("RT passed with only " + id);
      }
      for(String model : CPUS) install(CORE, modules, model);
      checkHelp(host, CPUS);
      expect(run(host, null, 0, "--cpu", "65c02", "-n", "4", prg.toString()), "cpu=wdc65c02");
      checkLoaded(host, "Wdc65C02");
      System.out.println("RT listed all CPUs and loaded only the one selected by alias");
   }

   private static void checkHelp(Path host, List<String> installed) throws Exception {
      String help = run(host, null, 0, "--help");
      for(String model : CPUS) {
         String id = model.toLowerCase(Locale.ROOT);
         if(Pattern.compile("\\b" + id + "\\b").matcher(help).find() != installed.contains(model))
            throw new AssertionError("Unexpected CPU list for " + installed + "\n" + help);
      }
      checkLoaded(host, null);
   }

   private static void checkLoaded(Path host, String selected) throws Exception {
      String log = Files.readString(host.resolveSibling("classes.log"));
      for(String model : CPUS) {
         String provider = "kickc.ic." + model.toLowerCase(Locale.ROOT) + "." + model;
         if(log.contains(provider + " source:") != model.equals(selected))
            throw new AssertionError("Unexpected class loading for " + provider + " with selection " + selected);
      }
   }

   private static void verifyC64(Path dir) throws Exception {
      Path host = Files.copy(C64.resolve("KickC-Runtime-C64.jar"), dir.resolve("c64.jar"));
      Path modules = Files.createDirectory(dir.resolve("board"));
      for(String chip : List.of("Mos6510", "VicII", "Cia", "Sid", "Pla")) install(C64, modules, chip);
      // Reset vector to $E000, where a JMP $E000 loop keeps the motherboard clock running.
      byte[] kernal = new byte[8192];
      kernal[0] = 0x4c;
      kernal[2] = kernal[0x1ffd] = (byte)0xe0;
      Files.write(dir.resolve("kernal.rom"), kernal);
      Files.write(dir.resolve("basic.rom"), new byte[8192]);
      Files.write(dir.resolve("chargen.rom"), new byte[4096]);
      String[] args = {"--rom-dir", dir.toString(), "--frames", "1", "--no-audio"};
      String output = run(host, modules, 0, args);
      // Seven reset clocks and 6,549 JMPs leave two clocks of the next JMP in frame one.
      expect(output, "PC=$E002  cycles=19656  frames=1");
      Files.delete(modules.resolve("KickC-IC-Cia.jar"));
      expect(run(host, modules, 2, args), "mos6526");
      System.out.println("RT-C64 passed with five chip modules and detected the missing CIA");
   }

   private static void verifyC128(Path dir) throws Exception {
      Path host = Files.copy(C128.resolve("KickC-Runtime-C128.jar"), dir.resolve("c128.jar"));
      Path modules = Files.createDirectory(dir.resolve("ic"));
      for(String chip : List.of("Mos8502", "Z80", "VicIIe", "Cia", "Sid", "Mmu", "Vdc", "Pla")) install(C128, modules, chip);
      byte[] kernal = new byte[16384];
      byte[] program = java.util.HexFormat.of().parseHex(
            "2c05d51012" +                     // BIT $D505, BPL $E017 if the 80-column switch is down
            "a9018d20d0" +                     // White VIC border
            "a9348d0004a9308d01044c14e0" +     // Write "40" to the VIC screen and loop
            "a91f8d00d6a9388d01d6a9308d01d6" + // Write "80" through VDC register 31
            "a21a8e00d6bd00e18d01d6ca10f4" +   // Load VDC registers 26..0 from $E100
            "4c34e0");
      System.arraycopy(program, 0, kernal, 0x2000, program.length);
      // 80 by 25, eight dots by eight scans, steady white cursor on the first cell.
      int[] vdc = {127, 80, 0, 0, 38, 0, 25, 0, 0, 7, 0, 8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0x78, 7, 0, 7, 0xf0};
      for(int i = 0; i < vdc.length; i++) kernal[0x2100 + i] = (byte)vdc[i];
      kernal[0x3ffd] = (byte)0xe0;
      Files.write(dir.resolve("kernal.rom"), kernal);
      Files.write(dir.resolve("basiclo.rom"), new byte[16384]);
      Files.write(dir.resolve("basichi.rom"), new byte[16384]);
      Files.write(dir.resolve("chargen.rom"), new byte[8192]);
      for(int columns : new int[]{40, 80}) {
         Path png = dir.resolve(columns + ".png");
         String output = run(host, null, 0, "--rom-dir", dir.toString(), "--frames", "1",
               "--columns", Integer.toString(columns), "--screen", "--png", png.toString());
         if(output.lines().noneMatch(row -> row.startsWith(Integer.toString(columns)) && row.length() == columns))
            throw new AssertionError("Expected " + columns + "-column text\n" + output);
         var image = ImageIO.read(png.toFile());
         if(image == null || image.getWidth() != (columns == 40 ? 384 : 640)
               || image.getHeight() != (columns == 40 ? 270 : 200) || image.getRGB(0, 0) != 0xffffffff)
            throw new AssertionError("Unexpected " + columns + "-column PNG");
      }
      Files.delete(modules.resolve("KickC-IC-Pla.jar"));
      expect(run(host, null, 2, "--rom-dir", dir.toString(), "--frames", "1"), "mos906114");
      Files.delete(modules.resolve("KickC-IC-Vdc.jar"));
      expect(run(host, null, 2, "--rom-dir", dir.toString(), "--frames", "1", "--columns", "80"), "mos8563");
      Files.delete(modules.resolve("KickC-IC-Z80.jar"));
      expect(run(host, null, 2, "--rom-dir", dir.toString(), "--frames", "1"), "z80");
      System.out.println("RT-C128 passed with both display outputs and detected the missing PLA, VDC and Z80");
   }

   private static void verifyVic20(Path dir) throws Exception {
      Path target = Path.of("runtime/vic20/target");
      Path host = Files.copy(target.resolve("KickC-Runtime-VIC20.jar"), dir.resolve("vic20.jar"));
      Path modules = Files.createDirectory(dir.resolve("ic"));
      for(String chip : List.of("Mos6502X", "Via", "VicI")) install(target, modules, chip);
      byte[] kernal = new byte[8192];
      byte[] program = java.util.HexFormat.of().parseHex(
            "a20fbd00e19d0090ca10f7" +     // Load VIC registers from $E100.
            "a9338d0004a9358d00a0" +       // Store '3' at $0400 and '5' at $A000.
            "ad00048d0010ad00a08d0110" +   // Copy back from both expansions to the screen.
            "a9018d00944c26e0");           // White first cell, then JMP $E026.
      System.arraycopy(program, 0, kernal, 0, program.length);
      kernal[0x1ffd] = (byte)0xe0;
      kernal[0x102] = 22;
      kernal[0x103] = 46;
      kernal[0x105] = (byte)0xc0;
      kernal[0x10f] = 0x0e;
      byte[] chargen = new byte[4096];
      chargen[0x33 * 8] = (byte)0x80;
      Files.write(dir.resolve("basic.rom"), new byte[8192]);
      Files.write(dir.resolve("chargen.rom"), chargen);
      for(String model : List.of("pal", "ntsc")) {
         boolean pal = model.equals("pal");
         kernal[0x100] = (byte)(pal ? 12 : 5);
         kernal[0x101] = (byte)(pal ? 38 : 25);
         Files.write(dir.resolve("kernal.rom"), kernal);
         Path png = dir.resolve(model + ".png");
         String output = run(host, null, 0, "--model", model, "--memory", "35k", "--rom-dir", dir.toString(),
               "--frames", "1", "--screen", "--png", png.toString());
         if(output.lines().noneMatch(row -> row.startsWith("35") && row.length() == 22))
            throw new AssertionError("Expected VIC-20 expansion readback on the first line\n" + output);
         var image = ImageIO.read(png.toFile());
         int x = pal ? 56 : 40, y = pal ? 48 : 22;
         if(image == null || image.getWidth() != (pal ? 464 : 432) || image.getHeight() != (pal ? 284 : 233)
               || image.getRGB(x, y) != 0xffffffff || image.getRGB(x + 2, y) != 0xff000000)
            throw new AssertionError("Unexpected " + model + " VIC-I raster");
      }
      Files.delete(modules.resolve("KickC-IC-VicI.jar"));
      expect(run(host, null, 2, "--model", "pal", "--rom-dir", dir.toString(), "--frames", "1"), "mos6561");
      System.out.println("RT-VIC20 passed with PAL, NTSC and 35 KiB expansion and detected the missing VIC-I");
   }

   private static void verifyPlus4(Path dir) throws Exception {
      Path target = Path.of("runtime/plus4/target");
      Path host = Files.copy(target.resolve("KickC-Runtime-Plus4.jar"), dir.resolve("plus4.jar"));
      Path modules = Files.createDirectory(dir.resolve("ic"));
      for(String chip : List.of("Mos7501", "Ted")) install(target, modules, chip);
      // Select $0C00 as the screen, store "4" there, then "6" at its C16 mirror.
      byte[] kernal = new byte[16384];
      byte[] program = java.util.HexFormat.of().parseHex("a9088d14ffa9348d000ca9368d004c4c0fe0");
      System.arraycopy(program, 0, kernal, 0x2000, program.length);
      kernal[0x3ffd] = (byte)0xe0;
      Files.write(dir.resolve("kernal.rom"), kernal);
      Files.write(dir.resolve("basic.rom"), new byte[16384]);
      String[] args = {"--model", "plus4", "--rom-dir", dir.toString(), "--frames", "1", "--screen"};
      expect(run(host, null, 0, args), "4@@@");
      args[1] = "c16";
      expect(run(host, null, 0, args), "6@@@");
      Files.delete(modules.resolve("KickC-IC-Ted.jar"));
      expect(run(host, null, 2, args), "mos7360");
      System.out.println("RT-Plus4 passed with both RAM configurations and detected the missing TED");
   }

   private static void verifyCbm2(Path dir) throws Exception {
      Path target = Path.of("runtime/cbm2/target");
      Path host = Files.copy(target.resolve("KickC-Runtime-CBM2.jar"), dir.resolve("cbm2.jar"));
      Path modules = Files.createDirectory(dir.resolve("ic"));
      for(String chip : List.of("Mos6509", "Tpi", "Acia", "Cia", "Sid", "Crtc")) install(target, modules, chip);
      // Enable VIC-II screen RAM, write '5' to bank 1:$0240 via ($40),Y,
      // overwrite bank 15:$0240 with 0, then copy ($40),Y to the display.
      byte[] kernal = new byte[8192];
      byte[] program = java.util.HexFormat.of().parseHex(
            "a9f18d06de" + "a9018501" + "a9408540a9028541" + "a000a9359140" + "a9008d4002" + "b1408d00d04c21e0");
      System.arraycopy(program, 0, kernal, 0, program.length);
      kernal[0x1ffd] = (byte)0xe0;
      Files.write(dir.resolve("kernal.rom"), kernal);
      Files.write(dir.resolve("basic.rom"), new byte[16384]);
      Files.write(dir.resolve("chargen.rom"), new byte[4096]);
      String[] args = {"--model", "610", "--rom-dir", dir.toString(), "--frames", "1", "--screen"};
      for(String model : List.of("610", "620", "710", "720")) {
         args[1] = model;
         expect(run(host, null, 0, args), "5@");
      }
      Files.delete(modules.resolve("KickC-IC-Crtc.jar"));
      expect(run(host, null, 2, args), "mc6845");
      args[1] = "510";
      install(target, modules, "VicII");
      expect(run(host, null, 0, args), "5@");
      Files.delete(modules.resolve("KickC-IC-Tpi.jar"));
      expect(run(host, null, 2, args), "mos6525");
      System.out.println("RT-CBM2 passed with both display types and detected missing CRTC and TPI modules");
   }

   private static void verifyPet(Path dir) throws Exception {
      Path host = Files.copy(PET.resolve("KickC-Runtime-PET.jar"), dir.resolve("pet.jar"));
      Path modules = Files.createDirectory(dir.resolve("ic"));
      for(String chip : List.of("Mos6502X", "Pia", "Via", "Crtc")) install(PET, modules, chip);
      // Reset to $F000. Write a screen code to $8000 and loop at $F005.
      byte[] kernal = new byte[4096];
      byte[] program = java.util.HexFormat.of().parseHex("a92a8d00804c05f0");
      System.arraycopy(program, 0, kernal, 0, program.length);
      kernal[0xffd] = (byte)0xf0;
      Files.write(dir.resolve("kernal.rom"), kernal);
      Files.write(dir.resolve("basic.rom"), new byte[12288]);
      Files.write(dir.resolve("editor.rom"), new byte[2048]);
      Files.write(dir.resolve("chargen.rom"), new byte[2048]);
      String[] args = {"--model", "pet8032", "--rom-dir", dir.toString(), "--frames", "1", "--screen"};
      expect(run(host, null, 0, args), "*@");
      Files.delete(modules.resolve("KickC-IC-Crtc.jar"));
      expect(run(host, null, 2, args), "mc6845");
      Files.write(dir.resolve("basic.rom"), new byte[8192]);
      args[1] = "2001";
      expect(run(host, null, 0, args), "cycles=16640  frames=1");
      System.out.println("RT-PET passed with both CRTC and discrete video boards");
   }

   private static Path install(Path target, Path modules, String chip) throws Exception {
      String name = "KickC-IC-" + chip + ".jar";
      return Files.copy(target.resolve("ic").resolve(name), modules.resolve(name));
   }

   private static String run(Path host, Path modules, int exit, String... args) throws Exception {
      List<String> command = new ArrayList<>();
      command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
      command.add("-Djava.awt.headless=true");
      Files.deleteIfExists(host.resolveSibling("classes.log"));
      command.add("-Xlog:class+load=info:file=classes.log:none");
      if(modules != null) command.add("-Dkickc.ic.path=" + modules);
      command.add("-jar");
      command.add(host.toString());
      command.addAll(List.of(args));
      Path log = host.resolveSibling("run.log");
      Process child = new ProcessBuilder(command).directory(host.getParent().toFile())
            .redirectErrorStream(true).redirectOutput(log.toFile()).start();
      if(!child.waitFor(45, TimeUnit.SECONDS)) {
         child.destroyForcibly().waitFor();
         throw new AssertionError("Timed out " + command);
      }
      String output = Files.readString(log);
      if(child.exitValue() != exit) throw new AssertionError(command + " exited " + child.exitValue() + "\n" + output);
      return output;
   }

   private static void expect(String output, String text) {
      if(!output.contains(text)) throw new AssertionError("Expected " + text + "\n" + output);
   }
}
