package kickc.debugger;

import kickc.runtime.RuntimeCpu;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * Session boundary for local or remote machines. All calls are serialized on a worker.
 * A remote adapter can install native breakpoints and continue until a monitor event.
 * It need not expose instruction stepping over a socket for every executed opcode.
 */
public interface DebugBackend extends AutoCloseable {
   /** State immediately before an instruction. IDs are local to the current history. */
   record Trace(long id, int pc, String changes) {}

   @FunctionalInterface
   interface Factory {
      DebugBackend open(Path program, Integer entry, DebugMap map, Variables variables) throws IOException;
   }

   /** Detached stop data. The producer must never mutate published memory or images. */
   record Stop(String reason, boolean halted, int pc, int a, int x, int y, int sp, int flags, long cycles,
               byte[] memory, List<Integer> callStack, BufferedImage display, RuntimeCpu cpu, int z,
               DebugProcessor processor) implements DebugState {
      public Stop(String reason, boolean halted, int pc, int a, int x, int y, int sp, int flags, long cycles,
                  byte[] memory, List<Integer> callStack, BufferedImage display, RuntimeCpu cpu, int z) {
         this(reason, halted, pc, a, x, y, sp, flags, cycles, memory, callStack, display, cpu, z, DebugProcessor.MOS);
      }

      public Stop(String reason, boolean halted, int pc, int a, int x, int y, int sp, int flags, long cycles,
                  byte[] memory, List<Integer> callStack, BufferedImage display) {
         this(reason, halted, pc, a, x, y, sp, flags, cycles, memory, callStack, display, RuntimeCpu.defaultCpu(), 0);
      }

      public Stop {
         if(memory.length != 65536) throw new IllegalArgumentException("Expected 64 KiB");
         callStack = List.copyOf(callStack);
      }
   }

   Stop initial() throws IOException;
   Stop restart() throws IOException;

   /** Detached, machine-specific inspection data supplied on stops and video frames. */
   interface Devices {}
   default Devices devices() { return null; }
   /** Reuse the detached main display. Between inspections publish only additional displays. */
   default Devices devices(BufferedImage display, boolean inspect) { return inspect ? devices() : null; }

   /** Optional keyboard input, delivered on the worker at instruction boundaries. */
   default void enqueueKey(int petscii) {}
   default void setStopPressed(boolean pressed) {}

   /** Detached mapping for addresses handled by the backend instead of RAM opcodes. */
   default IntFunction<String> entryNames() { return address -> null; }

   /** Poll pause while running. Frames may be dropped and are independent of stop notifications. */
   Stop execute(DebugSession.Mode mode, Set<Integer> breakpoints, BreakConditions conditions, BooleanSupplier pause,
                Consumer<BufferedImage> frames) throws IOException;

   /** Optional reverse execution. Backends without recording leave the history empty. */
   default List<Trace> history() { return List.of(); }
   default DebugState inspectHistory(long id) { return null; }
   default Stop rewind(long id) throws IOException { throw new UnsupportedOperationException(); }
   default Stop back(boolean instruction) throws IOException { throw new UnsupportedOperationException(); }

   @Override void close();
}
