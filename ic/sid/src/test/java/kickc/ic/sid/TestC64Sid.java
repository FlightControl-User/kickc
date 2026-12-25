package kickc.ic.sid;

import kickc.ic.C64Sid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.*;

class TestC64Sid {
   private final C64Sid.Module module = ServiceLoader.load(C64Sid.Module.class).findFirst().orElseThrow();
   private final C64Sid sid = module.create();

   private void tick(int cycles) {
      for(int i = 0; i < cycles; i++)
         sid.tick();
   }

   @Test
   void checkpointRestoresFilterAndPartialSampleWithoutSharingTheSink() {
      assertEquals("mos6581", module.id());
      sid.write(0x01, 0x37);
      sid.write(0x06, 0xf0);
      sid.write(0x04, 0x21);
      sid.write(0x16, 0x40);
      sid.write(0x17, 0xa1);
      sid.write(0x18, 0x1f);
      tick(3079);
      var first = new ArrayList<Integer>();
      var replay = new ArrayList<Integer>();
      sid.audio(first::add);
      var restored = module.create();
      restored.audio(replay::add);
      restored.copyStateFrom(sid);
      tick(4096);
      assertFalse(first.isEmpty());
      assertTrue(replay.isEmpty());
      sid.reset();
      for(int i = 0; i < 4096; i++) restored.tick();
      assertEquals(first, replay);
   }

   @Test
   void aPulseCrossingThePcmBoundaryContributesToBothSamples() {
      var samples = new ArrayList<Integer>();
      sid.audio(samples::add);
      sid.write(0x18, 15);
      sid.externalInput(-4096); // Cancel the DC bias.
      tick(22);
      sid.externalInput(16000 - 4096);
      sid.tick();
      sid.externalInput(-4096);
      tick(22);
      // The first sample ends 15048/44100 of the way through cycle 23.
      // The DC blocker removes 0.2% of the difference from the running bias.
      assertEquals(List.of(243, 470), samples);
   }

   @Test
   void readsRespectBusDecayAndPaddleConversionTime() {
      sid.paddles(37, 83);
      sid.write(0xd400, 0x17a);
      tick(511);
      assertEquals(255, sid.peek(0xd419));
      assertEquals(0x7a, sid.read(0xd404));
      sid.tick();
      assertEquals(37, sid.read(0xd439));
      assertEquals(83, sid.peek(0xd41a));
      assertEquals(37, sid.read(0xd41f));
      tick(10000);
      assertEquals(0, sid.read(0xd400));
   }

   @Test
   void oscillatorRunsWithGateClosedAndWithoutAnAudioSink() {
      sid.write(0x0f, 0x40);
      sid.write(0x12, 0x20);
      tick(256);
      assertEquals(64, sid.read(0x1b));
      sid.write(0x12, 0x10);
      assertEquals(128, sid.read(0x1b));
      sid.write(0x11, 0xf8);
      sid.write(0x12, 0x40);
      assertEquals(0, sid.read(0x1b));
      tick(256);
      assertEquals(255, sid.read(0x1b));
      sid.write(0x12, 0x28);
      tick(256);
      assertEquals(0, sid.read(0x1b));
      sid.write(0x12, 0x80);
      int initialNoise = sid.read(0x1b);
      tick(512);
      assertNotEquals(initialNoise, sid.read(0x1b));
   }

   @Test
   void syncAndRingUseThePrecedingOscillator() {
      sid.write(0x08, 0x80);
      sid.write(0x0f, 0x40);
      sid.write(0x12, 0x22);
      tick(255);
      assertEquals(63, sid.read(0x1b));
      sid.tick();
      assertEquals(0, sid.read(0x1b));
      sid.write(0x12, 0x14);
      assertEquals(255, sid.read(0x1b));
   }

   @Test
   void envelopeAttacksDecaysHoldsSustainAndReleases() {
      sid.write(0x14, 0x80);
      sid.write(0x12, 1);
      tick(9 * 255);
      assertEquals(255, sid.read(0x1c));
      tick(9 * 200);
      assertEquals(136, sid.read(0x1c));
      sid.write(0x12, 0);
      tick(9 * 43);
      assertEquals(93, sid.read(0x1c));
      tick(9);
      assertEquals(93, sid.read(0x1c));
      tick(9);
      assertEquals(92, sid.read(0x1c));
      tick(10000);
      assertEquals(0, sid.read(0x1c));
   }

   @Test
   void envelopePeriodTracksRegisterWritesAndAttackCompletion() {
      sid.write(0x13, 0x12);
      sid.write(0x14, 0x03);
      sid.write(0x12, 1);
      tick(32 * 255);
      assertEquals(255, sid.envelope(2));
      tick(62);
      assertEquals(255, sid.envelope(2));
      sid.tick();
      assertEquals(254, sid.envelope(2));
      sid.write(0x12, 0);
      tick(20);
      sid.write(0x14, 0x01);
      tick(11);
      assertEquals(254, sid.envelope(2));
      sid.tick();
      assertEquals(253, sid.envelope(2));
   }

   @Test
   void producesPalRatePcmAndPreservesCallbackAcrossReset() {
      List<Integer> samples = new ArrayList<>();
      sid.audio(samples::add);
      sid.write(0x01, 0x20);
      sid.write(0x06, 0xf0);
      sid.write(0x04, 0x21);
      sid.write(0x18, 15);
      tick(C64Sid.CLOCK_HZ);
      assertEquals(44100, samples.size());
      assertTrue(samples.stream().anyMatch(sample -> sample < -6000));
      assertTrue(samples.stream().anyMatch(sample -> sample > 6000));
      assertTrue(samples.stream().allMatch(sample -> sample >= -32768 && sample <= 32767));
      samples.clear();
      sid.reset();
      tick(23);
      assertEquals(List.of(0), samples);
   }

   @Test
   void voiceThreeMuteOnlyAffectsTheDirectPath() {
      List<Integer> samples = new ArrayList<>();
      sid.audio(samples::add);
      sid.write(0x0f, 0x20);
      sid.write(0x14, 0xf0);
      sid.write(0x12, 0x21);
      sid.write(0x18, 0x9f);
      tick(120000); // Allow the master volume transient to decay.
      assertEquals(0, samples.get(samples.size() - 1));
      assertEquals(255, sid.read(0x1c));
      samples.clear();
      sid.write(0x16, 0xff);
      sid.write(0x17, 4);
      tick(10000);
      assertTrue(samples.stream().anyMatch(sample -> sample > 5000));
      assertTrue(samples.stream().anyMatch(sample -> sample < -5000));
   }
}
