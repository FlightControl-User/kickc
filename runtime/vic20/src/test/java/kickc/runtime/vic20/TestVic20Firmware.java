package kickc.runtime.vic20;

import kickc.runtime.diskdrive.c1541.C1541;
import kickc.runtime.diskdrive.c1541.C1541Roms;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HexFormat;

import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Optional integration with unmodified firmware. The synthetic board tests need no ROM files. */
class TestVic20Firmware {
   private static InProcessVic20Runtime boot(Vic20Model model) {
      try {
         return new InProcessVic20Runtime(model);
      } catch(IOException missing) {
         return org.junit.jupiter.api.Assumptions.abort(missing.getMessage());
      }
   }

   /** One tokenized BASIC line numbered 10. */
   private static byte[] basic(int start, String body) {
      byte[] bytes = HexFormat.of().parseHex("000000000a00" + body + "000000");
      int next = start + bytes.length - 4;
      bytes[0] = (byte)start;
      bytes[1] = (byte)(start >>> 8);
      bytes[2] = (byte)next;
      bytes[3] = (byte)(next >>> 8);
      return bytes;
   }

   @Test void bootsAndRunsBasicInEachLayout() {
      for(var model : Vic20Model.all()) {
         var board = boot(model);
         board.autostart(basic(model.basicStart(), "99224f4b22"), null); // PRINT"OK"
         String text = model.title() + "\n" + board.screenText();
         assertTrue(text.contains("READY."), text);
         assertEquals(model.basicStart(), board.peek(43) | board.peek(44) << 8, text);
         boolean high = model.memory().hasBlock(1);
         assertEquals(high ? 0x1000 : 0x1e00, board.screenAddress(), text);
         assertEquals(high ? 0x9400 : 0x9600, board.colorAddress(), text);
         int end = high ? 0x4000 : 0x1e00;
         if(high && model.memory().hasBlock(2)) end = model.memory().hasBlock(3) ? 0x8000 : 0x6000;
         assertTrue(text.contains((end - model.basicStart()) + " BYTES FREE"), text);
         assertEquals(CYCLE_BUDGET, board.runFrames(12).stopReason());
         assertTrue(board.screenText().contains("OK"), model.title() + "\n" + board.screenText());
         assertTrue(board.irqCount() > 0);
      }
   }

   @Test void sysExecutesInBlockFiveAndReturnsToBasic() {
      var board = boot(Vic20Model.parse("vic20_b5"));
      board.autostart(HexFormat.of().parseHex("00a0a95a8d3c0360"), null);
      assertEquals(CYCLE_BUDGET, board.runFrames(12).stopReason());
      assertEquals(0x5a, board.peek(0x033c), board.screenText());
      assertTrue(board.screenText().contains("SYS40960"));
   }

   @Test void readsStatusFromStock1541OverTheSerialBus() throws IOException {
      var directory = C1541Roms.findDirectory();
      assumeTrue(directory != null, "Install the 1541 ROM");
      var board = boot(Vic20Model.PAL);
      board.attachDrive(new C1541(C1541Roms.load(directory)));
      // OPEN15,8,15:INPUT#15,E$,M$,T$,S$:CLOSE15:PRINT E$;M$
      board.autostart(basic(0x1001, "9f31352c382c31353a8431352c45242c4d242c54242c53243aa031353a9945243b4d24"), null);
      var saved = board.fork();
      assertNotSame(board.drive8(), saved.drive8());
      for(int frame = 0; frame < 150 && !board.screenText().contains("73CBM DOS V2.6 1541"); frame += 25)
         assertEquals(CYCLE_BUDGET, board.runFrames(25).stopReason());
      assertTrue(board.screenText().contains("73CBM DOS V2.6 1541"), board.screenText());
   }
}
