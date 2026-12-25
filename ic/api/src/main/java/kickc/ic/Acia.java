package kickc.ic;

import java.util.function.IntConsumer;

/** MOS 6551 asynchronous communications interface with a byte-oriented serial peer. */
public interface Acia {
   interface Module extends IcModule {
      Acia create();
   }

   void reset();
   /** Keep the destination board's serial connection when restoring a checkpoint. */
   void copyStateFrom(Acia source);
   /** Cycles per second supplied by the board. Defaults to 1 MHz. */
   void clockHz(int frequency);
   void tick();
   /** Apply active-low modem signals. True means asserted. */
   void modem(boolean dsr, boolean dcd, boolean cts);
   void receive(int value);
   void receive(int value, boolean parityError, boolean framingError);
   void transmitter(IntConsumer sink);
   boolean irq();
   int peek(int register);
   int read(int register);
   void write(int register, int value);
}
