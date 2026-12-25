package kickc.ic.cpu;

import kickc.cpu.Cpu65xx;
import kickc.cpu.cpus.Cpu6502Illegal;

import static kickc.cpu.CpuAddressingMode.*;

/** NMOS encodings found in both computer and drive code, including timing NOPs.
 * Keep the alternate byte encodings local to emulation.
 * @see <a href="https://www.masswerk.at/6502/6502_instruction_set.html">6502 instruction set</a>
 */
public final class Mos6502XInstructions extends Cpu65xx {
   public Mos6502XInstructions(String id) {
      super(id, Cpu6502Illegal.INSTANCE, false);
      for(int code : new int[]{0x1a, 0x3a, 0x5a, 0x7a, 0xda, 0xfa})
         addOpcode(code, "nop", NON, 2, "");
      for(int code : new int[]{0x80, 0x82, 0x89, 0xc2, 0xe2})
         addOpcode(code, "nop", IMM, 2, "");
      for(int code : new int[]{0x04, 0x44, 0x64})
         addOpcode(code, "nop", ZP, 3, "");
      for(int code : new int[]{0x14, 0x34, 0x54, 0x74, 0xd4, 0xf4})
         addOpcode(code, "nop", ZPX, 4, "");
      addOpcode(0x0c, "nop", ABS, 4, "");
      for(int code : new int[]{0x1c, 0x3c, 0x5c, 0x7c, 0xdc, 0xfc})
         addOpcode(code, "nop", ABX, 4.5, "");
      addOpcode(0xeb, "sbc", IMM, 2, "Acvnz");
   }
}
