package kickc.runtime.diskdrive.c1541;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise the 1541 board through the CPU bus without a Commodore ROM. */
class TestC1541 {
   private static void place(byte[] rom, int address, String code) {
      byte[] bytes = HexFormat.of().parseHex(code.replace(" ", ""));
      System.arraycopy(bytes, 0, rom, address - 0xc000, bytes.length);
   }

   private static byte[] firmware(String code) {
      byte[] rom = new byte[16384];
      place(rom, 0xfffc, "23c1 00e0"); // RESET $c123, IRQ $e000
      place(rom, 0xc123, code);
      return rom;
   }

   private static void tick(C1541 drive, int clocks) {
      for(int i = 0; i < clocks; i++) drive.tick();
   }

   @Test
   void fastloaderTimingNopsConsumeTheirOperandsAndExactCycles() {
      // LDA #$53 / NOP / NOP #$00 / NOP $aa / STA $10
      var drive = new C1541(firmware("a953 7a 8000 04aa 8510"));
      tick(drive, 2 + 2 + 2 + 3 + 2);
      assertEquals(0, drive.peek(0x10));
      tick(drive, 1);
      assertEquals(0x53, drive.peek(0x10));
   }

   @Test
   void resetFetchesVectorAndFirmwareSeesRamAndReadOnlyRom() {
      var drive = new C1541(firmware(
            "a95a 8500 8d00c0 " + // write $5a to zero page and attempt to overwrite ROM
            "a9a5 8dff07"));      // write $a5 to last RAM byte
      assertEquals(7, drive.getCycles());
      assertEquals(0xc123, drive.getProgramCounter());
      tick(drive, 15);
      assertEquals(22, drive.getCycles());
      assertEquals(0x5a, drive.peek(0));
      assertEquals(0x5a, drive.peek(0x2000));
      assertEquals(0xa5, drive.peek(0x07ff));
      assertEquals(0xa5, drive.peek(0x67ff));
      assertEquals(0xff, drive.peek(0x0800));
      assertEquals(0, drive.peek(0xc000));
      assertEquals(0xa9, drive.peek(0xc123));
      assertEquals(0xa9, drive.peek(0x8123));
   }

   @Test
   void independentViaRegistersAndDiskOutputsResetWithoutErasingRam() {
      var drive = new C1541(firmware(
            "a91a 8d1218 " + // serial VIA DDRB through a register mirror
            "a90c 8df21f " + // enable both outputs through a second VIA mirror
            "a904 8d001c " + // motor on, LED off
            "a908 8d001c 8502")); // motor off, LED on, save value in RAM
      assertEquals(0, drive.peek(0x1800) & 0xe5); // device 8, idle serial lines
      assertEquals(0x80, drive.peek(0x1c00) & 0x80); // no disk sync
      assertTrue(drive.isMotorOn()); // pull-ups hold both pins high during reset
      assertTrue(drive.isLedOn());
      tick(drive, 12);
      assertFalse(drive.isMotorOn());
      assertFalse(drive.isLedOn());
      assertEquals(0x1a, drive.peek(0x1802));
      assertEquals(0x0c, drive.peek(0x1c02));
      tick(drive, 6);
      assertTrue(drive.isMotorOn());
      assertFalse(drive.isLedOn());
      tick(drive, 9);
      assertFalse(drive.isMotorOn());
      assertTrue(drive.isLedOn());

      drive.reset();
      assertEquals(7, drive.getCycles());
      assertEquals(0xc123, drive.getProgramCounter());
      assertEquals(8, drive.peek(2));
      assertEquals(0, drive.peek(0x1802));
      assertEquals(0, drive.peek(0x1c02));
      assertTrue(drive.isMotorOn());
      assertTrue(drive.isLedOn());
   }

   @ParameterizedTest
   @ValueSource(ints = {0x18, 0x1c})
   void eitherViaCanInterruptTheCpu(int page) {
      byte[] rom = firmware((
            "a9c0 8d0e%02x " + // enable timer 1 interrupt
            "a920 8d04%02x a900 8d05%02x " + // start one-shot timer at $0020
            "58 4c33c1").formatted(page, page, page)); // CLI, wait at $c133
      place(rom, 0xe000, "ad0d%02x 8522 ad04%02x e623 40".formatted(page, page));
      var drive = new C1541(rom);
      int timer = (page << 8) | 4;
      int flags = (page << 8) | 13;
      tick(drive, 20);
      int count = drive.peek(timer);
      tick(drive, 10);
      assertEquals(count - 10, drive.peek(timer));
      assertEquals(0, drive.peek(flags) & 0xc0);
      tick(drive, 23);
      drive.peek(timer); // observation must leave the pending interrupt intact
      assertEquals(0xc0, drive.peek(flags) & 0xc0);
      tick(drive, 100);
      assertEquals(0xc0, drive.peek(0x22) & 0xc0); // handler saw the timer interrupt
      assertEquals(1, drive.peek(0x23));
      assertEquals(0, drive.peek(flags) & 0xc0); // CPU read of the timer acknowledged it
   }
}
