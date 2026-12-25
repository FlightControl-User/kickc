package kickc.runtime.c128;

import kickc.runtime.InProcess6502Runtime;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC128Z80 {
   private static byte[] bytes(String code) {
      return HexFormat.of().parseHex(code.replace(" ", ""));
   }

   /** The two CPUs exchange bytes in bank zero, each resuming after its write to the MMU. */
   private static InProcessC128Runtime board() {
      var kernal = new byte[16384];
      var bios = bytes("3e2a 320020 " +     // Z80 writes 42 to $2000
            "0105d5 3e31 ed79 " +           // OUT ($D505),$31 selects 8502
            "3a0020 3c 320120 " +           // read 43, save 44 to $2001
            "3e31 ed79 76");
      var nativeCode = bytes("ee0020 " +    // 8502 increments $2000
            "a930 8d05d5 " +                // resume Z80
            "ad0120 8d0220 4c0ee0");        // copy Z80 result and loop
      System.arraycopy(bios, 0, kernal, 0x1000, bios.length);
      System.arraycopy(nativeCode, 0, kernal, 0x2000, nativeCode.length);
      kernal[0x3ffd] = (byte)0xe0;
      return new InProcessC128Runtime(new C128Roms(new byte[16384], new byte[16384], kernal, new byte[8192]));
   }

   private static void until(InProcessC128Runtime board, boolean z80, int address) {
      for(int ticks = 0; ticks < 256; ticks++) {
         if(board.z80Active() == z80 && board.atInstructionBoundary() && board.getProgramCounter() == address) return;
         board.tick();
      }
      fail("Expected %s at $%04X, stopped on %s at $%04X".formatted(
            z80 ? "Z80" : "8502", address, board.z80Active() ? "Z80" : "8502", board.getProgramCounter()));
   }

   @Test
   void powerOnExecutesBiosAndResumesBothProcessorsAcrossMmuHandoffs() {
      var b = board();
      b.powerOn();
      assertTrue(b.z80Active());
      assertEquals(0, b.getProgramCounter());
      assertEquals(0x3e, b.peekZ80(0)); // BIOS from $D000
      assertEquals(0, b.peekPort(0));   // low I/O ports see the underlying RAM
      until(b, false, 0xe000);
      assertEquals(42, b.read(0x2000));
      assertEquals(12, b.z80().pc());
      assertEquals(1, b.peekPort(0xd505) & 1);
      until(b, true, 12);
      assertEquals(43, b.peekZ80(0x2000));
      assertEquals(0xd505, b.z80().bc());
      var saved = b.fork();
      until(b, false, 0xe008);
      assertEquals(44, b.read(0x2001));
      until(b, false, 0xe00e);
      assertEquals(44, b.read(0x2002));
      long end = b.getCycles();
      b.restore(saved);
      assertTrue(b.z80Active());
      assertEquals(12, b.getProgramCounter());
      assertEquals(0, b.peekZ80(0x2002));
      until(b, false, 0xe00e);
      assertEquals(44, b.read(0x2002));
      assertEquals(end, b.getCycles());
   }

   @Test
   void rawBinarySeesBankOneAndAccessesTheVdcThroughPorts() {
      var b = board();
      b.loadZ80(bytes("3e7b 3200d6 " +      // memory $D600 is RAM
            "0100d6 3e1f ed79 " +           // OUT ($D600),31
            "0c 3e5a ed79 76"), 0x100);     // OUT ($D601),$5A
      assertEquals(0x100, b.getProgramCounter());
      assertEquals(0x3e, b.peekZ80(0x100));
      assertEquals(0x7f, b.peekZ80(0xff00));
      b.tick();
      assertFalse(b.atInstructionBoundary());
      var saved = b.fork();
      b.step();
      assertEquals(4, b.palClocks()); // seven T states take four PAL cycles
      b.step();
      assertEquals(10, b.palClocks()); // 7 + 13 T states
      until(b, true, 0x112);
      assertTrue(b.z80().halted());
      assertEquals(0x7b, b.peekZ80(0xd600));
      assertEquals(0x7b, b.bank(1)[0xd600] & 255);
      assertEquals(0, b.bank(0)[0xd600]);
      assertEquals(0x80, b.peekPort(0xd600) & 0x80);
      assertEquals(0x5a, b.vdc().peekVram(0));
      long cycles = b.getCycles();
      b.restore(saved);
      assertFalse(b.atInstructionBoundary());
      assertEquals(0, b.vdc().peekVram(0));
      assertEquals(0, b.peekZ80(0xd600));
      until(b, true, 0x112);
      assertEquals(cycles, b.getCycles());
      assertEquals(0x5a, b.vdc().peekVram(0));
   }

   @Test
   void rasterIrqWakesAnImTwoHaltAndRestoreKeyTakesNmi() {
      var b = board();
      b.loadZ80(bytes("3e40 ed47 ed5e fb 76 00"), 0x100);
      b.bank(1)[0x40ff] = 0;
      b.bank(1)[0x4100] = 0x68;
      b.bank(1)[0x6800] = (byte)0xed;
      b.bank(1)[0x6801] = 0x4d; // RETI
      b.vic().write(0x12, 1);
      b.vic().write(0x1a, 1);
      until(b, true, 0x108);
      assertTrue(b.z80().halted());
      assertEquals(2, b.z80().im());
      until(b, true, 0x6800);
      assertTrue(b.z80().interruptTaken());
      assertFalse(b.z80().halted());
      assertEquals(8, b.peekZ80(b.z80().sp()));
      assertEquals(1, b.peekZ80(b.z80().sp() + 1));
      b.vic().write(0x19, 1);
      b.step();
      assertEquals(0x108, b.getProgramCounter());
      b.setRestorePressed(true);
      b.step();
      assertEquals(0x66, b.getProgramCounter());
      assertTrue(b.z80().interruptTaken());
   }

   @Test
   void rejectsEmptyOrWrappingProgramsBeforeReset() {
      var b = board();
      assertThrows(IllegalArgumentException.class, () -> b.loadZ80(new byte[0], 0));
      assertThrows(IllegalArgumentException.class, () -> b.loadZ80(new byte[1], -1));
      assertThrows(IllegalArgumentException.class, () -> b.loadZ80(new byte[2], 0xffff));
      assertFalse(b.z80Active());
      assertEquals(0xe000, b.getProgramCounter());
   }

   @Test
   void stockZ80BiosHandsOffToBasicOnBothDisplays() throws IOException {
      Path dir = Path.of("roms");
      if(!Files.isDirectory(dir)) dir = Path.of("runtime", "c128", "roms");
      assumeTrue(Files.isRegularFile(dir.resolve("kernal-318020-05.bin")), "Run FetchRoms.java for firmware tests");
      var roms = C128Roms.load(dir);
      for(boolean wide : new boolean[]{false, true}) {
         var b = new InProcessC128Runtime(roms, wide);
         b.powerOn();
         assertTrue(b.z80Active());
         assertEquals(0, b.z80().pc());
         // 10 SYS7181. The native program writes 42 at $3000 and returns to BASIC.
         b.autostart(bytes("011c0b1c0a009e37313831000000a92a8d003060"), null);
         assertFalse(b.z80Active());
         assertEquals(InProcess6502Runtime.StopReason.CYCLE_BUDGET, b.runFrames(25).stopReason());
         assertEquals(42, b.read(0x3000));
         assertEquals(wide, (b.peek(0xd505) & 0x80) == 0);
         String[] rows = b.screenRows(wide);
         assertEquals(wide ? 80 : 40, rows[1].length());
         assertTrue(rows[1].contains("commodore basic v7.0"), rows[1]);
         assertTrue(String.join("\n", rows).contains("ready."));
      }
   }
}
