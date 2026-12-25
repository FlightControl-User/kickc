package kickc.runtime;

import kickc.ic.C64Sid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class TestIecDriveSound {
   private boolean motor;
   private int position = 36;
   private final IecDriveSound.Voice voice = new IecDriveSound.Voice(8, () -> motor, () -> position, true);

   private int peak(int samples) {
      int max = 0;
      for(int i = 0; i < samples; i++) max = Math.max(max, Math.abs(voice.sample()));
      return max;
   }

   @Test void motorRampsUpAndCoastsToSilence() {
      assertEquals(0, peak(256));
      motor = true;
      int initial = peak(256);
      assertTrue(peak(C64Sid.SAMPLE_RATE / 5) > initial);
      motor = false;
      assertTrue(peak(256) > 0);
      peak(C64Sid.SAMPLE_RATE / 4);
      assertEquals(0, peak(256));
   }

   @Test void eachHalfTrackCausesAShortClickAndMuteTracksTheCurrentHead() {
      position++;
      assertTrue(peak(128) > 1000);
      peak(2048);
      assertEquals(0, peak(128));
      position--;
      assertTrue(peak(128) > 1000);
      voice.setEnabled(false);
      position++;
      assertEquals(0, peak(2048));
      voice.setEnabled(true);
      assertEquals(0, peak(128));
   }

   @Test void mixedAudioClampsAtSignedPcmLimitsAndPreservesSidTimingWhenMuted() {
      var pcm = new ArrayList<Integer>();
      var other = new IecDriveSound.Voice(11, () -> false, () -> position, false);
      var mix = new IecDriveSound(pcm::add, voice, other);
      assertSame(other, mix.voice(11));
      voice.setEnabled(false);
      motor = true;
      for(int i = 0; i < 256; i++) mix.accept(i);
      for(int i = 0; i < 256; i++) assertEquals(i, pcm.get(i));
      mix.voice(11).setEnabled(true);
      position++;
      for(int i = 0; i < 256; i++) mix.accept(i % 2 == 0 ? Short.MAX_VALUE : Short.MIN_VALUE);
      assertEquals(512, pcm.size());
      assertTrue(pcm.contains((int)Short.MAX_VALUE));
      assertTrue(pcm.contains((int)Short.MIN_VALUE));
      assertTrue(pcm.stream().allMatch(v -> v >= Short.MIN_VALUE && v <= Short.MAX_VALUE));
      assertTrue(pcm.subList(256, 512).stream().anyMatch(v -> Math.abs(v) < 32000));
   }
}
