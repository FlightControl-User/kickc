package kickc.debugger.cbm2;

import kickc.debugger.c64.PalMonitors;
import kickc.runtime.cbm2.Cbm2Model;
import kickc.runtime.cbm2.InProcessCbm2Runtime;

import java.util.stream.IntStream;

/** Inspect system I/O without switching either CPU bank or acknowledging interrupts. */
record Cbm2Snapshot(Cbm2Model model, int execution, int indirect, int[] video, int[] cia,
                    int[] acia, int[] tpi1, int[] tpi2, int[] sid, int[] samples) implements PalMonitors.Snapshot {
   static Cbm2Snapshot capture(InProcessCbm2Runtime board, int[] samples) {
      return new Cbm2Snapshot(board.model(), board.executionBank(), board.indirectBank(),
            registers(board, 0xd800, board.model().vic() ? 48 : 2), registers(board, 0xdc00, 16),
            registers(board, 0xdd00, 4), registers(board, 0xde00, 8), registers(board, 0xdf00, 8),
            IntStream.range(0, 25).map(board.sid()::register).toArray(), samples);
   }

   private static int[] registers(InProcessCbm2Runtime board, int base, int count) {
      return IntStream.range(0, count).map(i -> board.peekBank(15, base + i)).toArray();
   }
}
