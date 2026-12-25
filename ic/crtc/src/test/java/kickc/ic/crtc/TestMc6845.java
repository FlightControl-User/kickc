package kickc.ic.crtc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestMc6845 {
   @Test
   void characterTimingSyncAndWritableRegisters() {
      var crtc = new Mc6845();
      int[] timing = {63, 40, 50, 8, 30, 2, 25, 27, 0, 9};
      for(int i = 0; i < timing.length; i++) {
         crtc.write(0xe880, i);
         crtc.write(0xe881, timing[i]);
      }
      assertEquals(64 * 312, crtc.clocksPerFrame());
      assertEquals(10, crtc.rasterHeight());
      assertEquals(40, crtc.displayedColumns());
      for(int i = 0; i < crtc.clocksPerFrame(); i++) {
         assertEquals(i >= 270 * 64 && i < 286 * 64, crtc.vsync(i));
      }
      crtc.write(0, 12);
      crtc.write(1, 255);
      crtc.write(0, 13);
      crtc.write(1, 3);
      assertEquals(0x3f03, crtc.startAddress());
      assertEquals(0, crtc.read(1));
      crtc.write(0, 15);
      crtc.write(1, 79);
      assertEquals(79, crtc.read(1));
   }
}
