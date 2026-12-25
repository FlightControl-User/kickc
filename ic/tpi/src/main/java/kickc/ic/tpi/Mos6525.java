package kickc.ic.tpi;

import kickc.ic.Tpi;

import java.util.Arrays;

/**
 * Three 8-bit ports. In mode 1 port C is the interrupt controller and its
 * direction register is the mask. Read AIR to enter service, write to return.
 * @see <a href="https://myoldcomputer.nl/Files/Datasheet/mos_6525_tpi.pdf">MOS 6525 data sheet, pp. 6–8</a>
 */
public final class Mos6525 implements Tpi {
   public static final class Module implements Tpi.Module {
      @Override public String id() { return "mos6525"; }
      @Override public Tpi create() { return new Mos6525(); }
   }

   private final int[] latch = new int[3], direction = new int[3], pins = {255,255,255};
   private int control, pending, active, servicing;
   private boolean ca, cb;

   @Override public void reset() {
      Arrays.fill(latch, 0);
      Arrays.fill(direction, 0);
      control = pending = active = servicing = 0;
      ca = cb = false;
   }

   @Override public void copyStateFrom(Tpi chip) {
      var other = (Mos6525)chip;
      System.arraycopy(other.latch, 0, latch, 0, 3);
      System.arraycopy(other.direction, 0, direction, 0, 3);
      System.arraycopy(other.pins, 0, pins, 0, 3);
      control = other.control;
      pending = other.pending;
      active = other.active;
      servicing = other.servicing;
      ca = other.ca;
      cb = other.cb;
   }

   private boolean mode1() { return (control & 1) != 0; }
   private boolean priority() { return (control & 2) != 0; }
   private int caMode() { return (control >>> 4) & 3; }
   private int cbMode() { return control >>> 6; }
   @Override public boolean ca() { return (output(2) & 0x40) != 0; }
   @Override public boolean cb() { return (output(2) & 0x80) != 0; }
   @Override public boolean irq() { return active != 0; }

   @Override public void tick() {
      if(caMode() == 1) ca = true;
      if(cbMode() == 1) cb = true;
   }

   @Override public int output(int port) {
      if(port == 2 && mode1())
         return 0x1f | (irq() ? 0 : 0x20) | (ca ? 0x40 : 0) | (cb ? 0x80 : 0);
      return (latch[port] | ~direction[port]) & 255;
   }

   @Override public void inputs(int port, int levels) {
      if(port == 2 && mode1()) {
         // I0..2 are falling-edge triggered. CR bits 2 and 3 select rising
         // instead of falling edges for I3 and I4 respectively.
         int rising = (control & 12) << 1;
         int edges = (pins[2] ^ levels) & (rising ^ ~levels) & 31;
         if((edges & 8) != 0 && caMode() == 0) ca = true;
         if((edges & 16) != 0 && cbMode() == 0) cb = true;
         pending |= edges;
         arbitrate();
      }
      pins[port] = levels & 255;
   }

   @Override public void interrupt(int line, boolean asserted) {
      if(line < 0 || line > 4) throw new IllegalArgumentException("Invalid TPI interrupt " + line);
      int mask = 1 << line;
      inputs(2, asserted ? pins[2] & ~mask : pins[2] | mask);
   }

   private void arbitrate() {
      if(!mode1()) return;
      int requests = pending & direction[2];
      if(priority()) {
         // The fixed, strictly increasing priorities let each nested service
         // occupy one bit. The highest bit is always the top of the stack.
         int request = Integer.highestOneBit(requests);
         active = request > Integer.highestOneBit(servicing) ? request : 0;
      } else if(active == 0) {
         // Freeze an active request until the CPU reads AIR. Requests that
         // arrived in the meantime are then presented as a group.
         active = requests;
      }
   }

   @Override public int peek(int register) {
      return switch(register & 7) {
         case 0, 1 -> output(register & 7) & pins[register & 7];
         case 2 -> mode1() ? (output(2) & 0xe0) | pending : output(2) & pins[2];
         case 3 -> direction[0];
         case 4 -> direction[1];
         case 5 -> mode1() ? direction[2] & 31 : direction[2];
         case 6 -> control;
         default -> active;
      };
   }

   @Override public int read(int register) {
      int value = peek(register);
      if(mode1()) switch(register & 7) {
         case 0 -> { if(caMode() < 2) ca = false; }
         case 7 -> {
            if(priority()) servicing |= active;
            pending &= ~active;
            active = 0;
            arbitrate();
         }
      }
      return value;
   }

   @Override public void write(int register, int value) {
      value &= 255;
      switch(register & 7) {
         case 0 -> latch[0] = value;
         case 1 -> {
            latch[1] = value;
            if(mode1() && cbMode() < 2) cb = false;
         }
         case 2 -> {
            if(mode1()) {
               pending &= value;
               active &= value;
            } else latch[2] = value;
         }
         case 3 -> direction[0] = value;
         case 4 -> direction[1] = value;
         case 5 -> {
            direction[2] = value;
            if(mode1()) active &= value;
         }
         case 6 -> {
            int changed = control ^ value;
            control = value;
            if(!mode1()) pending = active = servicing = 0;
            if(!priority()) servicing = 0;
            if((changed & 0x31) != 0) ca = caMode() == 3 || caMode() == 1;
            if((changed & 0xc1) != 0) cb = cbMode() != 2;
         }
         case 7 -> {
            if(priority()) servicing &= ~Integer.highestOneBit(servicing);
         }
      }
      arbitrate();
   }
}
