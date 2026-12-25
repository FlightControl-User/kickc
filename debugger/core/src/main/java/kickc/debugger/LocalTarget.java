package kickc.debugger;

import java.awt.image.BufferedImage;
import java.util.function.IntFunction;

/** Machine-specific parts of an in-process debugger, accessed on the worker. */
public interface LocalTarget extends DebugTarget {
   String entryDescription();
   BufferedImage display();
   default DebugBackend.Devices devices() { return null; }
   default DebugBackend.Devices devices(BufferedImage display, boolean inspect) { return inspect ? devices() : null; }
   default IntFunction<String> entryNames() { return address -> null; }
   default boolean waitingForInput() { return false; }
   /** Optional clock for continuous runs. Poll at instruction boundaries, waiting only on frame transitions. */
   interface FrameClock {
      boolean nextFrame() throws InterruptedException;
   }
   default FrameClock frameClock() { return null; }
   /** Bracket continuous execution only. Startup, stepping and history replay stay silent. */
   default void setRunning(boolean running) {}
   default void enqueueKey(int petscii) {}
   default void setStopPressed(boolean pressed) {}
}
