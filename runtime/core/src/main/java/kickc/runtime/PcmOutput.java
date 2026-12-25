package kickc.runtime;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.IntConsumer;

/** One emulation thread produces PCM. A bounded queue isolates it from Java Sound device stalls. */
public final class PcmOutput implements AutoCloseable, IntConsumer {
   /** Host controls shared by the UI and emulation threads, independent of emulated hardware and snapshots. */
   public static class Controls {
      private volatile int volume = 100;
      private volatile boolean muted;
      private volatile String error;
      private volatile long droppedBlocks, silenceBlocks;

      public int volume() { return volume; }
      public void setVolume(int percent) {
         if(percent < 0 || percent > 100) throw new IllegalArgumentException("Volume must be 0 to 100");
         volume = percent;
      }

      public boolean muted() { return muted; }
      public void setMuted(boolean muted) { this.muted = muted; }
      public String error() { return error; }
      /** Complete 256-sample blocks skipped to catch up with the current machine state. */
      public long droppedBlocks() { return droppedBlocks; }
      /** Extra silent blocks written while waiting for samples, excluding mixer priming. */
      public long silenceBlocks() { return silenceBlocks; }
   }

   @FunctionalInterface
   public interface LineFactory {
      SourceDataLine create(AudioFormat format) throws LineUnavailableException;
   }

   public static final int SAMPLE_RATE = 44_100;
   private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
   private static final int BLOCK_FRAMES = 256;
   private static final int BLOCK_BYTES = BLOCK_FRAMES * FORMAT.getFrameSize();
   private static final long BLOCK_NANOS = 1_000_000_000L * BLOCK_FRAMES / SAMPLE_RATE;
   private static final int DEVICE_BLOCKS = 10;
   private static final int CHECK_BUFFER = -1;
   private final byte[] block = new byte[BLOCK_BYTES];
   // Two 50 Hz frames can produce seven blocks before the mixer gets a turn.
   private final byte[][] queue = new byte[8][BLOCK_BYTES];
   private int head, pending;
   private boolean stalled;
   private Thread worker;
   private CountDownLatch ready;
   private boolean waited;
   private final Controls controls;
   private final LineFactory factory;
   private final boolean paced;
   private long deadline;
   private final AtomicReference<SourceDataLine> line = new AtomicReference<>();
   private int used;
   private volatile boolean closed, discarding;
   private boolean finished;

   /** A standalone PCM sink. Defer opening the device until a full block is ready. */
   public PcmOutput(Controls controls) {
      this(controls, AudioSystem::getSourceDataLine);
   }

   /** For callers without a frame clock, limit production to the PCM sample rate. */
   public static PcmOutput paced(Controls controls) {
      return new PcmOutput(controls, AudioSystem::getSourceDataLine, true);
   }

   /** For live displays. Prime the mixer before pacing the first complete frame. */
   public static PcmOutput live(Controls controls) {
      return live(controls, AudioSystem::getSourceDataLine);
   }

   public static PcmOutput live(Controls controls, LineFactory factory) {
      var sound = new PcmOutput(controls, factory);
      sound.ready = new CountDownLatch(1);
      return sound;
   }

   /** Overlap opening the mixer with window creation. Otherwise the first full block starts it. */
   public void prepare() {
      if(worker == null && !closed) startWorker();
   }

   /** Wait at most once, on the emulation thread. A broken mixer cannot hold up boot indefinitely. */
   public void awaitReady() throws InterruptedException {
      if(ready != null && worker != null && !waited) {
         waited = true;
         ready.await(1, TimeUnit.SECONDS);
      }
   }

   public PcmOutput(Controls controls, LineFactory factory) {
      this(controls, factory, false);
   }

   private PcmOutput(Controls controls, LineFactory factory, boolean paced) {
      this.controls = controls;
      this.factory = factory;
      this.paced = paced;
      controls.error = null;
      controls.droppedBlocks = 0;
      controls.silenceBlocks = 0;
   }

   /** A paced standalone stream. Report device errors to the caller on open. */
   public static PcmOutput open(Controls controls) throws LineUnavailableException {
      return open(controls, AudioSystem::getSourceDataLine);
   }

   public static PcmOutput open(Controls controls, SourceDataLine line) throws LineUnavailableException {
      return open(controls, format -> line);
   }

   private static PcmOutput open(Controls controls, LineFactory factory) throws LineUnavailableException {
      var output = new PcmOutput(controls, factory, true);
      try {
         output.openLine();
      } catch(RuntimeException ex) {
         LineUnavailableException error = new LineUnavailableException("Cannot open audio output: " + ex.getMessage());
         error.initCause(ex);
         throw error;
      }
      return output;
   }

   private void openLine() throws LineUnavailableException {
      SourceDataLine device = factory.create(FORMAT);
      try {
         // Leave room for two 50 Hz frames even when the host mixer wakes late.
         device.open(FORMAT, BLOCK_BYTES * DEVICE_BLOCKS);
         device.start();
         line.set(device);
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
         if(paced) pace();
         enqueue();
      }
   }

   private void pace() {
      long now = System.nanoTime();
      if(deadline == 0 || now - deadline > BLOCK_NANOS * 2) deadline = now;
      if(deadline > now) LockSupport.parkNanos(deadline - now);
      deadline += BLOCK_NANOS;
   }

   private void startWorker() {
      worker = Thread.ofPlatform().daemon().name("RT audio").priority(Thread.NORM_PRIORITY + 1).start(this::play);
   }

   /** Headless --audio uses the sample clock, so a late worker can slow it
    * briefly without delaying a display or debugger. Wait only once per
    * stall. A broken mixer must not block every subsequent block. */
   private void awaitSpace() {
      long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
      while(pending == queue.length && !closed) {
         long remaining = until - System.nanoTime();
         if(remaining <= 0) {
            stalled = true;
            return;
         }
         try {
            TimeUnit.NANOSECONDS.timedWait(this, remaining);
         } catch(InterruptedException ex) {
            Thread.currentThread().interrupt();
            return;
         }
      }
   }

   /** Never hold the queue monitor across device operations. Live producers never wait for space. */
   private synchronized void enqueue() {
      if(closed) return;
      if(worker == null) startWorker();
      if(paced && !stalled && pending == queue.length) awaitSpace();
      if(closed) return;
      if(pending == queue.length) {
         head = (head + 1) % queue.length;
         pending--;
         controls.droppedBlocks++;
      }
      System.arraycopy(block, 0, queue[(head + pending) % queue.length], 0, BLOCK_BYTES);
      pending++;
      used = 0;
      notifyAll();
   }

   private synchronized int take(byte[] output) throws InterruptedException {
      while(pending == 0 && !closed) {
         if(ready == null) wait();
         else {
            // Check the device before another 5.8 ms block has played.
            wait(4);
            if(pending == 0 && !closed) return CHECK_BUFFER;
         }
      }
      if(discarding) return 0;
      if(pending == 0) {
         // close() publishes the partial producer block after the last full block.
         int tail = used;
         System.arraycopy(block, 0, output, 0, tail);
         used = 0;
         return tail;
      }
      System.arraycopy(queue[head], 0, output, 0, BLOCK_BYTES);
      head = (head + 1) % queue.length;
      pending--;
      if(paced) {
         stalled = false;
         if(pending == queue.length - 1) notifyAll();
      }
      return BLOCK_BYTES;
   }

   private void write(SourceDataLine device, byte[] output, int length) {
      for(int offset = 0; !discarding && offset < length;) {
         int written = device.write(output, offset, length - offset);
         if(written <= 0) throw new IllegalStateException("Audio output stopped");
         offset += written;
      }
   }

   private void play() {
      byte[] output = new byte[BLOCK_BYTES];
      try {
         // Even the first block can go stale while the mixer opens.
         if(line.get() == null && !discarding) openLine();
         SourceDataLine device = line.get();
         if(discarding) return;
         int lowWater = 0;
         byte[] silence = null;
         if(ready != null) {
            // Some mixers stall on the first write, then again when the buffer
            // fills. Wait for one block to play before starting the frame clock.
            silence = new byte[BLOCK_BYTES];
            // The mixer can grant a smaller buffer than requested. Keep space
            // for incoming machine samples even on a short hardware buffer.
            int capacity = device.getBufferSize();
            lowWater = Math.min(3 * BLOCK_BYTES, capacity / 2);
            int prime = Math.min(DEVICE_BLOCKS, capacity / BLOCK_BYTES);
            for(int i = 0; i <= prime; i++) write(device, silence, BLOCK_BYTES);
            ready.countDown();
         }
         for(int length; (length = take(output)) != 0;) {
            if(length == CHECK_BUFFER) {
               // Keep the live line running across host stalls. Restarting an
               // empty device can take hundreds of milliseconds on Windows.
               if(!discarding && device.getBufferSize() - device.available() < lowWater) {
                  write(device, silence, BLOCK_BYTES);
                  controls.silenceBlocks++;
               }
            } else write(device, output, length);
         }
         if(!discarding && device != null) device.drain();
      } catch(InterruptedException ex) {
         Thread.currentThread().interrupt();
      } catch(LineUnavailableException | RuntimeException ex) {
         if(!discarding) failed(ex);
         discarding = true;
      } finally {
         synchronized(this) {
            closed = true;
            notifyAll();
         }
         if(ready != null) ready.countDown();
         closeLine();
      }
   }

   private void failed(Exception ex) {
      controls.error = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
   }

   /** Stop immediately at a debugger pause or breakpoint, discarding queued audio. */
   public void discard() { finish(false); }

   /** Finish a standalone run, including its last partial block. */
   @Override public void close() { finish(true); }

   private void finish(boolean drain) {
      if(finished) return;
      finished = true;
      synchronized(this) {
         if(!drain) discarding = true;
         closed = true;
         if(worker == null && (line.get() != null || drain && used != 0)) startWorker();
         notifyAll();
      }
      if(worker == null) return;
      try {
         if(worker.join(Duration.ofMillis(drain ? 2000 : 35))) return;
         if(drain) controls.error = "Timed out draining audio";
      } catch(InterruptedException ex) {
         Thread.currentThread().interrupt();
      }
      // Some mixers ignore interrupts during a blocking write. Close the device
      // from another daemon so a wedged driver cannot hang a debugger pause.
      discarding = true;
      worker.interrupt();
      Thread.ofPlatform().daemon().name("RT audio close").start(this::closeLine);
   }

   private void closeLine() {
      SourceDataLine device = line.getAndSet(null);
      if(device == null) return;
      try {
         if(discarding) {
            device.stop();
            device.flush();
         }
      } catch(RuntimeException ex) {
         failed(ex);
      } finally {
         try {
            device.close();
         } catch(RuntimeException ex) {
            failed(ex);
         }
      }
   }
}
