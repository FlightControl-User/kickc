package kickc.runtime.c128;

import kickc.runtime.KeyboardLayout;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Canvas;
import java.awt.event.KeyEvent;
import java.util.ArrayList;

import static java.awt.event.KeyEvent.*;
import static org.junit.jupiter.api.Assertions.*;

class TestC128Keyboard {
   private final InProcessC128Runtime machine = new InProcessC128Runtime(
         new C128Roms(new byte[16384], new byte[16384], new byte[16384], new byte[8192]));
   private final C128Keyboard keyboard = new C128Keyboard(machine);
   private final Canvas source = new Canvas();

   @BeforeEach
   void setup() {
      keyboard.setJoysticks(null);
      keyboard.setLayout(KeyboardLayout.US);
      machine.write(0xdc02, 0xff);
      machine.write(0xdc00, 0xff);
   }

   private void key(int action, int code, int location) {
      var event = new KeyEvent(source, action, 0, 0, code, CHAR_UNDEFINED, location);
      if(action == KEY_PRESSED) keyboard.keyPressed(event);
      else keyboard.keyReleased(event);
   }

   private void press(int code) { key(KEY_PRESSED, code, KEY_LOCATION_STANDARD); }
   private void release(int code) { key(KEY_RELEASED, code, KEY_LOCATION_STANDARD); }

   private int rows(int select) {
      machine.write(0xd02f, select);
      return machine.read(0xdc01);
   }

   @Test void cursorKeysChangeMatrixAfterGo64AndReleaseTheOriginalSwitch() {
      boolean[] c64 = {false};
      var input = new C128Keyboard(machine::setKey, machine::setRestorePressed, machine::setExtraKey,
            machine::setCapsLock, () -> c64[0]);
      input.setLayout(KeyboardLayout.US);
      var down = new KeyEvent(source, KEY_PRESSED, 0, 0, VK_RIGHT, CHAR_UNDEFINED);
      var up = new KeyEvent(source, KEY_RELEASED, 0, 0, VK_RIGHT, CHAR_UNDEFINED);
      input.keyPressed(down);
      assertEquals(0xbf, rows(3));
      c64[0] = true;
      input.keyReleased(up);
      assertEquals(0xff, rows(3));
      machine.write(0xdc00, 0xfe);
      input.keyPressed(down);
      assertEquals(0xfb, rows(7));
      input.keyReleased(up);
      assertEquals(0xff, rows(7));
   }

   @Test
   void debuggerCanQueueSwitchChangesAndReleaseEachHeldSwitchOnce() {
      var queue = new ArrayList<Runnable>();
      var input = new C128Keyboard(
            (column, row, down) -> queue.add(() -> machine.setKey(column, row, down)),
            down -> queue.add(() -> machine.setRestorePressed(down)),
            (column, row, down) -> queue.add(() -> machine.setExtraKey(column, row, down)),
            down -> queue.add(() -> machine.setCapsLock(down)));
      assertNull(input.joysticks());
      machine.write(0, 0);
      machine.write(0xdc00, 0xfd);
      for(int key : new int[]{VK_A, VK_F12, VK_F9, VK_HELP, VK_F9, VK_CAPS_LOCK})
         input.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, 0, key, CHAR_UNDEFINED));
      assertEquals(4, queue.size());
      assertFalse(machine.restorePressed());
      assertEquals(0xff, rows(6));
      queue.forEach(Runnable::run);
      queue.clear();
      assertTrue(machine.restorePressed());
      assertEquals(0xfa, rows(6));
      assertEquals(0, machine.read(1) & 0x40);

      input.focusLost(null);
      assertEquals(3, queue.size());
      queue.forEach(Runnable::run);
      assertFalse(machine.restorePressed());
      assertEquals(0xff, rows(6));
      assertEquals(0, machine.read(1) & 0x40);
   }

   @Test
   void extendedSwitchesRequireASelectedVicColumn() {
      press(VK_F9);
      press(VK_TAB);
      press(VK_PAGE_DOWN);
      press(VK_LEFT);
      assertEquals(0xff, rows(7));
      assertEquals(0xf6, rows(6));
      assertEquals(0xf7, rows(5));
      assertEquals(0xdf, rows(3));
      assertEquals(0xd6, rows(0));
      machine.write(0xdc00, 0);
      assertEquals(0xff, rows(7)); // Dedicated cursor, no synthesized Shift + Right.
      press(VK_F12);
      assertTrue(machine.restorePressed());
      keyboard.focusLost(null);
      assertFalse(machine.restorePressed());
      assertEquals(0xff, rows(0));
   }

   @Test
   void keypadAndOrdinaryReturnCanBeHeldIndependently() {
      press(VK_ENTER);
      key(KEY_PRESSED, VK_ENTER, KEY_LOCATION_NUMPAD);
      key(KEY_PRESSED, VK_NUMPAD8, KEY_LOCATION_NUMPAD);
      key(KEY_PRESSED, VK_NUMPAD8, KEY_LOCATION_NUMPAD);
      key(KEY_PRESSED, VK_DECIMAL, KEY_LOCATION_NUMPAD);
      assertEquals(0xed, rows(4));
      assertEquals(0xfb, rows(3));
      machine.write(0xdc00, 0xfe);
      assertEquals(0xfd, rows(7));
      release(VK_ENTER);
      key(KEY_RELEASED, VK_NUMPAD8, KEY_LOCATION_NUMPAD);
      assertEquals(0xef, rows(4));
      keyboard.setLayout(KeyboardLayout.BE);
      assertEquals(0xff, rows(0));
   }

   @Test
   void capsLockLatchesOnTheProcessorPortAndDoesNotSynthesizeShift() {
      machine.write(0, 0);
      assertEquals(0x40, machine.read(1) & 0x40);
      press(VK_CAPS_LOCK);
      press(VK_CAPS_LOCK);
      release(VK_CAPS_LOCK);
      assertEquals(0, machine.read(1) & 0x40);
      keyboard.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, 0, VK_A, 'A', KEY_LOCATION_STANDARD));
      machine.write(0xdc00, 0xfd);
      assertEquals(0xfb, rows(7));
      keyboard.focusLost(null);
      assertEquals(0xff, rows(7));
      assertEquals(0, machine.read(1) & 0x40);
      press(VK_CAPS_LOCK);
      assertEquals(0x40, machine.read(1) & 0x40);
   }
}
