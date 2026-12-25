package kickc.ic.vici;

import kickc.ic.VicI;

import java.util.Arrays;
import java.util.function.IntConsumer;

/**
 * Three variable-rate twisted ring counters and a fourth clocked by the noise
 * generator. See the <a href="https://sleepingelephant.com/ipw-web/bulletin/bb/viewtopic.php?t=8733&amp;start=270">6561 die analysis</a>.
 * The output filter and analog mixer are approximate.
 */
final class VicSound {
   private final int clockHz;
   private final int[] countdown = new int[4];
   private final int[] shift = new int[4];
   private int noise;
   private int phase;
   private int sum;
   private int clocks;
   private double dc;

   VicSound(int clockHz) {
      this.clockHz = clockHz;
   }

   void reset() {
      Arrays.fill(countdown, 0);
      Arrays.fill(shift, 0);
      noise = 0xffff;
      phase = sum = clocks = 0;
      dc = 0;
   }

   void copyStateFrom(VicSound saved) {
      System.arraycopy(saved.countdown, 0, countdown, 0, countdown.length);
      System.arraycopy(saved.shift, 0, shift, 0, shift.length);
      noise = saved.noise;
      phase = saved.phase;
      sum = saved.sum;
      clocks = saved.clocks;
      dc = saved.dc;
   }

   void tick(int[] reg, IntConsumer audio) {
      int level = 0;
      for(int voice = 0; voice < 4; voice++) {
         if(--countdown[voice] <= 0) {
            int control = reg[10 + voice];
            // Reload the seven-bit divider on expiry. $7f wraps to the longest period.
            int period = 127 - (control & 127);
            countdown[voice] = (period == 0 ? 128 : period) << (4 - voice);
            boolean enabled = (control & 128) != 0;
            if(voice != 3 || noiseEdge(enabled)) {
               int input = enabled && (shift[voice] & 128) == 0 ? 1 : 0;
               shift[voice] = ((shift[voice] << 1) | input) & 255;
            }
         }
         level += shift[voice] & 1;
      }
      // The volume DAC also moves the DC level, allowing digitized playback.
      sum += (level + 1) * (reg[14] & 15) * 420;
      clocks++;
      phase += VicI.SAMPLE_RATE;
      if(phase >= clockHz) {
         phase -= clockHz;
         int average = sum / clocks;
         dc += (average - dc) / 400;
         if(audio != null) audio.accept((int)(average - dc));
         sum = clocks = 0;
      }
   }

   private boolean noiseEdge(boolean enabled) {
      int feedback = enabled ? ((noise >> 3) ^ (noise >> 12) ^ (noise >> 14) ^ (noise >> 15)) & 1 : 1;
      boolean rising = (noise & 1) == 0 && feedback != 0;
      noise = ((noise << 1) | feedback) & 0xffff;
      return rising;
   }
}
