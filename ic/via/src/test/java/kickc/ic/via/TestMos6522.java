package kickc.ic.via;

import kickc.ic.Via;
import org.junit.jupiter.api.Test;

import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.*;

class TestMos6522 {
   private static final Via.Module MODULE = ServiceLoader.load(Via.Module.class).findFirst().orElseThrow();
   private final Via via = MODULE.create();

   private void tick(int count) {
      for(int i = 0; i < count; i++) via.tick();
   }

   @Test
   void manualCharacterSetAndParallelPorts() {
      assertEquals("mos6522", MODULE.id());
      via.write(0xe84c, 0x0c);
      assertFalse(via.ca2());
      via.write(0xe84c, 0x0e);
      assertTrue(via.ca2());
      via.inputs(() -> 0xbf, () -> 0x42);
      via.write(3, 0x0f);
      via.write(15, 5);
      assertEquals(0xf5, via.portA());
      assertEquals(0xb5, via.read(1));
      via.write(2, 0xe0);
      via.write(0, 0x80);
      assertEquals(0x82, via.read(0));
   }

   @Test
   void independentInterruptInputAndLatchedPort() {
      via.write(11, 1);
      via.write(12, 2);
      via.inputs(() -> 0x42, () -> 0xff);
      via.setCA1(false);
      via.setCA2(false);
      via.inputs(() -> 0x43, () -> 0xff);
      assertEquals(3, via.peek(13));
      assertFalse(via.irq());
      via.write(14, 0x83);
      assertEquals(0x83, via.read(14));
      assertEquals(0x42, via.read(15));
      assertEquals(0x83, via.read(13));
      assertEquals(0x42, via.read(1));
      assertEquals(0x81, via.read(13));
      via.write(14, 1);
      assertFalse(via.irq());
      assertEquals(1, via.read(13));
      via.write(13, 1);
      assertEquals(0, via.read(13));
   }

   @Test
   void pulseAAndHandshakeB() {
      via.write(12, 0x8a);
      via.peek(1);
      via.read(0);
      assertTrue(via.ca2());
      assertTrue(via.cb2());
      via.read(1);
      via.write(0, 0);
      assertFalse(via.ca2());
      assertFalse(via.cb2());
      via.tick();
      assertTrue(via.ca2());
      assertFalse(via.cb2());
      via.setCB1(false);
      assertTrue(via.cb2());
   }

   @Test
   void timerOneFreeRunsWithUpdatedLatchAndTogglesPb7() {
      via.write(14, 0xc0);
      via.write(11, 0xc0);
      via.write(4, 2);
      via.write(5, 0);
      assertEquals(0, via.portB() & 0x80);
      tick(3);
      assertFalse(via.irq());
      via.write(6, 1);
      via.tick();
      assertEquals(0x80, via.portB() & 0x80);
      assertEquals(1, via.read(6));
      assertEquals(0xff, via.peek(4));
      assertTrue(via.irq());
      via.read(4);
      assertFalse(via.irq());
      tick(3);
      assertEquals(0, via.portB() & 0x80);
      assertTrue(via.irq());
      via.write(7, 0);
      assertFalse(via.irq());
   }

   @Test
   void oneShotsNeedExplicitReloadToFireAgain() {
      via.write(14, 0xe0);
      for(int low : new int[]{4, 8}) {
         via.write(low, 0);
         via.write(low + 1, 0);
         via.tick();
         assertFalse(via.irq());
         via.tick();
         assertTrue(via.irq());
         via.read(low);
         tick(65536);
         assertFalse(via.irq());
      }
   }

   @Test
   void timerTwoCountsOnlyPb6FallingEdges() {
      int[] pins = {0xff};
      via.inputs(() -> 0xff, () -> pins[0]);
      via.write(11, 0x20);
      via.write(8, 1);
      via.write(9, 0);
      pins[0] = 0;
      tick(10);
      assertEquals(0, via.peek(8));
      assertEquals(0, via.peek(13));
      pins[0] = 0xff;
      via.tick();
      pins[0] = 0;
      via.tick();
      assertEquals(0x20, via.peek(13));
      via.read(8);
      assertEquals(0, via.peek(13));
   }

   @Test
   void continuousSpeakerPatternRotatesAtTimerTwoRate() {
      via.write(11, 0x10);
      via.write(8, 3);
      via.write(10, 0x80);
      for(int i = 0; i < 17; i++) {
         tick(5);
         assertFalse(via.cb1());
         assertEquals(i % 8 == 0, via.cb2());
         tick(5);
         assertTrue(via.cb1());
         assertEquals(0, via.peek(13));
      }
   }

   @Test
   void externallyClockedInputAndCheckpoint() {
      via.write(11, 0x0c);
      via.write(10, 0);
      for(int i = 7; i >= 0; i--) {
         via.setCB1(false);
         via.setCB2((0xa3 & (1 << i)) != 0);
         via.setCB1(true);
      }
      assertEquals(4, via.peek(13));
      Via copy = MODULE.create();
      copy.inputs(() -> 3, () -> 4);
      copy.copyStateFrom(via);
      assertEquals(0xa3, copy.read(10));
      assertEquals(0, copy.read(13));
      assertEquals(4, via.read(13));
      assertEquals(3, copy.read(1));
      assertEquals(4, copy.read(0));
   }
}
