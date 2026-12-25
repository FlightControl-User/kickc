package kickc.ic.pia;

import kickc.ic.Pia;
import org.junit.jupiter.api.Test;

import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.*;

class TestMos6520 {
   private static final Pia.Module MODULE = ServiceLoader.load(Pia.Module.class).findFirst().orElseThrow();
   private final Pia pia = MODULE.create();

   @Test
   void keyboardRowsAndColumnsUseDifferentDirections() {
      assertEquals("mos6520", MODULE.id());
      pia.inputs(() -> 0x7f, () -> (pia.portA() & 15) == 3 ? 0xfb : 0xff);
      pia.write(0xe810, 0x0f);
      pia.write(0xe811, 4);
      pia.write(0xe813, 4);
      assertEquals(0xff, pia.read(2));
      pia.write(0xe810, 3);
      assertEquals(0xf3, pia.portA());
      assertEquals(0x73, pia.read(0));
      assertEquals(0xfb, pia.read(2));
      pia.write(1, 0);
      assertEquals(15, pia.read(0));
      assertEquals(0xfb, pia.read(2));
   }

   @Test
   void verticalSyncFlagsSurvivePeeksAndMaskChanges() {
      pia.write(3, 0x36); // rising edge, IRQ disabled
      pia.setCB1(false);
      assertEquals(0x36, pia.read(3));
      pia.setCB1(true);
      assertEquals(0xb6, pia.read(3));
      assertFalse(pia.irq());
      pia.write(3, 0x37);
      pia.peek(2);
      pia.write(2, 0);
      assertTrue(pia.irq());
      pia.read(2);
      assertFalse(pia.irq());
      pia.setCB1(true);
      assertFalse(pia.irq());
   }

   @Test
   void flagsAreIndependentAndDirectionReadsDoNotAcknowledge() {
      pia.write(1, 9);
      pia.setCA1(false);
      pia.setCA2(false);
      pia.read(0); // DDRA
      assertEquals(0xc9, pia.peek(1));
      pia.write(3, 5);
      pia.setCB1(false);
      pia.write(1, 13);
      pia.read(0);
      assertEquals(13, pia.peek(1));
      assertTrue(pia.irq());
      pia.read(2);
      assertFalse(pia.irq());
   }

   @Test
   void handshakeOnReadAAndPulseOnWriteB() {
      pia.write(1, 0x24);
      pia.write(3, 0x2c);
      pia.write(0, 0);
      pia.read(2);
      assertTrue(pia.ca2());
      assertTrue(pia.cb2());
      pia.read(0);
      pia.write(2, 0);
      assertFalse(pia.ca2());
      assertFalse(pia.cb2());
      pia.tick();
      assertFalse(pia.ca2());
      assertTrue(pia.cb2());
      pia.setCA1(false);
      assertTrue(pia.ca2());
      pia.write(1, 0x34);
      assertFalse(pia.ca2());
      pia.write(1, 0x3c);
      assertTrue(pia.ca2());
   }

   @Test
   void checkpointPreservesWiringAndCopiesPinHistory() {
      Pia copy = MODULE.create();
      copy.inputs(() -> 42, () -> 0xff);
      pia.write(1, 5);
      pia.setCA1(false);
      copy.copyStateFrom(pia);
      assertTrue(copy.irq());
      assertEquals(42, copy.read(0));
      copy.setCA1(false);
      assertFalse(copy.irq());
      assertTrue(pia.irq());
      pia.reset();
      assertFalse(pia.irq());
      assertEquals(0, pia.read(1));
   }
}
