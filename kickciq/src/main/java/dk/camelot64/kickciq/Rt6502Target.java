package dk.camelot64.kickciq;

import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import dk.camelot64.kickc.runtime.PrgLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** KickC's normal RT. An explicit entry wins, followed by BASIC SYS, then the PRG load address. */
public final class Rt6502Target implements LocalTarget {
   private static final int JSR = 0x20;
   private static final int RTS = 0x60;
   private static final int BRK = 0x00;
   private final byte[] image;
   private final Integer entryOverride;
   private InProcess6502Runtime cpu;
   private String entryDescription;
   private long cycleOffset;

   public Rt6502Target(Path prg, Integer entryOverride) throws IOException {
      if(entryOverride != null && (entryOverride < 0 || entryOverride > 0xffff))
         throw new IllegalArgumentException("Entry address must be in $0000–$FFFF");
      this.entryOverride = entryOverride;
      image = Files.readAllBytes(prg);
      reset();
   }

   private Rt6502Target(Rt6502Target original) {
      image = original.image;
      entryOverride = original.entryOverride;
      entryDescription = original.entryDescription;
      cpu = new InProcess6502Runtime();
      restore(original);
   }

   @Override public Rt6502Target fork() {
      return new Rt6502Target(this);
   }

   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof Rt6502Target other) || other.image != image)
         throw new IllegalArgumentException("Expected a checkpoint of this program");
      if(saved == this) return;
      // resetTo clears the CPU cycle count. Rebase the virtual clock and
      // restore the private cursor, keyboard queue and STOP state as well.
      cpu.resetTo(saved.pc());
      cpu.copyKernalStateFrom(other.cpu);
      cycleOffset = saved.cycles();
      System.arraycopy(saved.memory(), 0, cpu.getMemory(), 0, 65536);
      cpu.setAccumulator(saved.a());
      cpu.setX(saved.x());
      cpu.setY(saved.y());
      cpu.setStatus(saved.flags());
      cpu.setStackPointer(saved.sp());
   }

   @Override
   public void reset() {
      cycleOffset = 0;
      cpu = new InProcess6502Runtime();
      var loaded = PrgLoader.loadToMemory(image, cpu.getMemory());
      if(entryOverride != null) {
         cpu.resetTo(entryOverride);
         entryDescription = "Custom entry $%04X".formatted(entryOverride);
      } else if(!startBasicSys(loaded)) {
         cpu.resetTo(loaded.startAddress());
         entryDescription = "PRG entry $%04X".formatted(loaded.startAddress());
      }
      cpu.enableCbmKernal();
   }

   public void enqueueKey(int petscii) { cpu.enqueueKey(petscii); }
   public void setStopPressed(boolean pressed) { cpu.setStopPressed(pressed); }
   @Override public boolean waitingForInput() { return cpu.isWaitingForInput(); }
   @Override public java.util.function.IntFunction<String> entryNames() { return InProcess6502Runtime::kernalEntryName; }
   @Override public java.awt.image.BufferedImage display() {
      return dk.camelot64.kickc.runtime.C64ScreenViewer.renderScreenBitmap(memory());
   }

   public String entryDescription() {
      return entryDescription;
   }

   /** Recognize KickAssembler's one-line BasicUpstart stub without running a BASIC interpreter. */
   private boolean startBasicSys(PrgLoader.LoadedPrg loaded) {
      byte[] ram = memory();
      Integer entry = basicSys(loaded, ram);
      if(entry == null) return false;
      int next = (ram[0x0801] & 0xff) | ((ram[0x0802] & 0xff) << 8);
      cpu.resetTo(entry);
      cpu.setStackPointer(0xfd);
      ram[0x01fe] = (byte) (next - 1);
      ram[0x01ff] = (byte) ((next - 1) >>> 8);
      entryDescription = "BASIC SYS $%04X".formatted(entry);
      return true;
   }

   static Integer basicSys(PrgLoader.LoadedPrg loaded, byte[] ram) {
      if(loaded.startAddress() != 0x0801) return null;
      int next = (ram[0x0801] & 0xff) | ((ram[0x0802] & 0xff) << 8);
      if(next < 0x0808 || next + 2 > loaded.endAddress()) return null;
      if(ram[next - 1] != 0 || ram[next] != 0 || ram[next + 1] != 0) return null;
      int pos = 0x0805;
      while(ram[pos] == ' ') pos++;
      if((ram[pos++] & 0xff) != 0x9e) return null;
      while(ram[pos] == ' ') pos++;
      int entry = 0;
      while(ram[pos] >= '0' && ram[pos] <= '9') {
         entry = entry * 10 + ram[pos++] - '0';
         if(entry > loaded.endAddress()) return null;
      }
      while(ram[pos] == ' ') pos++;
      return pos == next - 1 && entry >= next + 2 ? entry : null;
   }

   @Override
   public Step step() {
      // A KERNAL entry is a synthetic RTS regardless of the underlying RAM byte.
      int opcode = cpu.isKernalEntry() ? RTS : memory()[pc()] & 0xff;
      // The raw step API vectors on BRK. Keep RT's checked path for both stop
      // instructions and avoid constructing a timeout result on every other step.
      if(opcode == BRK || opcode == RTS) {
         var result = cpu.runUntilStop(1);
          if(result.stopReason() == InProcess6502Runtime.StopReason.WAITING_FOR_INPUT) return Step.NORMAL;
         if(result.returnedByRts())
            return new Step(Flow.RETURN, "Program returned (RTS)");
         if(result.stopReason() == InProcess6502Runtime.StopReason.BRK)
            return new Step(Flow.NORMAL, "Program stopped (BRK)");
         return Step.RETURN;
      }
      cpu.step();
      return opcode == JSR ? Step.CALL : Step.NORMAL;
   }

   @Override public int pc() { return cpu.getProgramCounter(); }
   @Override public int a() { return cpu.getAccumulator(); }
   @Override public int x() { return cpu.getX(); }
   @Override public int y() { return cpu.getY(); }
   @Override public int sp() { return cpu.getStackPointer(); }
   @Override public int flags() { return cpu.getStatus(); }
   @Override public long cycles() { return cycleOffset + cpu.getCycles(); }
   @Override public byte[] memory() { return cpu.getMemory(); }
}
