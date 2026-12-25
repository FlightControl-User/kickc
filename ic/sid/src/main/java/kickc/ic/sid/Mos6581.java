package kickc.ic.sid;

import kickc.ic.C64Sid;

import java.util.Arrays;
import java.util.function.IntConsumer;

/**
 * MOS 6581 sound interface device, clocked once per PAL phi2 cycle.
 * The analog filter, combined waveforms, bus decay and DAC bias are approximations.
 */
final class Mos6581 implements C64Sid {
   private final Voice[] voices = new Voice[3];
   private final byte[] registers = new byte[32];
   private int bus, busCycles;
   private int paddleX = 255, paddleY = 255, potX, potY, potCycles;
   private int cutoff, routing, mode, external;
   private double coefficient, damping, low, band, bias;
   private IntConsumer audio;
   private int samplePhase;
   private double sampleSum;

   Mos6581() {
      reset();
   }

   @Override public void reset() {
      Arrays.fill(registers, (byte)0);
      for(int i = 0; i < voices.length; i++)
         voices[i] = new Voice();
      bus = busCycles = potCycles = cutoff = routing = mode = 0;
      potX = potY = 255;
      samplePhase = 0;
      sampleSum = low = band = bias = 0;
      updateFilter();
   }

   @Override public void copyStateFrom(C64Sid saved) {
      if(!(saved instanceof Mos6581 source))
         throw new IllegalArgumentException("Expected MOS 6581 SID state");
      System.arraycopy(source.registers, 0, registers, 0, registers.length);
      for(int i = 0; i < voices.length; i++) voices[i].copyStateFrom(source.voices[i]);
      bus = source.bus;
      busCycles = source.busCycles;
      paddleX = source.paddleX;
      paddleY = source.paddleY;
      potX = source.potX;
      potY = source.potY;
      potCycles = source.potCycles;
      cutoff = source.cutoff;
      routing = source.routing;
      mode = source.mode;
      external = source.external;
      coefficient = source.coefficient;
      damping = source.damping;
      low = source.low;
      band = source.band;
      bias = source.bias;
      samplePhase = source.samplePhase;
      sampleSum = source.sampleSum;
   }

   @Override public int register(int register) {
      return registers[register & 31] & 255;
   }

   @Override public int envelope(int voice) {
      return voices[voice].envelope;
   }

   @Override public int oscillator(int voice) {
      return voices[voice].waveform(voices[(voice + 2) % 3]);
   }

   @Override public void audio(IntConsumer sample) {
      audio = sample;
   }

   @Override public void paddles(int x, int y) {
      paddleX = x & 255;
      paddleY = y & 255;
   }

   @Override public void externalInput(int sample) {
      external = (short) sample;
   }

   @Override public int peek(int register) {
      return switch(register & 31) {
         case 0x19 -> potX;
         case 0x1a -> potY;
         case 0x1b -> oscillator(2) >>> 4;
         case 0x1c -> envelope(2);
         default -> bus;
      };
   }

   @Override public int read(int register) {
      int reg = register & 31;
      if(reg >= 0x19 && reg <= 0x1c)
         driveBus(peek(reg));
      return bus;
   }

   private void driveBus(int value) {
      bus = value;
      // The write-only registers briefly return the last value on the data bus.
      busCycles = 0x1d00;
   }

   @Override public void write(int register, int value) {
      int reg = register & 31;
      value &= 255;
      registers[reg] = (byte)value;
      driveBus(value);
      if(reg < 21) {
         voices[reg / 7].write(reg % 7, value);
         return;
      }
      switch(reg) {
         case 0x15 -> cutoff = (cutoff & ~7) | (value & 7);
         case 0x16 -> cutoff = (cutoff & 7) | (value << 3);
         case 0x17 -> routing = value;
         case 0x18 -> mode = value;
         default -> { return; }
      }
      updateFilter();
   }

   private void updateFilter() {
      // A soft knee approximates the 6581's relatively flat low cutoff range.
      double x = cutoff / 2047.0;
      double hz = 220 + 16000 * x * x;
      coefficient = 2 * Math.sin(Math.PI * hz / CLOCK_HZ);
      damping = 1.0 / (0.707 + (routing >>> 4) / 15.0);
   }

   @Override public void tick() {
      if(busCycles > 0 && --busCycles == 0)
         bus = 0;
      if(++potCycles == 512) {
         potCycles = 0;
         potX = paddleX;
         potY = paddleY;
      }
      // All three source edges must be available before applying hard sync.
      for(Voice voice : voices)
         voice.tick();
      int controls = voices[0].control | voices[1].control | voices[2].control;
      if((controls & 2) != 0) {
         for(int i = 0; i < 3; i++) {
            Voice source = voices[(i + 2) % 3];
            if(voices[i].sync() && source.rising && !(source.sync() && voices[(i + 1) % 3].rising))
               voices[i].phase = 0;
         }
      }
      // With no waveforms, input or residual filter energy the mixer contributes
      // only the volume bias. Keep the oscillator, envelope and PCM clocks running.
      double signal = (controls & 0xf0) == 0 && external == 0 && low == 0 && band == 0 ? 0 : mix();
      sample(signal);
   }

   private double mix() {
      int filtered = (routing & 8) != 0 ? external : 0;
      int direct = external - filtered;
      for(int i = 0; i < 3; i++) {
         Voice voice = voices[i];
         if(voice.envelope == 0 || (voice.control & 0xf0) == 0)
            continue;
         int wave = voice.waveform(voices[(i + 2) % 3]);
         int level = (wave - 2048) * voice.envelope / 64;
         if((routing & (1 << i)) != 0)
            filtered += level;
         else if(i != 2 || (mode & 0x80) == 0)
            direct += level;
      }

      // Two-integrator state variable filter. Multiple outputs can be mixed.
      double high = filtered - low - damping * band;
      band += coefficient * high;
      low += coefficient * band;
      double output = direct;
      if((mode & 0x10) != 0) output += low;
      if((mode & 0x20) != 0) output += band;
      if((mode & 0x40) != 0) output += high;
      return output;
   }

   private void sample(double output) {
      // AC coupling turns changes in volume-dependent DC bias into audible
      // transients. This also allows 4-bit sample playback through $d418.
      double level = (output + 4096) * (mode & 15) / 15.0;
      // One cycle spans SAMPLE_RATE phase units. Split its contribution when
      // it crosses the boundary between two equally spaced PCM samples.
      samplePhase += SAMPLE_RATE;
      if(samplePhase < CLOCK_HZ) {
         sampleSum += level * SAMPLE_RATE;
      } else {
         samplePhase -= CLOCK_HZ;
         double average = (sampleSum + level * (SAMPLE_RATE - samplePhase)) / CLOCK_HZ;
         sampleSum = level * samplePhase;
         bias += (average - bias) * 0.002;
         if(audio != null)
            audio.accept((int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, average - bias)));
      }
   }

   private static final class Voice {
      private static final int[] PERIODS = {
            9, 32, 63, 95, 149, 220, 267, 313, 392, 977, 1954, 3126, 3907, 11720, 19532, 31251
      };
      private int frequency, width, control, attackDecay, sustainRelease;
      private int phase, noise = 0x7ffff8;
      private boolean rising;
      private int envelope, rateCounter, decayCounter;
      private boolean attacking;
      private int period = PERIODS[0];

      private void copyStateFrom(Voice source) {
         frequency = source.frequency;
         width = source.width;
         control = source.control;
         attackDecay = source.attackDecay;
         sustainRelease = source.sustainRelease;
         phase = source.phase;
         noise = source.noise;
         rising = source.rising;
         envelope = source.envelope;
         rateCounter = source.rateCounter;
         decayCounter = source.decayCounter;
         attacking = source.attacking;
         period = source.period;
      }

      private void write(int register, int value) {
         switch(register) {
            case 0 -> frequency = (frequency & 0xff00) | value;
            case 1 -> frequency = (frequency & 255) | (value << 8);
            case 2 -> width = (width & 0xf00) | value;
            case 3 -> width = (width & 255) | ((value & 15) << 8);
            case 4 -> {
               if(((value ^ control) & 1) != 0)
                  attacking = (value & 1) != 0;
               if((value & 8) != 0) {
                  phase = 0;
                  noise = 0x7ffff8;
               }
               control = value;
            }
            case 5 -> attackDecay = value;
            case 6 -> sustainRelease = value;
         }
         if(register >= 4) updatePeriod();
      }

      private void updatePeriod() {
         int rate = attacking ? attackDecay >>> 4 : (control & 1) != 0 ? attackDecay & 15 : sustainRelease & 15;
         period = PERIODS[rate];
      }

      private boolean sync() {
         return (control & 2) != 0;
      }

      private void tick() {
         int previous = phase;
         if((control & 8) == 0)
            phase = (phase + frequency) & 0xffffff;
         int edges = phase & ~previous;
         rising = (edges & 0x800000) != 0;
         if((edges & 0x080000) != 0) {
            int feedback = ((noise >>> 22) ^ (noise >>> 17)) & 1;
            noise = ((noise << 1) & 0x7fffff) | feedback;
         }
         clockEnvelope();
      }

      private void clockEnvelope() {
         // A gate/rate change does not reset the shared 15-bit rate counter.
         // If it already passed the new period, it must wrap before matching.
         if(++rateCounter == 0x8000)
            rateCounter = 1;
         if(rateCounter != period)
            return;
         rateCounter = 0;
         if(attacking) {
            decayCounter = 0;
            if(++envelope >= 255) {
               envelope = 255;
               attacking = false;
               updatePeriod();
            }
         } else if(++decayCounter >= decayPeriod()) {
            decayCounter = 0;
            int sustain = (sustainRelease >>> 4) * 17;
            if(envelope > 0 && ((control & 1) == 0 || envelope != sustain))
               envelope--;
         }
      }

      private int decayPeriod() {
         if(envelope == 0 || envelope > 93) return 1;
         if(envelope > 54) return 2;
         if(envelope > 26) return 4;
         if(envelope > 14) return 8;
         if(envelope > 6) return 16;
         return 30;
      }

      /** 12-bit DAC input, with multiple selected waveforms ANDed together. */
      private int waveform(Voice source) {
         if((control & 0xf0) == 0)
            return 0;
         int result = 0xfff;
         if((control & 0x10) != 0) {
            int sign = (control & 4) != 0 ? phase ^ source.phase : phase;
            int folded = (sign & 0x800000) == 0 ? phase : ~phase;
            result &= (folded >>> 11) & 0xffe;
         }
         if((control & 0x20) != 0)
            result &= phase >>> 12;
         if((control & 0x40) != 0 && (control & 8) == 0 && (phase >>> 12) < width)
            return 0;
         if((control & 0x80) != 0)
            result &= ((noise >>> 9) & 0x800) | ((noise >>> 8) & 0x400)
                  | ((noise >>> 5) & 0x200) | ((noise >>> 3) & 0x100)
                  | ((noise >>> 2) & 0x080) | ((noise << 1) & 0x040)
                  | ((noise << 3) & 0x020) | ((noise << 4) & 0x010);
         return result;
      }
   }
}
