package dk.camelot64.kickc.runtime;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parser/formatter for runtime.watch and runtime.result files. */
public final class RuntimeWatchFile {

   private RuntimeWatchFile() {
   }

   /** One watched symbol entry. */
   public record Entry(String name, WatchType type, int address) {
      public Entry withAddress(int resolvedAddress) {
         return new Entry(name, type, resolvedAddress);
      }
   }

   /** Type model used in watch/output files. */
   public sealed interface WatchType permits WatchType.Numeric, WatchType.StringType, WatchType.MemType, WatchType.PointerType {
      int byteSize();

      String keyword();

      Numeric UCHAR = new Numeric(false, 1, "uchar");
      PointerType PTR = new PointerType();

      /** Numeric fixed-size type. */
      record Numeric(boolean signed, int byteSize, String keyword) implements WatchType {
         public Numeric {
            if(byteSize < 1 || byteSize > 8)
               throw new IllegalArgumentException("numeric byte size must be 1..8");
         }
      }

      /** Null-terminated string up to max bytes. */
      record StringType(int maxBytes) implements WatchType {
         public StringType {
            if(maxBytes < 1 || maxBytes > 255)
               throw new IllegalArgumentException("string size must be 1..255");
         }

         @Override
         public int byteSize() {
            return maxBytes;
         }

         @Override
         public String keyword() {
            return maxBytes == 255 ? "string" : "string," + maxBytes;
         }
      }

      /** Raw memory dump with exact byte size. */
      record MemType(int byteSize) implements WatchType {
         public MemType {
            if(byteSize < 1 || byteSize > 255)
               throw new IllegalArgumentException("mem size must be 1..255");
         }

         @Override
         public String keyword() {
            return "mem," + byteSize;
         }
      }

      /** 16-bit pointer value (rendered as a target address). */
      record PointerType() implements WatchType {
         @Override
         public int byteSize() {
            return 2;
         }

         @Override
         public String keyword() {
            return "ptr";
         }
      }
   }

   private static final Pattern WATCH_LINE = Pattern.compile(
         "^\\s*([0-9A-Fa-f?]{4})\\s*:\\s*([^\\s:]+)\\s*\\(([^)]+)\\)\\s*(?:=\\s*.*|\\(NOT FOUND\\))?\\s*$");

   /** Parse runtime.watch/runtime.result and extract ordered entries (name, type, address). */
   public static List<Entry> parseWatchFile(Path file) throws IOException {
      List<Entry> entries = new ArrayList<>();
      if(file == null || !Files.exists(file)) return entries;
      for(String raw : Files.readAllLines(file)) {
         String line = raw.trim();
         if(line.isEmpty() || line.startsWith("#")) continue;
         Matcher m = WATCH_LINE.matcher(line);
         if(!m.matches())
            throw new IllegalArgumentException("Invalid watch/result line: " + raw);

         int address = "????".equals(m.group(1)) ? -1 : Integer.parseUnsignedInt(m.group(1), 16);
         String name = m.group(2).trim();
         WatchType type = parseType(m.group(3).trim());
         entries.add(new Entry(name, type, address));
      }
      return entries;
   }

   /** Build runtime.result content from resolved entries and memory snapshot. */
   public static String buildOutput(List<Entry> entries, byte[] memory) {
      StringBuilder out = new StringBuilder();
      for(Entry entry : entries) {
         int address = entry.address();
         WatchType type = entry.type();
         String addrText = address < 0 ? "????" : String.format("%04X", address & 0xffff);
         out.append(addrText)
               .append(": ")
               .append(entry.name())
               .append(" (")
               .append(type.keyword())
               .append(")");

         if(address < 0) {
            out.append(" (NOT FOUND)").append('\n');
            continue;
         }

         byte[] bytes = readBytes(memory, address, type.byteSize());
         out.append(" = ");

         if(type instanceof WatchType.Numeric numeric) {
            byte[] msb = reverse(bytes);
            out.append(formatHexBytes(msb));
            out.append(" (").append(decodeNumeric(msb, numeric.signed())).append(")");
         } else if(type instanceof WatchType.PointerType) {
            int ptr = decodeUnsignedLittleEndian(bytes);
            out.append(formatHexBytes(bytes));
            out.append(" ($").append(String.format("%04X", ptr)).append(")");
         } else if(type instanceof WatchType.StringType) {
            int len = stringLength(bytes);
            byte[] shown = slice(bytes, len);
            out.append(formatHexBytes(shown));
            out.append(" (").append(decodeText(shown, true)).append(")");
         } else if(type instanceof WatchType.MemType) {
            out.append(formatHexBytes(bytes));
            out.append(" (").append(decodeText(bytes, false)).append(")");
         } else {
            throw new IllegalStateException("Unhandled type: " + type);
         }
         out.append('\n');
      }
      return out.toString();
   }

   /**
    * Rewrite OFFSET_STRUCT_* entries to structure memory-region views when SIZEOF_STRUCT_* is present.
    * The rewritten entry keeps the original name, changes type to mem,size and uses the pointer value as address.
    */
   public static List<Entry> resolveStructRegions(List<Entry> entries, byte[] memory) {
      Map<String, Integer> structSizes = new LinkedHashMap<>();
      for(Entry entry : entries) {
         if(entry.address() < 0) continue;
         String name = entry.name();
         if(!name.startsWith("SIZEOF_STRUCT_")) continue;
         int size = readUnsignedValue(memory, entry.address(), entry.type().byteSize());
         if(size > 0) {
            structSizes.put(name.substring("SIZEOF_STRUCT_".length()), Math.min(255, size));
         }
      }

      List<Entry> rewritten = new ArrayList<>(entries.size());
      for(Entry entry : entries) {
         if(entry.address() >= 0 && entry.name().startsWith("OFFSET_STRUCT_")) {
            String suffix = entry.name().substring("OFFSET_STRUCT_".length());
            String structName = findBestStructName(suffix, structSizes.keySet());
            if(structName != null) {
               int ptr = readUnsignedValue(memory, entry.address(), entry.type().byteSize());
               int size = structSizes.get(structName);
               rewritten.add(new Entry(entry.name(), new WatchType.MemType(size), ptr));
               continue;
            }
         }
         rewritten.add(entry);
      }
      return rewritten;
   }

   /** Parse a type keyword. */
   public static WatchType parseType(String keyword) {
      String k = keyword.trim().toLowerCase(Locale.ROOT);
      return switch(k) {
         case "uchar", "byte", "char" -> WatchType.UCHAR;
         case "schar" -> new WatchType.Numeric(true, 1, "schar");
         case "uint" -> new WatchType.Numeric(false, 2, "uint");
         case "int", "sint" -> new WatchType.Numeric(true, 2, "sint");
         case "ulong" -> new WatchType.Numeric(false, 4, "ulong");
         case "long", "slong" -> new WatchType.Numeric(true, 4, "slong");
         case "ptr", "pointer" -> WatchType.PTR;
         case "string" -> new WatchType.StringType(255);
         default -> parseParameterizedType(k);
      };
   }

   private static WatchType parseParameterizedType(String k) {
      if(k.startsWith("unsigned,")) {
         int n = parseSize(k.substring("unsigned,".length()), 8, k);
         return new WatchType.Numeric(false, n, "unsigned," + n);
      }
      if(k.startsWith("signed,")) {
         int n = parseSize(k.substring("signed,".length()), 8, k);
         return new WatchType.Numeric(true, n, "signed," + n);
      }
      if(k.startsWith("string,")) {
         int n = parseSize(k.substring("string,".length()), 255, k);
         return new WatchType.StringType(n);
      }
      if(k.startsWith("mem,")) {
         int n = parseSize(k.substring("mem,".length()), 255, k);
         return new WatchType.MemType(n);
      }
      throw new IllegalArgumentException("Unknown watch type: " + k);
   }

   private static int parseSize(String text, int max, String context) {
      try {
         int n = Integer.parseInt(text.trim());
         if(n < 1 || n > max)
            throw new IllegalArgumentException("Size out of bounds in type '" + context + "': " + n);
         return n;
      } catch(NumberFormatException e) {
         throw new IllegalArgumentException("Invalid size in type '" + context + "'");
      }
   }

   private static byte[] readBytes(byte[] memory, int address, int size) {
      byte[] out = new byte[size];
      for(int i = 0; i < size; i++) {
         out[i] = memory[(address + i) & 0xffff];
      }
      return out;
   }

   private static String findBestStructName(String offsetSuffix, java.util.Set<String> structNames) {
      String best = null;
      for(String structName : structNames) {
         boolean prefixMatch = offsetSuffix.equals(structName) || offsetSuffix.startsWith(structName + "_");
         if(prefixMatch && (best == null || structName.length() > best.length())) {
            best = structName;
         }
      }
      return best;
   }

   private static byte[] reverse(byte[] bytes) {
      byte[] out = new byte[bytes.length];
      for(int i = 0; i < bytes.length; i++) out[i] = bytes[bytes.length - 1 - i];
      return out;
   }

   private static byte[] slice(byte[] bytes, int len) {
      byte[] out = new byte[len];
      System.arraycopy(bytes, 0, out, 0, len);
      return out;
   }

   /** string length in bytes including NUL if present, else full length. */
   private static int stringLength(byte[] bytes) {
      for(int i = 0; i < bytes.length; i++) {
         if((bytes[i] & 0xff) == 0) return i + 1;
      }
      return bytes.length;
   }

   private static String formatHexBytes(byte[] bytes) {
      StringBuilder sb = new StringBuilder();
      for(int i = 0; i < bytes.length; i++) {
         if(i > 0) sb.append(i % 8 == 0 ? "  " : " ");
         sb.append(String.format("%02X", bytes[i] & 0xff));
      }
      return sb.toString();
   }

   private static String decodeNumeric(byte[] msbBytes, boolean signed) {
      BigInteger unsigned = new BigInteger(1, msbBytes);
      if(!signed) return unsigned.toString();

      int bits = msbBytes.length * 8;
      boolean negative = (msbBytes[0] & 0x80) != 0;
      if(!negative) return unsigned.toString();
      BigInteger mod = BigInteger.ONE.shiftLeft(bits);
      return unsigned.subtract(mod).toString();
   }

   private static int decodeUnsignedLittleEndian(byte[] bytes) {
      int value = 0;
      int max = Math.min(4, bytes.length);
      for(int i = 0; i < max; i++) {
         value |= (bytes[i] & 0xff) << (8 * i);
      }
      return value & 0xffff;
   }

   private static int readUnsignedValue(byte[] memory, int address, int byteSize) {
      return decodeUnsignedLittleEndian(readBytes(memory, address, Math.max(1, byteSize)));
   }

   private static String decodeText(byte[] bytes, boolean stopAtNul) {
      StringBuilder sb = new StringBuilder();
      for(byte b : bytes) {
         int v = b & 0xff;
         if(stopAtNul && v == 0) break;
         char c = decodePetsciiLowCaps(v);
         sb.append(c == 0 ? '.' : c);
      }
      return sb.toString();
   }

   /**
    * Decode a byte as readable ASCII using PETSCII low-caps assumption.
    * Also recognizes common C64 screen-code letter range (1..26).
    */
   private static char decodePetsciiLowCaps(int value) {
      int v = value & 0xff;

      // C64 screen-code letters often used in KickC string literals.
      if(v >= 1 && v <= 26) {
         return (char) ('a' + (v - 1));
      }

      // Normalize shifted PETSCII by clearing bit 7.
      int base = (v >= 0x80) ? (v - 0x80) : v;

      // PETSCII lowercase charset assumption: alphabetic ranges are swapped vs ASCII.
      if(base >= 0x41 && base <= 0x5A) {
         return (char) ('a' + (base - 0x41));
      }
      if(base >= 0x61 && base <= 0x7A) {
         return (char) ('A' + (base - 0x61));
      }

      if(base >= 0x20 && base <= 0x7E) {
         return (char) base;
      }
      return 0;
   }
}






