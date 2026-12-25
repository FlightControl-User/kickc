package kickc.runtime.diskdrive.image;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

import static java.nio.charset.StandardCharsets.ISO_8859_1;

/**
 * Immutable Commodore DOS volume. One new snapshot per successful write,
 * including directory and BAM changes. Sector addresses are independent of
 * the number of mechanisms housed in the drive.
 * @see <a href="https://vice-emu.sourceforge.io/vice_17.html">D64, D80 and D82 layouts</a>
 */
public final class DosDisk implements DiskImage {
   public enum Format {
      D64(35, 18), D80(77, 39), D82(154, 39);

      private final int tracks, directory;
      private final int[] start;

      Format(int tracks, int directory) {
         this.tracks = tracks;
         this.directory = directory;
         start = new int[tracks + 2];
         for(int t = 1; t <= tracks; t++) start[t + 1] = start[t] + sectors(t);
      }

      public int tracks() { return tracks; }
      public int blocks() { return start[tracks + 1]; }
      public int sectors(int track) {
         if(track < 1 || track > tracks) throw new DosError(66, "ILLEGAL TRACK OR SECTOR", track, 0);
         if(directory == 18) return D64Image.sectorsOnTrack(track);
         int cylinder = 1 + (track - 1) % 77;
         return cylinder <= 39 ? 29 : cylinder <= 53 ? 27 : cylinder <= 64 ? 25 : 23;
      }

      private int offset(int track, int sector) {
         if(track < 1 || track > tracks || sector < 0 || sector >= sectors(track))
            throw new DosError(66, "ILLEGAL TRACK OR SECTOR", track, sector);
         return (start[track] + sector) * 256;
      }
   }

   /** DOS faults are delivered on channel 15. */
   public static final class DosError extends RuntimeException {
      public final int code, track, sector;
      public DosError(int code, String message) { this(code, message, 0, 0); }
      public DosError(int code, String message, int track, int sector) {
         super(message);
         this.code = code;
         this.track = track;
         this.sector = sector;
      }
   }

   private final Format format;
   private final byte[] bytes;

   private DosDisk(Format format, byte[] bytes) {
      this.format = format;
      this.bytes = bytes;
   }

   public Format format() { return format; }
   public void create(Path path) throws IOException { DiskImageFile.create(path, bytes); }
   public void save(Path path) throws IOException { DiskImageFile.save(path, bytes); }
   public boolean matches(Path path) throws IOException { return DiskImageFile.matches(path, bytes); }

   public static DosDisk load(Path path) throws IOException {
      try(var input = Files.newInputStream(path)) {
         byte[] data = input.readNBytes(Format.D82.blocks() * 257 + 1);
         for(Format format : Format.values())
            if(data.length == format.blocks() * 256 || data.length == format.blocks() * 257)
               return new DosDisk(format, data);
      }
      throw new IOException("Expected a 35-track D64, D80 or D82 image: " + path);
   }

   public static DosDisk blank(Format format, String title, String id) {
      return new DosDisk(format, new byte[format.blocks() * 256]).format(title, id);
   }

   private int header() { return format.offset(format.directory, 0); }
   private int title() { return header() + (format == Format.D64 ? 0x90 : 6); }
   public String id() { return new String(bytes, title() + 18, 2, ISO_8859_1); }

   /** NEW with or without a disk ID. Preserve an optional controller error table. */
   public DosDisk format(String title, String id) {
      if(title.isEmpty() || title.length() > 16 || id.length() != 2) throw new DosError(33, "SYNTAX ERROR");
      var next = new DosDisk(format, new byte[bytes.length]);
      byte[] data = next.bytes;
      Arrays.fill(data, format.blocks() * 256, data.length, (byte)1);
      int header = header();
      boolean d64 = format == Format.D64;
      data[header] = (byte)(d64 ? 18 : 38);
      data[header + 1] = (byte)(d64 ? 1 : 0);
      data[header + 2] = (byte)(d64 ? 'A' : 'C');
      Arrays.fill(data, title(), title() + 27, (byte)0xa0);
      next.putName(title(), title);
      data[title() + 18] = (byte)id.charAt(0);
      data[title() + 19] = (byte)id.charAt(1);
      data[title() + 21] = '2';
      data[title() + 22] = data[header + 2];
      data[header + 257] = (byte)255;
      for(int t = 1; t <= format.tracks; t++)
         for(int s = 0; s < format.sectors(t); s++) next.mark(t, s, true);
      next.mark(format.directory, 0, false);
      next.mark(format.directory, 1, false);
      if(!d64) {
         for(int t = 1, s = 0; t <= format.tracks; t += 50, s += 3) {
            int bam = format.offset(38, s);
            boolean last = t + 50 > format.tracks;
            data[bam] = (byte)(last ? 39 : 38);
            data[bam + 1] = (byte)(last ? 1 : s + 3);
            data[bam + 2] = 'C';
            data[bam + 4] = (byte)t;
            data[bam + 5] = (byte)Math.min(t + 50, format.tracks + 1);
            next.mark(38, s, false);
         }
      }
      return next;
   }

   private int bam(int track) {
      if(format == Format.D64) return header() + 4 * track;
      return format.offset(38, 3 * ((track - 1) / 50)) + 6 + 5 * ((track - 1) % 50);
   }

   private boolean free(int track, int sector) {
      return (bytes[bam(track) + 1 + sector / 8] & (1 << (sector % 8))) != 0;
   }

   private void mark(int track, int sector, boolean free) {
      int entry = bam(track);
      if(free(track, sector) != free) {
         bytes[entry] += free ? 1 : -1;
         bytes[entry + 1 + sector / 8] ^= (byte)(1 << (sector % 8));
      }
   }

   public int freeBlocks() {
      int blocks = 0;
      for(int t = 1; t <= format.tracks; t++) if(t != format.directory) blocks += u(bam(t));
      return blocks;
   }

   private int u(int offset) { return bytes[offset] & 255; }

   public byte[] read(int track, int sector) {
      int offset = format.offset(track, sector);
      return Arrays.copyOfRange(bytes, offset, offset + 256);
   }

   public DosDisk withSector(int track, int sector, byte[] data) {
      if(data.length != 256) throw new IllegalArgumentException("Expected 256 bytes");
      int offset = format.offset(track, sector);
      byte[] copy = bytes.clone();
      System.arraycopy(data, 0, copy, offset, 256);
      if(copy.length > format.blocks() * 256) copy[format.blocks() * 256 + offset / 256] = 1;
      return new DosDisk(format, copy);
   }

   private String name(int offset) {
      int n = 0;
      while(n < 16 && u(offset + n) != 0xa0) n++;
      return new String(bytes, offset, n, ISO_8859_1);
   }

   private void putName(int offset, String name) {
      if(name.isEmpty() || name.length() > 16) throw new DosError(33, "SYNTAX ERROR");
      Arrays.fill(bytes, offset, offset + 16, (byte)0xa0);
      System.arraycopy(name.getBytes(ISO_8859_1), 0, bytes, offset, name.length());
   }

   /** Wildcards are PETSCII bytes. A star terminates matching. */
   private static boolean matches(String pattern, String name) {
      for(int i = 0; i < pattern.length(); i++) {
         char c = pattern.charAt(i);
         if(c == '*') return true;
         if(i >= name.length() || c != '?' && name.charAt(i) != c) return false;
      }
      return name.length() == pattern.length();
   }

   private List<Integer> directorySectors() {
      var offsets = new ArrayList<Integer>();
      int sector = 1;
      do {
         int offset = format.offset(format.directory, sector);
         if(sector == 0 || offsets.contains(offset)) throw new DosError(71, "DIR ERROR");
         offsets.add(offset);
         if(u(offset) == 0) break;
         if(u(offset) != format.directory) throw new DosError(71, "DIR ERROR");
         sector = u(offset + 1);
      } while(true);
      return offsets;
   }

   private List<Integer> entries(String pattern, int type) {
      var entries = new ArrayList<Integer>();
      for(int offset : directorySectors())
         for(int i = offset; i < offset + 256; i += 32)
            if(u(i + 2) != 0 && (type == 0 || (u(i + 2) & 7) == type) && matches(pattern, name(i + 5)))
               entries.add(i);
      return entries;
   }

   private static void line(ByteArrayOutputStream data, int number, String text) {
      data.write(1);
      data.write(1);
      data.write(number);
      data.write(number >>> 8);
      data.writeBytes(text.getBytes(ISO_8859_1));
      data.write(0);
   }

   /** LOAD "$",device returns a BASIC program. */
   public byte[] directory(int unit, String pattern, int type) {
      var out = new ByteArrayOutputStream();
      out.write(1);
      out.write(4);
      String version = new String(bytes, title() + 21, 2, ISO_8859_1);
      line(out, unit, "\u0012\"" + pad(name(title()), 16) + "\" " + id() + " " + version);
      String[] types = {"DEL", "SEQ", "PRG", "USR", "REL", "???", "???", "???"};
      for(int i : entries(pattern, type)) {
         int blocks = u(i + 30) | u(i + 31) << 8;
         int flags = u(i + 2);
         String entry = " ".repeat(Math.max(0, 4 - Integer.toString(blocks).length()))
               + pad("\"" + name(i + 5) + "\"", 18) + ((flags & 128) == 0 ? "*" : " ")
               + types[flags & 7] + ((flags & 64) != 0 ? "<" : " ");
         line(out, blocks, pad(entry, 27));
      }
      line(out, freeBlocks(), pad("BLOCKS FREE.", 25));
      out.write(0);
      out.write(0);
      return out.toByteArray();
   }

   private static String pad(String text, int length) {
      return text + " ".repeat(Math.max(0, length - text.length()));
   }

   /** OPEN "$" on a non-load channel returns the physical directory. */
   public byte[] rawDirectory() {
      var out = new ByteArrayOutputStream();
      out.writeBytes(read(format.directory, 0));
      for(int offset : directorySectors()) out.write(bytes, offset, 256);
      return out.toByteArray();
   }

   private int find(String pattern, int type) {
      var found = entries(pattern, type);
      if(found.isEmpty()) throw new DosError(62, "FILE NOT FOUND");
      return found.getFirst();
   }

   public boolean exists(String name) { return !entries(name, 0).isEmpty(); }
   public int fileType(String name) { return u(find(name, 0) + 2) & 7; }

   /** Follow a directory link with bounded traversal, rejecting self-links. */
   private byte[] chain(int entry, boolean release) {
      var seen = new BitSet();
      var out = new ByteArrayOutputStream();
      int t = u(entry + 3), s = u(entry + 4);
      while(t != 0) {
         int offset = format.offset(t, s);
         if(seen.get(offset / 256) || t == format.directory || (t == 38 && format != Format.D64
               && s % 3 == 0 && s / 3 <= (format.tracks - 1) / 50))
            throw new DosError(71, "DIR ERROR", t, s);
         seen.set(offset / 256);
         if(release) mark(t, s, true);
         t = u(offset);
         s = u(offset + 1);
         if(t == 0 && s == 0) throw new DosError(71, "DIR ERROR");
         out.write(bytes, offset + 2, t == 0 ? s - 1 : 254);
      }
      return out.toByteArray();
   }

   public byte[] load(String name, int type) { return chain(find(name, type), false); }

   private void remove(int i) {
      if((u(i + 2) & 64) != 0) throw new DosError(26, "WRITE PROTECT ON");
      if((u(i + 2) & 7) == 4) throw new DosError(64, "FILE TYPE MISMATCH");
      chain(i, true);
      bytes[i + 2] = 0;
   }

   public DosDisk scratch(String pattern) {
      var next = new DosDisk(format, bytes.clone());
      for(int entry : entries(pattern, 0)) next.remove(entry);
      return next;
   }

   public int count(String pattern) { return entries(pattern, 0).size(); }

   public DosDisk rename(String name, String oldName) {
      if(exists(name)) throw new DosError(63, "FILE EXISTS");
      var next = new DosDisk(format, bytes.clone());
      next.putName(find(oldName, 0) + 5, name);
      return next;
   }

   private int slot() {
      var directory = directorySectors();
      for(int offset : directory)
         for(int i = offset; i < offset + 256; i += 32)
            if(bytes[i + 2] == 0) return i;
      for(int s = 2; s < format.sectors(format.directory); s++) {
         if(!free(format.directory, s)) continue;
         mark(format.directory, s, false);
         int last = directory.getLast();
         bytes[last] = (byte)format.directory;
         bytes[last + 1] = (byte)s;
         int offset = format.offset(format.directory, s);
         Arrays.fill(bytes, offset, offset + 256, (byte)0);
         bytes[offset + 1] = (byte)255;
         return offset;
      }
      throw new DosError(72, "DISK FULL");
   }

   public DosDisk save(String name, int type, byte[] data, boolean replace) {
      if(name.indexOf('*') >= 0 || name.indexOf('?') >= 0) throw new DosError(33, "SYNTAX ERROR");
      if(type < 1 || type > 3) throw new DosError(64, "FILE TYPE MISMATCH");
      var next = new DosDisk(format, bytes.clone());
      if(exists(name)) {
         if(!replace) throw new DosError(63, "FILE EXISTS");
         next.remove(find(name, 0));
      }
      next.insert(name, type, data);
      return next;
   }

   private void insert(String name, int type, byte[] data) {
      int i = slot();
      Arrays.fill(bytes, i + 2, i + 32, (byte)0);
      bytes[i + 2] = (byte)(128 | type);
      putName(i + 5, name);
      int link = i + 3;
      int blocks = Math.max(1, (data.length + 253) / 254);
      bytes[i + 30] = (byte)blocks;
      bytes[i + 31] = (byte)(blocks >>> 8);
      int pos = 0;
      // Allocate outwards from the directory, starting at track 17 or 38.
      for(int delta = 1; delta < format.tracks; delta++) {
         for(int t : new int[]{format.directory - delta, format.directory + delta}) {
            if(t < 1 || t > format.tracks) continue;
            for(int s = 0; s < format.sectors(t); s++) {
               if(!free(t, s)) continue;
               mark(t, s, false);
               int offset = format.offset(t, s);
               bytes[link] = (byte)t;
               bytes[link + 1] = (byte)s;
               int length = Math.min(254, data.length - pos);
               System.arraycopy(data, pos, bytes, offset + 2, length);
               pos += length;
               link = offset;
               if(pos == data.length) {
                  bytes[link] = 0;
                  bytes[link + 1] = (byte)(length + 1);
                  return;
               }
            }
         }
      }
      throw new DosError(72, "DISK FULL");
   }
}
