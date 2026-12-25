package kickc.runtime.diskdrive.image;

import java.util.Arrays;

/**
 * Commodore sectors encoded as a circular stream of GCR bytes, MSB first.
 * @see <a href="https://www.pagetable.com/docs/Inside%20Commodore%20DOS.pdf#page=32">Inside Commodore DOS, sections 3.3, 3.4 and 7.2</a>
 * @see <a href="https://vice-emu.sourceforge.io/vice_17.html">VICE G64 track example</a>
 */
public final class GcrCodec {
   private static final int[] GCR = {
         0x0a, 0x0b, 0x12, 0x13, 0x0e, 0x0f, 0x16, 0x17,
         0x09, 0x19, 0x1a, 0x1b, 0x0d, 0x1d, 0x1e, 0x15
   };
   private static final int HEADER_GAP = 9;
   private static final int SYNC = 5;
   public static final int HEADER_LENGTH = 10;
   public static final int DATA_LENGTH = 325;
   private static final int DATA_START = SYNC + HEADER_LENGTH + HEADER_GAP + SYNC;
   private static final int[] NIBBLE = new int[32];

   static {
      Arrays.fill(NIBBLE, -1);
      for(int nibble = 0; nibble < GCR.length; nibble++) NIBBLE[GCR[nibble]] = nibble;
   }

   private GcrCodec() {}

   /** Density select bits PB6..PB5 of the disk VIA, fastest on the outer tracks. */
   public static int speedZone(int track) {
      return switch(GcrDisk.sectorsOnCylinder(track)) {
         case 21 -> 3;
         case 19 -> 2;
         case 18 -> 1;
         case 17 -> 0;
         default -> throw new IllegalArgumentException("Invalid GCR cylinder " + track);
      };
   }

   /** Number of complete GCR bytes per revolution at 300 RPM. */
   public static int trackLength(int track) {
      // 200,000 drive clocks per revolution, 32/30/28/26 clocks per byte.
      return 200_000 / (32 - 2 * speedZone(track));
   }

   /** First encoded byte after the data sync mark on a generated track. */
   public static int dataOffset(int track, int sector) {
      int sectors = GcrDisk.sectorsOnCylinder(track);
      if(sector < 0 || sector >= sectors)
         throw new IllegalArgumentException("Invalid GCR sector " + track + "/" + sector);
      return sector * trackLength(track) / sectors + DATA_START;
   }

   /** Generate one revolution. Apply recorded read faults to the bits seen by
    * the drive ROM. Write errors and controller state have no on-disk encoding.
    * @see <a href="https://vice-emu.sourceforge.io/vice_17.html">VICE manual, D64 error codes</a>
    */
   public static byte[] encodeTrack(GcrDisk image, int track) {
      // Sector images omit physical headers. Use the disk ID from the BAM.
      byte[] bam = image.read(18, 0);
      int cylinder = image.physicalTrack(track);
      int sectors = GcrDisk.sectorsOnCylinder(cylinder);
      byte[] raw = new byte[trackLength(cylinder)];
      Arrays.fill(raw, (byte)0x55);
      for(int sector = 0; sector < sectors; sector++) {
         int error = image.errorCode(track, sector);
         byte[] header = {0x08, 0, (byte)sector, (byte)track, bam[0xa3], bam[0xa2], 0x0f, 0x0f};
         if(error == 0x02) header[0] = 0;    // missing header descriptor
         if(error == 0x0b) header[4] ^= 0xff; // mismatched ID with a valid checksum
         header[1] = (byte)(sector ^ track ^ header[4] ^ header[5]);
         if(error == 0x09) header[1] ^= 0xff;
         int data = dataOffset(cylinder, sector);
         int start = data - DATA_START;
         // A no-SYNC entry suppresses both marks for this sector. The ROM
         // timeout depends on how long the head sees consecutive missing marks.
         if(error != 0x03) {
            Arrays.fill(raw, start, start + SYNC, (byte)0xff);
            Arrays.fill(raw, data - SYNC, data, (byte)0xff);
         }
         writeBlock(raw, start + SYNC, header);
         writeData(raw, data, image.read(track, sector), error);
         // The remaining $55 bytes form the variable-length gap before the next header.
      }
      return raw;
   }

   /** Encode one sector's payload, including the block ID, checksum and two off bytes. */
   public static byte[] encodeData(byte[] payload) {
      byte[] raw = new byte[DATA_LENGTH];
      writeData(raw, 0, payload, 1);
      return raw;
   }

   private static void writeData(byte[] raw, int pos, byte[] payload, int error) {
      if(payload.length != GcrDisk.SECTOR_SIZE)
         throw new IllegalArgumentException("Expected a 256-byte sector");
      byte[] block = new byte[260];
      if(error != 0x04) block[0] = 0x07; // data descriptor
      System.arraycopy(payload, 0, block, 1, payload.length);
      for(byte value : payload) block[257] ^= value;
      if(error == 0x05) block[257] ^= 0xff;
      writeBlock(raw, pos, block);
   }

   /** Unsigned disk ID bytes in BAM order, opposite their order on the track. */
   public record Header(int track, int sector, int id1, int id2) {}

   /** Decode a single-sided GCR header after its sync mark, or return null if invalid. */
   public static Header decodeHeader(byte[] gcr, int offset) {
      return decodeHeader(gcr, offset, null);
   }

   /** Validate the header using the mounted medium's logical track numbering. */
   public static Header decodeHeader(byte[] gcr, int offset, GcrDisk image) {
      byte[] block = readBlock(gcr, offset, HEADER_LENGTH);
      if(block == null || block[0] != 0x08 || block[6] != 0x0f || block[7] != 0x0f) return null;
      int track = block[3] & 255, sector = block[2] & 255;
      if(track < 1 || track > (image == null ? GcrDisk.MAX_CYLINDER : image.trackCount())) return null;
      int cylinder = image == null ? track : image.physicalTrack(track);
      if(sector >= GcrDisk.sectorsOnCylinder(cylinder)) return null;
      int id1 = block[5] & 255, id2 = block[4] & 255;
      if((block[1] & 255) != (track ^ sector ^ id1 ^ id2)) return null;
      return new Header(track, sector, id1, id2);
   }

   /** Decode one complete GCR data block at offset, returning null on malformed input. */
   public static byte[] decodeData(byte[] gcr, int offset) {
      byte[] block = readBlock(gcr, offset, DATA_LENGTH);
      // DOS ignores the values of the last two off bytes. Their GCR symbols must still be valid.
      if(block == null || block[0] != 0x07) return null;
      byte checksum = 0;
      for(int i = 1; i <= 256; i++) checksum ^= block[i];
      return checksum == block[257] ? Arrays.copyOfRange(block, 1, 257) : null;
   }

   private static byte[] readBlock(byte[] gcr, int offset, int length) {
      if(offset < 0 || offset > gcr.length - length) return null;
      byte[] block = new byte[length / 5 * 4];
      int pos = 0;
      while(pos < block.length) {
         long bits = 0;
         for(int i = 0; i < 5; i++) bits = (bits << 8) | (gcr[offset++] & 255);
         for(int shift = 30; shift >= 0; shift -= 10) {
            int pair = (int)(bits >>> shift);
            int high = NIBBLE[(pair >>> 5) & 31];
            int low = NIBBLE[pair & 31];
            if(high < 0 || low < 0) return null;
            block[pos++] = (byte)((high << 4) | low);
         }
      }
      return block;
   }

   /** Pack groups of four bytes as eight 5-bit symbols. */
   private static void writeBlock(byte[] raw, int pos, byte[] block) {
      for(int offset = 0; offset < block.length; offset += 4) {
         long bits = 0;
         for(int i = offset; i < offset + 4; i++) {
            int b = block[i] & 255;
            bits = (bits << 10) | (GCR[b >>> 4] << 5) | GCR[b & 15];
         }
         for(int shift = 32; shift >= 0; shift -= 8)
            raw[pos++] = (byte)(bits >>> shift);
      }
   }
}
