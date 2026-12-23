package dk.camelot64.kickc.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** A complete C64 ROM set. No firmware is patched or copied over physical RAM. */
public final class C64Roms {
   private final byte[] basic;
   private final byte[] kernal;
   private final byte[] chargen;

   public C64Roms(byte[] basic, byte[] kernal, byte[] chargen) {
      this.basic = checked(basic, 8192, "BASIC");
      this.kernal = checked(kernal, 8192, "KERNAL");
      this.chargen = checked(chargen, 4096, "Character ROM");
   }

   private static byte[] checked(byte[] data, int length, String name) {
      if(data == null || data.length != length)
         throw new IllegalArgumentException(name + " must be exactly " + length + " bytes");
      return data.clone();
   }

   int basic(int address) {
      return basic[address & 0x1fff] & 255;
   }

   int kernal(int address) {
      return kernal[address & 0x1fff] & 255;
   }

   int chargen(int address) {
      return chargen[address & 0xfff] & 255;
   }

   /** Accept a single directory containing the three raw dumps, including VICE names. */
   public static C64Roms load(Path directory) throws IOException {
      return new C64Roms(
            load(directory, "basic", "901226-01"),
            load(directory, "kernal", "901227-03"),
            load(directory, "chargen", "901225-01"));
   }

   private static byte[] load(Path directory, String name, String part) throws IOException {
      for(String file : List.of(name + ".rom", name + ".bin", name, name + "-" + part + ".bin", part + ".bin")) {
         Path path = directory.resolve(file);
         if(Files.isRegularFile(path)) return Files.readAllBytes(path);
      }
      throw new IOException("Missing " + name + " ROM in " + directory + " (expected " + name + ".rom or " + name + "-" + part + ".bin)");
   }

   /** An explicit path takes precedence. Otherwise look beside the project or VICE. */
   public static C64Roms discover() throws IOException {
      String configured = System.getProperty("kickc.c64.roms", System.getenv("C64_ROM_DIR"));
      if(configured != null && !configured.isBlank()) return load(Path.of(configured));
      List<Path> candidates = new ArrayList<>();
      candidates.add(Path.of("rt", "c64", "roms"));
      candidates.add(Path.of("roms"));
      String path = System.getenv("PATH");
      if(path != null) {
         for(String entry : path.split(java.io.File.pathSeparator)) {
            if(entry.isBlank()) continue;
            Path bin = Path.of(entry.replace("\"", ""));
            if(Files.isRegularFile(bin.resolve("x64sc.exe")) || Files.isRegularFile(bin.resolve("x64sc"))) {
               candidates.add(bin.resolve("C64"));
               candidates.add(bin.resolve("../C64"));
               candidates.add(bin.resolve("../share/vice/C64"));
            }
         }
      }
      for(Path directory : candidates)
         if(Files.isDirectory(directory)) return load(directory);
      throw new IOException("C64 requires BASIC, KERNAL and chargen ROMs. Specify --rom-dir DIR or set C64_ROM_DIR.");
   }
}
