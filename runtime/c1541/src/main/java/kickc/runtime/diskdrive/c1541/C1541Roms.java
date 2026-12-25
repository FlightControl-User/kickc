package kickc.runtime.diskdrive.c1541;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Local DOS firmware for the original 1541. */
public final class C1541Roms {
   private static final List<String> DOS = List.of("dos1541.rom", "dos1541.bin", "dos1541", "dos1541-325302-01+901229-05.bin");
   private static final List<String> LOW = List.of("325302-01.bin", "1541-c000.325302-01.bin");
   private static final List<String> HIGH = List.of("901229-05.bin", "1541-e000.901229-05.bin");

   private C1541Roms() {}

   /** Read a single raw image or join the two original ROMs in $C000, $E000 order. */
   public static byte[] load(Path directory) throws IOException {
      Path dos = find(directory, DOS);
      if(dos != null) return read(dos, 16384);
      Path low = find(directory, LOW);
      Path high = find(directory, HIGH);
      if(low == null || high == null)
         throw new IOException("Missing 1541 DOS ROM in " + directory + " (expected dos1541.rom or both 325302-01.bin and 901229-05.bin)");
      byte[] rom = new byte[16384];
      System.arraycopy(read(low, 8192), 0, rom, 0, 8192);
      System.arraycopy(read(high, 8192), 0, rom, 8192, 8192);
      return rom;
   }

   private static byte[] read(Path file, int size) throws IOException {
      byte[] bytes = Files.readAllBytes(file);
      if(bytes.length != size) throw new IOException(file + " must be exactly " + size + " bytes");
      return bytes;
   }

   private static Path find(Path directory, List<String> names) {
      for(String name : names) {
         Path file = directory.resolve(name);
         if(Files.isRegularFile(file)) return file;
      }
      return null;
   }

   /** Return the configured directory, a local or VICE installation, or null if none was found. */
   public static Path findDirectory() {
      String configured = System.getProperty("kickc.c1541.roms", System.getenv("C1541_ROM_DIR"));
      if(configured != null && !configured.isBlank()) return Path.of(configured);
      List<Path> candidates = new ArrayList<>();
      candidates.add(Path.of("runtime", "c1541", "roms"));
      candidates.add(Path.of("roms"));
      // Maven runs each computer's tests from its own runtime module.
      candidates.add(Path.of("..", "c1541", "roms"));
      String path = System.getenv("PATH");
      if(path != null) {
         for(String entry : path.split(File.pathSeparator)) {
            if(entry.isBlank()) continue;
            Path bin = Path.of(entry.replace("\"", ""));
            if(find(bin, List.of("x64sc", "x64sc.exe", "x128", "x128.exe")) == null) continue;
            candidates.add(bin.resolve("DRIVES"));
            candidates.add(bin.resolve("../DRIVES"));
            candidates.add(bin.resolve("../share/vice/DRIVES"));
         }
      }
      for(Path directory : candidates)
         if(find(directory, DOS) != null || (find(directory, LOW) != null && find(directory, HIGH) != null))
            return directory;
      return null;
   }
}
