package dk.camelot64.kickc.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Parses KickAssembler VICE symbol files (.vs). */
public final class VsSymbolTable {

   private final Map<String, Integer> symbols;

   private VsSymbolTable(Map<String, Integer> symbols) {
      this.symbols = symbols;
   }

   /** Parse a .vs file. Returns an empty table when the file does not exist. */
   public static VsSymbolTable parse(Path vsFile) throws IOException {
      if(vsFile == null || !Files.exists(vsFile)) {
         return new VsSymbolTable(new LinkedHashMap<>());
      }
      return parseString(Files.readString(vsFile));
   }

   /** Parse a .vs file from its raw string content. */
   public static VsSymbolTable parseString(String content) {
      Map<String, Integer> map = new LinkedHashMap<>();
      if(content == null || content.isEmpty()) {
         return new VsSymbolTable(map);
      }
      String[] lines = content.split("\\R");
      for(String rawLine : lines) {
         String line = rawLine.trim();
         if(!line.startsWith("al ")) continue;

         String[] parts = line.split("\\s+");
         if(parts.length < 3) continue;
         String addrPart = parts[1];
         String namePart = parts[2];
         if(!addrPart.startsWith("C:")) continue;
         if(!namePart.startsWith(".")) continue;

         String hex = addrPart.substring(2).trim();
         String name = namePart.substring(1).trim();
         if(name.isEmpty()) continue;
         try {
            int address = Integer.parseUnsignedInt(hex, 16) & 0xffff;
            // Duplicate names: last one wins.
            map.put(name, address);
         } catch(NumberFormatException ignored) {
            // Ignore malformed lines.
         }
      }
      return new VsSymbolTable(map);
   }

   /** Resolve symbol name to address, or -1 if not found. */
   public int address(String name) {
      Integer value = symbols.get(name);
      return value == null ? -1 : value;
   }

   /**
    * Resolve symbol name to address using relaxed scope fallback.
    *
    * Tries exact lookup first, then repeatedly strips leading scope qualifiers
    * separated by '.' (eg main.i -> i) until a match is found.
    */
   public int addressRelaxed(String name) {
      int exact = address(name);
      if(exact >= 0 || name == null || name.isBlank()) {
         return exact;
      }
      String candidate = name;
      while(true) {
         int dot = candidate.indexOf('.');
         if(dot < 0 || dot + 1 >= candidate.length()) {
            return -1;
         }
         candidate = candidate.substring(dot + 1);
         int addr = address(candidate);
         if(addr >= 0) {
            return addr;
         }
      }
   }

   /**
    * All non-internal data candidate symbols (name does not start with "__"),
    * sorted by address ascending and then name.
    */
   public List<Map.Entry<String, Integer>> dataCandidates() {
      List<Map.Entry<String, Integer>> list = new ArrayList<>();
      for(Map.Entry<String, Integer> e : symbols.entrySet()) {
         if(!e.getKey().startsWith("__")) {
            list.add(Map.entry(e.getKey(), e.getValue()));
         }
      }
      list.sort(Comparator
            .comparingInt((Map.Entry<String, Integer> e) -> e.getValue() == null ? 0 : e.getValue())
            .thenComparing(Map.Entry::getKey));
      return list;
   }
}


