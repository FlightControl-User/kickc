package kickc.runtime.pet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.Locale;

/** Load native 6809 programs into SuperPET main RAM without a 6502 BASIC stub. */
final class Mc6809Program {
   private Mc6809Program() {}

   static int load(Path path, Integer entry, byte[] memory) throws IOException {
      String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
      if(entry != null && (entry < 0 || entry > 0xffff)) throw new IOException("Invalid 6809 entry address");
      if(name.endsWith(".s19") || name.endsWith(".srec") || name.endsWith(".mot"))
         return records(path, memory, entry);
      byte[] bytes = Files.readAllBytes(path);
      boolean raw = name.endsWith(".bin");
      if(raw && entry == null) throw new IOException("Specify a load address for a raw 6809 binary");
      if(bytes.length <= (raw ? 0 : 2)) throw new IOException("Missing 6809 program data");
      int start = raw ? entry : (bytes[0] & 255) | ((bytes[1] & 255) << 8);
      copy(bytes, raw ? 0 : 2, bytes.length, memory, start);
      return entry == null ? start : entry;
   }

   private static void copy(byte[] bytes, int from, int end, byte[] memory, int address) throws IOException {
      if(end - from > 0x8000 - address) throw new IOException("6809 program exceeds SuperPET main RAM");
      System.arraycopy(bytes, from, memory, address, end - from);
   }

   private static int records(Path path, byte[] memory, Integer entry) throws IOException {
      int first = -1, start = -1, lineNumber = 0;
      byte[] ram = memory.clone();
      for(String line : Files.readAllLines(path)) {
         lineNumber++;
         line = line.strip();
         if(line.isEmpty()) continue;
         try {
            if(line.length() < 10 || line.charAt(0) != 'S' || start >= 0)
               throw new IllegalArgumentException("Invalid or misplaced S-record");
            byte[] data = HexFormat.of().parseHex(line, 2, line.length());
            if((data[0] & 255) != data.length - 1) throw new IllegalArgumentException("Invalid byte count");
            int sum = 0;
            for(byte b : data) sum += b;
            if((sum & 255) != 255) throw new IllegalArgumentException("Invalid checksum");
            int address = ((data[1] & 255) << 8) | (data[2] & 255);
            switch(line.charAt(1)) {
               case '0', '5' -> { /* Header or record count */ }
               case '1' -> {
                  if(data.length == 4) continue;
                  copy(data, 3, data.length - 1, ram, address);
                  if(first < 0) first = address;
               }
               case '9' -> {
                  if(data.length != 4) throw new IllegalArgumentException("Invalid termination record");
                  start = address;
               }
               default -> throw new IllegalArgumentException("Expected 16-bit S1/S9 records");
            }
         } catch(IllegalArgumentException ex) {
            throw new IOException("S-record line " + lineNumber + ": " + ex.getMessage(), ex);
         }
      }
      if(first < 0) throw new IOException("No 6809 program data in S-record file");
      System.arraycopy(ram, 0, memory, 0, 0x8000);
      return entry != null ? entry : start < 0 ? first : start;
   }
}
