package kickc.debugger.plus4;

import kickc.debugger.c64.PalMonitors;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.plus4.Plus4Model;

import java.util.StringJoiner;

/** TED display, interrupts, bank selection and sound. */
final class Plus4Monitors extends PalMonitors<Plus4Snapshot> {
   Plus4Monitors(C64Audio.Controls playback) {
      super("TED", playback);
   }

   @Override protected void hardware(Plus4Snapshot s) {
      hardware.row("7501", "IRQ / CPU mask", (s.irq() ? "Active" : "Idle") + (s.masked() ? " / Masked" : " / Enabled"));
      hardware.row("7501", "Vector / IRQ entries", word(s.irqVector()) + " / " + s.irqCount());
      hardware.row("7501", "$00 DDR / $01 port", pair(s.direction(), s.port()));
      hardware.row("TED", "Frame / raster / cycle", s.frames() + " / " + s.raster() + " / " + s.cycle());
      hardware.row("TED", "CPU bus", switch(s.cpuCycles()) {
         case 0 -> "Video DMA";
         case 1 -> "Single speed";
         default -> "Double speed";
      });
      hardware.row("IRQ", "$FF09 pending", sources(s.ted(9)));
      hardware.row("IRQ", "$FF0A enabled", sources(s.ted(10)));
      hardware.row("IRQ", "Raster compare", Integer.toString((s.ted(10) & 1) << 8 | s.ted(11)));
      for(int i = 0; i < 3; i++)
         hardware.row("Timer " + (i + 1), "$FF0" + (2 * i) + " counter", word(s.timer(i)));
      int vertical = s.ted(6), horizontal = s.ted(7);
      hardware.row("Video", "$FF06 / $FF07", pair(vertical, horizontal));
      hardware.row("Video", "Display", (horizontal & 32) != 0 ? "Stopped" : (vertical & 16) == 0 ? "Blanked"
            : ((horizontal & 8) == 0 ? "38" : "40") + " × " + ((vertical & 8) == 0 ? "24" : "25"));
      boolean bitmap = (vertical & 32) != 0, multi = (horizontal & 16) != 0;
      hardware.row("Video", "Mode", (vertical & 64) != 0 ? (bitmap || multi ? "Invalid" : "Extended color")
            : (multi ? "Multicolor " : "Standard ") + (bitmap ? "bitmap" : "text"));
      hardware.row("Video", "Scroll X / Y", (horizontal & 7) + " / " + (vertical & 7));
      int matrix = (s.ted(0x14) & 0xf8) << 8;
      hardware.row("Video", "Screen / attributes", word(matrix + 0x400) + " / " + word(matrix));
      int base = bitmap ? (s.ted(0x12) & 0x38) << 10 : (s.ted(0x13) & ((horizontal & 128) == 0 ? 0xfc : 0xf8)) << 8;
      boolean rom = base >= 0x8000 && (s.ted(0x12) & 4) != 0;
      hardware.row("Video", bitmap ? "Bitmap" : "Character set", word(base) + " " + (rom ? s.rom(base >= 0xc000) : "RAM"));
      hardware.row("Video", "Cursor cell", Integer.toString((s.ted(12) & 3) << 8 | s.ted(13)));
      hardware.row("Video", "Border / background", pair(s.ted(0x19) & 127, s.ted(0x15) & 127));
      hardware.row("Keyboard", "$FD30 / $FF08", pair(s.columns(), s.ted(8)));
      hardware.row("Keyboard", "Buffered keys", Integer.toString(s.queuedKeys()));
      if(s.model() == Plus4Model.PLUS4) hardware.row("User port", "$FD10", "$%02X".formatted(s.userPort()));
      hardware.row("ROM", "Selector / mapping", word(0xfdd0 + s.romBank()) + (s.romEnabled() ? " / ROM" : " / RAM"));
   }

   private static String sources(int value) {
      var names = new StringJoiner(" ").setEmptyValue("None");
      if((value & 2) != 0) names.add("Raster");
      if((value & 8) != 0) names.add("T1");
      if((value & 16) != 0) names.add("T2");
      if((value & 64) != 0) names.add("T3");
      return names.toString();
   }

   @Override protected void banks(Plus4Snapshot s) {
      boolean c16 = s.model() == Plus4Model.C16;
      banks.row("$0000–$0001", "7501 port", "7501 port");
      banks.row("$0002–$3FFF", "RAM", "RAM");
      memory(s, 0x4000, 0x7fff, null, null);
      memory(s, 0x8000, 0xbfff, s.rom(false), null);
      memory(s, 0xc000, 0xfbff, s.rom(true), null);
      memory(s, 0xfc00, 0xfcff, "KERNAL ROM", null);
      banks.row("$FD00–$FD0F", c16 ? "Unmapped" : "ACIA (idle)", "—");
      banks.row("$FD10–$FD1F", c16 ? "Unmapped" : "User port", c16 ? "—" : "User port");
      banks.row("$FD20–$FD2F", "Unmapped", "—");
      banks.row("$FD30–$FD3F", "Keyboard", "Keyboard");
      banks.row("$FD40–$FDCF", "Unmapped", "—");
      banks.row("$FDD0–$FDDF", "Unmapped", "ROM select");
      banks.row("$FDE0–$FEFF", "Unmapped", "—");
      banks.row("$FF00–$FF1F", "TED", "TED");
      memory(s, 0xff20, 0xff3d, s.rom(true), null);
      memory(s, 0xff3e, 0xff3f, s.rom(true), "ROM / RAM select");
      memory(s, 0xff40, 0xffff, s.rom(true), null);
   }

   private void memory(Plus4Snapshot s, int start, int end, String rom, String write) {
      String ram = s.model() == Plus4Model.C16 ? "RAM mirror " + word(start & 0x3fff) : "RAM";
      banks.row(word(start) + "–" + word(end), rom != null && s.romEnabled() ? rom : ram, write == null ? ram : write);
   }

   @Override protected void sound(Plus4Snapshot s) {
      int control = s.ted(0x11);
      mixer.row("Channel 1", "$FF0E / $FF12", "$%03X".formatted(s.frequency(0)) + ((control & 16) != 0 ? " Square" : " Off"));
      mixer.row("Channel 2", "$FF0F / $FF10", "$%03X".formatted(s.frequency(1)) +
            ((control & 32) != 0 ? " Square" : (control & 64) != 0 ? " Noise" : " Off"));
      mixer.row("Control", "$FF11", "$%02X".formatted(control) + ((control & 128) != 0 ? " Digital" : " Oscillator"));
      mixer.row("Volume", "$FF11 bits 0–3", Math.min(8, control & 15) + " / 8");
   }
}
