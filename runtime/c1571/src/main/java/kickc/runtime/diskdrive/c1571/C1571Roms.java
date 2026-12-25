package kickc.runtime.diskdrive.c1571;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/** Original 1571 DOS ROM, mapped at $8000-$FFFF. */
public final class C1571Roms {
   private static final List<String> DOS = List.of("dos1571.rom", "dos1571.bin", "dos1571",
         "dos1571-310654-05.bin", "310654-05.bin", "dos1571-310654-03.bin", "310654-03.bin");

   private C1571Roms() {}

   static boolean is31065405(byte[] rom) {
      try {
         byte[] digest = MessageDigest.getInstance("SHA-256").digest(rom);
         return HexFormat.of().withUpperCase().formatHex(digest).equals(
               "1FD73459B54A72A737609A879C283645ACC37835DE2C121633153DB9FAC81D45");
      } catch(NoSuchAlgorithmException ex) {
         throw new IllegalStateException(ex);
      }
   }

   public static byte[] load(Path directory) throws IOException {
      for(String name : DOS) {
         Path file = directory.resolve(name);
         if(!Files.isRegularFile(file)) continue;
         try(var input = Files.newInputStream(file)) {
            byte[] rom = input.readNBytes(32769);
            if(rom.length != 32768) throw new IOException(file + " must be exactly 32768 bytes");
            return rom;
         }
      }
      throw new IOException("Missing 1571 DOS ROM in " + directory + " (expected dos1571.rom or dos1571-310654-05.bin)");
   }

   public static Path findDirectory() {
      String configured = System.getProperty("kickc.c1571.roms", System.getenv("C1571_ROM_DIR"));
      if(configured != null && !configured.isBlank()) return Path.of(configured);
      for(Path directory : List.of(Path.of("runtime", "c1571", "roms"), Path.of("roms"), Path.of("..", "c1571", "roms"))) {
         for(String name : DOS) if(Files.isRegularFile(directory.resolve(name))) return directory;
      }
      return null;
   }
}
