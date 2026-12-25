package kickc.debugger.vic20;

import kickc.debugger.c64.PalMonitors;
import kickc.runtime.vic20.InProcessVic20Runtime;
import kickc.runtime.vic20.Vic20Model;

import java.util.stream.IntStream;

/** Detached register images. Peeking a VIA preserves its interrupt and handshake state. */
record Vic20Snapshot(Vic20Model model, long frames, int raster, int cycle, int screen, int color, int charset,
                     boolean irq, boolean nmi, boolean masked, int irqVector, int nmiVector,
                     int[] vic, int[] via1, int[] via2, int[] samples) implements PalMonitors.Snapshot {
   static Vic20Snapshot capture(InProcessVic20Runtime board, int[] samples) {
      var vic = board.vic();
      return new Vic20Snapshot(board.model(), vic.frames(), vic.raster(), vic.cycle(),
            board.screenAddress(), board.colorAddress(), board.characterAddress(),
            board.irq(), board.nmi(), (board.getStatus() & 4) != 0,
            board.peek(0xfffe) | board.peek(0xffff) << 8, board.peek(0xfffa) | board.peek(0xfffb) << 8,
            IntStream.range(0, 16).map(vic::peek).toArray(),
            IntStream.range(0, 16).map(board.via1()::peek).toArray(),
            IntStream.range(0, 16).map(board.via2()::peek).toArray(), samples);
   }
}
