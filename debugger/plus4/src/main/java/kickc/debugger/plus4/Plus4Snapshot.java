package kickc.debugger.plus4;

import kickc.debugger.c64.PalMonitors;
import kickc.runtime.plus4.InProcessPlus4Runtime;
import kickc.runtime.plus4.Plus4Model;

import java.util.stream.IntStream;

/** Detached CPU port, memory mapping and TED state for the Plus/4 and C16 inspectors. */
record Plus4Snapshot(Plus4Model model, int direction, int port, int userPort, int columns, int queuedKeys,
                     int romBank, boolean romEnabled, long frames, int raster, int cycle, int cpuCycles,
                     boolean irq, boolean masked, long irqCount, int irqVector, int[] ted, int[] samples)
      implements PalMonitors.Snapshot {

   static Plus4Snapshot capture(InProcessPlus4Runtime machine, int[] samples) {
      var ted = machine.ted();
      return new Plus4Snapshot(machine.model(), machine.peek(0), machine.peek(1), machine.peek(0xfd10),
            machine.peek(0xfd30), machine.peek(0xef), machine.romBank(), ted.romEnabled(), ted.frames(),
            ted.raster(), ted.cycle(), ted.cpuCycles(), machine.irq(), (machine.getStatus() & 4) != 0,
            machine.irqCount(), machine.peek(0xfffe) | machine.peek(0xffff) << 8,
            IntStream.range(0, 32).map(ted::peek).toArray(), samples.clone());
   }

   static Plus4Snapshot capture(InProcessPlus4Runtime machine) {
      return capture(machine, new int[0]);
   }

   int ted(int register) { return ted[register]; }

   int timer(int index) {
      return ted[2 * index] | ted[2 * index + 1] << 8;
   }

   int frequency(int channel) {
      // Channel 1 shares its high bits with bitmap control at $FF12.
      return ted[0x0e + channel] | (ted[channel == 0 ? 0x12 : 0x10] & 3) << 8;
   }

   String rom(boolean upper) {
      int socket = (upper ? romBank >> 2 : romBank) & 3;
      return switch(socket) {
         case 0 -> upper ? "KERNAL ROM" : "BASIC ROM";
         case 1 -> model == Plus4Model.C16 ? "Unmapped" : upper ? "Function high slot" : "Function low slot";
         default -> "Cartridge " + (socket - 1) + " (empty)";
      };
   }
}
