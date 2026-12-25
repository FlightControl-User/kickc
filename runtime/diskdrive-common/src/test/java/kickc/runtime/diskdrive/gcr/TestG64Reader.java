package kickc.runtime.diskdrive.gcr;

import kickc.runtime.diskdrive.image.G64Image;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class TestG64Reader {
   /** One recorded track, with an optional speed map directly after the data. */
   private static byte[] image(int halfTrack, String hex, int zone, int... speeds) {
      byte[] raw = HexFormat.of().parseHex(hex);
      int offset = 12 + 84 * 8;
      var file = ByteBuffer.allocate(offset + 2 + raw.length + speeds.length).order(ByteOrder.LITTLE_ENDIAN);
      file.put("GCR-1541".getBytes(StandardCharsets.US_ASCII)).put((byte)0).put((byte)84).putShort((short)raw.length);
      int slot = 12 + 4 * (halfTrack - 2);
      file.putInt(slot, offset);
      file.putInt(slot + 84 * 4, speeds.length == 0 ? zone : offset + 2 + raw.length);
      file.position(offset).putShort((short)raw.length).put(raw);
      for(int speed : speeds) file.put((byte)speed);
      return file.array();
   }

   @Test
   void readsEveryBitAtItsRecordedSpeedAcrossTheIndex() {
      var disk = new G64Image(image(36, "a955de53", 0, 0xe4));
      var head = new G64Reader(disk, 36);
      for(int revolution = 0; revolution < 3; revolution++) {
         for(int pos = 0; pos < 4; pos++) {
            int duration = 26 + 2 * pos;
            int value = 0, bits = 0;
            for(int clock = 0; clock < duration; clock++) {
               int bit = head.tick();
               if(bit < 0) continue;
               assertEquals((bits * duration + 7) / 8, clock);
               value = value * 2 + bit;
               bits++;
            }
            assertEquals(8, bits);
            assertEquals(disk.track(36).byteAt(pos), value);
         }
      }
   }

   @Test
   void fullLengthTrackMakesOneTurnInExactlyTwoHundredThousandClocks() {
      // Deliberately long outer track. At the nominal speed 7800 bytes
      // would take 202800 clocks, but the spindle still turns at 300 RPM.
      var disk = new G64Image(image(2, "aa" + "55".repeat(7799), 3));
      var head = new G64Reader(disk, 2);
      for(int turn = 0; turn < 3; turn++) {
         int count = 0;
         for(int clock = 0; clock < 200_000; clock++) {
            int bit = head.tick();
            if(clock == 0) assertEquals(1, bit);
            if(bit >= 0) count++;
         }
         assertEquals(7800 * 8, count);
      }
   }

   @Test
   void firstWriteToAnEmptySlotAlignsWithRecordedCellsAtEveryDensity() {
      for(int zone = 0; zone < 4; zone++) {
         int length = 200_000 / (32 - 2 * zone);
         var disk = new G64Image(image(36, "55".repeat(length), zone));
         var recorded = new G64Reader(disk, 36);
         var empty = new G64Reader(disk, 37);
         for(int clock = 0; clock <= 200_000; clock++) {
            assertEquals(recorded.nextBit(length), empty.nextBit(length));
            recorded.tick();
            empty.tick();
         }
      }
   }

   @Test
   void steppingBetweenAlignedTracksKeepsTheBitClockAndPartialByte() {
      byte[] bytes = image(36, "a553de55", 0);
      var file = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
      int slot = 12 + 4 * (36 - 2);
      file.putInt(slot + 4, file.getInt(slot)); // 18.0 and 18.5 share one recording
      var disk = new G64Image(bytes);
      var stationary = new G64Reader(disk, 36);
      var stepping = new G64Reader(disk, 36);
      for(int clock = 0; clock < 256; clock++) {
         if(clock % 7 == 1) stepping.seek(36 + (clock / 7 + 1) % 2);
         assertEquals(stationary.tick(), stepping.tick(), "Clock " + clock);
      }
   }

   @Test
   void roundTripAcrossAnEmptyHalfTrackKeepsFractionalPhaseAfterCheckpoint() {
      var disk = new G64Image(image(36, "aa" + "55".repeat(7691), 3));
      var head = new G64Reader(disk, 36);
      for(int i = 0; i < 26; i++) head.tick();
      var reference = new G64Reader(head);
      for(int i = 0; i < 4; i++) {
         head.seek(37);
         for(int tick = 0; tick < 200_000; tick++) head.tick();
         head = new G64Reader(head);
         head.seek(36);
      }
      for(int i = 0; i < 52; i++) assertEquals(reference.tick(), head.tick());
   }

   @Test
   void seeksKeepAngularPositionAndMissingHalfTracksHaveNoData() {
      var disk = new G64Image(image(36, "aaaaaaaa55555555", 0));
      var head = new G64Reader(disk, 36);
      for(int i = 0; i < 128; i++) head.tick();
      head.seek(37);
      for(int i = 0; i < 200_000; i++) assertEquals(-1, head.tick());
      head.seek(36);
      assertEquals(0, head.tick()); // first bit of $55, halfway around
   }

   @Test
   void longUnrecordedRegionsVaryButCheckpointReplayIsExact() {
      var head = new G64Reader(new G64Image(image(36, "00".repeat(32), 0)), 36);
      for(int i = 0; i < 97; i++) head.tick();
      var replay = new G64Reader(head);
      int ones = 0;
      boolean different = false;
      int[] first = new int[1024];
      for(int i = 0; i < 2048; i++) {
         int bit = head.tick();
         assertEquals(bit, replay.tick());
         if(bit == 1) ones++;
         if(i < first.length) first[i] = bit;
         else if(first[i - first.length] != bit) different = true;
      }
      assertTrue(ones > 0 && different);
   }

}
