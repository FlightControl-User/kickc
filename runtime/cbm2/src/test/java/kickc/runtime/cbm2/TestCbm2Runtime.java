package kickc.runtime.cbm2;

import kickc.runtime.InProcess6502Runtime.StopReason;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestCbm2Runtime {
   private static InProcessCbm2Runtime board(Cbm2Model model) {
      byte[] kernel = new byte[8192];
      // LDA #$42 / STA ($22),Y / INC $0200 / JMP $e004
      byte[] code = {(byte)0xa9, 0x42, (byte)0x91, 0x22, (byte)0xee, 0, 2, 0x4c, 4, (byte)0xe0};
      System.arraycopy(code, 0, kernel, 0, code.length);
      kernel[0x1ffd] = (byte)0xe0;
      return new InProcessCbm2Runtime(new Cbm2Roms(model, new byte[16384], kernel, new byte[4096]));
   }

   @ParameterizedTest @EnumSource(Cbm2Model.class)
   void bankedAccessAndCheckpoints(Cbm2Model model) {
      var machine = board(model);
      assertEquals(15, machine.executionBank());
      assertEquals(0xe000, machine.getProgramCounter());
      int program = model.programBank();
      machine.write(1, program);
      machine.write(0x22, 0x30);
      machine.write(0x23, 0x12);
      machine.step();
      machine.step();
      assertEquals(0x42, machine.peekBank(program, 0x1230));
      assertEquals(15, machine.executionBank());
      assertEquals(program, machine.indirectBank());
      machine.write(0x8000, 1);
      assertEquals(0, machine.peek(0x8000));
      for(int bank = 0; bank < 15; bank++) machine.writeBank(bank, 0x4567, bank);
      for(int bank = 0; bank < 15; bank++)
         assertEquals(model.hasRam(bank) ? bank : 255, machine.peekBank(bank, 0x4567));
      machine.tick();
      machine.tick();
      var saved = machine.fork();
      machine.step();
      machine.write(0x7ff, 99);
      machine.writeBank(program, 0x1230, 3);
      assertEquals(0x42, saved.peekBank(program, 0x1230));
      assertEquals(0, saved.peek(0x7ff));
      machine.restore(saved);
      saved.step();
      machine.step();
      assertEquals(saved.getCycles(), machine.getCycles());
      assertEquals(saved.peek(0x200), machine.peek(0x200));
      assertEquals(0x42, machine.peekBank(program, 0x1230));
   }

   @ParameterizedTest @EnumSource(Cbm2Model.class)
   void keyboardAndVideo(Cbm2Model model) {
      var machine = board(model);
      machine.write(0x23, 3); // Synthetic program stores into RAM, away from the bank registers.
      machine.write(0xdf04, 255);
      machine.write(0xdf01, 0xfd);
      machine.setKey(9, 3, true);
      assertEquals(0x37 | (model.highProfile() ? 192 : 0), machine.read(0xdf02));
      machine.setKey(9, 3, false);
      assertEquals(63, machine.read(0xdf02) & 63);
      machine.write(0xd000, 1);
      assertTrue(machine.screenRows()[0].startsWith("A"));
      machine.write(0xd400, 0xc3);
      assertEquals(model.vic() ? 3 : 0xc3, machine.peek(0xd400) & (model.vic() ? 15 : 255));
      assertEquals(StopReason.CYCLE_BUDGET, machine.runFrames(1).stopReason());
      assertTrue(machine.displayImage().getWidth() >= 320);
   }

   @Test void p500VideoBankAndJoysticks() {
      var machine = board(Cbm2Model.CBM510);
      machine.write(0xd818, 0x40);
      machine.write(0xd000, 1);
      machine.writeBank(0, 0x9000, 2);
      machine.write(0xdf05, 0xc0);
      machine.write(0xdf02, 0x80);
      machine.write(0xde06, 0xf3);
      assertEquals(1, machine.screenCode(0));
      machine.write(0xde06, 0xe3); // Matrix from bank 0, glyphs remain in character ROM.
      assertEquals(2, machine.screenCode(0));
      machine.setJoystick(1, 0x11);
      machine.setJoystick(2, 0x08);
      assertEquals(0x7e, machine.peek(0xdc01));
      assertEquals(0xbf, machine.peek(0xdc00));
   }

   @Test void aliases() {
      assertEquals(Cbm2Model.CBM510, Cbm2Model.parse("P500"));
      assertEquals(Cbm2Model.CBM610, Cbm2Model.parse("b128"));
      assertEquals(Cbm2Model.CBM720, Cbm2Model.parse("B256-80HP"));
      assertThrows(IllegalArgumentException.class, () -> Cbm2Model.parse("640"));
   }

   @ParameterizedTest @EnumSource(Cbm2Model.class)
   void realFirmware(Cbm2Model model) {
      Cbm2Roms firmware;
      try {
         firmware = Cbm2Roms.discover(model);
      } catch(IOException ex) {
         assumeTrue(false, ex.getMessage());
         return;
      }
      var machine = new InProcessCbm2Runtime(firmware);
      // 10 PRINT "AB" at the CBM-II BASIC text address $0003.
      byte[] prg = {3, 0, 13, 0, 10, 0, (byte)0x99, 34, 65, 66, 34, 0, 0, 0};
      machine.autostart(prg, null);
      var result = machine.runFrames(12);
      var text = String.join("\n", machine.screenRows());
      String details = model + " " + result + " IRQ " + machine.irqCount() + " CR " + machine.peek(0xde06)
            + " bank " + machine.executionBank() + " " + machine.indirectBank() + "\n" + text;
      assertEquals(StopReason.CYCLE_BUDGET, result.stopReason(), details);
      assertTrue(text.contains("READY."), details);
      assertTrue(text.contains("AB"), details);
      assertFalse(text.contains("BREAK"), details);
      assertTrue(machine.irqCount() > 0, details);
      machine.type("?2+3\r");
      machine.runFrames(12);
      assertTrue(String.join("\n", machine.screenRows()).contains(" 5 "), String.join("\n", machine.screenRows()));
   }
}
