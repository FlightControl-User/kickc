package kickc.runtime;

import kickc.ic.C64Sid;
import kickc.runtime.diskdrive.iec.IecDrive;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Mechanical noise mixed at the SID output rate, before the host's volume and mute controls. */
final class IecDriveSound implements IntConsumer {
   private final IntConsumer output;
   private final Voice[] voices;

   IecDriveSound(IntConsumer output, List<IecDrive> drives, boolean enabled) {
      this(output, drives.stream().map(d -> new Voice(d.deviceNumber(), d::isMotorOn, d::halfTrack, enabled))
            .toArray(Voice[]::new));
   }

   IecDriveSound(IntConsumer output, Voice... voices) {
      this.output = output;
      this.voices = voices;
   }

   Voice voice(int unit) {
      for(var voice : voices) if(voice.unit == unit) return voice;
      throw new IllegalArgumentException("No sound source for drive " + unit);
   }

   @Override public void accept(int sid) {
      int mixed = sid;
      for(var voice : voices) mixed += voice.sample();
      output.accept(Math.clamp(mixed, Short.MIN_VALUE, Short.MAX_VALUE));
   }

   /** Sample the physical state on the emulation thread. No UI or mixer callbacks touch drive registers. */
   static final class Voice {
      private static final double RADIANS = 2 * Math.PI / C64Sid.SAMPLE_RATE;
      private final int unit;
      private final BooleanSupplier motor;
      private final IntSupplier position;
      private int lastTrack, random;
      private double speed, phase, rumble, click, clickPhase;
      private volatile boolean enabled;

      Voice(int unit, BooleanSupplier motor, IntSupplier position, boolean enabled) {
         this.unit = unit;
         this.motor = motor;
         this.position = position;
         this.enabled = enabled;
         lastTrack = position.getAsInt();
         random = unit * 1541;
      }

      boolean enabled() { return enabled; }
      void setEnabled(boolean enabled) { this.enabled = enabled; }

      int sample() {
         int track = position.getAsInt();
         if(track != lastTrack) {
            lastTrack = track;
            click = 1;
            clickPhase = 0;
         }
         // Short spin-up and a longer coast-down, including the rotor's change in pitch.
         if(motor.getAsBoolean()) speed = Math.min(1, speed + 1 / (0.13 * C64Sid.SAMPLE_RATE));
         else speed = Math.max(0, speed - 1 / (0.24 * C64Sid.SAMPLE_RATE));
         if(speed == 0 && click < 0.0001) return 0;
         random ^= random << 13;
         random ^= random >>> 17;
         random ^= random << 5;
         double noise = random * 0x1.0p-31;
         rumble += (noise - rumble) * 0.075;
         phase += RADIANS * (89 + unit + 4 * rumble) * speed;
         if(phase >= 2 * Math.PI) phase -= 2 * Math.PI;
         double sample = speed * (225 * Math.sin(phase) + 115 * Math.sin(phase * 2) + 1000 * rumble);
         if(click >= 0.0001) {
            // A step excites a short, noisy mechanical resonance.
            clickPhase += RADIANS * 620;
            sample += click * (2100 * Math.sin(clickPhase) + 1350 * Math.sin(clickPhase * 2.8) + 2800 * noise);
            click *= 0.994;
         }
         return enabled ? (int)sample : 0;
      }
   }
}
