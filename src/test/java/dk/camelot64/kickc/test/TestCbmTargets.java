package dk.camelot64.kickc.test;

import dk.camelot64.kickc.parser.CTargetPlatformParser;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import dk.camelot64.kickc.runtime.PrgLoader;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Check the assembled calls using the target's own .tgt file, without a ROM image. */
class TestCbmTargets extends TestPrograms {
   @ParameterizedTest
   @ValueSource(strings = {"c64", "c128", "vic20", "plus4", "mega65", "mega65_c64", "cx16",
         "pet2001", "pet3008", "pet3016", "pet3032", "pet3032b", "pet4016", "pet4032", "pet4032b",
         "pet8032", "pet8096", "pet8296", "superpet"})
   void nativeJumpTable(String name) throws IOException {
      Path source = Path.of("cbm-target.c");
      var platform = CTargetPlatformParser.parseTargetPlatformFile(name,
            Path.of(stdPlatformPath, name + ".tgt").toFile(), source, List.of(stdPlatformPath));
      testFile(null, new ArrayList<>(List.of(source)), null, null, null, true, platform);
      byte[] prg = Files.readAllBytes(getLinkArtifactFile("cbm-target", ".prg").toPath());
      String bytes = HexFormat.ofDelimiter(" ").formatHex(prg);

      boolean pet = name.startsWith("pet") || name.equals("superpet");
      boolean mega = name.equals("mega65");
      assertTrue(bytes.contains("20 e4 ff"), "GETIN");
      assertTrue(bytes.contains("20 d2 ff"), "CHROUT");
      if(pet) checkPet(name, prg);
      else assertTrue(bytes.contains("20 e1 ff"), "STOP");
      assertEquals(!pet, bytes.contains("20 ed ff"), "SCREEN");
      assertEquals(!pet, bytes.contains("18 20 c3 ff"), "CLC before CLOSE");
      assertEquals(!pet, bytes.contains("20 db ff"), "SETTIM");
      assertEquals(!pet, bytes.contains("20 de ff"), "RDTIM");
      assertEquals(name.equals("c128"), bytes.contains("20 68 ff"), "C128 SETBNK");
      assertEquals(mega, bytes.contains("20 6b ff"), "MEGA65 SETBNK");
      assertEquals(!pet && !mega, bytes.contains("20 f3 ff"), "IOBASE");
      assertTrue(bytes.contains(mega ? "20 ea ff 10" : "20 ea ff"), "ScanStopKey/BPL or UDTIM");
      if(name.equals("cx16")) {
         assertTrue(bytes.contains("20 5f ff"), "screen_mode");
         assertTrue(bytes.contains("20 62 ff"), "screen_set_charset");
      }
   }

   private static void checkPet(String name, byte[] prg) {
      boolean first = name.equals("pet2001");
      int stop = first ? 0xf32a : name.startsWith("pet3") ? 0xf301 : 0xf335;
      int width = name.startsWith("pet8") || name.equals("superpet") ? 80 : 40;
      var cpu = new InProcess6502Runtime();
      byte[] ram = cpu.getMemory();
      var image = PrgLoader.loadToMemory(prg, ram);
      assertEquals(first ? 0x400 : 0x401, image.startAddress());
      assertEquals(0x9e, ram[0x405] & 0xff, "BASIC SYS");
      int entry = 0;
      for(int i = 0x406; ram[i] != 0; i++) entry = entry * 10 + ram[i] - '0';
      // Only the expected ROM calls return. A wrong entry lands on BRK.
      for(int call : new int[]{stop, 0xffe4, 0xffd2, 0xffea}) ram[call] = 0x60;
      ram[first ? 0x20d : 0x9e] = 2;
      ram[0x300] = 0x20;
      ram[0x301] = (byte)entry;
      ram[0x302] = (byte)(entry >> 8);
      cpu.resetTo(0x300);
      var result = cpu.runUntilStop(1000);
      assertTrue(result.returnedTo(0x303), result::toString);
      assertEquals(25, ram[0x1800], "screen rows");
      assertEquals(width, ram[0x1801], "screen columns");
      assertEquals(1, ram[0x1803], "keyboard input pending");
      assertEquals(2, ram[first ? 0x20d : 0x9e], "key count after polling");
      assertEquals(width, ram[0x1804], "conio columns");
   }
}
