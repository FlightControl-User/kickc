package kickc.debugger;

import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.PrgLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BiConsumer;

/** Return address and stack depth of the firmware SYS call that entered a PRG. */
public record BasicSysCall(int returnPc, int returnSp) {
   public static BasicSysCall enter(InProcess6502Runtime cpu, BiConsumer<byte[], Integer> autostart,
                                    Path program, Integer entry, int basicStart, long cycleBudget) throws IOException {
      byte[] prg = Files.readAllBytes(program);
      byte[] image = new byte[65536];
      var loaded = PrgLoader.loadToMemory(prg, image);
      Integer sys = Rt6502Target.basicSys(loaded, image, basicStart);
      int destination = entry != null ? entry : sys != null ? sys : loaded.startAddress();
      // RUN lets BASIC interpret the upstart. For a raw PRG or explicit entry, type SYS.
      autostart.accept(prg, entry == null && sys != null ? null : Integer.valueOf(destination));
      long limit = cpu.getCycles() + cycleBudget;
      while(cpu.getProgramCounter() != destination) {
         if(cpu.getCycles() >= limit)
            throw new IOException("BASIC did not reach $%04X. Check the PRG and SYS address.".formatted(destination));
         cpu.step();
      }
      int sp = cpu.getStackPointer();
      int lo = cpu.peek(0x100 | ((sp + 1) & 255));
      int hi = cpu.peek(0x100 | ((sp + 2) & 255));
      return new BasicSysCall(((lo | hi << 8) + 1) & 65535, (sp + 2) & 255);
   }

   /** Interrupt entry is a separate step, so the first handler instruction can have a breakpoint. */
   public DebugTarget.Step step(InProcess6502Runtime cpu) {
      return step(cpu, this);
   }

   /** Step firmware without treating any RTS as the end of a SYS invocation. */
   public static DebugTarget.Step stepFirmware(InProcess6502Runtime cpu) {
      return step(cpu, null);
   }

   private static DebugTarget.Step step(InProcess6502Runtime cpu, BasicSysCall call) {
      if(cpu.servicePendingInterrupts()) return DebugTarget.Step.CALL;
      int opcode = cpu.peek(cpu.getProgramCounter());
      cpu.step();
      if(call != null && opcode == 0x60 && cpu.getStackPointer() == call.returnSp && cpu.getProgramCounter() == call.returnPc)
         return new DebugTarget.Step(DebugTarget.Flow.RETURN, "Program returned to BASIC");
      return switch(opcode) {
         case 0x00, 0x20 -> DebugTarget.Step.CALL;
         case 0x40, 0x60 -> DebugTarget.Step.RETURN;
         default -> DebugTarget.Step.NORMAL;
      };
   }
}
