package kickc.runtime.diskdrive.c1581;

import kickc.runtime.diskdrive.iec.IecBus;
import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.D81Image;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC1581 {
   @Test
   void bootsDos10WithStockFirmware() throws IOException {
      var dir = C1581Roms.findDirectory();
      assumeTrue(dir != null, "Install the 1581 firmware");
      var drive = new C1581(C1581Roms.load(dir));
      drive.mount(D81Image.blank("TEST", "81"));
      for(int i = 0; i < 3_500_000; i++) drive.tick();
      String status = "73,COPYRIGHT CBM DOS V10 1581,00,00";
      byte[] message = new byte[status.length()];
      for(int i = 0; i < message.length; i++) message[i] = (byte)drive.peek(0x02d0 + i);
      assertEquals(status, new String(message, StandardCharsets.US_ASCII));
      assertEquals(40, drive.track());
      assertFalse(drive.isLedOn());
   }

   @Test
   void ciaReadsDeviceStrapsAndIecLinesWhileClockingTwicePerMicrosecond() {
      byte[] rom = new byte[32768];
      rom[0x7ffd] = (byte)0x80;
      // Enable PB4 ATN acknowledge, then loop.
      byte[] code = {(byte)0xa9, 0x10, (byte)0x8d, 1, 0x40, (byte)0x8d, 3, 0x40, 0x4c, 8, (byte)0x80};
      System.arraycopy(code, 0, rom, 0, code.length);
      var drive = new C1581(rom, 11);
      var bus = new IecBus(drive);
      long cycles = drive.getCycles();
      for(int i = 0; i < 32; i++) bus.tick();
      assertEquals(cycles + 64, drive.getCycles());
      assertEquals(0x18, drive.peek(0x4000) & 0x18);
      assertEquals(0, bus.asserted());
      bus.host(IecDrive.ATN | IecDrive.CLK);
      assertEquals(IecDrive.ATN | IecDrive.CLK | IecDrive.DATA, bus.asserted());
      assertEquals(0x85, drive.peek(0x4001) & 0x85);
      var copy = bus.fork();
      bus.host(0);
      assertEquals(0, bus.asserted());
      assertEquals(0x85, copy.drive(11).peek(0x4001) & 0x85);
   }
}
