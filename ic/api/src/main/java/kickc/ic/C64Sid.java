package kickc.ic;

import java.util.function.IntConsumer;

/** Sound interface device on the PAL C64 bus. */
public interface C64Sid {
   int CLOCK_HZ = 985248;
   int SAMPLE_RATE = 44100;

   /** Each call creates an independent chip. */
   interface Module extends IcModule {
      C64Sid create();
   }

   /** Reset chip and resampler state, keeping attached inputs and output. */
   void reset();

   /** Restore the same chip model's state while retaining this instance's audio sink. */
   void copyStateFrom(C64Sid source);

   /** Advance by one phi2 cycle. */
   void tick();

   /** Last byte written to a register, independent of the SID bus latch. */
   int register(int register);

   /** Current 8-bit envelope level for voice 0, 1 or 2. */
   int envelope(int voice);

   /** Current 12-bit waveform output for voice 0, 1 or 2. */
   int oscillator(int voice);

   /** Receive signed 16-bit mono samples at SAMPLE_RATE, or pass null to detach. */
   void audio(IntConsumer sample);

   /** Set the analog inputs selected by CIA1. Disconnected paddles read $ff. */
   void paddles(int x, int y);

   /** Drive EXT IN with a signed 16-bit sample until the next change. */
   void externalInput(int sample);

   /** Inspect the CPU-visible register without driving the SID data bus. */
   int peek(int register);

   int read(int register);
   void write(int register, int value);
}
