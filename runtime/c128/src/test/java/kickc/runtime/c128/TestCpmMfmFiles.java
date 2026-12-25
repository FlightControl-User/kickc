package kickc.runtime.c128;

import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.MfmImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class TestCpmMfmFiles {
   private static byte[] data(int length) {
      byte[] bytes = new byte[length];
      new Random(length).nextBytes(bytes);
      return bytes;
   }

   private static CpmDisk source(int size) {
      byte[] raw = new byte[D64Image.SIZE];
      Arrays.fill(raw, (byte)0xe5);
      raw[0] = 'C';
      raw[1] = 'B';
      raw[2] = 'M';
      var source = new CpmDisk(raw);
      source.install("CCP", data(3200));
      source.install("CPM+", data(size));
      // install creates COM files. Rename the system extents on the skewed directory.
      byte[] dir = source.read(1, 10);
      for(int i = 32; i < dir.length && dir[i] == 0; i += 32) {
         dir[i + 9] = 'S';
         dir[i + 10] = (byte)('Y' | 0x80);
         dir[i + 11] = 'S';
      }
      source.write(1, 10, dir);
      return source;
   }

   @Test
   void repacksSystemFilesFirstPreservingUsersAndMultipleExtents(@TempDir Path temp) throws IOException {
      var source = source(25088);
      byte[] extra = data(40 * 1024);
      source.install("TOOL", extra);
      byte[] dir = source.read(1, 10);
      for(int i = 96; i < 192; i += 32) dir[i] = 4;
      // Files and directory extents can appear out of order.
      byte[] first = Arrays.copyOfRange(dir, 32, 64);
      System.arraycopy(dir, 64, dir, 32, 32);
      System.arraycopy(first, 0, dir, 64, 32);
      source.write(1, 10, dir);

      var image = CpmMfmFiles.convert(source);
      assertEquals(MfmImage.Geometry.KAYPRO_IV, image.geometry());
      assertEquals(25088, CpmMfmFiles.systemLength(image));
      assertArrayEquals(dir, source.read(1, 10));
      Path file = temp.resolve("system.kaypro4.img");
      image.create(file);
      byte[] raw = Files.readAllBytes(file);
      byte[] reserved = new byte[0x1400];
      Arrays.fill(reserved, (byte)0xe5);
      assertArrayEquals(reserved, Arrays.copyOf(raw, reserved.length));
      assertEquals("CPM+    S", new String(raw, 0x1401, 9, StandardCharsets.US_ASCII));
      assertEquals('Y' | 0x80, raw[0x140a] & 255);
      assertEquals(1, raw[0x140c]);
      assertEquals(68, raw[0x140f]);
      assertEquals(2, raw[0x1410]);
      assertEquals(14, raw[0x141c]);
      assertArrayEquals(data(25088), Arrays.copyOfRange(raw, 0x2400, 0x2400 + 25088));
      assertEquals("CCP     COM", new String(raw, 0x1421, 11, StandardCharsets.US_ASCII));
      assertEquals(15, raw[0x1430]);
      assertArrayEquals(data(3200), Arrays.copyOfRange(raw, 0x8c00, 0x8c00 + 3200));
      assertEquals(4, raw[0x1440]);
      assertEquals(1, raw[0x144c]);
      assertEquals(128, raw[0x144f] & 255);
      assertEquals(4, raw[0x1460]);
      assertEquals(2, raw[0x146c]);
      assertEquals(64, raw[0x146f]);
      assertArrayEquals(extra, Arrays.copyOfRange(raw, 0x9c00, 0x9c00 + extra.length));
   }

   @Test
   void acceptsOnlyWholeSystemPagesUpToTheLoaderLimit() {
      for(int size : new int[]{256, 16384, 16640, 32768})
         assertEquals(size, CpmMfmFiles.systemLength(CpmMfmFiles.convert(source(size))));
      for(int size : new int[]{128, 16512, 33024})
         assertThrows(IllegalArgumentException.class, () -> CpmMfmFiles.convert(source(size)));
   }

   @Test
   void rejectsMissingOrInvalidSourceExtents() {
      for(int[] edit : new int[][]{{0, 0xe5}, {32, 0xe5}, {44, 1}, {47, 129}, {48, 0}, {48, 2}, {48, 170}}) {
         var disk = source(25088);
         byte[] dir = disk.read(1, 10);
         dir[edit[0]] = (byte)edit[1];
         disk.write(1, 10, dir);
         assertThrows(IllegalArgumentException.class, () -> CpmMfmFiles.convert(disk));
      }
   }

   @Test
   void rejectsWrongGeometryFragmentedSystemOrUnusableCommandProcessor() {
      assertThrows(IllegalArgumentException.class, () -> CpmMfmFiles.systemLength(MfmImage.blank()));
      var disk = CpmMfmFiles.convert(source(25088));
      for(int[] edit : new int[][]{{0, 0xe5}, {16, 20}, {17, 21}, {32, 0xe5}, {47, 0}, {48, 197}, {48, 2}}) {
         byte[] dir = disk.readPhysical(0, 1, 10);
         dir[edit[0]] = (byte)edit[1];
         var damaged = disk.withPhysical(0, 1, 10, dir);
         assertThrows(IllegalArgumentException.class, () -> CpmMfmFiles.systemLength(damaged));
      }
   }
}
