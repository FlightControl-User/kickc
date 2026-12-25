package kickc.runtime.pet;

import kickc.runtime.KeyboardBridge;

import java.awt.event.KeyEvent;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;

import static java.awt.event.KeyEvent.*;

/** Physical keys sampled by the PET's editor ROM through PIA 1. */
public final class PetKeyboard extends KeyboardBridge {
   // Each row is selected by PA0..3. Columns from left to right are PB0..7.
   // Negative entries distinguish special host keys from printable characters.
   // https://masswerk.at/nowgobang/2023/pet-keys-2001-edition
   private static final int RIGHT_SHIFT = -1000;
   private static final int[][] GRAPHICS = {
         {'!', '#', '%', '&', '(', '_', -VK_HOME, -VK_RIGHT},
         {'"', '$', '\'', '\\', ')', -VK_TAB, -VK_DOWN, -VK_BACK_SPACE},
         {'Q', 'E', 'T', 'U', 'O', '^', '7', '9'},
         {'W', 'R', 'Y', 'I', 'P', 0, '8', '/'},
         {'A', 'D', 'G', 'J', 'L', 0, '4', '6'},
         {'S', 'F', 'H', 'K', ':', 0, '5', '*'},
         {'Z', 'C', 'B', 'M', ';', -VK_ENTER, '1', '3'},
         {'X', 'V', 'N', ',', '?', 0, '2', '+'},
         {-VK_SHIFT, '@', ']', 0, '>', RIGHT_SHIFT, '0', '-'},
         {-VK_CONTROL, '[', ' ', '<', -VK_ESCAPE, -VK_F2, '.', '='}
   };
   private static final int[][] BUSINESS = {
         {'2', '5', '8', '-', -VK_NUMPAD8, -VK_RIGHT, 0, 0},
         {'1', '4', '7', '0', -VK_NUMPAD7, '^', 0, -VK_NUMPAD9},
         {-VK_F1, 'S', 'F', 'H', ']', 'K', ';', -VK_NUMPAD5},
         {'A', 'D', 'G', 'J', -VK_ENTER, 'L', '@', -VK_NUMPAD6},
         {-VK_TAB, 'W', 'R', 'Y', '\\', 'I', 'P', -VK_BACK_SPACE},
         {'Q', 'E', 'T', 'U', -VK_DOWN, 'O', '[', -VK_NUMPAD4},
         {-VK_SHIFT, 'C', 'B', '.', -VK_DECIMAL, 0, RIGHT_SHIFT, -VK_NUMPAD3},
         {'Z', 'V', 'N', ',', -VK_NUMPAD0, 0, -VK_F2, -VK_NUMPAD2},
         {-VK_CONTROL, 'X', ' ', 'M', -VK_HOME, 0, '/', -VK_NUMPAD1},
         {'_', '3', '6', '9', -VK_ESCAPE, ':', 0, 0}
   };

   private record Chord(int key, boolean shift, boolean suppressShift, boolean altGr) {
      Chord(int key, boolean shift, boolean suppressShift) {
         this(key, shift, suppressShift, false);
      }
   }

   @FunctionalInterface
   public interface Matrix {
      void setKey(int row, int column, boolean pressed);
   }

   private final int[][] keys;
   private final Matrix switches;
   private final Map<Integer, Chord> held = new HashMap<>();
   private BitSet pressed = new BitSet(80);

   public PetKeyboard(InProcessPetRuntime machine) {
      this(machine.model(), machine::setKey);
   }

   /** Debuggers can queue matrix changes on the emulation thread. */
   public PetKeyboard(PetModel model, Matrix switches) {
      this.keys = model.businessKeyboard() ? BUSINESS : GRAPHICS;
      this.switches = switches;
   }

   private Chord chord(KeyEvent event) {
      int code = event.getKeyCode();
      if(code == VK_ALT_GRAPH) return new Chord(0, false, false, true);
      if(keys == BUSINESS && ((code >= VK_NUMPAD0 && code <= VK_NUMPAD9) || code == VK_DECIMAL))
         return new Chord(-code, false, false);
      char ch = printable(event);
      if(ch == 0) {
         return switch(code) {
            case VK_SHIFT -> new Chord(event.getKeyLocation() == KEY_LOCATION_RIGHT ? RIGHT_SHIFT : -VK_SHIFT, false, false);
            case VK_INSERT -> new Chord(-VK_BACK_SPACE, true, false);
            case VK_DELETE -> new Chord(-VK_BACK_SPACE, false, false);
            case VK_LEFT, VK_KP_LEFT -> new Chord(-VK_RIGHT, true, false);
            case VK_UP, VK_KP_UP -> new Chord(-VK_DOWN, true, false);
            case VK_KP_RIGHT -> new Chord(-VK_RIGHT, false, false);
            case VK_KP_DOWN -> new Chord(-VK_DOWN, false, false);
            default -> new Chord(-code, false, false);
         };
      }
      if(ch == '`') ch = '_';
      if(ch >= 'A' && ch <= 'Z') return new Chord(ch, true, false);
      // The business ROM toggles bit 4 for shifted digits and punctuation.
      if(keys == BUSINESS && ((ch >= '!' && ch <= '+') || (ch >= '<' && ch <= '?')))
         return new Chord(ch ^ 0x10, true, false);
      return new Chord(Character.toUpperCase(ch), false, event.isShiftDown() && ch != ' ', layout().altGr(event));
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

   private int index(int key) {
      if(key != 0)
         for(int row = 0; row < keys.length; row++)
            for(int col = 0; col < 8; col++)
               if(keys[row][col] == key) return row * 8 + col;
      return -1;
   }

   private void update() {
      // A host SHIFT may be shared by several keys or hidden by a translated symbol.
      BitSet next = new BitSet(80);
      boolean shift = false, suppress = false, altGr = false;
      for(Chord chord : held.values()) {
         altGr |= chord.altGr;
         int key = index(chord.key);
         if(key < 0) continue;
         next.set(key);
         shift |= chord.shift;
         suppress |= chord.suppressShift;
      }
      // Some platforms emit a synthetic Ctrl press immediately before AltGr.
      if(altGr) next.clear(index(-VK_CONTROL));
      if(suppress) {
         next.clear(index(-VK_SHIFT));
         next.clear(index(RIGHT_SHIFT));
      } else if(shift && !next.get(index(RIGHT_SHIFT))) {
         next.set(index(-VK_SHIFT));
      }
      pressed.xor(next);
      for(int key = pressed.nextSetBit(0); key >= 0; key = pressed.nextSetBit(key + 1))
         switches.setKey(key / 8, key % 8, next.get(key));
      pressed = next;
   }
}
