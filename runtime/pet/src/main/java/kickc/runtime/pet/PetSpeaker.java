package kickc.runtime.pet;

import kickc.runtime.PcmOutput;

import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** Integrate the PET's AC-coupled CB2 signal and send the resulting samples to RT-Core. */
public final class PetSpeaker implements AutoCloseable {
   private static final int CLOCK = 1_000_000;
   private final PcmOutput.Controls controls = new PcmOutput.Controls();
   private final PcmOutput output;
   private final double gain;
   private int phase, high;
   private double dc;
   private boolean started, closed;

   /** For live windows and the debugger, which already pace the board by video clocks. */
   public static PetSpeaker live(int volume) {
      return new PetSpeaker(volume);
   }

   private PetSpeaker(int volume) {
      gain = gain(volume);
      output = PcmOutput.live(controls);
   }

   /** Open the device now and pace standalone, headless runs by sample production. */
   public static PetSpeaker open(int volume) throws LineUnavailableException {
      return new PetSpeaker(null, volume);
   }

   PetSpeaker(SourceDataLine line, int volume) throws LineUnavailableException {
      gain = gain(volume);
      output = line == null ? PcmOutput.open(controls) : PcmOutput.open(controls, line);
   }

   private static double gain(int volume) {
      if(volume < 0 || volume > 100) throw new IllegalArgumentException("Volume must be 0 to 100");
      // Apply volume before rounding the integrated pin level to a signed sample.
      return 32767.0 * volume / (100.0 * CLOCK);
   }

   public void prepare() { output.prepare(); }
   public void awaitReady() throws InterruptedException { output.awaitReady(); }
   public String error() { return controls.error(); }
   public long droppedBlocks() { return controls.droppedBlocks(); }
   public long silenceBlocks() { return controls.silenceBlocks(); }

   /** Integrate the pin over each sample, splitting clocks that cross a sample boundary. */
   public void tick(boolean cb2) {
      if(closed) return;
      phase += PcmOutput.SAMPLE_RATE;
      if(cb2) high += PcmOutput.SAMPLE_RATE;
      if(phase < CLOCK) return;
      phase -= CLOCK;
      int carry = cb2 ? phase : 0;
      int level = high - carry;
      high = carry;
      if(!started) {
         dc = level;
         started = true;
      }
      // A simple high-pass response suppresses the idle pin level and low frequencies.
      dc += (level - dc) * 0.025;
      output.accept((int)Math.round((level - dc) * gain));
   }

   public void discard() {
      closed = true;
      output.discard();
   }

   @Override public void close() {
      closed = true;
      output.close();
   }
}
