package kickc.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Local raw ROM images and VICE data directories shared by the Commodore boards. */
public final class CbmRoms {
   private CbmRoms() {}

   public static byte[] checked(byte[] data, int length, String name) {
      if(data == null || data.length != length)
         throw new IllegalArgumentException(name + " must be exactly " + length + " bytes");
      return data.clone();
   }

   public static byte[] load(Path directory, String name, String part) throws IOException {
      for(String file : List.of(name + ".rom", name + ".bin", name, name + "-" + part + ".bin",
            name + "." + part + ".bin", part + ".bin")) {
         Path path = directory.resolve(file);
         if(Files.isRegularFile(path)) return Files.readAllBytes(path);
      }
      throw new IOException("Missing " + name + " ROM in " + directory + " (expected " + name + ".rom or " + name + "-" + part + ".bin)");
   }

   public static Path directory(String machine, String emulator) throws IOException {
      String model = machine.toLowerCase(Locale.ROOT);
      String configured = System.getProperty("kickc." + model + ".roms", System.getenv(machine + "_ROM_DIR"));
      if(configured != null && !configured.isBlank()) return Path.of(configured);
      List<Path> candidates = new ArrayList<>();
      candidates.add(Path.of("runtime", model, "roms"));
      candidates.add(Path.of("roms"));
      String path = System.getenv("PATH");
      if(path != null) {
         for(String entry : path.split(java.io.File.pathSeparator)) {
            if(entry.isBlank()) continue;
            Path bin = Path.of(entry.replace("\"", ""));
            if(Files.isRegularFile(bin.resolve(emulator + ".exe")) || Files.isRegularFile(bin.resolve(emulator))) {
               candidates.add(bin.resolve(machine));
               candidates.add(bin.resolve("../" + machine));
               candidates.add(bin.resolve("../share/vice/" + machine));
            }
         }
      }
      for(Path directory : candidates)
         if(Files.isDirectory(directory)) return directory;
      throw new IOException("Missing " + machine + " ROMs. Specify --rom-dir DIR or set " + machine + "_ROM_DIR.");
   }
}
