package kickc.runtime.diskdrive.gcr;

import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.GcrCodec;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class TestGcrTrack {
   @Test
   void decodesWrappedHeadersAndDataAndPreservesPositionsOnWrite() {
      byte[] bytes = new byte[D64Image.SIZE];
      new Random(1541).nextBytes(bytes);
      var disk = new D64Image(bytes);
      for(int track : new int[]{1, 18, 25, 31}) {
         byte[] raw = GcrCodec.encodeTrack(disk, track);
         for(int split : new int[]{0, 4, 5, 9, 26, 29, 100, raw.length - 1}) {
            byte[] rotated = new byte[raw.length];
            System.arraycopy(raw, split, rotated, 0, raw.length - split);
            System.arraycopy(raw, 0, rotated, raw.length - split, split);
            var result = GcrTrack.decode(track, rotated);
            assertNotNull(result);
            for(int s = 0; s < D64Image.sectorsOnTrack(track); s++) {
               assertArrayEquals(disk.read(track, s), result.sectors()[s]);
               int offset = Math.floorMod(GcrCodec.dataOffset(track, s) - split, raw.length);
               assertEquals(s, result.track().sectorAt(offset));
            }
            var updated = result.track().withData(0, GcrCodec.encodeData(new byte[256]), 0);
            assertArrayEquals(new byte[256], GcrTrack.decode(track, updated.bytes()).sectors()[0]);
            assertArrayEquals(disk.read(track, 0), GcrTrack.decode(track, rotated).sectors()[0]);
         }
      }
   }

   @Test
   void rejectsCalibrationPatternsCorruptionDuplicateSectorsAndMixedIds() {
      var original = GcrCodec.encodeTrack(D64Image.blank("OLD", "AB"), 18);
      assertNull(GcrTrack.decode(19, original));
      byte[] raw = original.clone();
      Arrays.fill(raw, 0, raw.length / 2, (byte)0xff);
      Arrays.fill(raw, raw.length / 2, raw.length, (byte)0x55);
      assertNull(GcrTrack.decode(18, raw));
      raw = original.clone();
      raw[GcrCodec.dataOffset(18, 5)] = 0;
      assertNull(GcrTrack.decode(18, raw));
      raw = original.clone();
      System.arraycopy(original, 5, raw, original.length / 19 + 5, GcrCodec.HEADER_LENGTH);
      assertNull(GcrTrack.decode(18, raw));
      var other = GcrCodec.encodeTrack(D64Image.blank("NEW", "CD"), 18);
      System.arraycopy(other, 5, original, 5, GcrCodec.HEADER_LENGTH);
      assertNull(GcrTrack.decode(18, original));
   }
}
