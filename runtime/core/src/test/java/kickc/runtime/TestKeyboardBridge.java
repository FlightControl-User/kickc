package kickc.runtime;

import org.junit.jupiter.api.Test;

import java.awt.Canvas;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import static java.awt.event.KeyEvent.*;
import static org.junit.jupiter.api.Assertions.*;

class TestKeyboardBridge {
   private final Canvas source = new Canvas();
   private final List<Integer> input = new ArrayList<>();
   private final List<Boolean> stop = new ArrayList<>();
   private final CbmKeyboard keys = new CbmKeyboard(input::add, stop::add, KeyboardLayout.US);

   private void type(int code, int modifiers, char character) {
      keys.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, modifiers, code, character));
      if(character != CHAR_UNDEFINED)
         keys.keyTyped(new KeyEvent(source, KEY_TYPED, 0, modifiers, VK_UNDEFINED, character));
      keys.keyReleased(new KeyEvent(source, KEY_RELEASED, 0, modifiers, code, CHAR_UNDEFINED));
   }

   @Test
   void typingAndRepeatsSendOneCharacterPerPress() {
      type(VK_Q, 0, 'q');
      type(VK_2, SHIFT_DOWN_MASK, '@');
      type(VK_QUOTE, SHIFT_DOWN_MASK, '"');
      type(VK_A, CTRL_DOWN_MASK, 'a');
      type(VK_A, ALT_DOWN_MASK, 'a');
      type(VK_ENTER, 0, '\n');
      type(VK_F2, 0, CHAR_UNDEFINED);
      type(VK_F8, 0, CHAR_UNDEFINED);
      assertEquals(List.of(81, 64, 34, 13, 0x89, 0x8c), input);
   }

   @Test
   void belgianLettersAndAltGrUseLogicalCharacters() {
      keys.setLayout(KeyboardLayout.BE);
      type(VK_Q, 0, 'a');
      type(VK_A, 0, 'q');
      type(VK_Z, 0, 'z');
      type(VK_W, 0, 'w');
      type(VK_2, CTRL_DOWN_MASK | ALT_DOWN_MASK | ALT_GRAPH_DOWN_MASK, '@');
      type(VK_3, CTRL_DOWN_MASK | ALT_DOWN_MASK, '#');
      type(VK_2, 0, 'é');
      assertEquals(List.of(65, 81, 90, 87, 64, 35), input);
   }

   @Test
   void layoutsSupplyMissingCharactersAndReleaseHeldKeys() {
      type(VK_1, 0, CHAR_UNDEFINED);
      type(VK_2, SHIFT_DOWN_MASK, CHAR_UNDEFINED);
      keys.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, 0, VK_ESCAPE, (char)27));
      keys.setLayout(KeyboardLayout.BE);
      type(VK_1, 0, CHAR_UNDEFINED);
      type(VK_2, SHIFT_DOWN_MASK, CHAR_UNDEFINED);
      type(VK_3, 0, CHAR_UNDEFINED);
      type(VK_2, ALT_GRAPH_DOWN_MASK, CHAR_UNDEFINED);
      type(VK_COMMA, SHIFT_DOWN_MASK, CHAR_UNDEFINED);
      assertEquals(List.of(49, 64, 38, 50, 34, 64, 63), input);
      assertEquals(List.of(true, false), stop);
   }

   @Test
   void commandLineLayoutDoesNotChangeTheSavedPreference() {
      var layout = KeyboardLayout.preferred();
      var converter = new KeyboardLayout.Converter();
      assertSame(KeyboardLayout.US, converter.convert("us"));
      assertSame(KeyboardLayout.BE, converter.convert("AZERTY-BE"));
      assertThrows(picocli.CommandLine.TypeConversionException.class, () -> converter.convert("unknown"));
      assertSame(layout, KeyboardLayout.preferred());
   }
}
