package kickc.ic.ted;

import kickc.ic.Ted;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.*;

class TestMos7360 {
   private final byte[] ram = new byte[65536];
   private final byte[] rom = new byte[65536];
   private int keys = 255;
   private final Ted chip = ServiceLoader.load(Ted.Module.class).findFirst().orElseThrow()
         .create((address, selected) -> ((selected && address >= 0x8000 ? rom : ram)[address] & 255),
               strobe -> strobe & keys);

   private void tick(int count) {
      for(int i = 0; i < count; i++) chip.tick();
   }

   @Test
   void romSwitchAndKeyboardLatch() {
      assertTrue(chip.romEnabled());
      chip.write(0xff3f, 0xff);
      chip.write(0xff13, 0xd1);
      assertEquals(0xd0, chip.read(0xff13));
      chip.write(0x3e, 0);
      assertEquals(0xd1, chip.peek(0x13));
      keys = 0xf7;
      chip.write(0xff08, 0xfe);
      keys = 0xff;
      assertEquals(0xf6, chip.read(8));
      assertEquals(0xf6, chip.peek(8));
      chip.write(8, 255);
      assertEquals(0xff, chip.read(8));
   }

   @Test
   void timerLowByteStopsHighByteStartsAndOnlyFirstTimerReloads() {
      for(int r = 0; r < 6; r += 2) {
         chip.write(r, 7);
         chip.write(r + 1, 0);
      }
      tick(6);
      assertEquals(1, chip.peek(0));
      assertEquals(0, chip.read(9) & 0x58);
      tick(1);
      assertEquals(7, chip.read(0));
      assertEquals(255, chip.read(2));
      assertEquals(255, chip.read(5));
      assertEquals(0x58, chip.read(9) & 0xd8);
      chip.write(10, 0x08);
      assertTrue(chip.irq());
      assertEquals(0xd8, chip.peek(9) & 0xd8);
      chip.write(9, 8);
      assertFalse(chip.irq());
      assertEquals(0x50, chip.read(9) & 0xd8);
      tick(7);
      assertTrue(chip.irq());
      chip.write(0, 3);
      chip.write(9, 0xff);
      tick(20);
      assertFalse(chip.irq());
      assertEquals(3, chip.read(0));
      assertEquals(228, chip.read(4));
   }

   @Test
   void rasterCompareUsesNinthBitAndFreezeStopsCounters() {
      chip.write(10, 3);
      chip.write(11, 1);
      tick(Ted.CYCLES_PER_LINE * 257 - 1);
      assertFalse(chip.irq());
      assertEquals(0xff, chip.read(0x1c));
      assertEquals(0, chip.read(0x1d));
      chip.tick();
      assertEquals(257, chip.raster());
      assertTrue(chip.irq());
      chip.write(9, 2);
      chip.write(7, 0x20);
      tick(100);
      assertEquals(1, chip.cycle());
      assertEquals(257, chip.raster());
      assertFalse(chip.irq());
      chip.write(7, 0);
      tick((Ted.LINES_PER_FRAME - 257) * Ted.CYCLES_PER_LINE);
      assertEquals(1, chip.frames());
      assertEquals(0, chip.raster());
      assertEquals(0xfe, chip.read(0x1c));
   }

   @Test
   void videoFetchesStealTwoLinesPerCharacterRow() {
      assertEquals(2, chip.cpuCycles());
      chip.write(0x13, 2);
      assertEquals(1, chip.cpuCycles());
      chip.write(0x13, 0);
      chip.write(6, 0x1b);
      int dma = 0;
      int doubleSpeed = 0;
      for(int i = 0; i < Ted.CYCLES_PER_FRAME; i++) {
         if(chip.cpuCycles() == 0) dma++;
         if(chip.cpuCycles() == 2) doubleSpeed++;
         chip.tick();
      }
      assertEquals(40 * 2 * 25, dma);
      assertEquals(205 * 7 + 107 * 52, doubleSpeed);
   }

   private void text() {
      chip.write(6, 0x1b);
      chip.write(7, 8);
      chip.write(0x12, 4);
      chip.write(0x13, 0xd0);
      chip.write(0x14, 8);
      chip.write(0x19, 0x51);
      ram[0x800] = 0x71;
      ram[0xc00] = 1;
      rom[0xd008] = (byte)0x80;
      ram[0xd008] = 0x40;
   }

   private int pixel(BufferedImage image, int x) {
      return image.getRGB(Ted.BORDER_LEFT + x, Ted.BORDER_TOP) & 0xffffff;
   }

   @Test
   void independentCharacterBankReverseVideoAndLatchedColor() {
      text();
      chip.write(0x3f, 0);
      int white = pixel(chip.snapshot(), 0);
      assertEquals(0xffffff, white);
      assertEquals(0, pixel(chip.snapshot(), 1));
      chip.write(0x12, 0);
      assertEquals(white, pixel(chip.snapshot(), 1));
      ram[0xc00] = (byte)0x81;
      assertEquals(white, pixel(chip.snapshot(), 0));
      assertEquals(0, pixel(chip.snapshot(), 1));
      assertEquals(1, chip.cycle());
      tick(4 * Ted.CYCLES_PER_LINE);
      ram[0x800] = 0;
      tick(Ted.CYCLES_PER_LINE);
      assertEquals(white, pixel(chip.image(), 0));
      assertEquals(0, pixel(chip.snapshot(), 0));
      assertNotEquals(white, pixel(chip.image(), -1));
   }

   @Test
   void extendedAndMulticolorTextUseIndependentBackgrounds() {
      text();
      chip.write(6, 0x5b);
      chip.write(0x18, 0x51);
      ram[0xc00] = (byte)0xc1;
      BufferedImage extended = chip.snapshot();
      assertEquals(0xffffff, pixel(extended, 0));
      assertEquals(pixel(extended, -1), pixel(extended, 1));

      chip.write(7, 0x18);
      assertEquals(0, pixel(chip.snapshot(), 0)); // Illegal combination.
      chip.write(6, 0x1b);
      chip.write(0x16, 0x51);
      chip.write(0x17, 0x31);
      ram[0xc00] = 1;
      ram[0x800] = 0x79;
      rom[0xd008] = 0x1b;
      BufferedImage multi = chip.snapshot();
      assertEquals(0, pixel(multi, 0));
      assertEquals(pixel(multi, -1), pixel(multi, 2));
      assertEquals(pixel(multi, 4), pixel(multi, 5));
      assertEquals(0xffffff, pixel(multi, 6));
   }

   @Test
   void bitmapLumaChromaAndMulticolorPairs() {
      text();
      ram[0x800] = 0x27;
      ram[0xc00] = 0x11;
      ram[0x2000] = 0x1b; // 00 01 10 11
      chip.write(6, 0x3b);
      chip.write(0x12, 8);
      BufferedImage hires = chip.snapshot();
      int low = pixel(hires, 0);
      int high = pixel(hires, 3);
      assertTrue(high > low && low > 0);
      chip.write(7, 0x18);
      chip.write(0x16, 0x51);
      BufferedImage multi = chip.snapshot();
      assertEquals(0, pixel(multi, 0));
      assertEquals(high, pixel(multi, 2));
      assertEquals(high, pixel(multi, 3));
      assertEquals(low, pixel(multi, 4));
      assertEquals(pixel(multi, -1), pixel(multi, 6));
   }

   @Test
   void checkpointPreservesDmaAndAudioStateButKeepsDestinationWiring() {
      text();
      chip.write(0x0e, 0xc0);
      chip.write(0x0f, 0xe0);
      chip.write(0x10, 3);
      chip.write(0x12, 7);
      chip.write(0x11, 0x58);
      tick(4 * Ted.CYCLES_PER_LINE + 5);
      var other = new TestMos7360();
      other.text();
      var a = new ArrayList<Integer>();
      var b = new ArrayList<Integer>();
      chip.audio(a::add);
      other.chip.audio(b::add);
      other.chip.copyStateFrom(chip);
      tick(Ted.CYCLES_PER_FRAME);
      other.tick(Ted.CYCLES_PER_FRAME);
      assertEquals(a, b);
      assertTrue(a.stream().anyMatch(sample -> sample > 0));
      assertTrue(a.stream().anyMatch(sample -> sample < 0));
      assertEquals(pixel(chip.image(), 0), pixel(other.chip.image(), 0));
      other.keys = 0xf0;
      other.chip.write(8, 0xff);
      assertEquals(0xf0, other.chip.read(8));
      assertEquals(0xff, chip.read(8));
   }

   @Test
   void resamplingAndDigitalVolumeLimit() {
      chip.write(0x11, 0x9f);
      int[] samples = {0};
      chip.audio(sample -> {
         assertEquals(16000, sample);
         samples[0]++;
      });
      tick(Ted.CLOCK_HZ);
      assertEquals(Ted.SAMPLE_RATE, samples[0]);
   }
}
