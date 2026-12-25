package kickc.runtime.diskdrive.image;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

/** Immutable media snapshot. Each format owns its on-disk representation. */
public interface DiskImage {
   /** Create a new image without replacing an existing file. */
   void create(Path path) throws IOException;

   /** Write a complete replacement in the image's original format. */
   void save(Path path) throws IOException;

   /** Compare the entire backing file, including padding and metadata. */
   boolean matches(Path path) throws IOException;

   /** Load the single-sided GCR formats shared by both GCR boards.
    * Recognize raw GCR by signature even without an extension. */
   static DiskImage load(Path path) throws IOException {
      if(path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".g64")) return G64Image.load(path);
      byte[] magic = "GCR-1541".getBytes(StandardCharsets.US_ASCII);
      boolean g64;
      try(var input = Files.newInputStream(path)) {
         g64 = Arrays.equals(input.readNBytes(magic.length), magic);
      }
      return g64 ? G64Image.load(path) : D64Image.load(path);
   }
}
