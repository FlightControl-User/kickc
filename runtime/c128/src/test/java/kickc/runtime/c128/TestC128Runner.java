package kickc.runtime.c128;

import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.G64Image;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class TestC128Runner {
   @Test
   void mfmConversionRejectsConflictsBeforeCreatingAnImage(@TempDir Path directory) throws IOException {
      for(String rom : new String[]{"basiclo", "basichi", "kernal"})
         Files.write(directory.resolve(rom + ".rom"), new byte[16384]);
      Files.write(directory.resolve("chargen.rom"), new byte[8192]);
      Files.write(directory.resolve("dos1571.rom"), new byte[32768]);
      // Minimal source directory at 1/10. The five 256-byte system pages
      // occupy blocks 2 and 3. CCP.COM starts in block 4.
      byte[] raw = new byte[D64Image.SIZE];
      Arrays.fill(raw, (byte)0xe5);
      System.arraycopy("CBM".getBytes(StandardCharsets.US_ASCII), 0, raw, 0, 3);
      int entry = D64Image.sectorIndex(1, 10) * D64Image.SECTOR_SIZE;
      int block = 2;
      for(String name : new String[]{"CPM+    SYS", "CCP     COM"}) {
         Arrays.fill(raw, entry, entry + 32, (byte)0);
         System.arraycopy(name.getBytes(StandardCharsets.US_ASCII), 0, raw, entry + 1, 11);
         raw[entry + 15] = (byte)(block == 2 ? 10 : 2);
         raw[entry + 16] = (byte)block++;
         if(block == 3) raw[entry + 17] = (byte)block++;
         entry += 32;
      }
      byte[] header = HexFormat.of().parseHex("fc01e00100fb2b0110010010");
      System.arraycopy(header, 0, raw, D64Image.sectorIndex(1, 8) * D64Image.SECTOR_SIZE, header.length);
      String source = Files.write(directory.resolve("system.d64"), raw).toString();
      var runner = new C128Runner();
      var cli = new CommandLine(runner);
      cli.parseArgs("--create-cpm-mfm", source);
      assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
      Path target = directory.resolve("boot.img");
      for(String[] conflict : new String[][]{{"--drive8-model", "1541"}, {"--drive8-model", "1581"},
            {"--disk8", source}, {"--new-disk8", target.toString()}}) {
         cli.parseArgs("--create-cpm-mfm", source, "--cpm-native", target.toString(), conflict[0], conflict[1]);
         assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
         assertFalse(Files.exists(target));
      }
      cli.parseArgs("--create-cpm-mfm", source, "--cpm-native", target.toString(), "--new-disk9", target.toString());
      assertThrows(IOException.class, () -> runner.create(directory));
      assertFalse(Files.exists(target));
      for(String name : new String[]{"boot.d71", "boot.epson.img", "boot.kaypro2.mfm"}) {
         Path invalid = directory.resolve(name);
         cli.parseArgs("--create-cpm-mfm", source, "--cpm-native", invalid.toString());
         assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
         assertFalse(Files.exists(invalid));
      }
      Files.writeString(target, "keep");
      cli.parseArgs("--create-cpm-mfm", source, "--cpm-native", target.toString(), "--drive-rom-dir", directory.toString());
      assertThrows(FileAlreadyExistsException.class, () -> runner.create(directory));
      assertEquals("keep", Files.readString(target));
   }

   @Test
   void driveSurvivesZ80PowerOn(@TempDir Path directory) throws IOException {
      for(String rom : new String[]{"basiclo", "basichi", "kernal", "dos1541"})
         Files.write(directory.resolve(rom + ".rom"), new byte[16384]);
      Files.write(directory.resolve("chargen.rom"), new byte[8192]);
      Path file = Files.write(directory.resolve("test.d64"), new byte[D64Image.SIZE]);
      var runner = new C128Runner();
      var cli = new CommandLine(runner);
      cli.parseArgs("--z80", "--disk8", file.toString(), "--drive-rom-dir", directory.toString());
      var machine = runner.create(directory);
      assertTrue(machine.z80Active());
      assertInstanceOf(D64Image.class, machine.drive8().mountedImage());

      cli.parseArgs("--cpm-native", file.toString(), "--drive-rom-dir", directory.toString(), "--writable", "--drive9");
      var boot = runner.create(directory);
      assertTrue(boot.z80Active());
      assertEquals(file.toRealPath(), boot.drive8().backingFile());
      assertFalse(boot.drive(9).hasDisk());
      assertNotSame(boot.drive8(), runner.create(directory).drive8());
      cli.parseArgs("--cpm-native", file.toString(), "--disk8", file.toString(), "--drive-rom-dir", directory.toString());
      assertThrows(IllegalArgumentException.class, () -> runner.create(directory));

      // GCR-1541 version 0 with one unformatted half-track.
      Path g64 = Files.write(directory.resolve("test.g64"), HexFormat.of().parseHex("4743522d313534310001f81e0000000000000000"));
      cli.parseArgs("--z80", "--disk8", g64.toString(), "--drive-rom-dir", directory.toString());
      var drive = runner.create(directory).drive8();
      assertInstanceOf(G64Image.class, drive.mountedImage());
      assertTrue(drive.isWriteProtected());

      Path blank = directory.resolve("new.G64");
      cli.parseArgs("--new-disk8", blank.toString(), "--drive-rom-dir", directory.toString());
      var fresh = runner.create(directory).drive8();
      assertFalse(fresh.isWriteProtected());
      var image = assertInstanceOf(G64Image.class, fresh.mountedImage());
      assertTrue(image.matches(blank));
      assertNotNull(image.track(36)); // directory track
      assertThrows(java.nio.file.FileAlreadyExistsException.class, () -> runner.create(directory));
      cli.parseArgs("--z80", "--disk8", blank.toString(), "--writable", "--drive-rom-dir", directory.toString());
      var remounted = runner.create(directory).drive8();
      assertFalse(remounted.isWriteProtected());
      assertInstanceOf(G64Image.class, remounted.mountedImage());

      cli.parseArgs("--drive-rom-dir", directory.toString(), "--drive9", "--disk10", blank.toString(),
            "--writable10", "--new-disk11", directory.resolve("eleven.d64").toString(), "--z80");
      var multi = runner.create(directory);
      assertTrue(multi.z80Active());
      assertNull(multi.drive8(), "A shared ROM directory must not add an extra drive");
      assertEquals(3, multi.drives().size());
      assertFalse(multi.drive(9).hasDisk());
      assertEquals(blank.toRealPath(), multi.drive(10).backingFile());
      assertFalse(multi.drive(11).isWriteProtected());
      assertInstanceOf(D64Image.class, multi.drive(11).mountedImage());
   }

   @Test
   void cpmAlreadyOccupiesDeviceEight() {
      var runner = new C128Runner();
      new CommandLine(runner).parseArgs("--cpm", "system.d64", "--drive8");
      var error = assertThrows(IllegalArgumentException.class, () -> runner.create(null));
      assertTrue(error.getMessage().contains("--cpm already uses device 8"));
      new CommandLine(runner).parseArgs("--cpm", "system.d64", "--disk8", "programs.d64");
      assertThrows(IllegalArgumentException.class, () -> runner.create(null));
      new CommandLine(runner).parseArgs("--cpm", "system.d64", "--disk8", "programs.g64");
      assertThrows(IllegalArgumentException.class, () -> runner.create(null));
      new CommandLine(runner).parseArgs("--cpm", "system.d64", "--drive10");
      assertThrows(IllegalArgumentException.class, () -> runner.create(null));
   }
}
