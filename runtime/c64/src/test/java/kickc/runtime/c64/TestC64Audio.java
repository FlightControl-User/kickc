package kickc.runtime.c64;

import kickc.ic.C64Sid;
import kickc.ic.IcModules;
import org.junit.jupiter.api.Test;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class TestC64Audio {
   private final C64Audio.Controls controls = new C64Audio.Controls();
   private final List<String> events = new CopyOnWriteArrayList<>();
   private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
   private final CountDownLatch writing = new CountDownLatch(1);
   private final CountDownLatch wrote = new CountDownLatch(1);
   private final CountDownLatch closed = new CountDownLatch(1);
   private final CountDownLatch bufferChecked = new CountDownLatch(1);
   private boolean emptyBuffer;
   private int bufferSize = 5120;
   private CountDownLatch allowWrites = new CountDownLatch(0);
   private int writeLimit = 64;

   /** A Java Sound device that accepts short writes and records the actual PCM bytes. */
   private SourceDataLine device(AudioFormat format) {
      assertEquals(44100, format.getSampleRate());
      assertEquals(AudioFormat.Encoding.PCM_SIGNED, format.getEncoding());
      assertEquals(16, format.getSampleSizeInBits());
      assertEquals(1, format.getChannels());
      assertFalse(format.isBigEndian());
      return (SourceDataLine) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{SourceDataLine.class}, (proxy, method, args) -> {
               if(method.getName().equals("getBufferSize")) return bufferSize;
               if(method.getName().equals("available")) {
                  int available = emptyBuffer ? bufferSize : 0;
                  emptyBuffer = false;
                  bufferChecked.countDown();
                  return available;
               }
               if(method.getName().equals("write")) {
                  writing.countDown();
                  if(!allowWrites.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Writer timed out");
                  int count = Math.min(writeLimit, (int)args[2]);
                  pcm.write((byte[])args[0], (int)args[1], count);
                  wrote.countDown();
                  return count;
               }
               events.add(method.getName());
               if(method.getName().equals("close")) closed.countDown();
               return null;
            });
   }

   @Test void gainAndMutePreserveTimeAndLastVolume() {
      try(var audio = new C64Audio(controls, this::device)) {
         audio.accept(32767);
         controls.setVolume(50);
         audio.accept(-32768);
         controls.setMuted(true);
         audio.accept(8000);
         controls.setVolume(25);
         audio.accept(-8000);
         controls.setMuted(false);
         audio.accept(8000);
         controls.setVolume(0);
         audio.accept(8000);
      }
      var buffer = ByteBuffer.wrap(pcm.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
      short[] result = new short[buffer.remaining()];
      buffer.get(result);
      assertArrayEquals(new short[]{32767, -16384, 0, 0, 2000, 0}, result);
      assertEquals(List.of("open", "start", "drain", "close"), events);
      assertThrows(IllegalArgumentException.class, () -> controls.setVolume(-1));
      assertThrows(IllegalArgumentException.class, () -> controls.setVolume(101));
   }

   @Test void sidStreamsBeforeStopAndPauseDiscardsBufferedAudio() throws InterruptedException {
      var sid = IcModules.discover().require(C64Sid.Module.class, "mos6581").create();
      sid.write(1, 0x20);
      sid.write(6, 0xf0);
      sid.write(4, 0x21);
      sid.write(0x18, 15);
      try(var audio = new C64Audio(controls, this::device)) {
         sid.audio(audio);
         for(int i = 0; i < C64Sid.CLOCK_HZ / 10; i++) sid.tick();
         assertTrue(wrote.await(5, TimeUnit.SECONDS));
         audio.discard();
         assertTrue(closed.await(5, TimeUnit.SECONDS));
         int sent = pcm.size();
         assertTrue(sent > 0);
         assertFalse(java.util.Arrays.equals(new byte[sent], pcm.toByteArray()));
         for(int i = 0; i < 20000; i++) sid.tick();
         assertEquals(sent, pcm.size());
      }
      assertEquals(List.of("open", "start", "stop", "flush", "close"), events);
      assertNull(controls.error());
   }

   private static void block(C64Audio audio, int value) {
      for(int i = 0; i < 256; i++) audio.accept(value);
   }

   @Test void livePlaybackPrimesBeforeTheFirstMachineSample() throws InterruptedException {
      try(var audio = C64Audio.live(controls, this::device)) {
         audio.prepare();
         audio.awaitReady();
         assertArrayEquals(new byte[11 * 512], pcm.toByteArray());
         audio.accept(42);
      }
      assertEquals(11 * 512 + 2, pcm.size());
      assertEquals(42, pcm.toByteArray()[11 * 512]);
      assertEquals(0, controls.droppedBlocks());
   }

   @Test void livePlaybackKeepsAnEmptyMixerRunningUntilSamplesArrive() throws InterruptedException {
      emptyBuffer = true;
      try(var audio = C64Audio.live(controls, this::device)) {
         audio.prepare();
         assertTrue(bufferChecked.await(5, TimeUnit.SECONDS));
         audio.accept(42);
      }
      byte[] expected = new byte[12 * 512 + 2];
      expected[12 * 512] = 42;
      assertArrayEquals(expected, pcm.toByteArray());
      assertEquals(0, controls.droppedBlocks());
      assertEquals(1, controls.silenceBlocks());
   }

   @Test void aShortDeviceBufferIsNotContinuouslyFilledWithSilence() throws InterruptedException {
      bufferSize = 2 * 512;
      try(var audio = C64Audio.live(controls, this::device)) {
         audio.prepare();
         assertTrue(bufferChecked.await(5, TimeUnit.SECONDS));
         audio.accept(42);
      }
      assertEquals(3 * 512 + 2, pcm.size());
      assertEquals(42, pcm.toByteArray()[3 * 512]);
      assertEquals(0, controls.silenceBlocks());
   }

   @Test void briefDebuggerRunCanDiscardWithoutOpeningTheDevice() throws InterruptedException {
      try(var audio = C64Audio.live(controls, this::device)) {
         audio.accept(42);
         audio.awaitReady();
         audio.discard();
         block(audio, 7);
      }
      assertTrue(events.isEmpty());
      assertEquals(0, pcm.size());
   }

   @Test void blockedMixerKeepsTheNewestBlocksAndDrainsTheTailInOrder() throws InterruptedException {
      allowWrites = new CountDownLatch(1);
      try(var audio = new C64Audio(controls, this::device)) {
         block(audio, 0);
         assertTrue(writing.await(5, TimeUnit.SECONDS));
         try {
            for(int i = 1; i <= 20; i++) block(audio, i);
            audio.accept(21);
            assertEquals(0, pcm.size());
            assertEquals(12, controls.droppedBlocks());
         } finally {
            allowWrites.countDown();
         }
      }
      assertNull(controls.error());
      assertEquals(List.of("open", "start", "drain", "close"), events);
      var buffer = ByteBuffer.wrap(pcm.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
      for(int value : new int[]{0, 13, 14, 15, 16, 17, 18, 19, 20})
         for(int i = 0; i < 256; i++) assertEquals(value, buffer.get());
      assertEquals(21, buffer.get());
      assertFalse(buffer.hasRemaining());
   }

   @Test void discardUnblocksAStalledWriterAndDropsTheQueue() throws InterruptedException {
      allowWrites = new CountDownLatch(1);
      try(var audio = new C64Audio(controls, this::device)) {
         block(audio, 1);
         assertTrue(writing.await(5, TimeUnit.SECONDS));
         block(audio, 2);
         audio.discard();
         assertTrue(closed.await(5, TimeUnit.SECONDS));
         assertEquals(List.of("open", "start", "stop", "flush", "close"), events);
         assertNull(controls.error());
         assertEquals(0, pcm.size());
      } finally {
         allowWrites.countDown();
      }
   }

   @Test void unavailableOrLostDeviceDoesNotHaltEmulationAndNextRunRetries() {
      try(var audio = new C64Audio(controls, format -> {
         events.add("attempt");
         throw new LineUnavailableException("busy");
      })) {
         for(int i = 0; i < 2000; i++) audio.accept(42);
      }
      assertEquals(List.of("attempt"), events);
      assertEquals("busy", controls.error());
      writeLimit = 0;
      try(var audio = new C64Audio(controls, this::device)) {
         assertNull(controls.error());
         for(int i = 0; i < 2000; i++) audio.accept(42);
      }
      assertEquals("Audio output stopped", controls.error());
      assertEquals("close", events.get(events.size() - 1));
      writeLimit = 64;
      try(var audio = new C64Audio(controls, this::device)) {
         audio.accept(42);
      }
      assertNull(controls.error());
      assertEquals(2, pcm.size());
   }
}
