package kickc.runtime.c128;

import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.D81Image;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class TestCpmD81Files {
   private static byte[] data(int length) {
      byte[] bytes = new byte[length];
      new Random(length).nextBytes(bytes);
      return bytes;
   }

   private static CpmDisk source() {
      byte[] raw = new byte[D64Image.SIZE];
      Arrays.fill(raw, (byte)0xe5);
      raw[0] = 'C';
      raw[1] = 'B';
      raw[2] = 'M';
      var source = new CpmDisk(raw);
      source.install("CCP", data(3200));
      source.install("CPM+", data(25088));
      // Change both system extents from COM to SYS on the skewed D64.
      byte[] dir = source.read(1, 10);
      for(int i = 32; i < 96; i += 32) {
         dir[i + 9] = 'S';
         dir[i + 10] = 'Y';
         dir[i + 11] = 'S';
      }
      source.write(1, 10, dir);
      return source;
   }

   @Test
   void usesWordPointersAndOneExtentPerEntry(@TempDir Path temp) throws IOException {
      var source = source();
      source.install("TOOL", data(40960));
      var disk = CpmD81Files.convert(source);
      assertEquals(25088, CpmD81Files.systemLength(disk));
      byte[] dir = disk.read(1, 0);
      assertEquals("CPM+    SYS", new String(dir, 1, 11, StandardCharsets.US_ASCII));
      assertEquals(0, dir[12]);
      assertEquals(128, dir[15] & 255);
      assertEquals(1, dir[44]);
      assertEquals(68, dir[47]);
      for(int i = 0; i < 13; i++) {
         int pointer = (i / 8) * 32 + 16 + (i % 8) * 2;
         assertEquals(i + 2, dir[pointer]);
         assertEquals(0, dir[pointer + 1]);
      }
      assertEquals("CCP     COM", new String(dir, 65, 11, StandardCharsets.US_ASCII));
      assertEquals(25, dir[79]);
      assertEquals(15, dir[80]);
      assertEquals(16, dir[82]);
      assertEquals(2, dir[160 + 12]);
      assertEquals(64, dir[160 + 15]);

      Path file = temp.resolve("system.d81");
      disk.create(file);
      byte[] raw = Files.readAllBytes(file);
      assertArrayEquals(data(25088), Arrays.copyOfRange(raw, 4096, 4096 + 25088));
      assertArrayEquals(data(3200), Arrays.copyOfRange(raw, 15 * 2048, 15 * 2048 + 3200));
      assertArrayEquals(data(40960), Arrays.copyOfRange(raw, 17 * 2048, 17 * 2048 + 40960));
   }

   @Test
   void reservesOneSideForDosAndBootAndMarksTheDiskAllocated() {
      var disk = CpmD81Files.convert(source());
      assertEquals('D', disk.read(40, 0)[2]);
      assertEquals(40, disk.read(40, 1)[0]);
      assertEquals(2, disk.read(40, 1)[1]);
      assertEquals(255, disk.read(40, 2)[1] & 255);
      for(int sector = 1; sector <= 2; sector++)
         assertArrayEquals(new byte[240], Arrays.copyOfRange(disk.read(40, sector), 16, 256));
      assertEquals(255, disk.read(40, 3)[1] & 255);
      for(int sector = 4; sector < 20; sector++)
         assertArrayEquals(new byte[256], disk.read(40, sector));
      byte[] empty = new byte[256];
      Arrays.fill(empty, (byte)0xe5);
      assertArrayEquals(empty, disk.read(40, 20));
      assertArrayEquals(empty, disk.read(80, 35));
      // Only complete 2 KiB blocks are part of the 397-block allocation area.
      assertArrayEquals(new byte[256], disk.read(80, 36));
   }

   @Test
   void validatesBothBytesOfEachPointerAndRequiresTheSystemFiles() {
      var disk = CpmD81Files.convert(source());
      byte[] dir = disk.read(1, 0);
      dir[80] = (byte)396;
      dir[81] = 1;
      assertEquals(25088, CpmD81Files.systemLength(disk.withSector(1, 0, dir)));
      dir[80] = (byte)397;
      assertThrows(IllegalArgumentException.class, () -> CpmD81Files.systemLength(disk.withSector(1, 0, dir)));
      for(int[] edit : new int[][]{{0, 0xe5}, {16, 20}, {17, 1}, {44, 2}, {64, 0xe5}, {79, 0}, {80, 2}}) {
         byte[] broken = disk.read(1, 0);
         broken[edit[0]] = (byte)edit[1];
         assertThrows(IllegalArgumentException.class, () -> CpmD81Files.systemLength(disk.withSector(1, 0, broken)));
      }
   }
}
