package kickc.runtime.diskdrive.image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * An immutable double-sided 1571 GCR sector image. Side one follows side zero,
 * then an optional table holds one controller status byte per logical sector.
 * @see <a href="https://vice-emu.sourceforge.io/vice_17.html">VICE manual, D71 layout and BAM</a>
 */
public final class D71Image implements GcrDisk {
   public static final int TRACKS = 2 * D64Image.TRACKS;
   public static final int SIZE = 2 * D64Image.SIZE;
   private static final int SECTORS = SIZE / D64Image.SECTOR_SIZE;
   private final byte[] image;

   public D71Image(byte[] bytes) {
      if(bytes.length != SIZE && bytes.length != SIZE + SECTORS)
         throw new IllegalArgumentException("Expected a D71 image of " + SIZE + " or " + (SIZE + SECTORS) + " bytes");
      image = bytes.clone();
   }

   public static D71Image load(Path path) throws IOException {
      try(var input = Files.newInputStream(path)) {
         return new D71Image(input.readNBytes(SIZE + SECTORS + 1));
      } catch(IllegalArgumentException ex) {
         throw new IOException(path + ": " + ex.getMessage(), ex);
      }
   }

   /** Empty DOS 3 disk. The free counts for both sides live on 18/0.
    * Track 53, including the side-one bitmap on 53/0, is reserved. */
   public static D71Image blank(String name, String id) {
      var first = D64Image.blank(name, id);
      var disk = new D71Image(new byte[SIZE]);
      byte[] bam = first.read(18, 0);
      bam[3] = (byte)0x80;
      int second = sectorIndex(53, 0) * D64Image.SECTOR_SIZE;
      for(int track = 36; track <= TRACKS; track++) {
         if(track == 53) continue;
         int sectors = sectorsOnTrack(track);
         bam[0xdd + track - 36] = (byte)sectors;
         int mask = (1 << sectors) - 1;
         int map = second + (track - 36) * 3;
         for(int i = 0; i < 3; i++) disk.image[map + i] = (byte)(mask >>> (8 * i));
      }
      disk.writeSector(sectorIndex(18, 0), bam);
      disk.writeSector(sectorIndex(18, 1), first.read(18, 1));
      return disk;
   }

   @Override public int trackCount() { return TRACKS; }
   @Override public int physicalTrack(int track) { return cylinder(track); }
   @Override public int logicalTrack(int cylinder, int side) {
      if(cylinder < 1 || cylinder > D64Image.TRACKS || side < 0 || side > 1) return 0;
      return cylinder + side * D64Image.TRACKS;
   }
   @Override public void create(Path path) throws IOException { DiskImageFile.create(path, image); }
   @Override public void save(Path path) throws IOException { DiskImageFile.save(path, image); }
   @Override public boolean matches(Path path) throws IOException { return DiskImageFile.matches(path, image); }

   private static int cylinder(int track) {
      if(track < 1 || track > TRACKS) throw new IllegalArgumentException("Invalid D71 track " + track);
      return track > D64Image.TRACKS ? track - D64Image.TRACKS : track;
   }

   public static int sectorsOnTrack(int track) { return D64Image.sectorsOnTrack(cylinder(track)); }

   public static int sectorIndex(int track, int sector) {
      int side = track > D64Image.TRACKS ? SECTORS / 2 : 0;
      return side + D64Image.sectorIndex(cylinder(track), sector);
   }

   public boolean hasErrorTable() { return image.length > SIZE; }

   @Override public int errorCode(int track, int sector) {
      int index = sectorIndex(track, sector);
      return hasErrorTable() ? image[SIZE + index] & 255 : 1;
   }

   @Override public byte[] read(int track, int sector) {
      int offset = sectorIndex(track, sector) * D64Image.SECTOR_SIZE;
      return Arrays.copyOfRange(image, offset, offset + D64Image.SECTOR_SIZE);
   }

   private void writeSector(int index, byte[] payload) {
      if(payload.length != D64Image.SECTOR_SIZE) throw new IllegalArgumentException("Expected a 256-byte sector");
      System.arraycopy(payload, 0, image, index * D64Image.SECTOR_SIZE, payload.length);
      if(hasErrorTable()) image[SIZE + index] = 1;
   }

   @Override public D71Image withSector(int track, int sector, byte[] payload) {
      int index = sectorIndex(track, sector);
      int offset = index * D64Image.SECTOR_SIZE;
      if((!hasErrorTable() || image[SIZE + index] == 1) &&
            Arrays.equals(image, offset, offset + D64Image.SECTOR_SIZE, payload, 0, payload.length)) return this;
      var next = new D71Image(image);
      next.writeSector(index, payload);
      return next;
   }

   @Override public D71Image withTrack(int track, byte[][] sectors) {
      if(sectors.length != sectorsOnTrack(track)) throw new IllegalArgumentException("Invalid sector count");
      int first = sectorIndex(track, 0);
      var next = new D71Image(image);
      for(int i = 0; i < sectors.length; i++) next.writeSector(first + i, sectors[i]);
      return next;
   }
}
