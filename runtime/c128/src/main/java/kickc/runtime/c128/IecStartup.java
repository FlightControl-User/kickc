package kickc.runtime.c128;

import kickc.runtime.diskdrive.c1571.C1571;
import kickc.runtime.diskdrive.iec.IecBus;

import static kickc.runtime.diskdrive.iec.IecDrive.*;

/** Issue a DOS command before a native boot, with the drives powered first.
 * The host supplies only IEC pin transitions. The drive CPUs handle ATN,
 * device selection, byte acknowledgement and DOS command processing. */
final class IecStartup {
   private final IecBus bus;

   private IecStartup(IecBus bus) { this.bus = bus; }

   static void prepareCpm(IecBus bus, int resetPins) {
      var units = bus.drives().stream()
            .filter(unit -> unit instanceof C1571 drive && drive.needsMfmVerifyWorkaround()).toList();
      if(units.isEmpty()) return;
      var startup = new IecStartup(bus);
      try {
         // Every unit must acknowledge ATN. Allow the slowest board (1581)
         // to finish its power-on self-test and initial seek first.
         startup.hold(0, 3_500_000);
         for(var unit : units) startup.command(unit.deviceNumber(), "U0>V1");
      } finally {
         bus.fastHost(true, true);
         bus.host(resetPins);
      }
   }

   private void command(int device, String command) {
      hold(ATN | CLK, 10);
      // The C128 identifies itself with eight SRQ pulses during attention.
      for(int bit = 0; bit < 8; bit++) {
         bus.fastHost(true, false);
         hold(ATN | CLK, 3);
         bus.fastHost(true, true);
         hold(ATN | CLK, 3);
      }
      hold(ATN | CLK, 1000);
      send(ATN, 0x20 | device, false); // LISTEN
      send(ATN, 0x6f, false);          // secondary address 15
      hold(CLK, 100);
      for(int i = 0; i < command.length(); i++)
         send(0, command.charAt(i), i == command.length() - 1);
      hold(ATN | CLK, 1100);
      send(ATN, 0x3f, false);          // UNLISTEN
      hold(0, 100_000);
   }

   private void send(int attention, int value, boolean last) {
      hold(attention, 5);
      awaitData(false);
      if(last) { // Hold CLK high through the listener's EOI handshake.
         awaitData(true);
         awaitData(false);
      }
      hold(attention, 40);
      hold(attention | CLK, 40);
      for(int bit = 0; bit < 8; bit++) {
         int pins = attention | ((value & (1 << bit)) == 0 ? DATA : 0);
         hold(pins | CLK, 60);
         hold(pins, 60);
         hold(attention | CLK, 8);
      }
      awaitData(true);
      hold(attention | CLK, 80);
   }

   private void hold(int pins, int microseconds) {
      bus.host(pins);
      for(int i = 0; i < microseconds; i++) bus.tick();
   }

   private void awaitData(boolean asserted) {
      for(int i = 0; i < 10_000; i++) {
         bus.tick();
         if(((bus.asserted() & DATA) != 0) == asserted) return;
      }
      throw new IllegalStateException("IEC timeout setting up CP/M disk before boot");
   }
}
