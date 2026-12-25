package kickc.runtime.c128;

import kickc.runtime.diskdrive.c1571.C1571;
import kickc.runtime.diskdrive.c1571.C1571Roms;
import kickc.runtime.diskdrive.iec.IecDrive;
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

class TestC128C1571 {
   @Test
   void nativeSaveAndBurstLoadRunProgramFromSecondSide(@TempDir Path temp) throws IOException {
      Path dir = Files.isDirectory(Path.of("roms")) ? Path.of("roms") : Path.of("runtime", "c128", "roms");
      Path dos = C1571Roms.findDirectory();
      assumeTrue(dos != null && Files.isRegularFile(dir.resolve("kernal-318020-05.bin")),
            "Install the C128 and 1571 ROM sets");
      // Leave directory space on side zero but force DOS to allocate the file on side one.
      var disk = D71Image.blank("TEST", "KC");
      byte[] bam = disk.read(18, 0);
      for(int t = 1; t <= 35; t++)
         if(t != 18) Arrays.fill(bam, 4 * t, 4 * t + 4, (byte)0);
      disk = disk.withSector(18, 0, bam);
      Path file = temp.resolve("second.d71");
      disk.create(file);
      var writer = new InProcessC128Runtime(C128Roms.load(dir));
      var unit = new C1571(C1571Roms.load(dos));
      writer.attachDrive(unit);
      unit.mountWritable(disk, file);
      writer.powerOn();
      var hex = HexFormat.of();
      byte[] program = hex.parseHex("011c121c0a009922524f554e445452495022000000"); // 10 PRINT"ROUNDTRIP"
      writer.autostart(program, null);
      byte[] save = "SAVE\"A\",8\r".getBytes(StandardCharsets.US_ASCII);
      System.arraycopy(save, 0, writer.getMemory(), 0x34a, save.length);
      writer.getMemory()[0xd0] = (byte)save.length;
      assertEquals(CYCLE_BUDGET, writer.runFrames(350).stopReason());
      assertTrue(unit.isDirty(), () -> String.join("\n", writer.screenRows(false)));
      unit.flush();
      var saved = D71Image.load(file);
      byte[] entry = saved.read(18, 1);
      assertEquals(0x82, entry[2] & 255);
      assertTrue(entry[3] > 35);
      byte[] sector = saved.read(entry[3], entry[4]);
      assertArrayEquals(program, Arrays.copyOfRange(sector, 2, 2 + program.length));

      var machine = new InProcessC128Runtime(C128Roms.load(dir));
      var drive = new C1571(C1571Roms.load(dos));
      machine.attachDrive(drive);
      drive.mount(saved);
      machine.powerOn();
      machine.autostart(hex.parseHex("011c0c1c0a00932241222c38000000"), null); // 10 LOAD"A",8
      int edges = 0;
      boolean previous = false, upper = false;
      String screen = "";
      for(int i = 0; i < 5_000_000; i++) {
         machine.tick();
         boolean low = (drive.serialOutputs() & IecDrive.SRQ) != 0;
         if(low && !previous) edges++;
         previous = low;
         upper |= drive.side() == 1;
         if(i % 20000 == 0) {
            screen = String.join("\n", machine.screenRows(false));
            if(screen.contains("roundtrip")) break;
         }
      }
      assertTrue(screen.contains("roundtrip"), screen);
      assertTrue(upper);
      assertTrue(edges >= program.length * 8, "Expected the 1571 to clock program bits on SRQ");
      assertArrayEquals(Arrays.copyOfRange(program, 2, program.length),
            Arrays.copyOfRange(machine.getMemory(), 0x1c01, 0x1c01 + program.length - 2));
   }
}
