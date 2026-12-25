package kickc.runtime.diskdrive.c1541;

import kickc.ic.ClockedCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC1541Boot {
   @Test
   void firmwareStuckInSelfTestTimesOut() {
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      rom[0] = 0x4c; // JMP $C000
      rom[2] = (byte)0xc0;
      var drive = new C1541(rom);
      var error = assertThrows(IllegalStateException.class, () -> C1541Runner.boot(drive));
      assertTrue(error.getMessage().contains("did not reach idle"));
   }

   @Test
   void stockDosBootsAndServicesTimerInterrupts() throws IOException {
      var directory = C1541Roms.findDirectory();
      assumeTrue(directory != null, "Install the 1541 DOS ROM to test stock firmware");
      var drive = new C1541(C1541Roms.load(directory));
      assertEquals(0xeaa0, drive.getProgramCounter());
      assertTrue(drive.isMotorOn());
      assertTrue(drive.isLedOn());
      assertEquals("73,CBM DOS V2.6 1541,00,00", C1541Runner.boot(drive));
      assertEquals(0x1a, drive.peek(0x1802));
      assertEquals(0x28, drive.peek(0x77)); // LISTEN, device 8
      assertEquals(0x48, drive.peek(0x78)); // TALK, device 8
      int interrupts = 0;
      for(int i = 0; i < 100_000; i++)
         if(drive.tick() == ClockedCpu.Event.IRQ) interrupts++;
      assertTrue(interrupts > 1, "Expected recurring disk controller interrupts");
      assertFalse(drive.isMotorOn());
      assertFalse(drive.isLedOn());
      drive.reset();
      assertEquals("73,CBM DOS V2.6 1541,00,00", C1541Runner.boot(drive));
   }
}
