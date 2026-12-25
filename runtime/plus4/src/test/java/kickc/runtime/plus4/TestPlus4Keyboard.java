package kickc.runtime.plus4;

import kickc.runtime.JoystickBridge;
import kickc.runtime.KeyboardLayout;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Canvas;
import java.awt.event.KeyEvent;

import static java.awt.event.KeyEvent.*;
import static org.junit.jupiter.api.Assertions.*;

class TestPlus4Keyboard {
   private final Canvas source = new Canvas();
   private final Plus4Keyboard.Inputs inputs = new Plus4Keyboard.Inputs();
   private final Plus4Keyboard keyboard = new Plus4Keyboard(inputs::setKey);

   @BeforeEach void setup() {
      keyboard.setLayout(KeyboardLayout.US);
   }

   private void press(int code) {
      keyboard.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, 0, code, CHAR_UNDEFINED));
   }

   private void release(int code) {
      keyboard.keyReleased(new KeyEvent(source, KEY_RELEASED, 0, 0, code, CHAR_UNDEFINED));
   }

   @Test void cursorKeysHaveDedicatedSwitchesAndStopIsSeparateFromEscape() {
      press(VK_UP);
      press(VK_LEFT);
      press(VK_ESCAPE);
      press(VK_TAB);
      assertEquals(0xff, inputs.read(0xfd, 0xff)); // No synthesized Shift.
      assertEquals(0xf7, inputs.read(0xdf, 0xff));
      assertEquals(0xee, inputs.read(0xbf, 0xff));
      assertEquals(0x7f, inputs.read(0x7f, 0xff));
      assertEquals(0x66, inputs.read(0, 0xff));
      keyboard.focusLost(null);
      assertEquals(0xff, inputs.read(0, 0));
   }

   @Test void functionKeysShareShiftAndHelp() {
      press(VK_F5);
      press(VK_F7);
      press(VK_HELP);
      assertEquals(0xd7, inputs.read(0xfe, 0xff));
      assertEquals(0x7f, inputs.read(0xfd, 0xff));
      release(VK_F5);
      assertEquals(0xf7, inputs.read(0xfe, 0xff));
      assertEquals(0x7f, inputs.read(0xfd, 0xff));
      release(VK_F7);
      assertEquals(0xf7, inputs.read(0xfe, 0xff));
      assertEquals(0xff, inputs.read(0xfd, 0xff));
      release(VK_HELP);
      assertEquals(0xff, inputs.read(0, 0xff));
   }

   @Test void hostLayoutConvertsShiftedNumbersAndPunctuation() {
      press(VK_SHIFT);
      keyboard.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, SHIFT_DOWN_MASK, VK_2, '@'));
      assertEquals(0x7f, inputs.read(0xfe, 0xff));
      assertEquals(0xff, inputs.read(0xfd, 0xff));
      release(VK_2);
      assertEquals(0x7f, inputs.read(0xfd, 0xff));
      keyboard.setLayout(KeyboardLayout.BE);
      assertEquals(0xff, inputs.read(0, 0xff));
      press(VK_3); // Belgian 3 produces a quotation mark.
      assertEquals(0xf7, inputs.read(0x7f, 0xff));
      assertEquals(0x7f, inputs.read(0xfd, 0xff));
   }

   @Test void joystickSelectionAndFireLinesAreIndependentOfTheKeyboard() {
      press(VK_SPACE);
      inputs.setJoystick(1, JoystickBridge.DOWN | JoystickBridge.FIRE);
      inputs.setJoystick(2, JoystickBridge.LEFT | JoystickBridge.FIRE);
      assertEquals(0xff, inputs.read(0xff, 0xff));
      assertEquals(0xef, inputs.read(0x7f, 0xff));
      assertEquals(0xbd, inputs.read(0xff, 0xfb));
      assertEquals(0x7b, inputs.read(0xff, 0xfd));
      assertEquals(0x29, inputs.read(0x7f, 0));
      var checkpoint = new Plus4Keyboard.Inputs();
      checkpoint.copyStateFrom(inputs);
      release(VK_SPACE);
      inputs.setJoystick(1, 0);
      inputs.setJoystick(2, 0);
      assertEquals(0xff, inputs.read(0, 0));
      assertEquals(0x29, checkpoint.read(0, 0));
   }
}
