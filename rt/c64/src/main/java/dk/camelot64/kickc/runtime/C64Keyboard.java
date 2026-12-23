package dk.camelot64.kickc.runtime;

import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

import static java.awt.event.KeyEvent.*;

/** Host keys wired to the CIA1 keyboard matrix and the separate RESTORE line. */
public final class C64Keyboard extends KeyAdapter implements FocusListener {
   // Each line is a port A bit, with port B bits 0..7 from left to right.
   private static final int[][] MATRIX = {
         {VK_BACK_SPACE, VK_ENTER, VK_RIGHT, VK_F7, VK_F1, VK_F3, VK_F5, VK_DOWN},
         {VK_3, VK_W, VK_A, VK_4, VK_Z, VK_S, VK_E, VK_SHIFT},
         {VK_5, VK_R, VK_D, VK_6, VK_C, VK_F, VK_T, VK_X},
         {VK_7, VK_Y, VK_G, VK_8, VK_B, VK_H, VK_U, VK_V},
         {VK_9, VK_I, VK_J, VK_0, VK_M, VK_K, VK_O, VK_N},
         {VK_PLUS, VK_P, VK_L, VK_MINUS, VK_PERIOD, VK_COLON, VK_AT, VK_COMMA},
         {VK_BACK_SLASH, VK_ASTERISK, VK_SEMICOLON, VK_HOME, VK_UNDEFINED, VK_EQUALS, VK_CIRCUMFLEX, VK_SLASH},
         {VK_1, VK_BACK_QUOTE, VK_CONTROL, VK_2, VK_SPACE, VK_ALT, VK_Q, VK_ESCAPE}
   };

   @FunctionalInterface
   public interface Matrix {
      void setKey(int column, int row, boolean pressed);
   }

   private final Matrix switches;
   private final java.util.function.Consumer<Boolean> restoreKey;
   private final Map<Integer, Long> held = new HashMap<>();
   private long matrix;
   private boolean restore;

   public C64Keyboard(InProcessC64Runtime machine) {
      this(machine::setKey, machine::setRestorePressed);
   }

   /** Debuggers can queue input on the emulation thread. */
   public C64Keyboard(Matrix switches, java.util.function.Consumer<Boolean> restoreKey) {
      this.switches = switches;
      this.restoreKey = restoreKey;
   }

   private static long key(int code) {
      for(int column = 0; column < 8; column++)
         for(int row = 0; row < 8; row++)
            if(MATRIX[column][row] == code)
               return 1L << (column * 8 + row);
      return 0;
   }

   private static long switches(KeyEvent event) {
      int code = event.getKeyCode();
      if(code >= VK_NUMPAD0 && code <= VK_NUMPAD9)
         code = VK_0 + code - VK_NUMPAD0;
      return switch(code) {
         case VK_UNDEFINED -> 0;
         case VK_SHIFT -> event.getKeyLocation() == KEY_LOCATION_RIGHT ? 1L << (6 * 8 + 4) : key(VK_SHIFT);
         case VK_DELETE -> key(VK_BACK_SPACE);
         case VK_INSERT -> key(VK_SHIFT) | key(VK_BACK_SPACE);
         case VK_LEFT, VK_KP_LEFT -> key(VK_SHIFT) | key(VK_RIGHT);
         case VK_UP, VK_KP_UP -> key(VK_SHIFT) | key(VK_DOWN);
         case VK_KP_RIGHT -> key(VK_RIGHT);
         case VK_KP_DOWN -> key(VK_DOWN);
         case VK_F2, VK_F4, VK_F6, VK_F8 -> key(VK_SHIFT) | key(code - 1);
         case VK_META, VK_ALT_GRAPH -> key(VK_ALT);
         case VK_ADD -> key(VK_PLUS);
         case VK_SUBTRACT -> key(VK_MINUS);
         case VK_DIVIDE -> key(VK_SLASH);
         case VK_MULTIPLY -> key(VK_ASTERISK);
         case VK_DECIMAL -> key(VK_PERIOD);
         case VK_OPEN_BRACKET -> key(VK_AT);
         case VK_CLOSE_BRACKET -> key(VK_ASTERISK);
         case VK_QUOTE -> key(VK_COLON);
         case VK_END -> key(VK_CIRCUMFLEX);
         default -> key(code);
      };
   }

   private static int hostKey(KeyEvent event) {
      return (event.getKeyCode() << 3) | event.getKeyLocation();
   }

   @Override
   public void keyPressed(KeyEvent event) {
      if(event.getKeyCode() == VK_F12) {
         if(!restore) restoreKey.accept(true);
         restore = true;
         return;
      }
      long keys = switches(event);
      if(keys != 0 && held.putIfAbsent(hostKey(event), keys) == null)
         update();
   }

   @Override
   public void keyReleased(KeyEvent event) {
      if(event.getKeyCode() == VK_F12)
         releaseRestore();
      else if(held.remove(hostKey(event)) != null)
         update();
   }

   // Multiple host keys may close the same switch, in particular left Shift.
   private void update() {
      long next = 0;
      for(long keys : held.values())
         next |= keys;
      for(long changed = matrix ^ next; changed != 0; changed &= changed - 1) {
         int index = Long.numberOfTrailingZeros(changed);
         switches.setKey(index / 8, index % 8, (next & (1L << index)) != 0);
      }
      matrix = next;
   }

   private void releaseRestore() {
      if(restore) restoreKey.accept(false);
      restore = false;
   }

   @Override
   public void focusLost(FocusEvent event) {
      held.clear();
      update();
      releaseRestore();
   }

   @Override
   public void focusGained(FocusEvent event) {
   }
}
