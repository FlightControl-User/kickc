package dk.camelot64.kickc.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestC64Cia {
   private final C64Cia cia = new C64Cia();

   private void tick(int cycles) {
      for(int i = 0; i < cycles; i++) cia.tick();
   }

   @Test
   void portMirrorsPullUpsAndHandshake() {
      cia.inputs(() -> 0x7d, () -> 0xfe);
      cia.write(0xdc00, 0x82);
      assertEquals(0xff, cia.portA());
      assertEquals(0x7d, cia.read(0xdcf0));
      cia.write(2, 0x0f);
      assertEquals(0xf2, cia.portA());
      assertEquals(0x70, cia.read(0));
      assertEquals(0xfe, cia.peek(1));
      assertTrue(cia.pc());
      cia.read(1);
      assertFalse(cia.pc());
      cia.tick();
      assertTrue(cia.pc());
      cia.write(1, 0x31);
      cia.write(3, 0xf0);
      assertFalse(cia.pc());
      assertEquals(0x3e, cia.read(1));
      cia.reset();
      assertEquals(0x7d, cia.read(0));
      assertEquals(0xfe, cia.read(1));
   }

   @Test
   void timerReloadUsesLatestLatchAndIcrReadAcknowledges() {
      cia.write(4, 2);
      cia.write(5, 0);
      cia.write(14, 1);
      cia.tick();
      cia.write(4, 0x34);
      cia.write(5, 0x12);
      assertEquals(1, cia.read(4));
      cia.tick();
      assertEquals(0, cia.peek(13));
      cia.tick();
      assertEquals(0x34, cia.read(4));
      assertEquals(0x12, cia.read(5));
      assertEquals(1, cia.peek(13));
      assertFalse(cia.irq());
      cia.write(13, 0x81);
      assertTrue(cia.irq());
      assertEquals(0x81, cia.peek(13));
      cia.write(13, 1);
      assertTrue(cia.irq());
      assertEquals(0x81, cia.read(13));
      assertFalse(cia.irq());
      assertEquals(0, cia.read(13));
      cia.write(4, 3);
      cia.write(5, 0);
      cia.write(14, 0x19);
      assertEquals(9, cia.read(14));
      tick(8);
      assertEquals(8, cia.read(14));
      assertEquals(3, cia.read(4));
      assertEquals(1, cia.read(13));
   }

   @Test
   void chainedTimersOverridePortBDirection() {
      cia.write(4, 1);
      cia.write(5, 0);
      cia.write(6, 1);
      cia.write(7, 0);
      cia.write(13, 0x82);
      cia.write(14, 3);    // pulse PB6 every two cycles
      cia.write(15, 0x47); // toggle PB7 every second pulse
      assertEquals(0xbf, cia.portB());
      tick(2);
      assertEquals(0xff, cia.portB());
      assertEquals(0, cia.read(6));
      assertFalse(cia.irq());
      cia.tick();
      assertEquals(0xbf, cia.portB());
      cia.tick();
      assertEquals(0x7f, cia.portB());
      assertTrue(cia.irq());
      assertEquals(0x83, cia.read(13));
      tick(4);
      assertEquals(0xff, cia.portB());
   }

   @Test
   void cntControlsCountingAndFlagOnlyFiresOnFallingEdge() {
      cia.write(4, 1);
      cia.write(5, 0);
      cia.write(6, 2);
      cia.write(7, 0);
      cia.write(14, 0x21);
      cia.write(15, 0x21);
      tick(5);
      assertEquals(1, cia.read(4));
      cia.setCnt(false);
      cia.setCnt(true);
      tick(5);
      assertEquals(0, cia.read(4));
      assertEquals(1, cia.read(6));
      cia.write(14, 1);
      cia.write(15, 0x61);
      cia.setCnt(false);
      tick(5);
      assertEquals(1, cia.read(6));
      cia.setCnt(true);
      tick(2);
      assertEquals(0, cia.read(6));
      cia.setFlag(false);
      assertEquals(0x11, cia.read(13));
      cia.setFlag(false);
      assertEquals(0, cia.read(13));
      cia.setFlag(true);
      cia.setFlag(false);
      assertEquals(0x10, cia.read(13));
   }

   @Test
   void bufferedSerialTransmissionBetweenTwoAdapters() {
      C64Cia receiver = new C64Cia();
      receiver.write(13, 0x88);
      cia.write(4, 1);
      cia.write(5, 0);
      cia.write(14, 0x41);
      cia.write(12, 0x8e);
      for(int expected : new int[]{0x8e, 0x25}) {
         for(int i = 0; i < 32; i++) {
            assertFalse(receiver.irq());
            cia.tick();
            if(i == 3) cia.write(12, 0x25);
            receiver.setSp(cia.sp());
            receiver.setCnt(cia.cnt());
            receiver.tick();
         }
         assertTrue(cia.cnt());
         assertEquals(9, cia.read(13));
         assertEquals(0x88, receiver.read(13));
         assertEquals(expected, receiver.read(12));
      }
   }

   @Test
   void timeOfDayLatchesAcrossNoonWhileAlarmSeesLiveTime() {
      cia.write(14, 0x80);
      cia.write(11, 0x11);
      cia.write(10, 0x59);
      cia.write(9, 0x59);
      tick(985_248);
      assertEquals(0, cia.peek(8));
      cia.write(8, 9);
      cia.write(15, 0x80);
      cia.write(11, 0x92);
      cia.write(13, 0x84);
      assertEquals(0x11, cia.read(11));
      tick(98_524);
      assertFalse(cia.irq());
      cia.tick();
      assertEquals(0x84, cia.read(13));
      assertEquals(9, cia.peek(8));
      assertEquals(0x59, cia.read(10));
      assertEquals(0x59, cia.read(9));
      assertEquals(9, cia.read(8));
      assertEquals(0x92, cia.peek(11));
      assertEquals(0, cia.read(10));
      assertEquals(0, cia.read(9));
      assertEquals(0, cia.read(8));
   }

   @Test
   void defaultSixtyHertzDividerTakesSixPalMainsPulses() {
      cia.write(8, 0);
      tick(98_525);
      assertEquals(0, cia.read(8));
      tick(19_705);
      assertEquals(1, cia.read(8));
   }
}
