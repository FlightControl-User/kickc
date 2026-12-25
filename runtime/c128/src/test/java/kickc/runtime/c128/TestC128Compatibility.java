package kickc.runtime.c128;

import kickc.runtime.c64.C64Roms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC128Compatibility {
   private static byte[] code(String hex) { return HexFormat.of().parseHex(hex.replace(" ", "")); }

   private static C128Roms firmware() {
      byte[] kernal = new byte[16384], c64 = new byte[8192], basic = new byte[8192], chargen = new byte[4096];
      // Z80 selects 8502 + C64. The reset vectors and both ROMs are deliberately distinct.
      var bios = code("0105d5 3ef1 ed79");
      System.arraycopy(bios, 0, kernal, 0x1000, bios.length);
      kernal[0x3ffd] = (byte)0xe0;
      c64[0x1ffc] = 0x23;
      c64[0x1ffd] = (byte)0xf1;
      c64[0x1f00] = 0x5a;
      basic[0] = 0x42;
      chargen[0] = 0x55;
      return new C128Roms(new byte[16384], new byte[16384], kernal, new byte[8192], new C64Roms(basic, c64, chargen));
   }

   @Test void coldBootSelectsPlaAndPreservesC128Hardware() {
      var board = new InProcessC128Runtime(firmware(), true);
      board.bootC64();
      assertTrue(board.c64Mode());
      assertFalse(board.z80Active());
      assertEquals(0xf123, board.getProgramCounter());
      assertEquals("mos8502", board.getCpu().id());
      board.write(0, 0x2f);
      board.write(1, 0x37);
      assertEquals(0x42, board.read(0xa000));
      assertEquals(0x5a, board.read(0xff00));
      board.write(0xa000, 0x20);
      board.write(0xff00, 0x34);
      board.write(0xff01, 0x45);
      board.write(0xd505, 0x31);
      assertTrue(board.c64Mode());
      assertEquals(255, board.peek(0xd505));
      board.write(0xd600, 31);
      board.write(0xd601, 0x63);
      assertEquals(0x63, board.vdc().peekVram(0));
      board.write(0xd800, 4);
      board.write(1, 0x36);
      assertEquals(4, board.peek(0xd800) & 15);
      assertEquals(4, board.colorRead(0));
      board.write(0xd030, 1);
      assertEquals(1, board.peek(0xd030) & 1);
      board.write(0xd030, 0);
      board.write(0xdd02, 3);
      board.write(0xdd00, 3);
      assertEquals(0x55, board.videoRead(0x1000));
      board.write(0xdd00, 2);
      board.bank(0)[0x5000] = 0x47;
      assertEquals(0x47, board.videoRead(0x1000));
      board.write(1, 0x33);
      assertEquals(0x55, board.read(0xd000));
      board.write(1, 0x30);
      assertEquals(0x20, board.read(0xa000));
      assertEquals(0x34, board.read(0xff00));
      assertEquals(0x45, board.read(0xff01));
      var saved = board.fork();
      board.powerOn();
      assertFalse(board.c64Mode());
      assertTrue(board.z80Active());
      board.restore(saved);
      assertTrue(board.c64Mode());
      assertEquals(0x34, board.read(0xff00));
   }

   @Test void liveSwitchDoesNotResetTheBoardAndRewindsIntoNativeMode() {
      var board = new InProcessC128Runtime(firmware());
      // Execute the same RAM trampoline as GO64.
      byte[] trampoline = code("a9f7 8d05d5 6cfcff");
      System.arraycopy(trampoline, 0, board.bank(0), 2, trampoline.length);
      board.setProgramCounter(2);
      board.bank(1)[0x4321] = 99;
      board.write(0xdc02, 0x3c);
      board.step();
      var nativeState = board.fork();
      board.step();
      assertTrue(board.c64Mode());
      assertEquals(7, board.getProgramCounter());
      assertEquals(0xf7, board.getAccumulator());
      assertEquals(0x3c, board.peek(0xdc02));
      assertEquals(99, board.bank(1)[0x4321]);
      board.step();
      assertEquals(0xf123, board.getProgramCounter());
      long end = board.getCycles();
      board.restore(nativeState);
      assertFalse(board.c64Mode());
      assertEquals(4, board.getProgramCounter());
      board.step();
      board.step();
      assertEquals(end, board.getCycles());
      assertEquals(0xf123, board.getProgramCounter());
   }

   @Test void separateC64FirmwareAndLowHalfOfC128CharacterRom(@TempDir Path dir) throws IOException {
      for(String name : new String[]{"basiclo", "basichi", "kernal"})
         Files.write(dir.resolve(name + ".rom"), new byte[16384]);
      var chars = new byte[8192];
      chars[0] = 11;
      chars[4096] = 22;
      Files.write(dir.resolve("chargen.rom"), chars);
      Files.write(dir.resolve("basic64-901226-01.bin"), new byte[8192]);
      Files.write(dir.resolve("kernal64-901227-03.bin"), new byte[8192]);
      var board = new InProcessC128Runtime(C128Roms.load(dir));
      board.write(0, 7);
      board.write(1, 3);
      board.write(0xff00, 1);
      assertEquals(22, board.peek(0xd000));
      board.write(0xff00, 0);
      board.write(0xd505, 0xf1);
      assertEquals(11, board.peek(0xd000));
   }

   @Test void compatibilityRomsAreOptionalUntilModeSwitch() {
      var board = new InProcessC128Runtime(new C128Roms(new byte[16384], new byte[16384], new byte[16384], new byte[8192]));
      assertThrows(IllegalStateException.class, board::bootC64);
      assertThrows(IllegalStateException.class, () -> board.write(0xd505, 0x71));
      assertFalse(board.c64Mode());
   }

   private static C128Roms installed() throws IOException {
      Path runtime = Files.isDirectory(Path.of("roms")) ? Path.of("..") : Path.of("runtime");
      Path c128 = runtime.resolve("c128/roms"), c64 = runtime.resolve("c64/roms");
      assumeTrue(Files.isRegularFile(c128.resolve("kernal-318020-05.bin"))
            && Files.isRegularFile(c64.resolve("kernal-901227-03.bin")), "Install the C64 and C128 ROM sets");
      return C128Roms.load(c128).withC64(C64Roms.load(c64));
   }

   @Test void stockZ80BootAndBasicTwoRunAC64Prg() throws IOException {
      var board = new InProcessC128Runtime(installed());
      board.bootC64();
      assertTrue(board.c64Mode());
      assertEquals(board.peek(0xfffc) | board.peek(0xfffd) << 8, board.getProgramCounter());
      // 10 SYS2061, LDA #42 / STA $3000 / RTS.
      board.autostart(code("01080b080a009e32303631000000a92a8d003060"), null);
      board.runFrames(25);
      assertEquals(42, board.peek(0x3000));
      assertTrue(String.join("\n", board.screenRows(false)).contains("commodore 64 basic v2"));
   }

   @Test void stockBasicGo64ChangesTheRunningMachineFromEitherDisplay() throws IOException {
      var firmware = installed();
      for(boolean wide : new boolean[]{false, true}) {
         var board = new InProcessC128Runtime(firmware, wide);
         while(board.getProgramCounter() != 0xc25e && board.getCycles() < 5_000_000) board.step();
         assertEquals(0xc25e, board.getProgramCounter());
         byte[] ram = board.bank(0);
         String command = "GO64\rY\r";
         for(int i = 0; i < command.length(); i++) ram[0x34a + i] = (byte)command.charAt(i);
         ram[0xd0] = (byte)command.length();
         for(int i = 0; i < 500_000 && !board.c64Mode(); i++) {
            board.step();
            if(i == 150_000) { // Answer the confirmation if BASIC flushed its input queue.
               ram[0x34a] = 'Y';
               ram[0x34b] = 13;
               ram[0xd0] = 2;
            }
         }
         assertTrue(board.c64Mode());
         assertEquals(7, board.getProgramCounter());
         board.step();
         assertEquals(0xfce2, board.getProgramCounter());
         board.runFrames(240);
         assertTrue(String.join("\n", board.screenRows(false)).contains("38911 basic bytes free"));
         board.resetFromVector();
         assertFalse(board.c64Mode());
      }
   }
}
