package kickc.runtime.diskdrive.gcr;

/**
 * GCR read clock recovery. The programmable divider runs from the 16 MHz
 * crystal. A flux reversal restarts it and clears the four-bit counter UF4.
 * The rising edge of UF4's second stage clocks the read shift register.
 * @see <a href="https://www.zimmers.net/anonftp/pub/cbm/schematics/drives/new/1541/service/Page_11.html">1541 read/write control logic</a>
 */
final class GcrDataSeparator {
   private int divider, counter = 4;
   private int samplePhase;

   void reset() {
      divider = 0;
      counter = 4;
   }

   void copyStateFrom(GcrDataSeparator source) {
      divider = source.divider;
      counter = source.counter;
      samplePhase = source.samplePhase;
   }

   /** One 1 MHz CPU cycle. The transition time is in crystal clocks 1..16,
    * or zero when no flux reversal passed the head. Return -1 between samples. */
   int tick(int zone, int transition) {
      int period = 16 - zone;
      if(divider == 0) divider = period;
      if(transition == 0) return advance(16, period);
      // The old clock can still sample a zero before a late reversal.
      int sample = advance(transition - 1, period);
      counter = 0;
      divider = period;
      advance(16 - transition, period); // at most one carry before the CPU clock ends
      return sample;
   }

   private int advance(int clocks, int period) {
      int sample = -1;
      int duration = clocks;
      while(divider <= clocks) {
         clocks -= divider;
         divider = period;
         counter = (counter + 1) & 15;
         if((counter & 3) == 2) {
            samplePhase = duration - clocks;
            sample = counter == 2 ? 1 : 0;
         }
      }
      divider -= clocks;
      return sample;
   }

   int samplePhase() { return samplePhase; }
}
