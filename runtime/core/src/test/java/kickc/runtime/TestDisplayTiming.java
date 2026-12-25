package kickc.runtime;

import java.awt.AlphaComposite;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestDisplayTiming {
   @Test void aSlowPainterKeepsItsFrameAndReceivesOnlyTheLatestPendingFrame() {
      var frames = new DisplayFrames();
      var source = new BufferedImage(640, 200, BufferedImage.TYPE_INT_ARGB);
      source.setRGB(1, 0, 0xff228844);
      assertTrue(frames.offer(source));
      var first = frames.take();
      assertFalse(frames.offer(source));
      source.setRGB(1, 0, 0xff110033);
      assertTrue(frames.offer(source));
      source.setRGB(1, 0, 0xff113344);
      assertFalse(frames.offer(source));
      assertEquals(0xff228844, first.getRGB(1, 0));
      assertEquals(0xff113344, frames.take().getRGB(1, 0));
      assertFalse(frames.offer(source));
      source.setRGB(1, 0, 0xff55eeee);
      assertTrue(frames.offer(source));
      assertSame(first, frames.take());
      source.setRGB(1, 0, 0xff668877);
      assertTrue(frames.offer(source));
      var smaller = new BufferedImage(384, 270, BufferedImage.TYPE_INT_RGB);
      assertFalse(frames.offer(smaller));
      assertEquals(384, frames.take().getWidth());
   }

   @Test void opaqueScreensScaleWithoutChangingTheCallersGraphics() {
      for(int type : new int[]{BufferedImage.TYPE_INT_ARGB, BufferedImage.TYPE_INT_RGB}) {
         BufferedImage screen = new BufferedImage(2, 2, type);
         screen.setRGB(0, 0, 0xffabcdef);
         screen.setRGB(1, 0, 0xff123456);
         screen.setRGB(0, 1, 0xff543210);
         screen.setRGB(1, 1, 0xff111111);
         BufferedImage destination = new BufferedImage(6, 10, BufferedImage.TYPE_INT_ARGB);
         var g = destination.createGraphics();
         try {
            g.setComposite(AlphaComposite.DstOver);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            RuntimeWindow.paintDisplay(g, screen, 1, 1, 4, 8);
            assertEquals(AlphaComposite.DstOver, g.getComposite());
            assertEquals(RenderingHints.VALUE_INTERPOLATION_BILINEAR, g.getRenderingHint(RenderingHints.KEY_INTERPOLATION));
         } finally {
            g.dispose();
         }
         for(int y = 0; y < 10; y++)
            for(int x = 0; x < 6; x++) {
               boolean margin = x == 0 || y == 0 || x == 5 || y == 9;
               assertEquals(margin ? 0 : screen.getRGB((x - 1) / 2, (y - 1) / 4), destination.getRGB(x, y));
            }
      }
   }

   @Test void smallDelaysDoNotDriftAndLongStallsDoNotAccumulate() {
      assertEquals(100, FramePacer.afterFrame(100, 103, 20));
      assertEquals(120, FramePacer.afterFrame(120, 120, 20));
      assertEquals(500, FramePacer.afterFrame(140, 500, 20));
      assertEquals(520, FramePacer.afterFrame(520, 521, 20));
   }
}
