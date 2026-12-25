package kickc.ic.acia;

import kickc.ic.Acia;

import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * Byte-level NMOS 6551 with independent transmit holding and shift registers.
 * The peer supplies completed receive frames. Transmission advances on board
 * clocks, assuming the standard 1.8432 MHz crystal.
 * @see <a href="https://www.princeton.edu/~mae412/HANDOUTS/Datasheets/6551_acia.pdf">MOS 6551 data sheet</a>
 */
public final class Mos6551 implements Acia {
   public static final class Module implements Acia.Module {
      @Override public String id() { return "mos6551"; }
      @Override public Acia create() { return new Mos6551(); }
   }

   // Twice the baud rate accommodates the 134.5 baud teleprinter setting.
   private static final int[] BAUD2 = {230400, 100, 150, 220, 269, 300, 600, 1200,
         2400, 3600, 4800, 7200, 9600, 14400, 19200, 38400};
   private static final int IRQ = 128, EMPTY = 16, FULL = 8, OVERRUN = 4;
   private int frequency = 1_000_000;
   private int command, control, status = EMPTY | 0x60;
   private int received, holding, shifting, remaining;
   private boolean clearToSend = true;
   private IntConsumer sink = ignored -> {};

   @Override public void reset() {
      command = control = received = holding = shifting = remaining = 0;
      status = (status & 0x60) | EMPTY;
   }

   @Override public void copyStateFrom(Acia chip) {
      var other = (Mos6551)chip;
      frequency = other.frequency;
      command = other.command;
      control = other.control;
      status = other.status;
      received = other.received;
      holding = other.holding;
      shifting = other.shifting;
      remaining = other.remaining;
      clearToSend = other.clearToSend;
   }

   @Override public void clockHz(int hz) {
      if(hz <= 0) throw new IllegalArgumentException("Invalid 6551 host clock " + hz);
      frequency = hz;
   }

   @Override public void transmitter(IntConsumer sink) { this.sink = Objects.requireNonNull(sink); }
   @Override public boolean irq() { return (status & IRQ) != 0; }

   @Override public void modem(boolean dsr, boolean dcd, boolean cts) {
      int signals = (dsr ? 0 : 0x40) | (dcd ? 0 : 0x20);
      if((status & 0x60) != signals && receiveInterrupts()) status |= IRQ;
      status = (status & ~0x60) | signals;
      clearToSend = cts;
   }

   private boolean receiveInterrupts() { return (command & 3) == 1; }
   private boolean transmitInterrupts() { return (command & 0x1d) == 5; }
   private int wordLength() { return 8 - ((control >>> 5) & 3); }
   private int wordMask() { return (1 << wordLength()) - 1; }

   @Override public void receive(int value) { receive(value, false, false); }

   @Override public void receive(int value, boolean parityError, boolean framingError) {
      if((command & 1) == 0) return;
      if((status & FULL) != 0) status |= OVERRUN;
      received = value & wordMask();
      status |= FULL;
      if(parityError && (command & 0xa0) == 0x20) status |= 1;
      if(framingError) status |= 2;
      if(receiveInterrupts()) status |= IRQ;
      if((command & 0x10) != 0 && (status & OVERRUN) == 0) write(0, received);
   }

   private int frameCycles() {
      int bits = wordLength();
      boolean parity = (command & 0x20) != 0;
      int stopHalves = 2;
      if((control & 0x80) != 0 && !(bits == 8 && parity))
         stopHalves = bits == 5 && !parity ? 3 : 4;
      int halfBits = 2 * (1 + bits + (parity ? 1 : 0)) + stopHalves;
      int rate = BAUD2[control & 15];
      return (int)(((long)frequency * halfBits + rate - 1) / rate);
   }

   @Override public void tick() {
      if(remaining > 0) {
         if(--remaining > 0) return;
         sink.accept(shifting);
      }
      if((status & EMPTY) != 0 || !clearToSend || (command & 1) == 0 || (command & 12) == 12) return;
      shifting = holding & wordMask();
      remaining = frameCycles();
      status |= EMPTY;
      if(transmitInterrupts()) status |= IRQ;
   }

   @Override public int peek(int register) {
      return switch(register & 3) {
         case 0 -> received;
         case 1 -> clearToSend ? status : status & ~EMPTY;
         case 2 -> command;
         default -> control;
      };
   }

   @Override public int read(int register) {
      int result = peek(register);
      switch(register & 3) {
         case 0 -> status &= ~15;
         case 1 -> status &= ~IRQ;
      }
      return result;
   }

   @Override public void write(int register, int value) {
      value &= 255;
      switch(register & 3) {
         case 0 -> {
            holding = value;
            status &= ~EMPTY;
         }
         case 1 -> {
            // Program reset retains the parity mode and control register.
            command &= 0xe0;
            status &= ~(OVERRUN | IRQ);
         }
         case 2 -> {
            boolean wasEnabled = transmitInterrupts();
            command = value;
            if(!wasEnabled && transmitInterrupts() && (peek(1) & EMPTY) != 0) status |= IRQ;
            if(!transmitInterrupts() && !receiveInterrupts()) status &= ~IRQ;
         }
         case 3 -> control = value;
      }
   }
}
