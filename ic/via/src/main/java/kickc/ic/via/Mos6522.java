package kickc.ic.via;

import kickc.ic.Via;

import java.util.function.IntSupplier;

/**
 * MOS 6522 versatile interface adapter. Timer and serial edges are resolved
 * at system clock boundaries. External inputs must be stable at that point.
 * @see <a href="https://www.princeton.edu/~mae412/HANDOUTS/Datasheets/6522.pdf">6522 data sheet</a>
 */
public final class Mos6522 implements Via {
   public static final class Module implements Via.Module {
      @Override public String id() { return "mos6522"; }
      @Override public Via create() { return new Mos6522(); }
   }

   private static final int CA2 = 1, CA1 = 2, SR = 4, CB2 = 8, CB1 = 16, T2 = 32, T1 = 64;
   private IntSupplier inputA = () -> 0xff, inputB = () -> 0xff;
   private int ora, orb, ddra, ddrb, ira, irb, acr, pcr, ifr, ier;
   private boolean ca1, ca2, cb1, cb2, handshakeA, handshakeB;
   private int timer1, timer2, latch1, latch2;
   private boolean armed1, armed2, load1, load2, pb6, pb7;
   private int shift, bits, divider;
   private boolean serialClock, serialData;

   private Mos6522() { reset(); }

   @Override public void reset() {
      ora = orb = ddra = ddrb = acr = pcr = ifr = ier = 0;
      ira = irb = latch2 = 0xff;
      timer1 = timer2 = latch1 = 0xffff;
      armed1 = armed2 = load1 = load2 = false;
      ca1 = ca2 = cb1 = cb2 = handshakeA = handshakeB = pb6 = pb7 = true;
      shift = bits = divider = 0;
      serialClock = serialData = true;
   }

   @Override public void copyStateFrom(Via chip) {
      if(!(chip instanceof Mos6522 source))
         throw new IllegalArgumentException("Expected a MOS 6522 checkpoint");
      ora = source.ora;
      orb = source.orb;
      ddra = source.ddra;
      ddrb = source.ddrb;
      ira = source.ira;
      irb = source.irb;
      acr = source.acr;
      pcr = source.pcr;
      ifr = source.ifr;
      ier = source.ier;
      ca1 = source.ca1;
      ca2 = source.ca2;
      cb1 = source.cb1;
      cb2 = source.cb2;
      handshakeA = source.handshakeA;
      handshakeB = source.handshakeB;
      timer1 = source.timer1;
      timer2 = source.timer2;
      latch1 = source.latch1;
      latch2 = source.latch2;
      armed1 = source.armed1;
      armed2 = source.armed2;
      load1 = source.load1;
      load2 = source.load2;
      pb6 = source.pb6;
      pb7 = source.pb7;
      shift = source.shift;
      bits = source.bits;
      divider = source.divider;
      serialClock = source.serialClock;
      serialData = source.serialData;
   }

   @Override public void inputs(IntSupplier a, IntSupplier b) {
      inputA = a;
      inputB = b;
   }

   @Override public int portA() { return (ora | ~ddra) & 0xff; }

   @Override public int portB() {
      int pins = (orb | ~ddrb) & 0xff;
      if((acr & 0x80) != 0) pins = (pins & 0x7f) | (pb7 ? 0x80 : 0);
      return pins;
   }

   @Override public boolean irq() { return (ifr & ier) != 0; }

   private int modeA() { return (pcr >>> 1) & 7; }
   private int modeB() { return pcr >>> 5; }
   private int shiftMode() { return (acr >>> 2) & 7; }

   @Override public boolean ca2() {
      return switch(modeA()) {
         case 4, 5 -> handshakeA;
         case 6 -> false;
         case 7 -> true;
         default -> ca2;
      };
   }

   @Override public boolean cb1() {
      return switch(shiftMode()) {
         case 0, 3, 7 -> cb1;
         default -> serialClock;
      };
   }

   @Override public boolean cb2() {
      if(shiftMode() != 0) return shiftMode() >= 4 ? serialData : cb2;
      return switch(modeB()) {
         case 4, 5 -> handshakeB;
         case 6 -> false;
         case 7 -> true;
         default -> cb2;
      };
   }

   @Override public void setCA1(boolean high) {
      if(ca1 != high && high == ((pcr & 1) != 0)) {
         ifr |= CA1;
         if((acr & 1) != 0) ira = portA() & inputA.getAsInt();
         if(modeA() == 4) handshakeA = true;
      }
      ca1 = high;
   }

   @Override public void setCA2(boolean high) {
      if(ca2 != high && modeA() < 4 && high == ((pcr & 4) != 0)) ifr |= CA2;
      ca2 = high;
   }

   @Override public void setCB1(boolean high) {
      if(cb1 == high) return;
      cb1 = high;
      if(shiftMode() == 3 || shiftMode() == 7) shiftEdge(high);
      if(shiftMode() == 0 && high == ((pcr & 0x10) != 0)) {
         ifr |= CB1;
         if((acr & 2) != 0) irb = inputB.getAsInt();
         if(modeB() == 4) handshakeB = true;
      }
   }

   @Override public void setCB2(boolean high) {
      if(cb2 != high && shiftMode() == 0 && modeB() < 4 && high == ((pcr & 0x40) != 0)) ifr |= CB2;
      cb2 = high;
   }

   @Override public int peek(int register) {
      return switch(register & 15) {
         case 0 -> {
            int inputs = (acr & 2) != 0 ? irb : inputB.getAsInt();
            yield portB() & (inputs | ddrb | (acr & 0x80));
         }
         case 1, 15 -> (acr & 1) != 0 ? ira : portA() & inputA.getAsInt();
         case 2 -> ddrb;
         case 3 -> ddra;
         case 4 -> timer1 & 0xff;
         case 5 -> timer1 >>> 8;
         case 6 -> latch1 & 0xff;
         case 7 -> latch1 >>> 8;
         case 8 -> timer2 & 0xff;
         case 9 -> timer2 >>> 8;
         case 10 -> shift;
         case 11 -> acr;
         case 12 -> pcr;
         case 13 -> ifr | (irq() ? 0x80 : 0);
         default -> ier | 0x80;
      };
   }

   @Override public int read(int register) {
      int value = peek(register);
      switch(register & 15) {
         case 0 -> accessB(false);
         case 1 -> accessA();
         case 4 -> ifr &= ~T1;
         case 8 -> ifr &= ~T2;
         case 10 -> startShift();
      }
      return value;
   }

   @Override public void write(int register, int value) {
      value &= 0xff;
      switch(register & 15) {
         case 0 -> {
            orb = value;
            accessB(true);
         }
         case 1 -> {
            ora = value;
            accessA();
         }
         case 2 -> ddrb = value;
         case 3 -> ddra = value;
         case 4, 6 -> latch1 = (latch1 & 0xff00) | value;
         case 5, 7 -> {
            latch1 = (value << 8) | (latch1 & 0xff);
            ifr &= ~T1;
            if((register & 15) == 5) {
               timer1 = latch1;
               armed1 = load1 = true;
               pb7 = false;
            }
         }
         case 8 -> latch2 = value;
         case 9 -> {
            timer2 = (value << 8) | latch2;
            armed2 = true;
            load2 = (acr & 0x20) == 0;
            ifr &= ~T2;
         }
         case 10 -> {
            shift = value;
            startShift();
         }
         case 11 -> {
            acr = value;
            if(shiftMode() == 0) {
               bits = 0;
               ifr &= ~SR;
            }
         }
         case 12 -> {
            if(((pcr ^ value) & 0x0e) != 0) handshakeA = true;
            if(((pcr ^ value) & 0xe0) != 0) handshakeB = true;
            pcr = value;
         }
         case 13 -> ifr &= ~value;
         case 14 -> {
            if((value & 0x80) != 0) ier |= value & 0x7f;
            else ier &= ~value;
         }
         case 15 -> ora = value;
      }
   }

   private void accessA() {
      ifr &= ~CA1;
      if(modeA() != 1 && modeA() != 3) ifr &= ~CA2;
      if(modeA() == 4 || modeA() == 5) handshakeA = false;
   }

   private void accessB(boolean write) {
      ifr &= ~CB1;
      if(modeB() != 1 && modeB() != 3) ifr &= ~CB2;
      if(write && (modeB() == 4 || modeB() == 5)) handshakeB = false;
   }

   @Override public void tick() {
      if(modeA() == 5) handshakeA = true;
      if(modeB() == 5) handshakeB = true;
      // A load occupies one clock. N+1 further clocks produce underflow.
      if(load1) {
         load1 = false;
         timer1 = latch1;
      } else {
         timer1 = (timer1 - 1) & 0xffff;
         if(timer1 == 0xffff && armed1) {
            ifr |= T1;
            pb7 = !pb7;
            armed1 = load1 = (acr & 0x40) != 0;
         }
      }
      boolean count = true;
      if((acr & 0x20) != 0) {
         boolean high = (portB() & (inputB.getAsInt() | ddrb) & 0x40) != 0;
         count = pb6 && !high;
         pb6 = high;
      }
      if(load2) {
         load2 = false;
      } else if(count) {
         timer2 = (timer2 - 1) & 0xffff;
         if(timer2 == 0xffff && armed2) {
            ifr |= T2;
            armed2 = false;
         }
      }
      if(bits != 0 && shiftMode() != 3 && shiftMode() != 7 && --divider == 0) {
         serialClock = !serialClock;
         shiftEdge(serialClock);
         divider = halfPeriod();
      }
   }

   private int halfPeriod() {
      return switch(shiftMode()) {
         case 1, 4, 5 -> latch2 + 2;
         default -> 1;
      };
   }

   private void startShift() {
      ifr &= ~SR;
      bits = shiftMode() == 0 ? 0 : 8;
      serialClock = true;
      divider = halfPeriod();
   }

   private void shiftEdge(boolean rising) {
      if(bits == 0) return;
      // Present outgoing data on falling edges, sample incoming data on rising edges.
      if(!rising) {
         if(shiftMode() >= 4) {
            serialData = (shift & 0x80) != 0;
            shift = ((shift << 1) & 0xff) | (serialData ? 1 : 0);
         }
         return;
      }
      if(shiftMode() < 4) shift = ((shift << 1) & 0xff) | (cb2 ? 1 : 0);
      if(--bits == 0) {
         if(shiftMode() != 4) ifr |= SR;
         if(shiftMode() == 3 || shiftMode() == 4 || shiftMode() == 7) bits = 8;
      }
   }
}
