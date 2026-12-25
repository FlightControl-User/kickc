package kickc.ic.cia;

import kickc.ic.C64Cia;
import org.junit.jupiter.api.Test;

import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.*;

class TestC64Cia {
   private static final C64Cia.Module MODULE = ServiceLoader.load(C64Cia.Module.class).findFirst().orElseThrow();
   private final C64Cia cia = MODULE.create();

   private void tick(int cycles) {
      for(int i = 0; i < cycles; i++) cia.tick();
   }

   private void expectCounter(int register, int... values) {
      for(int cycle = 1; cycle <= values.length; cycle++) {
         cia.tick();
         int counter = cia.peek(register) | cia.peek(register + 1) << 8;
         assertEquals(values[cycle - 1], counter, "cycle " + cycle);
      }
   }

   /** CIA1TB123 and CIA2TB123 in Wolfgang Lorenz's CIA6526 test report. */
   @Test
   void firstFourClocksAfterControlWrite() {
      for(int timer : new int[]{4, 6}) {
         int control = timer == 4 ? 14 : 15;
         for(int[] row : new int[][]{
               // old CR, new CR, counter values at clocks +1 through +4
               {0, 0x01, 32, 32, 31, 30},
               {0, 0x10, 32, 14, 14, 14},
               {0, 0x11, 32, 14, 14, 13},
               {1, 0x11, 25, 14, 14, 13},
               {1, 0x10, 25, 14, 14, 14},
               {1, 0x00, 25, 24, 24, 24}}) {
            cia.reset();
            cia.write(timer, 32);
            cia.write(timer + 1, 0);
            cia.write(control, row[0]);
            tick(8);
            assertEquals(row[0] == 0 ? 32 : 26, cia.peek(timer));
            cia.write(timer, 14); // Change the latch without changing the counter.
            cia.write(control, row[1]);
            assertEquals(row[1] & ~0x10, cia.read(control));
            expectCounter(timer, row[2], row[3], row[4], row[5]);
         }
      }
   }

   @Test
   void changingClockSourcePreservesInFlightCounts() {
      cia.write(4, 10);
      cia.write(5, 0);
      cia.write(14, 1);
      expectCounter(4, 10, 10, 9);
      cia.write(14, 0x21);
      expectCounter(4, 8, 7, 7);
      cia.setCnt(false);
      cia.setCnt(true);
      expectCounter(4, 7, 7, 6, 6);
      cia.write(14, 1);
      expectCounter(4, 6, 6, 5);
   }

   @Test
   void latchWritesReachTheCounterOnlyOnReloadOrStoppedHighWrite() {
      cia.write(4, 2);
      assertEquals(0xff, cia.peek(4));
      cia.write(5, 0);
      cia.write(14, 1);
      expectCounter(4, 2, 2, 1, 2);
      // On the reload clock the latch still drives the counter.
      cia.write(4, 7);
      assertEquals(7, cia.peek(4));
      cia.tick();
      cia.write(5, 1);
      assertEquals(0, cia.peek(5));
      cia.write(14, 0x11);
      expectCounter(4, 6, 0x107, 0x107, 0x106);
   }

   @Test
   void oneShotIsSampledOnBothClocksPrecedingUnderflow() {
      for(int oldMode : new int[]{1, 9}) {
         for(int lead : new int[]{1, 2}) {
            cia.reset();
            cia.write(4, 3);
            cia.write(5, 0);
            cia.write(14, oldMode);
            tick(5 - lead);
            int newMode = oldMode ^ 8;
            cia.write(14, newMode);
            tick(lead);
            assertEquals(1, cia.peek(13));
            boolean stop = newMode == 9 || lead == 1;
            assertEquals(stop ? 0 : 1, cia.peek(14) & 1);
            tick(3);
            assertEquals(stop ? 3 : 1, cia.peek(4));
         }
      }
   }

   @Test
   void oneShotZeroLatchAndIcrAcknowledgementAroundUnderflow() {
      for(int readCycle : new int[]{1, 2, 3}) {
         cia.reset();
         cia.write(4, 0);
         cia.write(5, 0);
         cia.write(13, 0x81);
         cia.write(14, 0x19);
         tick(readCycle);
         assertEquals(readCycle == 1 ? 9 : 8, cia.peek(14));
         assertEquals(readCycle == 3, cia.irq());
         int expected = switch(readCycle) {
            case 1 -> 0;
            case 2 -> 1;
            default -> 0x81;
         };
         assertEquals(expected, cia.read(13));
         assertFalse(cia.irq());
         tick(5);
         assertEquals(readCycle == 1, cia.irq());
         assertEquals(readCycle == 1 ? 0x81 : 0, cia.peek(13));
      }
   }

   @Test
   void oldCiaLosesTimerBSourceWhenIcrIsReadOneCycleEarly() {
      cia.write(6, 2);
      cia.write(7, 0);
      cia.write(13, 0x82);
      cia.write(15, 9);
      tick(3);
      assertEquals(0, cia.read(13));
      cia.tick();
      assertFalse(cia.irq());
      cia.tick();
      assertTrue(cia.irq());
      assertEquals(0x80, cia.read(13));
   }

   @Test
   void checkpointRetainsPendingLoadCascadeAndInterrupt() {
      cia.write(4, 1);
      cia.write(5, 0);
      cia.write(6, 1);
      cia.write(7, 0);
      cia.write(13, 0x83);
      cia.write(14, 0x13);
      cia.write(15, 0x47);
      var copy = MODULE.create();
      for(int cycle = 1; cycle <= 12; cycle++) {
         copy.copyStateFrom(cia);
         cia.tick();
         copy.tick();
         for(int register : new int[]{1, 4, 6, 13, 14, 15})
            assertEquals(cia.peek(register), copy.peek(register), "cycle " + cycle + " register " + register);
         if(cycle == 6) cia.read(13);
      }
   }

   @Test
   void checkpointPreservesFractionalTodPhaseAndDestinationPortWiring() {
      assertEquals("mos6526", MODULE.id());
      C64Cia source = MODULE.create(1_022_727, 60);
      C64Cia copy = MODULE.create(1_022_727, 60);
      source.inputs(() -> 0x7f, () -> 0xff);
      copy.inputs(() -> 0xfe, () -> 0xff);
      source.write(8, 0); // Default CRA counts six mains pulses per tenth.
      for(int i = 0; i < 102_272; i++) source.tick();
      copy.copyStateFrom(source);
      assertEquals(0xfe, copy.peek(0));
      assertEquals(0, copy.peek(8));
      copy.tick();
      assertEquals(1, copy.peek(8));
      assertEquals(0, source.peek(8));
      source.tick();
      assertEquals(1, source.peek(8));
      assertThrows(IllegalArgumentException.class, () -> cia.copyStateFrom(source));
   }

   @Test
   void disconnectedTodInputLeavesTimersRunning() {
      C64Cia isolated = MODULE.create(100, 0);
      isolated.write(8, 4);
      isolated.write(4, 9);
      isolated.write(5, 0);
      isolated.write(14, 1);
      for(int i = 0; i < 100; i++) isolated.tick();
      assertEquals(4, isolated.peek(8));
      assertEquals(1, isolated.read(13));
      assertThrows(IllegalArgumentException.class, () -> MODULE.create(0, 0));
      assertThrows(IllegalArgumentException.class, () -> MODULE.create(50, 60));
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
      tick(3);
      cia.write(4, 0x34);
      cia.write(5, 0x12);
      assertEquals(1, cia.read(4));
      assertEquals(0, cia.peek(13));
      cia.tick();
      assertEquals(0x34, cia.read(4));
      assertEquals(0x12, cia.read(5));
      assertEquals(1, cia.peek(13));
      assertFalse(cia.irq());
      cia.write(13, 0x81);
      assertFalse(cia.irq());
      cia.tick();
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

   /** CIA1TAB. The high two port bits carry the two timer outputs. */
   @Test
   void chainedTimersOverridePortBDirection() {
      cia.write(4, 2);
      cia.write(5, 0);
      cia.write(6, 2);
      cia.write(7, 0);
      cia.write(13, 0x82);
      cia.write(14, 3);    // pulse PB6 every third clock
      cia.write(15, 0x47); // toggle PB7 every third pulse
      tick(2);
      int[] ta = {1, 2, 2, 1, 2, 2, 1, 2, 2, 1, 2, 2};
      int[] tb = {2, 2, 2, 1, 1, 1, 0, 0, 2, 2, 2, 2};
      int[] pb = {0x80, 0xc0, 0x80, 0x80, 0xc0, 0x80, 0x80, 0xc0, 0, 0, 0x40, 0};
      int[] icr = {0, 1, 1, 1, 1, 1, 1, 1, 3, 0x83, 0x83, 0x83};
      for(int i = 0; i < ta.length; i++) {
         cia.tick();
         assertEquals(ta[i], cia.peek(4), "TA " + i);
         assertEquals(tb[i], cia.peek(6), "TB " + i);
         assertEquals(pb[i] | 0x3f, cia.portB(), "PB " + i);
         assertEquals(icr[i], cia.peek(13), "ICR " + i);
         assertEquals(icr[i] >= 128, cia.irq(), "IRQ " + i);
      }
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
      tick(3);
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
      C64Cia receiver = MODULE.create();
      receiver.write(13, 0x88);
      cia.write(4, 1);
      cia.write(5, 0);
      cia.write(14, 0x41);
      cia.write(12, 0x8e);
      cia.tick(); // First underflow after START occurs on clock 3.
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
      assertEquals(4, cia.peek(13));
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
