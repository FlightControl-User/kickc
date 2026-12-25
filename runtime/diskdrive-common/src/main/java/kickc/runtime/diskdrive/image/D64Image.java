package kickc.runtime.diskdrive.image;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

/**
 * An immutable 35–42 track D64 in physical track/sector order, optionally
 * followed by one controller status byte per sector. Track numbers start at
 * one and sector numbers at zero. No particular filesystem is required.
 * @see <a href="https://vice-emu.sourceforge.io/vice_17.html">VICE manual, D64 layout and error codes</a>
 */
public final class D64Image implements GcrDisk {
   public static final int TRACKS = 35;
   public static final int MAX_TRACKS = GcrDisk.MAX_CYLINDER;
   public static final int SECTOR_SIZE = GcrDisk.SECTOR_SIZE;
   private static final int[] TRACK_START = new int[MAX_TRACKS + 2];

   static {
      for(int track = 1; track <= MAX_TRACKS; track++)
         TRACK_START[track + 1] = TRACK_START[track] + sectorsOnTrack(track);
   }

   public static final int SIZE = TRACK_START[TRACKS + 1] * SECTOR_SIZE;
   private static final int MAX_SIZE = TRACK_START[MAX_TRACKS + 1] * (SECTOR_SIZE + 1);
   private final byte[] image;
   private final int trackCount, dataSize;

   public D64Image(byte[] image) {
      trackCount = tracksForSize(image.length);
      dataSize = TRACK_START[trackCount + 1] * SECTOR_SIZE;
      this.image = image.clone();
   }

   private static int tracksForSize(int size) {
      for(int track = TRACKS; track <= MAX_TRACKS; track++) {
         int sectors = TRACK_START[track + 1];
         if(size == sectors * SECTOR_SIZE || size == sectors * (SECTOR_SIZE + 1)) return track;
      }
      throw new IllegalArgumentException("Invalid D64 size " + size + ", expected 35-42 complete tracks"
            + " starting at " + SIZE + " bytes with an optional error table");
   }

   public int trackCount() { return trackCount; }
   public boolean hasErrorTable() { return image.length > dataSize; }

   /** Raw drive controller code. A sector without error information reads as OK ($01). */
   public int errorCode(int track, int sector) {
      int index = checkedIndex(track, sector);
      return hasErrorTable() ? image[dataSize + index] & 255 : 1;
   }

   /** Empty DOS 2A filesystem with a BAM and one empty directory sector on track 18. */
   public static D64Image blank(String name, String id) {
      if(!name.matches("[ -~]{1,16}") || !id.matches("[A-Za-z0-9]{2}"))
         throw new IllegalArgumentException("Expected a 1-16 character ASCII disk name and a two-character disk ID");
      var disk = new D64Image(new byte[SIZE]);
      byte[] bytes = disk.image;
      int bam = sectorIndex(18, 0) * SECTOR_SIZE;
      bytes[bam] = 18;
      bytes[bam + 1] = 1;
      bytes[bam + 2] = 'A';
      for(int t = 1; t <= TRACKS; t++) {
         int free = (1 << sectorsOnTrack(t)) - 1;
         if(t == 18) free &= ~3;
         int entry = bam + 4 * t;
         bytes[entry] = (byte)Integer.bitCount(free);
         for(int i = 0; i < 3; i++) bytes[entry + 1 + i] = (byte)(free >>> (8 * i));
      }
      Arrays.fill(bytes, bam + 0x90, bam + 0xab, (byte)0xa0);
      System.arraycopy(name.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII), 0, bytes, bam + 0x90, name.length());
      System.arraycopy(id.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII), 0, bytes, bam + 0xa2, 2);
      bytes[bam + 0xa5] = '2';
      bytes[bam + 0xa6] = 'A';
      bytes[bam + SECTOR_SIZE + 1] = (byte)0xff;
      return disk;
   }

   @Override public void create(Path path) throws IOException { DiskImageFile.create(path, image); }
   @Override public void save(Path path) throws IOException { DiskImageFile.save(path, image); }
   @Override public boolean matches(Path path) throws IOException { return DiskImageFile.matches(path, image); }

   /** The original disk remains valid for any checkpoints sharing it. */
   public D64Image withSector(int track, int sector, byte[] payload) {
      if(payload.length != SECTOR_SIZE) throw new IllegalArgumentException("Expected a 256-byte sector");
      int index = checkedIndex(track, sector);
      int offset = index * SECTOR_SIZE;
      if((!hasErrorTable() || image[dataSize + index] == 1)
            && Arrays.equals(image, offset, offset + SECTOR_SIZE, payload, 0, SECTOR_SIZE)) return this;
      var next = new D64Image(image);
      System.arraycopy(payload, 0, next.image, offset, SECTOR_SIZE);
      if(hasErrorTable()) next.image[dataSize + index] = 1;
      return next;
   }

   /** Replace a complete track in one copy after validating all its GCR blocks. */
   public D64Image withTrack(int track, byte[][] sectors) {
      if(sectors.length != sectorsOnTrack(track)) throw new IllegalArgumentException("Invalid sector count");
      int first = checkedIndex(track, 0);
      int offset = first * SECTOR_SIZE;
      var next = new D64Image(image);
      for(byte[] payload : sectors) {
         if(payload.length != SECTOR_SIZE) throw new IllegalArgumentException("Expected a 256-byte sector");
         System.arraycopy(payload, 0, next.image, offset, SECTOR_SIZE);
         offset += SECTOR_SIZE;
      }
      if(hasErrorTable()) Arrays.fill(next.image, dataSize + first, dataSize + first + sectors.length, (byte)1);
      return next;
   }

   public static D64Image load(Path path) throws IOException {
      try(var input = Files.newInputStream(path)) {
         // One extra byte distinguishes a full 42-track image with errors from an oversized file.
         return new D64Image(input.readNBytes(MAX_SIZE + 1));
      } catch(IllegalArgumentException ex) {
         throw new IOException(path + ": " + ex.getMessage(), ex);
      }
   }

   public static int sectorsOnTrack(int track) {
      return GcrDisk.sectorsOnCylinder(track);
   }

   /** Zero-based physical sector number in the image. */
   public static int sectorIndex(int track, int sector) {
      int count = sectorsOnTrack(track);
      if(sector < 0 || sector >= count)
         throw new IllegalArgumentException("Invalid D64 track/sector " + track + "/" + sector);
      return TRACK_START[track] + sector;
   }

   private int checkedIndex(int track, int sector) {
      if(track > trackCount) throw new IllegalArgumentException("Track " + track + " exceeds " + trackCount + "-track D64");
      return sectorIndex(track, sector);
   }

   public byte[] read(int track, int sector) {
      int offset = checkedIndex(track, sector) * SECTOR_SIZE;
      return Arrays.copyOfRange(image, offset, offset + SECTOR_SIZE);
   }
}
