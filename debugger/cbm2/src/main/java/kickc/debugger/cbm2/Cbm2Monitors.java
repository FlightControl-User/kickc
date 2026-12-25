package kickc.debugger.cbm2;

import kickc.debugger.c64.PalMonitors;
import kickc.runtime.c64.C64Audio;

final class Cbm2Monitors extends PalMonitors<Cbm2Snapshot> {
   Cbm2Monitors(C64Audio.Controls playback) { super("SID", playback); }

   @Override protected void hardware(Cbm2Snapshot s) {
      hardware.row("6509", "Execution / indirect", pair(s.execution(), s.indirect()));
      hardware.row("Memory", "Installed", s.model().ramKiB() + " KiB");
      if(s.model().vic()) {
         hardware.row("VIC-II", "Control 1 / 2", pair(s.video()[17], s.video()[22]));
         hardware.row("VIC-II", "Raster / IRQ", pair(s.video()[18], s.video()[25]));
         hardware.row("VIC-II", "Border / background", pair(s.video()[32], s.video()[33]));
      } else {
         hardware.row("CRTC", "Address / data", pair(s.video()[0], s.video()[1]));
      }
      hardware.row("CIA", "Ports A / B", pair(s.cia()[0], s.cia()[1]));
      hardware.row("CIA", "Timer A / B", pair(s.cia()[4], s.cia()[5]) + "  " + pair(s.cia()[6], s.cia()[7]));
      hardware.row("ACIA", "Status / command", pair(s.acia()[1], s.acia()[2]));
      tpi("TPI 1 · IEEE-488", s.tpi1());
      tpi("TPI 2 · keyboard", s.tpi2());
   }

   private void tpi(String name, int[] r) {
      hardware.row(name, "Ports A / B", pair(r[0], r[1]));
      hardware.row(name, "Port C / control", pair(r[2], r[6]));
      hardware.row(name, "Mask / active", pair(r[5], r[7]));
   }

   @Override protected void banks(Cbm2Snapshot s) {
      banks.row("$00 / $01", "Execution / indirect", pair(s.execution(), s.indirect()));
      for(int bank = 0; bank < 15; bank++)
         if(s.model().hasRam(bank)) banks.row("Bank " + bank, "RAM", bank == s.model().programBank() ? "BASIC / PRG" : "RAM");
      banks.row("F:$0002–07FF", "System RAM", "RAM");
      banks.row("F:$8000–BFFF", "BASIC", "ROM");
      banks.row("F:$D000–D7FF", "Screen", s.model().vic() ? "Screen / color" : "Screen");
      banks.row("F:$D800–DFFF", "Devices", "I/O");
      banks.row("F:$E000–FFFF", "KERNAL", "ROM");
   }

   @Override protected void sound(Cbm2Snapshot s) {
      for(int i = 0; i < 3; i++) {
         int r = 7 * i;
         mixer.row("Voice " + (i + 1), "Frequency", word(s.sid()[r] | s.sid()[r+1] << 8));
         mixer.row("Voice " + (i + 1), "AD / SR", pair(s.sid()[r+5], s.sid()[r+6]));
      }
      mixer.row("Filter", "Routing / volume", pair(s.sid()[23], s.sid()[24]));
   }
}
