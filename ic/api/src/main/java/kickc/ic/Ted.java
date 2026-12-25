package kickc.ic;

import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;

/** PAL 7360 Text Display (TED) controller shared by the Commodore 16 and Plus/4. */
public interface Ted {
   int CLOCK_HZ = 886724;
   int SAMPLE_RATE = 44100;
   int CYCLES_PER_LINE = 57;
   int LINES_PER_FRAME = 312;
   int CYCLES_PER_FRAME = CYCLES_PER_LINE * LINES_PER_FRAME;
   int BORDER_LEFT = 32;
   int BORDER_TOP = 35;
   int FULL_SCREEN_WIDTH = BORDER_LEFT * 2 + 320;
   int FULL_SCREEN_HEIGHT = BORDER_TOP * 2 + 200;

   /** Video memory bus. The ROM select for glyphs and bitmaps is independent of CPU banking. */
   @FunctionalInterface
   interface Memory {
      int read(int address, boolean rom);
   }

   interface Module extends IcModule {
      /** Keyboard input pins are sampled on a write to $FF08, with the written byte on the bus. */
      Ted create(Memory memory, IntUnaryOperator keyboard);
   }

   void reset();
   /** Restore the chip while retaining the destination's memory, keyboard and audio wiring. */
   void copyStateFrom(Ted source);
   int peek(int register);
   int read(int register);
   void write(int register, int value);
   boolean romEnabled();
   boolean irq();
   /** Number of CPU bus cycles available during the next single-speed clock. */
   int cpuCycles();
   /** Advance timers, sound and the raster by one single-speed clock (eight dots). */
   void tick();
   int raster();
   /** One-based clock within the current raster line. */
   int cycle();
   long frames();
   BufferedImage image();
   /** Render current memory without changing the state of the chip. */
   BufferedImage snapshot();
   /** Attach a signed mono 16-bit sample sink at SAMPLE_RATE, or pass null to detach. */
   void audio(IntConsumer sample);
}
