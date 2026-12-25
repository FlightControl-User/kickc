package kickc.ic.vic;

import kickc.ic.C64Palette;
import kickc.ic.C64VicII;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

import static kickc.ic.C64VicII.*;
import static org.junit.jupiter.api.Assertions.*;

class TestC64VicII {
   private final byte[] memory = new byte[16384];
   private final byte[] colors = new byte[1024];
   private static final C64VicII.Module MODULE = ServiceLoader.load(C64VicII.Module.class).findFirst().orElseThrow();
   private final C64VicII vic = MODULE.create(a -> memory[a], a -> colors[a]);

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

   @Test
   void badLineWarnsForThreeCyclesThenTakesFortyPhi2Slots() {
      run(51 * CYCLES_PER_LINE);
      for(int cycle = 1; cycle <= 63; cycle++) {
         assertEquals(cycle >= 15 && cycle <= 54, vic.tick(), "AEC cycle " + cycle);
         assertEquals(cycle >= 12 && cycle <= 54, vic.baLow(), "BA cycle " + cycle);
      }
   }

   @Test
   void phi1GraphicsReadPrecedesPhi2MatrixAndColorRead() {
      var reads = new ArrayList<Integer>();
      var chip = MODULE.create(a -> { reads.add(a); return 1; }, a -> { reads.add(0xd800 + a); return 2; });
      chip.write(0x11, 0x1b);
      chip.write(0x18, 0x14);
      for(int i = 0; i < 51 * CYCLES_PER_LINE + 14; i++) chip.tick();
      reads.clear();
      assertTrue(chip.tick());
      assertTrue(chip.tick());
      assertEquals(List.of(0x3ffc, 0x0400, 0xd800, 0x1008, 0x0401, 0xd801), reads);
   }

   @Test
   void lateBadLineFetchUsesFloatingByteAndCpuColorUntilAecFalls() {
      // Changing YSCROLL after cycle 13 starts BA in 14. The VIC can
      // drive addresses in cycle 17 only. Character $ff draws the first two cells.
      // Row 0 is above the border. Check the same cached characters on row 1.
      memory[0x17f9] = (byte)0xff;
      memory[0x1001] = (byte)0xff;
      colors[2] = 9;
      run(50 * CYCLES_PER_LINE + 13);
      vic.write(0x11, 0x1a);
      for(int cycle = 14; cycle <= 16; cycle++) {
         assertFalse(vic.tick());
         assertTrue(vic.baLow());
         vic.cpuBus(0xb0 | (cycle - 12));
      }
      assertTrue(vic.tick());
      run(CYCLES_PER_LINE + 4);
      pixels(vic.image(), 0, 0, 3);
      pixels(vic.image(), 8, 0, 4);
      pixels(vic.image(), 16, 0, 9);
   }

   @Test
   void spriteThreeWarnsAcrossLineBoundaryAndRestoresMidWarning() {
      vic.write(7, 58);
      vic.write(0x15, 8);
      run(58 * CYCLES_PER_LINE + 60);
      assertFalse(vic.baLow());
      assertFalse(vic.tick()); // 61
      assertTrue(vic.baLow());
      var copy = MODULE.create(a -> memory[a], a -> colors[a]);
      copy.copyStateFrom(vic);
      for(var chip : List.of(vic, copy)) {
         assertTrue(chip.baLow());
         for(int cycle : new int[]{62, 63, 1, 2, 3}) {
            assertEquals(cycle, chip.cycle());
            assertEquals(cycle == 1 || cycle == 2, chip.tick());
            assertEquals(cycle != 3, chip.baLow());
         }
      }
   }

   @Test
   void spriteZeroStartAtSecondYCheckCannotBypassTheBaDelay() {
      vic.write(1, 58);
      run(58 * CYCLES_PER_LINE + 55);
      vic.write(0x15, 1);
      for(int cycle = 56; cycle <= 60; cycle++) {
         assertEquals(cycle == 59, vic.tick());
         assertEquals(cycle <= 59, vic.baLow());
      }
   }

   @Test
   void rasterAndItsIrqAdvanceInCycleOneExceptAtFrameWrap() {
      vic.write(0x12, 1);
      vic.write(0x1a, 1);
      run(CYCLES_PER_LINE);
      assertEquals(0, vic.read(0x12));
      assertFalse(vic.irq());
      vic.tick();
      assertEquals(1, vic.read(0x12));
      assertTrue(vic.irq());
      vic.write(0x19, 1);
      vic.write(0x12, 0);
      run(CYCLES_PER_FRAME - CYCLES_PER_LINE);
      assertEquals(1, vic.frames());
      assertEquals(311 & 255, vic.read(0x12));
      assertFalse(vic.irq());
      vic.tick();
      assertEquals(0, vic.read(0x12));
      assertTrue(vic.irq());
   }

   @Test
   void inactiveSpritesRefreshAndIdleAccessesFillPhi1WithoutTakingCpuSlots() {
      assertEquals("mos6569", MODULE.id());
      var reads = new ArrayList<Integer>();
      var chip = MODULE.create(a -> { reads.add(a); return 0; }, a -> 0);
      chip.write(0x18, 0x14);
      for(int i = 0; i < CYCLES_PER_LINE; i++) assertFalse(chip.tick());
      assertEquals(63, reads.size());
      assertEquals(List.of(0x7fb, 0x3fff, 0x7fc, 0x3fff, 0x7fd, 0x3fff, 0x7fe, 0x3fff, 0x7ff, 0x3fff),
            reads.subList(0, 10));
      assertEquals(List.of(0x3fff, 0x3ffe, 0x3ffd, 0x3ffc, 0x3ffb), reads.subList(10, 15));
      for(int cycle = 16; cycle <= 57; cycle++) assertEquals(0x3fff, reads.get(cycle - 1));
      assertEquals(List.of(0x7f8, 0x3fff, 0x7f9, 0x3fff, 0x7fa, 0x3fff), reads.subList(57, 63));
      for(int i = 0; i < 11; i++) chip.tick();
      assertEquals(0x3ffa, reads.getLast());
   }

   @Test
   void checkpointBetweenSpriteFetchesPreservesTheFirstByte() {
      vic.write(0, 24);
      vic.write(1, 58);
      vic.write(0x27, 4);
      memory[0x07f8] = 0x20;
      memory[0x0800] = (byte)0x80;
      run(58 * CYCLES_PER_LINE + 54);
      assertEquals(55, vic.cycle());
      vic.write(0x15, 1);
      assertEquals(1, run(4)); // Cycle 58 fetched the pointer and first byte.
      memory[0x0800] = 0;
      memory[0x0801] = (byte)0x80;
      C64VicII copy = MODULE.create(a -> memory[a], a -> colors[a]);
      copy.copyStateFrom(vic);
      assertTrue(copy.tick());
      for(int i = 0; i < CYCLES_PER_LINE; i++) copy.tick();
      pixels(copy.image(), 0, 8, 4, 6);
      pixels(copy.image(), 8, 8, 4, 6);
      assertEquals(59, vic.cycle());
   }

   private static void pixels(BufferedImage image, int x, int y, int... colors) {
      for(int color : colors)
         assertEquals(C64Palette.get(color).getRGB(), image.getRGB(BORDER_LEFT + x++, BORDER_TOP + y));
   }

   @Test
   void maskedRasterIrqUsesNineBitComparatorAndWriteOneToClear() {
      vic.write(0xd011, 0x9b);
      vic.write(0xd012, 2);
      run(2 * CYCLES_PER_LINE + 1);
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
      run(54 * CYCLES_PER_LINE + 1);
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
   void transparentSpritePreservesEveryScrolledDotAndBothBorders() {
      vic.write(0, 128);
      vic.write(1, 58);
      memory[0x07f8] = 0x20; // transparent sprite at $0800, active on raster 59
      memory[0x1000] = (byte) 0x95;
      for(int i = 0; i < 40; i++) colors[40 + i] = (byte) (i & 15);
      for(int mode = 0; mode < 16; mode++) {
         vic.write(0x16, mode);
         vic.write(0x15, 0);
         var plain = vic.snapshot();
         vic.write(0x15, 1);
         var composited = vic.snapshot();
         for(int x = 0; x < FULL_SCREEN_WIDTH; x++)
            assertEquals(plain.getRGB(x, BORDER_TOP + 8), composited.getRGB(x, BORDER_TOP + 8));
      }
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
      // On bad lines 59, 67, 75 BA stays low into sprite 0's slot, so the
      // bus remains disconnected for cycles 55-57 as well.
      assertEquals(1000 + 2 * 21 * 2 + 3 * 3, run(CYCLES_PER_FRAME));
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
