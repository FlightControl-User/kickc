package dk.camelot64.kickciq;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Joins KickAssembler's inclusive PC ranges to KickC's source comments in the linked assembly. */
public final class DebugMap {
   /** File paths are absolute and line numbers start at one, as in the debug dump. */
   public record Location(Path file, int line) {}

   private static final Pattern SOURCE = Pattern.compile("//\\s*(.+\\.[ch]):(\\d+)\\s*", Pattern.CASE_INSENSITIVE);
   private static final Pattern MAIN = Pattern.compile("main:\\s*\\{.*");
   private static final DebugMap EMPTY = new DebugMap();
   private final Location[] assembly = new Location[65536];
   private final Location[] source = new Location[65536];
   private boolean hasSource;
   private final BitSet data = new BitSet();
   private final Map<Location, List<Integer>> starts = new HashMap<>();
   private final Map<Location, Integer> labels = new HashMap<>();
   private final Map<Path, List<String>> documents = new HashMap<>();
   private final Set<Path> sources = new LinkedHashSet<>();
   private final Map<Path, Location[]> assemblies = new LinkedHashMap<>();
   private final Set<String> warnings = new LinkedHashSet<>();

   private DebugMap() {}

   public static DebugMap empty() { return EMPTY; }
   /** True only when at least one instruction maps to an available C source line. */
   public boolean hasSource() { return hasSource; }
   public Location source(int pc) { return pc >= 0 && pc < source.length ? source[pc] : null; }
   public Location assembly(int pc) { return pc >= 0 && pc < assembly.length ? assembly[pc] : null; }
   public boolean isData(int pc) { return pc >= 0 && data.get(pc); }
   public List<Path> sources() { return List.copyOf(sources); }
   public List<Path> assemblies() { return List.copyOf(assemblies.keySet()); }
   public List<String> lines(Path file) { return documents.getOrDefault(file, List.of()); }
   public List<String> warnings() { return List.copyOf(warnings); }

   /** One breakpoint per disjoint range, even if a statement produced several instructions. */
   public List<Integer> addresses(Location location) { return starts.getOrDefault(location, List.of()); }

   /** Match a declaration by assembly line so equally named locals in different scopes stay distinct. */
   public int labelAddress(Location location) { return labels.getOrDefault(location, -1); }

   /** Possible first C stops in main, excluding source-mapped global initializers in __start. */
   BitSet mainStatements(int main) {
      BitSet stops = new BitSet();
      if(!hasSource) return stops;
      if(source(main) != null) {
         stops.set(main);
         return stops;
      }

      // KickC can emit an unmapped prologue. Follow execution to whichever
      // instruction in main's assembly scope has a source location first.
      for(Path file : assemblies.keySet()) {
         boolean inMain = false;
         int line = 0;
         for(String raw : lines(file)) {
            line++;
            String text = raw.strip();
            if(!inMain) {
               inMain = MAIN.matcher(text).matches();
               continue;
            }
            if(text.equals("}")) break;
            for(int pc : addresses(new Location(file, line)))
               if(source(pc) != null) stops.set(pc);
         }
      }
      return stops;
   }

   public static DebugMap load(Path prg) throws IOException {
      String name = prg.getFileName().toString();
      String stem = name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name;
      Path dir = prg.toAbsolutePath().normalize().getParent();
      Path asm = dir.resolve(stem + ".asm");
      Path dbg = dir.resolve(stem + ".dbg");
      if(!Files.isRegularFile(asm) && !Files.isRegularFile(dbg)) return empty();
      DebugMap map = new DebugMap();
      if(Files.isRegularFile(asm)) map.readAssembly(asm);
      if(Files.isRegularFile(dbg)) {
         map.readDump(dbg, asm);
         map.index(map.assembly);
         map.hasSource = map.index(map.source);
         map.starts.replaceAll((key, pcs) -> List.copyOf(pcs));
         if(map.starts.isEmpty()) map.warnings.add("No usable addresses in " + dbg.getFileName());
         else if(!map.hasSource) map.warnings.add("No C source mapping. Rebuild with -g.");
      } else {
         map.warnings.add("Missing " + dbg.getFileName() + ". Source breakpoints are unavailable.");
      }
      return map;
   }

   private boolean index(Location[] locations) {
      boolean found = false;
      for(int pc = 0; pc < locations.length; pc++) {
         Location loc = locations[pc];
         if(loc != null && (pc == 0 || !loc.equals(locations[pc - 1]))) {
            starts.computeIfAbsent(loc, key -> new ArrayList<>()).add(pc);
            found = true;
         }
      }
      return found;
   }

   // The dump contains CSV rows under XML-like headings. Paths can contain commas or unescaped '&'.
   private void readDump(Path dbg, Path localAssembly) throws IOException {
      Map<Integer, Path> files = new HashMap<>();
      boolean inSources = false;
      boolean inLabels = false;
      boolean dataBlock = false;
      for(String raw : readLines(dbg)) {
         String line = raw.strip();
         if(line.startsWith("<Block") || line.startsWith("<Segment"))
            dataBlock = line.contains("name=\"Data\"") || line.contains("name=\"Result\"") || line.contains("name=\"Basic\"");
         if(line.startsWith("<Sources")) inSources = true;
         if(line.startsWith("</Sources")) inSources = false;
         if(line.startsWith("<Labels")) inLabels = true;
         if(line.startsWith("</Labels")) inLabels = false;
         if(line.isEmpty() || line.startsWith("<")) continue;
         try {
            if(inSources) {
               String[] fields = line.split(",", 2);
               if(fields.length < 2) throw new IllegalArgumentException();
               int id = Integer.parseInt(fields[0].strip());
               String name = fields[1].strip();
               if(name.contains(".jar:/")) continue;
               Path file = resolve(dbg.getParent(), name);
               // Keep a relocated PRG paired with its own assembler output.
               if(file.getFileName().equals(localAssembly.getFileName()) && assemblies.containsKey(localAssembly))
                  file = localAssembly;
               if(!assemblies.containsKey(file)) readAssembly(file);
               if(assemblies.containsKey(file)) files.put(id, file);
            } else if(inLabels) {
               // Label rows have SEGMENT,ADDRESS,NAME,FILE_IDX,LINE1,... despite the dump header.
               String[] fields = line.split(",", 6);
               Location location = location(files, fields, 3);
               if(location != null) labels.put(location, parseAddress(fields[1]));
            } else if(line.startsWith("$")) {
               // START,END,FILE_IDX,LINE1,COL1,LINE2,COL2. Code can appear in several segments.
               String[] fields = line.split(",", 5);
               Location location = location(files, fields, 2);
               if(location == null) continue;
               int first = parseAddress(fields[0]);
               int last = parseAddress(fields[1]);
               if(last < first) throw new IllegalArgumentException();
               Arrays.fill(assembly, first, last + 1, location);
               Arrays.fill(source, first, last + 1, dataBlock ? null : assemblies.get(location.file())[location.line() - 1]);
               data.set(first, last + 1, dataBlock);
            }
         } catch(IllegalArgumentException ex) {
            warnings.add("Ignored invalid mappings in " + dbg.getFileName());
         }
      }
   }

   private Location location(Map<Integer, Path> files, String[] fields, int index) {
      if(fields.length < index + 2) throw new IllegalArgumentException();
      Path file = files.get(Integer.parseInt(fields[index].strip()));
      if(file == null) return null;
      int number = Integer.parseInt(fields[index + 1].strip());
      if(number < 1 || number > lines(file).size()) throw new IllegalArgumentException();
      return new Location(file, number);
   }

   private static int parseAddress(String value) {
      String field = value.strip();
      if(!field.startsWith("$")) throw new IllegalArgumentException();
      int address = Integer.parseInt(field.substring(1), 16);
      if(address < 0 || address > 0xffff) throw new IllegalArgumentException();
      return address;
   }

   private void readAssembly(Path file) {
      if(!readDocument(file)) return;
      List<String> lines = lines(file);
      Location[] markers = new Location[lines.size()];
      Map<String, Path> paths = new HashMap<>();
      Location current = null;
      for(int i = 0; i < lines.size(); i++) {
         String text = lines.get(i).stripLeading();
         if(text.startsWith("// @kickc") || text.startsWith(".segment ") || text.equals("}")) current = null;
         Matcher match = SOURCE.matcher(text);
         if(match.matches()) {
            current = null;
            try {
               Path src = paths.computeIfAbsent(match.group(1), name -> resolve(file.getParent(), name));
               int number = Integer.parseInt(match.group(2));
               if(readDocument(src)) {
                  sources.add(src);
                  if(number > 0 && number <= lines(src).size()) current = new Location(src, number);
                  else warnings.add("Source lines out of range in " + src.getFileName());
               }
            } catch(IllegalArgumentException ex) {
               warnings.add("Ignored invalid source comments in " + file.getFileName());
            }
         }
         markers[i] = current;
      }
      assemblies.put(file, markers);
   }

   private boolean readDocument(Path path) {
      if(documents.containsKey(path)) return true;
      try {
         if(Files.isRegularFile(path)) {
            documents.put(path, List.copyOf(readLines(path)));
            return true;
         }
      } catch(IOException ex) {
         // Debugging by address is still possible when a source file cannot be opened.
      }
      warnings.add("Cannot read " + path);
      return false;
   }

   private static List<String> readLines(Path path) throws IOException {
      try {
         return Files.readAllLines(path);
      } catch(MalformedInputException ex) {
         // Older KickC versions write assembler files with the host's default encoding.
         return Files.readAllLines(path, Charset.defaultCharset());
      }
   }

   private static Path resolve(Path dir, String name) {
      Path path = name.startsWith("file:") ? Path.of(URI.create(name)) : Path.of(name.replace('\\', '/'));
      Path resolved = dir.resolve(path).normalize();
      if(resolved.getFileName() == null) throw new IllegalArgumentException();
      if(Files.isRegularFile(resolved)) return resolved;
      Path sibling = dir.resolve(resolved.getFileName());
      return Files.isRegularFile(sibling) ? sibling : resolved;
   }
}
