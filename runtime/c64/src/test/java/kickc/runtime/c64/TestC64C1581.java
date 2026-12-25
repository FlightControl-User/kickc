package kickc.runtime.c64;

import kickc.runtime.C64MemoryMap;
import kickc.runtime.diskdrive.c1581.C1581;
import kickc.runtime.diskdrive.c1581.C1581Roms;
import kickc.runtime.diskdrive.image.D81Image;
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

class TestC64C1581 {
   private static InProcessC64Runtime stockMachine() throws IOException {
      Path dir = Files.isDirectory(Path.of("roms")) ? Path.of("roms") : Path.of("runtime", "c64", "roms");
      Path driveDir = C1581Roms.findDirectory();
      assumeTrue(driveDir != null && Files.isRegularFile(dir.resolve("kernal-901227-03.bin")),
            "Install the C64 and 1581 ROM sets");
      var machine = new InProcessC64Runtime(C64Roms.load(dir));
      machine.attachDrive(new C1581(C1581Roms.load(driveDir)));
      return machine;
   }

   @Test
   void basicSavesClosedProgramToD81(@TempDir Path temp) throws IOException {
      var machine = stockMachine();
      var drive = machine.drive8();
      Path file = temp.resolve("program.d81");
      var disk = D81Image.blank("TEST", "81");
      disk.create(file);
      drive.mountWritable(disk, file);
      byte[] program = HexFormat.of().parseHex("010812080a009922524f554e445452495022000000");
      machine.autostart(program, null);
      byte[] save = "SAVE\"A\",8\r".getBytes(StandardCharsets.US_ASCII);
      System.arraycopy(save, 0, machine.getMemory(), 0x277, save.length);
      machine.getMemory()[0xc6] = (byte)save.length;
      // DOS 10 writes the track cache back after returning to the editor.
      assertEquals(CYCLE_BUDGET, machine.runFrames(250).stopReason());
      assertTrue(drive.isDirty());
      drive.flush();
      var saved = D81Image.load(file);
      byte[] directory = saved.read(40, 3);
      assertEquals(0x82, directory[2] & 255);
      assertEquals('A', directory[5]);
      byte[] first = saved.read(directory[3] & 255, directory[4] & 255);
      assertArrayEquals(program, Arrays.copyOfRange(first, 2, 2 + program.length));
   }

   @Test
   void basicLoadsProgramFromLastBlockOnSecondHead() throws IOException {
      var machine = stockMachine();
      var disk = D81Image.blank("TEST", "81");
      byte[] directory = disk.read(40, 3);
      directory[2] = (byte)0x82;
      directory[3] = 80;
      directory[4] = 39;
      directory[5] = 'A';
      Arrays.fill(directory, 6, 21, (byte)0xa0);
      directory[30] = 1;
      byte[] block = new byte[256];
      var hex = HexFormat.of();
      byte[] program = hex.parseHex("010812080a009922524f554e445452495022000000"); // 10 PRINT"ROUNDTRIP"
      block[1] = (byte)(program.length + 1);
      System.arraycopy(program, 0, block, 2, program.length);
      machine.drive8().mount(disk.withSector(40, 3, directory).withSector(80, 39, block));
      machine.autostart(hex.parseHex("01080c080a00932241222c38000000"), null); // 10 LOAD"A",8
      assertEquals(CYCLE_BUDGET, machine.runFrames(350).stopReason());
      String screen = String.join("\n", C64MemoryMap.screenRows(machine.getMemory()));
      assertTrue(screen.contains("roundtrip"), screen);
      assertArrayEquals(Arrays.copyOfRange(program, 2, program.length),
            Arrays.copyOfRange(machine.getMemory(), 0x0801, 0x0801 + program.length - 2));
   }
}
