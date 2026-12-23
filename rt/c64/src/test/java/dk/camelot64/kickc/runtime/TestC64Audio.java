package dk.camelot64.kickc.runtime;

import org.junit.jupiter.api.Test;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestC64Audio {
   private final C64Audio.Controls controls = new C64Audio.Controls();
   private final List<String> events = new ArrayList<>();
   private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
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
               if(method.getName().equals("write")) {
                  int count = Math.min(writeLimit, (int)args[2]);
                  pcm.write((byte[])args[0], (int)args[1], count);
                  return count;
               }
               events.add(method.getName());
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

   @Test void sidStreamsBeforeStopAndPauseDiscardsBufferedAudio() {
      var sid = new C64Sid();
      sid.write(1, 0x20);
      sid.write(6, 0xf0);
      sid.write(4, 0x21);
      sid.write(0x18, 15);
      try(var audio = new C64Audio(controls, this::device)) {
         sid.audio(audio);
         for(int i = 0; i < C64Sid.CLOCK_HZ / 10; i++) sid.tick();
         int sent = pcm.size();
         assertTrue(sent > 0);
         assertFalse(java.util.Arrays.equals(new byte[sent], pcm.toByteArray()));
         audio.discard();
         for(int i = 0; i < 20000; i++) sid.tick();
         assertEquals(sent, pcm.size());
      }
      assertEquals(List.of("open", "start", "stop", "flush", "close"), events);
      assertNull(controls.error());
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
