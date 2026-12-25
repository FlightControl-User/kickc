package kickc.runtime.vic20;

import kickc.ic.IcModules;
import kickc.ic.Via;
import kickc.runtime.KeyboardLayout;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Canvas;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.List;

import static java.awt.event.KeyEvent.*;
import static kickc.runtime.JoystickBridge.*;
import static kickc.runtime.diskdrive.iec.IecDrive.*;
import static org.junit.jupiter.api.Assertions.*;

class TestVic20Io {
   private final Via.Module via = IcModules.discover().require(Via.Module.class, "mos6522");
   private final Via first = via.create(), second = via.create();
   private int bus;
   private final Vic20Io io = new Vic20Io(first, second, () -> bus);
   private final Vic20Keyboard keyboard = new Vic20Keyboard(io::setKey, io::setRestorePressed);
   private final Canvas source = new Canvas();

   @BeforeEach void setup() {
      keyboard.setLayout(KeyboardLayout.US);
      first.write(3, 0x80); // VIA1 PA7 = ATN output, all other lines inputs.
      second.write(12, 0xcc); // Release IEC CLK and DATA.
      second.write(2, 0xff); // VIC KERNAL drives keyboard columns on VIA2 PB.
   }

   private void press(int code) {
      keyboard.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, 0, code, CHAR_UNDEFINED));
   }

   private int scan(int column) {
      second.write(0, 0xff ^ (1 << column));
      return second.read(1);
   }

   @Test void kernalScansHostKeystrokesAndBasicEvaluatesTheTypedExpression() {
      for(var model : List.of(Vic20Model.PAL, Vic20Model.NTSC)) {
         InProcessVic20Runtime board;
         try {
            board = new InProcessVic20Runtime(model);
         } catch(IOException missing) {
            org.junit.jupiter.api.Assumptions.abort(missing.getMessage());
            return;
         }
         var input = new Vic20Keyboard(board);
         input.setJoysticks(null);
         input.setLayout(KeyboardLayout.US);
         for(int frame = 0; frame < 300 && !board.screenText().contains("READY."); frame += 5)
            board.runFrames(5);
         assertTrue(board.screenText().contains("READY."), model.title() + "\n" + board.screenText());
         // Type ?1+2 and Return through the physical matrix, including Shift+slash.
         for(int code : new int[]{VK_SLASH, VK_1, VK_ADD, VK_2, VK_ENTER}) {
            int modifiers = code == VK_SLASH ? SHIFT_DOWN_MASK : 0;
            input.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, modifiers, code, CHAR_UNDEFINED));
            board.runFrames(3);
            input.keyReleased(new KeyEvent(source, KEY_RELEASED, 0, modifiers, code, CHAR_UNDEFINED));
            board.runFrames(3);
         }
         String screen = board.screenText();
         assertTrue(screen.contains("?1+2"), model.title() + "\n" + screen);
         assertTrue(screen.contains("\n 3 "), model.title() + "\n" + screen);
      }
   }

   @Test void scansVicColumnsAndRowsIncludingRewiredKeys() {
      press(VK_ESCAPE); // RUN/STOP
      press(VK_A);
      press(VK_F7);
      assertEquals(0xfe, scan(3));
      assertEquals(0xfd, scan(2));
      assertEquals(0x7f, scan(7));
      assertEquals(0xff, scan(0));
      keyboard.focusLost(null);
      press(VK_F2); // Shift + F1
      assertEquals(0xfd, scan(3));
      assertEquals(0x7f, scan(4));
      keyboard.focusLost(null);
      press(VK_2);
      press(VK_BACK_SPACE);
      assertEquals(0xfe, scan(7));
      assertEquals(0x7f, scan(0));
   }

   @Test void reversedScanPropagatesThroughMultipleSwitches() {
      second.write(2, 0);
      second.write(3, 0xff);
      second.write(1, 0xfe); // Ground row 0.
      press(VK_1); // column 0, row 0
      press(VK_3); // column 0, row 1
      press(VK_W); // column 1, row 1
      assertEquals(0xfc, second.read(0)); // ghost key in column 1
      keyboard.focusLost(null);
      assertEquals(0xff, second.read(0));
   }

   @Test void restoreUsesVia1Ca1AndAcknowledgesOnlyOnHandshake() {
      first.write(14, 0x82);
      press(VK_F12);
      io.tick();
      assertTrue(first.irq());
      assertFalse(second.irq());
      first.peek(1);
      first.read(15);
      assertTrue(first.irq());
      first.read(1);
      io.tick();
      assertFalse(first.irq());
      keyboard.focusLost(null);
      io.tick();
      assertFalse(io.restorePressed());
      press(VK_F12);
      io.tick();
      assertTrue(first.irq());
   }

   @Test void joystickSpansBothViasAndSharesLightPenAndKeyboardWires() {
      io.setJoystick(1, UP | RIGHT);
      io.setJoystick(2, FIRE);
      assertEquals(0x5b, first.peek(15));
      assertTrue(io.tick());
      assertFalse(io.tick());
      second.write(0, 0xff);
      assertEquals(0xff, second.peek(0)); // PB7 is still an output.
      second.write(2, 0x7f);
      assertEquals(0x7f, second.peek(0));
      press(VK_2);
      assertEquals(0xfe, second.peek(1));
      io.setJoystick(1, DOWN | LEFT);
      assertEquals(0xff, second.peek(1));
      io.setJoystick(2, 0);
      io.setTapeSense(true);
      assertEquals(0x27, first.peek(1));
      assertFalse(io.tick());
      first.write(3, 0xa0); // Ground PA5 from the CPU.
      assertTrue(io.tick());
   }

   @Test void iecLinesAreInvertedOnOutputAndSharedOnInput() {
      assertEquals(0, io.serialOutputs());
      assertEquals(3, first.peek(15) & 3);
      first.write(15, 0x80);
      second.write(12, 0xce);
      assertEquals(ATN | CLK, io.serialOutputs());
      assertEquals(2, first.peek(15) & 3);
      bus = DATA | SRQ;
      second.write(14, 0x90);
      io.tick();
      assertTrue(second.irq());
      assertEquals(0, first.peek(15) & 3);
      second.read(0);
      assertFalse(second.irq());
      first.write(15, 0);
      second.write(12, 0xec);
      assertEquals(DATA, io.serialOutputs());
      assertEquals(1, first.peek(15) & 3);
   }

   @Test void checkpointCopiesInputsWithoutSharingPinsOrRetriggeringEdges() {
      press(VK_ESCAPE);
      io.setJoystick(2, FIRE);
      assertTrue(io.tick());
      var saved1 = via.create();
      var saved2 = via.create();
      var saved = new Vic20Io(saved1, saved2, () -> CLK);
      saved.copyStateFrom(io);
      keyboard.focusLost(null);
      io.setJoystick(2, 0);
      assertFalse(saved.tick());
      assertEquals(0x5e, saved1.peek(15));
      assertEquals(0x7f, first.peek(15));
      saved2.write(0, 0xf7);
      assertEquals(0xfe, saved2.read(1));
      assertEquals(0xff, scan(3));
      saved.reset();
      assertEquals(0, saved2.peek(2));
      assertEquals(0xff, second.peek(2));
   }
}
