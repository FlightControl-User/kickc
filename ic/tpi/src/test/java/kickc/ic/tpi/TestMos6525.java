package kickc.ic.tpi;

import kickc.ic.IcModules;
import kickc.ic.Tpi;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestMos6525 {
   private final Tpi tpi = IcModules.discover().require(Tpi.Module.class, "mos6525").create();

   @Test void directionSelectsDrivenPinsAndResetReleasesThem() {
      for(int port = 0; port < 3; port++) {
         tpi.inputs(port, 0xf3);
         tpi.write(port, 0x5c);
         assertEquals(0xff, tpi.output(port));
         assertEquals(0xf3, tpi.read(port));
         tpi.write(port + 3, 0xf0);
         assertEquals(0x5f, tpi.output(port));
         assertEquals(0x53, tpi.read(port + 8));
      }
      tpi.reset();
      assertEquals(0xff, tpi.output(0));
      assertEquals(0, tpi.read(3));
   }

   @Test void maskedRequestsAreLatchedAndNonpriorityAirIsFrozenUntilRead() {
      tpi.write(6, 1);
      tpi.interrupt(1, true);
      assertFalse(tpi.irq());
      assertEquals(2, tpi.read(2) & 31);
      tpi.write(5, 31);
      assertTrue(tpi.irq());
      tpi.interrupt(0, true);
      tpi.interrupt(2, true);
      assertEquals(2, tpi.peek(7));
      assertEquals(2, tpi.read(7));
      assertTrue(tpi.irq());
      assertEquals(5, tpi.read(7));
      assertFalse(tpi.irq());
      tpi.interrupt(1, true);
      assertFalse(tpi.irq(), "No new edge");
      tpi.interrupt(1, false);
      tpi.interrupt(1, true);
      assertTrue(tpi.irq());
      tpi.write(2, 0);
      assertFalse(tpi.irq());
   }

   @Test void priorityStackSurvivesCheckpointAndDelaysLowerLevels() {
      tpi.write(6, 3);
      tpi.write(5, 31);
      tpi.interrupt(1, true);
      assertEquals(2, tpi.read(7));
      tpi.interrupt(0, true);
      assertFalse(tpi.irq());
      tpi.interrupt(4, true);
      assertEquals(16, tpi.read(7));
      var copy = new Mos6525();
      copy.copyStateFrom(tpi);
      copy.interrupt(3, true);
      assertFalse(copy.irq());
      copy.write(7, 0);
      assertEquals(8, copy.read(7));
      copy.write(7, 0);
      assertFalse(copy.irq());
      copy.write(7, 0);
      assertEquals(1, copy.read(7));
      assertFalse(tpi.irq());
   }

   @Test void handshakeAndPulseModesOnAReadsAndBWrites() {
      tpi.write(6, 13); // mode 1, rising edges for I3 and I4
      tpi.read(0);
      tpi.write(1, 0);
      tpi.interrupt(3, true);
      tpi.interrupt(4, true);
      assertFalse(tpi.ca());
      assertFalse(tpi.cb());
      tpi.interrupt(3, false);
      tpi.interrupt(4, false);
      assertTrue(tpi.ca());
      assertTrue(tpi.cb());
      assertEquals(24, tpi.peek(2) & 31);
      tpi.write(6, 0x51);
      tpi.peek(0);
      assertTrue(tpi.ca());
      tpi.read(0);
      tpi.write(1, 42);
      assertFalse(tpi.ca());
      assertFalse(tpi.cb());
      tpi.tick();
      assertTrue(tpi.ca());
      assertTrue(tpi.cb());
      tpi.write(6, 0xb1);
      assertTrue(tpi.ca());
      assertFalse(tpi.cb());
   }
}
