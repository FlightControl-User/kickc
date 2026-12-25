package kickc.runtime.c64;

import kickc.runtime.InProcess6502Runtime.ExecutionResult;
import kickc.runtime.KeyboardLayout;
import kickc.runtime.PalWindow;

/** Standalone PAL C64 display. */
public final class C64Window {
   private C64Window() {}

   /** Display additional frames, or run until the user closes the window if frames is zero. */
   public static ExecutionResult run(InProcessC64Runtime machine, int scale, long frames) throws InterruptedException {
      return run(machine, scale, frames, KeyboardLayout.preferred());
   }

   public static ExecutionResult run(InProcessC64Runtime machine, int scale, long frames,
                                     KeyboardLayout layout) throws InterruptedException {
      return new PalWindow(machine, "C64", new C64Keyboard(machine)).run(scale, frames, layout);
   }
}
