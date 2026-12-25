package kickc.runtime.diskdrive.image;

import kickc.runtime.diskdrive.image.DosDisk.DosError;
import kickc.runtime.diskdrive.image.DosDisk.Format;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static org.junit.jupiter.api.Assertions.*;

class TestDosDisk {
   @TempDir Path temp;

   @Test void physicalGeometryAndBamLinks() {
      var d64 = DosDisk.blank(Format.D64, "SAMPLE", "01");
      assertEquals(683, Format.D64.blocks());
      assertEquals(664, d64.freeBlocks());
      assertArrayEquals(D64Image.blank("SAMPLE", "01").read(18, 0), d64.read(18, 0));

      var d80 = DosDisk.blank(Format.D80, "SAMPLE", "01");
      assertEquals(2083, Format.D80.blocks());
      assertEquals(2052, d80.freeBlocks());
      assertArrayEquals(new byte[]{38,0,67,0,0,0}, Arrays.copyOf(d80.read(39, 0), 6));
      assertArrayEquals(new byte[]{38,3,67,0,1,51}, Arrays.copyOf(d80.read(38, 0), 6));
      assertArrayEquals(new byte[]{39,1,67,0,51,78}, Arrays.copyOf(d80.read(38, 3), 6));
      assertEquals(27, d80.read(38, 0)[6 + 37 * 5]);
      assertEquals(0xf6, d80.read(38, 0)[7 + 37 * 5] & 255);

      var d82 = DosDisk.blank(Format.D82, "SAMPLE", "01");
      assertEquals(4166, Format.D82.blocks());
      assertEquals(4133, d82.freeBlocks());
      assertArrayEquals(new byte[]{38,9,67,0,101,(byte)151}, Arrays.copyOf(d82.read(38, 6), 6));
      assertArrayEquals(new byte[]{39,1,67,0,(byte)151,(byte)155}, Arrays.copyOf(d82.read(38, 9), 6));
      assertEquals(29, Format.D82.sectors(78));
      assertEquals(23, Format.D82.sectors(154));
      assertThrows(DosError.class, () -> d82.read(154, 23));
   }

   @ParameterizedTest @EnumSource(Format.class)
   void roundTripSpanningFilesAndDirectorySectors(Format format) throws Exception {
      var original = DosDisk.blank(format, "SAMPLE", "01");
      var disk = original;
      byte[] payload = new byte[508];
      for(int i = 0; i < payload.length; i++) payload[i] = (byte)i;
      for(int i = 0; i < 10; i++) disk = disk.save("PRG" + i, 2, payload, false);
      assertEquals(original.freeBlocks() - 20, disk.freeBlocks());
      assertEquals(0, original.count("*"));
      var path = temp.resolve("sample." + format);
      disk.create(path);
      assertEquals(format.blocks() * 256L, Files.size(path));
      disk = DosDisk.load(path);
      assertEquals(10, disk.count("PRG?"));
      assertArrayEquals(payload, disk.load("PRG9", 2));
      assertArrayEquals(payload, disk.load("P*", 2));
      // The first 32-byte record includes the load address, the last includes the final null link.
      assertEquals(32 * 12, disk.directory(0, "*", 0).length);
      assertTrue(new String(disk.directory(0, "*", 2), ISO_8859_1).contains("PRG9"));
      assertEquals(64, disk.directory(0, "*", 1).length);
      var renamed = disk.rename("NEW", "PRG1");
      assertEquals(63, assertThrows(DosError.class, () -> renamed.save("NEW", 2, payload, false)).code);
      var replaced = renamed.save("NEW", 2, new byte[]{42}, true).scratch("PRG*");
      assertArrayEquals(new byte[]{42}, replaced.load("NEW", 0));
      assertEquals(original.freeBlocks() - 1, replaced.freeBlocks());
      assertEquals(original.freeBlocks(), replaced.scratch("*").freeBlocks());
      assertTrue(disk.matches(path));
      assertFalse(replaced.matches(path));
   }

   @Test void secondSideAllocationAndDiskFullAreAtomic() {
      var disk = DosDisk.blank(Format.D82, "DOUBLE", "00");
      var bytes = new byte[4133 * 254];
      Arrays.fill(bytes, (byte)0xab);
      var full = disk.save("BOTH", 2, bytes, false);
      assertEquals(0, full.freeBlocks());
      assertArrayEquals(bytes, full.load("BOTH", 2));
      assertEquals(72, assertThrows(DosError.class, () -> full.save("NEXT", 1, new byte[1], false)).code);
      assertFalse(full.exists("NEXT"));
      assertEquals(4133, full.scratch("BOTH").freeBlocks());
   }

   @Test void invalidChainsReportErrorsInsteadOfLooping() {
      var disk = DosDisk.blank(Format.D80, "LOOP", "00").save("A", 2, new byte[1], false);
      byte[] bad = disk.read(38, 1);
      bad[0] = 38;
      bad[1] = 1;
      var loop = disk.withSector(38, 1, bad);
      assertEquals(71, assertThrows(DosError.class, () -> loop.load("A", 2)).code);
      bad[0] = 39;
      var badDir = disk.withSector(39, 1, bad);
      assertEquals(71, assertThrows(DosError.class, () -> badDir.count("*")).code);
   }
}
