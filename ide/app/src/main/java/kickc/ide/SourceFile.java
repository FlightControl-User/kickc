package kickc.ide;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Keep the original text so a build cannot silently overwrite an external edit. */
record SourceFile(Path path, String original) {
   static SourceFile read(Path file) throws IOException {
      if(Files.size(file) > 4 * 1024 * 1024) throw new IOException("File exceeds the 4 MiB editor limit.");
      String text = Files.readString(file);
      if(text.indexOf('\0') >= 0) throw new IOException("Cannot edit binary file " + file.getFileName());
      return new SourceFile(file, text);
   }

   String text() { return original.replace("\r\n", "\n"); }

   SourceFile save(String text) throws IOException {
      if(!original.equals(Files.readString(path)))
         throw new IOException(path + " changed on disk. Save your changes elsewhere before reopening it.");
      String next = original.contains("\r\n") ? text.replace("\n", "\r\n") : text;
      Files.writeString(path, next);
      return new SourceFile(path, next);
   }
}
