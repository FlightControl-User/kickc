package dk.camelot64.kickc.runtime;

import java.awt.Color;

/**
 * Standard C64 palette (Pepto-like values) used for char-mode rendering.
 */
public final class C64Palette {

   private static final Color[] COLORS = new Color[]{
         new Color(0x00, 0x00, 0x00), // 0 black
         new Color(0xff, 0xff, 0xff), // 1 white
         new Color(0x88, 0x00, 0x00), // 2 red
         new Color(0xaa, 0xff, 0xee), // 3 cyan
         new Color(0xcc, 0x44, 0xcc), // 4 purple
         new Color(0x00, 0xcc, 0x55), // 5 green
         new Color(0x00, 0x00, 0xaa), // 6 blue
         new Color(0xee, 0xee, 0x77), // 7 yellow
         new Color(0xdd, 0x88, 0x55), // 8 orange
         new Color(0x66, 0x44, 0x00), // 9 brown
         new Color(0xff, 0x77, 0x77), // 10 light red
         new Color(0x33, 0x33, 0x33), // 11 dark gray
         new Color(0x77, 0x77, 0x77), // 12 gray
         new Color(0xaa, 0xff, 0x66), // 13 light green
         new Color(0x00, 0x88, 0xff), // 14 light blue
         new Color(0xbb, 0xbb, 0xbb)  // 15 light gray
   };

   private C64Palette() {
   }

   public static Color get(int colorIndex) {
      return COLORS[colorIndex & 0x0f];
   }
}

