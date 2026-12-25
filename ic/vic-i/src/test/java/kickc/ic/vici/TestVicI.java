package kickc.ic.vici;

import kickc.ic.VicI;
import kickc.ic.VicI.Standard;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.*;

class TestVicI {
   private final int[] memory = new int[16384];
   private final int[] colors = new int[1024];
   private final VicI vic = create("mos6561");

   private VicI create(String id) {
      return ServiceLoader.load(VicI.Module.class).stream().map(ServiceLoader.Provider::get)
            .filter(module -> module.id().equals(id)).findFirst().orElseThrow()
            .create(address -> memory[address], index -> colors[index]);
   }

   private static void tick(VicI chip, int count) {
      for(int i = 0; i < count; i++) chip.tick();
   }

   @Test
   void providersAndRasterReadback() {
      VicI ntsc = create("mos6560");
      assertEquals(Standard.NTSC, ntsc.standard());
      assertEquals(Standard.PAL, vic.standard());
      assertThrows(IllegalArgumentException.class, () -> vic.copyStateFrom(ntsc));
      for(VicI chip : new VicI[]{vic, ntsc}) {
         Standard standard = chip.standard();
         chip.write(0x9003, 0xff);
         chip.write(0x9004, 17);
         for(int line = 0; line < standard.linesPerFrame; line++) {
            assertEquals(1, chip.cycle());
            assertEquals(line, chip.raster());
            assertEquals(line >> 1, chip.peek(4));
            assertEquals(127 | ((line & 1) << 7), chip.read(0x9003));
            tick(chip, standard.cyclesPerLine);
         }
         assertEquals(1, chip.frames());
         assertEquals(0, chip.raster());
         assertEquals(1, chip.cycle());
         assertEquals(standard.width, chip.image().getWidth());
         assertEquals(standard.height, chip.image().getHeight());
      }
   }

   @Test
   void onlyNtscAlternatesHalfLinesInInterlace() {
      vic.write(0, 0x80);
      tick(vic, 71 * 312);
      assertEquals(1, vic.frames());
      VicI ntsc = create("mos6560");
      ntsc.write(0, 0x80);
      tick(ntsc, 262 * 65 + 31);
      assertEquals(0x83, ntsc.read(4));
      ntsc.tick();
      assertEquals(1, ntsc.frames());
      tick(ntsc, 262 * 65 + 33);
      assertEquals(2, ntsc.frames());
      assertEquals(0, ntsc.raster());
   }

   @Test
   void penAndPaddlesAreLatchedInputs() {
      tick(vic, 71 * 79 + 9);
      vic.lightPen();
      vic.paddles(38, 112);
      tick(vic, 300);
      for(int r = 6; r < 10; r++) vic.write(r, 0);
      assertEquals(19, vic.read(6));
      assertEquals(39, vic.read(7));
      assertEquals(38, vic.read(8));
      assertEquals(112, vic.read(9));
      vic.reset();
      assertEquals(255, vic.read(8));
      assertEquals(255, vic.read(9));
      assertEquals(0, vic.read(6));
      assertEquals(0, vic.frames());
      assertEquals(1, vic.cycle());
   }

   private void text() {
      vic.write(0, 12);
      vic.write(1, 38);
      vic.write(2, 0x96);
      vic.write(3, 46);
      vic.write(5, 0xf0);
      vic.write(15, 0x0e);
      memory[0x3e00] = 1;
      memory[8] = 0x80;
      colors[0x200] = 1;
   }

   private static int pixel(BufferedImage image, int x, int y) {
      return image.getRGB(56 + x * 2, 48 + y) & 0xffffff;
   }

   @Test
   void matrixOffsetSelectsBothScreenAndColorRamAndReverseSwapsColors() {
      text();
      BufferedImage normal = vic.snapshot();
      assertEquals(0xffffff, pixel(normal, 0, 0));
      assertEquals(0, pixel(normal, 1, 0));
      assertNotEquals(0, pixel(normal, -1, 0));
      assertEquals(0, pixel(vic.image(), 0, 0));
      assertEquals(0, vic.frames());
      assertEquals(1, vic.cycle());
      tick(vic, Standard.PAL.cyclesPerFrame);
      assertEquals(pixel(normal, 0, 0), pixel(vic.image(), 0, 0));
      vic.write(15, 6);
      BufferedImage reverse = vic.snapshot();
      assertEquals(0, pixel(reverse, 0, 0));
      assertEquals(0xffffff, pixel(reverse, 1, 0));
      vic.write(2, 22);
      vic.write(5, 0xc0);
      vic.write(15, 0x0e);
      memory[0x3000] = 2;
      colors[0] = 1;
      memory[16] = 0x40;
      BufferedImage expanded = vic.snapshot();
      assertEquals(0, pixel(expanded, 0, 0));
      assertEquals(0xffffff, pixel(expanded, 1, 0));
   }

   @Test
   void doubleHeightAndProgrammableOrigin() {
      text();
      vic.write(0, 13);
      vic.write(1, 39);
      vic.write(3, 5);
      memory[16 + 15] = 0x80;
      memory[0x3e00 + 22] = 1;
      memory[16] = 0x40;
      colors[0x200 + 22] = 1;
      BufferedImage frame = vic.snapshot();
      int border = pixel(frame, 0, 0);
      assertEquals(border, pixel(frame, 3, 2));
      assertEquals(border, pixel(frame, 4, 1));
      assertEquals(0xffffff, pixel(frame, 4, 17));
      assertEquals(0xffffff, pixel(frame, 5, 18));
      assertEquals(border, pixel(frame, 4, 34));
   }

   @Test
   void multicolorUsesFourIndependentColorsRegardlessOfReverse() {
      text();
      memory[8] = 0x1b;
      colors[0x200] = 9;
      vic.write(14, 0xef);
      for(int control : new int[]{6, 14}) {
         vic.write(15, control);
         BufferedImage frame = vic.snapshot();
         assertEquals(0, pixel(frame, 0, 0));
         assertEquals(pixel(frame, -1, 0), pixel(frame, 2, 0));
         assertEquals(0xffffff, pixel(frame, 4, 0));
         assertNotEquals(0, pixel(frame, 6, 0));
         assertNotEquals(pixel(frame, 2, 0), pixel(frame, 6, 0));
         assertNotEquals(0xffffff, pixel(frame, 6, 0));
         for(int x = 0; x < 8; x += 2)
            assertEquals(pixel(frame, x, 0), pixel(frame, x + 1, 0));
      }
   }

   @Test
   void phi1ReadsCodeAndGlyphOnSuccessiveClocksAndOutputsFourDotsPerClock() {
      text();
      memory[8] = 0xf0;
      tick(vic, 76 * 71 + 12);
      vic.tick();
      assertEquals(1, vic.phi1Data());
      memory[0x3e00] = colors[0x200] = 0;
      vic.tick();
      assertEquals(0xf0, vic.phi1Data());
      memory[8] = 0;
      vic.tick();
      assertEquals(0xffffff, pixel(vic.image(), 0, 0));
      assertEquals(0, pixel(vic.image(), 4, 0));
      vic.write(15, 0x1e);
      vic.tick();
      assertEquals(0xffffff, pixel(vic.image(), 4, 0));
   }

   @Test
   void checkpointKeepsTheDestinationMemoryAndAudioSink() {
      text();
      for(int i = 0; i < 4; i++) vic.write(10 + i, 230 + i);
      vic.write(14, 15);
      tick(vic, 76 * 71 + 13);
      TestVicI other = new TestVicI();
      other.memory[8] = 0x40;
      var a = new ArrayList<Integer>();
      var b = new ArrayList<Integer>();
      vic.audio(a::add);
      other.vic.audio(b::add);
      other.vic.copyStateFrom(vic);
      tick(vic, 12000);
      tick(other.vic, 12000);
      assertEquals(0xffffff, pixel(vic.image(), 0, 0));
      assertEquals(0xffffff, pixel(other.vic.image(), 1, 0));
      assertEquals(0, pixel(other.vic.image(), 0, 0));
      assertEquals(a, b);
      assertTrue(a.stream().anyMatch(sample -> sample < 0));
      assertTrue(a.stream().anyMatch(sample -> sample > 0));
   }

   @Test
   void resamplingTracksBothClocksAndEachToneDivider() {
      for(VicI chip : new VicI[]{vic, create("mos6560")}) {
         for(int voice = 0; voice < 3; voice++) {
            chip.reset();
            chip.write(10 + voice, 235);
            chip.write(14, 15);
            int[] counts = new int[2];
            boolean[] high = {false};
            chip.audio(sample -> {
               counts[0]++;
               if(sample > 0 && !high[0]) counts[1]++;
               high[0] = sample > 0;
            });
            // Let the output filter settle before counting zero crossings.
            tick(chip, chip.standard().clockHz / 10);
            counts[0] = counts[1] = 0;
            tick(chip, chip.standard().clockHz);
            assertEquals(VicI.SAMPLE_RATE, counts[0]);
            assertEquals((double)chip.standard().clockHz / (256 >> voice) / 20, counts[1], 1.0);
         }
      }
   }

   @Test
   void noiseVoiceProducesAudioAndAdvancesWhenDetached() {
      vic.write(13, 253);
      vic.write(14, 15);
      tick(vic, 2000);
      var samples = new ArrayList<Integer>();
      vic.audio(samples::add);
      tick(vic, 15000);
      assertTrue(samples.stream().anyMatch(sample -> sample < 0));
      assertTrue(samples.stream().anyMatch(sample -> sample > 0));
   }
}
