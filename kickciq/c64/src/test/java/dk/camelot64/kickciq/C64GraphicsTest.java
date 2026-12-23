package dk.camelot64.kickciq;

import dk.camelot64.kickc.runtime.C64Palette;
import dk.camelot64.kickc.runtime.C64Roms;
import dk.camelot64.kickc.runtime.InProcessC64Runtime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

import static dk.camelot64.kickciq.C64GraphicsData.View;
import static org.junit.jupiter.api.Assertions.*;

class C64GraphicsTest {
   private final InProcessC64Runtime machine = new InProcessC64Runtime(
         new C64Roms(new byte[8192], new byte[8192], new byte[4096]));

   @BeforeEach
   void bankOne() {
      machine.write(0xdd02, 3);
      machine.write(0xdd00, 2);
      machine.write(0xd018, 0x18);
      machine.write(0xd021, 6);
      machine.write(0xd022, 7);
      machine.write(0xd023, 8);
   }

   private C64Snapshot capture() { return C64Snapshot.capture(machine, new int[0]); }

   private static void pixels(BufferedImage image, int x, int y, int... colors) {
      for(int color : colors)
         assertEquals(color < 0 ? 0 : C64Palette.get(color).getRGB(), image.getRGB(x++, y));
   }

   @Test
   void bitmapUsesVICBankMatrixAndColorRamAndKeepsItsOwnSnapshot() {
      machine.write(0x4400 + 41, 0xab);
      machine.write(0xd800 + 41, 0x0c);
      machine.write(0x6000 + 41 * 8 + 4, 0x1b);
      C64GraphicsData d = new C64GraphicsData(capture());
      machine.write(0x4400 + 41, 0);
      machine.write(0xd800 + 41, 0);
      var hires = d.new Map(View.BITMAP, d.bitmap(), d.matrix(), 1, false, false);
      pixels(hires.image, 8, 12, 11, 11, 11, 10, 10, 11, 10, 10);
      var multi = d.new Map(View.BITMAP, d.bitmap(), d.matrix(), 1, true, false);
      pixels(multi.image, 8, 12, 6, 6, 10, 10, 11, 11, 12, 12);
      assertEquals("Bitmap $614C $1B   Screen $4429 $AB   Colour $D829 $C", multi.describe(8, 12));
   }

   @Test
   void characterPreviewUsesVICColorsAndMixedSingleAndDoubleWidthCells() {
      machine.write(0x4400, 0x81);
      machine.write(0x4401, 0x81);
      machine.write(0xd800, 13);
      machine.write(0xd801, 5);
      machine.write(0x6000 + 0x81 * 8, 0x1b);
      machine.write(0x6008, 0x80);
      C64GraphicsData d = new C64GraphicsData(capture());
      var atlas = d.new Map(View.GLYPHS, d.charset(), d.matrix(), 4, true, false);
      pixels(atlas.image, 8, 64, 6, 6, 7, 7, 8, 8, 4, 4);
      assertEquals("Code $81   Glyph $6408 $1B", atlas.describe(8, 64));
      var text = d.new Map(View.SCREEN, d.charset(), d.matrix(), 1, true, false);
      pixels(text.image, 0, 0, 6, 6, 7, 7, 8, 8, 5, 5, 6, 6, 6, 5, 5, 6, 5, 5);
      var extended = d.new Map(View.SCREEN, d.charset(), d.matrix(), 1, false, true);
      pixels(extended.image, 0, 0, 13, 8, 8);
   }

   @Test
   void spritePointersAndColorsReachTheEndOfTheBank() throws Exception {
      machine.write(0x47ff, 255);
      machine.write(0x7ffe, 0x1b);
      machine.write(0xd025, 2);
      machine.write(0xd026, 3);
      machine.write(0xd02e, 4);
      machine.write(0xd010, 128);
      machine.write(0xd00e, 20);
      machine.write(0xd015, 128);
      machine.write(0xd01c, 128);
      C64Snapshot snapshot = capture();
      C64GraphicsData d = new C64GraphicsData(snapshot);
      pixels(d.sprite(7, true), 16, 20, -1, -1, 2, 2, 4, 4, 3, 3);
      pixels(d.sprite(7, false), 16, 20, -1, -1, -1, 4, 4, -1, 4, 4);
      SwingUtilities.invokeAndWait(() -> {
         C64Graphics views = new C64Graphics();
         views.update(snapshot);
         JTable sprites = (JTable) canvas(views.sprites());
         assertEquals(8, sprites.getRowCount());
         assertEquals(276, sprites.getValueAt(7, 3));
         assertEquals("$7FC0", sprites.getValueAt(7, 5));
         assertEquals("$47FF $FF", sprites.getValueAt(7, 6));
         assertEquals("Multicolour", sprites.getValueAt(7, 8));
         assertNotSame(canvas(views.bitmap()), canvas(views.characters()));
         views.update(null);
         assertEquals(0, sprites.getRowCount());
      });
   }

   private static Component canvas(JComponent panel) {
      JScrollPane pane = (JScrollPane) ((BorderLayout) panel.getLayout()).getLayoutComponent(BorderLayout.CENTER);
      return pane.getViewport().getView();
   }
}
