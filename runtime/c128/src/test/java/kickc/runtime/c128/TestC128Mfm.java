package kickc.runtime.c128;

import kickc.runtime.diskdrive.c1541.C1541;
import kickc.runtime.diskdrive.c1541.C1541Roms;
import kickc.runtime.diskdrive.c1571.C1571;
import kickc.runtime.diskdrive.c1571.C1571Roms;
import kickc.runtime.diskdrive.c1581.C1581;
import kickc.runtime.diskdrive.c1581.C1581Roms;
import kickc.runtime.diskdrive.iec.IecBus;
import kickc.runtime.diskdrive.image.MfmImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC128Mfm {
   private static final String NAME = "MFMTEST TXT";
   private static final String MESSAGE = "CP/M ON MFM THROUGH THE WD1770";

   @Test void commandWaitsForAllBoardsAndOnlyConfiguresTheWritable1571(@TempDir Path temp) throws IOException {
      assumeTrue(C1541Roms.findDirectory() != null && C1571Roms.findDirectory() != null
            && C1581Roms.findDirectory() != null, "Install the three drive ROMs");
      var rom = C1571Roms.load(C1571Roms.findDirectory());
      var writable = new C1571(rom, 9);
      var protectedDrive = new C1571(rom, 10);
      var disk = MfmImage.blank();
      var file = temp.resolve("data.img");
      disk.create(file);
      writable.mountWritable(disk, file);
      protectedDrive.mount(disk);
      assumeTrue(writable.needsMfmVerifyWorkaround(), "Requires the 310654-05 ROM");
      var bus = new IecBus(new C1541(C1541Roms.load(C1541Roms.findDirectory())));
      bus.attach(writable);
      bus.attach(protectedDrive);
      bus.attach(new C1581(C1581Roms.load(C1581Roms.findDirectory()), 11));
      IecStartup.prepareCpm(bus, 0);
      assertEquals(1, writable.peek(0x1b3)); // 310654-05 DOS verify flag
      assertEquals(0, protectedDrive.peek(0x1b3));
      assertEquals(0, bus.asserted());
      assertFalse(writable.isDirty());
   }

   /** Exercise both directions through the guest BDOS, BIOS, IEC bus and
    * original 1571 DOS. The second boot has no access to the first DMA buffer. */
   @Test void nativeCpmWritesAndReopensAFileOnDriveB(@TempDir Path temp) throws IOException {
      String system = System.getProperty("kickc.c128.cpm", System.getenv("C128_CPM_DISK"));
      assumeTrue(system != null && C1571Roms.findDirectory() != null, "Install the 1571 ROM and set C128_CPM_DISK");
      Path disk = temp.resolve("work.img");
      var writer = boot(system, disk, true);
      runTransient(writer);
      assertTrue(writer.drive(9).isDirty());
      assertFalse(writer.drive8().isDirty());
      writer.flushDrives();
      String saved = Files.readString(disk, StandardCharsets.ISO_8859_1);
      assertTrue(saved.contains(NAME));
      assertTrue(saved.contains(MESSAGE));

      var reader = boot(system, disk, false);
      String screen = runTransient(reader);
      assertTrue(screen.contains(MESSAGE), screen);
      assertFalse(reader.drive(9).isDirty());
   }

   private static InProcessC128Runtime boot(String system, Path disk, boolean write) throws IOException {
      byte[] program = new byte[256];
      byte[] code = HexFormat.of().parseHex(write
            ? "1140010e16cd0500"   // MAKE, FCB at $0140
            + "1180010e1acd0500"   // SET DMA to $0180
            + "1140010e15cd0500"   // WRITE SEQUENTIAL
            + "1140010e10cd0500"   // CLOSE
            + "0e30cd0500c9"       // FLUSH, warm boot
            : "1140010e0fcd0500"   // OPEN
            + "1180010e1acd0500"   // SET DMA to empty $0180
            + "1140010e14cd0500"   // READ SEQUENTIAL
            + "1180010e09cd0500c9"); // PRINT DMA, warm boot
      System.arraycopy(code, 0, program, 0, code.length);
      program[0x40] = 2; // B: on device 9
      System.arraycopy(NAME.getBytes(StandardCharsets.US_ASCII), 0, program, 0x41, NAME.length());
      if(write) System.arraycopy((MESSAGE + "$").getBytes(StandardCharsets.US_ASCII), 0, program, 0x80, MESSAGE.length() + 1);
      Path com = Files.write(disk.resolveSibling(write ? "write.com" : "read.com"), program);
      var runner = new C128Runner();
      new CommandLine(runner).parseArgs("--columns", "80", "--drive8-model", "1571", "--cpm-native", system,
            write ? "--new-disk9" : "--disk9", disk.toString(), "--com", com.toString());
      var machine = runner.create(Files.isDirectory(Path.of("roms")) ? Path.of("roms") : null);
      var unit = assertInstanceOf(C1571.class, machine.drive(9));
      assertEquals(!write, unit.isWriteProtected());
      assertEquals(MfmImage.Geometry.KAYPRO_IV, assertInstanceOf(MfmImage.class, unit.mountedImage()).geometry());
      return machine;
   }

   private static String runTransient(InProcessC128Runtime machine) {
      boolean selected = false;
      String screen = "";
      for(int frame = 0; frame < 1500; frame += 10) {
         machine.runFrames(10);
         screen = String.join("\n", machine.screenRows(true));
         if(!selected && screen.contains("KayPro IV")) {
            machine.setKey(0, 1, true); // RETURN accepts the BIOS format prompt.
            machine.runFrames(6);
            machine.setKey(0, 1, false);
            selected = true;
         }
         if(screen.contains("A>")) break;
      }
      assertTrue(selected && screen.contains("A>") && !screen.contains("CP/M Error"), screen);
      return screen;
   }
}
