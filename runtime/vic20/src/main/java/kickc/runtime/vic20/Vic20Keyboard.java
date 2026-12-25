package kickc.runtime.vic20;

import kickc.runtime.JoystickBridge;
import kickc.runtime.c64.C64Keyboard;

import java.util.function.Consumer;

/**
 * The VIC-20 and C64 have interchangeable keyboards. The VIC board swaps
 * lines 0 and 7 on port A and lines 3 and 7 on port B, and scans from B.
 * @see <a href="https://big-lies.org/programming-the-vic-20-1984-west-raeto.pdf#page=185">VIC keyboard matrix</a>
 */
public final class Vic20Keyboard extends C64Keyboard {
   private static final int[] ROW = {7, 1, 2, 3, 4, 5, 6, 0};
   private static final int[] COLUMN = {0, 1, 2, 7, 4, 5, 6, 3};

   public Vic20Keyboard(InProcessVic20Runtime machine) {
      this(machine::setKey, machine::setRestore);
      setJoysticks(new JoystickBridge(machine::setJoystick));
   }

   /** Send VIA column (PB) and row (PA) numbers to the debugger input queue. */
   public Vic20Keyboard(Matrix switches, Consumer<Boolean> restoreKey) {
      super((a, b, pressed) -> switches.setKey(COLUMN[b], ROW[a], pressed), restoreKey);
   }
}
