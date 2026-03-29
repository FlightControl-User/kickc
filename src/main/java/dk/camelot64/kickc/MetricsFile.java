package dk.camelot64.kickc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal key=value metrics file reader/writer.
 */
public class MetricsFile {

   public static void write(Path file, Map<String, String> values) throws IOException {
      if(file == null) {
         return;
      }
      Path parent = file.getParent();
      if(parent != null && !Files.exists(parent)) {
         Files.createDirectories(parent);
      }
      StringBuilder out = new StringBuilder();
      for(Map.Entry<String, String> entry : values.entrySet()) {
         out.append(entry.getKey()).append("=").append(entry.getValue() == null ? "" : entry.getValue()).append('\n');
      }
      Files.writeString(
            file,
            out.toString(),
            StandardCharsets.UTF_8,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE);
   }

   public static LinkedHashMap<String, String> read(Path file) throws IOException {
      LinkedHashMap<String, String> out = new LinkedHashMap<>();
      if(file == null || !Files.exists(file)) {
         return out;
      }
      List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
      for(String line : lines) {
         if(line == null || line.isBlank()) continue;
         int idx = line.indexOf('=');
         if(idx <= 0) continue;
         String key = line.substring(0, idx).trim();
         String value = line.substring(idx + 1).trim();
         out.put(key, value);
      }
      return out;
   }
}

