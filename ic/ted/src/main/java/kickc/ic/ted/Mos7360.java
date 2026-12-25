package kickc.ic.ted;

import kickc.ic.Ted;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;

/**
 * PAL 7360, clocked in eight-dot groups. The two DMA lines per character row
 * fetch attributes and then character codes. Subcycle effects are approximate.
 * See the Plus/4 System Hardware Manual sections 4.4 and 4.5, and
 * <a href="https://plus4world.com/plus4encyclopedia/500024">TED Registers</a>.
 */
final class Mos7360 implements Ted {
   private static final int[] COLORS = palette();
   private static final int[] TIMER_IRQ = {0x08, 0x10, 0x40};
   private static final int FIRST_ROW = 4;
   private static final int FIRST_COLUMN = 5;

   private final Memory memory;
   private final IntUnaryOperator keyboard;
   private final int[] reg = new int[32];
   private final int[] timer = new int[3];
   private final boolean[] running = new boolean[3];
   private final int[] attributes = new int[40];
   private final int[] characters = new int[40];
   private final BufferedImage image = newFrame();
   private final int[] pixels = pixels(image);
   private final TedSound sound = new TedSound();
   private IntConsumer audio;
   private int raster;
   private int clock;
   private long frames;
   private int flash;
   private int bitmapRow;
   private int scanOffset;

   Mos7360(Memory memory, IntUnaryOperator keyboard) {
      this.memory = memory;
      this.keyboard = keyboard;
      reset();
   }

   @Override
   public void reset() {
      Arrays.fill(reg, 0);
      Arrays.fill(timer, 0);
      Arrays.fill(running, false);
      Arrays.fill(attributes, 0);
      Arrays.fill(characters, 0);
      Arrays.fill(pixels, 0);
      reg[8] = 0xff;
      reg[0x13] = 1;
      raster = clock = flash = bitmapRow = scanOffset = 0;
      frames = 0;
      sound.reset();
   }

   @Override
   public void copyStateFrom(Ted source) {
      if(!(source instanceof Mos7360 saved)) throw new IllegalArgumentException("Different TED model");
      System.arraycopy(saved.reg, 0, reg, 0, reg.length);
      System.arraycopy(saved.timer, 0, timer, 0, timer.length);
      System.arraycopy(saved.running, 0, running, 0, running.length);
      System.arraycopy(saved.attributes, 0, attributes, 0, attributes.length);
      System.arraycopy(saved.characters, 0, characters, 0, characters.length);
      System.arraycopy(saved.pixels, 0, pixels, 0, pixels.length);
      raster = saved.raster;
      clock = saved.clock;
      frames = saved.frames;
      flash = saved.flash;
      bitmapRow = saved.bitmapRow;
      scanOffset = saved.scanOffset;
      sound.copyStateFrom(saved.sound);
   }

   @Override public boolean romEnabled() { return (reg[0x13] & 1) != 0; }
   @Override public boolean irq() { return (reg[9] & reg[10] & 0x5a) != 0; }
   @Override public int raster() { return raster; }
   @Override public int cycle() { return clock + 1; }
   @Override public long frames() { return frames; }
   @Override public BufferedImage image() { return image; }
   @Override public void audio(IntConsumer sample) { audio = sample; }
   @Override public int read(int register) { return peek(register); }

   @Override
   public int peek(int register) {
      int r = register & 63;
      if(r < 6) return (timer[r / 2] >> ((r & 1) * 8)) & 255;
      return switch(r) {
         case 9 -> reg[9] | 0x21 | (irq() ? 0x80 : 0);
         case 10 -> reg[10] | 0xa0;
         case 12, 0x10 -> reg[r] | 0xfc;
         case 0x12 -> reg[r] | 0xc0;
         case 0x14 -> reg[r] | 7;
         case 0x15, 0x16, 0x17, 0x18, 0x19 -> reg[r] | 0x80;
         case 0x1a -> 0xfc | (bitmapRow >> 8);
         case 0x1b -> bitmapRow & 255;
         case 0x1c -> 0xfe | (raster >> 8);
         case 0x1d -> raster & 255;
         case 0x1e -> ((clock + 50) % CYCLES_PER_LINE) * 4;
         case 0x1f -> 0x80 | ((flash & 15) << 3) | ((displayLine(raster) + scanOffset) & 7);
         default -> r < 32 ? reg[r] : 0xff;
      };
   }

   @Override
   public void write(int register, int value) {
      int r = register & 63;
      value &= 255;
      if(r < 6) {
         int index = r / 2;
         reg[r] = value;
         running[index] = (r & 1) != 0;
         timer[index] = running[index] ? (value << 8) | (timer[index] & 255)
               : (timer[index] & 0xff00) | value;
         return;
      }
      switch(r) {
         case 8 -> reg[8] = keyboard.applyAsInt(value) & 255;
         case 9 -> reg[9] &= ~value;
         case 0x13 -> reg[r] = (value & 0xfe) | (reg[r] & 1);
         case 0x1a -> bitmapRow = ((value & 3) << 8) | (bitmapRow & 255);
         case 0x1b -> bitmapRow = (bitmapRow & 0x300) | value;
         case 0x1c -> raster = ((value & 1) << 8) | (raster & 255);
         case 0x1d -> raster = (raster & 256) | value;
         case 0x1e -> clock = ((value >> 2) + CYCLES_PER_LINE - 50) % CYCLES_PER_LINE;
         case 0x1f -> {
            flash = (flash & 16) | ((value >> 3) & 15);
            scanOffset = (value - displayLine(raster)) & 7;
         }
         case 0x3e -> reg[0x13] |= 1;
         case 0x3f -> reg[0x13] &= 0xfe;
         default -> {
            if(r < 32) reg[r] = value;
         }
      }
   }

   private int displayLine(int line) {
      return line - (reg[6] & 7) - 1;
   }

   @Override
   public int cpuCycles() {
      if((reg[7] & 0x20) != 0) return 1;
      if((reg[6] & 0x10) != 0 && raster <= 204) {
         // Clock zero starts the 400..344 single-speed window.
         int y = displayLine(raster);
         if(clock >= FIRST_COLUMN && clock < FIRST_COLUMN + 40 &&
               y >= -1 && y < 193 && ((y & 7) == 7 || (y & 7) == 0)) return 0;
         if(clock < 50) return 1;
      }
      // Five DRAM refresh cycles at dots 304..344, even during blanking.
      return (reg[0x13] & 2) != 0 || (clock >= 45 && clock < 50) ? 1 : 2;
   }

   @Override
   public void tick() {
      sound.tick(reg, audio);
      if((reg[7] & 0x20) != 0) return;
      for(int i = 0; i < 3; i++) {
         if(!running[i]) continue;
         timer[i] = (timer[i] - 1) & 0xffff;
         if(timer[i] == 0) {
            reg[9] |= TIMER_IRQ[i];
            timer[i] = i == 0 ? (reg[1] << 8) | reg[0] : 0xffff;
         }
      }

      int row = raster - FIRST_ROW + BORDER_TOP;
      if(row >= LINES_PER_FRAME) row -= LINES_PER_FRAME;
      int col = clock - FIRST_COLUMN;
      if(row < FULL_SCREEN_HEIGHT && col >= -4 && col < 44)
         draw(pixels, row, col, false);

      if(++clock == CYCLES_PER_LINE) {
         clock = 0;
         int y = displayLine(raster);
         if(y >= 0 && y < 200 && (y & 7) == 7) bitmapRow = (bitmapRow + 40) & 1023;
         if(++raster >= LINES_PER_FRAME) {
            raster = bitmapRow = scanOffset = 0;
            flash = (flash + 1) & 31;
            frames++;
         }
         if(raster == (((reg[10] & 1) << 8) | reg[11])) reg[9] |= 2;
      }
   }

   private static BufferedImage newFrame() {
      return new BufferedImage(FULL_SCREEN_WIDTH, FULL_SCREEN_HEIGHT, BufferedImage.TYPE_INT_RGB);
   }

   private static int[] pixels(BufferedImage frame) {
      return ((DataBufferInt)frame.getRaster().getDataBuffer()).getData();
   }

   @Override
   public BufferedImage snapshot() {
      BufferedImage frame = newFrame();
      int[] out = pixels(frame);
      for(int row = 0; row < FULL_SCREEN_HEIGHT; row++)
         for(int col = -4; col < 44; col++) draw(out, row, col, true);
      return frame;
   }

   private void draw(int[] out, int row, int col, boolean snapshot) {
      int offset = row * FULL_SCREEN_WIDTH + BORDER_LEFT + col * 8;
      int border = COLORS[reg[0x19] & 127];
      if(col < 0 || col >= 40 || (reg[6] & 16) == 0) {
         Arrays.fill(out, offset, offset + 8, border);
         return;
      }

      int line = row - BORDER_TOP;
      int y = displayLine(line + FIRST_ROW);
      int matrix = (reg[0x14] & 0xf8) << 8;
      int cell = (y >> 3) * 40 + col;
      if(!snapshot && y >= 0 && y < 200 && (y & 7) == 0)
         characters[col] = memory.read(matrix + 1024 + cell, romEnabled());

      int margin = (reg[6] & 8) == 0 ? 4 : 0;
      if(line < margin || line >= 200 - margin || y < 0 || y >= 200) {
         Arrays.fill(out, offset, offset + 8, border);
      } else {
         int color = snapshot ? memory.read(matrix + cell, romEnabled()) : attributes[col];
         int code = snapshot ? memory.read(matrix + 1024 + cell, romEnabled()) : characters[col];
         int shift = reg[7] & 7;
         if(col == 0) Arrays.fill(out, offset, offset + shift, border);
         int position = snapshot ? cell : (bitmapRow + col) & 1023;
         drawCell(out, offset + shift, code, color, cell, position, (y + scanOffset) & 7);
         if((reg[7] & 8) == 0 && (col == 0 || col == 39))
            Arrays.fill(out, offset, offset + 8, border);
      }
      // Fetch next row's attributes only after drawing the current row's last line.
      if(!snapshot && y >= -1 && y < 192 && (y & 7) == 7)
         attributes[col] = memory.read(matrix + cell + 40, romEnabled());
   }

   private void drawCell(int[] out, int offset, int code, int attr, int cell, int position, int scan) {
      boolean bitmap = (reg[6] & 0x20) != 0;
      boolean extended = (reg[6] & 0x40) != 0;
      boolean multi = (reg[7] & 0x10) != 0;
      boolean rom = (reg[0x12] & 4) != 0;
      if(extended && (bitmap || multi)) {
         Arrays.fill(out, offset, offset + 8, 0);
         return;
      }
      int bits;
      int bg = reg[0x15];
      int fg = attr;
      if(bitmap) {
         bits = memory.read(((reg[0x12] & 0x38) << 10) + position * 8 + scan, rom);
         fg = ((attr & 7) << 4) | (code >> 4);
         bg = (attr & 0x70) | (code & 15);
      } else {
         boolean reverse = !extended && (reg[7] & 0x80) == 0;
         int base = (reg[0x13] & (reverse ? 0xfc : 0xf8)) << 8;
         int glyph = code & (extended ? 63 : reverse ? 127 : 255);
         bits = memory.read(base + glyph * 8 + scan, rom);
         if(extended) bg = reg[0x15 + (code >> 6)];
         if(!extended && !multi) {
            if(reverse && code >= 128) bits ^= 255;
            if((flash & 16) != 0) {
               if(attr >= 128) bits = 0;
               if(cell == (((reg[12] & 3) << 8) | reg[13])) bits ^= 255;
            }
         }
      }
      if(multi && (bitmap || (attr & 8) != 0)) {
         for(int i = 0; i < 8; i += 2) {
            int color = switch((bits >> (6 - i)) & 3) {
               case 0 -> reg[0x15];
               case 1 -> bitmap ? fg : reg[0x16];
               case 2 -> bitmap ? bg : reg[0x17];
               default -> bitmap ? reg[0x16] : attr & 0x77;
            };
            out[offset + i] = out[offset + i + 1] = COLORS[color & 127];
         }
      } else {
         for(int i = 0; i < 8; i++) out[offset + i] = COLORS[((bits & (128 >> i)) != 0 ? fg : bg) & 127];
      }
   }

   /** Approximate RGB from the PAL color phase angles and eight luminance levels. */
   private static int[] palette() {
      int[] degrees = {0, 0, 103, 283, 53, 241, 347, 167, 129, 148, 195, 83, 265, 323, 23, 213};
      int[] colors = new int[128];
      for(int code = 0; code < colors.length; code++) {
         int hue = code & 15;
         if(hue == 0) continue;
         double angle = Math.toRadians(degrees[hue]);
         double saturation = hue == 1 ? 0 : 44;
         double u = saturation * Math.cos(angle);
         double v = saturation * Math.sin(angle);
         int y = 31 + 32 * (code >> 4);
         colors[code] = (channel(y + 1.14 * v) << 16) |
               (channel(y - 0.395 * u - 0.581 * v) << 8) | channel(y + 2.032 * u);
      }
      return colors;
   }

   private static int channel(double value) {
      return Math.clamp(Math.round(value), 0, 255);
   }
}
