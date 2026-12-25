package kickc.runtime.pet;

import org.junit.jupiter.api.Test;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.SourceDataLine;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class TestPetSpeaker {
   private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
   private final CountDownLatch writing = new CountDownLatch(1);
   private final CountDownLatch closed = new CountDownLatch(1);
   private CountDownLatch allowWrites = new CountDownLatch(0);
   private boolean drained;
   private int writeLimit = 64;

   private SourceDataLine device() {
      return (SourceDataLine) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{SourceDataLine.class}, (proxy, method, args) -> {
               switch(method.getName()) {
                  case "open" -> {
                     AudioFormat format = (AudioFormat)args[0];
                     assertEquals(44_100, format.getSampleRate());
                     assertEquals(2, format.getFrameSize());
                     assertFalse(format.isBigEndian());
                  }
                  case "write" -> {
                     writing.countDown();
                     if(!allowWrites.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Writer timed out");
                     int size = Math.min(writeLimit, (int)args[2]);
                     pcm.write((byte[])args[0], (int)args[1], size);
                     return size;
                  }
                  case "drain" -> drained = true;
                  case "close" -> closed.countDown();
               }
               return null;
            });
   }

   private ShortBuffer waveform(int volume) throws Exception {
      pcm.reset();
      var speaker = new PetSpeaker(device(), volume);
      try(speaker) {
         for(int i = 0; i < 100_000; i++) speaker.tick(i >= 10_000 && i < 50_000);
      }
      assertNull(speaker.error());
      assertEquals(0, speaker.droppedBlocks());
      assertEquals(0, speaker.silenceBlocks());
      return ByteBuffer.wrap(pcm.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
   }

   @Test void dcIsSilentAndBothEdgesProduceSound() throws Exception {
      ShortBuffer full = waveform(100);
      assertEquals(0, closed.getCount());
      assertTrue(drained);
      assertEquals(4410, full.remaining());
      assertEquals(0, full.get(440));
      assertTrue(full.get(441) > 30_000);
      assertEquals(0, full.get(2204));
      assertTrue(full.get(2205) < -30_000);
      assertEquals(0, full.get(4409));
      assertEquals(full.get(441) / 2.0, waveform(50).get(441), 1.0);
      assertEquals(3195, waveform(10).get(441)); // Scale the CB2 signal before rounding.
      assertEquals(0, waveform(0).get(441));
   }

   @Test void boardAdvancesWhileTheDeviceIsBlocked() throws Exception {
      allowWrites = new CountDownLatch(1);
      try(var speaker = new PetSpeaker(device(), 100)) {
         try {
            for(int i = 0; i < 6000; i++) speaker.tick(false);
            assertTrue(writing.await(5, TimeUnit.SECONDS));
            for(int i = 0; i < 100_000; i++) speaker.tick((i & 1) != 0);
            assertTrue(speaker.droppedBlocks() > 0);
            assertEquals(0, pcm.size());
            assertNull(speaker.error());
         } finally {
            allowWrites.countDown();
         }
      }
      assertTrue(drained);
      assertTrue(pcm.size() > 0);
   }

   @Test void shortLiveRunsCanDiscardAPartialBlockBeforeOpeningTheDevice() throws Exception {
      assertThrows(IllegalArgumentException.class, () -> PetSpeaker.live(101));
      assertThrows(IllegalArgumentException.class, () -> PetSpeaker.open(-1));
      try(var speaker = PetSpeaker.live(100)) {
         for(int i = 0; i < 100; i++) speaker.tick(true);
         speaker.awaitReady();
         speaker.discard();
         assertNull(speaker.error());
         assertEquals(0, speaker.droppedBlocks());
         assertEquals(0, speaker.silenceBlocks());
      }
   }

   @Test void lostDeviceStopsPlaybackWithoutStoppingTheBoard() throws Exception {
      writeLimit = 0;
      try(var speaker = new PetSpeaker(device(), 100)) {
         for(int i = 0; i < 20_000; i++) speaker.tick((i & 1) != 0);
         assertTrue(closed.await(5, TimeUnit.SECONDS));
         assertNotNull(speaker.error());
         assertFalse(drained);
      }
   }
}
