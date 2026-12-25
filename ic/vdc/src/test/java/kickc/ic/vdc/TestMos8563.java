package kickc.ic.vdc;

import kickc.ic.C128Vdc;
import org.junit.jupiter.api.Test;

import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.*;

class TestMos8563 {
   private static final C128Vdc.Module MODULE = ServiceLoader.load(C128Vdc.Module.class).findFirst().orElseThrow();
   private static final int BLACK = 0xff000000, WHITE = 0xffffffff, YELLOW = 0xffffff55;
   private final C128Vdc vdc = MODULE.create();

   private void write(int register, int value) {
      vdc.write(0xd600, register);
      for(int n = 0; n < 257; n++) {
         if((vdc.read(0xd600) & 0x80) != 0) {
            vdc.write(0xd601, value);
            return;
         }
         vdc.tick();
      }
      fail("VDC never became ready");
   }

   private void address(int pointer) {
      write(18, pointer >>> 8);
      write(19, pointer);
   }

   private void store(int pointer, int... data) {
      address(pointer);
      for(int value : data) write(31, value);
   }

   private void text() {
      write(1, 80);
      write(4, 38);
      write(6, 25);
      write(9, 7);
      write(10, 0x20);
      write(11, 8);
      write(20, 8);
      write(22, 0x78);
      write(23, 7);
      write(25, 0x47);
      write(26, 0xf0);
      write(28, 0x20);
      write(29, 7);
      write(0, 127);
   }

   @Test
   void portsMirrorAndOnlyDataReadsAdvanceThePointer() {
      assertEquals("mos8563", MODULE.id());
      assertEquals(1, vdc.read(0xd600) & 7);
      store(0xffff, 0xab, 0xcd);
      assertEquals(0xab, vdc.peekVram(0x3fff));
      assertEquals(0xcd, vdc.peekVram(0));
      address(0xffff);
      vdc.tick();
      vdc.write(0xd6fe, 31);
      assertEquals(0xab, vdc.peek(0xd6ff));
      assertEquals(0xab, vdc.register(31));
      assertEquals(0xab, vdc.read(0xd601));
      assertEquals(0, vdc.read(0xd600) & 0x80);
      vdc.tick();
      assertEquals(0xcd, vdc.read(1));
      assertEquals(0, vdc.register(18));
      assertEquals(1, vdc.register(19));
   }

   @Test
   void registerSelectionAndUnusedBitsMatchTheCpuDataPort() {
      vdc.write(0xd600, 0xc0 | 28);
      assertEquals(0, vdc.read(0xd600) & 0x80);
      vdc.tick();
      assertEquals(0x80, vdc.read(0xd600) & 0x80);
      vdc.write(0xd601, 0x20);
      assertEquals(0x2f, vdc.read(0xd601));
      write(9, 0xa7);
      assertEquals(7, vdc.register(9));
      assertEquals(0xe7, vdc.read(1));
      write(63, 1);
      assertEquals(0xff, vdc.read(1));
   }

   @Test
   void fillUsesTheDataLatchAndAZeroCountTransfersAnother256Bytes() {
      store(0x100, 0x41);
      write(30, 0);
      for(int n = 0; n < 256; n++) {
         assertEquals(0, vdc.read(0) & 0x80);
         vdc.tick();
         assertEquals(0x41, vdc.peekVram(0x101 + n));
      }
      assertEquals(0x80, vdc.read(0) & 0x80);
      assertEquals(0, vdc.peekVram(0x201));
      assertEquals(2, vdc.register(18));
      assertEquals(1, vdc.register(19));
   }

   @Test
   void overlappingForwardCopyResumesIndependentlyFromCheckpoint() {
      store(0x1fe, 0x41, 0x42);
      write(24, 0x80);
      write(32, 1);
      write(33, 0xfe);
      write(30, 5);
      vdc.tick();
      var copy = MODULE.create();
      copy.copyStateFrom(vdc);
      vdc.reset();
      assertEquals(0, vdc.peekVram(0x200));
      for(int i = 0; i < 4; i++) copy.tick();
      assertEquals(0x80, copy.read(0) & 0x80);
      for(int i = 0; i < 5; i++) assertEquals(0x41 + i % 2, copy.peekVram(0x200 + i));
      assertEquals(2, copy.register(32));
      assertEquals(3, copy.register(33));
      assertEquals(5, copy.register(19));
   }

   @Test
   void textUsesBothFontBanksAttributesAndAllEightyColumns() {
      text();
      store(0x2010, 0x80);
      store(0x3010, 0x40);
      store(0, 1, 1, 1);
      store(0x800, 13, 0x8f, 0x6f);
      store(1999, 1);
      store(0x800 + 1999, 0x8d);
      var image = vdc.snapshot();
      assertEquals(640, image.getWidth());
      assertEquals(200, image.getHeight());
      assertEquals(YELLOW, image.getRGB(0, 0));
      assertEquals(BLACK, image.getRGB(8, 0));
      assertEquals(WHITE, image.getRGB(9, 0));
      assertEquals(BLACK, image.getRGB(16, 0));
      assertEquals(WHITE, image.getRGB(17, 0));
      assertEquals(BLACK, image.getRGB(17, 7));
      assertEquals(YELLOW, image.getRGB(633, 192));
      assertEquals(BLACK, vdc.image().getRGB(0, 0));
   }

   @Test
   void cursorUsesTheDisplayAddressAndProgrammedRowStride() {
      text();
      write(12, 1);
      write(13, 2);
      write(27, 8);
      write(25, 7); // global foreground
      write(14, 1);
      write(15, 2 + 88 + 3);
      write(10, 6);
      var image = vdc.snapshot();
      assertEquals(BLACK, image.getRGB(24, 13));
      assertEquals(WHITE, image.getRGB(24, 14));
      assertEquals(WHITE, image.getRGB(31, 15));
      assertEquals(BLACK, image.getRGB(32, 15));
      write(24, 0x40);
      assertEquals(BLACK, vdc.snapshot().getRGB(24, 14));
   }

   @Test
   void bitmapUsesOneBytePerEightPixelsAndTwoColorsPerCell() {
      text();
      write(25, 0xc7);
      store(0x800, 0xdf);
      store(80, 0x01);
      var image = vdc.snapshot();
      assertEquals(YELLOW, image.getRGB(0, 0));
      assertEquals(YELLOW, image.getRGB(6, 1));
      assertEquals(WHITE, image.getRGB(7, 1));
      write(25, 0x87);
      assertEquals(BLACK, vdc.snapshot().getRGB(0, 0));
   }

   @Test
   void scrollingOneDotPreservesTheAlignedBitmapAcrossCellBoundaries() {
      text();
      write(25, 0xc7);
      store(0, 0x9a, 0x36);
      store(79, 0xf1);
      store(0x800, 0xdf, 0xfd);
      store(0x800 + 79, 0x0d);
      var aligned = vdc.snapshot();
      write(25, 0xc6);
      var shifted = vdc.snapshot();
      for(int x = 0; x < 639; x++)
         assertEquals(aligned.getRGB(x + 1, 0), shifted.getRGB(x, 0));
      assertEquals(YELLOW, shifted.getRGB(638, 0));
   }

   @Test
   void midLineClockWritesAndCheckpointsPreserveTheDotPhase() {
      // One scanline per frame. At 128 cells of 8 dots the line takes just over 63 ticks.
      write(22, 0x78);
      write(0, 127);
      for(int i = 0; i < 30; i++) vdc.tick();
      write(22, 0x38); // 4 dots per cell, register selection consumes tick 31
      assertEquals(0, vdc.frames());
      vdc.tick();
      assertEquals(1, vdc.frames());
      write(25, 0x10); // 3 doubled dots per cell, so this line ends on its 48th tick
      for(int i = 0; i < 45; i++) vdc.tick();
      assertEquals(1, vdc.frames());
      var copy = MODULE.create();
      copy.copyStateFrom(vdc);
      copy.tick();
      assertEquals(2, copy.frames());
      write(0, 0);
      for(int i = 0; i < 100; i++) vdc.tick();
      assertEquals(2, vdc.frames());
      copy.reset();
      for(int i = 0; i < 100; i++) copy.tick();
      assertEquals(0, copy.frames());
   }

   @Test
   void rasterUsesTheVdcClockAndRaisesVerticalBlankAfterTheLastRow() {
      text();
      store(0x2000, 0x80);
      store(0x800, 13);
      for(int i = 0; i < 12_500; i++) vdc.tick();
      assertEquals(0, vdc.read(0) & 0x20);
      assertEquals(YELLOW, vdc.image().getRGB(0, 0));
      for(int i = 0; i < 200; i++) vdc.tick();
      assertEquals(0x20, vdc.read(0) & 0x20);
      for(int i = 0; i < 7_000; i++) vdc.tick();
      assertEquals(1, vdc.frames());
      assertEquals(0, vdc.read(0) & 0x20);
   }
}
