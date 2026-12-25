package kickc.runtime.c64;

import kickc.runtime.C64MemoryMap;
import kickc.runtime.diskdrive.c1571.C1571;
import kickc.runtime.diskdrive.c1571.C1571Roms;
import kickc.runtime.diskdrive.image.D71Image;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;

import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC64C1571 {
   @Test
   void basicSavesThroughThe1571InCompatibilityMode(@TempDir Path temp) throws IOException {
      Path dir = Files.isDirectory(Path.of("roms")) ? Path.of("roms") : Path.of("runtime", "c64", "roms");
      Path dos = C1571Roms.findDirectory();
      assumeTrue(dos != null && Files.isRegularFile(dir.resolve("kernal-901227-03.bin")),
            "Install the C64 and 1571 ROM sets");
      var machine = new InProcessC64Runtime(C64Roms.load(dir));
      var drive = new C1571(C1571Roms.load(dos));
      machine.attachDrive(drive);
      var disk = D71Image.blank("TEST", "KC");
      Path file = temp.resolve("basic.d71");
      disk.create(file);
      drive.mountWritable(disk, file);
      byte[] program = HexFormat.of().parseHex("010812080a009922524f554e445452495022000000");
      machine.autostart(program, null);
      byte[] save = "SAVE\"A\",8\r".getBytes(StandardCharsets.US_ASCII);
      System.arraycopy(save, 0, machine.getMemory(), 0x277, save.length);
      machine.getMemory()[0xc6] = (byte)save.length;
      assertEquals(CYCLE_BUDGET, machine.runFrames(350).stopReason());
      assertTrue(drive.isDirty(), () -> String.join("\n", C64MemoryMap.screenRows(machine.getMemory())));
      assertFalse(drive.doubleSpeed());
      drive.flush();
      var updated = D71Image.load(file);
      byte[] directory = updated.read(18, 1);
      assertEquals(0x82, directory[2] & 255);
      byte[] sector = updated.read(directory[3] & 255, directory[4] & 255);
      assertArrayEquals(program, Arrays.copyOfRange(sector, 2, 2 + program.length));
      assertArrayEquals(disk.read(53, 0), updated.read(53, 0));
   }
}
