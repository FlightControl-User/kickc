package kickc.ic.cia;

import kickc.ic.C64Cia;

import java.util.Arrays;
import java.util.function.IntSupplier;

/**
 * One MOS 6526 complex interface adapter. The board supplies port levels and
 * connects the active interrupt to IRQ (CIA 1) or NMI (CIA 2).
 * The original 6526 delays IRQ by one clock relative to the source flag.
 * @see <a href="https://myoldcomputer.nl/Files/mos_6526_cia.pdf">MOS 6526 data sheet</a>
 * @see <a href="https://ist.uwaterloo.ca/~schepers/MJK/cia6526.html">Lorenz, CIA timing measurements</a>
 * @see <a href="https://github.com/VICE-Team/svn-mirror/blob/main/vice/src/core/ciacore.c">VICE CIA interrupt timing</a>
 */
public final class Mos6526 implements C64Cia {
   public static final class Module implements C64Cia.Module {
      @Override public String id() { return "mos6526"; }
      @Override public C64Cia create(int clockHz, int mainsHz) { return new Mos6526(clockHz, mainsHz); }
   }

   private final int clockHz, mainsHz;
   private static final int[] TOD_MASK = {0x0f, 0x7f, 0x7f, 0x9f};

   private IntSupplier inputA = () -> 0xff;
   private IntSupplier inputB = () -> 0xff;
   private int pra, prb, ddra, ddrb;
   private boolean flag, pc;
   private int interruptMask, interruptData;
   private boolean irqPending, icrRead;
   private final Timer timerA = new Timer();
   private final Timer timerB = new Timer();

   private boolean cnt, sp, cntRise, transmitPending;
   private int serialData, shift, bits;

   private final int[] clock = new int[4];
   private final int[] snapshot = new int[4];
   private final int[] alarm = new int[4];
   private boolean running, latched, alarmMatch;
   private long mainsPhase;
   private int mainsPulses;

   private Mos6526(int clockHz, int mainsHz) {
      if(clockHz <= 0 || mainsHz < 0 || mainsHz > clockHz)
         throw new IllegalArgumentException("Expected 0 <= mainsHz <= clockHz with positive clockHz");
      this.clockHz = clockHz;
      this.mainsHz = mainsHz;
      reset();
   }

   public void reset() {
      pra = prb = ddra = ddrb = 0;
      interruptMask = interruptData = 0;
      irqPending = icrRead = false;
      timerA.reset();
      timerB.reset();
      flag = pc = cnt = sp = true;
      cntRise = transmitPending = false;
      serialData = shift = bits = 0;
      Arrays.fill(clock, 0);
      clock[3] = 1;
      Arrays.fill(alarm, 0);
      running = latched = alarmMatch = false;
      mainsPhase = mainsPulses = 0;
   }

   /** Keep the port suppliers connected to the destination motherboard. */
   @Override public void copyStateFrom(C64Cia chip) {
      if(!(chip instanceof Mos6526 source) || source.clockHz != clockHz || source.mainsHz != mainsHz)
         throw new IllegalArgumentException("Expected a MOS 6526 checkpoint with matching clocks");
      pra = source.pra;
      prb = source.prb;
      ddra = source.ddra;
      ddrb = source.ddrb;
      flag = source.flag;
      pc = source.pc;
      interruptMask = source.interruptMask;
      interruptData = source.interruptData;
      irqPending = source.irqPending;
      icrRead = source.icrRead;
      timerA.copyStateFrom(source.timerA);
      timerB.copyStateFrom(source.timerB);
      cnt = source.cnt;
      sp = source.sp;
      cntRise = source.cntRise;
      transmitPending = source.transmitPending;
      serialData = source.serialData;
      shift = source.shift;
      bits = source.bits;
      System.arraycopy(source.clock, 0, clock, 0, clock.length);
      System.arraycopy(source.snapshot, 0, snapshot, 0, snapshot.length);
      System.arraycopy(source.alarm, 0, alarm, 0, alarm.length);
      running = source.running;
      latched = source.latched;
      alarmMatch = source.alarmMatch;
      mainsPhase = source.mainsPhase;
      mainsPulses = source.mainsPulses;
   }

   /** External pin levels. Grounding a pin also affects reads with its DDR bit set. */
   public void inputs(IntSupplier a, IntSupplier b) {
      inputA = a;
      inputB = b;
   }

   /** Levels driven by the CIA before external loads, with pull-ups on inputs. */
   public int portA() {
      return (pra | ~ddra) & 0xff;
   }

   /** As for port A, with timer outputs overriding direction and data on PB6/PB7. */
   public int portB() {
      int pins = (prb | ~ddrb) & 0xff;
      pins = timerA.drive(pins, 0x40);
      return timerB.drive(pins, 0x80);
   }

   public boolean irq() {
      return (interruptData & 0x80) != 0;
   }

   /** Inspect the ICR enable mask without acknowledging pending sources. */
   public int interruptMask() {
      return interruptMask;
   }

   private void signal(int source) {
      interruptData |= source;
      if((source & interruptMask) != 0) irqPending = true;
   }

   /** Read a register without acknowledging interrupts, latching TOD or pulsing PC. */
   public int peek(int register) {
      return switch(register & 15) {
         case 0 -> portA() & inputA.getAsInt();
         case 1 -> portB() & inputB.getAsInt();
         case 2 -> ddra;
         case 3 -> ddrb;
         case 4 -> timerA.counter & 0xff;
         case 5 -> timerA.counter >>> 8;
         case 6 -> timerB.counter & 0xff;
         case 7 -> timerB.counter >>> 8;
         case 8, 9, 10, 11 -> (latched ? snapshot : clock)[register & 3];
         case 12 -> serialData;
         case 13 -> interruptData;
         case 14 -> timerA.control;
         default -> timerB.control;
      };
   }

   public int read(int register) {
      int value = peek(register);
      switch(register & 15) {
         case 1 -> pc = false;
         case 8 -> latched = false;
         case 11 -> {
            if(!latched) System.arraycopy(clock, 0, snapshot, 0, 4);
            latched = true;
         }
         case 13 -> {
            // A read on the underflow clock acknowledges even an IRQ yet to reach the pin.
            interruptData = 0;
            irqPending = false;
            icrRead = true;
         }
      }
      return value;
   }

   public void write(int register, int value) {
      value &= 0xff;
      switch(register & 15) {
         case 0 -> pra = value;
         case 1 -> {
            prb = value;
            pc = false;
         }
         case 2 -> ddra = value;
         case 3 -> ddrb = value;
         case 4, 5 -> timerA.writeLatch(value, (register & 1) != 0);
         case 6, 7 -> timerB.writeLatch(value, (register & 1) != 0);
         case 8, 9, 10, 11 -> writeTime(register & 3, value);
         case 12 -> {
            serialData = value;
            transmitPending = (timerA.control & 0x40) != 0;
         }
         case 13 -> {
            if((value & 0x80) != 0) interruptMask |= value & 0x1f;
            else interruptMask &= ~value;
            // Enabling a latched source also goes through the interrupt delay.
            if((interruptData & interruptMask) != 0) irqPending = true;
         }
         case 14 -> {
            if(((timerA.control ^ value) & 0x40) != 0) {
               cnt = sp = true;
               transmitPending = cntRise = false;
               bits = shift = 0;
            }
            timerA.writeControl(value);
         }
         case 15 -> timerB.writeControl(value);
      }
   }

   /** Advance by one system cycle, including cycles stolen by the VIC-II. */
   public void tick() {
      pc = true;
      if(irqPending) {
         interruptData |= 0x80;
         irqPending = false;
      }
      boolean underflowA = timerA.tick((timerA.control & 0x20) == 0 || cntRise);
      boolean countB = switch(timerB.control & 0x60) {
         case 0x00 -> true;
         case 0x20 -> cntRise;
         case 0x40 -> underflowA;
         default -> underflowA && cnt;
      };
      cntRise = false;
      if(timerB.tick(countB)) {
         signal(2);
         // Original 6526 timer B bug. A read one cycle earlier can lose
         // the timer B flag, even though its interrupt is still delivered.
         if(icrRead) interruptData &= ~2;
      }
      icrRead = false;
      if(underflowA) {
         signal(1);
         if((timerA.control & 0x48) == 0x40) transmit();
      }
      // The external TOD rate and the divider selected in CRA are independent.
      mainsPhase += mainsHz;
      if(mainsPhase >= clockHz) {
         mainsPhase -= clockHz;
         if(running && ++mainsPulses >= ((timerA.control & 0x80) != 0 ? 5 : 6)) {
            mainsPulses = 0;
            advanceTime();
            checkAlarm();
         }
      }
   }

   private static final class Timer {
      int counter, latch, control;
      boolean toggle, pulse;
      boolean clockQueued, decrement;
      boolean forceLoad, loadQueued, loading;
      boolean previousOneShot;

      void reset() {
         counter = latch = 0xffff;
         control = 0;
         toggle = pulse = false;
         clockQueued = decrement = false;
         forceLoad = loadQueued = loading = false;
         previousOneShot = false;
      }

      void copyStateFrom(Timer source) {
         counter = source.counter;
         latch = source.latch;
         control = source.control;
         toggle = source.toggle;
         pulse = source.pulse;
         clockQueued = source.clockQueued;
         decrement = source.decrement;
         forceLoad = source.forceLoad;
         loadQueued = source.loadQueued;
         loading = source.loading;
         previousOneShot = source.previousOneShot;
      }

      void writeLatch(int value, boolean high) {
         if(high) {
            latch = (value << 8) | (latch & 0xff);
            if(loading || (control & 1) == 0) counter = latch;
         } else {
            latch = (latch & 0xff00) | value;
            if(loading) counter = (counter & 0xff00) | value;
         }
      }

      void writeControl(int value) {
         forceLoad = (value & 0x10) != 0;
         if((value & 1) != 0 && (control & 1) == 0) toggle = true;
         control = value & ~0x10;
      }

      boolean tick(boolean input) {
         // A stopped timer still consumes the two clocks already in flight.
         if(decrement && counter != 0) counter--;
         decrement = clockQueued;
         clockQueued = input && (control & 1) != 0;

         // A cascade can sit at zero until another input is on its way.
         // Reload consumes that input, so continuous counting repeats N+1 clocks apart.
         pulse = counter == 0 && decrement;
         loading = pulse || loadQueued;
         loadQueued = forceLoad;
         forceLoad = false;
         if(loading) {
            counter = latch;
            decrement = false;
         }

         boolean oneShot = (control & 8) != 0;
         if(pulse) {
            toggle = !toggle;
            if(oneShot || previousOneShot) {
               control &= ~1;
               clockQueued = false;
            }
         }
         previousOneShot = oneShot;
         return pulse;
      }

      int drive(int pins, int bit) {
         if((control & 2) == 0) return pins;
         boolean high = (control & 4) != 0 ? toggle : pulse;
         return high ? pins | bit : pins & ~bit;
      }
   }

   /** Active-low port B handshake output. */
   public boolean pc() {
      return pc;
   }

   public void setFlag(boolean high) {
      if(flag && !high) signal(0x10);
      flag = high;
   }

   public boolean cnt() {
      return cnt;
   }

   public boolean sp() {
      return sp;
   }

   public void setSp(boolean high) {
      if((timerA.control & 0x40) == 0) sp = high;
   }

   /** Input mode samples SP on a rising CNT edge. Timers consume the edge at tick(). */
   public void setCnt(boolean high) {
      if((timerA.control & 0x40) != 0) return;
      if(!cnt && high) {
         cntRise = true;
         shift = (shift << 1) | (sp ? 1 : 0);
         if(++bits == 8) {
            serialData = shift;
            shift = bits = 0;
            signal(8);
         }
      }
      cnt = high;
   }

   /** Present a bit on the falling edge and let the receiver sample it on the rise. */
   private void transmit() {
      if(bits == 0) {
         if(!transmitPending) return;
         transmitPending = false;
         shift = serialData;
         bits = 8;
      }
      cnt = !cnt;
      if(!cnt) {
         sp = (shift & 0x80) != 0;
         shift <<= 1;
      } else {
         cntRise = true;
         if(--bits == 0) signal(8);
      }
   }

   private void writeTime(int index, int value) {
      value &= TOD_MASK[index];
      if((timerB.control & 0x80) != 0) {
         alarm[index] = value;
      } else {
         if(index == 3) {
            running = false;
            // On a 6526, writing 12 to the clock also toggles AM/PM.
            if((value & 0x1f) == 0x12) value ^= 0x80;
         }
         if(index == 0) {
            if(!running) mainsPulses = 0;
            running = true;
         }
         clock[index] = value;
      }
      checkAlarm();
   }

   private void checkAlarm() {
      boolean match = Arrays.equals(clock, alarm);
      if(match && !alarmMatch) signal(4);
      alarmMatch = match;
   }

   private void advanceTime() {
      if(++clock[0] < 10) return;
      clock[0] = 0;
      for(int i = 1; i <= 2; i++) {
         clock[i] = incrementBcd(clock[i]);
         if(clock[i] < 0x60) return;
         clock[i] = 0;
      }
      int hour = clock[3] & 0x1f;
      int pm = clock[3] & 0x80;
      if(hour == 0x11) pm ^= 0x80;
      clock[3] = pm | (hour == 0x12 ? 1 : incrementBcd(hour));
   }

   private static int incrementBcd(int value) {
      return value + ((value & 15) == 9 ? 7 : 1);
   }
}
