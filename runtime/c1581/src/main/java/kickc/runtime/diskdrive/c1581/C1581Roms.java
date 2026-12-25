package kickc.runtime.diskdrive.c1581;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Resolve local DOS 10 firmware without embedding it in the runtime. */
public final class C1581Roms {
   private static final List<String> NAMES = List.of("dos1581.rom", "dos1581-318045-02.bin", "318045-02.bin");

   private C1581Roms() {}

   public static Path findDirectory() {
      String configured = System.getProperty("kickc.c1581.roms", System.getenv("C1581_ROM_DIR"));
      if(configured != null && !configured.isBlank()) return Path.of(configured);
      for(Path dir : List.of(Path.of("runtime", "c1581", "roms"), Path.of("roms"), Path.of("..", "c1581", "roms")))
         for(String name : NAMES) if(Files.isRegularFile(dir.resolve(name))) return dir;
      return null;
   }

   public static byte[] load(Path directory) throws IOException {
      for(String name : NAMES) {
         Path path = directory.resolve(name);
         if(!Files.isRegularFile(path)) continue;
         if(Files.size(path) != 32768) throw new IOException("Expected a 32 KiB 1581 ROM in " + path);
         return Files.readAllBytes(path);
      }
      throw new IOException("Missing 1581 DOS ROM in " + directory);
   }
}
