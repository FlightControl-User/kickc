package kickc.ic.vic;

import kickc.ic.C64Palette;
import kickc.ic.C64VicII;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;

/**
 * Shared PAL VIC-II raster engine. The video bus supplies bytes within the current 16 KiB VIC bank
 * independently of the CPU memory map. Color RAM has its own 10-bit address bus.
 * Timing uses one-based cycles. Pixel output is grouped into eight dots per tick.
 * @see <a href="https://janklingel.de/wordpress/wp-content/uploads/2020/08/MOS-6567_6569-Video-Interface-Controller.pdf#page=24">Christian Bauer, VIC-II timing diagrams</a>
 */
public abstract class PalVicII implements C64VicII {
   private static final int FOREGROUND = 0x10;
   private static final int[] RGB = new int[16];
   private static final int[] SPRITE_BA = new int[CYCLES_PER_LINE + 1];
   static {
      for(int i = 0; i < RGB.length; i++)
         RGB[i] = C64Palette.get(i).getRGB();
      // Sprite 0 fetches on cycles 58/59. Three warning cycles precede each
      // pair. The windows overlap and sprites 3 and 4 warn across line wrap.
      for(int sprite = 0; sprite < 8; sprite++)
         for(int offset = 0; offset < 5; offset++)
            SPRITE_BA[(54 + sprite * 2 + offset) % CYCLES_PER_LINE + 1] |= 1 << sprite;
   }

   private final IntUnaryOperator vicRead;
   private final IntUnaryOperator colorRead;
   private IntUnaryOperator matrixRead;
   private final BufferedImage image = new BufferedImage(FULL_SCREEN_WIDTH, FULL_SCREEN_HEIGHT, BufferedImage.TYPE_INT_ARGB);
   private final int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
   protected final int[] registers = new int[64];
   private final int[] matrix = new int[40];
   private final int[] colors = new int[40];
   private final int[] graphics = new int[320];
   private final int[] spriteBase = new int[8];
   private final int[] spriteBits = new int[8];
   private int spriteAddress, spriteFirstByte;
   private int dmaSprites;
   private int repeatingSprites;
   private int visibleSprites;
   private int cycle;
   private int line, raster;
   private boolean rasterTriggered;
   private int baCycles;
   private int pendingColor;
   private int refresh, phi1Data;
   private long frames;
   private boolean penLatched;
   private boolean displayEnabled;
   private boolean displayState;
   private boolean verticalBorder;
   private boolean border;
   private int matrixBase, matrixIndex;
   private int row;

   protected PalVicII(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
      this.vicRead = vicRead;
      this.matrixRead = vicRead;
      this.colorRead = colorRead;
      resetRaster();
   }

   protected abstract PalVicII newChip(IntUnaryOperator vicRead, IntUnaryOperator colorRead);
   protected boolean fastClock() { return false; }
   protected boolean blankDisplay() { return false; }

   @Override public void reset() {
      resetRaster();
   }

   private void resetRaster() {
      Arrays.fill(registers, 0);
      Arrays.fill(matrix, 0);
      Arrays.fill(colors, 0);
      Arrays.fill(spriteBase, 0);
      Arrays.fill(spriteBits, 0);
      Arrays.fill(graphics, 0);
      spriteAddress = spriteFirstByte = 0;
      Arrays.fill(pixels, RGB[0]);
      dmaSprites = repeatingSprites = visibleSprites = 0;
      cycle = 1;
      line = raster = matrixBase = matrixIndex = 0;
      rasterTriggered = false;
      baCycles = 0;
      pendingColor = -1;
      refresh = phi1Data = 0xff;
      frames = 0;
      row = 7;
      penLatched = displayEnabled = displayState = false;
      verticalBorder = border = true;
   }

   /** Resume even midway through sprite DMA or a partly drawn scanline. */
   @Override public void copyStateFrom(C64VicII chip) {
      if(!(chip instanceof PalVicII source) || source.getClass() != getClass())
         throw new IllegalArgumentException("VIC-II models differ");
      System.arraycopy(source.pixels, 0, pixels, 0, pixels.length);
      System.arraycopy(source.registers, 0, registers, 0, registers.length);
      System.arraycopy(source.matrix, 0, matrix, 0, matrix.length);
      System.arraycopy(source.colors, 0, colors, 0, colors.length);
      System.arraycopy(source.graphics, 0, graphics, 0, graphics.length);
      System.arraycopy(source.spriteBase, 0, spriteBase, 0, spriteBase.length);
      System.arraycopy(source.spriteBits, 0, spriteBits, 0, spriteBits.length);
      spriteAddress = source.spriteAddress;
      spriteFirstByte = source.spriteFirstByte;
      dmaSprites = source.dmaSprites;
      repeatingSprites = source.repeatingSprites;
      visibleSprites = source.visibleSprites;
      cycle = source.cycle;
      line = source.line;
      raster = source.raster;
      rasterTriggered = source.rasterTriggered;
      baCycles = source.baCycles;
      pendingColor = source.pendingColor;
      refresh = source.refresh;
      phi1Data = source.phi1Data;
      frames = source.frames;
      penLatched = source.penLatched;
      displayEnabled = source.displayEnabled;
      displayState = source.displayState;
      verticalBorder = source.verticalBorder;
      border = source.border;
      matrixBase = source.matrixBase;
      matrixIndex = source.matrixIndex;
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
            boolean matched = raster == rasterCompare();
            registers[r] = value & 0xff;
            if(!matched) compareRaster();
         }
         case 0x17 -> {
            registers[r] = value & 255;
            repeatingSprites &= value;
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

   private void compareRaster() {
      if(!rasterTriggered && raster == rasterCompare()) {
         registers[0x19] |= 1;
         rasterTriggered = true;
      }
   }

   /** Programmed 9-bit raster interrupt line, independent of the current raster. */
   public int rasterCompare() {
      return registers[0x12] | ((registers[0x11] & 0x80) << 1);
   }

   /** One-based cycle that the next tick will process. */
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

   @Override public int phi1Data() { return phi1Data; }
   @Override public boolean baLow() {
      return baCycles != 0;
   }

   @Override public void cpuBus(int value) {
      if(pendingColor >= 0) colors[pendingColor] = value & 15;
   }

   /** Tick phi1 first. The board may perform a CPU access after this call if AEC permits. */
   @Override public boolean tick() {
      pendingColor = -1;
      // On the first cycle of line 0 the CPU still sees the previous raster.
      if(cycle == (line == 0 ? 2 : 1)) {
         raster = line;
         rasterTriggered = false;
         compareRaster();
      }
      if(line == 48 && (registers[0x11] & 16) != 0) displayEnabled = true;
      boolean badLine = displayEnabled && line <= 247 && (line & 7) == (registers[0x11] & 7);
      if(cycle == 14) {
         matrixIndex = 0;
         if(badLine) row = 0;
      }
      if(cycle == 15 || cycle == 16) advanceSprites();
      if(cycle == 55 || cycle == 56) startSprites();

      // AEC goes low only after three *complete* BA-low cycles. The delay
      // applies even if software makes this a bad line late by writing $d011.
      boolean request = (badLine && cycle >= 12 && cycle <= 54) || (dmaSprites & SPRITE_BA[cycle]) != 0;
      baCycles = request && !fastClock() ? Math.min(4, baCycles + 1) : 0;
      boolean ownsBus = baCycles == 4;

      // One phi1 access every cycle. On bad lines the graphics read must use
      // the previous character before the following phi2 matrix fetch.
      if(cycle >= 58 || cycle <= 10) {
         spriteDma(cycle >= 58 ? cycle - 58 : cycle + 5, ownsBus);
      } else if(cycle <= 15) {
         phi1Data = video(0x3f00 | (refresh-- & 255));
      } else if(cycle <= 55) {
         fetchGraphics(cycle - 16);
         if(displayState) matrixIndex++;
      } else {
         phi1Data = video(0x3fff);
      }

      if(badLine) {
         displayState = true;
         if(cycle >= 15 && cycle <= 54) fetchMatrix(ownsBus);
      }
      if(cycle >= 13 && cycle <= 61 || visibleSprites != 0) drawDots();
      if(cycle == 58 && displayState) {
         if(row == 7 && !badLine) {
            displayState = false;
            matrixBase = (matrixBase + matrixIndex) & 1023;
         } else {
            row = (row + 1) & 7;
         }
      }
      if(++cycle > CYCLES_PER_LINE) {
         checkVerticalBorder();
         cycle = 1;
         if(++line == LINES_PER_FRAME) {
            line = matrixBase = 0;
            refresh = 0xff;
            penLatched = displayEnabled = false;
            frames++;
         }
      }
      return ownsBus;
   }

   @Override public void matrixRead(IntUnaryOperator source) {
      this.matrixRead = java.util.Objects.requireNonNull(source);
   }

   private void fetchMatrix(boolean ownsBus) {
      if(ownsBus) {
         int address = (matrixBase + matrixIndex) & 1023;
         matrix[matrixIndex] = fastClock() ? 0xff : matrixRead.applyAsInt(screenBase() + address) & 255;
         colors[matrixIndex] = colorRead.applyAsInt(address) & 15;
      } else {
         // During the BA warning the VIC sees floating D0-D7. The CPU
         // drives the color inputs through U16. See Bauer section 3.14.6.
         matrix[matrixIndex] = 0xff;
         colors[matrixIndex] = 15;
         pendingColor = matrixIndex;
      }
   }

   private int video(int address) {
      // The VIC-IIe yields both halves of the cycle to the CPU in FAST mode.
      return fastClock() ? 0xff : vicRead.applyAsInt(address) & 255;
   }

   private int screenBase() {
      return (registers[0x18] & 0xf0) << 6;
   }

   /** Decode one graphics byte, keeping sprite priority separate from the displayed color. */
   private void fetchGraphics(int column) {
      int pos = column * 8;
      int code = displayState ? matrix[matrixIndex] : 0;
      int color = displayState ? colors[matrixIndex] : 0;
      boolean bitmap = (registers[0x11] & 0x20) != 0;
      boolean extended = (registers[0x11] & 0x40) != 0;
      boolean multicolor = (registers[0x16] & 0x10) != 0;
      boolean invalid = extended && (bitmap || multicolor);
      int base = bitmap ? (registers[0x18] & 8) << 10 : (registers[0x18] & 14) << 10;
      int index = bitmap ? (matrixBase + matrixIndex) & 1023 : code;
      if(extended)
         index &= ~0xc0;
      int bits = video(displayState ? base + index * 8 + row : extended ? 0x39ff : 0x3fff);
      phi1Data = bits;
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
      // A g-access in cycle 16 produces its first dot in the second half
      // of cycle 17. Border comparators use these delayed coordinates.
      int x = (cycle - 17) * 8 + 20;
      int y = raster - 51 + BORDER_TOP;
      boolean wide = (registers[0x16] & 8) != 0;
      int scroll = registers[0x16] & 7;
      boolean blank = blankDisplay();
      // These cycles span x=36..331, inside both border comparators and
      // the graphics buffer for every fine scroll. Sprites still need per-dot collisions.
      if(visibleSprites == 0 && cycle >= 19 && cycle <= 55) {
         if(y < 0 || y >= FULL_SCREEN_HEIGHT) return;
         int offset = y * FULL_SCREEN_WIDTH + x - 24 + BORDER_LEFT;
         if(border || blank || verticalBorder) {
            Arrays.fill(pixels, offset, offset + 8, RGB[registers[border || blank ? 0x20 : 0x21]]);
         } else {
            int dot = x - 24 - scroll;
            for(int i = 0; i < 8; i++)
               pixels[offset + i] = RGB[graphics[dot + i] & 15];
         }
         return;
      }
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
            pixels[y * FULL_SCREEN_WIDTH + px] = RGB[border || blank ? registers[0x20] : ink & 15];
      }
   }

   /** MCBASE advances in two phases so writes to $d017 can affect the second one. */
   private void advanceSprites() {
      for(int active = dmaSprites & ~repeatingSprites; active != 0; active &= active - 1) {
         int s = Integer.numberOfTrailingZeros(active);
         spriteBase[s] = (spriteBase[s] + (cycle == 15 ? 2 : 1)) & 63;
         if(cycle == 16 && spriteBase[s] == 63)
            dmaSprites &= ~(1 << s);
      }
   }

   /** Y comparison on both cycles 55 and 56, expansion flip-flop on 55 only. */
   private void startSprites() {
      if(cycle == 55) repeatingSprites ^= registers[0x17] & dmaSprites;
      for(int enabled = registers[0x15] & ~dmaSprites; enabled != 0; enabled &= enabled - 1) {
         int s = Integer.numberOfTrailingZeros(enabled);
         int bit = 1 << s;
         if(registers[2 * s + 1] == (raster & 255)) {
            dmaSprites |= bit;
            spriteBase[s] = 0;
            repeatingSprites |= registers[0x17] & bit;
         }
      }
   }

   /** Two bus slots per active sprite, beginning at cycle 58 and wrapping into the next line. */
   private void spriteDma(int slot, boolean ownsBus) {
      int s = slot / 2;
      int bit = 1 << s;
      if((slot & 1) == 0) {
         // Every sprite gets a pointer fetch in the first half-cycle, even with DMA off.
         int pointer = video(screenBase() + 0x3f8 + s);
         phi1Data = pointer;
         if((dmaSprites & bit) == 0) {
            visibleSprites &= ~bit;
            return;
         }
         spriteAddress = pointer * 64;
         spriteFirstByte = ownsBus ? video(spriteAddress + spriteBase[s]) : 0xff;
      } else if((dmaSprites & bit) != 0) {
         int second = video(spriteAddress + ((spriteBase[s] + 1) & 63));
         phi1Data = second;
         int third = ownsBus ? video(spriteAddress + ((spriteBase[s] + 2) & 63)) : 0xff;
         spriteBits[s] = (spriteFirstByte << 16) | (second << 8) | third;
         visibleSprites |= bit;
      } else {
         phi1Data = video(0x3fff);
      }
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
      PalVicII copy = newChip(vicRead, colorRead);
      copy.matrixRead = matrixRead;
      System.arraycopy(registers, 0, copy.registers, 0, registers.length);
      for(int i = 0; i < CYCLES_PER_FRAME; i++)
         copy.tick();
      return copy.image;
   }
}
