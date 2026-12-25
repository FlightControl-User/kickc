package kickc.ic;

import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;

/** MOS 6560/6561 video and sound controller. The board supplies memory and inverts VA13. */
public interface VicI {
   int SAMPLE_RATE = 44100;

   /** Nominal non-interlaced timing. Output pixels are doubled horizontally for the wide dots. */
   enum Standard {
      PAL(1108405, 71, 312, 464),
      NTSC(1022727, 65, 261, 432);

      public final int clockHz;
      public final int cyclesPerLine;
      public final int linesPerFrame;
      public final int cyclesPerFrame;
      public final int width;
      public final int height;

      Standard(int clockHz, int cyclesPerLine, int linesPerFrame, int width) {
         this.clockHz = clockHz;
         this.cyclesPerLine = cyclesPerLine;
         this.linesPerFrame = linesPerFrame;
         this.cyclesPerFrame = cyclesPerLine * linesPerFrame;
         this.width = width;
         this.height = linesPerFrame - 28;
      }
   }

   interface Module extends IcModule {
      /** Read the 14-bit video address bus and the low ten address lines of the color RAM. */
      VicI create(IntUnaryOperator vicRead, IntUnaryOperator colorRead);
   }

   Standard standard();
   void reset();
   /** Restore the same chip model, retaining the destination's memory and audio wiring. */
   void copyStateFrom(VicI source);
   int peek(int register);
   int read(int register);
   void write(int register, int value);
   /** Latch the raster position on a falling edge. */
   void lightPen();
   /** Supply the digitized paddle positions. Disconnected inputs read $ff. */
   void paddles(int x, int y);
   /** Advance four dots and one sound clock. Video reads use phi1, leaving phi2 to the CPU. */
   void tick();
   int phi1Data();
   int raster();
   /** One-based clock within the current line. */
   int cycle();
   long frames();
   BufferedImage image();
   /** Render current registers and memory without changing the state of the chip. */
   BufferedImage snapshot();
   /** Attach a signed mono 16-bit sample sink at SAMPLE_RATE, or pass null to detach. */
   void audio(IntConsumer sample);
}
