package kickc.ic.acia;

import kickc.ic.Acia;
import kickc.ic.IcModules;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestMos6551 {
   private final Acia acia = IcModules.discover().require(Acia.Module.class, "mos6551").create();

   @Test void receiveInterruptErrorsAndProgramReset() {
      acia.reset();
      assertEquals(0x70, acia.read(1));
      acia.receive(1);
      assertEquals(0x70, acia.read(1));
      acia.write(3, 0x2e); // 7 bits, 9600 baud
      acia.write(2, 0x21); // DTR, parity, RX interrupt
      acia.receive(0xb7, true, true);
      assertEquals(0x37, acia.peek(0));
      assertEquals(0xfb, acia.peek(1));
      assertTrue(acia.irq());
      assertEquals(0xfb, acia.read(1));
      assertFalse(acia.irq());
      acia.receive(0x22);
      assertTrue((acia.peek(1) & 4) != 0);
      acia.write(1, 0);
      assertEquals(0, acia.peek(1) & 4);
      assertEquals(0x20, acia.read(2));
      assertEquals(0x2e, acia.read(3));
      acia.read(0);
      assertEquals(0x70, acia.peek(1));
   }

   @Test void transmitAndForkKeepIndependentSerialPeersAndFrameTiming() {
      var sent = new ArrayList<Integer>();
      acia.transmitter(sent::add);
      acia.clockHz(1_920_000);
      acia.write(3, 15); // 8N1, 19200 baud, 1000 board clocks per frame
      acia.write(2, 5);
      assertTrue(acia.irq());
      acia.read(1);
      acia.write(0, 0x41);
      assertEquals(0, acia.peek(1) & 16);
      acia.tick();
      assertTrue(acia.irq());
      assertEquals(16, acia.peek(1) & 16);
      acia.write(0, 0x42);
      for(int i = 0; i < 999; i++) acia.tick();
      assertTrue(sent.isEmpty());
      var fork = new Mos6551();
      var other = new ArrayList<Integer>();
      fork.transmitter(other::add);
      fork.copyStateFrom(acia);
      fork.tick();
      assertEquals(List.of(0x41), other);
      assertTrue(sent.isEmpty());
      for(int i = 0; i < 1001; i++) acia.tick();
      assertEquals(List.of(0x41, 0x42), sent);
   }

   @Test void modemInputsInterruptAndCtsGatesTransmission() {
      acia.write(2, 9);
      acia.modem(true, true, false);
      assertEquals(0x80, acia.read(1));
      acia.write(0, 17);
      acia.tick();
      acia.modem(true, true, true);
      assertEquals(0, acia.peek(1));
      acia.tick();
      assertEquals(16, acia.peek(1));
   }
}
