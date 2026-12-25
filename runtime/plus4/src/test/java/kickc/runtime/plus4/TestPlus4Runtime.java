package kickc.runtime.plus4;

import kickc.ic.Ted;
import kickc.runtime.InProcess6502Runtime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static kickc.runtime.plus4.Plus4Model.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestPlus4Runtime {
   private static InProcessPlus4Runtime board(Plus4Model model) {
      byte[] basic = new byte[16384], kernal = new byte[16384], low = new byte[16384], high = new byte[16384];
      basic[2] = 11;
      kernal[2] = 22;
      low[2] = 33;
      high[2] = 44;
      kernal[0x3c00] = 55;
      // Reset into a JMP $E000 loop.
      kernal[0x2000] = 0x4c;
      kernal[0x2002] = kernal[0x3ffd] = (byte)0xe0;
      return new InProcessPlus4Runtime(model, new Plus4Roms(basic, kernal, low, high));
   }

   @ParameterizedTest @EnumSource(Plus4Model.class)
   void bankingAndPhysicalMemory(Plus4Model model) {
      var b = board(model);
      assertEquals(0xe000, b.getProgramCounter());
      b.write(0x8002, 42);
      assertEquals(11, b.read(0x8002));
      assertEquals(22, b.read(0xc002));
      assertEquals(42, b.videoRead(0x8002, false));
      assertEquals(11, b.videoRead(0x8002, true));
      b.write(0xfdd1, 0xff);
      assertEquals(model == PLUS4 ? 33 : 255, b.read(0x8002));
      assertEquals(22, b.read(0xc002));
      b.write(0xfdd4, 0);
      assertEquals(11, b.read(0x8002));
      assertEquals(model == PLUS4 ? 44 : 255, b.read(0xc002));
      assertEquals(55, b.read(0xfc00));
      b.write(0xff3f, 0);
      assertEquals(0, b.read(0xfc00));
      assertEquals(42, b.read(0x8002));
      b.write(0x4002, 77);
      assertEquals(model == C16 ? 77 : 0, b.read(2));
      assertEquals(model == C16 ? 77 : 42, b.read(0x8002));
      b.write(0xff3e, 0);
      assertEquals(11, b.read(0x8002));
      b.write(0xfd10, 123);
      assertEquals(model == PLUS4 ? 123 : 255, b.read(0xfd10));
   }

   @Test void processorPortAndLatchedInputs() {
      var b = board(C16);
      b.write(0, 255);
      b.write(1, 255);
      assertEquals(0xdf, b.peek(0));
      assertEquals(0xdf, b.peek(1));
      b.setKey(7, 4, true);
      b.write(0xfd30, 0x7f);
      b.write(0xff08, 255);
      b.setKey(7, 4, false);
      assertEquals(0xef, b.read(0xff08));
      b.setJoystick(1, 17);
      b.write(0xff08, 0xfb);
      assertEquals(0xbe, b.read(0xff08));
   }

   @Test void checkpointBetweenFastCyclesKeepsCpuAndTedInSync() {
      var b = board(PLUS4);
      b.write(0xff06, 0x1b);
      b.write(0xff00, 25);
      b.write(0xff01, 0);
      b.write(0xff0a, 8);
      b.write(0xfd30, 0xfe);
      b.setKey(0, 1, true);
      var copy = b.fork();
      b.setKey(0, 1, false);
      copy.write(0xff08, 255);
      assertEquals(0xfd, copy.read(0xff08));
      for(var machine : new InProcessPlus4Runtime[]{b, copy}) {
         assertEquals(InProcess6502Runtime.StopReason.CYCLE_BUDGET, machine.runFrames(2).stopReason());
         assertTrue(machine.irq());
         assertEquals(2L * Ted.CYCLES_PER_FRAME, machine.palClocks());
         assertEquals(2, machine.ted().frames());
         assertTrue(machine.getCycles() > machine.palClocks());
      }
      assertEquals(copy.getCycles(), b.getCycles());
      assertEquals(copy.getProgramCounter(), b.getProgramCounter());
      b.write(0xff09, 8);
      assertFalse(b.irq());
      assertTrue(copy.irq());
      b.restore(copy);
      assertTrue(b.irq());
   }

   @Test void oversizedC16ProgramRejectedBeforeBoot() {
      var b = board(C16);
      assertThrows(IllegalArgumentException.class, () -> b.autostart(new byte[]{-1, 63, 1, 2}, null));
      assertEquals(0xe000, b.getProgramCounter());
   }

   @ParameterizedTest @EnumSource(Plus4Model.class)
   void stockFirmwareBootAndBasicSys(Plus4Model model) throws IOException {
      Path dir = Path.of("roms");
      assumeTrue(Files.isRegularFile(dir.resolve("kernal-318004-05.bin")), "Run FetchRoms.java for firmware tests");
      var b = new InProcessPlus4Runtime(model, Plus4Roms.load(dir, model));
      // 10 SYS4109, then write 'V' to the top left cell and loop.
      byte[] prg = HexFormat.of().parseHex("01100b100a009e34313039000000a9168d000c4c1210");
      b.autostart(prg, null);
      String text = String.join("\n", b.screenRows());
      assertTrue(text.contains("READY."), text);
      assertTrue(text.contains(model == C16 ? "12277" : "60671"), text);
      b.runFrames(10);
      assertEquals(22, b.read(0xc00));
   }

   @ParameterizedTest @EnumSource(Plus4Model.class)
   void stockFirmwareScansKeysAndStartsRawCode(Plus4Model model) throws IOException {
      Path dir = Path.of("roms");
      assumeTrue(Files.isRegularFile(dir.resolve("kernal-318004-05.bin")), "Run FetchRoms.java for firmware tests");
      var b = new InProcessPlus4Runtime(model, Plus4Roms.load(dir, model));
      b.runFrames(20);
      var prompt = b.fork();
      b.setKey(1, 2, true); // A
      b.runFrames(4);
      b.setKey(1, 2, false);
      b.runFrames(4);
      assertTrue(String.join("\n", b.screenRows()).contains("\nA "));
      assertTrue(b.irqCount() > prompt.irqCount());

      // No BASIC stub. The editor must execute SYS8192.
      prompt.autostart(HexFormat.of().parseHex("0020a9188d000c4c0520"), null);
      prompt.runFrames(5);
      assertEquals(24, prompt.read(0xc00));
   }
}
