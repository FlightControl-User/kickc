package kickc.runtime.diskdrive.image;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class TestD81Image {
   @Test
   void blankHasTwoAllocationMapsAndDirectoryOnTrack40() {
      var disk = D81Image.blank("demo", "81");
      byte[] header = disk.read(40, 0);
      assertArrayEquals(new byte[]{40, 3, 'D', 0}, Arrays.copyOf(header, 4));
      assertEquals("DEMO", new String(header, 4, 4, StandardCharsets.US_ASCII));
      assertEquals("81", new String(header, 22, 2, StandardCharsets.US_ASCII));
      assertEquals("3D", new String(header, 25, 2, StandardCharsets.US_ASCII));
      var bam = disk.read(40, 1);
      assertArrayEquals(new byte[]{40, 2, 'D', (byte)0xbb, '8', '1', (byte)0xc0}, Arrays.copyOf(bam, 7));
      assertEquals(36, bam[250]);
      assertEquals(0xf0, bam[251] & 255);
      assertEquals(40, disk.read(40, 2)[250]);
      assertEquals(255, disk.read(40, 3)[1] & 255);
   }

   @Test
   void physicalSectorsPairAdjacentBlocksOnBothHeads(@TempDir Path temp) throws IOException {
      var original = D81Image.blank("TEST", "KC");
      byte[] bytes = new byte[512];
      bytes[0] = 1;
      bytes[511] = 2;
      var next = original.withPhysical(79, 1, 10, bytes);
      assertEquals(1, next.read(80, 38)[0]);
      assertEquals(2, next.read(80, 39)[255]);
      assertArrayEquals(bytes, next.readPhysical(79, 1, 10));
      assertEquals(0, original.read(80, 38)[0]);
      assertSame(next, next.withPhysical(79, 1, 10, bytes));
      var file = temp.resolve("blank.d81");
      original.create(file);
      assertThrows(IOException.class, () -> original.create(file));
      assertFalse(next.matches(file));
      next.save(file);
      assertEquals(819200, Files.size(file));
      assertArrayEquals(bytes, D81Image.load(file).readPhysical(79, 1, 10));
      assertArrayEquals(original.read(40, 0), Arrays.copyOf(original.readPhysical(39, 0, 1), 256));
      assertThrows(IllegalArgumentException.class, () -> next.readPhysical(80, 0, 1));
      assertThrows(IllegalArgumentException.class, () -> next.readPhysical(0, 2, 1));
      assertThrows(IllegalArgumentException.class, () -> next.read(1, 40));
      Files.write(file, new byte[819199]);
      assertThrows(IOException.class, () -> D81Image.load(file));
      Files.write(file, new byte[819201]);
      assertThrows(IOException.class, () -> D81Image.load(file));
   }
}
