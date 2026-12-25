package kickc.ic;

import java.awt.image.BufferedImage;

/** C128 RGBI video controller with private display memory and two CPU ports. */
public interface C128Vdc {
   int WIDTH = 640;
   int HEIGHT = 200;

   interface Module extends IcModule {
      C128Vdc create();
   }

   void reset();
   void copyStateFrom(C128Vdc source);
   /** Even ports read status and select a register on write. Odd ports access its data. */
   int read(int port);
   void write(int port, int value);
   /** Inspect a port without advancing the RAM update pointer. */
   int peek(int port);
   /** Inspect a register or display memory without disturbing CPU port state. */
   int register(int index);
   int peekVram(int address);
   /** Advance by one PAL system cycle, including during CPU stalls. */
   void tick();
   long frames();
   /** Live scanline output in the standard 80-column display area. */
   BufferedImage image();
   /** Render current registers and display memory without advancing the chip. */
   BufferedImage snapshot();
}
