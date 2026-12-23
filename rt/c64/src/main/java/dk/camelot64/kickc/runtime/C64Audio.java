package dk.camelot64.kickc.runtime;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.function.IntConsumer;

/** Streams SID output to Java Sound. Blocking writes pace the emulator to playback. */
public final class C64Audio implements AutoCloseable, IntConsumer {
   /** Host controls shared by the UI and emulation threads, independent of SID registers and snapshots. */
   public static final class Controls {
      private volatile int volume = 100;
      private volatile boolean muted;
      private volatile String error;

      public int volume() { return volume; }
      public void setVolume(int percent) {
         if(percent < 0 || percent > 100) throw new IllegalArgumentException("Volume must be 0 to 100");
         volume = percent;
      }

      public boolean muted() { return muted; }
      public void setMuted(boolean muted) { this.muted = muted; }
      public String error() { return error; }
   }

   @FunctionalInterface
   interface LineFactory {
      SourceDataLine create(AudioFormat format) throws LineUnavailableException;
   }

   private static final AudioFormat FORMAT = new AudioFormat(C64Sid.SAMPLE_RATE, 16, 1, true, false);
   private final byte[] block = new byte[256 * FORMAT.getFrameSize()];
   private final Controls controls;
   private final LineFactory factory;
   private C64Sid sid;
   private SourceDataLine line;
   private int used;
   private boolean closed;

   /** A standalone PCM sink. Defer opening the device until a full block is ready. */
   public C64Audio(Controls controls) {
      this(controls, AudioSystem::getSourceDataLine);
   }

   C64Audio(Controls controls, LineFactory factory) {
      this.controls = controls;
      this.factory = factory;
      controls.error = null;
   }

   public static C64Audio open(C64Sid sid) throws LineUnavailableException {
      return open(sid, new Controls());
   }

   /** Attach directly to the SID for the lifetime of a standalone run. */
   public static C64Audio open(C64Sid sid, Controls controls) throws LineUnavailableException {
      C64Audio output = new C64Audio(controls);
      try {
         output.openLine();
      } catch(RuntimeException ex) {
         LineUnavailableException error = new LineUnavailableException("Cannot open SID output: " + ex.getMessage());
         error.initCause(ex);
         throw error;
      }
      output.sid = sid;
      sid.audio(output);
      return output;
   }

   private void openLine() throws LineUnavailableException {
      SourceDataLine device = factory.create(FORMAT);
      try {
         device.open(FORMAT, block.length * 4);
         device.start();
         line = device;
      } catch(LineUnavailableException | RuntimeException ex) {
         device.close();
         throw ex;
      }
   }

   /** Accept one signed 16-bit mono sample. Muting keeps the same playback clock. */
   @Override public void accept(int value) {
      if(closed) return;
      value = controls.muted ? 0 : value * controls.volume / 100;
      block[used++] = (byte) value;
      block[used++] = (byte) (value >>> 8);
      if(used == block.length) {
         try {
            writeBlock();
         } catch(LineUnavailableException | RuntimeException ex) {
            // Losing the host device must never interrupt a CPU instruction.
            failed(ex);
            discard();
         }
      }
   }

   private void writeBlock() throws LineUnavailableException {
      if(line == null) openLine();
      int offset = 0;
      while(offset < used) {
         int written = line.write(block, offset, used - offset);
         if(written <= 0) throw new IllegalStateException("Audio output stopped");
         offset += written;
      }
      used = 0;
   }

   private void failed(Exception ex) {
      controls.error = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
   }

   /** Stop immediately at a debugger pause or breakpoint, discarding queued audio. */
   public void discard() { finish(false); }

   /** Finish a standalone run, including its last partial block. */
   @Override public void close() { finish(true); }

   private void finish(boolean drain) {
      if(closed) return;
      closed = true;
      if(sid != null) sid.audio(null);
      try {
         if(drain) {
            if(used > 0) writeBlock();
            if(line != null) line.drain();
         } else if(line != null) {
            line.stop();
            line.flush();
         }
      } catch(LineUnavailableException | RuntimeException ex) {
         failed(ex);
      } finally {
         if(line != null) {
            try {
               line.close();
            } catch(RuntimeException ex) {
               failed(ex);
            }
         }
      }
   }
}
