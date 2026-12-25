package kickc.runtime.c128;

import kickc.runtime.diskdrive.image.D64Image;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Locale;
import java.util.Objects;

/**
 * A single-sided 35-track C128 CP/M Plus disk. Writes stay in memory.
 * @see <a href="https://www.commodore.ca/wp-content/uploads/2015/12/the_transactor_vol07_05_1987_mar-www-commodore-ca.pdf#page=44">Garamszeghy, CP/M Block Allocation Calculator</a>
 */
public final class CpmDisk {
   static final int BLOCK = 1024, BLOCKS = 170, DIRECTORY_BLOCKS = 2;
   private static final int SECTOR = D64Image.SECTOR_SIZE, EXTENT = 16 * BLOCK;
   private static final int[] LOGICAL = new int[BLOCKS * BLOCK / SECTOR];

   static {
      // D64 stores physical sectors in ascending order. CP/M uses a step of five
      // on each track and reserves 1/0 (boot), 1/5 (DOS directory) and 18/0 (BAM).
      int logical = 0;
      for(int track = 1; track <= D64Image.TRACKS; track++) {
         int count = D64Image.sectorsOnTrack(track);
         for(int i = 0; i < count; i++) {
            int sector = i * 5 % count;
            if((track == 1 && i < 2) || (track == 18 && sector == 0)) continue;
            LOGICAL[logical++] = D64Image.sectorIndex(track, sector);
         }
      }
   }

   // Never mutate a published sector. Checkpoints share these arrays until a write replaces one.
   private final byte[][] sectors;

   public static CpmDisk load(Path path) throws IOException {
      try {
         return new CpmDisk(Files.readAllBytes(path));
      } catch(IllegalArgumentException ex) {
         throw new IOException(path + ": " + ex.getMessage(), ex);
      }
   }

   public CpmDisk(byte[] image) {
      if(image.length != D64Image.SIZE)
         throw new IllegalArgumentException("Expected a 35-track D64 image of " + D64Image.SIZE + " bytes");
      if(image[0] != 'C' || image[1] != 'B' || image[2] != 'M')
         throw new IllegalArgumentException("Missing CBM boot signature on track 1 sector 0");
      sectors = new byte[D64Image.SIZE / SECTOR][];
      for(int i = 0; i < sectors.length; i++) sectors[i] = Arrays.copyOfRange(image, i * SECTOR, (i + 1) * SECTOR);
   }

   private CpmDisk(CpmDisk source) { sectors = source.sectors.clone(); }

   public CpmDisk fork() { return new CpmDisk(this); }

   private static int sectorIndex(int track, int sector) {
      if(track > D64Image.TRACKS) throw new IllegalArgumentException("CP/M disk has only 35 tracks");
      return D64Image.sectorIndex(track, sector);
   }

   public byte[] read(int track, int sector) { return sectors[sectorIndex(track, sector)].clone(); }

   public void write(int track, int sector, byte[] block) {
      if(block.length != SECTOR) throw new IllegalArgumentException("Expected a 256-byte sector");
      sectors[sectorIndex(track, sector)] = block.clone();
   }

   /** Read allocation blocks through the same sector skew used for installation. */
   byte[] readBlocks(int first, int count) {
      Objects.checkFromIndexSize(first, count, BLOCKS);
      byte[] data = new byte[count * BLOCK];
      for(int i = 0; i < data.length / SECTOR; i++)
         System.arraycopy(sectors[LOGICAL[first * (BLOCK / SECTOR) + i]], 0, data, i * SECTOR, SECTOR);
      return data;
   }

   /** Add a new executable in user area zero. The .COM extension is optional. */
   public void install(String name, byte[] program) {
      if(!name.matches("[A-Za-z0-9!#$%&'()@^_{}~+-]{1,8}(?i:\\.com)?"))
         throw new IllegalArgumentException("Expected a CP/M name of 1-8 characters with optional .COM extension");
      if(program.length == 0) throw new IllegalArgumentException("Empty CP/M program");
      String base = name.split("\\.")[0].toUpperCase(Locale.ROOT);
      byte[] filename = "%-8sCOM".formatted(base).getBytes(StandardCharsets.US_ASCII);
      byte[] directory = readBlocks(0, DIRECTORY_BLOCKS);

      // Account for files in all user areas. Ignore CP/M Plus labels, timestamps and passwords.
      var freeEntries = new ArrayList<Integer>();
      var allocated = new BitSet(BLOCKS);
      allocated.set(0, DIRECTORY_BLOCKS);
      for(int entry = 0; entry < directory.length; entry += 32) {
         int user = directory[entry] & 255;
         if(user == 0xe5) freeEntries.add(entry);
         if(user > 15) continue;
         if(user == 0 && matches(directory, entry, filename))
            throw new IllegalArgumentException(base + ".COM already exists on the CP/M disk");
         for(int i = 16; i < 32; i++) {
            int block = directory[entry + i] & 255;
            if(block >= BLOCKS || block == 1) throw new IllegalArgumentException("Invalid CP/M allocation block " + block);
            if(block != 0) allocated.set(block);
         }
      }

      // Check both limits before publishing any changes to the disk.
      int blocks = Math.ceilDiv(program.length, BLOCK);
      int extents = Math.ceilDiv(program.length, EXTENT);
      if(freeEntries.size() < extents) throw new IllegalArgumentException("CP/M disk directory is full");
      int available = BLOCKS - allocated.cardinality();
      if(available < blocks)
         throw new IllegalArgumentException("CP/M program needs " + blocks + " KiB, only " + available + " KiB free");

      int block = DIRECTORY_BLOCKS;
      for(int extent = 0; extent < extents; extent++) {
         int entry = freeEntries.get(extent);
         Arrays.fill(directory, entry, entry + 32, (byte)0);
         System.arraycopy(filename, 0, directory, entry + 1, filename.length);
         directory[entry + 12] = (byte)extent;
         int length = Math.min(EXTENT, program.length - extent * EXTENT);
         directory[entry + 15] = (byte)Math.ceilDiv(length, 128);
         for(int i = 0; i < length; i += BLOCK) {
            block = allocated.nextClearBit(block);
            directory[entry + 16 + i / BLOCK] = (byte)block;
            writeBlock(block++, program, extent * EXTENT + i);
         }
      }
      for(int i = 0; i < DIRECTORY_BLOCKS; i++) writeBlock(i, directory, i * BLOCK);
   }

   private static boolean matches(byte[] directory, int entry, byte[] filename) {
      for(int i = 0; i < filename.length; i++)
         if((directory[entry + 1 + i] & 0x7f) != filename[i]) return false; // High bits are attributes.
      return true;
   }

   private void writeBlock(int block, byte[] data, int offset) {
      for(int i = 0; i < BLOCK; i += SECTOR) {
         byte[] sector = new byte[SECTOR];
         int count = Math.min(SECTOR, Math.max(0, data.length - offset - i));
         if(count > 0) System.arraycopy(data, offset + i, sector, 0, count);
         Arrays.fill(sector, count, SECTOR, (byte)0x1a);
         sectors[LOGICAL[(block * BLOCK + i) / SECTOR]] = sector;
      }
   }
}
