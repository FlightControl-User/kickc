package dk.camelot64.kickc.runtime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static dk.camelot64.kickc.runtime.C64ScreenViewer.BORDER_LEFT;
import static dk.camelot64.kickc.runtime.C64ScreenViewer.BORDER_TOP;
import static dk.camelot64.kickc.runtime.C64VicII.CYCLES_PER_FRAME;
import static dk.camelot64.kickc.runtime.C64VicII.CYCLES_PER_LINE;
import static org.junit.jupiter.api.Assertions.*;

class TestC64VicII {
   private final byte[] memory = new byte[16384];
   private final byte[] colors = new byte[1024];
   private final C64VicII vic = new C64VicII(a -> memory[a], a -> colors[a]);

   @BeforeEach
   void enableDisplay() {
      vic.write(0xd011, 0x1b);
      vic.write(0xd016, 8);
      vic.write(0xd018, 0x14);
      vic.write(0xd020, 14);
      vic.write(0xd021, 6);
   }

   private int run(int cycles) {
      int stalls = 0;
      for(int i = 0; i < cycles; i++)
         if(vic.tick())
            stalls++;
      return stalls;
   }

   private static void pixels(BufferedImage image, int x, int y, int... colors) {
      for(int color : colors)
         assertEquals(C64Palette.get(color).getRGB(), image.getRGB(BORDER_LEFT + x++, BORDER_TOP + y));
   }

   @Test
   void maskedRasterIrqUsesNineBitComparatorAndWriteOneToClear() {
      vic.write(0xd011, 0x9b);
      vic.write(0xd012, 2);
      run(2 * CYCLES_PER_LINE);
      assertEquals(2, vic.read(0xd012));
      assertEquals(0x1b, vic.read(0xd011));
      assertEquals(0x70, vic.peek(0xd019));
      run(256 * CYCLES_PER_LINE);
      assertEquals(0x9b, vic.read(0xd011));
      assertEquals(0x71, vic.peek(0xd019));
      assertFalse(vic.irq());
      vic.write(0xd05a, 1);
      assertTrue(vic.irq());
      vic.write(0xd019, 6);
      assertEquals(0xf1, vic.read(0x19));
      vic.write(0xd019, 1);
      assertFalse(vic.irq());
      run(54 * CYCLES_PER_LINE);
      assertEquals(1, vic.frames());
      assertEquals(0, vic.read(0xd012));
      assertEquals(0x1b, vic.read(0xd011));
   }

   @Test
   void lightPenLatchesOncePerFrameAndResetClearsState() {
      vic.write(0x1a, 8);
      run(CYCLES_PER_LINE * 5 + 19);
      vic.lightPen();
      assertTrue(vic.irq());
      assertEquals(30, vic.peek(0x13));
      assertEquals(5, vic.peek(0x14));
      vic.write(0x19, 8);
      run(CYCLES_PER_LINE);
      vic.lightPen();
      assertFalse(vic.irq());
      assertEquals(5, vic.peek(0x14));
      run(CYCLES_PER_FRAME);
      vic.lightPen();
      assertTrue(vic.irq());
      assertEquals(6, vic.peek(0x14));
      vic.reset();
      assertFalse(vic.irq());
      assertEquals(0, vic.frames());
      assertEquals(0, vic.peek(0x14));
      assertEquals(0, run(CYCLES_PER_FRAME));
   }

   @Test
   void capturesMatrixAndColorRamOnlyOnBadLines() {
      memory[0x400] = 1;
      colors[0] = 10;
      memory[0x1008] = (byte) 0x80;
      memory[0x1009] = (byte) 0x40;
      assertEquals(0, run(51 * CYCLES_PER_LINE + 14));
      assertEquals(40, run(40));
      memory[0x400] = 0;
      colors[0] = 2;
      assertEquals(24 * 40, run(CYCLES_PER_FRAME - 51 * CYCLES_PER_LINE - 54));
      pixels(vic.image(), -1, 0, 14, 10, 6);
      pixels(vic.image(), 0, 1, 6, 10, 6);
      pixels(vic.snapshot(), 0, 0, 6, 6);
      assertEquals(1, vic.frames());
      pixels(vic.image(), 0, 0, 10, 6);
   }

   @Test
   void multicolorTextKeepsSingleColorCellsAndExtendedTextSelectsBackground() {
      memory[0x400] = 1;
      memory[0x401] = 1;
      memory[0x1008] = 0x1b;
      colors[0] = 13;
      colors[1] = 5;
      vic.write(0x16, 0x18);
      vic.write(0x22, 7);
      vic.write(0x23, 8);
      pixels(vic.snapshot(), 0, 0, 6, 6, 7, 7, 8, 8, 5, 5, 6, 6, 6, 5, 5, 6, 5, 5);
      vic.write(0x16, 8);
      vic.write(0x11, 0x5b);
      memory[0x400] = (byte) 0x81;
      pixels(vic.snapshot(), 0, 0, 8, 8, 8, 13, 13, 8, 13, 13);
   }

   @Test
   void bothBitmapModesUseRelocatedMatrixAndBitmapAddresses() {
      vic.write(0x18, 0x38);
      vic.write(0x11, 0x3b);
      memory[0x0c00 + 41] = (byte) 0xab;
      memory[0x2000 + 41 * 8 + 4] = 0x1b;
      colors[41] = 12;
      pixels(vic.snapshot(), 8, 12, 11, 11, 11, 10, 10, 11, 10, 10);
      vic.write(0x16, 0x18);
      pixels(vic.snapshot(), 8, 12, 6, 6, 10, 10, 11, 11, 12, 12);
   }

   @Test
   void fineScrollAndBorderColorsFollowTheBeam() {
      vic.write(0x16, 0x0d);
      memory[0x1000] = (byte) 0x81;
      colors[0] = 2;
      colors[1] = 3;
      run(52 * CYCLES_PER_LINE);
      vic.write(0xd020, 9);
      run(CYCLES_PER_LINE);
      pixels(vic.image(), -1, 0, 14, 6, 6, 6, 6, 6, 2, 6);
      pixels(vic.image(), 12, 0, 2, 3);
      pixels(vic.image(), -1, 1, 9, 6);
      vic.write(0x16, 0);
      pixels(vic.snapshot(), 6, 0, 9, 2, 3);
   }

   @Test
   void spritePriorityAndCollisionsUseSeparateIrqAndReadToClearLatches() {
      vic.write(0x15, 3);
      vic.write(0x1a, 6);
      vic.write(0x1b, 1);
      vic.write(0x27, 4);
      vic.write(0x28, 5);
      for(int i = 0; i < 2; i++) {
         vic.write(i * 2, 24);
         vic.write(i * 2 + 1, 58); // avoid a second Y match on lines 256-311
         memory[0x07f8 + i] = 0x20;
      }
      memory[0x800] = (byte) 0xc0;
      memory[0x1000] = (byte) 0x80;
      colors[40] = 1; // The sprites overlap the first cell of character row 1.
      assertEquals(1000 + 2 * 21 * 2, run(CYCLES_PER_FRAME));
      pixels(vic.image(), 0, 8, 1, 4, 6);
      assertEquals(3, vic.peek(0x1e));
      assertEquals(3, vic.peek(0x1f));
      assertTrue(vic.irq());
      vic.write(0x19, 6);
      assertFalse(vic.irq());
      run(CYCLES_PER_FRAME);
      assertFalse(vic.irq());
      assertEquals(3, vic.read(0xd01e));
      assertEquals(0, vic.read(0xd01e));
      run(CYCLES_PER_FRAME);
      assertEquals(4, vic.peek(0x19) & 6);
      assertEquals(3, vic.read(0xd01f));
      assertTrue(vic.irq());
   }

   @Test
   void spriteSevenSupportsHighXMulticolorAndBothExpansions() {
      vic.write(14, 8);
      vic.write(15, 58);
      for(int register : new int[]{0x10, 0x15, 0x17, 0x1c, 0x1d})
         vic.write(register, 128);
      vic.write(0x25, 2);
      vic.write(0x26, 3);
      vic.write(0x2e, 4);
      memory[0x7ff] = 0x20;
      memory[0x800] = 0x1b;
      assertEquals(1000 + 42 * 2, run(CYCLES_PER_FRAME));
      for(int y = 8; y < 10; y++)
         pixels(vic.image(), 240, y, 6, 6, 6, 6, 2, 2, 2, 2, 4, 4, 4, 4, 3, 3, 3, 3);
      pixels(vic.image(), 244, 10, 6);
   }
}
