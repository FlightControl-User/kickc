package kickc.runtime.c128;

import kickc.runtime.diskdrive.c1581.C1581;
import kickc.runtime.diskdrive.c1581.C1581Roms;
import kickc.runtime.diskdrive.image.D81Image;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC128C1581 {
   @Test
   void basicSevenListsD81DirectoryAndFreeSpace() throws IOException {
      Path dir = Files.isDirectory(Path.of("roms")) ? Path.of("roms") : Path.of("runtime", "c128", "roms");
      Path driveDir = C1581Roms.findDirectory();
      assumeTrue(driveDir != null && Files.isRegularFile(dir.resolve("kernal-318020-05.bin")),
            "Install the C128 and 1581 ROM sets");
      var machine = new InProcessC128Runtime(C128Roms.load(dir));
      var drive = new C1581(C1581Roms.load(driveDir));
      machine.attachDrive(drive);
      drive.mount(D81Image.blank("ARCHIVE", "81"));
      machine.powerOn();
      machine.autostart(HexFormat.of().parseHex("011c071c0a00ee000000"), null); // 10 DIRECTORY
      assertEquals(CYCLE_BUDGET, machine.runFrames(300).stopReason());
      String screen = String.join("\n", machine.screenRows(false));
      assertTrue(screen.contains("\"archive ") && screen.contains("81 3d"), screen);
      assertTrue(screen.contains("3160 blocks free."), screen);
   }
}
