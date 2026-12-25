package kickc.debugger.cbm2;

import kickc.runtime.c64.C64Audio;
import kickc.runtime.cbm2.Cbm2Model;
import kickc.runtime.cbm2.Cbm2Roms;
import kickc.runtime.cbm2.InProcessCbm2Runtime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class Cbm2TargetTest {
   @ParameterizedTest @EnumSource(Cbm2Model.class)
   void rewindAcrossExecutionBankChange(Cbm2Model model) throws IOException {
      byte[] kernal = new byte[8192];
      kernal[0x1ffd] = (byte)0xe0;
      kernal[0] = (byte)0xa9; // LDA #programBank
      kernal[1] = (byte)model.programBank();
      kernal[2] = (byte)0x85; // STA $00
      var roms = new Cbm2Roms(model, new byte[16384], kernal, new byte[4096]);
      var board = new InProcessCbm2Runtime(roms);
      board.writeBank(model.programBank(), 0xe004, 0xea);
      var target = new Cbm2Target(null, null, board, new C64Audio.Controls());
      var saved = target.fork();
      assertEquals(15, target.devices().execution());
      assertEquals(0xe000, target.pc());
      target.step();
      target.step();
      assertEquals(model.programBank(), target.devices().execution());
      assertEquals(0xea, target.memory()[0xe004] & 255);
      assertEquals(15, saved.devices().execution());
      target.restore(saved);
      assertEquals(0xe000, target.pc());
      assertEquals(0, target.memory()[0xe004]);
      target.step();
      target.reset();
      assertEquals(0xe000, target.pc());
   }
}
