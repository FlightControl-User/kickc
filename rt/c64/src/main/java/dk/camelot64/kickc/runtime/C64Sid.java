package dk.camelot64.kickc.runtime;

import java.util.Arrays;
import java.util.function.IntConsumer;

/**
 * MOS 6581 sound interface device, clocked once per PAL phi2 cycle.
 * The analog filter, combined waveforms, bus decay and DAC bias are approximations.
 */
public final class C64Sid {
   public static final int CLOCK_HZ = 985248;
   public static final int SAMPLE_RATE = 44100;

   private final Voice[] voices = new Voice[3];
   private final byte[] registers = new byte[32];
   private int bus, busCycles;
   private int paddleX = 255, paddleY = 255, potX, potY, potCycles;
   private int cutoff, routing, mode, external;
   private double coefficient, damping, low, band, bias;
   private IntConsumer audio;
   private int samplePhase, sampleCycles;
   private double sampleSum;

   public C64Sid() {
      reset();
   }

   /** Reset chip and resampler state, keeping attached inputs and output. */
   public void reset() {
      Arrays.fill(registers, (byte)0);
      for(int i = 0; i < voices.length; i++)
         voices[i] = new Voice();
      bus = busCycles = potCycles = cutoff = routing = mode = 0;
      potX = potY = 255;
      samplePhase = sampleCycles = 0;
      sampleSum = low = band = bias = 0;
      updateFilter();
   }

   /** Copy the running filter and resampler while retaining the local audio sink. */
   void copyStateFrom(C64Sid source) {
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
      sampleCycles = source.sampleCycles;
      sampleSum = source.sampleSum;
   }

   /** Last byte written to a register, independent of the SID bus latch. */
   public int register(int register) {
      return registers[register & 31] & 255;
   }

   /** Current 8-bit envelope level for voice 0, 1 or 2. */
   public int envelope(int voice) {
      return voices[voice].envelope;
   }

   /** Current 12-bit waveform output for voice 0, 1 or 2. */
   public int oscillator(int voice) {
      return voices[voice].waveform(voices[(voice + 2) % 3]);
   }

   /** Receive signed 16-bit mono samples at SAMPLE_RATE, or pass null to detach. */
   public void audio(IntConsumer sample) {
      audio = sample;
   }

   /** Set the analog inputs selected by CIA1. Disconnected paddles read $ff. */
   public void paddles(int x, int y) {
      paddleX = x & 255;
      paddleY = y & 255;
   }

   /** Drive EXT IN with a signed 16-bit sample until the next change. */
   public void externalInput(int sample) {
      external = (short) sample;
   }

   /** Inspect the CPU-visible register without driving the SID data bus. */
   public int peek(int register) {
      return switch(register & 31) {
         case 0x19 -> potX;
         case 0x1a -> potY;
         case 0x1b -> oscillator(2) >>> 4;
         case 0x1c -> envelope(2);
         default -> bus;
      };
   }

   public int read(int register) {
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

   public void write(int register, int value) {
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

   public void tick() {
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
      for(int i = 0; i < 3; i++) {
         Voice source = voices[(i + 2) % 3];
         if(voices[i].sync() && source.rising && !(source.sync() && voices[(i + 1) % 3].rising))
            voices[i].phase = 0;
      }
      mix();
   }

   private void mix() {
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

      // AC coupling turns changes in volume-dependent DC bias into audible
      // transients. This also allows 4-bit sample playback through $d418.
      sampleSum += (output + 4096) * (mode & 15) / 15.0;
      sampleCycles++;
      samplePhase += SAMPLE_RATE;
      if(samplePhase >= CLOCK_HZ) {
         samplePhase -= CLOCK_HZ;
         double average = sampleSum / sampleCycles;
         sampleSum = sampleCycles = 0;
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
         boolean gate = (control & 1) != 0;
         int rate = attacking ? attackDecay >>> 4 : gate ? attackDecay & 15 : sustainRelease & 15;
         // A gate/rate change does not reset the shared 15-bit rate counter.
         // If it already passed the new period, it must wrap before matching.
         if(++rateCounter == 0x8000)
            rateCounter = 1;
         if(rateCounter != PERIODS[rate])
            return;
         rateCounter = 0;
         if(attacking) {
            decayCounter = 0;
            if(++envelope >= 255) {
               envelope = 255;
               attacking = false;
            }
         } else if(++decayCounter >= decayPeriod()) {
            decayCounter = 0;
            int sustain = (sustainRelease >>> 4) * 17;
            if(envelope > 0 && (!gate || envelope != sustain))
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
