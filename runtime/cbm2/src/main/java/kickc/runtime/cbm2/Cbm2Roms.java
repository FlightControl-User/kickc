package kickc.runtime.cbm2;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** System-bank firmware. Model-specific VICE filenames can share one CBM-II directory. */
public final class Cbm2Roms {
   private final Cbm2Model model;
   private final byte[] basic, kernal, chargen;

   public Cbm2Roms(Cbm2Model model, byte[] basic, byte[] kernal, byte[] chargen) {
      this.model = Objects.requireNonNull(model);
      this.basic = checked(basic, 16384, "BASIC");
      this.kernal = checked(kernal, 8192, "KERNAL");
      this.chargen = checked(chargen, 4096, "Character");
   }

   private static byte[] checked(byte[] data, int length, String name) {
      if(data == null || data.length != length)
         throw new IllegalArgumentException(name + " ROM must be exactly " + length + " bytes");
      return data.clone();
   }

   public Cbm2Model model() { return model; }
   public int character(int address) { return chargen[address & 4095] & 255; }

   public int read(int address) {
      if(address >= 0xe000 && address <= 0xffff) return kernal[address - 0xe000] & 255;
      if(address >= 0x8000 && address < 0xc000) return basic[address - 0x8000] & 255;
      if(model.vic() && address >= 0xc000 && address < 0xd000) return character(address);
      return 255;
   }

   private static byte[] load(Path directory, String name, String number) throws IOException {
      String vice = name + "-" + number + ".bin";
      for(String file : List.of(vice, name + ".rom", name + ".bin", name)) {
         Path path = directory.resolve(file);
         if(Files.isRegularFile(path)) return Files.readAllBytes(path);
      }
      throw new IOException("Missing " + name + " ROM in " + directory + " (expected " + name + ".rom or " + vice + ")");
   }

   public static Cbm2Roms load(Cbm2Model model, Path directory) throws IOException {
      String basic = model.vic() ? "901235+6-02" : model.ramKiB() == 128 ? "901242+3-04a" : "901240+1-03";
      String kernal = model.vic() ? "901234-02" : "901244-04a";
      String chargen = model.vic() ? "901225-01" : model.highProfile() ? "901232-02" : "901237-01";
      return new Cbm2Roms(model, load(directory, "basic", basic), load(directory, "kernal", kernal),
            load(directory, "chargen", chargen));
   }

   public static Cbm2Roms discover(Cbm2Model model) throws IOException {
      String configured = System.getProperty("kickc.cbm2.roms", System.getenv("CBM2_ROM_DIR"));
      if(configured != null && !configured.isBlank()) return load(model, Path.of(configured));
      List<Path> candidates = new ArrayList<>();
      candidates.add(Path.of("runtime", "cbm2", "roms"));
      candidates.add(Path.of("..", "..", "runtime", "cbm2", "roms"));
      candidates.add(Path.of("roms"));
      String path = System.getenv("PATH");
      if(path != null) {
         for(String entry : path.split(File.pathSeparator)) {
            if(entry.isBlank()) continue;
            Path bin = Path.of(entry.replace("\"", ""));
            if(Files.isRegularFile(bin.resolve("xcbm2.exe")) || Files.isRegularFile(bin.resolve("xcbm2"))) {
               candidates.add(bin.resolve("CBM-II"));
               candidates.add(bin.resolve("../CBM-II"));
               candidates.add(bin.resolve("../share/vice/CBM-II"));
            }
         }
      }
      for(Path directory : candidates)
         if(Files.isDirectory(directory)) return load(model, directory);
      throw new IOException("CBM-II requires BASIC, KERNAL and chargen ROMs. Specify --rom-dir DIR or set CBM2_ROM_DIR.");
   }
}
