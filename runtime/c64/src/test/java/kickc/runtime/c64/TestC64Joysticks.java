package kickc.runtime.c64;

import kickc.runtime.JoystickBridge;
import kickc.runtime.KeyboardLayout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Canvas;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;

import static java.awt.event.KeyEvent.*;
import static kickc.runtime.JoystickBridge.Source.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Drive the display's input adapter and read the joystick pins through CIA1. */
class TestC64Joysticks {
   private final InProcessC64Runtime machine = new InProcessC64Runtime(
         new C64Roms(new byte[8192], new byte[8192], new byte[4096]));
   private final C64Keyboard keyboard = new C64Keyboard(machine);
   private final JoystickBridge joysticks = keyboard.joysticks();
   private final Canvas source = new Canvas();

   @BeforeEach
   void setup() {
      joysticks.setSource(1, NONE);
      joysticks.setSource(2, NONE);
      keyboard.setLayout(KeyboardLayout.US);
      machine.resetTo(0x0800);
      int[] program = {
            0xad, 0x01, 0xdc, 0x8d, 0, 4, // LDA $DC01 / STA $0400 (port 1)
            0xad, 0x00, 0xdc, 0x8d, 1, 4, // LDA $DC00 / STA $0401 (port 2)
            0x4c, 0, 8                    // JMP $0800
      };
      for(int i = 0; i < program.length; i++) machine.write(0x0800 + i, program[i]);
   }

   @AfterEach
   void close() {
      joysticks.close();
   }

   private void assertPorts(int port1, int port2) {
      for(int i = 0; i < 5; i++) machine.step();
      assertEquals(port1, machine.peek(0x0400), "CIA1 port B / joystick 1");
      assertEquals(port2, machine.peek(0x0401), "CIA1 port A / joystick 2");
   }

   private KeyEvent key(int event, int code) {
      int location = code >= VK_NUMPAD0 && code <= VK_NUMPAD9 ? KEY_LOCATION_NUMPAD : KEY_LOCATION_STANDARD;
      return new KeyEvent(source, event, 0, 0, code, CHAR_UNDEFINED, location);
   }

   private void press(int... codes) {
      for(int code : codes) keyboard.keyPressed(key(KEY_PRESSED, code));
   }

   private void release(int... codes) {
      for(int code : codes) keyboard.keyReleased(key(KEY_RELEASED, code));
   }

   @Test
   void swapRoutesHeldDirectionsAndFireToTheOtherPort() {
      joysticks.setSource(1, ARROWS);
      joysticks.setSource(2, NUMPAD);
      assertPorts(0xff, 0xff);
      press(VK_UP, VK_LEFT, VK_SPACE, VK_NUMPAD2, VK_NUMPAD6);
      assertPorts(0xea, 0xf5);
      joysticks.swap();
      assertPorts(0xf5, 0xea);
      release(VK_SPACE, VK_NUMPAD2);
      press(VK_NUMPAD0);
      assertPorts(0xe7, 0xfa);
      release(VK_UP, VK_LEFT, VK_NUMPAD0, VK_NUMPAD6);
      assertPorts(0xff, 0xff);
   }

   @Test
   void letterControlsFollowTheLayoutAndReleaseWhenItChanges() {
      joysticks.setSource(2, LETTERS);
      press(VK_W, VK_A, VK_F);
      assertPorts(0xff, 0xea);
      keyboard.setLayout(KeyboardLayout.BE);
      assertPorts(0xff, 0xff);
      press(VK_Z, VK_Q, VK_F);
      assertPorts(0xff, 0xea);
      release(VK_Z, VK_Q, VK_F);
      press(VK_S, VK_D);
      assertPorts(0xff, 0xf5);
   }

   @Test
   void capturedKeysDoNotAlsoCloseKeyboardSwitches() {
      joysticks.setSource(2, LETTERS);
      machine.write(0xdc02, 0xff);
      machine.write(0xdc00, 0); // Scan all keyboard columns at once.
      press(VK_W, VK_A, VK_F);
      assertEquals(0xff, machine.read(0xdc01));
      release(VK_W, VK_A, VK_F);
      joysticks.setSource(2, NONE);
      press(VK_W);
      assertEquals(0xfd, machine.read(0xdc01)); // W closes row 1 again.
   }

   @Test
   void losingFocusReleasesBothPlayersEvenAfterAutoRepeat() {
      joysticks.setSource(1, LETTERS);
      joysticks.setSource(2, ARROWS);
      press(VK_S, VK_F, VK_RIGHT, VK_RIGHT, VK_SPACE);
      assertPorts(0xed, 0xe7);
      keyboard.focusLost(new FocusEvent(source, FocusEvent.FOCUS_LOST));
      assertPorts(0xff, 0xff);
      press(VK_RIGHT, VK_RIGHT);
      release(VK_RIGHT);
      assertPorts(0xff, 0xff);
   }
}
