package kickc.debugger.c64;

import kickc.debugger.DebugTarget;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.c64.C64Roms;
import kickc.runtime.c64.InProcessC64Runtime;

import java.io.IOException;
import java.nio.file.Path;

final class C64Target extends PalTarget<InProcessC64Runtime> {
   C64Target(Path program, Integer entry, C64Roms roms, C64Audio.Controls playback) throws IOException {
      super(new InProcessC64Runtime(roms), InProcessC64Runtime::fork, program, entry, 0x0801, playback);
   }

   private C64Target(C64Target source) { super(source, source.cpu.fork()); }

   @Override public C64Target fork() { return new C64Target(this); }
   @Override protected void restoreBoard(InProcessC64Runtime saved) { cpu.restore(saved); }
   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof C64Target other)) throw new IllegalArgumentException("Expected a C64 checkpoint");
      restoreFrom(other);
   }

   @Override public String entryDescription() { return entryDescription("C64"); }

   @Override public byte[] memory() {
      if(visible == null) {
         visible = cpu.getMemory().clone();
         visible[0] = (byte)peek(0);
         visible[1] = (byte)peek(1);
         for(int i = 0xa000; i <= 0xffff; i++) visible[i] = (byte)peek(i);
      }
      return visible;
   }

   @Override public C64Snapshot devices() { return C64Snapshot.capture(cpu, orderedSamples()); }
}
