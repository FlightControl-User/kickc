package kickc.debugger.plus4;

import kickc.debugger.DebugTarget;
import kickc.debugger.c64.PalTarget;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.plus4.InProcessPlus4Runtime;
import kickc.runtime.plus4.Plus4Model;
import kickc.runtime.plus4.Plus4Roms;

import java.io.IOException;
import java.nio.file.Path;

/** Both 264 models enter KickC programs through BASIC 3.5 at $1001. */
final class Plus4Target extends PalTarget<InProcessPlus4Runtime> {
   Plus4Target(Path program, Integer entry, Plus4Model model, Plus4Roms roms, C64Audio.Controls playback)
         throws IOException {
      this(program, entry, new InProcessPlus4Runtime(model, roms), playback);
   }

   Plus4Target(Path program, Integer entry, InProcessPlus4Runtime machine, C64Audio.Controls playback)
         throws IOException {
      super(machine, InProcessPlus4Runtime::fork, program, entry, 0x1001, playback);
   }

   private Plus4Target(Plus4Target source) { super(source, source.cpu.fork()); }

   @Override public String entryDescription() { return entryDescription(cpu.model().displayName()); }
   @Override public Plus4Target fork() { return new Plus4Target(this); }
   @Override protected void restoreBoard(InProcessPlus4Runtime saved) { cpu.restore(saved); }

   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof Plus4Target other)) throw new IllegalArgumentException("Expected a Plus/4 or C16 checkpoint");
      restoreFrom(other);
   }

   @Override public Plus4Snapshot devices() { return Plus4Snapshot.capture(cpu, orderedSamples()); }
}
