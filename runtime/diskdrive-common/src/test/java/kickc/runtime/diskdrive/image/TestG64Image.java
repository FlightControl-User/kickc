package kickc.runtime.diskdrive.image;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class TestG64Image {
   /** Four slots with nonsequential data, a missing track and a speed map ahead of the tracks. */
   private static byte[] sample() {
      return HexFormat.of().parseHex(
            "4743522d31353431" + "00040020" +       // GCR-1541, version 0, four slots, maximum 8192
            "2e000000380000000000000031000000" +   // track offsets
            "030000002c0000000000000001000000" +   // speed zones or map offsets
            "1b80" +                               // 1.5 speed map, zones 0,1,2,3,2
            "0100ff" +                             // 1.0
            "04005500e1a500" +                     // 2.5 with one filler byte
            "05005254b5294b");                     // 1.5
   }

   @Test
   void readsPhysicalHalfTracksAndPerByteSpeedZones(@TempDir Path temp) throws IOException {
      var disk = G64Image.load(Files.write(temp.resolve("test.g64"), sample()));
      assertNull(disk.track(-1));
      assertNull(disk.track(1));
      assertEquals(1, disk.track(2).length());
      assertEquals(255, disk.track(2).byteAt(0));
      assertEquals(3, disk.track(2).speedZone(0));
      var half = disk.track(3);
      assertEquals(5, half.length());
      assertEquals(0x52, half.byteAt(0));
      assertEquals(0x4b, half.byteAt(4));
      int[] speeds = {0, 1, 2, 3, 2};
      for(int i = 0; i < speeds.length; i++) assertEquals(speeds[i], half.speedZone(i));
      assertNull(disk.track(4));
      assertEquals(4, disk.track(5).length());
      assertEquals(0xe1, disk.track(5).byteAt(2));
      assertEquals(1, disk.track(5).speedZone(3));
      assertNull(disk.track(6));
      assertThrows(IndexOutOfBoundsException.class, () -> half.byteAt(-1));
      assertThrows(IndexOutOfBoundsException.class, () -> half.speedZone(5));
      assertThrows(IndexOutOfBoundsException.class, () -> disk.track(2).byteAt(1));
      assertThrows(IndexOutOfBoundsException.class, () -> disk.track(5).speedZone(4));
   }

   @Test
   void isolatesSuppliedTrackAndSpeedBytes() {
      byte[] bytes = sample();
      var disk = new G64Image(bytes);
      Arrays.fill(bytes, (byte)0);
      assertEquals(0xb5, disk.track(3).byteAt(2));
      assertEquals(2, disk.track(3).speedZone(4));
   }

   @Test
   void newDiskHasThirtyFiveFormattedTracksAndEmptyHalfTracks(@TempDir Path temp) throws IOException {
      var source = D64Image.blank("TEST", "KC");
      var disk = G64Image.blank("TEST", "KC");
      Path path = temp.resolve("blank.g64");
      disk.create(path);
      assertThrows(IOException.class, () -> disk.create(path));
      var loaded = G64Image.load(path);
      for(int track = 1; track <= 35; track++) {
         var raw = loaded.track(track * 2);
         assertArrayEquals(GcrCodec.encodeTrack(source, track), raw.bytes());
         assertEquals(GcrCodec.speedZone(track), raw.speedZone(raw.length() - 1));
         assertNull(loaded.track(track * 2 + 1));
      }
      assertTrue(loaded.canWrite(85, 6250));
      assertFalse(loaded.canWrite(86, 6250));
   }

   @Test
   void editingChangesOnlyTheWrittenBytesAndPreservesEarlierSnapshots(@TempDir Path temp) throws IOException {
      byte[] expected = Arrays.copyOf(sample(), 80);
      Arrays.fill(expected, sample().length, expected.length, (byte)0xcd);
      Path path = Files.write(temp.resolve("custom.g64"), expected);
      var original = G64Image.load(path);
      byte[] raw = original.track(3).bytes();
      assertSame(original, original.withTrack(3, raw));
      raw[2] ^= 0x18;
      var edited = original.withTrack(3, raw);
      Arrays.fill(raw, (byte)0);
      assertEquals(0xb5, original.track(3).byteAt(2));
      assertTrue(original.matches(path));
      assertFalse(edited.matches(path));
      edited.save(path);
      expected[0x38 + 2 + 2] ^= 0x18;
      assertArrayEquals(expected, Files.readAllBytes(path));
      assertTrue(edited.matches(path));
      assertFalse(original.matches(path));
      assertFalse(edited.matches(Files.write(path, Arrays.copyOf(expected, expected.length + 1))));
   }

   @Test
   void separatesAliasedTrackDataWithoutMovingItsSpeedMap(@TempDir Path temp) throws IOException {
      var file = ByteBuffer.wrap(sample()).order(ByteOrder.LITTLE_ENDIAN);
      file.putInt(20, file.getInt(16)); // 2.0 and 1.5 share data, at different speeds
      var disk = new G64Image(file.array());
      byte[] raw = disk.track(3).bytes();
      raw[0] = 0;
      var edited = disk.withTrack(3, raw);
      assertEquals(0x52, edited.track(4).byteAt(0));
      assertEquals(0, edited.track(4).speedZone(3));
      assertEquals(3, edited.track(3).speedZone(3));
      assertArrayEquals(raw, edited.track(3).bytes());
      Path path = temp.resolve("shared.g64");
      edited.save(path);
      file.putInt(16, file.capacity()); // only the edited slot's offset should change
      byte[] output = Files.readAllBytes(path);
      assertArrayEquals(file.array(), Arrays.copyOf(output, file.capacity()));
      assertEquals(file.capacity() + 2 + raw.length, output.length);
      raw[0] = 1;
      edited.withTrack(3, raw).save(path);
      assertEquals(output.length, Files.size(path));
   }

   @Test
   void overlappingSpeedAndLengthFieldsSurviveAWrite() {
      var file = ByteBuffer.wrap(sample()).order(ByteOrder.LITTLE_ENDIAN);
      file.putInt(32, 0x38 + 2); // 1.5 uses its first two data bytes as a speed map
      file.putShort(0x2e, (short)4); // 1.0 overlaps 2.5's length and first byte
      var disk = new G64Image(file.array());
      var next = disk.withTrack(3, new byte[5]).withTrack(2, new byte[4]);
      assertArrayEquals(disk.track(5).bytes(), next.track(5).bytes());
      for(int i = 0; i < 5; i++)
         assertEquals(disk.track(3).speedZone(i), next.track(3).speedZone(i));
   }

   @Test
   void fillsOnlyAnEmptySlotAndUpdatesTheMaximumLengthWhenNeeded(@TempDir Path temp) throws IOException {
      var disk = new G64Image(sample());
      byte[] raw = new byte[8193];
      raw[8192] = 0x54;
      assertTrue(disk.canWrite(4, raw.length));
      var edited = disk.withNewTrack(4, raw, 2);
      assertNull(disk.track(4));
      Path path = temp.resolve("added.g64");
      edited.save(path);
      var reloaded = G64Image.load(path);
      assertArrayEquals(raw, reloaded.track(4).bytes());
      assertEquals(2, reloaded.track(4).speedZone(8192));
      var expected = ByteBuffer.wrap(sample()).order(ByteOrder.LITTLE_ENDIAN);
      expected.putShort(10, (short)raw.length).putInt(20, expected.capacity()).putInt(36, 2);
      assertArrayEquals(expected.array(), Arrays.copyOf(Files.readAllBytes(path), expected.capacity()));
      assertFalse(disk.canWrite(3, raw.length));
      assertFalse(disk.canWrite(4, 0));
      assertFalse(disk.canWrite(4, 65536));
      assertThrows(IllegalArgumentException.class, () -> disk.withTrack(3, raw));
      assertThrows(IllegalArgumentException.class, () -> disk.withTrack(4, raw));
      assertThrows(IllegalArgumentException.class, () -> disk.withNewTrack(3, raw, 2));
      assertThrows(IllegalArgumentException.class, () -> disk.withNewTrack(4, raw, 4));
      assertThrows(IllegalArgumentException.class, () -> disk.withNewTrack(6, raw, 0));
   }

   @Test
   void supportsWideOffsetsUnsignedLengthsAndLastHalfTrack() {
      int track = 0x10000, speed = track + 2 + 0xffff;
      var bytes = ByteBuffer.allocate(speed + 16384).order(ByteOrder.LITTLE_ENDIAN);
      bytes.put(sample(), 0, 9).put((byte)84).putShort((short)0xffff);
      bytes.putInt(12, track); // shared data, constant speed zero
      bytes.putInt(12 + 83 * 4, track).putInt(12 + (84 + 83) * 4, speed);
      bytes.putShort(track, (short)0xffff).put(speed - 1, (byte)0xa9).put(speed + 16383, (byte)0x0c);
      var disk = new G64Image(bytes.array());
      assertEquals(65535, disk.track(85).length());
      assertEquals(0xa9, disk.track(85).byteAt(65534));
      assertEquals(3, disk.track(85).speedZone(65534));
      assertEquals(0, disk.track(2).speedZone(65534));
      assertNull(disk.track(84));
      assertNull(disk.track(86));
   }

   @Test
   void rejectsMalformedHeadersAndTruncatedFiles(@TempDir Path temp) throws IOException {
      byte[] sample = sample();
      for(int length : new int[]{0, 11, 12, 43, sample.length - 1})
         assertThrows(IllegalArgumentException.class, () -> new G64Image(Arrays.copyOf(sample, length)));
      for(int[] field : new int[][]{{7, '0'}, {8, 1}, {9, 0}, {9, 85}, {11, 0}, {47, 33}, {46, 0}}) {
         byte[] broken = sample.clone();
         broken[field[0]] = (byte)field[1];
         assertThrows(IllegalArgumentException.class, () -> new G64Image(broken));
      }
      Path path = Files.write(temp.resolve("broken.g64"), new byte[12]);
      assertTrue(assertThrows(IOException.class, () -> G64Image.load(path)).getMessage().contains("broken.g64"));
   }

   @Test
   void rejectsOffsetsIntoTablesTruncatedBlocksAndUnsignedOverflow() {
      for(int offset : new int[]{4, 43, sample().length - 1, Integer.MAX_VALUE, Integer.MIN_VALUE, -1}) {
         // Track length needs two bytes. A five-byte track needs two speed bytes.
         for(int field : new int[]{12, 32}) {
            byte[] broken = ByteBuffer.wrap(sample()).order(ByteOrder.LITTLE_ENDIAN).putInt(field, offset).array();
            assertThrows(IllegalArgumentException.class, () -> new G64Image(broken));
         }
      }
   }
}
