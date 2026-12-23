package dk.camelot64.kickciq;

import dk.camelot64.kickc.runtime.C64Palette;

import java.awt.image.BufferedImage;

/** Graphics as seen on the VIC bus, including character ROM overlays. Addresses here are bank relative. */
final class C64GraphicsData {
   private static final int[] RGB = new int[16];
   static {
      for(int i = 0; i < 16; i++) RGB[i] = C64Palette.get(i).getRGB();
   }

   private final C64Snapshot state;
   private final byte[] video, colors;

   C64GraphicsData(C64Snapshot state) {
      this.state = state;
      video = state.video();
      colors = state.colors();
   }

   int vic(int register) { return state.vic(register); }
   int color(int register) { return vic(register) & 15; }
   int read(int address) { return video[address] & 255; }
   String address(int offset) { return "$%04X".formatted(state.bank() + offset); }
   int matrix() { return (vic(0x18) & 0xf0) << 6; }
   int bitmap() { return (vic(0x18) & 8) << 10; }
   int charset() { return (vic(0x18) & 14) << 10; }
   boolean flag(int register, int sprite) { return (vic(register) & (1 << sprite)) != 0; }
   int pointer(int sprite) { return matrix() + 0x3f8 + sprite; }
   int spriteBase(int sprite) { return read(pointer(sprite)) * 64; }

   /** Raw 24 by 21 patterns, including disabled sprites. Zero pixels are transparent. */
   BufferedImage sprite(int sprite, boolean multi) {
      int base = spriteBase(sprite);
      BufferedImage image = new BufferedImage(24, 21, BufferedImage.TYPE_INT_ARGB);
      int ink = RGB[color(0x27 + sprite)];
      for(int i = 0; i < 63; i++)
         drawByte(image, (i % 3) * 8, i / 3, read(base + i), multi, 0,
               multi ? RGB[color(0x25)] : ink, ink, RGB[color(0x26)]);
      return image;
   }

   enum View { BITMAP, GLYPHS, SCREEN }

   /** A bitmap, all 256 screen codes, or the character screen using the chosen matrix. */
   final class Map {
      private final View view;
      private final int base, screen, ink, columns;
      private final boolean multi, extended;
      final BufferedImage image;

      Map(View view, int base, int screen, int ink, boolean multi, boolean extended) {
         this.view = view;
         this.base = base;
         this.screen = screen;
         this.ink = ink;
         this.multi = multi;
         this.extended = extended;
         columns = view == View.GLYPHS ? 16 : 40;
         int rows = view == View.GLYPHS ? 16 : 25;
         image = new BufferedImage(columns * 8, rows * 8, BufferedImage.TYPE_INT_RGB);
         for(int cell = 0; cell < rows * columns; cell++) drawCell(cell);
      }

      private int code(int cell) { return view == View.GLYPHS ? cell : read(screen + cell); }
      private int pattern(int cell) {
         if(view == View.BITMAP) return base + cell * 8;
         return base + (code(cell) & (extended ? 63 : 255)) * 8;
      }

      private void drawCell(int cell) {
         int x = cell % columns * 8, y = cell / columns * 8;
         int bits = pattern(cell);
         int code = code(cell);
         int fg = view == View.GLYPHS ? ink : colors[cell] & 15;
         boolean bitmap = view == View.BITMAP;
         // In multicolour text each character can still select single-width pixels with colour bit 3 clear.
         boolean pairs = multi && (bitmap || view == View.GLYPHS || fg >= 8);
         int bg = bitmap && !pairs ? code & 15 : color(0x21 + (extended ? code >> 6 : 0));
         int c1 = bitmap ? code >> 4 : pairs ? color(0x22) : fg;
         int c2 = bitmap ? code & 15 : color(0x23);
         int c3 = bitmap ? fg : fg & 7;
         for(int row = 0; row < 8; row++)
            drawByte(image, x, y + row, read(bits + row), pairs, RGB[bg], RGB[c1], RGB[c2], RGB[c3]);
      }

      String describe(int x, int y) {
         int cell = y / 8 * columns + x / 8;
         int offset = pattern(cell) + y % 8;
         String data = "%s $%02X".formatted(address(offset), read(offset));
         if(view == View.GLYPHS) return "Code $%02X   Glyph %s".formatted(cell, data);
         return "%s %s   Screen %s $%02X   Colour $%04X $%X".formatted(
               view == View.BITMAP ? "Bitmap" : "Glyph", data, address(screen + cell),
               code(cell), 0xd800 + cell, colors[cell] & 15);
      }
   }

   private static void drawByte(BufferedImage image, int x, int y, int bits, boolean multi,
                                int zero, int one, int two, int three) {
      if(multi) {
         for(int i = 0; i < 8; i += 2) {
            int rgb = switch((bits >> (6 - i)) & 3) {
               case 0 -> zero;
               case 1 -> one;
               case 2 -> two;
               default -> three;
            };
            image.setRGB(x + i, y, rgb);
            image.setRGB(x + i + 1, y, rgb);
         }
      } else {
         for(int i = 0; i < 8; i++)
            image.setRGB(x + i, y, (bits & (0x80 >> i)) == 0 ? zero : one);
      }
   }
}
