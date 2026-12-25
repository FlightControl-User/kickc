package kickc.runtime.cbm2;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 6545 text display with alternate character sets and reverse video. */
public final class Cbm2Display {
   private Cbm2Display() {}

   public static BufferedImage image(InProcessCbm2Runtime machine) {
      return machine.vic() != null ? machine.vic().snapshot() : render(machine, null);
   }

   static BufferedImage render(InProcessCbm2Runtime machine, BufferedImage image) {
      var crtc = machine.crtc();
      int height = crtc.clocksPerFrame() > 1 ? crtc.rasterHeight() : machine.model().highProfile() ? 14 : 10;
      int width = 80 * 8;
      if(image == null || image.getHeight() != 25 * height)
         image = new BufferedImage(width, 25 * height, BufferedImage.TYPE_INT_RGB);
      int[] pixels = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
      Arrays.fill(pixels, 0);
      int glyphBank = machine.tpi1().ca() ? 2048 : 0;
      for(int row = 0; row < Math.min(25, crtc.displayedRows()); row++) {
         for(int col = 0; col < Math.min(80, crtc.displayedColumns()); col++) {
            int code = machine.screenCode(row * crtc.displayedColumns() + col);
            int glyph = glyphBank + (code & 127) * 16;
            int dest = row * width * height + col * 8;
            for(int y = 0; y < Math.min(16, height); y++, dest += width) {
               int dots = machine.character(glyph + y);
               if((code & 128) != 0) dots = ~dots;
               for(int x = 0; x < 8; x++)
                  if((dots & (128 >>> x)) != 0) pixels[dest + x] = 0x65ff86;
            }
         }
      }
      return image;
   }

   public static List<String> rows(InProcessCbm2Runtime machine) {
      var lines = new ArrayList<String>(25);
      int width = machine.model().columns();
      int stride = machine.vic() != null || machine.crtc().displayedColumns() == 0 ? width : machine.crtc().displayedColumns();
      for(int row = 0; row < 25; row++) {
         var text = new StringBuilder(width);
         for(int col = 0; col < width; col++) {
            int code = machine.screenCode(row * stride + col) & 127;
            text.append((char)(code < 32 ? code + 64 : code < 96 ? code : code == 96 ? ' ' : '.'));
         }
         lines.add(text.toString());
      }
      return lines;
   }
}
