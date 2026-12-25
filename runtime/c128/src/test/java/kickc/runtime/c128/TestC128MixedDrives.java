package kickc.runtime.c128;

import kickc.runtime.diskdrive.c1541.C1541Roms;
import kickc.runtime.diskdrive.c1571.C1571Roms;
import kickc.runtime.diskdrive.c1581.C1581Roms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;

import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC128MixedDrives {
   @Test
   void basicListsAllFourUnitsOnTheSameBus(@TempDir Path temp) throws IOException {
      Path roms = Files.isDirectory(Path.of("roms")) ? Path.of("roms") : Path.of("runtime", "c128", "roms");
      assumeTrue(Files.isRegularFile(roms.resolve("kernal-318020-05.bin")) &&
            C1541Roms.findDirectory() != null && C1571Roms.findDirectory() != null && C1581Roms.findDirectory() != null,
            "Install the C128 ROMs and all three drive ROMs");
      var runner = new C128Runner();
      new CommandLine(runner).parseArgs("--columns", "80",
            "--new-disk8", temp.resolve("a.d64").toString(), "--new-disk9", temp.resolve("b.d71").toString(),
            "--new-disk10", temp.resolve("c.d81").toString(), "--new-disk11", temp.resolve("d.g64").toString());
      var machine = runner.create(roms);
      // 10 DIRECTORY U8:DIRECTORY U9:DIRECTORY U10:DIRECTORY U11
      machine.autostart(HexFormat.of().parseHex("011c171c0a00ee55383aee55393aee5531303aee553131000000"), null);
      assertEquals(CYCLE_BUDGET, machine.runFrames(850).stopReason());
      String screen = String.join("\n", machine.screenRows(true));
      assertEquals(List.of("664", "1328", "3160", "664"),
            screen.lines().filter(line -> line.contains("blocks free."))
                  .map(line -> line.strip().split(" ")[0]).toList(), screen);
   }
}
