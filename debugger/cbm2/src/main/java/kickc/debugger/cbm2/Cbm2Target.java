package kickc.debugger.cbm2;

import kickc.debugger.DebugTarget;
import kickc.debugger.c64.PalTarget;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.cbm2.InProcessCbm2Runtime;

import java.io.IOException;
import java.nio.file.Path;

final class Cbm2Target extends PalTarget<InProcessCbm2Runtime> {
   Cbm2Target(Path program, Integer entry, InProcessCbm2Runtime board, C64Audio.Controls playback) throws IOException {
      super(board, InProcessCbm2Runtime::fork, program, entry, 3, playback);
   }

   private Cbm2Target(Cbm2Target source) { super(source, source.cpu.fork()); }

   @Override public String entryDescription() { return entryDescription(cpu.model().title()); }
   @Override public Cbm2Target fork() { return new Cbm2Target(this); }
   @Override protected void restoreBoard(InProcessCbm2Runtime saved) { cpu.restore(saved); }

   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof Cbm2Target other)) throw new IllegalArgumentException("Expected a CBM-II checkpoint");
      restoreFrom(other);
   }

   @Override public Cbm2Snapshot devices() { return Cbm2Snapshot.capture(cpu, orderedSamples()); }
}
