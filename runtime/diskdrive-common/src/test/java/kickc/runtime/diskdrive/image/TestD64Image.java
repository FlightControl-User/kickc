package kickc.runtime.diskdrive.image;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class TestD64Image {
   @Test
   void blankDiskReservesOnlyTheBamAndFirstDirectorySector(@TempDir Path temp) throws IOException {
      var disk = D64Image.blank("test", "kc");
      assertEquals(35, disk.trackCount());
      assertFalse(disk.hasErrorTable());
      assertEquals(1, disk.errorCode(35, 16));
      byte[] bam = disk.read(18, 0);
      assertEquals(18, bam[0]);
      assertEquals(1, bam[1]);
      assertEquals('A', bam[2]);
      assertEquals('T', bam[0x90]);
      assertEquals(0xa0, bam[0x94] & 255);
      assertEquals('K', bam[0xa2]);
      assertEquals('C', bam[0xa3]);
      int blocks = 0;
      for(int track = 1; track <= 35; track++) {
         int offset = 4 * track;
         int mask = (bam[offset + 1] & 255) | ((bam[offset + 2] & 255) << 8) | ((bam[offset + 3] & 255) << 16);
         assertEquals(Integer.bitCount(mask), bam[offset]);
         for(int sector = 0; sector < 24; sector++)
            assertEquals(sector < D64Image.sectorsOnTrack(track) && !(track == 18 && sector < 2),
                  (mask & (1 << sector)) != 0);
         if(track != 18) blocks += bam[offset];
      }
      assertEquals(664, blocks);
      byte[] empty = new byte[256];
      empty[1] = (byte)0xff;
      assertArrayEquals(empty, disk.read(18, 1));
      Path path = temp.resolve("blank.d64");
      disk.create(path);
      assertThrows(IOException.class, () -> D64Image.blank("OTHER", "01").create(path));
      assertTrue(disk.matches(path));
   }

   @Test
   void completeTracksAndOptionalStatusBytesRoundTripExactly(@TempDir Path temp) throws IOException {
      Path path = temp.resolve("extended.d64");
      for(int tracks = 35; tracks <= 42; tracks++) {
         int sectors = 683 + 17 * (tracks - 35);
         assertEquals(sectors - 1, D64Image.sectorIndex(tracks, 16));
         for(boolean table : new boolean[]{false, true}) {
            byte[] bytes = new byte[sectors * (table ? 257 : 256)];
            bytes[sectors * 256 - 1] = 77;
            if(table) {
               bytes[sectors * 256] = 5;
               bytes[bytes.length - 1] = (byte)0xfd;
            }
            var disk = D64Image.load(Files.write(path, bytes));
            assertEquals(tracks, disk.trackCount());
            assertEquals(table, disk.hasErrorTable());
            assertEquals(77, disk.read(tracks, 16)[255]);
            assertEquals(table ? 5 : 1, disk.errorCode(1, 0));
            assertEquals(table ? 0xfd : 1, disk.errorCode(tracks, 16));
            int outside = tracks + 1;
            assertThrows(IllegalArgumentException.class, () -> disk.read(outside, 0));
            assertThrows(IllegalArgumentException.class, () -> disk.errorCode(outside, 0));
            assertThrows(IllegalArgumentException.class, () -> disk.withSector(outside, 0, new byte[256]));
            disk.save(path);
            assertArrayEquals(bytes, Files.readAllBytes(path));
         }
      }
   }

   @Test
   void writingRepairsOnlyTheRewrittenSectorOrTrack(@TempDir Path temp) throws IOException {
      byte[] bytes = new byte[197376]; // 40 tracks and 768 status bytes
      Arrays.fill(bytes, 196608, bytes.length, (byte)5);
      var disk = new D64Image(bytes);
      var fixed = disk.withSector(40, 16, new byte[256]); // identical payload, damaged checksum
      assertEquals(5, disk.errorCode(40, 16));
      assertEquals(1, fixed.errorCode(40, 16));
      assertSame(fixed, fixed.withSector(40, 16, new byte[256]));
      assertEquals(5, fixed.errorCode(40, 15));
      byte[][] payload = new byte[17][256];
      payload[0][3] = 42;
      var formatted = fixed.withTrack(39, payload);
      int start = 768 - 2 * 17;
      bytes[start * 256 + 3] = 42;
      Arrays.fill(bytes, 196608 + start, 196608 + start + 17, (byte)1);
      bytes[bytes.length - 1] = 1;
      Path file = temp.resolve("written.d64");
      formatted.create(file);
      assertArrayEquals(bytes, Files.readAllBytes(file));
      assertFalse(disk.matches(file));
      assertTrue(formatted.matches(file));
   }

   @Test
   void readsPhysicalSectorsAcrossAllDensityZones(@TempDir Path temp) throws IOException {
      byte[] bytes = new byte[174848];
      for(int index = 0; index < 683; index++) {
         bytes[index * 256] = (byte)index;
         bytes[index * 256 + 255] = (byte)(index >>> 8);
      }
      var disk = D64Image.load(Files.write(temp.resolve("disk.d64"), bytes));
      int[][] sectors = {{1, 0, 0}, {17, 20, 356}, {18, 0, 357}, {24, 18, 489},
            {25, 0, 490}, {30, 17, 597}, {31, 0, 598}, {35, 16, 682}};
      for(int[] expected : sectors) {
         byte[] block = disk.read(expected[0], expected[1]);
         assertEquals(256, block.length);
         assertEquals(expected[2], (block[0] & 255) | ((block[255] & 255) << 8));
      }
   }

   @Test
   void mountedBytesAreIsolatedFromCallers() {
      byte[] bytes = new byte[174848];
      bytes[0] = 17;
      var disk = new D64Image(bytes);
      bytes[0] = 42;
      byte[] sector = disk.read(1, 0);
      assertEquals(17, sector[0]);
      sector[0] = 0;
      assertEquals(17, disk.read(1, 0)[0]);
   }

   @Test
   void rejectsInvalidAddressesAndImageSizes(@TempDir Path temp) throws IOException {
      var disk = new D64Image(new byte[174848]);
      for(int[] bad : new int[][]{{0, 0}, {36, 0}, {1, -1}, {1, 21}, {18, 19}, {25, 18}, {31, 17}})
         assertThrows(IllegalArgumentException.class, () -> disk.read(bad[0], bad[1]));
      for(int size : new int[]{174847, 174849, 175530, 175532, 196607, 197377, 205313, 206113, 206115})
         assertThrows(IllegalArgumentException.class, () -> new D64Image(new byte[size]));
      Path path = temp.resolve("extended.d64");
      Files.write(path, new byte[206115]);
      var error = assertThrows(IOException.class, () -> D64Image.load(path));
      assertTrue(error.getMessage().contains("extended.d64"));
      assertTrue(error.getMessage().contains("174848"));
   }
}
