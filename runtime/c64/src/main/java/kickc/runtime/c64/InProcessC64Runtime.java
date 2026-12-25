package kickc.runtime.c64;

import java.io.IOException;
import java.util.Objects;

/** Standalone PAL C64 motherboard without a cartridge. */
public final class InProcessC64Runtime extends C64Board {
   private final C64Chips chips;

   public InProcessC64Runtime() throws IOException {
      this(C64Roms.discover());
   }

   public InProcessC64Runtime(C64Roms roms) {
      this(roms, C64Chips.pal());
   }

   public InProcessC64Runtime(C64Roms roms, C64Chips chips) {
      super(chips.cpu(), chips.vic(), chips.cia1(), chips.cia2(), chips.sid(), 1024, chips.pla());
      setC64Roms(Objects.requireNonNull(roms));
      this.chips = chips;
      resetFromVector();
   }

   /** Fork even between bus accesses of an instruction. Host callbacks stay on the original board. */
   public InProcessC64Runtime fork() {
      InProcessC64Runtime copy = new InProcessC64Runtime(c64Roms(), chips);
      copy.restore(this);
      return copy;
   }

   /**
    * Restore a paused machine in place. The debugger can reuse a checkpoint
    * without replacing any device, RAM, framebuffer or host callback.
    */
   public void restore(InProcessC64Runtime saved) {
      if(saved == this) return;
      restoreC64Board(saved);
   }

   /** Test fixture for a disconnected CPU. */
   void idle(int cycles) {
      for(int i = 0; i < cycles; i++) {
         tickDevices();
         advance(1);
      }
   }
}
