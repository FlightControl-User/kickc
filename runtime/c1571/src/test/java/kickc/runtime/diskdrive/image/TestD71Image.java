package kickc.runtime.diskdrive.image;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class TestD71Image {
   @Test
   void blankUsesBothAllocationMapsAndReservesTrack53() {
      var disk = D71Image.blank("TEST", "KC");
      byte[] bam = disk.read(18, 0), map = disk.read(53, 0);
      assertEquals(0x80, bam[3] & 255);
      assertEquals('K', bam[0xa2]);
      assertEquals('C', bam[0xa3]);
      int total = 0;
      for(int t = 36; t <= 70; t++) {
         int start = (t - 36) * 3;
         int free = bam[0xdd + t - 36] & 255;
         assertEquals(t == 53 ? 0 : D64Image.sectorsOnTrack(t - 35), free);
         for(int sector = 0; sector < 24; sector++)
            assertEquals(sector < free, (map[start + sector / 8] & (1 << (sector % 8))) != 0);
         total += free;
         if(t != 53) total += bam[(t - 35) * 4] & 255;
      }
      assertEquals(1328, total);
      assertEquals(0xff, disk.read(18, 1)[1] & 255);
   }

   @Test
   void bothSidesUsePhysicalDensityAndLogicalHeaderNumbers() {
      var disk = D71Image.blank("TEST", "KC");
      int sectors = 0;
      for(int track = 1; track <= 70; track++) {
         byte[] raw = GcrCodec.encodeTrack(disk, track);
         int cylinder = (track - 1) % 35 + 1;
         assertEquals(track, disk.logicalTrack(cylinder, (track - 1) / 35));
         assertEquals(cylinder, disk.physicalTrack(track));
         assertEquals(GcrCodec.trackLength(cylinder), raw.length);
         for(int s = 0; s < D71Image.sectorsOnTrack(track); s++) {
            assertEquals(sectors++, D71Image.sectorIndex(track, s));
            int data = GcrCodec.dataOffset(cylinder, s);
            assertEquals(new GcrCodec.Header(track, s, 'K', 'C'), GcrCodec.decodeHeader(raw, data - 24, disk));
            assertArrayEquals(disk.read(track, s), GcrCodec.decodeData(raw, data));
         }
      }
      assertEquals(1366, sectors);
      assertEquals(0, disk.logicalTrack(36, 0));
      assertEquals(0, disk.logicalTrack(1, 2));
   }

   @Test
   void writesLeaveTheOtherSideAndUnrelatedErrorsIntact(@TempDir Path temp) throws IOException {
      byte[] bytes = new byte[351062];
      Arrays.fill(bytes, 349696, bytes.length, (byte)5);
      Path file = temp.resolve("custom.d71");
      var disk = D71Image.load(Files.write(file, bytes));
      byte[] payload = new byte[256];
      payload[0] = 77;
      var next = disk.withSector(36, 0, payload).withTrack(70, new byte[17][256]);
      payload[0] = 0;
      assertEquals(0, disk.read(36, 0)[0]);
      assertEquals(77, next.read(36, 0)[0]);
      assertEquals(1, next.errorCode(36, 0));
      assertEquals(5, next.errorCode(1, 0));
      assertEquals(1, next.errorCode(70, 16));
      next.save(file);
      bytes[174848] = 77;
      bytes[349696 + 683] = 1;
      Arrays.fill(bytes, bytes.length - 17, bytes.length, (byte)1);
      assertArrayEquals(bytes, Files.readAllBytes(file));
      assertTrue(next.matches(file));
      assertFalse(disk.matches(file));
      assertThrows(IOException.class, () -> disk.create(file));
   }

   @Test
   void validatesAddressesAndGeometry(@TempDir Path temp) throws IOException {
      for(int size : new int[]{174848, 349695, 349697, 351061, 351063})
         assertThrows(IllegalArgumentException.class, () -> new D71Image(new byte[size]));
      Path file = Files.write(temp.resolve("oversize.d71"), new byte[351063]);
      assertThrows(IOException.class, () -> D71Image.load(file));
      var disk = new D71Image(new byte[D71Image.SIZE]);
      for(int[] address : new int[][]{{0, 0}, {36, 21}, {53, 19}, {60, 18}, {70, 17}, {71, 0}})
         assertThrows(IllegalArgumentException.class, () -> disk.read(address[0], address[1]));
      assertThrows(IllegalArgumentException.class, () -> disk.withSector(1, 0, new byte[257]));
   }
}
