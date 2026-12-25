package kickc.ic;

import java.awt.image.BufferedImage;
import java.util.function.IntUnaryOperator;

/** PAL VIC-II video controller, with a 14-bit video bus and separate 10-bit color bus. */
public interface C64VicII {
   int CYCLES_PER_LINE = 63;
   int LINES_PER_FRAME = 312;
   int CYCLES_PER_FRAME = CYCLES_PER_LINE * LINES_PER_FRAME;
   int BORDER_LEFT = 32;
   int BORDER_RIGHT = 32;
   int BORDER_TOP = 35;
   int BORDER_BOTTOM = 35;
   int FULL_SCREEN_WIDTH = BORDER_LEFT + 320 + BORDER_RIGHT;
   int FULL_SCREEN_HEIGHT = BORDER_TOP + 200 + BORDER_BOTTOM;

   interface Module extends IcModule {
      C64VicII create(IntUnaryOperator vicRead, IntUnaryOperator colorRead);
   }

   /** Route phi2 screen matrix fetches separately from glyph fetches, as on the CBM 510. */
   default void matrixRead(IntUnaryOperator source) {
      throw new UnsupportedOperationException("VIC-II provider has no separate matrix bus");
   }

   void reset();
   /** Restore the state of another chip of this model, keeping the destination's wiring. */
   void copyStateFrom(C64VicII source);
   /** Inspect a register without clearing either collision latch. */
   int peek(int register);
   int read(int register);
   void write(int register, int value);
   /** Programmed nine-bit raster interrupt line, independent of the current raster. */
   int rasterCompare();
   /** One-based cycle that the next tick will process. */
   int cycle();
   boolean irq();
   /** Signal a falling edge on the light pen input. */
   void lightPen();
   /** Advance one machine cycle. True means AEC is low and the VIC owns phi2. */
   boolean tick();
   /** BA/RDY level for the cycle just processed. Only writes can finish during the three warning cycles. */
   boolean baLow();
   /** Byte last driven by the VIC memory read on phi1. */
   default int phi1Data() { return 0xff; }
   /** During BA warning the CPU may drive D0-D3 onto VIC color inputs. */
   default void cpuBus(int value) {}
   long frames();
   /** Live raster output, including color or mode changes within the frame. */
   BufferedImage image();
   /** Render current memory and registers without advancing the chip or changing IRQ latches. */
   BufferedImage snapshot();
}
