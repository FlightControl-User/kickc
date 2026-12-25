package kickc.runtime.c128;

import kickc.runtime.c64.C64Keyboard;

import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static java.awt.event.KeyEvent.*;

/** Adds the VIC-IIe keyboard columns and the 8502 CAPS LOCK input to the shared CIA matrix. */
public final class C128Keyboard extends C64Keyboard {
   // K0, K1 and K2 at $D02F. Each line lists the CIA1 PB0..PB7 switches.
   // https://www.c64-wiki.de/wiki/Tastatur#C128-Anschluss
   private static final int[][] EXTRA = {
         {VK_F9, VK_NUMPAD8, VK_NUMPAD5, VK_TAB, VK_NUMPAD2, VK_NUMPAD4, VK_NUMPAD7, VK_NUMPAD1},
         {VK_PAGE_UP, VK_ADD, VK_SUBTRACT, VK_PAGE_DOWN, VK_ENTER, VK_NUMPAD6, VK_NUMPAD9, VK_NUMPAD3},
         {VK_F11, VK_NUMPAD0, VK_DECIMAL, VK_UP, VK_DOWN, VK_LEFT, VK_RIGHT, VK_SCROLL_LOCK}
   };

   private final Matrix extraKeys;
   private final Consumer<Boolean> capsLock;
   private final BooleanSupplier compatibility;
   private final Map<Integer, Integer> held = new HashMap<>();
   private boolean capsDown, capsLocked;

   public C128Keyboard(InProcessC128Runtime machine) {
      super(machine);
      this.extraKeys = machine::setExtraKey;
      this.capsLock = machine::setCapsLock;
      this.compatibility = machine::c64Mode;
   }

   /** Debuggers can queue each input change for replay on the emulation thread. */
   public C128Keyboard(Matrix switches, Consumer<Boolean> restoreKey, Matrix extraKeys, Consumer<Boolean> capsLock) {
      this(switches, restoreKey, extraKeys, capsLock, () -> false);
   }

   public C128Keyboard(Matrix switches, Consumer<Boolean> restoreKey, Matrix extraKeys, Consumer<Boolean> capsLock,
                       BooleanSupplier compatibility) {
      super(switches, restoreKey);
      this.extraKeys = extraKeys;
      this.capsLock = capsLock;
      this.compatibility = compatibility;
   }

   private static int extra(KeyEvent event) {
      int code = switch(event.getKeyCode()) {
         case VK_HELP -> VK_F9;
         case VK_SEPARATOR -> VK_DECIMAL;
         case VK_ENTER -> event.getKeyLocation() == KEY_LOCATION_NUMPAD ? VK_ENTER : VK_UNDEFINED;
         default -> event.getKeyCode();
      };
      for(int column = 0; column < EXTRA.length; column++)
         for(int row = 0; row < 8; row++)
            if(EXTRA[column][row] == code) return column * 8 + row;
      return -1;
   }

   @Override protected void pressKey(KeyEvent event) {
      // BASIC 2.0 scans the original cursor keys and their shifted chords.
      if(compatibility.getAsBoolean()) {
         super.pressKey(event);
         return;
      }
      if(event.getKeyCode() == VK_CAPS_LOCK) {
         if(!capsDown) {
            capsLocked = !capsLocked;
            capsLock.accept(capsLocked);
         }
         capsDown = true;
         return;
      }
      int index = extra(event);
      if(index >= 0) {
         // Aliases such as F9 and Help close the same physical switch.
         if(!held.containsValue(index)) extraKeys.setKey(index / 8, index % 8, true);
         held.put(event.getKeyCode(), index);
         return;
      }
      // The C128 ROM handles CAPS LOCK. Ignore host case conversion when inferring Shift.
      char ch = event.getKeyChar();
      if(capsLocked && Character.isLetter(ch)) {
         ch = event.isShiftDown() ? Character.toUpperCase(ch) : Character.toLowerCase(ch);
         event = new KeyEvent(event.getComponent(), event.getID(), event.getWhen(), event.getModifiersEx(),
               event.getKeyCode(), ch, event.getKeyLocation());
      }
      super.pressKey(event);
   }

   @Override protected void releaseKey(KeyEvent event) {
      if(event.getKeyCode() == VK_CAPS_LOCK && capsDown) {
         capsDown = false;
      } else if(extra(event) >= 0 && held.containsKey(event.getKeyCode())) {
         Integer index = held.remove(event.getKeyCode());
         if(index != null && !held.containsValue(index))
            extraKeys.setKey(index / 8, index % 8, false);
      } else super.releaseKey(event);
   }

   @Override protected void releaseKeys() {
      super.releaseKeys();
      for(int index : new TreeSet<>(held.values())) extraKeys.setKey(index / 8, index % 8, false);
      held.clear();
      capsDown = false;
   }
}
