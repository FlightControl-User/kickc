package kickc.runtime.diskdrive.c1541;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class TestC1541Roms {
   @Test
   void loadsViceImageAndPrefersLocalDump(@TempDir Path directory) throws IOException {
      byte[] image = new byte[16384];
      image[0x3ffc] = 0x22;
      Files.write(directory.resolve("dos1541-325302-01+901229-05.bin"), image);
      assertArrayEquals(image, C1541Roms.load(directory));
      image[0x3ffc] = 0x33;
      Files.write(directory.resolve("dos1541.rom"), image);
      assertArrayEquals(image, C1541Roms.load(directory));
   }

   @Test
   void assemblesChipsInAddressOrder(@TempDir Path directory) throws IOException {
      byte[] image = new byte[16384];
      image[0] = 1;
      image[8191] = 2;
      image[8192] = 3;
      image[16383] = 4;
      Files.write(directory.resolve("325302-01.bin"), Arrays.copyOfRange(image, 0, 8192));
      Files.write(directory.resolve("901229-05.bin"), Arrays.copyOfRange(image, 8192, 16384));
      assertArrayEquals(image, C1541Roms.load(directory));
   }

   @Test
   void rejectsIncompleteOrWrongSizedFirmware(@TempDir Path directory) throws IOException {
      assertThrows(IOException.class, () -> C1541Roms.load(directory));
      Files.write(directory.resolve("325302-01.bin"), new byte[8192]);
      assertThrows(IOException.class, () -> C1541Roms.load(directory));
      Files.write(directory.resolve("901229-05.bin"), new byte[8191]);
      assertThrows(IOException.class, () -> C1541Roms.load(directory));
      Files.write(directory.resolve("dos1541.rom"), new byte[16386]);
      assertThrows(IOException.class, () -> C1541Roms.load(directory));
   }
}
