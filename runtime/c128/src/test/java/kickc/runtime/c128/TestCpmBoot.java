package kickc.runtime.c128;

import kickc.runtime.diskdrive.c1541.C1541;
import kickc.runtime.diskdrive.c1541.C1541Roms;
import kickc.runtime.diskdrive.image.D64Image;
import picocli.CommandLine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestCpmBoot {
   // LD C,9 / LD DE,$0109 / CALL 5 / RET / "Z80 TEST",CR,LF,"$"
   private static final byte[] PROGRAM = HexFormat.of().parseHex("0e09110901cd0500c95a383020544553540d0a24");

   @Test void nativeTransientWritesThroughBdosToADisposableDisk(@TempDir Path temp) throws IOException {
      String path = System.getProperty("kickc.c128.cpm", System.getenv("C128_CPM_DISK"));
      assumeTrue(path != null && C1541Roms.findDirectory() != null, "Install the 1541 ROM and set C128_CPM_DISK");
      Path copy = Files.copy(Path.of(path), temp.resolve("system.d64"));
      Path com = temp.resolve("write.com");
      byte[] program = new byte[256];
      byte[] code = HexFormat.of().parseHex(
            "1140010e16cd0500" + // MAKE file, FCB at $0140
            "1180010e1acd0500" + // DMA buffer at $0180
            "1140010e15cd0500" + // WRITE SEQUENTIAL
            "1140010e10cd0500" + // CLOSE
            "0e30cd0500c9");     // FLUSH, then RET to warm boot
      System.arraycopy(code, 0, program, 0, code.length);
      String name = "KICKIEC TXT";
      String data = "C128 WRITE VIA IEC TEST 451";
      System.arraycopy(name.getBytes(StandardCharsets.US_ASCII), 0, program, 0x41, name.length());
      System.arraycopy(data.getBytes(StandardCharsets.US_ASCII), 0, program, 0x80, data.length());
      Files.write(com, program);
      var runner = new C128Runner();
      new CommandLine(runner).parseArgs("--columns", "80", "--cpm-native", copy.toString(), "--writable", "--com", com.toString());
      var machine = runner.create(Files.isDirectory(Path.of("roms")) ? Path.of("roms") : null);
      assertTrue(machine.z80Active());
      assertEquals(0x100, machine.getProgramCounter());
      assertEquals(0x11, machine.peekZ80(0x100));
      machine.runFrames(2000);
      assertTrue(machine.drive8().isDirty(), () -> String.join("\n", machine.screenRows(true)));
      machine.flushDrives();
      String saved = Files.readString(copy, StandardCharsets.ISO_8859_1);
      assertTrue(saved.contains(name));
      assertTrue(saved.contains(data));
   }

   /** Exercise both directions of the real IEC path, including cold boot and
    * the CCP's directory reads. Never modify the supplied system disk. */
   @Test void nativeBootAndDirectoryUseThePhysicalDrive() throws IOException {
      String path = System.getProperty("kickc.c128.cpm", System.getenv("C128_CPM_DISK"));
      assumeTrue(path != null && C1541Roms.findDirectory() != null, "Install the 1541 ROM and set C128_CPM_DISK");
      var source = D64Image.load(Path.of(path));
      var runner = new C128Runner();
      new CommandLine(runner).parseArgs("--columns", "80", "--cpm-native", path);
      var machine = runner.create(Files.isDirectory(Path.of("roms")) ? Path.of("roms") : null);
      var drive = assertInstanceOf(C1541.class, machine.drive8());
      assertTrue(drive.isWriteProtected());
      String screen = "";
      boolean loadedSystemTracks = false;
      for(int frame = 0; frame < 9000 && !screen.contains("A>"); frame += 50) {
         machine.runFrames(50);
         loadedSystemTracks |= drive.track() >= 2 && drive.track() <= 7;
         screen = String.join("\n", machine.screenRows(true));
      }
      assertTrue(screen.contains("A>"), screen);
      assertTrue(loadedSystemTracks);
      for(var key : new int[][]{{2,2}, {4,1}, {2,1}, {0,1}}) {
         machine.setKey(key[0], key[1], true);
         machine.runFrames(6);
         machine.setKey(key[0], key[1], false);
         machine.runFrames(8);
      }
      for(int frame = 0; frame < 1500 && !(screen.contains("CCP") && screen.contains("COM")); frame += 25) {
         machine.runFrames(25);
         screen = String.join("\n", machine.screenRows(true));
      }
      assertTrue(screen.contains("CCP") && screen.contains("COM"), screen);
      assertTrue(source.matches(Path.of(path)));
   }

   @Test void stockCpmPlusRunsComAndWarmBootsToTheCommandPrompt() throws IOException {
      String path = System.getProperty("kickc.c128.cpm", System.getenv("C128_CPM_DISK"));
      assumeTrue(path != null, "Set C128_CPM_DISK to the C128 CP/M Plus system D64 for this integration test");
      var disk = CpmDisk.load(Path.of(path));
      var roms = Files.isDirectory(Path.of("roms")) ? C128Roms.load(Path.of("roms")) : C128Roms.discover();
      for(boolean wide : new boolean[]{true, false}) {
         var machine = new InProcessC128Runtime(roms, wide);
         machine.loadCom(disk, PROGRAM);
         assertTrue(machine.z80Active());
         assertEquals(0x100, machine.getProgramCounter());
         assertEquals(0x0e, machine.peekZ80(0x100));
         assertEquals(0xc3, machine.peekZ80(5));
         assertEquals(0, machine.peekZ80(0x80));
         machine.step();
         machine.step();
         machine.step();
         assertEquals(5, machine.getProgramCounter());
         assertEquals(9, machine.z80().bc() & 255);
         var saved = machine.fork();
         machine.runFrames(130);
         var screen = String.join("\n", machine.screenRows(wide));
         assertTrue(screen.contains("Z80 TEST"), screen);
         assertTrue(screen.contains("A>"), screen);
         assertTrue(screen.contains(wide ? "80 column" : "40 column"), screen);
         machine.restore(saved);
         machine.runFrames(130);
         assertEquals(screen, String.join("\n", machine.screenRows(wide)));
         // Type DIR and check the response from the disk's real CCP and BDOS.
         for(var key : new int[][]{{2,2}, {4,1}, {2,1}, {0,1}}) {
            machine.setKey(key[0], key[1], true);
            machine.runFrames(6);
            machine.setKey(key[0], key[1], false);
            machine.runFrames(8);
         }
         machine.runFrames(100);
         var listing = String.join("\n", machine.screenRows(wide));
         assertTrue(listing.contains("CCP") && listing.contains("COM"), listing);
      }
   }
}
