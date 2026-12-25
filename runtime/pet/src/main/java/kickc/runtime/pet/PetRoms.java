package kickc.runtime.pet;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Immutable 6502 ROM set. Character data is only visible on the video bus. */
public final class PetRoms {
   private final PetModel model;
   private final byte[] basic, editor, kernal, chargen;

   public PetRoms(PetModel model, byte[] basic, byte[] editor, byte[] kernal, byte[] chargen) {
      this.model = Objects.requireNonNull(model);
      this.basic = checked(basic, 0xe000 - model.basicStart(), "BASIC");
      this.editor = checked(editor, 2048, "Editor");
      this.kernal = checked(kernal, 4096, "KERNAL");
      // A 6502-only SuperPET can also use just the first 2 KiB.
      boolean expanded = model == PetModel.SUPERPET && chargen != null && chargen.length == 4096;
      this.chargen = checked(chargen, expanded ? 4096 : 2048, "Character");
   }

   private static byte[] checked(byte[] bytes, int size, String name) {
      if(bytes == null || bytes.length != size)
         throw new IllegalArgumentException(name + " ROM must be exactly " + size + " bytes");
      return bytes.clone();
   }

   public PetModel model() { return model; }

   /** Return $FF when none of the ROM sockets is selected. */
   public int read(int address) {
      if(address >= 0xf000 && address <= 0xffff) return kernal[address - 0xf000] & 255;
      if(address >= 0xe000 && address < 0xe800) return editor[address - 0xe000] & 255;
      if(address >= model.basicStart() && address < 0xe000) return basic[address - model.basicStart()] & 255;
      return 255;
   }

   public int character(int address) {
      return chargen[address & (chargen.length - 1)] & 255;
   }

   boolean hasWaterlooCharacters() {
      return chargen.length == 4096;
   }

   /** Accept a shared VICE PET directory or a single set named basic.rom, editor.rom, kernal.rom and chargen.rom. */
   public static PetRoms load(PetModel model, Path directory) throws IOException {
      String basic = switch(model.basicVersion()) {
         case 1 -> "basic-1.901439-09-05-02-06.bin";
         case 2 -> "basic-2.901465-01-02.bin";
         default -> "basic-4.901465-23-20-21.bin";
      };
      String editor = switch(model) {
         case PET2001 -> "edit-1-n.901439-03.bin";
         case PET3008, PET3016, PET3032 -> "edit-2-n.901447-24.bin";
         case PET3032B -> "edit-2-b.901474-01.bin";
         case PET4016, PET4032 -> "edit-4-40-n-50Hz.901498-01.bin";
         case PET4032B -> "edit-4-40-b-50Hz.ts.bin";
         case PET8032, PET8096, PET8296, SUPERPET -> "edit-4-80-b-50Hz.901474-04.bin";
      };
      String kernal = switch(model.basicVersion()) {
         case 1 -> "kernal-1.901439-04-07.bin";
         case 2 -> "kernal-2.901465-03.bin";
         default -> "kernal-4.901465-22.bin";
      };
      String characters = switch(model) {
         case PET2001 -> "characters-1.901447-08.bin";
         case SUPERPET -> "characters.901640-01.bin";
         default -> "characters-2.901447-10.bin";
      };
      return new PetRoms(model, load(directory, "basic", basic), load(directory, "editor", editor),
            load(directory, "kernal", kernal), load(directory, "chargen", characters));
   }

   static byte[] load(Path directory, String name, String vice) throws IOException {
      for(String file : List.of(vice, name + ".rom", name + ".bin", name)) {
         Path path = directory.resolve(file);
         if(Files.isRegularFile(path)) return Files.readAllBytes(path);
      }
      throw new IOException("Missing " + name + " ROM in " + directory + " (expected " + name + ".rom or " + vice + ")");
   }

   public static PetRoms discover(PetModel model) throws IOException {
      return load(model, discoverDirectory());
   }

   static Path discoverDirectory() throws IOException {
      String configured = System.getProperty("kickc.pet.roms", System.getenv("PET_ROM_DIR"));
      if(configured != null && !configured.isBlank()) return Path.of(configured);
      List<Path> candidates = new ArrayList<>();
      candidates.add(Path.of("runtime", "pet", "roms"));
      candidates.add(Path.of("roms"));
      // Maven runs the debugger and IDE tests from their respective module directories.
      candidates.add(Path.of("..", "..", "runtime", "pet", "roms"));
      String path = System.getenv("PATH");
      if(path != null) {
         for(String entry : path.split(File.pathSeparator)) {
            if(entry.isBlank()) continue;
            Path bin = Path.of(entry.replace("\"", ""));
            if(Files.isRegularFile(bin.resolve("xpet.exe")) || Files.isRegularFile(bin.resolve("xpet"))) {
               candidates.add(bin.resolve("PET"));
               candidates.add(bin.resolve("../PET"));
               candidates.add(bin.resolve("../share/vice/PET"));
            }
         }
      }
      for(Path directory : candidates)
         if(Files.isDirectory(directory)) return directory;
      throw new IOException("PET requires BASIC, editor, KERNAL and chargen ROMs. Specify --rom-dir DIR or set PET_ROM_DIR.");
   }
}
