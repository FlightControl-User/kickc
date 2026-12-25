package kickc.runtime.diskdrive.iec;

import kickc.runtime.diskdrive.c1541.C1541;
import org.junit.jupiter.api.Test;

import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class TestIecBus {
   @Test
   void addressStrapsAndAttentionAreIndependentForEachUnit() {
      byte[] rom = new byte[16384];
      assertThrows(IllegalArgumentException.class, () -> new C1541(rom, 7));
      assertThrows(IllegalArgumentException.class, () -> new C1541(rom, 12));
      var bus = new IecBus(new C1541(rom, 11));
      assertNull(bus.drive(8));
      for(int unit = 10; unit >= 8; unit--) bus.attach(new C1541(rom, unit));
      assertThrows(IllegalArgumentException.class, () -> bus.attach(new C1541(rom, 9)));
      for(int unit = 8; unit <= 11; unit++) {
         var drive = assertInstanceOf(C1541.class, bus.drive(unit));
         assertSame(drive, bus.drives().get(unit - 8));
         drive.serialVia().write(2, 0x1a);
         drive.serialVia().write(12, 1);
         assertEquals((unit - 8) << 5, drive.peek(0x1800));
      }
      bus.host(8);
      for(var drive : bus.drives()) {
         assertEquals(2, drive.peek(0x180d) & 2);
         assertEquals(0x7f, bus.inputs()); // any remaining ATN acknowledgement holds DATA
         assertInstanceOf(C1541.class, drive).serialVia().write(0, 0x10);
      }
      assertEquals(0xff, bus.inputs());
      var fork = bus.fork();
      assertInstanceOf(C1541.class, fork.drive(10)).serialVia().write(0, 0x18);
      assertEquals(0xbf, fork.inputs());
      assertEquals(0xff, bus.inputs());
      for(int unit = 8; unit <= 11; unit++) {
         assertNotSame(bus.drive(unit), fork.drive(unit));
         assertEquals(((unit - 8) << 5) | 0x84, fork.drive(unit).peek(0x1800) & 0xe5);
      }
   }

   private static C1541 unit(int number, String hex) {
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      byte[] code = HexFormat.of().parseHex(hex);
      System.arraycopy(code, 0, rom, 0, code.length);
      var drive = new C1541(rom, number);
      drive.serialVia().write(2, 0x1a);
      return drive;
   }

   @Test
   void simultaneousPortReadAndWriteUseTheSameEdgeRegardlessOfDeviceNumber() {
      for(int number : new int[]{8, 9}) {
         // LDA #2 / STA $1800 drives DATA at clock 6. NOP / LDA $1800
         // samples it on that same clock, then again seven clocks later.
         var bus = new IecBus(unit(number, "a9028d0018d0fe"));
         var listener = unit(17 - number, "eaad00188510ad00188511d0fe");
         bus.attach(listener);
         for(int i = 0; i < 16; i++) bus.tick();
         assertEquals(0, listener.peek(0x10) & 1);
         assertEquals(1, listener.peek(0x11) & 1);
         assertEquals(0x7f, bus.inputs());
      }
   }

   @Test
   void eitherEndpointCanHoldClockAndDataLow() {
      var bus = new IecBus(new C1541(new byte[16384]));
      var via = assertInstanceOf(C1541.class, bus.drive()).serialVia();
      assertEquals(0xff, bus.inputs());
      assertEquals(0, via.peek(0) & 0xe5);
      via.write(0, 0x0a); // CLK and DATA outputs still disabled
      assertEquals(0xff, bus.inputs());
      via.write(2, 0x1a);
      assertEquals(0x3f, bus.inputs());
      assertEquals(0x05, via.peek(0) & 0xe5);
      bus.host(0x20);
      via.write(0, 0x08); // drive CLK, host DATA
      assertEquals(0x3f, bus.inputs());
      via.write(0, 0);
      assertEquals(0x7f, bus.inputs());
      assertEquals(0x01, via.peek(0));
      bus.host(0x10);
      assertEquals(0xbf, bus.inputs());
      assertEquals(0x04, via.peek(0));
      bus.host(0);
      assertEquals(0xff, bus.inputs());
   }

   @Test
   void attentionTriggersCa1AndPullsDataLowUntilAcknowledged() {
      var bus = new IecBus(new C1541(new byte[16384]));
      var via = assertInstanceOf(C1541.class, bus.drive()).serialVia();
      via.write(2, 0x1a);
      via.write(12, 1); // positive CA1 edge on inverted ATN
      via.write(14, 0x82);
      assertFalse(via.irq());
      bus.host(8);
      assertTrue(via.irq());
      assertEquals(0x81, via.peek(0)); // ATN and DATA before any CPU ticks
      assertEquals(0x7f, bus.inputs());
      via.read(1); // acknowledge the interrupt
      via.write(0, 0x10); // ATNA now matches ATN
      assertEquals(0xff, bus.inputs());
      bus.host(8);
      assertFalse(via.irq());
      bus.host(0);
      assertFalse(via.irq());
      assertEquals(0x7f, bus.inputs()); // XOR still active until ATNA drops
      via.write(0, 0);
      assertEquals(0xff, bus.inputs());
      bus.host(8);
      assertTrue(via.irq());
   }

   @Test
   void forkDuringPortReadPreservesCpuPhaseAndIndependentLines() {
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      // Enable serial outputs, sample PB into RAM and acknowledge ATN.
      byte[] code = HexFormat.of().parseHex("a91a8d0218ad00188512a9108d0018");
      System.arraycopy(code, 0, rom, 0, code.length);
      var bus = new IecBus(new C1541(rom));
      bus.host(0x18);
      for(int i = 0; i < 9; i++) bus.drive().tick();
      var copy = bus.fork(); // LDA $1800 has one bus cycle left
      assertEquals(bus.drive().getCycles(), copy.drive().getCycles());
      assertEquals(0x3f, copy.inputs());
      for(int i = 0; i < 10; i++) assertEquals(bus.drive().tick(), copy.drive().tick());
      assertEquals(0x85, bus.drive().peek(0x12));
      assertEquals(0x85, copy.drive().peek(0x12));
      assertEquals(0xbf, copy.inputs());
      bus.host(0);
      assertEquals(0x7f, bus.inputs());
      assertEquals(0xbf, copy.inputs());
      assertInstanceOf(C1541.class, copy.drive()).serialVia().write(0, 0);
      assertEquals(0x3f, copy.inputs());
      assertEquals(0x7f, bus.inputs());
   }
}
