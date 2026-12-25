package kickc.debugger.c64;

import kickc.debugger.LocalTarget;
import kickc.debugger.BasicSysCall;

import kickc.runtime.c64.C64Audio;
import kickc.runtime.PalCommodoreRuntime;
import kickc.runtime.PalMachine;
import kickc.runtime.PalPacer;
import kickc.runtime.RuntimeCpu;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.UnaryOperator;

/** Debug firmware or a PRG on a PAL machine. A checkpoint includes the raster and audio sample window. */
public abstract class PalTarget<T extends PalMachine> implements LocalTarget {
   protected final T cpu;
   private final T entryState;
   private final BasicSysCall call;
   private final int[] samples = new int[1024];
   private final C64Audio.Controls playback;
   private C64Audio sound;
   private int cursor;
   protected byte[] visible;

   protected PalTarget(T cpu, UnaryOperator<T> fork, Path program, Integer entry, int basicStart,
                       C64Audio.Controls playback) throws IOException {
      this.playback = playback;
      this.cpu = cpu;
      call = program == null ? null : BasicSysCall.enter(cpu, cpu::autostart, program, entry,
            basicStart, 100L * cpu.clocksPerFrame());
      entryState = fork.apply(cpu);
      connect();
   }

   protected PalTarget(PalTarget<T> source, T copy) {
      playback = null;
      entryState = source.entryState;
      call = source.call;
      cpu = copy;
      copySamples(source);
      connect();
   }

   private void connect() {
      cpu.audio(value -> {
         samples[cursor] = value;
         cursor = (cursor + 1) % samples.length;
         if(sound != null) sound.accept(value);
      });
   }

   @Override public FrameClock frameClock() {
      var pacer = new PalPacer(cpu);
      return () -> {
         if(!pacer.frameReady()) return false;
         // Short runs can stop before the mixer opens. On Continue, allow
         // the audio worker to prime the device before producing more frames.
         if(sound != null) sound.awaitReady();
         pacer.awaitDeadline();
         return true;
      };
   }

   @Override public void setRunning(boolean running) {
      if(running && playback != null && sound == null) {
         sound = C64Audio.live(playback);
      } else if(!running && sound != null) {
         sound.discard();
         sound = null;
      }
   }

   private void copySamples(PalTarget<T> source) {
      System.arraycopy(source.samples, 0, samples, 0, samples.length);
      cursor = source.cursor;
   }

   protected abstract void restoreBoard(T state);

   protected final void restoreFrom(PalTarget<T> other) {
      if(other.entryState != entryState)
         throw new IllegalArgumentException("Expected a checkpoint of this program");
      restoreBoard(other.cpu);
      copySamples(other);
      visible = null;
   }

   @Override public void reset() {
      restoreBoard(entryState);
      Arrays.fill(samples, 0);
      cursor = 0;
      visible = null;
   }

   public void key(int column, int row, boolean pressed) {
      cpu.setKey(column, row, pressed);
      visible = null;
   }

   public void restoreKey(boolean pressed) {
      if(cpu instanceof PalCommodoreRuntime board) board.setRestorePressed(pressed);
   }

   public void joystick(int port, int pressed) {
      cpu.setJoystick(port, pressed);
      visible = null;
   }

   @Override public Step step() {
      visible = null;
      return call == null ? BasicSysCall.stepFirmware(cpu) : call.step(cpu);
   }

   protected String entryDescription(String name) {
      return "%s %s $%04X".formatted(name, call == null ? "reset" : "SYS", entryState.getProgramCounter());
   }
   @Override public int pc() { return cpu.getProgramCounter(); }
   @Override public int a() { return cpu.getAccumulator(); }
   @Override public int x() { return cpu.getX(); }
   @Override public int y() { return cpu.getY(); }
   @Override public int z() { return cpu.getZ(); }
   @Override public RuntimeCpu cpu() { return cpu.getCpu(); }
   @Override public int sp() { return cpu.getStackPointer(); }
   @Override public int flags() { return cpu.getStatus(); }
   @Override public long cycles() { return cpu.getCycles(); }
   @Override public int peek(int address) { return cpu.peek(address); }

   /** Watches and the memory inspector use the CPU bus. History compares physical RAM
    * separately so a mapping change does not appear to rewrite it. */
   @Override public byte[] memory() {
      if(visible == null) {
         visible = new byte[65536];
         for(int address = 0; address < visible.length; address++) visible[address] = (byte)peek(address);
      }
      return visible;
   }

   @Override public byte[] historyMemory() { return cpu.getMemory(); }

   @Override public BufferedImage display() {
      return copyImage(cpu.displayImage());
   }

   protected static BufferedImage copyImage(BufferedImage source) {
      return new BufferedImage(source.getColorModel(), source.copyData(null), false, null);
   }

   protected final int[] orderedSamples() {
      int[] ordered = new int[samples.length];
      System.arraycopy(samples, cursor, ordered, 0, samples.length - cursor);
      System.arraycopy(samples, 0, ordered, samples.length - cursor, cursor);
      return ordered;
   }
}
