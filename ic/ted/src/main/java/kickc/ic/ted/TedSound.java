package kickc.ic.ted;

import kickc.ic.Ted;

import java.util.function.IntConsumer;

/** Two ten-bit oscillators, with noise sharing the second oscillator's clock. */
final class TedSound {
   private int count1;
   private int count2;
   private boolean high1;
   private boolean high2;
   private int noise;
   private int phase;
   private int sum;
   private int clocks;

   void reset() {
      count1 = count2 = phase = sum = clocks = 0;
      high1 = high2 = false;
      noise = 0xff;
   }

   void copyStateFrom(TedSound source) {
      count1 = source.count1;
      count2 = source.count2;
      high1 = source.high1;
      high2 = source.high2;
      noise = source.noise;
      phase = source.phase;
      sum = source.sum;
      clocks = source.clocks;
   }

   void tick(int[] registers, IntConsumer audio) {
      int control = registers[0x11];
      if((control & 0x80) != 0) {
         // Digital output forces both oscillators high and restarts their counters.
         high1 = high2 = true;
         count1 = count2 = 0;
         noise = 0xff;
      } else {
         if(--count1 <= 0) {
            count1 = halfPeriod(registers[0x0e], registers[0x12]);
            if(count1 != 0) high1 = !high1;
         }
         if(--count2 <= 0) {
            count2 = halfPeriod(registers[0x0f], registers[0x10]);
            if(count2 != 0) {
               high2 = !high2;
               int feedback = (noise ^ (noise >> 2) ^ (noise >> 3) ^ (noise >> 4)) & 1;
               noise = (noise >> 1) | (feedback << 7);
            }
         }
      }

      int level = 0;
      if((control & 0x10) != 0) level += high1 ? 1 : -1;
      if((control & 0x20) != 0) level += high2 ? 1 : -1;
      else if((control & 0x40) != 0) level += (noise & 1) != 0 ? 1 : -1;
      sum += level * Math.min(control & 15, 8) * 2000;
      clocks++;
      phase += Ted.SAMPLE_RATE;
      if(phase >= Ted.CLOCK_HZ) {
         phase -= Ted.CLOCK_HZ;
         if(audio != null) audio.accept(sum / clocks);
         sum = clocks = 0;
      }
   }

   private static int halfPeriod(int low, int high) {
      int value = ((high & 3) << 8) | low;
      // The top two codes are special: $3fe locks, $3ff wraps to the longest period.
      if(value == 1022) return 0;
      return 4 * (value == 1023 ? 1024 : 1023 - value);
   }
}
