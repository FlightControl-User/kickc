package kickc.runtime.c64;

import kickc.runtime.KeyboardLayout;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Canvas;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;

import static java.awt.event.KeyEvent.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestC64Keyboard {
   private final InProcessC64Runtime machine = new InProcessC64Runtime(
         new C64Roms(new byte[8192], new byte[8192], new byte[4096]));
   private final C64Keyboard keyboard = new C64Keyboard(machine);
   private final Canvas source = new Canvas();

   @BeforeEach
   void selectLayout() {
      keyboard.setJoysticks(null);
      keyboard.setLayout(KeyboardLayout.US);
   }

   private KeyEvent key(int event, int code, int location) {
      return new KeyEvent(source, event, 0, 0, code, CHAR_UNDEFINED, location);
   }

   private void press(int code) {
      keyboard.keyPressed(key(KEY_PRESSED, code, KEY_LOCATION_STANDARD));
   }

   private void press(int code, char ch, int modifiers) {
      keyboard.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, modifiers, code, ch, KEY_LOCATION_STANDARD));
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

   @Test
   void usPunctuationUsesC64ShiftAndRestoresTheHeldHostShift() {
      press(VK_SHIFT);
      press(VK_2, '@', SHIFT_DOWN_MASK);
      assertEquals(0xbf, scan(5)); // unshifted @
      assertEquals(0xff, scan(7));
      assertEquals(0xff, scan(1));
      release(VK_2);
      assertEquals(0x7f, scan(1));
      press(VK_QUOTE, '"', SHIFT_DOWN_MASK);
      assertEquals(0xf7, scan(7)); // Shift + 2
      release(VK_SHIFT);
      assertEquals(0x7f, scan(1));
      release(VK_QUOTE);
      assertEquals(0xff, scan(1));
      assertEquals(0xff, scan(7));
   }

   @Test
   void belgianNumberRowSynthesizesAndSuppressesShift() {
      keyboard.setLayout(KeyboardLayout.BE);
      press(VK_1); // No character delivered by the host. The layout supplies '&'.
      assertEquals(0xf7, scan(2)); // Shift + 6
      assertEquals(0x7f, scan(1));
      release(VK_1);
      press(VK_SHIFT);
      press(VK_1, '1', SHIFT_DOWN_MASK);
      assertEquals(0xfe, scan(7));
      assertEquals(0xff, scan(1));
      keyboard.focusLost(null);
      assertEquals(0xff, scan(7));
      assertEquals(0xff, scan(1));
   }

   @Test
   void belgianAltGrDoesNotHoldControlOrCommodore() {
      keyboard.setLayout(KeyboardLayout.BE);
      press(VK_CONTROL);
      press(VK_ALT_GRAPH);
      press(VK_2, '@', CTRL_DOWN_MASK | ALT_DOWN_MASK | ALT_GRAPH_DOWN_MASK);
      assertEquals(0xbf, scan(5));
      assertEquals(0xff, scan(7));
      release(VK_2);
      assertEquals(0xff, scan(5));
      assertEquals(0xff, scan(7));
      release(VK_ALT_GRAPH);
      release(VK_CONTROL);
      press(VK_ALT);
      assertEquals(0xdf, scan(7)); // Ordinary Alt is still Commodore.
      release(VK_ALT);
      press(VK_E, '€', CTRL_DOWN_MASK | ALT_DOWN_MASK | ALT_GRAPH_DOWN_MASK);
      assertEquals(0xff, scan(1)); // No PETSCII equivalent.
   }

   @Test
   void changingLayoutReleasesMappedKeysAndRestore() {
      keyboard.setLayout(KeyboardLayout.BE);
      press(VK_Q, 'a', 0);
      press(VK_F12);
      assertEquals(0xfb, scan(1));
      assertTrue(machine.restorePressed());
      keyboard.setLayout(KeyboardLayout.US);
      assertEquals(0xff, scan(1));
      assertFalse(machine.restorePressed());
      press(VK_Q);
      assertEquals(0xbf, scan(7));
   }
}
