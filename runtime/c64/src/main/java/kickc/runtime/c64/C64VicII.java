package kickc.runtime.c64;

import kickc.runtime.C64Palette;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;

import static kickc.runtime.C64ScreenViewer.*;

/**
 * PAL MOS 6569. The video bus supplies bytes within the current 16 KiB VIC bank
 * independently of the CPU memory map. Color RAM has its own 10-bit address bus.
 * Timing uses 1-based cycles as in Christian Bauer's VIC-II timing diagrams.
 * Pixel output is grouped into eight dots per tick. DMA counts the occupied
 * bus cycles, without the advance BA warning for pending CPU writes.
 */
public final class C64VicII {
   public static final int CYCLES_PER_LINE = 63;
   public static final int LINES_PER_FRAME = 312;
   public static final int CYCLES_PER_FRAME = CYCLES_PER_LINE * LINES_PER_FRAME;
   private static final int FOREGROUND = 0x10;
   private static final int[] RGB = new int[16];
   static {
      for(int i = 0; i < RGB.length; i++)
         RGB[i] = C64Palette.get(i).getRGB();
   }

   private final IntUnaryOperator vicRead;
   private final IntUnaryOperator colorRead;
   private final BufferedImage image = new BufferedImage(FULL_SCREEN_WIDTH, FULL_SCREEN_HEIGHT, BufferedImage.TYPE_INT_ARGB);
   private final int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
   private final int[] registers = new int[64];
   private final int[] matrix = new int[40];
   private final int[] colors = new int[40];
   private final int[] graphics = new int[320];
   private final int[] spriteRow = new int[8];
   private final int[] spriteBits = new int[8];
   private int repeatingSprites;
   private int visibleSprites;
   private int cycle;
   private int raster;
   private long frames;
   private boolean penLatched;
   private boolean displayEnabled;
   private boolean verticalBorder;
   private boolean border;
   private int matrixBase;
   private int row;

   public C64VicII(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
      this.vicRead = vicRead;
      this.colorRead = colorRead;
      reset();
   }

   public void reset() {
      Arrays.fill(registers, 0);
      Arrays.fill(matrix, 0);
      Arrays.fill(colors, 0);
      Arrays.fill(spriteRow, -1);
      Arrays.fill(pixels, RGB[0]);
      repeatingSprites = visibleSprites = 0;
      cycle = 1;
      raster = matrixBase = 0;
      frames = 0;
      row = -1;
      penLatched = displayEnabled = false;
      verticalBorder = border = true;
   }

   /** Resume even midway through sprite DMA or a partly drawn scanline. */
   void copyStateFrom(C64VicII source) {
      System.arraycopy(source.pixels, 0, pixels, 0, pixels.length);
      System.arraycopy(source.registers, 0, registers, 0, registers.length);
      System.arraycopy(source.matrix, 0, matrix, 0, matrix.length);
      System.arraycopy(source.colors, 0, colors, 0, colors.length);
      System.arraycopy(source.graphics, 0, graphics, 0, graphics.length);
      System.arraycopy(source.spriteRow, 0, spriteRow, 0, spriteRow.length);
      System.arraycopy(source.spriteBits, 0, spriteBits, 0, spriteBits.length);
      repeatingSprites = source.repeatingSprites;
      visibleSprites = source.visibleSprites;
      cycle = source.cycle;
      raster = source.raster;
      frames = source.frames;
      penLatched = source.penLatched;
      displayEnabled = source.displayEnabled;
      verticalBorder = source.verticalBorder;
      border = source.border;
      matrixBase = source.matrixBase;
      row = source.row;
   }

   /** Inspect a register without clearing either collision latch. */
   public int peek(int register) {
      int r = register & 63;
      int value = registers[r];
      return switch(r) {
         case 0x11 -> (value & 0x7f) | ((raster & 0x100) >> 1);
         case 0x12 -> raster & 0xff;
         case 0x16 -> value | 0xc0;
         case 0x18 -> value | 1;
         case 0x19 -> value | 0x70 | (irq() ? 0x80 : 0);
         case 0x1a -> value | 0xf0;
         default -> r < 0x20 ? value : r < 0x2f ? value | 0xf0 : 0xff;
      };
   }

   public int read(int register) {
      int r = register & 63;
      int value = peek(r);
      if(r == 0x1e || r == 0x1f)
         registers[r] = 0;
      return value;
   }

   public void write(int register, int value) {
      int r = register & 63;
      switch(r) {
         case 0x11, 0x12 -> {
            boolean matched = rasterMatches();
            registers[r] = value & 0xff;
            if(!matched && rasterMatches())
               registers[0x19] |= 1;
         }
         case 0x13, 0x14, 0x1e, 0x1f -> { } // read only
         case 0x19 -> registers[r] &= ~value;
         case 0x1a -> registers[r] = value & 15;
         default -> {
            if(r < 0x2f)
               registers[r] = value & (r < 0x20 ? 255 : 15);
         }
      }
   }

   private boolean rasterMatches() {
      return raster == rasterCompare();
   }

   /** Programmed 9-bit raster interrupt line, independent of the current raster. */
   public int rasterCompare() {
      return registers[0x12] | ((registers[0x11] & 0x80) << 1);
   }

   /** Current one-based cycle within the scanline. */
   public int cycle() {
      return cycle;
   }

   public boolean irq() {
      return (registers[0x19] & registers[0x1a]) != 0;
   }

   /** Falling edge on the light pen input, shared with CIA1 PB4. */
   public void lightPen() {
      if(!penLatched) {
         penLatched = true;
         registers[0x13] = (404 + cycle * 8) % (CYCLES_PER_LINE * 8) / 2;
         registers[0x14] = raster & 255;
         registers[0x19] |= 8;
      }
   }

   /** Advance one machine cycle. Returns true when the VIC takes the CPU bus slot. */
   public boolean tick() {
      if(raster == 0 && cycle == 2 && rasterMatches())
         registers[0x19] |= 1;
      if(raster == 48 && (registers[0x11] & 16) != 0)
         displayEnabled = true;
      boolean badLine = displayEnabled && raster <= 247 && (raster & 7) == (registers[0x11] & 7);
      if(cycle == 14 && badLine)
         row = 0;

      boolean stall = false;
      if(cycle >= 15 && cycle <= 54 && badLine) {
         int column = cycle - 15;
         int address = (matrixBase + column) & 1023;
         matrix[column] = video(screenBase() + address);
         colors[column] = colorRead.applyAsInt(address) & 15;
         stall = true;
      }
      if(cycle >= 16 && cycle <= 55)
         fetchGraphics(cycle - 16);
      if(cycle == 55)
         advanceSprites();
      if(cycle >= 58 || cycle <= 10)
         stall = spriteDma(cycle >= 58 ? cycle - 58 : cycle + 5);
      if(cycle >= 12 && cycle <= 59 || visibleSprites != 0)
         drawDots();
      if(cycle == 58 && row >= 0 && ++row == 8) {
         row = -1;
         matrixBase = (matrixBase + 40) & 1023;
      }
      if(++cycle > CYCLES_PER_LINE) {
         checkVerticalBorder();
         cycle = 1;
         if(++raster == LINES_PER_FRAME) {
            raster = matrixBase = 0;
            penLatched = displayEnabled = false;
            frames++;
         } else if(rasterMatches()) {
            registers[0x19] |= 1;
         }
      }
      return stall;
   }

   private int video(int address) {
      return vicRead.applyAsInt(address) & 255;
   }

   private int screenBase() {
      return (registers[0x18] & 0xf0) << 6;
   }

   /** Decode one graphics byte, keeping sprite priority separate from the displayed color. */
   private void fetchGraphics(int column) {
      int pos = column * 8;
      if(row < 0) {
         Arrays.fill(graphics, pos, pos + 8, registers[0x21]);
         return;
      }
      int code = matrix[column];
      int color = colors[column];
      boolean bitmap = (registers[0x11] & 0x20) != 0;
      boolean extended = (registers[0x11] & 0x40) != 0;
      boolean multicolor = (registers[0x16] & 0x10) != 0;
      boolean invalid = extended && (bitmap || multicolor);
      int base = bitmap ? (registers[0x18] & 8) << 10 : (registers[0x18] & 14) << 10;
      int index = bitmap ? (matrixBase + column) & 1023 : code;
      if(extended)
         index &= ~0xc0;
      int bits = video(base + index * 8 + row);
      if(multicolor && (bitmap || color >= 8)) {
         for(int i = 0; i < 8; i += 2) {
            int pair = (bits >> (6 - i)) & 3;
            int ink = switch(pair) {
               case 0 -> registers[0x21];
               case 1 -> bitmap ? code >> 4 : registers[0x22];
               case 2 -> bitmap ? code & 15 : registers[0x23];
               default -> bitmap ? color : color & 7;
            };
            graphics[pos + i] = graphics[pos + i + 1] = (invalid ? 0 : ink) | (pair >= 2 ? FOREGROUND : 0);
         }
      } else {
         int fg = bitmap ? code >> 4 : color;
         int bg = bitmap ? code & 15 : registers[0x21 + (extended ? code >> 6 : 0)];
         if(invalid)
            fg = bg = 0;
         for(int i = 0; i < 8; i++)
            graphics[pos + i] = (bits & (0x80 >> i)) != 0 ? fg | FOREGROUND : bg;
      }
   }

   private void checkVerticalBorder() {
      boolean tall = (registers[0x11] & 8) != 0;
      if(raster == (tall ? 251 : 247))
         verticalBorder = true;
      if(raster == (tall ? 51 : 55) && (registers[0x11] & 16) != 0)
         verticalBorder = false;
   }

   private void drawDots() {
      int x = (cycle - 16) * 8 + 24;
      int y = raster - 51 + BORDER_TOP;
      boolean wide = (registers[0x16] & 8) != 0;
      int scroll = registers[0x16] & 7;
      for(int end = x + 8; x < end; x++) {
         if(x == (wide ? 344 : 335))
            border = true;
         if(x == (wide ? 24 : 31)) {
            checkVerticalBorder();
            if(!verticalBorder)
               border = false;
         }
         int dot = x - 24 - scroll;
         int ink = !verticalBorder && dot >= 0 && dot < 320 ? graphics[dot] : registers[0x21];
         if(visibleSprites != 0)
            ink = overlaySprites(x < 0 ? x + 504 : x, ink);
         int px = x - 24 + BORDER_LEFT;
         if(px >= 0 && px < FULL_SCREEN_WIDTH && y >= 0 && y < FULL_SCREEN_HEIGHT)
            pixels[y * FULL_SCREEN_WIDTH + px] = RGB[border ? registers[0x20] : ink & 15];
      }
   }

   /** The Y comparison starts sprite DMA for the following scanline. */
   private void advanceSprites() {
      for(int s = 0; s < 8; s++) {
         int bit = 1 << s;
         if(spriteRow[s] >= 0) {
            if((registers[0x17] & bit) != 0 && (repeatingSprites & bit) == 0) {
               repeatingSprites |= bit;
            } else {
               repeatingSprites &= ~bit;
               if(++spriteRow[s] == 21)
                  spriteRow[s] = -1;
            }
         }
         if(spriteRow[s] < 0 && (registers[0x15] & bit) != 0 && registers[2 * s + 1] == (raster & 255))
            spriteRow[s] = 0;
      }
   }

   /** Two bus slots per active sprite, beginning at cycle 58 and wrapping into the next line. */
   private boolean spriteDma(int slot) {
      int s = slot / 2;
      if(spriteRow[s] < 0) {
         visibleSprites &= ~(1 << s);
         return false;
      }
      if((slot & 1) == 0) {
         int address = video(screenBase() + 0x3f8 + s) * 64 + spriteRow[s] * 3;
         spriteBits[s] = (video(address) << 16) | (video(address + 1) << 8) | video(address + 2);
         visibleSprites |= 1 << s;
      }
      return true;
   }

   private int overlaySprites(int x, int ink) {
      int opaque = 0;
      int result = ink;
      for(int mask = visibleSprites; mask != 0; mask &= mask - 1) {
         int s = Integer.numberOfTrailingZeros(mask);
         int bit = 1 << s;
         int dot = x - registers[2 * s] - ((registers[0x10] & bit) == 0 ? 0 : 256);
         if((registers[0x1d] & bit) != 0)
            dot >>= 1;
         if(dot < 0 || dot >= 24)
            continue;
         int color = 0x27 + s;
         if((registers[0x1c] & bit) != 0) {
            int pair = (spriteBits[s] >> (22 - (dot & ~1))) & 3;
            if(pair == 0)
               continue;
            if(pair != 2)
               color = pair == 1 ? 0x25 : 0x26;
         } else if((spriteBits[s] & (0x800000 >> dot)) == 0)
            continue;
         if(opaque == 0 && ((ink & FOREGROUND) == 0 || (registers[0x1b] & bit) == 0))
            result = registers[color];
         opaque |= bit;
      }
      if((opaque & (opaque - 1)) != 0)
         collision(0x1e, 4, opaque);
      if(opaque != 0 && (ink & FOREGROUND) != 0)
         collision(0x1f, 2, opaque);
      return result;
   }

   private void collision(int register, int source, int sprites) {
      if(registers[register] == 0)
         registers[0x19] |= source;
      registers[register] |= sprites;
   }

   public long frames() {
      return frames;
   }

   /** Live raster output, including any color or mode changes within the frame. */
   public BufferedImage image() {
      return image;
   }

   /** Render current memory and registers without advancing the machine or changing its IRQ latches. */
   public BufferedImage snapshot() {
      C64VicII copy = new C64VicII(vicRead, colorRead);
      System.arraycopy(registers, 0, copy.registers, 0, registers.length);
      for(int i = 0; i < CYCLES_PER_FRAME; i++)
         copy.tick();
      return copy.image;
   }
}
