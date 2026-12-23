package kickc.debugger.c64;

import kickc.debugger.DebugTarget;
import kickc.debugger.LocalTarget;
import kickc.debugger.Rt6502Target;

import kickc.runtime.c64.C64Audio;
import kickc.runtime.c64.C64Roms;
import kickc.runtime.c64.C64VicII;
import kickc.runtime.c64.InProcessC64Runtime;
import kickc.runtime.PrgLoader;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Debug a PRG in a booted PAL machine. A checkpoint includes the raster and SID sample window. */
final class C64Target implements LocalTarget {
   private final InProcessC64Runtime cpu;
   private final InProcessC64Runtime entryState;
   private final int returnPc;
   private final int[] samples = new int[1024];
   private final C64Audio.Controls playback;
   private C64Audio sound;
   private int cursor;
   private byte[] visible;

   C64Target(Path program, Integer entry, C64Roms roms, C64Audio.Controls playback) throws IOException {
      this.playback = playback;
      byte[] prg = Files.readAllBytes(program);
      byte[] image = new byte[65536];
      var loaded = PrgLoader.loadToMemory(prg, image);
      Integer sys = Rt6502Target.basicSys(loaded, image);
      int destination = entry != null ? entry : sys != null ? sys : loaded.startAddress();
      cpu = new InProcessC64Runtime(roms);
      // Let the ROM execute KickAssembler's BASIC stub. For raw PRGs type SYS instead.
      cpu.autostart(prg, entry == null && sys != null ? null : Integer.valueOf(destination));
      long limit = cpu.getCycles() + 100L * C64VicII.CYCLES_PER_FRAME;
      while(pc() != destination) {
         if(cycles() >= limit)
            throw new IOException("BASIC did not reach $%04X. Check the PRG and SYS address.".formatted(destination));
         cpu.step();
      }
      entryState = cpu.fork();
      returnPc = ((peek(0x100 | ((sp() + 1) & 255)) | peek(0x100 | ((sp() + 2) & 255)) << 8) + 1) & 65535;
      connect();
   }

   private C64Target(C64Target source) {
      playback = null;
      entryState = source.entryState;
      returnPc = source.returnPc;
      cpu = source.cpu.fork();
      copySamples(source);
      connect();
   }

   private void connect() {
      cpu.sid().audio(value -> {
         samples[cursor] = value;
         cursor = (cursor + 1) % samples.length;
         if(sound != null) sound.accept(value);
      });
   }

   @Override public void setRunning(boolean running) {
      if(running && playback != null && sound == null) {
         sound = new C64Audio(playback);
      } else if(!running && sound != null) {
         sound.discard();
         sound = null;
      }
   }

   private void copySamples(C64Target source) {
      System.arraycopy(source.samples, 0, samples, 0, samples.length);
      cursor = source.cursor;
   }

   @Override public C64Target fork() { return new C64Target(this); }

   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof C64Target other) || other.entryState != entryState)
         throw new IllegalArgumentException("Expected a checkpoint of this program");
      cpu.restore(other.cpu);
      copySamples(other);
      visible = null;
   }

   @Override public void reset() {
      cpu.restore(entryState);
      Arrays.fill(samples, 0);
      cursor = 0;
      visible = null;
   }

   void key(int column, int row, boolean pressed) {
      cpu.setKey(column, row, pressed);
      visible = null;
   }

   void restoreKey(boolean pressed) { cpu.setRestorePressed(pressed); }

   @Override public Step step() {
      visible = null;
      // Split hardware entry from the first instruction so handler breakpoints work.
      if(cpu.servicePendingInterrupts()) return Step.CALL;
      int opcode = peek(pc());
      cpu.step();
      if(opcode == 0x60 && sp() == ((entryState.getStackPointer() + 2) & 255) && pc() == returnPc)
         return new Step(Flow.RETURN, "Program returned to BASIC");
      return switch(opcode) {
         case 0x00, 0x20 -> Step.CALL;   // BRK or JSR
         case 0x40, 0x60 -> Step.RETURN; // RTI or RTS
         default -> Step.NORMAL;
      };
   }

   @Override public String entryDescription() { return "C64 SYS $%04X".formatted(entryState.getProgramCounter()); }
   @Override public int pc() { return cpu.getProgramCounter(); }
   @Override public int a() { return cpu.getAccumulator(); }
   @Override public int x() { return cpu.getX(); }
   @Override public int y() { return cpu.getY(); }
   @Override public int sp() { return cpu.getStackPointer(); }
   @Override public int flags() { return cpu.getStatus(); }
   @Override public long cycles() { return cpu.getCycles(); }
   @Override public int peek(int address) { return cpu.peek(address); }
   @Override public byte[] historyMemory() { return cpu.getMemory(); }

   @Override public byte[] memory() {
      if(visible == null) {
         visible = cpu.getMemory().clone();
         visible[0] = (byte)peek(0);
         visible[1] = (byte)peek(1);
         for(int i = 0xa000; i <= 0xffff; i++) visible[i] = (byte)peek(i);
      }
      return visible;
   }

   @Override public BufferedImage display() {
      BufferedImage source = cpu.vic().image();
      return new BufferedImage(source.getColorModel(), source.copyData(null), false, null);
   }

   @Override public C64Snapshot devices() {
      int[] ordered = new int[samples.length];
      System.arraycopy(samples, cursor, ordered, 0, samples.length - cursor);
      System.arraycopy(samples, 0, ordered, samples.length - cursor, cursor);
      return C64Snapshot.capture(cpu, ordered);
   }
}
