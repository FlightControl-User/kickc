package kickc.runtime.diskdrive.image;

import kickc.runtime.diskdrive.mfm.MfmDisk;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

/**
 * Immutable 800 KiB D81. Each logical track covers both heads of one cylinder.
 * Every adjacent pair of 256-byte blocks forms one physical MFM sector.
 * @see <a href="https://commodorecheetah.co.uk/BASICNotes/DiscDrives/1581Disk.htm">1581 header and allocation maps</a>
 */
public final class D81Image implements MfmDisk {
   public static final int TRACKS = 80, SECTORS = 40, SECTOR_SIZE = 256;
   public static final int SIZE = TRACKS * SECTORS * SECTOR_SIZE;
   private final byte[] image;

   public D81Image(byte[] bytes) {
      this(bytes, true);
   }

   private D81Image(byte[] bytes, boolean copy) {
      if(bytes.length != SIZE) throw new IllegalArgumentException("Expected an 819200-byte D81 image");
      image = copy ? bytes.clone() : bytes;
   }

   public static D81Image load(Path path) throws IOException {
      try(var input = Files.newInputStream(path)) {
         return new D81Image(input.readNBytes(SIZE + 1), false);
      } catch(IllegalArgumentException ex) {
         throw new IOException(path + ": " + ex.getMessage(), ex);
      }
   }

   public static D81Image blank(String name, String id) {
      if(!name.matches("[ -~]{1,16}") || !id.matches("[A-Za-z0-9]{2}"))
         throw new IllegalArgumentException("Expected a 1-16 character ASCII disk name and a two-character disk ID");
      byte[] raw = new byte[SIZE];
      int header = offset(40, 0);
      raw[header] = 40;
      raw[header + 1] = 3;
      raw[header + 2] = 'D';
      Arrays.fill(raw, header + 4, header + 29, (byte)0xa0);
      System.arraycopy(name.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII), 0, raw, header + 4, name.length());
      System.arraycopy(id.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII), 0, raw, header + 22, 2);
      raw[header + 25] = '3';
      raw[header + 26] = 'D';
      for(int part = 0; part < 2; part++) {
         int bam = offset(40, part + 1);
         raw[bam] = (byte)(part == 0 ? 40 : 0);
         raw[bam + 1] = (byte)(part == 0 ? 2 : 255);
         raw[bam + 2] = 'D';
         raw[bam + 3] = (byte)~'D';
         raw[bam + 4] = raw[header + 22];
         raw[bam + 5] = raw[header + 23];
         raw[bam + 6] = (byte)0xc0;
         for(int i = 0; i < 40; i++) {
            int pos = bam + 16 + i * 6;
            raw[pos] = 40;
            Arrays.fill(raw, pos + 1, pos + 6, (byte)0xff);
         }
      }
      // Track 40 reserves the header, two BAM sectors and the first directory block.
      raw[offset(40, 1) + 250] = 36;
      raw[offset(40, 1) + 251] = (byte)0xf0;
      raw[offset(40, 3) + 1] = (byte)0xff;
      return new D81Image(raw, false);
   }

   private static int offset(int track, int sector) {
      if(track < 1 || track > TRACKS || sector < 0 || sector >= SECTORS)
         throw new IllegalArgumentException("Invalid D81 track/sector " + track + "/" + sector);
      return ((track - 1) * SECTORS + sector) * SECTOR_SIZE;
   }

   public byte[] read(int track, int sector) {
      int pos = offset(track, sector);
      return Arrays.copyOfRange(image, pos, pos + SECTOR_SIZE);
   }

   public D81Image withSector(int track, int sector, byte[] payload) {
      if(payload.length != SECTOR_SIZE) throw new IllegalArgumentException("Expected 256 logical sector bytes");
      return replace(offset(track, sector), payload);
   }

   private static int physicalOffset(int cylinder, int head, int sector) {
      if(head < 0 || head > 1 || sector < 1 || sector > 10)
         throw new IllegalArgumentException("Invalid D81 head/sector " + head + "/" + sector);
      return offset(cylinder + 1, head * 20 + (sector - 1) * 2);
   }

   @Override public int cylinders() { return TRACKS; }
   @Override public int heads() { return 2; }
   @Override public int sectorsPerTrack() { return SECTORS / 4; }
   @Override public int sectorSize() { return 2 * SECTOR_SIZE; }

   @Override public byte[] readPhysical(int cylinder, int head, int sector) {
      int pos = physicalOffset(cylinder, head, sector);
      return Arrays.copyOfRange(image, pos, pos + 512);
   }

   @Override public D81Image withPhysical(int cylinder, int head, int sector, byte[] payload) {
      if(payload.length != 512) throw new IllegalArgumentException("Expected 512 physical sector bytes");
      return replace(physicalOffset(cylinder, head, sector), payload);
   }

   private D81Image replace(int pos, byte[] payload) {
      if(Arrays.equals(image, pos, pos + payload.length, payload, 0, payload.length)) return this;
      byte[] updated = image.clone();
      System.arraycopy(payload, 0, updated, pos, payload.length);
      return new D81Image(updated, false);
   }

   @Override public void create(Path path) throws IOException { DiskImageFile.create(path, image); }
   @Override public void save(Path path) throws IOException { DiskImageFile.save(path, image); }
   @Override public boolean matches(Path path) throws IOException { return DiskImageFile.matches(path, image); }
}
