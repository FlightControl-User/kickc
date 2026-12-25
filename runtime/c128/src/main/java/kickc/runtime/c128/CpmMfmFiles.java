package kickc.runtime.c128;

import kickc.runtime.diskdrive.image.MfmImage;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Copy CP/M Plus files from a C128 system disk to the Kaypro IV layout used
 * by the C128 BIOS. The D81 converter shares the allocation and directory
 * routines but supplies its own sector mapping and disk capacity.
 * @see <a href="https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=716">C128 MFM format table</a>
 */
public final class CpmMfmFiles {
   private static final int RESERVED = 10 * 512, BLOCKS = 197;
   static final int BLOCK = 2048, DIRECTORY = 128 * 32;
   private static final int RECORD = 128, EXTENT = 128 * RECORD;
   private static final Name SYSTEM = new Name(0, "CPM+    SYS"), CCP = new Name(0, "CCP     COM");

   private CpmMfmFiles() {}

   private record Name(int user, String name) {}
   private record File(byte[] lastEntry, int length, List<Integer> blocks) {}

   /** Repack the source's 1 KiB blocks and 16 KiB extents. Keep user numbers
    * and filename attributes. Place CPM+.SYS and CCP.COM first, in that order. */
   public static MfmImage convert(CpmDisk source) {
      byte[] raw = new byte[MfmImage.Geometry.KAYPRO_IV.byteLength()];
      Arrays.fill(raw, (byte)0xe5);
      byte[] data = repack(source, BLOCKS);
      System.arraycopy(data, 0, raw, RESERVED, data.length);
      return new MfmImage(raw, MfmImage.Geometry.KAYPRO_IV);
   }

   /** Logical allocation area without boot tracks or drive-specific metadata.
    * A CP/M entry has 16 bytes for pointers. Beyond 256 blocks the BIOS uses
    * eight little-endian words, so each entry covers one 16 KiB extent. */
   static byte[] repack(CpmDisk source, int blockCount) {
      var files = directory(source.readBlocks(0, CpmDisk.DIRECTORY_BLOCKS), CpmDisk.BLOCK, CpmDisk.BLOCKS);
      byte[] raw = new byte[blockCount * BLOCK];
      Arrays.fill(raw, (byte)0xe5);
      int width = pointerSize(blockCount);
      int capacity = 16 / width * BLOCK;
      int entry = 0, block = DIRECTORY / BLOCK;
      for(File file : files.values()) {
         int data = block * BLOCK;
         int chunks = Math.max(1, Math.ceilDiv(file.length, capacity));
         for(int i = 0; i < chunks; i++) {
            int length = Math.min(file.length - i * capacity, capacity);
            int count = Math.ceilDiv(length, BLOCK);
            if(entry >= DIRECTORY || block + count > blockCount)
               throw new IllegalArgumentException("Insufficient space on CP/M disk");
            Arrays.fill(raw, entry, entry + 32, (byte)0);
            System.arraycopy(file.lastEntry, 0, raw, entry, 12);
            // EX and RC identify the final logical extent within this entry.
            raw[entry + 12] = (byte)(i * (capacity / EXTENT) + (length > EXTENT ? 1 : 0));
            if(i == chunks - 1) raw[entry + 13] = file.lastEntry[13];
            raw[entry + 15] = (byte)((length > EXTENT ? length - EXTENT : length) / RECORD);
            for(int j = 0; j < count; j++, block++) {
               int pointer = entry + 16 + j * width;
               raw[pointer] = (byte)block;
               if(width == 2) raw[pointer + 1] = (byte)(block >>> 8);
            }
            entry += 32;
         }
         int left = file.length;
         for(int index : file.blocks) {
            int bytes = Math.min(CpmDisk.BLOCK, left);
            System.arraycopy(source.readBlocks(index, 1), 0, raw, data, bytes);
            data += bytes;
            left -= bytes;
         }
      }
      return raw;
   }

   /** Validate the loader's contiguous system file and the CCP used by warm
    * boot, returning the number of bytes of CPM+.SYS to load at offset $2400. */
   public static int systemLength(MfmImage disk) {
      if(disk.geometry() != MfmImage.Geometry.KAYPRO_IV)
         throw new IllegalArgumentException("CP/M system disk requires Kaypro IV geometry");
      byte[] dir = new byte[DIRECTORY];
      for(int pos = 0; pos < dir.length; pos += 512)
         System.arraycopy(disk.readPhysical(0, 1, 10 + pos / 512), 0, dir, pos, 512);
      return systemLength(dir, BLOCKS);
   }

   static int systemLength(byte[] dir, int blockCount) {
      File system = directory(dir, BLOCK, blockCount).get(SYSTEM);
      int expected = DIRECTORY / BLOCK;
      for(int block : system.blocks)
         if(block != expected++) throw new IllegalArgumentException("CPM+.SYS must be contiguous starting at block 2");
      return system.length;
   }

   private static int extent(byte[] entry) {
      return ((entry[14] & 0x3f) << 5) | (entry[12] & 31);
   }

   private static int pointerSize(int blockCount) { return blockCount > 256 ? 2 : 1; }

   /** All three BIOS formats reserve allocation blocks 0 and 1 for the directory. */
   private static Map<Name, File> directory(byte[] dir, int blockSize, int blockCount) {
      var entries = new LinkedHashMap<Name, List<byte[]>>();
      entries.put(SYSTEM, new ArrayList<>());
      entries.put(CCP, new ArrayList<>());
      for(int i = 0; i < dir.length; i += 32) {
         int user = dir[i] & 255;
         if(user > 15) continue; // deleted entries, labels, passwords and timestamps
         byte[] name = Arrays.copyOfRange(dir, i + 1, i + 12);
         for(int j = 0; j < name.length; j++) name[j] &= 0x7f;
         var key = new Name(user, new String(name, StandardCharsets.US_ASCII));
         entries.computeIfAbsent(key, k -> new ArrayList<>()).add(Arrays.copyOfRange(dir, i, i + 32));
      }

      var files = new LinkedHashMap<Name, File>();
      var used = new BitSet(blockCount);
      int width = pointerSize(blockCount);
      int perEntry = 16 / width * blockSize / EXTENT;
      for(var group : entries.entrySet()) {
         var parts = group.getValue();
         String name = group.getKey().name;
         if(parts.isEmpty()) throw new IllegalArgumentException("Missing CP/M system file " + name);
         parts.sort(Comparator.comparingInt(CpmMfmFiles::extent));
         var blocks = new ArrayList<Integer>();
         int length = 0;
         for(int i = 0; i < parts.size(); i++) {
            byte[] part = parts.get(i);
            int ex = extent(part), records = part[15] & 255;
            int bytes = ex % perEntry * EXTENT + records * RECORD;
            if(ex / perEntry != i || records > 128 || (i + 1 < parts.size() && bytes != perEntry * EXTENT))
               throw new IllegalArgumentException("Invalid CP/M extent for " + name);
            for(int j = 0; j < Math.ceilDiv(bytes, blockSize); j++) {
               int pointer = 16 + j * width;
               int block = part[pointer] & 255;
               if(width == 2) block |= (part[pointer + 1] & 255) << 8;
               if(block < 2 || block >= blockCount || used.get(block))
                  throw new IllegalArgumentException("Invalid CP/M allocation block " + block + " for " + name);
               used.set(block);
               blocks.add(block);
            }
            length += bytes;
         }
         files.put(group.getKey(), new File(parts.getLast(), length, blocks));
      }
      int length = files.get(SYSTEM).length;
      if(length == 0 || length > 2 * EXTENT || length % 256 != 0)
         throw new IllegalArgumentException("CPM+.SYS must contain 1-128 complete 256-byte pages");
      if(files.get(CCP).length == 0) throw new IllegalArgumentException("Empty CCP.COM");
      return files;
   }
}
