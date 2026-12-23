package dk.camelot64.kickc.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Read/write runtime metadata (.runtime.meta) emitted by KickC. */
public final class RuntimeMetaFile {

   private RuntimeMetaFile() {
   }

   public record Entry(String name,
                       RuntimeWatchFile.WatchType watchType,
                       String kind,
                       String cTypeDecl) {
   }

   /** Write metadata file in a simple tab-separated format. */
   public static void write(Path file, List<Entry> entries) throws IOException {
      StringBuilder sb = new StringBuilder();
      sb.append("# kickc runtime.meta v1\n");
      sb.append("# name\twatchType\tkind\tcDecl\n");
      for(Entry e : entries) {
         sb.append(e.name())
               .append('\t')
               .append(e.watchType().keyword())
               .append('\t')
               .append(e.kind() == null ? "" : e.kind())
               .append('\t')
               .append(e.cTypeDecl() == null ? "" : e.cTypeDecl())
               .append('\n');
      }
      Files.writeString(file, sb.toString());
   }

   /** Parse metadata file. Returns empty list if file does not exist. */
   public static List<Entry> read(Path file) throws IOException {
      List<Entry> entries = new ArrayList<>();
      if(file == null || !Files.exists(file)) return entries;
      for(String raw : Files.readAllLines(file)) {
         String line = raw.trim();
         if(line.isEmpty() || line.startsWith("#")) continue;
         String[] cols = raw.split("\t", 4);
         if(cols.length < 2) continue;
         String name = cols[0].trim();
         if(name.isEmpty()) continue;
         RuntimeWatchFile.WatchType watchType = RuntimeWatchFile.parseType(cols[1].trim());
         String kind = cols.length >= 3 ? cols[2].trim() : "";
         String cdecl = cols.length >= 4 ? cols[3].trim() : "";
         entries.add(new Entry(name, watchType, kind, cdecl));
      }
      return entries;
   }
}

