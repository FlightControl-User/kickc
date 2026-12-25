package kickc.runtime.diskdrive.gcr;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestGcrDataSeparator {
   @Test
   void fluxRestartsTheDividerAtAllSixteenCrystalPhases() {
      for(int zone = 0; zone < 4; zone++) {
         for(int phase = 1; phase <= 16; phase++) {
            var decoder = new GcrDataSeparator();
            int divider = 16 - zone;
            int samples = 0;
            for(int cycle = 0; cycle < 11; cycle++) {
               int bit = decoder.tick(zone, cycle == 0 ? phase : 0);
               if(bit < 0) continue;
               assertEquals(samples == 0 ? 1 : 0, bit);
               assertEquals(phase + (2 + 4 * samples) * divider, 16 * cycle + decoder.samplePhase());
               samples++;
            }
            assertEquals(3, samples);
         }
      }
   }

   @Test
   void sameRecordedPulsesYieldDifferentBitsWithDifferentDensitySelects() {
      // Reversals 12 us apart, spanning three cells in the slowest zone.
      assertEquals(List.of(1, 0, 0, 1, 0, 0), decode(0));
      assertEquals(List.of(1, 0, 0, 0, 1, 0, 0, 0), decode(3));
   }

   private static List<Integer> decode(int zone) {
      var decoder = new GcrDataSeparator();
      var bits = new ArrayList<Integer>();
      for(int cycle = 0; cycle < 24; cycle++) {
         int bit = decoder.tick(zone, cycle % 12 == 0 ? 1 : 0);
         if(bit >= 0) bits.add(bit);
      }
      return bits;
   }

   @Test
   void changingDensityAffectsTheNextDividerReloadAndSurvivesFork() {
      var decoder = new GcrDataSeparator();
      assertEquals(-1, decoder.tick(0, 1));
      var copy = new GcrDataSeparator();
      copy.copyStateFrom(decoder);
      // First carry at 17, second at 30 with the new divide-by-13 setting.
      assertEquals(1, copy.tick(3, 0));
      assertEquals(14, copy.samplePhase());
      assertEquals(-1, decoder.tick(0, 0));
      assertEquals(1, decoder.tick(0, 0));
      assertEquals(1, decoder.samplePhase());
   }
}
