package kickc.runtime.diskdrive.image;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

/** Shared file operations for immutable disk snapshots. */
final class DiskImageFile {
   private DiskImageFile() {}

   static void create(Path path, byte[] image) throws IOException {
      Files.write(path, image, StandardOpenOption.CREATE_NEW);
   }

   /** Finish writing a complete sibling file before replacing the old image. */
   static void save(Path path, byte[] image) throws IOException {
      Path temp = Files.createTempFile(path.toAbsolutePath().getParent(), ".kickc-", ".tmp");
      try {
         Files.write(temp, image);
         try {
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch(AtomicMoveNotSupportedException ex) {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(temp);
      }
   }

   static boolean matches(Path path, byte[] image) throws IOException {
      try(var input = Files.newInputStream(path)) {
         return Arrays.equals(image, input.readNBytes(image.length + 1));
      }
   }
}
