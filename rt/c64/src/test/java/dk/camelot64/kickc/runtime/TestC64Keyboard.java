package dk.camelot64.kickc.runtime;

import org.junit.jupiter.api.Test;

import java.awt.Canvas;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;

import static java.awt.event.KeyEvent.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TestC64Keyboard {
   private final InProcessC64Runtime machine = new InProcessC64Runtime(
         new C64Roms(new byte[8192], new byte[8192], new byte[4096]));
   private final C64Keyboard keyboard = new C64Keyboard(machine);
   private final Canvas source = new Canvas();

   private KeyEvent key(int event, int code, int location) {
      return new KeyEvent(source, event, 0, 0, code, CHAR_UNDEFINED, location);
   }

   private void press(int code) {
      keyboard.keyPressed(key(KEY_PRESSED, code, KEY_LOCATION_STANDARD));
   }

   private void release(int code) {
      keyboard.keyReleased(key(KEY_RELEASED, code, KEY_LOCATION_STANDARD));
   }

   private int scan(int column) {
      machine.write(0xdc02, 0xff);
      machine.write(0xdc00, 0xff ^ (1 << column));
      return machine.read(0xdc01);
   }

   @Test
   void readsActiveLowKeysAndIgnoresAutoRepeat() {
      press(VK_W);
      press(VK_A);
      press(VK_A);
      assertEquals(0xf9, scan(1));
      assertEquals(0xff, scan(0));
      release(VK_A);
      assertEquals(0xfd, scan(1));
      keyboard.focusLost(new FocusEvent(source, FocusEvent.FOCUS_LOST));
      assertEquals(0xff, scan(1));
   }

   @Test
   void shiftedCursorsAndFunctionKeysShareShift() {
      press(VK_LEFT);
      press(VK_F2);
      assertEquals(0xeb, scan(0));
      assertEquals(0x7f, scan(1));
      release(VK_F2);
      assertEquals(0xfb, scan(0));
      assertEquals(0x7f, scan(1));
      press(VK_SHIFT);
      release(VK_LEFT);
      assertEquals(0xff, scan(0));
      assertEquals(0x7f, scan(1));
      release(VK_SHIFT);
      assertEquals(0xff, scan(1));
   }

   @Test
   void separatesLeftAndRightShiftAndStopFromRestore() {
      keyboard.keyPressed(key(KEY_PRESSED, VK_SHIFT, KEY_LOCATION_LEFT));
      keyboard.keyPressed(key(KEY_PRESSED, VK_SHIFT, KEY_LOCATION_RIGHT));
      keyboard.keyReleased(key(KEY_RELEASED, VK_SHIFT, KEY_LOCATION_LEFT));
      assertEquals(0xff, scan(1));
      assertEquals(0xef, scan(6));
      press(VK_ESCAPE);
      press(VK_F12);
      assertEquals(0x7f, scan(7));
      release(VK_ESCAPE);
      assertEquals(0xff, scan(7));
      keyboard.focusLost(new FocusEvent(source, FocusEvent.FOCUS_LOST));
      assertEquals(0xff, scan(6));
   }
}
