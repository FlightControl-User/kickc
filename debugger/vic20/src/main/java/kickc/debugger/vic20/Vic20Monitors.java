package kickc.debugger.vic20;

import kickc.debugger.c64.PalMonitors;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.vic20.Vic20Memory;

import java.util.StringJoiner;

/** Board-specific rows for the shared device, memory and sound inspectors. */
final class Vic20Monitors extends PalMonitors<Vic20Snapshot> {
   private static final String[] SOURCES = {"CA2", "CA1", "SR", "CB2", "CB1", "T2", "T1"};
   private static final String[] VOICES = {"Low", "Mid", "High", "Noise"};

   Vic20Monitors(C64Audio.Controls playback) {
      super("VIC-I", playback);
   }

   @Override protected void hardware(Vic20Snapshot s) {
      int[] vic = s.vic();
      var model = s.model();
      hardware.row("6502", "Standard / clock", model.standard() + " / " + model.standard().clockHz + " Hz");
      hardware.row("6502", "IRQ / mask / vector", (s.irq() ? "Active" : "Idle") +
            (s.masked() ? " / Masked / " : " / Enabled / ") + word(s.irqVector()));
      hardware.row("6502", "NMI / vector", (s.nmi() ? "Active / " : "Idle / ") + word(s.nmiVector()));
      hardware.row("Memory", "Total RAM / BASIC", model.memory().ramSize() / 1024 + " KiB / " + word(model.basicStart()));
      hardware.row("VIC-I", "Frame / raster / cycle", s.frames() + " / " + s.raster() + " / " + s.cycle());
      hardware.row("VIC-I", "Columns × rows", (vic[2] & 127) + " × " + (vic[3] >> 1 & 63));
      hardware.row("VIC-I", "Character / mode", ((vic[3] & 1) == 0 ? "8 × 8" : "8 × 16") +
            ((vic[15] & 8) == 0 ? " / Inverted" : " / Normal"));
      hardware.row("VIC-I", "Origin X / Y", pair(vic[0] & 127, vic[1]));
      hardware.row("VIC-I", "Screen / color RAM", word(s.screen()) + " / " + word(s.color()));
      hardware.row("VIC-I", "Character set", word(s.charset()));
      hardware.row("VIC-I", "Border / background", pair(vic[15] & 7, vic[15] >> 4));
      hardware.row("VIC-I", "Auxiliary color", Integer.toString(vic[14] >> 4));
      hardware.row("VIC-I", "Light pen X / Y", pair(vic[6], vic[7]));
      hardware.row("VIC-I", "Paddles X / Y", pair(vic[8], vic[9]));
      via("VIA 1 · NMI", s.via1());
      via("VIA 2 · IRQ", s.via2());
   }

   private void via(String chip, int[] r) {
      hardware.row(chip, "Port A / B", pair(r[1], r[0]));
      hardware.row(chip, "DDR A / B", pair(r[3], r[2]));
      hardware.row(chip, "T1 / T2", word(r[4] | r[5] << 8) + " / " + word(r[8] | r[9] << 8));
      hardware.row(chip, "ACR / PCR", pair(r[11], r[12]));
      hardware.row(chip, "Pending", sources(r[13]));
      hardware.row(chip, "Enabled", sources(r[14]));
   }

   private static String sources(int value) {
      var result = new StringJoiner(" ").setEmptyValue("None");
      for(int i = 0; i < SOURCES.length; i++) if((value & (1 << i)) != 0) result.add(SOURCES[i]);
      return result.toString();
   }

   @Override protected void banks(Vic20Snapshot s) {
      var ram = s.model().memory();
      banks.row("$0000–$03FF", "Internal RAM", "Internal RAM");
      block(ram, 0, "$0400–$0FFF");
      banks.row("$1000–$1FFF", "Internal RAM", "Internal RAM");
      block(ram, 1, "$2000–$3FFF");
      block(ram, 2, "$4000–$5FFF");
      block(ram, 3, "$6000–$7FFF");
      banks.row("$8000–$8FFF", "Character ROM", "—");
      banks.row("$9000–$900F", "VIC-I", "VIC-I");
      banks.row("$9010–$910F", "I/O mirrors", "I/O mirrors");
      banks.row("$9110–$911F", "VIA 1", "VIA 1");
      banks.row("$9120–$912F", "VIA 2", "VIA 2");
      banks.row("$9130–$93FF", "I/O mirrors", "I/O mirrors");
      banks.row("$9400–$97FF", "Color RAM", "Low nibble");
      banks.row("$9800–$9FFF", "I/O 2 / 3 (empty)", "—");
      block(ram, 5, "$A000–$BFFF");
      banks.row("$C000–$DFFF", "BASIC ROM", "—");
      banks.row("$E000–$FFFF", "KERNAL ROM", "—");
   }

   private void block(Vic20Memory ram, int number, String range) {
      String name = number == 0 ? "RAM +3 KiB" : "RAM BLK" + number;
      if(ram.hasBlock(number)) banks.row(range, name, name);
      else banks.row(range, "Open bus", "—");
   }

   @Override protected void sound(Vic20Snapshot s) {
      for(int i = 0; i < VOICES.length; i++) {
         int value = s.vic()[10 + i];
         mixer.row(VOICES[i], word(0x900a + i), "$%02X ".formatted(value) + ((value & 128) != 0 ? "On" : "Off"));
      }
      mixer.row("Volume", "$900E bits 0–3", (s.vic()[14] & 15) + " / 15");
   }
}
