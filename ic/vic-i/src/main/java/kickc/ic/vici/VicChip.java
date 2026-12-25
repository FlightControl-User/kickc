package kickc.ic.vici;

import kickc.ic.VicI;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;

/**
 * MOS 6560/6561. Each character spans two bus clocks. The VIC reads the code and
 * color together, then the glyph byte, while shifting out the previous glyph.
 * See <a href="https://www.vic-20.it/wp-content/uploads/2021/05/6561-6560.pdf">VIC-I timing</a>.
 */
final class VicChip implements VicI {
   // Approximate RGB for black, white, six chroma pairs and the two oranges.
   private static final int[] COLORS = {
         0x000000, 0xffffff, 0xb61f21, 0x4de0de, 0xb44fbd, 0x4bb042, 0x293acb, 0xd6c534,
         0xb46e21, 0xeba656, 0xf26163, 0x8cffff, 0xf38efc, 0x8aef81, 0x6879ff, 0xffff73
   };
   private final Standard standard;
   private final IntUnaryOperator memory;
   private final IntUnaryOperator colors;
   private final int[] reg = new int[16];
   private final BufferedImage image;
   private final int[] pixels;
   private final int firstClock;
   private final VicSound sound;
   private IntConsumer audio;

   private long frames;
   private int clock;
   private int raster;
   private boolean interlace;
   private boolean lowerField;
   private int rowsLeft;
   private int rowAddress;
   private int scan;
   private int columns;
   private int start;
   private int code;
   private int color;
   private int glyph;
   private int ink;
   private int phi1;

   VicChip(Standard standard, IntUnaryOperator memory, IntUnaryOperator colors) {
      this.standard = standard;
      this.memory = memory;
      this.colors = colors;
      image = new BufferedImage(standard.width, standard.height, BufferedImage.TYPE_INT_RGB);
      pixels = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
      // Visible area around the normal 22-column screen, including two fetch clocks.
      firstClock = standard == Standard.PAL ? 7 : 2;
      sound = new VicSound(standard.clockHz);
      reset();
   }

   @Override
   public void reset() {
      Arrays.fill(reg, 0);
      Arrays.fill(pixels, 0);
      paddles(255, 255);
      frames = clock = raster = 0;
      interlace = lowerField = false;
      rowsLeft = rowAddress = scan = columns = 0;
      start = -1;
      code = color = glyph = ink = 0;
      phi1 = 0xff;
      sound.reset();
   }

   @Override
   public void copyStateFrom(VicI source) {
      if(!(source instanceof VicChip saved) || saved.standard != standard)
         throw new IllegalArgumentException("Different VIC-I model");
      System.arraycopy(saved.reg, 0, reg, 0, reg.length);
      System.arraycopy(saved.pixels, 0, pixels, 0, pixels.length);
      frames = saved.frames;
      clock = saved.clock;
      raster = saved.raster;
      interlace = saved.interlace;
      lowerField = saved.lowerField;
      rowsLeft = saved.rowsLeft;
      rowAddress = saved.rowAddress;
      scan = saved.scan;
      columns = saved.columns;
      start = saved.start;
      code = saved.code;
      color = saved.color;
      glyph = saved.glyph;
      ink = saved.ink;
      phi1 = saved.phi1;
      sound.copyStateFrom(saved.sound);
   }

   @Override public Standard standard() { return standard; }
   @Override public int raster() { return raster; }
   @Override public int cycle() { return clock + 1; }
   @Override public long frames() { return frames; }
   @Override public int phi1Data() { return phi1; }
   @Override public BufferedImage image() { return image; }
   @Override public void audio(IntConsumer sample) { audio = sample; }
   @Override public int read(int register) { return peek(register); }

   @Override
   public int peek(int register) {
      int r = register & 15;
      return switch(r) {
         case 3 -> reg[3] | ((raster & 1) << 7);
         case 4 -> raster >> 1;
         default -> reg[r];
      };
   }

   @Override
   public void write(int register, int value) {
      int r = register & 15;
      switch(r) {
         case 3 -> reg[3] = value & 0x7f;
         case 4, 6, 7, 8, 9 -> { } // Read-only raster, light pen and paddle inputs.
         default -> reg[r] = value & 0xff;
      }
   }

   @Override
   public void lightPen() {
      reg[6] = (clock << 1) | 1;
      reg[7] = raster >> 1;
   }

   @Override
   public void paddles(int x, int y) {
      reg[8] = x & 255;
      reg[9] = y & 255;
   }

   @Override
   public BufferedImage snapshot() {
      // The debugger uses the same raster pipeline with fixed registers and no sound.
      VicChip still = new VicChip(standard, memory, colors);
      System.arraycopy(reg, 0, still.reg, 0, reg.length);
      while(still.frames == 0) still.videoClock();
      return still.image;
   }

   @Override
   public void tick() {
      sound.tick(reg, audio);
      videoClock();
   }

   private void videoClock() {
      if(clock == 0) {
         if(raster == 0) {
            interlace = standard == Standard.NTSC && (reg[0] & 0x80) != 0;
            if(!interlace) lowerField = false;
         }
         if(raster == reg[1] * 2 && rowsLeft == 0) {
            rowsLeft = reg[3] >> 1;
            rowAddress = scan = 0;
         }
         columns = Math.min(reg[2] & 127, standard == Standard.PAL ? 32 : 31);
         start = -1;
      }
      if(start < 0 && rowsLeft != 0 && clock == (reg[0] & 127)) start = clock;
      int phase = start < 0 ? -1 : clock - start;
      int x = (clock - firstClock) * 8;
      int y = raster - (standard.linesPerFrame - standard.height);
      if(y >= 0 && y < standard.height && x >= 0 && x < standard.width) {
         int offset = y * standard.width + x;
         if(phase >= 2 && phase < 2 * columns + 2)
            draw(offset, (phase & 1) == 0 ? glyph >> 4 : glyph & 15);
         else
            Arrays.fill(pixels, offset, offset + 8, COLORS[reg[15] & 7]);
      }

      if(phase < 0 || phase >= 2 * columns) {
         phi1 = memory.applyAsInt(0x201c) & 255;
      } else if((phase & 1) == 0) {
         int address = ((reg[5] & 0xf0) << 6) + ((reg[2] & 128) << 2) + rowAddress + phase / 2;
         code = phi1 = memory.applyAsInt(address & 0x3fff) & 255;
         color = colors.applyAsInt(address & 1023) & 15;
      } else {
         int address = ((reg[5] & 15) << 10) + code * charHeight() + scan;
         glyph = phi1 = memory.applyAsInt(address & 0x3fff) & 255;
         ink = color;
      }

      if(++clock == lineClocks()) nextLine();
   }

   private int charHeight() { return (reg[3] & 1) == 0 ? 8 : 16; }

   private int lineClocks() {
      // NTSC interlace alternates two fields totaling 525 lines. Display each
      // field at the normal size, without weaving the fields together.
      if(interlace) {
         if(!lowerField && raster == 0) return 32;
         if(lowerField && raster == 262) return 33;
      }
      return standard.cyclesPerLine;
   }

   private void nextLine() {
      if(rowsLeft > 0 && ++scan >= charHeight()) {
         scan = 0;
         rowsLeft--;
         rowAddress = (rowAddress + columns) & 1023;
      }
      clock = 0;
      if(++raster == (interlace ? 263 : standard.linesPerFrame)) {
         raster = rowsLeft = 0;
         frames++;
         if(interlace) lowerField = !lowerField;
      }
   }

   /** Four VIC dots, each rendered two pixels wide. Reverse mode affects hi-res cells only. */
   private void draw(int offset, int nibble) {
      int background = COLORS[reg[15] >> 4];
      int foreground = COLORS[ink & 7];
      if((ink & 8) == 0) {
         if((reg[15] & 8) == 0) nibble ^= 15;
         for(int bit = 8; bit != 0; bit >>= 1) {
            pixels[offset] = pixels[offset + 1] = (nibble & bit) == 0 ? background : foreground;
            offset += 2;
         }
      } else {
         for(int shift = 2; shift >= 0; shift -= 2) {
            int rgb = switch((nibble >> shift) & 3) {
               case 0 -> background;
               case 1 -> COLORS[reg[15] & 7];
               case 2 -> foreground;
               default -> COLORS[reg[14] >> 4];
            };
            Arrays.fill(pixels, offset, offset + 4, rgb);
            offset += 4;
         }
      }
   }
}
