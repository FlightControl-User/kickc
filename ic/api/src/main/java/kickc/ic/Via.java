package kickc.ic;

import java.util.function.IntSupplier;

/** Versatile interface adapter with two parallel ports and control lines, timers and serial I/O. */
public interface Via {
   interface Module extends IcModule {
      Via create();
   }

   void reset();
   /** Keep the destination board's connections when restoring a checkpoint. */
   void copyStateFrom(Via source);

   /** Connect external pin levels. */
   void inputs(IntSupplier a, IntSupplier b);
   /** Output levels before external loads, with pull-ups on inputs. */
   int portA();
   int portB();
   void setCA1(boolean high);
   void setCA2(boolean high);
   void setCB1(boolean high);
   void setCB2(boolean high);
   boolean ca2();
   boolean cb1();
   boolean cb2();
   boolean irq();

   /** Inspect a register without acknowledging interrupts or initiating transfers. */
   int peek(int register);
   int read(int register);
   void write(int register, int value);
   /** Advance one system clock before the CPU's bus access. */
   void tick();
}
