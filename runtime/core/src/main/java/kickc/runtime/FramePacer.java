package kickc.runtime;

import java.util.concurrent.TimeUnit;

/** Pace a live display by elapsed machine clocks, including partial frames
 * and changes to a programmable video controller's frame duration. */
public final class FramePacer {
   private final int clockHz;
   private long previousClock;
   private long deadline;

   public FramePacer(int clockHz, long clock) {
      if(clockHz <= 0) throw new IllegalArgumentException("Expected a positive clock frequency");
      this.clockHz = clockHz;
      previousClock = clock;
      deadline = System.nanoTime();
   }

   /** One call at each completed frame boundary, from the emulation thread. */
   public void await(long clock) throws InterruptedException {
      long duration = (clock - previousClock) * 1_000_000_000L / clockHz;
      previousClock = clock;
      deadline += duration;
      TimeUnit.NANOSECONDS.sleep(deadline - System.nanoTime());
      deadline = afterFrame(deadline, System.nanoTime(), duration);
   }

   static long afterFrame(long due, long now, long duration) {
      // Preserve small scheduling errors. A long host stall should not cause
      // a burst of unpaced frames and overflow the audio queue.
      return now - due >= duration ? now : due;
   }
}
