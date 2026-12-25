package kickc.runtime.diskdrive.image;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HexFormat;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class TestGcrCodec {
   @Test
   void matchesViceG64ExampleForTrackOneSectorZero() {
      byte[] bytes = new byte[D64Image.SIZE];
      int bam = 17 * 21 * 256;
      bytes[bam + 0xa2] = bytes[bam + 0xa3] = 'X';
      byte[] track = GcrCodec.encodeTrack(new D64Image(bytes), 1);
      // VICE manual, G64 sample starting at file offset $02AE (after track length).
      byte[] prefix = HexFormat.of().parseHex("ffffffffff5254b5294b7a5e955555"
            + "555555555555555555ffffffffff55d4a5294a5294a5294a");
      assertArrayEquals(prefix, Arrays.copyOf(track, prefix.length));
      assertEquals(new GcrCodec.Header(1, 0, 'X', 'X'), GcrCodec.decodeHeader(prefix, 5));
   }

   @Test
   void decodesUnsignedDiskIdInBamOrder() {
      byte[] bytes = new byte[D64Image.SIZE];
      int bam = D64Image.sectorIndex(18, 0) * 256;
      bytes[bam + 0xa2] = (byte)0xd5;
      bytes[bam + 0xa3] = 0x31;
      var disk = new D64Image(bytes);
      byte[] track = GcrCodec.encodeTrack(disk, 18);
      assertEquals(new GcrCodec.Header(18, 0, 0xd5, 0x31), GcrCodec.decodeHeader(track, 5));
      assertArrayEquals(new byte[]{8, (byte)(18 ^ 0xd5 ^ 0x31), 0, 18, 0x31, (byte)0xd5, 15, 15},
            decode(track, 0, 8));
   }

   @Test
   void rejectsMalformedHeaders() {
      // Variations on the VICE sample, with valid GCR symbols except in the last case.
      for(String hex : new String[]{
            "55d4b5294b7a5e955555", // data block ID
            "5254a5294b7a5e955555", // wrong XOR
            "5254a5294a7a5e955555", // track 0
            "5265b52a5b7a5e955555", // track 43
            "5254b5cd727a5e955555", // track 18 sector 19
            "5254b5294b7a5e952955", // first off byte $00
            "5254b5294b7a5e95554a", // second off byte $00
            "5254b5294b005e955555"}) // invalid GCR symbol
         assertNull(GcrCodec.decodeHeader(HexFormat.of().parseHex(hex), 0), hex);
      byte[] header = HexFormat.of().parseHex("5254b5294b7a5e955555");
      assertNull(GcrCodec.decodeHeader(header, -1));
      assertNull(GcrCodec.decodeHeader(header, 1));
      assertNull(GcrCodec.decodeHeader(header, Integer.MAX_VALUE));
      assertNull(GcrCodec.decodeHeader(Arrays.copyOf(header, 9), 0));
   }

   @Test
   void everySectorDecodesWithItsAddressDiskIdAndChecksums() {
      byte[] bytes = new byte[205312]; // 42 tracks
      new Random(1541).nextBytes(bytes);
      int bam = 17 * 21 * 256;
      bytes[bam + 0xa2] = 'K';
      bytes[bam + 0xa3] = 'C';
      var disk = new D64Image(bytes);
      int pos = 0;
      for(int track = 1; track <= 42; track++) {
         int zone = track <= 17 ? 3 : track <= 24 ? 2 : track <= 30 ? 1 : 0;
         assertEquals(zone, GcrCodec.speedZone(track));
         byte[] raw = GcrCodec.encodeTrack(disk, track);
         assertEquals(new int[]{6250, 6666, 7142, 7692}[zone], raw.length);
         assertEquals(raw.length, GcrCodec.trackLength(track));
         int offset = 0;
         for(int sector = 0; sector < D64Image.sectorsOnTrack(track); sector++) {
            byte[] header = decode(raw, offset, 8);
            assertEquals(new GcrCodec.Header(track, sector, 'K', 'C'), GcrCodec.decodeHeader(raw, offset + 5));
            assertArrayEquals(new byte[]{8, (byte)(track ^ sector ^ 'C' ^ 'K'),
                  (byte)sector, (byte)track, 'C', 'K', 15, 15}, header);
            offset += 5 + 10;
            for(int i = 0; i < 9; i++) assertEquals(0x55, raw[offset++]);
            byte[] data = decode(raw, offset, 260);
            assertEquals(7, data[0]);
            byte[] expected = Arrays.copyOfRange(bytes, pos, pos + 256);
            assertArrayEquals(expected, Arrays.copyOfRange(data, 1, 257));
            assertEquals(offset + 5, GcrCodec.dataOffset(track, sector));
            assertArrayEquals(expected, GcrCodec.decodeData(raw, offset + 5));
            assertArrayEquals(Arrays.copyOfRange(raw, offset + 5, offset + 330), GcrCodec.encodeData(expected));
            pos += 256;
            byte xor = 0;
            for(int i = 1; i <= 257; i++) xor ^= data[i];
            assertEquals(0, xor);
            assertEquals(0, data[258]);
            assertEquals(0, data[259]);
            offset += 5 + 325;
            int gap = offset;
            while(offset < raw.length && raw[offset] == 0x55) offset++;
            assertTrue(offset - gap >= 4);
         }
         assertEquals(raw.length, offset);
      }
      assertEquals(bytes.length, pos);
   }

   @Test
   void readErrorsAlterOnlyTheAffectedPhysicalFields() {
      byte[] bytes = new byte[175531];
      Arrays.fill(bytes, D64Image.SIZE, bytes.length, (byte)1);
      byte[] clean = GcrCodec.encodeTrack(new D64Image(bytes), 1);
      int[] errors = {2, 3, 4, 5, 9, 11, 6, 7, 8, 10, 15, 0xfd};
      for(int s = 0; s < errors.length; s++) bytes[D64Image.SIZE + s] = (byte)errors[s];
      var damaged = new D64Image(bytes);
      byte[] raw = GcrCodec.encodeTrack(damaged, 1);
      for(int s = 0; s < errors.length; s++) {
         int data = GcrCodec.dataOffset(1, s);
         int header = data - 5 - 9 - 10;
         int error = errors[s];
         for(int i = 1; i <= 5; i++) {
            assertEquals(error == 3 ? 0x55 : 0xff, raw[header - i] & 255);
            assertEquals(error == 3 ? 0x55 : 0xff, raw[data - i] & 255);
         }
         if(error == 2 || error == 9) {
            assertNull(GcrCodec.decodeHeader(raw, header));
            byte[] decoded = decode(raw, header - 5, 8);
            assertEquals(error == 9, decoded[0] == 8);
            assertEquals(error == 2, decoded[1] == (1 ^ s));
         } else if(error == 11) {
            var decoded = GcrCodec.decodeHeader(raw, header);
            assertNotNull(decoded);
            assertNotEquals(0, decoded.id1() | decoded.id2());
         } else {
            assertArrayEquals(Arrays.copyOfRange(clean, header, header + 10), Arrays.copyOfRange(raw, header, header + 10));
         }
         if(error == 4 || error == 5) {
            assertNull(GcrCodec.decodeData(raw, data));
            byte[] decoded = decode(raw, data - 5, 260);
            assertEquals(error == 5, decoded[0] == 7);
            assertEquals(error == 4, decoded[257] == 0);
         } else {
            assertArrayEquals(new byte[256], GcrCodec.decodeData(raw, data));
         }
      }
      var repaired = damaged.withSector(1, 3, new byte[256]);
      assertArrayEquals(new byte[256], GcrCodec.decodeData(GcrCodec.encodeTrack(repaired, 1), GcrCodec.dataOffset(1, 3)));
   }

   @Test
   void decodesKnownBlockAndChecksOffByteSymbolsButIgnoresTheirValues() {
      byte[] raw = HexFormat.of().parseHex("55d4a5294a" + "5294a5294a".repeat(64));
      byte[] zero = new byte[256];
      assertArrayEquals(raw, GcrCodec.encodeData(zero));
      byte[] payload = GcrCodec.decodeData(raw, 0);
      assertArrayEquals(zero, payload);
      payload[0] = 1;
      assertArrayEquals(zero, GcrCodec.decodeData(raw, 0));
      raw[323] = raw[324] = 0x55; // off bytes $0F, $0F
      assertArrayEquals(zero, GcrCodec.decodeData(raw, 0));
      raw[324] = 0; // illegal GCR symbol
      assertNull(GcrCodec.decodeData(raw, 0));
   }

   @Test
   void rejectsHeaderIdBadChecksumAndInvalidSymbols() {
      byte[] block = GcrCodec.encodeData(new byte[256]);
      block[0] = 0x52; // $08 instead of $07, all symbols still valid
      assertNull(GcrCodec.decodeData(block, 0));
      block[0] = 0x55;
      block[322] = (byte)0xb5; // encoded checksum $01
      assertNull(GcrCodec.decodeData(block, 0));
      block[322] = (byte)0xa5;
      block[123] = 0;
      assertNull(GcrCodec.decodeData(block, 0));
   }

   @Test
   void validatesLengthsOffsetsAndSectorBounds() {
      byte[] raw = GcrCodec.encodeData(new byte[256]);
      assertNull(GcrCodec.decodeData(Arrays.copyOf(raw, 324), 0));
      assertNull(GcrCodec.decodeData(raw, -1));
      assertNull(GcrCodec.decodeData(raw, 1));
      assertNull(GcrCodec.decodeData(raw, Integer.MAX_VALUE));
      assertThrows(IllegalArgumentException.class, () -> GcrCodec.encodeData(new byte[255]));
      assertThrows(IllegalArgumentException.class, () -> GcrCodec.encodeData(new byte[257]));
      assertThrows(IllegalArgumentException.class, () -> GcrCodec.trackLength(43));
      assertThrows(IllegalArgumentException.class, () -> GcrCodec.encodeTrack(new D64Image(new byte[D64Image.SIZE]), 36));
      assertThrows(IllegalArgumentException.class, () -> GcrCodec.dataOffset(1, -1));
      assertThrows(IllegalArgumentException.class, () -> GcrCodec.dataOffset(18, 19));
   }

   // Read five bits at a time across byte boundaries independently of the encoder.
   private static byte[] decode(byte[] raw, int offset, int count) {
      for(int i = 0; i < 5; i++) assertEquals(0xff, raw[offset++] & 255);
      byte[] block = new byte[count];
      int bit = offset * 8;
      for(int nibble = 0; nibble < count * 2; nibble++) {
         int symbol = 0;
         for(int i = 0; i < 5; i++, bit++)
            symbol = (symbol << 1) | ((raw[bit / 8] >> (7 - bit % 8)) & 1);
         int value = Character.digit("---------801-C45--23-F67-9AB-DE-".charAt(symbol), 16);
         if(value < 0) fail("Invalid GCR code " + symbol);
         block[nibble / 2] |= (byte)(value << (nibble % 2 == 0 ? 4 : 0));
      }
      return block;
   }
}
