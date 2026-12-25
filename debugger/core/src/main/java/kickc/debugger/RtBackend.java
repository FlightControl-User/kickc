package kickc.debugger;

import kickc.runtime.RuntimeCpu;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.BitSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** In-process run control shared by the normal RT and machine-specific targets. */
public final class RtBackend implements DebugBackend {
   private static final long MAX_STARTUP_CYCLES = 1_000_000;
   private final LocalTarget target;
   private final DebugSession session;
   private final Variables variables;
   private final BitSet mainStatements;
   private BreakConditions active;
   private BreakConditions.Monitor monitor;

   public RtBackend(Path program, Integer entry, DebugMap map, Variables variables) throws IOException {
      this(program, entry, map, variables, RuntimeCpu.defaultCpu());
   }

   public RtBackend(Path program, Integer entry, DebugMap map, Variables variables, RuntimeCpu cpu) throws IOException {
      this(new Rt6502Target(program, entry, cpu), entry, map, variables);
   }

   public RtBackend(LocalTarget target, Integer entry, DebugMap map, Variables variables) {
      this.target = target;
      session = new DebugSession(target, map);
      this.variables = variables;
      mainStatements = entry == null ? map.mainStatements(variables.symbol("main")) : new BitSet();
      runStartup();
   }

   private void runStartup() {
      if(mainStatements.isEmpty()) return;
      // Execute the loader, initializers and prologue normally so the stack,
      // RAM and reverse history agree. A stale map or a loop must not block Open.
      long limit = target.cycles() + MAX_STARTUP_CYCLES;
      session.execute(DebugSession.Mode.CONTINUE, Set.of(),
            () -> mainStatements.get(target.pc()) || target.waitingForInput() || target.cycles() >= limit);
      if(session.halted() || !mainStatements.get(target.pc())) session.reset();
   }

   @Override public Stop initial() {
      return snapshot(mainStatements.get(target.pc()) ? "main() at $%04X".formatted(target.pc()) : target.entryDescription());
   }

   @Override public Stop restart() {
      session.reset();
      active = null;
      runStartup();
      return initial();
   }

   @Override public void enqueueKey(int petscii) {
      target.enqueueKey(petscii);
      session.inputChanged();
   }

   @Override public void setStopPressed(boolean pressed) {
      target.setStopPressed(pressed);
      session.inputChanged();
   }

   @Override public IntFunction<String> entryNames() { return target.entryNames(); }
   @Override public Devices devices() { return target.devices(); }
   @Override public Devices devices(BufferedImage display, boolean inspect) { return target.devices(display, inspect); }

   /** Apply machine-specific input and invalidate history that depended on the old input. */
   public void input(Consumer<LocalTarget> change) {
      change.accept(target);
      session.inputChanged();
   }

   @Override public Stop execute(DebugSession.Mode mode, Set<Integer> breakpoints, BreakConditions conditions, BooleanSupplier pause,
                                 Consumer<BufferedImage> frames) {
      if(!conditions.equals(active)) {
         monitor = conditions.expressions().isEmpty() ? null : conditions.monitor(variables);
         active = conditions;
      }
      boolean continuous = mode == DebugSession.Mode.CONTINUE;
      class Poll implements BooleanSupplier {
         private final LocalTarget.FrameClock clock = continuous ? target.frameClock() : null;
         private int count;
         private long lastFrame = System.nanoTime();
         private String match;

         @Override public boolean getAsBoolean() {
            try {
               if(clock != null) {
                  if(clock.nextFrame()) frames.accept(target.display());
               } else if((++count & 1023) == 0 && System.nanoTime() - lastFrame >= 40_000_000L) {
                  frames.accept(target.display());
                  lastFrame = System.nanoTime();
               }
            } catch(InterruptedException ex) {
               Thread.currentThread().interrupt();
               return true;
            }
            if(pause.getAsBoolean()) return true;
            if(monitor != null) match = monitor.check(target);
            // Wait outside instruction history. The worker keeps accepting input and F6.
            if(match == null && target.waitingForInput()) {
               frames.accept(target.display());
               while(target.waitingForInput()) {
                  if(pause.getAsBoolean() || Thread.currentThread().isInterrupted()) return true;
                  java.util.concurrent.locks.LockSupport.parkNanos(5_000_000L);
               }
            }
            return match != null;
         }
      }
      Poll poll;
      if(continuous) target.setRunning(true);
      String reason;
      try {
         poll = new Poll();
         reason = session.execute(mode, breakpoints, poll);
      } finally {
         if(continuous) target.setRunning(false);
      }
      return snapshot(poll.match != null ? poll.match : reason);
   }

   @Override public List<Trace> history() { return session.history(); }
   @Override public DebugState inspectHistory(long id) { return session.inspectHistory(id); }
   @Override public Stop rewind(long id) {
      active = null;
      return snapshot(session.rewind(id));
   }
   @Override public Stop back(boolean instruction) {
      active = null;
      return snapshot(session.back(instruction));
   }

   private Stop snapshot(String reason) {
      byte[] memory = target.memory().clone();
      return new Stop(reason, session.halted(), target.pc(), target.a(), target.x(), target.y(), target.sp(),
            target.flags(), target.cycles(), memory, session.callStack(), target.display(), target.cpu(), target.z(),
            target.processor());
   }

   @Override public void close() { }
}
