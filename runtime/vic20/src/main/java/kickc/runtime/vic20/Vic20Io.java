package kickc.runtime.vic20;

import kickc.ic.Via;
import kickc.runtime.JoystickBridge;
import kickc.runtime.SwitchMatrix;

import java.util.function.IntSupplier;

import static kickc.runtime.diskdrive.iec.IecDrive.*;

/**
 * Connections to the VIC-20's two 6522s. Host input changes are sampled
 * on the emulation thread. Unconnected user-port pins are pulled high.
 * @see <a href="https://www.vic-20.it/wp-content/uploads/2021/02/VIC_-Revealed.pdf#page=159">VIC Revealed, figure 19</a>
 */
final class Vic20Io {
   private final Via via1, via2;
   private final IntSupplier serialInputs;
   private final SwitchMatrix keys = new SwitchMatrix();
   private volatile boolean restore, tapeSense;
   private volatile int joystick1, joystick2;
   private boolean penLow;

   Vic20Io(Via via1, Via via2, IntSupplier serialInputs) {
      if(via1 == via2) throw new IllegalArgumentException("The VIA sockets require independent chip instances");
      this.via1 = via1;
      this.via2 = via2;
      this.serialInputs = serialInputs;
      via1.inputs(this::portA, () -> 0xff);
      via2.inputs(() -> matrix() >>> 8, () -> matrix() & 0xff);
   }

   void reset() {
      via1.reset();
      via2.reset();
      penLow = false;
   }

   void copyStateFrom(Vic20Io saved) {
      via1.copyStateFrom(saved.via1);
      via2.copyStateFrom(saved.via2);
      keys.copyStateFrom(saved.keys);
      joystick1 = saved.joystick1;
      joystick2 = saved.joystick2;
      restore = saved.restore;
      tapeSense = saved.tapeSense;
      penLow = saved.penLow;
   }

   /** Report the falling edge of the light pen line shared with joystick fire. */
   boolean tick() {
      via1.setCA1(!restore);
      via2.setCB1((serialInputs.getAsInt() & SRQ) == 0);
      via1.tick();
      via2.tick();
      boolean low = (via1.portA() & 0x20) == 0 || ((joystick1 | joystick2) & JoystickBridge.FIRE) != 0;
      boolean triggered = low && !penLow;
      penLow = low;
      return triggered;
   }

   void setRestorePressed(boolean pressed) { restore = pressed; }
   boolean restorePressed() { return restore; }
   void setTapeSense(boolean pressed) { tapeSense = pressed; }

   void setKey(int column, int row, boolean pressed) {
      keys.setKey(column, row, pressed);
   }

   /** Both host assignments drive the VIC-20's single joystick connector. */
   void setJoystick(int port, int pressed) {
      switch(port) {
         case 1 -> joystick1 = pressed & 31;
         case 2 -> joystick2 = pressed & 31;
         default -> throw new IllegalArgumentException("Expected joystick port 1 or 2");
      }
   }

   /** The IEC inverters pull each bus wire low when its VIA output is high. */
   int serialOutputs() {
      return ((via1.portA() & 0x80) != 0 ? ATN : 0)
            | (via2.ca2() ? CLK : 0)
            | (via2.cb2() ? DATA : 0);
   }

   private int portA() {
      int low = serialInputs.getAsInt() | serialOutputs();
      int joy = joystick1 | joystick2;
      int grounded = ((low & CLK) != 0 ? 1 : 0) | ((low & DATA) != 0 ? 2 : 0)
            | ((joy & 7) << 2) | ((joy & JoystickBridge.FIRE) << 1)
            | (tapeSense ? 0x40 : 0);
      return 0xff ^ grounded;
   }

   private int matrix() {
      // Joystick right grounds the same wire as keyboard column 7.
      int right = ((joystick1 | joystick2) & JoystickBridge.RIGHT) << 4;
      return keys.pins(via2.portB() & ~right, via2.portA());
   }
}
