package kickc.runtime;

import picocli.CommandLine;

import java.awt.event.KeyEvent;
import java.util.Locale;
import java.util.prefs.Preferences;

import static java.awt.event.KeyEvent.*;

/** Host layout, independent of how a machine represents a pressed key. */
public enum KeyboardLayout {
   US("US QWERTY", "0123456789", ")!@#$%^&*("),
   BE("Belgian AZERTY", "à&é\"'(§è!ç", "0123456789");

   final String label;
   private final String plain, shifted;

   KeyboardLayout(String label, String plain, String shifted) {
      this.label = label;
      this.plain = plain;
      this.shifted = shifted;
   }

   public static KeyboardLayout preferred() {
      var fallback = "BE".equals(Locale.getDefault().getCountry()) ? BE : US;
      String name = Preferences.userNodeForPackage(KeyboardLayout.class).get("keyboardLayout", fallback.name());
      for(var layout : values()) if(layout.name().equals(name)) return layout;
      return fallback;
   }

   void remember() {
      Preferences.userNodeForPackage(KeyboardLayout.class).put("keyboardLayout", name());
   }

   public static final class Converter implements CommandLine.ITypeConverter<KeyboardLayout> {
      @Override public KeyboardLayout convert(String value) {
         return switch(value.toLowerCase(Locale.ROOT)) {
            case "us", "qwerty", "qwerty-us" -> US;
            case "be", "azerty", "azerty-be" -> BE;
            default -> throw new CommandLine.TypeConversionException("Expected us or be");
         };
      }
   }

   public boolean altGr(KeyEvent event) {
      return event.isAltGraphDown() || (this == BE && event.isControlDown() && event.isAltDown());
   }

   /** AWT already translates host letters to logical keys, including A/Q and Z/W. */
   char printable(KeyEvent event) {
      char ch = event.getKeyChar();
      if(ch != CHAR_UNDEFINED && !Character.isISOControl(ch)) return ch;
      int key = event.getKeyCode();
      boolean shift = event.isShiftDown();
      if(altGr(event)) {
         if(this != BE) return 0;
         return switch(key) {
            case VK_1 -> '|';
            case VK_2 -> '@';
            case VK_3 -> '#';
            case VK_4, VK_9 -> '{';
            case VK_5, VK_DEAD_CIRCUMFLEX -> '[';
            case VK_6 -> '^';
            case VK_0 -> '}';
            case VK_DOLLAR -> ']';
            case VK_LESS -> '\\';
            default -> 0;
         };
      }
      if(ch != CHAR_UNDEFINED) return 0;
      if(key >= VK_0 && key <= VK_9) return (shift ? shifted : plain).charAt(key - VK_0);
      if(key >= VK_NUMPAD0 && key <= VK_NUMPAD9) return (char)('0' + key - VK_NUMPAD0);
      if(key >= VK_A && key <= VK_Z) return (char)((shift ? 'A' : 'a') + key - VK_A);
      return switch(key) {
         case VK_SPACE -> ' ';
         case VK_COMMA -> shift ? (this == BE ? '?' : '<') : ',';
         case VK_PERIOD -> shift ? '>' : '.';
         case VK_SEMICOLON -> shift ? (this == BE ? '.' : ':') : ';';
         case VK_COLON -> this == BE && shift ? '/' : ':';
         case VK_EQUALS -> shift ? '+' : '=';
         case VK_DOLLAR -> this == BE && shift ? '*' : '$';
         case VK_MINUS -> shift ? '_' : '-';
         case VK_SLASH -> shift ? '?' : '/';
         case VK_QUOTE -> shift ? '"' : '\'';
         case VK_LESS -> shift ? '>' : '<';
         case VK_DEAD_CIRCUMFLEX, VK_CIRCUMFLEX -> '^';
         case VK_ADD, VK_PLUS -> '+';
         case VK_SUBTRACT -> '-';
         case VK_DIVIDE -> '/';
         case VK_MULTIPLY, VK_ASTERISK -> '*';
         case VK_DECIMAL -> '.';
         case VK_AT -> '@';
         default -> 0;
      };
   }
}
