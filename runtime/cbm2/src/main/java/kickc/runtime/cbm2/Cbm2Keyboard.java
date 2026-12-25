package kickc.runtime.cbm2;

import kickc.runtime.JoystickBridge;
import kickc.runtime.KeyboardBridge;

import java.awt.event.KeyEvent;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;

import static java.awt.event.KeyEvent.*;

/** TPI2 drives sixteen row selects on PA/PB and samples six active-low columns on PC. */
public final class Cbm2Keyboard extends KeyboardBridge {
   @FunctionalInterface
   public interface Matrix {
      void setKey(int row, int column, boolean pressed);
   }

   // Physical matrix, including the dedicated cursor keys and numeric keypad.
   // https://www.zimmers.net/anonftp/pub/cbm/schematics/computers/b/p500-keyboard.txt
   private static final int PAD_ENTER = -1000;
   private static final int[][] KEYS = {
         {-VK_F9, '9', 'O', 'L', ';', '/'},
         {-VK_F10, '0', '-', 'P', '[', '\''},
         {-VK_DOWN, '=', '\\', ']', -VK_ENTER, -VK_F11},
         {-VK_UP, -VK_LEFT, -VK_RIGHT, -VK_BACK_SPACE, -VK_ALT, 0},
         {-VK_HOME, -VK_HELP, -VK_NUMPAD7, -VK_NUMPAD4, -VK_NUMPAD1, -VK_NUMPAD0},
         {-VK_PAGE_UP, -VK_CLEAR, -VK_NUMPAD8, -VK_NUMPAD5, -VK_NUMPAD2, -VK_DECIMAL},
         {-VK_PAGE_DOWN, -VK_MULTIPLY, -VK_NUMPAD9, -VK_NUMPAD6, -VK_NUMPAD3, -VK_SEPARATOR},
         {-VK_F12, -VK_DIVIDE, -VK_SUBTRACT, -VK_ADD, PAD_ENTER, 0},
         {-VK_F1, -VK_ESCAPE, -VK_TAB, 0, -VK_SHIFT, -VK_CONTROL},
         {-VK_F2, '1', 'Q', 'A', 'Z', 0},
         {-VK_F3, '2', 'W', 'S', 'X', 'C'},
         {-VK_F4, '3', 'E', 'D', 'F', 'V'},
         {-VK_F5, '4', 'R', 'T', 'G', 'B'},
         {-VK_F6, '5', '6', 'Y', 'H', 'N'},
         {-VK_F7, '7', 'U', 'J', 'M', ' '},
         {-VK_F8, '8', 'I', 'K', ',', '.'}
   };
   private static final int SHIFT = 8 * 6 + 4;
   private static final int CONTROL = 8 * 6 + 5;
   private record Chord(int key, boolean shift, boolean unshift, boolean altGr) {}

   private final Matrix switches;
   private final Map<Integer, Chord> held = new HashMap<>();
   private BitSet pressed = new BitSet(96);

   public Cbm2Keyboard(InProcessCbm2Runtime machine) {
      this(machine::setKey);
      if(machine.model().vic()) setJoysticks(new JoystickBridge(machine::setJoystick));
   }
   public Cbm2Keyboard(Matrix switches) { this.switches = switches; }

   private Chord chord(KeyEvent event) {
      int code = event.getKeyCode();
      if(code == VK_ALT_GRAPH) return new Chord(0, false, false, true);
      if(event.getKeyLocation() == KEY_LOCATION_NUMPAD)
         return new Chord(code == VK_ENTER ? PAD_ENTER : -code, false, false, false);
      char ch = printable(event);
      if(ch == 0) {
         return switch(code) {
            case VK_INSERT, VK_DELETE -> new Chord(-VK_BACK_SPACE, code == VK_INSERT, false, false);
            case VK_PAUSE -> new Chord(-VK_F12, false, false, false);
            default -> new Chord(-code, false, false, false);
         };
      }
      int shifted = "!@#$%^&*()+:\"?<>".indexOf(ch);
      if(shifted >= 0)
         return new Chord("1234567890=;'/,.".charAt(shifted), true, false, layout().altGr(event));
      boolean shift = ch >= 'A' && ch <= 'Z';
      if(ch == '_') ch = '\\';
      return new Chord(Character.toUpperCase(ch), shift, !shift && event.isShiftDown() && ch != ' ', layout().altGr(event));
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

   private void update() {
      BitSet next = new BitSet(96);
      boolean shift = false, unshift = false, altGr = false;
      for(Chord chord : held.values()) {
         altGr |= chord.altGr;
         if(chord.key == 0) continue;
         for(int row = 0; row < 16; row++)
            for(int col = 0; col < 6; col++)
               if(KEYS[row][col] == chord.key) next.set(row * 6 + col);
         shift |= chord.shift;
         unshift |= chord.unshift;
      }
      if(altGr) next.clear(CONTROL);
      if(unshift) next.clear(SHIFT);
      else if(shift) next.set(SHIFT);
      pressed.xor(next);
      for(int key = pressed.nextSetBit(0); key >= 0; key = pressed.nextSetBit(key + 1))
         switches.setKey(key / 6, key % 6, next.get(key));
      pressed = next;
   }
}
