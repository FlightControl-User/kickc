package kickc.debugger;

import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.PrgLoader;
import kickc.runtime.RuntimeCpu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** KickC's normal RT. An explicit entry wins, followed by BASIC SYS, then the PRG load address. */
public final class Rt6502Target implements LocalTarget {
   private static final int RTS = 0x60;
   private static final int BRK = 0x00;
   private final byte[] image;
   private final Integer entryOverride;
   private InProcess6502Runtime cpu;
   private String entryDescription;
   private final RuntimeCpu type;

   public Rt6502Target(Path prg, Integer entryOverride) throws IOException {
      this(prg, entryOverride, RuntimeCpu.defaultCpu());
   }

   public Rt6502Target(Path prg, Integer entryOverride, RuntimeCpu type) throws IOException {
      if(entryOverride != null && (entryOverride < 0 || entryOverride > 0xffff))
         throw new IllegalArgumentException("Entry address must be in $0000–$FFFF");
      this.type = type;
      this.entryOverride = entryOverride;
      image = Files.readAllBytes(prg);
      reset();
   }

   private Rt6502Target(Rt6502Target original) {
      type = original.type;
      image = original.image;
      entryOverride = original.entryOverride;
      entryDescription = original.entryDescription;
      cpu = new InProcess6502Runtime(type);
      restore(original);
   }

   @Override public Rt6502Target fork() {
      return new Rt6502Target(this);
   }

   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof Rt6502Target other) || other.image != image)
         throw new IllegalArgumentException("Expected a checkpoint of this program");
      if(saved != this) cpu.copyCpuStateFrom(other.cpu);
   }

   @Override
   public void reset() {
      cpu = new InProcess6502Runtime(type);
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
      return kickc.runtime.C64ScreenViewer.renderScreenBitmap(memory());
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

   public static Integer basicSys(PrgLoader.LoadedPrg loaded, byte[] ram) {
      return basicSys(loaded, ram, 0x0801);
   }

   /** PET BASIC starts at $0401. The original 2001 PRG includes a leading zero at $0400. */
   public static Integer basicSys(PrgLoader.LoadedPrg loaded, byte[] ram, int start) {
      if(loaded.startAddress() != start && !(start == 0x0401 && loaded.startAddress() == 0x0400 && ram[0x0400] == 0))
         return null;
      if(start + 9 > loaded.endAddress()) return null;
      int next = (ram[start] & 0xff) | ((ram[start + 1] & 0xff) << 8);
      if(next < start + 7 || next + 2 > loaded.endAddress()) return null;
      if(ram[next - 1] != 0 || ram[next] != 0 || ram[next + 1] != 0) return null;
      int pos = start + 4;
      // A CBM-II program first POKEs its bank switch into system RAM.
      if(start == 3) {
         while(pos < next - 1 && (ram[pos] & 255) == 0x97) {
            while(pos < next - 1 && ram[pos] != ':') pos++;
            if(pos == next - 1) return null;
            pos++;
         }
      }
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
      var instruction = type.decode(pc(), this::peek);
      cpu.step();
      return switch(instruction.getMnemonic()) {
         case "jsr", "bsr", "lbsr" -> Step.CALL;
         case "rtn" -> Step.RETURN;
         default -> Step.NORMAL;
      };
   }

   @Override public int pc() { return cpu.getProgramCounter(); }
   @Override public int a() { return cpu.getAccumulator(); }
   @Override public int x() { return cpu.getX(); }
   @Override public int y() { return cpu.getY(); }
   @Override public int z() { return cpu.getZ(); }
   @Override public RuntimeCpu cpu() { return type; }
   @Override public int sp() { return cpu.getStackPointer(); }
   @Override public int flags() { return cpu.getStatus(); }
   @Override public long cycles() { return cpu.getCycles(); }
   @Override public byte[] memory() { return cpu.getMemory(); }
}
