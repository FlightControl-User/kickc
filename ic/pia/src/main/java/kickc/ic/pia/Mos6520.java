package kickc.ic.pia;

import kickc.ic.Pia;

import java.util.function.IntSupplier;

/**
 * Two independent ports. Each control register selects data or direction at
 * the adjacent address, and reports the interrupt flags for its own pins.
 * @see <a href="https://atari.myftp.org/literatura/tekst_h/MOS%206520%20PIA.pdf">MOS 6520 data sheet</a>
 */
public final class Mos6520 implements Pia {
   public static final class Module implements Pia.Module {
      @Override public String id() { return "mos6520"; }
      @Override public Pia create() { return new Mos6520(); }
   }

   private final Port a = new Port(), b = new Port();

   @Override public void reset() {
      a.reset();
      b.reset();
   }

   @Override public void copyStateFrom(Pia chip) {
      if(!(chip instanceof Mos6520 source))
         throw new IllegalArgumentException("Expected a MOS 6520 checkpoint");
      a.copyStateFrom(source.a);
      b.copyStateFrom(source.b);
   }

   @Override public void inputs(IntSupplier a, IntSupplier b) {
      this.a.input = a;
      this.b.input = b;
   }

   @Override public int portA() { return a.pins(); }
   @Override public int portB() { return b.pins(); }
   @Override public void setCA1(boolean high) { a.setC1(high); }
   @Override public void setCA2(boolean high) { a.setC2(high); }
   @Override public void setCB1(boolean high) { b.setC1(high); }
   @Override public void setCB2(boolean high) { b.setC2(high); }
   @Override public boolean ca2() { return a.c2(); }
   @Override public boolean cb2() { return b.c2(); }
   @Override public boolean irq() { return a.irq() || b.irq(); }

   @Override public int peek(int register) {
      Port port = (register & 2) == 0 ? a : b;
      if((register & 1) != 0) return port.control;
      if(!port.dataSelected()) return port.ddr;
      // A reads the pins. B reads back its latch on output bits.
      int input = port.input.getAsInt();
      return port.pins() & (port == a ? input : input | port.ddr);
   }

   @Override public int read(int register) {
      int value = peek(register);
      Port port = (register & 2) == 0 ? a : b;
      if((register & 1) == 0 && port.dataSelected()) {
         port.control &= 0x3f;
         if(port == a) a.strobe();
      }
      return value;
   }

   @Override public void write(int register, int value) {
      Port port = (register & 2) == 0 ? a : b;
      value &= 0xff;
      if((register & 1) != 0) {
         int oldMode = port.mode();
         port.control = (port.control & 0xc0) | (value & 0x3f);
         if(port.mode() >= 4) port.control &= ~0x40;
         if(port.mode() != oldMode) port.handshake = true;
      } else if(!port.dataSelected()) {
         port.ddr = value;
      } else {
         port.data = value;
         if(port == b) b.strobe();
      }
   }

   @Override public void tick() {
      if(a.mode() == 5) a.handshake = true;
      if(b.mode() == 5) b.handshake = true;
   }

   private static final class Port {
      IntSupplier input = () -> 0xff;
      int data, ddr, control;
      boolean c1 = true, c2 = true, handshake = true;

      void reset() {
         data = ddr = control = 0;
         c1 = c2 = handshake = true;
      }

      void copyStateFrom(Port source) {
         data = source.data;
         ddr = source.ddr;
         control = source.control;
         c1 = source.c1;
         c2 = source.c2;
         handshake = source.handshake;
      }

      int pins() { return (data | ~ddr) & 0xff; }
      int mode() { return (control >>> 3) & 7; }
      boolean dataSelected() { return (control & 4) != 0; }
      boolean irq() { return (control & 0x81) == 0x81 || (control & 0x48) == 0x48; }

      void strobe() {
         if(mode() == 4 || mode() == 5) handshake = false;
      }

      void setC1(boolean high) {
         if(c1 != high && high == ((control & 2) != 0)) {
            control |= 0x80;
            if(mode() == 4) handshake = true;
         }
         c1 = high;
      }

      void setC2(boolean high) {
         if(c2 != high && mode() < 4 && high == ((control & 0x10) != 0))
            control |= 0x40;
         c2 = high;
      }

      boolean c2() {
         return switch(mode()) {
            case 4, 5 -> handshake;
            case 6 -> false;
            case 7 -> true;
            default -> c2;
         };
      }
   }
}
