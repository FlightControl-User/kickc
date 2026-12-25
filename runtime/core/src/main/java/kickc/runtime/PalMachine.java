package kickc.runtime;

import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;

/** Raster boards with a variable number of CPU cycles per video clock. */
public abstract class PalMachine extends InProcess6502Runtime {
   protected PalMachine(RuntimeCpu cpu) {
      this(cpu, true);
   }

   /** Some boards, including the VIC-20, use a plain 6502 with RAM at $00 and $01. */
   protected PalMachine(RuntimeCpu cpu, boolean processorPort) {
      super(cpu, false);
      if(hasProcessorPort() != processorPort)
         throw new IllegalArgumentException("Expected a CPU " + (processorPort ? "with" : "without")
               + " a processor port at $00/$01, got " + cpu);
      enableCycleClock();
      setBreakStopsExecution(false);
   }

   public String videoStandard() { return "PAL"; }
   public abstract int clockHz();
   public abstract int clocksPerFrame();
   public abstract long palClocks();
   public abstract BufferedImage displayImage();
   public abstract void setKey(int column, int row, boolean pressed);
   public abstract void setJoystick(int port, int pressed);
   /** Signed 16-bit mono at 44100 Hz. Pass null to disconnect the host. */
   public abstract void audio(IntConsumer samples);
   public abstract PrgLoader.LoadedPrg autostart(byte[] prg, Integer entry);

   /** Finish the current frame, then run to the requested video clock boundary. */
   public ExecutionResult runFrames(int frames) {
      if(frames <= 0) throw new IllegalArgumentException("Expected a positive frame count");
      long target = (palClocks() / clocksPerFrame() + frames) * clocksPerFrame();
      int instructions = 0;
      ExecutionResult result;
      do {
         result = runUntilStopOrCycles(Integer.MAX_VALUE, getCycles() + target - palClocks());
         instructions = (int)Math.min(Integer.MAX_VALUE, (long)instructions + result.executedInstructions());
      } while(result.stopReason() == StopReason.CYCLE_BUDGET && palClocks() < target);
      return new ExecutionResult(result.stopReason(), instructions, result.programCounter(), result.stackPointer(),
            result.cycles(), result.detail(), result.returnedByRts());
   }
}
