package dk.camelot64.kickciq;

import java.awt.image.BufferedImage;
import java.util.function.IntFunction;

/** Machine-specific parts of an in-process debugger, accessed on the worker. */
interface LocalTarget extends DebugTarget {
   String entryDescription();
   BufferedImage display();
   default DebugBackend.Devices devices() { return null; }
   default IntFunction<String> entryNames() { return address -> null; }
   default boolean waitingForInput() { return false; }
   /** Bracket continuous execution only. Startup, stepping and history replay stay silent. */
   default void setRunning(boolean running) {}
   default void enqueueKey(int petscii) {}
   default void setStopPressed(boolean pressed) {}
}
