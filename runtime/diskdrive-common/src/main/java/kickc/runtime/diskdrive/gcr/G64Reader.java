package kickc.runtime.diskdrive.gcr;

import kickc.runtime.diskdrive.image.G64Image;

/** Raw read head. The drive sees the recorded bits, including invalid GCR,
 * without looking for a sector header or aligning to a file byte boundary. */
final class G64Reader {
   private G64Image image;
   private G64Image.Track track;
   private static final int REVOLUTION = 200_000;
   private int revolution = REVOLUTION, recordedClocks;
   private int rotation, index, bit, transitionPhase;
   // Crystal clocks to the next recorded cell, multiplied by recordedClocks
   // to preserve the exact ratio between the recording and spindle speeds.
   private long nextCell;
   private double fractionalClock;
   private int sinceTransition, noise = 1541;

   G64Reader(G64Image image, int halfTrack) {
      this.image = image;
      seek(halfTrack);
   }

   G64Reader(G64Reader source) {
      image = source.image;
      track = source.track;
      revolution = source.revolution;
      recordedClocks = source.recordedClocks;
      rotation = source.rotation;
      fractionalClock = source.fractionalClock;
      index = source.index;
      bit = source.bit;
      nextCell = source.nextCell;
      transitionPhase = source.transitionPhase;
      sinceTransition = source.sinceTransition;
      noise = source.noise;
   }

   /** Keep the angular position across seeks, including unrecorded half-tracks. */
   void seek(int halfTrack) {
      track = image.track(halfTrack);
      int period = REVOLUTION;
      if(track != null) {
         recordedClocks = 0;
         for(int i = 0; i < track.length(); i++) recordedClocks += clocks(i);
         // For a full track the spindle sets the period. Speed entries
         // describe relative spacing. Keep nominal timing for short loops
         // and streams outside the 4 us to 2.5 us cell range.
         if(track.length() < REVOLUTION / 32 || track.length() > REVOLUTION / 20)
            period = recordedClocks;
      }
      // Carry the sub-clock phase across changes in recording density. Rounding
      // each step independently would shift aligned tracks on repeated seeks.
      double position = (rotation + fractionalClock) * period / revolution;
      int nearest = (int)Math.round(position);
      fractionalClock = position - nearest;
      rotation = Math.floorMod(nearest, period);
      revolution = period;
      index = bit = 0;
      if(track != null) {
         nextCell = -16L * rotation * recordedClocks;
         // Skip cells whose leading edges passed before this CPU cycle.
         while(nextCell <= -16L * recordedClocks) {
            long byteLength = 16L * clocks(index) * revolution;
            if(nextCell + byteLength <= -16L * recordedClocks) {
               nextCell += byteLength;
               index++;
            } else {
               advanceCell();
            }
         }
      } else {
         sinceTransition = 0;
      }
   }

   boolean hasTrack() { return track != null; }

   /** The next recorded cell under the head, before advancing the spindle.
    * An unrecorded slot has only an angular position until the first write. */
   int nextBit(int length) {
      if(track != null) return index * 8 + bit;
      // tick() consumes edges up to and including the previous CPU clock.
      // The next cell may have a fractional time within the upcoming clock.
      if(rotation == 0) return 0;
      return (int)(8L * length * (rotation - 1) / revolution + 1) % (8 * length);
   }

   /** Same-length edits retain the exact clock phase and speed map. */
   void replaceImage(G64Image updated, int halfTrack) {
      image = updated;
      if(track == null) seek(halfTrack);
      else track = updated.track(halfTrack);
   }

   private int clocks(int i) {
      return 32 - 2 * track.speedZone(i);
   }

   private void advanceCell() {
      nextCell += 2L * clocks(index) * revolution;
      if(++bit == 8) {
         bit = 0;
         if(++index == track.length()) index = 0;
      }
   }

   /** Time within the current CPU cycle in 16 MHz clocks (1..16). */
   int transitionPhase() { return transitionPhase; }

   /** One 1 MHz clock. Return a bit only as it passes under the head. */
   int tick() {
      if(++rotation == revolution) rotation = 0;
      if(track == null) return -1;
      sinceTransition++;
      if(nextCell > 0) {
         nextCell -= 16L * recordedClocks;
         return -1;
      }
      transitionPhase = 16 + (int)(nextCell / recordedClocks);
      int sample = (track.byteAt(index) >>> (7 - bit)) & 1;
      advanceCell();
      nextCell -= 16L * recordedClocks;
      // Approximate read amplifier noise after a long absence of flux
      // transitions. Keep the sequence repeatable across checkpoints.
      if(sample == 0 && sinceTransition >= 18) {
         noise ^= noise << 13;
         noise ^= noise >>> 17;
         noise ^= noise << 5;
         sample = noise & 1;
      }
      if(sample != 0) sinceTransition = 0;
      return sample;
   }
}
