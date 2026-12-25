package kickc.runtime;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;

/**
 * One producer and one Swing consumer. The front buffer stays with Swing until
 * the next swap. If painting falls behind, replace only the pending frame.
 */
public final class DisplayFrames {
   private BufferedImage front, back;
   private boolean pending;

   /** The video renderers supply whole, tightly packed 32-bit rasters. */
   private static int[] pixels(BufferedImage image) {
      if((image.getType() == BufferedImage.TYPE_INT_RGB || image.getType() == BufferedImage.TYPE_INT_ARGB)
            && image.getRaster().getParent() == null && image.getRaster().getDataBuffer() instanceof DataBufferInt data
            && data.getOffset() == 0 && data.getSize() == image.getWidth() * image.getHeight())
         return data.getData();
      return null;
   }

   private static boolean matches(BufferedImage image, BufferedImage source) {
      return image != null && image.getWidth() == source.getWidth() && image.getHeight() == source.getHeight()
            && image.getColorModel().equals(source.getColorModel());
   }

   /** Copy at an emulated frame boundary. Only the first pending frame needs an EDT event. */
   public synchronized boolean offer(BufferedImage source) {
      // Check the newest image, including a frame still waiting for the EDT.
      // Static screens and most cursor blinks need no scaling or Swing event.
      BufferedImage latest = pending ? back : front;
      int[] input = pixels(source);
      if(input != null && matches(latest, source) && Arrays.equals(input, pixels(latest))) return false;
      if(!matches(back, source)) {
         // copyData requires matching raster layouts (RGB on TED, ARGB on VIC and VDC).
         back = new BufferedImage(source.getColorModel(), source.getRaster().createCompatibleWritableRaster(),
               source.isAlphaPremultiplied(), null);
      }
      int[] output = pixels(back);
      if(input != null && output != null && input.length == output.length)
         System.arraycopy(input, 0, output, 0, input.length);
      else source.copyData(back.getRaster());
      boolean schedule = !pending;
      pending = true;
      return schedule;
   }

   /** Only the EDT swaps buffers. Neither thread holds the monitor while painting. */
   public synchronized BufferedImage take() {
      if(!pending) throw new IllegalStateException("No display frame pending");
      BufferedImage previous = front;
      front = back;
      back = previous;
      pending = false;
      return front;
   }
}
