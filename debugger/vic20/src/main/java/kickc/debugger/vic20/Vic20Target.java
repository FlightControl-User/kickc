package kickc.debugger.vic20;

import kickc.debugger.DebugTarget;
import kickc.debugger.c64.PalTarget;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.vic20.InProcessVic20Runtime;

import java.io.IOException;
import java.nio.file.Path;

/** Firmware and BASIC SYS sessions use the same machine and checkpoint as RT-VIC20. */
final class Vic20Target extends PalTarget<InProcessVic20Runtime> {
   Vic20Target(Path program, Integer entry, InProcessVic20Runtime board, C64Audio.Controls playback) throws IOException {
      super(board, InProcessVic20Runtime::fork, program, entry, board.model().basicStart(), playback);
   }

   private Vic20Target(Vic20Target source) { super(source, source.cpu.fork()); }

   @Override public String entryDescription() { return entryDescription(cpu.model().title()); }
   @Override public Vic20Target fork() { return new Vic20Target(this); }
   @Override protected void restoreBoard(InProcessVic20Runtime saved) { cpu.restore(saved); }

   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof Vic20Target other)) throw new IllegalArgumentException("Expected a VIC-20 checkpoint");
      restoreFrom(other);
   }

   @Override public void restoreKey(boolean pressed) {
      cpu.setRestore(pressed);
      visible = null;
   }

   @Override public Vic20Snapshot devices() { return Vic20Snapshot.capture(cpu, orderedSamples()); }
}
