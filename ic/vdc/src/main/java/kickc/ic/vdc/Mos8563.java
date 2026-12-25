package kickc.ic.vdc;

import kickc.ic.C128Vdc;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;

/**
 * MOS 8563 revision 8/9 with 16 KiB of local RAM. The display has its own
 * 16 MHz dot clock. Sampling is per scanline in the non-interlaced RGBI area.
 * @see <a href="https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=334">Commodore 128 Programmer's Reference Guide, chapter 10</a>
 */
public final class Mos8563 implements C128Vdc {
   public static final class Module implements C128Vdc.Module {
      @Override public String id() { return "mos8563"; }
      @Override public C128Vdc create() { return new Mos8563(); }
   }

   private static final int PAL_HZ = 985_248;
   private static final int DOT_HZ = 16_000_000;
   private static final int[] RGBI = {
         0xff000000, 0xff555555, 0xff0000aa, 0xff5555ff,
         0xff00aa00, 0xff55ff55, 0xff00aaaa, 0xff55ffff,
         0xffaa0000, 0xffff5555, 0xffaa00aa, 0xffff55ff,
         0xffaa5500, 0xffffff55, 0xffaaaaaa, 0xffffffff
   };

   private final byte[] ram = new byte[16384];
   private final int[] regs = new int[37];
   private final BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
   private final int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
   private int selected;
   private boolean updating;
   private int remaining;
   private long linePeriod;
   private long dotPhase;
   private int line;
   private long frames;

   private Mos8563() {
      reset();
   }

   @Override public void reset() {
      Arrays.fill(ram, (byte) 0);
      Arrays.fill(regs, 0);
      Arrays.fill(pixels, RGBI[0]);
      selected = remaining = line = 0;
      updating = false;
      linePeriod = dotPhase = frames = 0;
   }

   @Override public void copyStateFrom(C128Vdc chip) {
      if(!(chip instanceof Mos8563 source)) throw new IllegalArgumentException("Expected a MOS 8563 checkpoint");
      System.arraycopy(source.ram, 0, ram, 0, ram.length);
      System.arraycopy(source.regs, 0, regs, 0, regs.length);
      System.arraycopy(source.pixels, 0, pixels, 0, pixels.length);
      selected = source.selected;
      updating = source.updating;
      remaining = source.remaining;
      linePeriod = source.linePeriod;
      dotPhase = source.dotPhase;
      line = source.line;
      frames = source.frames;
   }

   private int address(int high) {
      return regs[high] << 8 | regs[high + 1];
   }

   private void increment(int high) {
      if(++regs[high + 1] > 255) {
         regs[high + 1] = 0;
         regs[high] = (regs[high] + 1) & 255;
      }
   }

   @Override public int peekVram(int address) {
      return ram[address & 0x3fff] & 255;
   }

   @Override public int register(int index) {
      if(index == 31) return peekVram(address(18));
      return index >= 0 && index < regs.length ? regs[index] : 0xff;
   }

   /** Undriven bits read high on the data port. */
   private static int unusedBits(int index) {
      return switch(index) {
         case 5, 9, 11, 23, 29 -> 0xe0;
         case 8 -> 0xfc;
         case 10 -> 0x80;
         case 28 -> 0x0f;
         case 36 -> 0xf0;
         default -> 0;
      };
   }

   @Override public int peek(int port) {
      if((port & 1) != 0) return register(selected) | unusedBits(selected);
      int ready = updating || remaining != 0 ? 0 : 0x80;
      int blank = line >= regs[6] * (regs[9] + 1) ? 0x20 : 0;
      return ready | blank | 1;
   }

   @Override public int read(int port) {
      int data = peek(port);
      if((port & 1) != 0 && selected == 31 && remaining == 0) {
         regs[31] = data;
         increment(18);
         updating = true;
      }
      return data;
   }

   @Override public void write(int port, int value) {
      if((port & 1) == 0) {
         selected = value & 63;
         updating = true;
         return;
      }
      if(selected >= regs.length || remaining != 0) return;
      value &= 255 ^ unusedBits(selected);
      switch(selected) {
         case 0, 22, 25 -> {
            regs[selected] = value;
            // Timing writes change the length of the current line without restarting its clock.
            linePeriod = regs[0] == 0 ? 0 : (long) PAL_HZ * (regs[0] + 1) * cellWidth() * pixelWidth();
         }
         case 16, 17 -> { } // read-only light pen latches
         case 18, 19 -> {
            regs[selected] = value;
            updating = true;
         }
         case 30 -> {
            regs[30] = value;
            remaining = value == 0 ? 256 : value;
         }
         case 31 -> {
            regs[31] = value;
            writeData();
            updating = true;
         }
         default -> regs[selected] = value;
      }
   }

   private void writeData() {
      ram[address(18) & 0x3fff] = (byte) regs[31];
      increment(18);
   }

   @Override public void tick() {
      updating = false;
      // Approximate local RAM arbitration by transferring one byte per system
      // cycle. A forward copy reads the result of earlier overlapping writes.
      if(remaining != 0) {
         if((regs[24] & 0x80) != 0) {
            regs[31] = peekVram(address(32));
            increment(32);
         }
         writeData();
         regs[30] = --remaining;
      }

      if(linePeriod == 0) return;
      dotPhase += DOT_HZ;
      if(dotPhase < linePeriod) return;
      dotPhase -= linePeriod;
      if(line < HEIGHT) renderLine(pixels, line);
      if(++line >= (regs[4] + 1) * (regs[9] + 1) + regs[5]) {
         line = 0;
         frames++;
      }
   }

   @Override public long frames() {
      return frames;
   }

   @Override public BufferedImage image() {
      return image;
   }

   @Override public BufferedImage snapshot() {
      var result = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
      int[] buffer = ((DataBufferInt) result.getRaster().getDataBuffer()).getData();
      for(int y = 0; y < HEIGHT; y++) renderLine(buffer, y);
      return result;
   }

   private int pixelWidth() {
      return (regs[25] & 0x10) == 0 ? 1 : 2;
   }

   private int cellWidth() {
      int total = regs[22] >>> 4;
      return pixelWidth() == 1 ? total + 1 : Math.max(1, total);
   }

   private boolean cursorVisible(int scan) {
      if(scan < (regs[10] & 31) || scan >= regs[11]) return false;
      return switch(regs[10] >>> 5) {
         case 0 -> true;
         case 2 -> (frames & 16) == 0;
         case 3 -> (frames & 32) == 0;
         default -> false;
      };
   }

   private int glyph(int cell, int attr, int scan) {
      int size = regs[9] < 16 ? 16 : 32;
      int base = (regs[28] & (size == 16 ? 0xe0 : 0xc0)) << 8;
      int code = peekVram(cell) | ((attr & 0x80) << 1);
      int bits = peekVram(base + code * size + scan);
      if((attr & 0x20) != 0 && scan == regs[29]) bits = 255;
      if((attr & 0x10) != 0 && (frames & ((regs[24] & 0x20) == 0 ? 16 : 32)) != 0) bits = 0;
      if((attr & 0x40) != 0) bits ^= 255;
      if((cell & 0xffff) == address(14) && cursorVisible(scan)) bits ^= 255;
      return bits;
   }

   private void renderLine(int[] buffer, int y) {
      int start = y * WIDTH;
      int background = RGBI[regs[26] & 15];
      int height = regs[9] + 1;
      int sourceY = y + (regs[24] & 31);
      int scan = sourceY % height;
      if(y >= regs[6] * height || scan > regs[23]) {
         Arrays.fill(buffer, start, start + WIDTH, background);
         return;
      }

      int stride = regs[1] + regs[27];
      int row = sourceY / height;
      boolean bitmap = (regs[25] & 0x80) != 0;
      boolean attributes = (regs[25] & 0x40) != 0;
      int display = address(12) + (bitmap ? sourceY : row) * stride;
      int colors = address(20) + row * stride;
      int scale = pixelWidth();
      int width = cellWidth();
      int limit = Math.min(WIDTH, regs[1] * width * scale);
      int scroll = Math.max(0, (regs[22] >>> 4) - (regs[25] & 15));
      int visible = Math.min(8, (regs[22] & 15) + 2 - scale);
      boolean extend = (regs[25] & 0x20) != 0 && visible != 0;
      // In 80-column mode both edges fall on a cell boundary, including the 640-dot clip.
      boolean wholeBytes = width == 8 && scale == 1 && visible == 8 && scroll == 0;
      int x = -scroll * scale;
      for(int col = 0; x < limit; col++) {
         int attr = attributes ? peekVram(colors + col) : regs[26] >>> 4;
         int fg = RGBI[attr & 15];
         int bg = bitmap && attributes ? RGBI[attr >>> 4] : background;
         int bits = bitmap ? peekVram(display + col) : glyph(display + col, attr, scan);
         if((regs[24] & 0x40) != 0) bits ^= 255;
         if(wholeBytes) {
            for(int dot = 0; dot < 8; dot++)
               buffer[start + x + dot] = (bits & (0x80 >>> dot)) != 0 ? fg : bg;
            x += 8;
            continue;
         }
         for(int dot = 0; dot < width; dot++) {
            int bit = extend ? Math.min(dot, visible - 1) : dot;
            int color = bit < visible && (bits & (0x80 >>> bit)) != 0 ? fg : bg;
            for(int i = 0; i < scale; i++, x++)
               if(x >= 0 && x < limit) buffer[start + x] = color;
         }
      }
      Arrays.fill(buffer, start + limit, start + WIDTH, background);
   }
}
