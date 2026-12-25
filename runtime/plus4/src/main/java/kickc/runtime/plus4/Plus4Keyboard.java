package kickc.runtime.plus4;

import kickc.runtime.JoystickBridge;
import kickc.runtime.KeyboardBridge;

import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

import static java.awt.event.KeyEvent.*;

/** C16 and Plus/4 keyboard switches between the 6529 port and TED's input latch. */
public final class Plus4Keyboard extends KeyboardBridge {
   // Each $FD30 output selects one column. Entries are in $FF08 bit order.
   // https://plus4world.com/plus4encyclopedia/500012
   private static final int[][] KEYS = {
         {-VK_BACK_SPACE, -VK_ENTER, '\\', -VK_HELP, -VK_F1, -VK_F2, -VK_F3, '@'},
         {'3', 'W', 'A', '4', 'Z', 'S', 'E', -VK_SHIFT},
         {'5', 'R', 'D', '6', 'C', 'F', 'T', 'X'},
         {'7', 'Y', 'G', '8', 'B', 'H', 'U', 'V'},
         {'9', 'I', 'J', '0', 'M', 'K', 'O', 'N'},
         {-VK_DOWN, 'P', 'L', -VK_UP, '.', ':', '-', ','},
         {-VK_LEFT, '*', ';', -VK_RIGHT, -VK_ESCAPE, '=', '+', '/'},
         {'1', -VK_HOME, -VK_CONTROL, '2', ' ', -VK_ALT, 'Q', -VK_TAB}
   };
   private static final long SHIFT = key(-VK_SHIFT);
   private static final long CTRL_ALT = key(-VK_CONTROL) | key(-VK_ALT);

   /** The board samples the active-low lines once, on a write to $FF08. */
   static final class Inputs {
      private volatile long keys;
      private volatile int joystick1, joystick2;

      synchronized void setKey(int column, int row, boolean pressed) {
         if(column < 0 || column >= 8 || row < 0 || row >= 8)
            throw new IllegalArgumentException("Expected keyboard column and row in 0..7");
         long bit = 1L << (column * 8 + row);
         keys = pressed ? keys | bit : keys & ~bit;
      }

      void setJoystick(int port, int pressed) {
         // Directions share the low four lines. Fire has a separate line on each port.
         int directions = pressed & 15;
         boolean fire = (pressed & JoystickBridge.FIRE) != 0;
         switch(port) {
            case 1 -> joystick1 = directions | (fire ? 0x40 : 0);
            case 2 -> joystick2 = directions | (fire ? 0x80 : 0);
            default -> throw new IllegalArgumentException("Expected joystick port 1 or 2");
         }
      }

      int read(int keyboardSelect, int joystickSelect) {
         int low = 0;
         long switches = keys;
         for(int column = 0; column < 8; column++)
            if((keyboardSelect & (1 << column)) == 0)
               low |= (int)(switches >>> (8 * column)) & 0xff;
         if((joystickSelect & 4) == 0) low |= joystick1;
         if((joystickSelect & 2) == 0) low |= joystick2;
         return low ^ 0xff;
      }

      void copyStateFrom(Inputs saved) {
         keys = saved.keys;
         joystick1 = saved.joystick1;
         joystick2 = saved.joystick2;
      }
   }

   @FunctionalInterface
   public interface Matrix {
      void setKey(int column, int row, boolean pressed);
   }

   private record Chord(long pressed, long suppressed) {}
   private final Matrix switches;
   private final Map<Integer, Chord> held = new HashMap<>();
   private long matrix;

   public Plus4Keyboard(InProcessPlus4Runtime machine) {
      this(machine::setKey);
      setJoysticks(new JoystickBridge(machine::setJoystick));
   }

   /** Debuggers can queue matrix changes on the emulation thread. */
   public Plus4Keyboard(Matrix switches) {
      this.switches = switches;
   }

   private static long key(int code) {
      for(int column = 0; column < 8; column++)
         for(int row = 0; row < 8; row++)
            if(KEYS[column][row] == code) return 1L << (column * 8 + row);
      return 0;
   }

   private static long character(char ch) {
      if(ch >= 'A' && ch <= 'Z') return SHIFT | key(ch);
      if(ch >= '!' && ch <= ')') return SHIFT | key('1' + ch - '!');
      return switch(ch) {
         case '^' -> SHIFT | key('0');
         case '[' -> SHIFT | key(':');
         case ']' -> SHIFT | key(';');
         case '<' -> SHIFT | key(',');
         case '>' -> SHIFT | key('.');
         case '?' -> SHIFT | key('/');
         case '_', '`' -> SHIFT | key('=');
         case '£' -> key('\\');
         default -> key(Character.toUpperCase(ch));
      };
   }

   private Chord chord(KeyEvent event) {
      int code = event.getKeyCode();
      if(code == VK_ALT_GRAPH) return new Chord(0, CTRL_ALT);
      char ch = printable(event);
      if(ch == 0) {
         return new Chord(switch(code) {
            case VK_F4, VK_F5, VK_F6 -> SHIFT | key(-(code - 3));
            case VK_F7 -> SHIFT | key(-VK_HELP);
            case VK_F8 -> key(-VK_HELP);
            case VK_DELETE -> key(-VK_BACK_SPACE);
            case VK_INSERT -> SHIFT | key(-VK_BACK_SPACE);
            case VK_KP_LEFT -> key(-VK_LEFT);
            case VK_KP_RIGHT -> key(-VK_RIGHT);
            case VK_KP_UP -> key(-VK_UP);
            case VK_KP_DOWN -> key(-VK_DOWN);
            case VK_PAUSE -> key(-VK_TAB);
            case VK_META -> key(-VK_ALT);
            default -> code >= VK_A && code <= VK_Z ? key(code) : key(-code);
         }, 0);
      }
      long pressed = character(ch);
      long suppress = layout().altGr(event) ? CTRL_ALT : 0;
      if(event.isShiftDown() && ch != ' ' && (pressed & SHIFT) == 0) suppress |= SHIFT;
      return new Chord(pressed, suppress);
   }

   private static int hostKey(KeyEvent event) {
      return (event.getKeyCode() << 3) | event.getKeyLocation();
   }

   @Override protected void pressKey(KeyEvent event) {
      if(held.putIfAbsent(hostKey(event), chord(event)) == null) update();
   }

   @Override protected void releaseKey(KeyEvent event) {
      if(held.remove(hostKey(event)) != null) update();
   }

   @Override protected void releaseKeys() {
      held.clear();
      update();
   }

   // Both physical Shift keys and translated characters share one switch.
   private void update() {
      long next = 0, suppressed = 0;
      for(Chord chord : held.values()) {
         next |= chord.pressed;
         suppressed |= chord.suppressed;
      }
      next &= ~suppressed;
      for(long changed = matrix ^ next; changed != 0; changed &= changed - 1) {
         int index = Long.numberOfTrailingZeros(changed);
         switches.setKey(index / 8, index % 8, (next & (1L << index)) != 0);
      }
      matrix = next;
   }
}
