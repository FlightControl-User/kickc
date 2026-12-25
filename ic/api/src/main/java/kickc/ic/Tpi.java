package kickc.ic;

/** MOS 6525 tri-port interface. Ports A, B and C are numbered 0, 1 and 2. */
public interface Tpi {
   interface Module extends IcModule {
      Tpi create();
   }

   void reset();
   void copyStateFrom(Tpi source);
   void tick();
   void inputs(int port, int pins);
   /** Output levels, with undriven pins pulled high. */
   int output(int port);
   boolean ca();
   boolean cb();
   /** Set the level of one of the five interrupt lines. True drives the pin low. */
   void interrupt(int line, boolean asserted);
   boolean irq();
   /** Inspect without handshake or interrupt acknowledgement. */
   int peek(int register);
   int read(int register);
   void write(int register, int value);
}
