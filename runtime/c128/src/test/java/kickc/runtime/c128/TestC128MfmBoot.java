package kickc.runtime.c128;

import kickass.KickAssembler65CE02;
import kickc.runtime.diskdrive.c1571.C1571;
import kickc.runtime.diskdrive.c1571.C1571Roms;
import kickc.runtime.diskdrive.c1581.C1581;
import kickc.runtime.diskdrive.c1581.C1581Roms;
import kickc.runtime.diskdrive.image.D81Image;
import kickc.runtime.diskdrive.image.MfmImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC128MfmBoot {
   @Test void assembledLoaderMatchesPackagedProgram(@TempDir Path temp) throws IOException {
      Path module = Files.isDirectory(Path.of("runtime", "c128")) ? Path.of("runtime", "c128") : Path.of("");
      for(String name : new String[]{"cpm-mfm", "cpm-d81", "cpm-d81-usr"}) {
         Path source = module.resolve("src/main/asm/" + name + ".asm").toAbsolutePath();
         Path program = temp.resolve(name + ".prg");
         assertEquals(0, KickAssembler65CE02.main2(new String[]{source.toString(), "-o", program.toString(),
               "-symbolfiledir", temp.toString()}));
         try(var binary = CpmBootLoader.class.getResourceAsStream(name + ".prg")) {
            assertNotNull(binary);
            assertArrayEquals(Files.readAllBytes(program), binary.readAllBytes(), name);
         }
      }
   }

   @Test void ordinaryDataDiskIsNotABootDisk() {
      var machine = new InProcessC128Runtime(new C128Roms(new byte[16384], new byte[16384], new byte[16384], new byte[8192]));
      var drive = new C1571(new byte[32768]);
      drive.mount(MfmImage.blank());
      machine.attachDrive(drive);
      var error = assertThrows(IllegalArgumentException.class, machine::bootNative);
      assertTrue(error.getMessage().contains("--create-cpm-mfm"));
      assertFalse(drive.isDirty());
   }

   @Test void bootsOnDeviceEightAndReopensWithoutTheSourceD64(@TempDir Path temp) throws IOException {
      assumeTrue(C1571Roms.findDirectory() != null, "Install the 1571 ROM");
      roundTrip(temp, false);
   }

   @Test void bootsD81WithOnlyThe1581AndReopensTheSavedFile(@TempDir Path temp) throws IOException {
      assumeTrue(C1581Roms.findDirectory() != null, "Install the 1581 ROM");
      roundTrip(temp, true);
   }

   private static void roundTrip(Path temp, boolean d81) throws IOException {
      String system = System.getProperty("kickc.c128.cpm", System.getenv("C128_CPM_DISK"));
      assumeTrue(system != null, "Set C128_CPM_DISK");
      Path disk = temp.resolve(d81 ? "system.d81" : "system.img");
      byte[] program = new byte[256];
      byte[] code = HexFormat.of().parseHex(
            "1140010e16cd0500" + // MAKE A:BOOTTEST.TXT
            "1180010e1acd0500" + // SET DMA
            "1140010e15cd0500" + // WRITE SEQUENTIAL
            "1140010e10cd0500" + // CLOSE
            "0e30cd0500c9");     // FLUSH and warm boot
      System.arraycopy(code, 0, program, 0, code.length);
      program[0x40] = 1;
      System.arraycopy("BOOTTESTTXT".getBytes(StandardCharsets.US_ASCII), 0, program, 0x41, 11);
      String data = "MFM BOOT DRIVE A";
      System.arraycopy(data.getBytes(StandardCharsets.US_ASCII), 0, program, 0x80, data.length());
      Path com = Files.write(temp.resolve("write.com"), program);
      var writer = start(d81, "--columns", "80", d81 ? "--create-cpm-d81" : "--create-cpm-mfm", system, "--cpm-native", disk.toString(),
            "--writable", "--com", com.toString());
      assertEquals(0x100, writer.getProgramCounter());
      assertTrue(writer.z80Active());
      assertFalse(writer.drive8().isWriteProtected());
      waitFor(writer, true, "A>", 1800);
      assertTrue(writer.drive8().isDirty());
      writer.flushDrives();
      assertTrue(Files.readString(disk, StandardCharsets.ISO_8859_1).contains(data));

      // Copy just the MFM file to a different directory and cold boot it in 40 columns.
      Path copy = Files.copy(disk, Files.createDirectory(temp.resolve("standalone")).resolve(d81 ? "boot.d81" : "boot.mfm"));
      var reader = start(d81, "--columns", "40", "--cpm-native", copy.toString());
      assertTrue(reader.drive8().isWriteProtected());
      waitFor(reader, false, "A>", 2500);
      // DIR B*.* keeps BOOTTEST in the visible half of the 80-column listing.
      for(var key : new int[][]{{2,2}, {4,1}, {2,1}, {7,4}, {3,4}, {6,1}, {5,4}, {6,1}, {0,1}}) {
         reader.setKey(key[0], key[1], true);
         reader.runFrames(6);
         reader.setKey(key[0], key[1], false);
         reader.runFrames(8);
      }
      waitFor(reader, false, "BOOTTEST", 1000);
      assertFalse(reader.drive8().isDirty());
      assertEquals(-1L, Files.mismatch(disk, copy));
   }

   private static InProcessC128Runtime start(boolean d81, String... args) throws IOException {
      var runner = new C128Runner();
      new CommandLine(runner).parseArgs(args);
      var machine = runner.create(Files.isDirectory(Path.of("roms")) ? Path.of("roms") : null);
      assertEquals(1, machine.drives().size());
      if(d81) {
         assertInstanceOf(C1581.class, machine.drive8());
         assertInstanceOf(D81Image.class, machine.drive8().mountedImage());
      } else {
         assertInstanceOf(C1571.class, machine.drive8());
         assertInstanceOf(MfmImage.class, machine.drive8().mountedImage());
      }
      return machine;
   }

   private static void waitFor(InProcessC128Runtime machine, boolean wide, String expected, int frames) {
      String screen = "";
      for(int f = 0; f < frames; f += 10) {
         assertEquals(CYCLE_BUDGET, machine.runFrames(10).stopReason());
         screen = String.join("\n", machine.screenRows(wide));
         assertFalse(screen.contains("CP/M Error") || screen.contains("BOOT ERROR"), screen);
         if(screen.contains(expected)) return;
      }
      fail(screen);
   }
}
