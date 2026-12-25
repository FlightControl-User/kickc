package kickc.runtime.pet;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Monochrome PET text display. Bit 7 in video RAM inverts the character generator output. */
public final class PetDisplay {
   private static final int ROWS = 25;

   private PetDisplay() {}

   private record Scan(int stride, int rows, boolean reversed, boolean alternate) {}

   private static Scan scan(InProcessPetRuntime machine) {
      var crtc = machine.crtc();
      var model = machine.model();
      if(crtc == null || crtc.clocksPerFrame() == 1) return new Scan(model.columns(), ROWS, false, false);
      // The 80-column video circuit shifts two bytes per CRTC character clock.
      // MA12 low inverts video except on the 8296. MA13 selects the SuperPET ASCII/APL ROM.
      int stride = crtc.displayedColumns() * (model.columns() / 40);
      boolean reversed = model != PetModel.PET8296 && (crtc.startAddress() & 0x1000) == 0;
      boolean alternate = model == PetModel.SUPERPET && (crtc.startAddress() & 0x2000) != 0;
      return new Scan(stride, Math.min(ROWS, crtc.displayedRows()), reversed, alternate);
   }

   /** A snapshot at native pixel resolution, before window scaling. */
   public static BufferedImage image(InProcessPetRuntime machine) {
      return render(machine, null);
   }

   /** Reuse the live window's image unless the CRTC has changed the cell height. */
   static BufferedImage render(InProcessPetRuntime machine, BufferedImage image) {
      int columns = machine.model().columns();
      int height = machine.rasterHeight();
      int width = columns * 8;
      if(image == null || image.getWidth() != width || image.getHeight() != ROWS * height)
         image = new BufferedImage(width, ROWS * height, BufferedImage.TYPE_INT_RGB);
      int[] pixels = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
      Arrays.fill(pixels, 0);
      if(!machine.displayEnabled()) return image;

      int ink = machine.model() == PetModel.PET2001 ? 0xf2f6ff : 0x65ff86;
      Scan scan = scan(machine);
      int bank = (scan.alternate ? 2048 : 0) + (machine.lowerCase() ? 1024 : 0);
      for(int row = 0; row < scan.rows; row++) {
         for(int col = 0; col < Math.min(columns, scan.stride); col++) {
            int code = machine.videoRead(row * scan.stride + col);
            int glyph = bank + (code & 127) * 8;
            int dest = row * width * height + col * 8;
            for(int y = 0; y < Math.min(height, 8); y++, dest += width) {
               int dots = machine.character(glyph + y);
               if(((code & 128) != 0) ^ scan.reversed) dots = ~dots;
               for(int x = 0; x < 8; x++)
                  if((dots & (128 >>> x)) != 0) pixels[dest + x] = ink;
            }
         }
      }
      return image;
   }

   /** Readable screen dump. Preserve the frame geometry and ignore reverse video. */
   public static List<String> rows(InProcessPetRuntime machine) {
      int columns = machine.model().columns();
      List<String> rows = new ArrayList<>(ROWS);
      boolean mixed = machine.lowerCase();
      boolean original = machine.model() == PetModel.PET2001;
      Scan scan = scan(machine);
      for(int row = 0; row < ROWS; row++) {
         StringBuilder line = new StringBuilder(columns);
         for(int col = 0; row < scan.rows && col < Math.min(columns, scan.stride); col++) {
            int code = machine.videoRead(row * scan.stride + col) & 127;
            if(scan.alternate) line.append(code >= 32 && code < 127 ? (char)code : '.');
            else line.append(decode(code, mixed, original));
         }
         while(line.length() < columns) line.append(' ');
         rows.add(line.toString());
      }
      return rows;
   }

   private static char decode(int code, boolean mixed, boolean original) {
      if(code >= 1 && code <= 26) return (char)((mixed && !original ? 'a' : 'A') + code - 1);
      if(mixed && code >= 65 && code <= 90) return (char)((original ? 'a' : 'A') + code - 65);
      if(code >= 32 && code <= 63) return (char)code;
      if(code <= 31) return (char)('@' + code);
      return code == 96 ? ' ' : '.';
   }
}
