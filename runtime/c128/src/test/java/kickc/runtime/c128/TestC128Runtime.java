package kickc.runtime.c128;

import kickc.ic.C64VicII;
import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.KeyboardLayout;
import kickc.runtime.PalPacer;
import kickc.runtime.diskdrive.c1541.C1541;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Canvas;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC128Runtime {
   private static InProcessC128Runtime board() {
      byte[] lo = new byte[16384], hi = new byte[16384], kernal = new byte[16384], chars = new byte[8192];
      lo[0] = 11;
      hi[0] = 12;
      kernal[0] = 13;
      chars[4096] = 14;
      kernal[0x3ffd] = (byte)0xe0;
      kernal[0x2000] = 0x4c;
      kernal[0x2002] = (byte)0xe0;
      return new InProcessC128Runtime(new C128Roms(lo, hi, kernal, chars));
   }

   @Test void framePacingUsesTheRemainingVideoClocksAcrossFastMode() throws InterruptedException {
      var b = board();
      b.write(0xd030, 1);
      var pacer = new PalPacer(b);
      while(b.palClocks() < b.clocksPerFrame() - 1) b.tick();
      assertTrue(b.getCycles() > b.clocksPerFrame());
      assertFalse(pacer.frameReady());
      b.runFrames(1);
      assertTrue(pacer.frameReady());
      pacer.awaitDeadline();
      assertFalse(pacer.frameReady());
      b.write(0xd030, 0);
      b.runFrames(1);
      assertTrue(pacer.frameReady());
   }

   @Test void validatesFirmwareAndUsesTheNativeHalfOfChargen(@TempDir Path directory) throws IOException {
      assertThrows(IOException.class, () -> C128Roms.load(directory));
      for(String rom : new String[]{"basiclo", "basichi", "kernal", "chargen"})
         Files.write(directory.resolve(rom + ".rom"), new byte[16384]);
      assertThrows(IllegalArgumentException.class, () -> C128Roms.load(directory));
      Files.write(directory.resolve("chargen.rom"), new byte[8192]);
      assertNotNull(C128Roms.load(directory));
      var b = board();
      assertEquals(0xe000, b.getProgramCounter());
      assertEquals(7, b.getCycles());
      b.write(0xff00, 1);
      assertEquals(11, b.read(0x4000));
      assertEquals(12, b.read(0x8000));
      assertEquals(13, b.read(0xc000));
      assertEquals(14, b.read(0xd000));
   }

   @Test void hiddenRamAndBothVideoBusesAreIndependent() {
      var b = board();
      b.write(0x4000, 42);
      b.write(0xd506, 0); // Disable the startup stub's common upper 16 KiB.
      b.write(0xff00, 0x7f);
      b.write(0x4000, 7);
      b.write(0xd600, 33);
      b.write(0xff00, 0x3e);
      assertEquals(42, b.read(0x4000));
      assertEquals(7, b.bank(1)[0x4000]);
      assertEquals(33, b.bank(1)[0xd600] & 255);
      b.write(0xd600, 31);
      b.write(0xd601, 88);
      assertEquals(88, b.vdc().peekVram(0));
      assertEquals(33, b.bank(1)[0xd600] & 255);
      b.write(0xdd02, 3);
      b.write(0xdd00, 2);
      assertEquals(42, b.videoRead(0));
      b.write(0xd506, 0x40);
      assertEquals(7, b.videoRead(0));
      b.write(0, 7);
      b.write(1, 1);
      b.write(0xd800, 4);
      assertEquals(0, b.colorRead(0));
      assertEquals(14, b.videoRead(0x1000));
      b.write(1, 6);
      assertEquals(4, b.colorRead(0));
      assertEquals(0, b.read(0xd800) & 15);
      assertEquals(0, b.videoRead(0x1000));
   }

   @Test void fastModeInterleavesDriveReadsBetweenTheTwo8502BusCycles() {
      var b = board();
      b.resetTo(0x2000);
      // LDA $20 / STA $DD00 / JMP * asserts CLK on CPU cycle 7.
      byte[] host = HexFormat.of().parseHex("a5208d00dd4c0520");
      System.arraycopy(host, 0, b.getMemory(), 0x2000, host.length);
      b.write(0x20, 0x10);
      b.write(0xdd02, 0x38);
      b.write(0xd030, 1);
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      // LDA $1800 / STA $10 / JMP * samples CLK on drive cycle 4.
      byte[] code = HexFormat.of().parseHex("ad001885104c05c0");
      System.arraycopy(code, 0, rom, 0, code.length);
      b.attachDrive(new C1541(rom));
      for(int i = 0; i < 7; i++) b.tick();
      assertTrue(b.cpuBusWrite());
      assertEquals(0xdd00, b.cpuBusAddress());
      assertEquals(7 + 3, b.drive8().getCycles());
      var saved = b.fork();
      for(var machine : new InProcessC128Runtime[]{b, saved}) {
         for(int cycle = 8; cycle <= 2048; cycle++) {
            machine.tick();
            assertEquals(7 + cycle * 500_000L / machine.clockHz(), machine.drive8().getCycles());
         }
         assertEquals(4, machine.drive8().peek(0x10) & 4);
      }
   }

   @Test void fastClockAndMidInstructionRestorePreservePeripheralTime() {
      var b = board();
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      rom[0] = 0x4c; // JMP $C000
      rom[2] = (byte)0xc0;
      b.attachDrive(new C1541(rom));
      long start = b.getCycles();
      b.write(0xd030, 1);
      b.write(0xd600, 31);
      b.write(0xd601, 42);
      b.write(0xd600, 30);
      b.write(0xd601, 100);
      b.tick();
      assertFalse(b.atInstructionBoundary());
      var saved = b.fork();
      b.runFrames(2);
      assertEquals(2L * C64VicII.CYCLES_PER_FRAME, b.palClocks());
      assertEquals(2 * b.palClocks() - 8, b.getCycles());
      long driveCycles = 7 + (b.getCycles() - start) * 500_000 / b.clockHz();
      assertEquals(driveCycles, b.drive8().getCycles());
      assertEquals(42, b.vdc().peekVram(100));
      assertEquals(0, saved.vdc().peekVram(100));
      long cycles = b.getCycles();
      b.bank(1)[123] = 9;
      b.restore(saved);
      assertEquals(0, b.bank(1)[123]);
      assertEquals(0, b.vdc().peek(0) & 0x80);
      b.runFrames(2);
      assertEquals(cycles, b.getCycles());
      assertEquals(driveCycles, b.drive8().getCycles());
      assertEquals(42, b.vdc().peekVram(100));
   }

   @Test void stockBasicBootsAndRunsSysOnBothDisplays() throws IOException {
      Path dir = Path.of("roms");
      if(!Files.isDirectory(dir)) dir = Path.of("runtime", "c128", "roms");
      assumeTrue(Files.isRegularFile(dir.resolve("kernal-318020-05.bin")), "Run FetchRoms.java for firmware tests");
      var roms = C128Roms.load(dir);
      for(boolean wide : new boolean[]{false, true}) {
         var b = new InProcessC128Runtime(roms, wide);
         // 10 SYS7181, followed by LDA #42 / STA $3000 / RTS.
         b.autostart(HexFormat.of().parseHex("011c0b1c0a009e37313831000000a92a8d003060"), null);
         assertEquals(InProcess6502Runtime.StopReason.CYCLE_BUDGET, b.runFrames(25).stopReason());
         assertEquals(42, b.read(0x3000));
         assertEquals(wide, (b.read(0xd505) & 128) == 0);
         String[] rows = b.screenRows(wide);
         assertEquals(25, rows.length);
         assertEquals(wide ? 80 : 40, rows[1].length());
         assertTrue(rows[1].contains("commodore basic v7.0"), rows[1]);
         assertTrue(String.join("\n", rows).contains("ready."));
         // Compare the rendered C of COMMODORE against the native character ROM.
         var image = wide ? b.vdc().image() : b.vic().image();
         int left = wide ? 0 : C64VicII.BORDER_LEFT;
         int col = left + rows[1].indexOf("commodore") * 8;
         int top = (wide ? 0 : C64VicII.BORDER_TOP) + 8;
         for(int y = 0; y < 8; y++) {
            int bits = roms.chargen(3 * 8 + y);
            for(int x = 0; x < 8; x++) {
               boolean ink = image.getRGB(col + x, top + y) != image.getRGB(left, top + y);
               assertEquals((bits & (128 >> x)) != 0, ink, "Glyph pixel " + x + "," + y);
            }
         }
         switchEditor(b, wide);
      }
   }

   /** ESC X changes the editor. The latching display key keeps its original position. */
   private static void switchEditor(InProcessC128Runtime b, boolean wide) {
      var keyboard = new C128Keyboard(b);
      keyboard.setJoysticks(null);
      keyboard.setLayout(KeyboardLayout.US);
      var source = new Canvas();
      for(int key : new int[]{KeyEvent.VK_PAGE_UP, KeyEvent.VK_X, KeyEvent.VK_K}) {
         keyboard.keyPressed(new KeyEvent(source, KeyEvent.KEY_PRESSED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
         b.runFrames(5);
         keyboard.keyReleased(new KeyEvent(source, KeyEvent.KEY_RELEASED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
         b.runFrames(6);
      }
      assertEquals(!wide, (b.peek(0xd7) & 128) != 0);
      assertTrue(b.screenRows(!wide)[0].startsWith("k"));
      assertEquals(wide, (b.read(0xd505) & 128) == 0);
   }
}
