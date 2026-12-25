package kickc.runtime.c128;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class TestCpmDisk {
   private static byte[] blank() {
      byte[] image = new byte[174848];
      Arrays.fill(image, (byte)0xe5);
      image[0] = 'C';
      image[1] = 'B';
      image[2] = 'M';
      return image;
   }

   @Test
   void validatesBootSectorAndAllFourTrackZones(@TempDir Path temp) throws IOException {
      assertThrows(IllegalArgumentException.class, () -> new CpmDisk(new byte[174847]));
      assertThrows(IllegalArgumentException.class, () -> new CpmDisk(new byte[174848]));
      byte[] image = blank();
      image[174847] = 77;
      Path path = Files.write(temp.resolve("system.d64"), image);
      var disk = CpmDisk.load(path);
      assertEquals(77, disk.read(35, 16)[255]);
      assertThrows(IllegalArgumentException.class, () -> disk.read(0, 0));
      assertThrows(IllegalArgumentException.class, () -> disk.read(36, 0));
      assertThrows(IllegalArgumentException.class, () -> disk.read(1, -1));
      assertThrows(IllegalArgumentException.class, () -> disk.write(1, 0, new byte[255]));
      for(int[] zone : new int[][]{{17, 21}, {18, 19}, {24, 19}, {25, 18}, {30, 18}, {31, 17}, {35, 17}}) {
         assertEquals(256, disk.read(zone[0], zone[1] - 1).length);
         assertThrows(IllegalArgumentException.class, () -> disk.write(zone[0], zone[1], new byte[256]));
      }
      disk.write(35, 16, new byte[256]);
      assertArrayEquals(image, Files.readAllBytes(path));
   }

   @Test
   void sectorsAreDetachedAndForkWritesAreIndependent() {
      byte[] image = blank();
      var disk = new CpmDisk(image);
      image[0] = 0;
      byte[] data = disk.read(1, 0);
      assertEquals('C', data[0]);
      var fork = disk.fork();
      data[0] = 17;
      fork.write(1, 0, data);
      data[0] = 42;
      assertEquals(17, fork.read(1, 0)[0]);
      assertEquals('C', disk.read(1, 0)[0]);
      disk.install("new", new byte[]{1, 2, 3});
      assertEquals(0xe5, fork.read(1, 10)[0] & 255);
      assertEquals(0xe5, fork.read(1, 8)[0] & 255);
   }

   @Test
   void firstFileUsesSkewedSectorsAndPadsTheLastRecord() {
      var disk = new CpmDisk(blank());
      byte[] program = new byte[257];
      program[0] = 17;
      program[256] = 42;
      disk.install("test.com", program);
      byte[] directory = disk.read(1, 10);
      assertEquals(0, directory[0]);
      assertEquals("TEST    COM", new String(directory, 1, 11, StandardCharsets.US_ASCII));
      assertEquals(3, directory[15]);
      assertEquals(2, directory[16]);
      assertEquals(0, directory[17]);
      assertEquals(17, disk.read(1, 8)[0]);
      assertEquals(42, disk.read(1, 13)[0]);
      assertEquals(0x1a, disk.read(1, 13)[1]);
      directory[9] |= (byte)0x80; // Read-only attribute.
      disk.write(1, 10, directory);
      assertThrows(IllegalArgumentException.class, () -> disk.install("TEST", program));
      assertThrows(IllegalArgumentException.class, () -> disk.install("../test", program));
      assertThrows(IllegalArgumentException.class, () -> disk.install("toolong99.com", program));
      assertThrows(IllegalArgumentException.class, () -> disk.install("test.sys", program));
   }

   @Test
   void extentsUseSixteenOneKiBBlocksAndContinueOnTheNextTrack() {
      var disk = new CpmDisk(blank());
      byte[] program = new byte[16384 + 129];
      program[16383] = 71;
      program[16384] = 72;
      disk.install("z80", program);
      byte[] directory = disk.read(1, 10);
      assertEquals(0, directory[12]);
      assertEquals(128, directory[15] & 255);
      for(int i = 0; i < 16; i++) assertEquals(i + 2, directory[16 + i]);
      assertEquals(1, directory[44]);
      assertEquals(2, directory[47]);
      assertEquals(18, directory[48]);
      assertEquals(71, disk.read(4, 8)[255]);
      assertEquals(72, disk.read(4, 13)[0]);
   }

   @Test
   void respectsOtherUsersAndChecksAvailableSpaceBeforeWriting() {
      var disk = new CpmDisk(blank());
      byte[] directory = disk.read(1, 10);
      // Simulate an existing system disk with blocks 2 through 166 allocated.
      byte[] next = disk.read(1, 15);
      for(int block = 2; block <= 166; block++) {
         int entry = (block - 2) / 16;
         byte[] sector = entry < 8 ? directory : next;
         int offset = (entry % 8) * 32;
         if((block - 2) % 16 == 0) {
            Arrays.fill(sector, offset, offset + 32, (byte)0);
            sector[offset] = 7;
         }
         sector[offset + 16 + (block - 2) % 16] = (byte)block;
      }
      disk.write(1, 10, directory);
      disk.write(1, 15, next);
      assertThrows(IllegalArgumentException.class, () -> disk.install("tooBig", new byte[3073]));
      assertArrayEquals(next, disk.read(1, 15));
      assertEquals(0xe5, disk.read(35, 8)[0] & 255);
      disk.install("fits", new byte[]{55});
      assertEquals(167, disk.read(1, 15)[3 * 32 + 16] & 255);
      assertEquals(55, disk.read(35, 8)[0]);
   }
}
