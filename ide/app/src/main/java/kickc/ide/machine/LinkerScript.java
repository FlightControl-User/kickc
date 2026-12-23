package kickc.ide.machine;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/** Only the editable directives are indexed. Keep all other Kick Assembler source verbatim. */
public final class LinkerScript {
   private static final Pattern DIRECTIVE = Pattern.compile("(?m)^\\h*(\\.(?:file\\b|segmentdef\\h+([\\w.]+)))");
   private static final Pattern LITERALS = Pattern.compile(
         "//[^\\r\\n]*|/\\*(?s:.*?)(?:\\*/|\\z)|\"(?:\\\\.|[^\"\\\\\\r\\n])*+\"?|'(?:\\\\.|[^'\\\\\\r\\n])*+'?");
   private final String text;
   private final String code;
   private final List<Directive> segments = new ArrayList<>();
   private final List<Directive> outputs = new ArrayList<>();

   /** Inspect the generated .file for this program only. An unspecified format is left alone. */
   public static String nonPrgType(String upstart, Path program) {
      // KickC's object metadata can prepend a CPU directive without a line break.
      var script = new LinkerScript(upstart.replaceFirst("^\\.cpu\\h+\\w+", ""));
      for(var file : script.outputs) {
         String type = file.get("type");
         if(type.isBlank() || "prg".equalsIgnoreCase(type)) continue;
         try {
            if(program.resolveSibling(file.get("name")).normalize().equals(program.normalize())) return type;
         } catch(InvalidPathException ignored) {
            // A computed name cannot reliably be associated with the expected program.
         }
      }
      return "";
   }

   LinkerScript(String text) {
      this.text = text;
      this.code = mask(text);
      var matcher = DIRECTIVE.matcher(code);
      while(matcher.find()) {
         String name = matcher.group(2);
         int open = skipSpace(matcher.end());
         boolean attributes = open < code.length() && code.charAt(open) == '[';
         if(!attributes && name == null) continue;
         var directive = new Directive(name == null ? "" : name, matcher.start(1), matcher.end());
         if(attributes && !directive.attributes(open)) continue;
         (name == null ? outputs : segments).add(directive);
      }
   }

   /** Hide delimiters inside strings and comments, retaining all original offsets. */
   private static String mask(String source) {
      var masked = source.toCharArray();
      if(source.startsWith("\uFEFF")) masked[0] = ' ';
      var matcher = LITERALS.matcher(source);
      while(matcher.find()) {
         char fill = source.charAt(matcher.start()) == '/' ? ' ' : 'x';
         Arrays.fill(masked, matcher.start(), matcher.end(), fill);
      }
      return new String(masked);
   }

   private int skipSpace(int i) {
      while(i < code.length() && Character.isWhitespace(code.charAt(i))) i++;
      return i;
   }

   String text() { return text; }
   int entryOffset() { return code.indexOf("%E"); }
   List<Directive> segments() { return List.copyOf(segments); }
   List<Directive> outputs() { return List.copyOf(outputs); }

   private record Field(String key, int start, int value, int end, int before, int after) {}

   final class Directive {
      private final String name;
      private final int start, headerEnd;
      private int end;
      private final List<Field> fields = new ArrayList<>();

      private Directive(String name, int start, int headerEnd) {
         this.name = name;
         this.start = start;
         this.headerEnd = this.end = headerEnd;
      }

      String name() { return name; }
      boolean has(String key) { return field(key) != null; }

      private boolean attributes(int open) {
         int previous = open, depth = 0;
         for(int i = open + 1; i < code.length(); i++) {
            char c = code.charAt(i);
            if(depth == 0 && (c == ',' || c == ']')) {
               int first = skipSpace(previous + 1);
               if(first < i) {
                  int last = i;
                  while(last > first && Character.isWhitespace(code.charAt(last - 1))) last--;
                  int keyEnd = first;
                  while(keyEnd < last && Character.isJavaIdentifierPart(code.charAt(keyEnd))) keyEnd++;
                  int equals = skipSpace(keyEnd);
                  int value = equals < last && code.charAt(equals) == '=' ? Math.min(last, skipSpace(equals + 1)) : last;
                  fields.add(new Field(code.substring(first, keyEnd), first, value, last, previous, i));
               }
               if(c == ']') {
                  end = i + 1;
                  return true;
               }
               previous = i;
            } else if(c == '(' || c == '[' || c == '{') depth++;
            else if(c == ')' || c == ']' || c == '}') depth--;
         }
         return false;
      }

      private Field field(String key) {
         for(Field field : fields) if(field.key.equals(key)) return field;
         return null;
      }

      String get(String key) {
         Field field = field(key);
         if(field == null) return "";
         String raw = text.substring(field.value, field.end);
         if(raw.length() >= 2 && raw.startsWith("\"") && raw.endsWith("\""))
            return raw.substring(1, raw.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
         return raw;
      }
   }

   String set(Directive d, String key, String value) {
      Field field = d.field(key);
      if(value.isBlank()) {
         if(field == null) return text;
         if(d.fields.size() == 1 && !d.name.isEmpty()) return replace(d.headerEnd, d.end, "");
         if(field.after < d.end - 1) {
            int after = field.after + 1;
            while(after < d.end && (text.charAt(after) == ' ' || text.charAt(after) == '\t')) after++;
            return replace(field.start, after, "");
         }
         return replace(d.fields.size() > 1 ? field.before : field.start, field.end, "");
      }

      String encoded = switch(key) {
         case "name", "type", "segments", "startAfter" -> quote(value);
         default -> value.strip();
      };
      String opposite = switch(key) {
         case "start" -> "startAfter";
         case "startAfter" -> "start";
         default -> null;
      };
      if(opposite != null && d.field(opposite) != null) {
         Field old = d.field(opposite);
         if(field == null) {
            return new StringBuilder(replace(old.value, old.end, encoded))
                  .replace(old.start, old.start + opposite.length(), key).toString();
         }
         // Also repair hand-written declarations which already specify both locations.
         var without = new LinkerScript(set(d, opposite, ""));
         return without.set(without.segments.get(segments.indexOf(d)), key, value);
      }
      if(field != null) {
         if(value.equals(d.get(key))) return text;
         return replace(field.value, field.end, encoded);
      }
      String pair = key + "=" + encoded;
      if(d.end == d.headerEnd) return replace(d.end, d.end, " [" + pair + "]");
      if(d.fields.isEmpty()) return replace(d.end - 1, d.end - 1, pair);
      int pos = d.fields.getLast().end;
      return replace(pos, pos, ", " + pair);
   }

   private static String quote(String value) {
      return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
   }

   String addSegment(String name) {
      if(!name.matches("[A-Za-z_][A-Za-z_0-9]*")) throw new IllegalArgumentException("Enter a valid segment name.");
      if(segments.stream().anyMatch(d -> d.name.equals(name))) throw new IllegalArgumentException("Segment already exists: " + name);
      return insert(segments.isEmpty() ? outputs : segments, ".segmentdef " + name);
   }

   String addOutput(String filename) {
      if(filename.isBlank()) throw new IllegalArgumentException("Enter an output filename.");
      return insert(outputs, ".file [name=" + quote(filename) + ", type=\"bin\"]");
   }

   private String insert(List<Directive> group, String line) {
      String newline = text.contains("\r\n") ? "\r\n" : "\n";
      if(group.isEmpty()) {
         int start = text.startsWith("\uFEFF") ? 1 : 0;
         return replace(start, start, line + newline);
      }
      // A trailing block comment may span several physical lines.
      int after = code.indexOf('\n', group.getLast().end);
      if(after < 0) return text + newline + line;
      return replace(after + 1, after + 1, line + newline);
   }

   String remove(Directive d) {
      int start = text.lastIndexOf('\n', d.start) + 1;
      if(start == 0 && text.startsWith("\uFEFF")) start++;
      int end = text.indexOf('\n', d.end);
      end = end < 0 ? text.length() : end + 1;
      if(text.substring(start, d.start).isBlank() && text.substring(d.end, end).isBlank())
         return replace(start, end, "");
      return replace(d.start, d.end, "");
   }

   /** Retain comments even when deleting a field or declaration spanning several lines. */
   private String replace(int start, int end, String replacement) {
      var result = new StringBuilder(text.substring(0, start)).append(replacement);
      var matcher = LITERALS.matcher(text).region(start, end);
      while(matcher.find()) {
         if(text.charAt(matcher.start()) != '/') continue;
         result.append(matcher.group());
         if(matcher.group().startsWith("//")) result.append(text.contains("\r\n") ? "\r\n" : "\n");
      }
      return result.append(text, end, text.length()).toString();
   }
}
