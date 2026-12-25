package kickc.runtime.c64;

import kickc.ic.C64VicII;
import kickc.runtime.C64MemoryMap;
import kickc.runtime.KeyboardLayout;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Canvas;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.awt.event.KeyEvent.*;
import static kickc.runtime.InProcess6502Runtime.StopReason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestInProcessC64Runtime {
   @Test
   void resetFetchesFirmwareAndDoesNotStopAtRtsOrInterceptKernal() {
      byte[] kernel = new byte[8192];
      kernel[0x1ffc] = 0;
      kernel[0x1ffd] = (byte)0xe0;
      // LDX #$ff / TXS / JSR $ffd2 / STA $0400 / JAM
      byte[] code = {(byte)0xa2, -1, (byte)0x9a, 0x20, (byte)0xd2, -1, (byte)0x8d, 0, 4, 2};
      System.arraycopy(code, 0, kernel, 0, code.length);
      kernel[0x1fd2] = (byte)0xa9;
      kernel[0x1fd3] = 42;
      kernel[0x1fd4] = 0x60;
      var machine = new InProcessC64Runtime(new C64Roms(new byte[8192], kernel, new byte[4096]));
      machine.write(0, 7);
      machine.write(1, 0);
      machine.resetFromVector();
      assertEquals(0xe000, machine.getProgramCounter());
      assertEquals(7, machine.getCycles());
      machine.setTraceEnabled(true);
      var result = machine.runUntilStop(10);
      assertEquals(UNSUPPORTED_OPCODE, result.stopReason());
      assertEquals(0xe009, result.programCounter());
      assertEquals(42, machine.peek(0x0400));
      assertTrue(machine.getTraceLog().stream().anyMatch(line -> line.contains("A9 2A")));
   }

   @Test
   void validatesCompleteRawRomSet(@TempDir Path dir) throws IOException {
      assertThrows(IOException.class, () -> C64Roms.load(dir));
      Files.write(dir.resolve("basic.rom"), new byte[8192]);
      Files.write(dir.resolve("kernal.rom"), new byte[8192]);
      Files.write(dir.resolve("chargen.rom"), new byte[2048]);
      assertThrows(IllegalArgumentException.class, () -> C64Roms.load(dir));
      Files.write(dir.resolve("chargen.rom"), new byte[4096]);
      assertNotNull(C64Roms.load(dir));
   }

   private InProcessC64Runtime stockMachine() throws IOException {
      Path dir = Path.of("roms");
      if(!Files.isDirectory(dir)) dir = Path.of("runtime", "c64", "roms");
      assumeTrue(Files.isRegularFile(dir.resolve("kernal-901227-03.bin")), "Run FetchRoms.java for firmware tests");
      return new InProcessC64Runtime(C64Roms.load(dir));
   }

   @Test
   void bootsStockRomsAndExecutesBasicSysPrg() throws IOException {
      var machine = stockMachine();
      // 10 SYS2061, followed by LDA #$2a / STA $c000 / RTS.
      machine.autostart(new byte[]{1,8, 11,8, 10,0, (byte)0x9e,'2','0','6','1',0, 0,0,
            (byte)0xa9,42,(byte)0x8d,0,(byte)0xc0,0x60}, null);
      String screen = String.join("\n", C64MemoryMap.screenRows(machine.getMemory()));
      assertTrue(screen.contains("38911 basic bytes free"), screen);
      assertTrue(screen.contains("ready."), screen);
      runFrames(machine, 8);
      assertEquals(42, machine.peek(0xc000));
   }

   @Test
   void loadsMachineCodeAndReturnsToBasic() throws IOException {
      var machine = stockMachine();
      machine.autostart(new byte[]{0, (byte)0xc0, (byte)0xa9, 3, (byte)0x8d, 0x20, (byte)0xd0, 0x60}, null);
      runFrames(machine, 8);
      assertEquals(3, machine.peek(0xd020) & 15);
      assertEquals(0, machine.peek(0xc6));
   }

   @Test
   void bothHostLayoutsCanTypeAndRunBasicThroughTheCia() throws IOException {
      var boot = stockMachine();
      for(int i = 0; i < 10; i++) runFrames(boot, 20);
      for(var layout : KeyboardLayout.values()) {
         var machine = boot.fork();
         var keyboard = new C64Keyboard(machine);
         keyboard.setJoysticks(null);
         keyboard.setLayout(layout);
         boolean belgian = layout == KeyboardLayout.BE;
         // Type ?"q@1" without touching the KERNAL input buffer.
         type(machine, keyboard, belgian ? VK_COMMA : VK_SLASH, SHIFT_DOWN_MASK);
         type(machine, keyboard, belgian ? VK_3 : VK_QUOTE, belgian ? 0 : SHIFT_DOWN_MASK);
         type(machine, keyboard, VK_Q, 0);
         type(machine, keyboard, VK_2, belgian ? ALT_GRAPH_DOWN_MASK : SHIFT_DOWN_MASK);
         type(machine, keyboard, VK_1, belgian ? SHIFT_DOWN_MASK : 0);
         type(machine, keyboard, belgian ? VK_3 : VK_QUOTE, belgian ? 0 : SHIFT_DOWN_MASK);
         type(machine, keyboard, VK_ENTER, 0);
         runFrames(machine, 5);
         // The result starts in column zero. An ASCII screen dump can hide the @ (screen code 0).
         byte[] ram = machine.getMemory();
         boolean printed = false;
         for(int row = 0; row < 25; row++) {
            int pos = 0x0400 + row * 40;
            if(ram[pos] == 17 && ram[pos + 1] == 0 && ram[pos + 2] == '1') printed = true;
         }
         assertTrue(printed, () -> layout + "\n" + String.join("\n", C64MemoryMap.screenRows(ram)));
      }
   }

   private void type(InProcessC64Runtime machine, C64Keyboard keyboard, int key, int modifiers) {
      var source = new Canvas();
      int modifier = modifiers == SHIFT_DOWN_MASK ? VK_SHIFT : VK_ALT_GRAPH;
      if(modifiers != 0) keyboard.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, modifiers, modifier, CHAR_UNDEFINED));
      keyboard.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, modifiers, key, CHAR_UNDEFINED));
      runFrames(machine, 3);
      keyboard.keyReleased(new KeyEvent(source, KEY_RELEASED, 0, modifiers, key, CHAR_UNDEFINED));
      if(modifiers != 0) keyboard.keyReleased(new KeyEvent(source, KEY_RELEASED, 0, 0, modifier, CHAR_UNDEFINED));
      runFrames(machine, 3);
   }

   private void runFrames(InProcessC64Runtime machine, int frames) {
      var result = machine.runUntilStopOrCycles(1_000_000, machine.getCycles() + (long)frames * C64VicII.CYCLES_PER_FRAME);
      assertEquals(CYCLE_BUDGET, result.stopReason(), result.detail());
   }
}
