package kickc.ic;

import java.util.function.IntSupplier;

/** Complex interface adapter with two parallel ports, timers, serial I/O and a time-of-day clock. */
public interface C64Cia {
   interface Module extends IcModule {
      /** Default PAL C64 system and time-of-day input frequencies. */
      default C64Cia create() { return create(985_248, 50); }

      /** Configure the system clock and external TOD pulse rate. Zero TOD pulses disconnect that input. */
      C64Cia create(int clockHz, int mainsHz);
   }

   void reset();
   /** Restore the state of another chip of this model, keeping the destination's wiring. */
   void copyStateFrom(C64Cia source);

   /** Connect external pin levels. Grounding a pin also affects reads with its DDR bit set. */
   void inputs(IntSupplier a, IntSupplier b);
   /** Driven levels with pull-ups on inputs, before external loads. */
   int portA();
   /** Driven levels including timer outputs on PB6 and PB7. */
   int portB();
   boolean irq();
   /** Inspect the ICR mask without acknowledging pending interrupt sources. */
   int interruptMask();
   /** Inspect without acknowledging interrupts, latching TOD or pulsing PC. */
   int peek(int register);
   int read(int register);
   void write(int register, int value);
   /**
    * Advance one system clock, including cycles stolen by other devices.
    * Call once before the CPU's phi2 register access. A write in that access
    * becomes input to the timer pipeline on the following clock.
    */
   void tick();
   /** Level of the active-low port B handshake output. */
   boolean pc();
   void setFlag(boolean high);
   boolean cnt();
   boolean sp();
   void setSp(boolean high);
   void setCnt(boolean high);
}
