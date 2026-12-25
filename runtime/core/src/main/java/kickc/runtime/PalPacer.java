package kickc.runtime;

/** Real-time pacing for live PAL displays and debugger runs. Uses video clocks
 * so a processor handoff or a change to FAST mode doesn't change the refresh rate. */
public final class PalPacer {
   private final PalMachine machine;
   private final FramePacer pacer;
   private long nextClock;

   public PalPacer(PalMachine machine) {
      this.machine = machine;
      long now = machine.palClocks();
      int period = machine.clocksPerFrame();
      long remaining = period - now % period;
      nextClock = now + remaining;
      pacer = new FramePacer(machine.clockHz(), now);
   }

   /** For callers driving the board one instruction at a time. */
   public boolean frameReady() {
      return machine.palClocks() >= nextClock;
   }

   /** Call once after each frame. No emulated cycles are skipped. */
   public void awaitDeadline() throws InterruptedException {
      pacer.await(nextClock);
      nextClock += machine.clocksPerFrame();
   }
}
