package kickc.runtime.diskdrive.image;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static kickc.runtime.diskdrive.image.MfmImage.Geometry.*;
import static org.junit.jupiter.api.Assertions.*;

class TestMfmImage {
   @Test
   void detectsGeometryByExactByteCount() {
      assertEquals(IBM_8_SS, new MfmImage(new byte[163840]).geometry());
      assertEquals(IBM_8_DS, new MfmImage(new byte[327680]).geometry());
      assertEquals(IBM_9_SS, new MfmImage(new byte[184320]).geometry());
      assertEquals(IBM_9_DS, new MfmImage(new byte[368640]).geometry());
      assertEquals(KAYPRO_II, new MfmImage(new byte[204800]).geometry());
      assertEquals(KAYPRO_IV, new MfmImage(new byte[409600]).geometry());
      assertEquals(EPSON_MIXED, new MfmImage(new byte[408576]).geometry());
      for(int size : new int[]{0, 174848, 204799, 204801, 409601})
         assertThrows(IllegalArgumentException.class, () -> new MfmImage(new byte[size]));
   }

   @Test
   void filenameOrExplicitSelectionDisambiguatesRawSectorSizes(@TempDir Path temp) throws IOException {
      Path file = temp.resolve("work.OsBoRnE.MfM");
      var disk = MfmImage.blank(file);
      assertEquals(OSBORNE_DD, disk.geometry());
      assertEquals(1024, disk.sectorSize());
      assertEquals(5, disk.sectorsPerTrack());
      disk.create(file);
      assertEquals(OSBORNE_DD, MfmImage.load(file).geometry());
      assertEquals(KAYPRO_II, MfmImage.load(file, KAYPRO_II).geometry());
      assertFalse(disk.compatible(temp.resolve("other.img")));
      assertTrue(disk.compatible(file));
      assertThrows(IOException.class, () -> MfmImage.load(file, KAYPRO_IV));
      assertThrows(IOException.class, () -> disk.create(file));
      Path invalid = Files.write(temp.resolve("invalid.ibm8.img"), new byte[204800]);
      assertThrows(IOException.class, () -> MfmImage.load(invalid));
      Path oversize = Files.write(temp.resolve("large.img"), new byte[409601]);
      assertThrows(IOException.class, () -> MfmImage.load(oversize));
   }

   @Test
   void newMediaDefaultsToKayproIvWhileExistingDisksStillUseTheirSize(@TempDir Path temp) throws IOException {
      assertEquals(KAYPRO_IV, MfmImage.blank().geometry());
      assertEquals(KAYPRO_IV, MfmImage.blank(temp.resolve("new.img")).geometry());
      assertEquals(KAYPRO_IV, MfmImage.blank(temp.resolve("new.mfm")).geometry());
      var single = MfmImage.blank(temp.resolve("data.kaypro2.img"));
      assertEquals(KAYPRO_II, single.geometry());
      Path existing = temp.resolve("old.img");
      single.create(existing);
      assertEquals(KAYPRO_II, MfmImage.load(existing).geometry());
   }

   @Test
   void emptyDataDisksAndRecoveryCopiesReopenWithMatchingGeometry(@TempDir Path temp) throws IOException {
      for(var g : MfmImage.Geometry.values()) {
         var disk = MfmImage.blank(g);
         Path recovery = temp.resolve(disk.suggestedName());
         assertTrue(disk.compatible(recovery));
         disk.create(recovery);
         assertEquals(g, MfmImage.load(recovery).geometry());
         byte[] expected = new byte[g.byteLength()];
         Arrays.fill(expected, (byte)0xe5);
         assertArrayEquals(expected, Files.readAllBytes(recovery));
      }
   }

   @Test
   void kayproIvUsesNumberedRecordsAcrossHeadsAndWritesOnlyOneSector(@TempDir Path temp) throws IOException {
      byte[] raw = new byte[409600];
      raw[10 * 512] = 77;
      raw[20 * 512] = 99;
      Path file = Files.write(temp.resolve("work.img"), raw);
      var disk = new MfmImage(raw);
      raw[10 * 512] = 0;
      assertEquals(0, disk.headId(1));
      assertEquals(9, disk.sectorId(0, 0, 9));
      assertEquals(10, disk.sectorId(0, 1, 0));
      assertEquals(9, disk.sectorIndex(39, 1, 19));
      assertEquals(-1, disk.sectorIndex(0, 1, 0));
      assertEquals(99, disk.readPhysical(1, 0, 0)[0]);
      byte[] sector = disk.readPhysical(0, 1, 10);
      assertEquals(77, sector[0]);
      assertSame(disk, disk.withPhysical(0, 1, 10, sector));
      sector[0] = 55;
      var next = disk.withPhysical(0, 1, 10, sector);
      sector[0] = 44;
      assertTrue(disk.matches(file));
      assertFalse(next.matches(file));
      next.save(file);
      raw[10 * 512] = 55;
      assertArrayEquals(raw, Files.readAllBytes(file));
      assertEquals(77, disk.readPhysical(0, 1, 10)[0]);
      assertTrue(next.matches(file));
      assertFalse(disk.matches(file));
   }

   @Test
   void epsonMixedChangesGeometryAfterTheFirstHead() {
      byte[] raw = new byte[408576];
      raw[4095] = 1;
      raw[4096] = 2;
      raw[9216] = 3;
      raw[408575] = 4;
      var disk = new MfmImage(raw);
      assertEquals(1, disk.readPhysical(0, 0, 16)[255]);
      assertEquals(2, disk.readPhysical(0, 1, 1)[0]);
      assertEquals(3, disk.readPhysical(1, 0, 1)[0]);
      assertEquals(4, disk.readPhysical(39, 1, 10)[511]);
      assertEquals(-1, disk.sectorIndex(0, 1, 11));
      var edited = disk.withPhysical(0, 0, 16, new byte[256]);
      assertEquals(0, edited.readPhysical(0, 0, 16)[255]);
      assertEquals(2, edited.readPhysical(0, 1, 1)[0]);
      assertThrows(IllegalArgumentException.class, () -> disk.withPhysical(0, 0, 16, new byte[512]));
   }

   @Test
   void ibmSectorIdsRestartOnTheSecondHead() {
      var disk = MfmImage.blank(IBM_9_DS);
      assertEquals(1, disk.headId(1));
      assertEquals(1, disk.sectorId(0, 1, 0));
      assertEquals(8, disk.sectorIndex(39, 1, 9));
      for(int[] addr : new int[][]{{-1, 0, 1}, {40, 0, 1}, {0, 2, 1}, {0, 0, 0}, {0, 0, 10}})
         assertThrows(IllegalArgumentException.class, () -> disk.readPhysical(addr[0], addr[1], addr[2]));
      assertThrows(IllegalArgumentException.class, () -> disk.withPhysical(0, 0, 1, new byte[511]));
   }
}
