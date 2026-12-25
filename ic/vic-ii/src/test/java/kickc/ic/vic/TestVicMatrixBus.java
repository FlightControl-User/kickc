package kickc.ic.vic;

import kickc.ic.C64VicII;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestVicMatrixBus {
   @Test void p500MatrixAndGlyphReadsCanShareAnAddressWithoutSharingData() {
      var module = new Mos6569.Module();
      var vic = module.create(address -> address == 0 ? 0x80 : 0, address -> 1);
      vic.write(0x11, 0x1b);
      vic.write(0x16, 8);
      vic.write(0x18, 0); // Video matrix and character generator both start at $0000.
      vic.write(0x21, 0);
      vic.matrixRead(address -> 0);
      int x = C64VicII.BORDER_LEFT, y = C64VicII.BORDER_TOP;
      var preview = vic.snapshot();
      assertNotEquals(preview.getRGB(x, y), preview.getRGB(x + 1, y));
      assertEquals(0, vic.frames());

      var copy = module.create(address -> address == 0 ? 0x80 : 0, address -> 1);
      copy.matrixRead(address -> 1);
      copy.copyStateFrom(vic);
      for(int i = 0; i < C64VicII.CYCLES_PER_FRAME; i++) {
         vic.tick();
         copy.tick();
      }
      assertEquals(preview.getRGB(x, y), vic.image().getRGB(x, y));
      assertEquals(preview.getRGB(x + 1, y), copy.image().getRGB(x, y));
   }
}
