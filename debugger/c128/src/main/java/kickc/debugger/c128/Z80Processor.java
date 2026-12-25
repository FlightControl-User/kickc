package kickc.debugger.c128;

import kickc.debugger.DebugProcessor;
import kickc.debugger.DebugState;
import kickc.debugger.Disassembler;
import kickc.ic.Z80;
import kickc.ic.Z80Disassembler;

import java.util.List;

/** Register values retained by stopped states and history, independent of the live Z80. */
record Z80Processor(int pc, int sp, int af, int bc, int de, int hl, int ix, int iy,
                    int af2, int bc2, int de2, int hl2, int i, int r, int im,
                    boolean iff1, boolean iff2, boolean halted) implements DebugProcessor {
   private static final List<String> NAMES = List.of(
         "PC", "SP", "AF", "BC", "DE", "HL", "IX", "IY", "AF2", "BC2", "DE2", "HL2",
         "A", "F", "B", "C", "D", "E", "H", "L", "I", "R", "IM", "IFF1", "IFF2", "HALT");

   Z80Processor(Z80 cpu) {
      this(cpu.pc(), cpu.sp(), cpu.af(), cpu.bc(), cpu.de(), cpu.hl(), cpu.ix(), cpu.iy(),
            cpu.af2(), cpu.bc2(), cpu.de2(), cpu.hl2(), cpu.i(), cpu.r(), cpu.im(),
            cpu.iff1(), cpu.iff2(), cpu.halted());
   }

   @Override public String flagNames() { return "SZYHXPNC"; }

   @Override public String flagDescription() {
      return "Sign, zero, bit 5, half carry, bit 3, parity/overflow, subtract, carry.";
   }

   @Override public List<Register> registers(DebugState state) {
      return NAMES.stream().map(name -> register(state, name)).toList();
   }

   @Override public Register register(DebugState state, String name) {
      int value = switch(name) {
         case "PC" -> pc;
         case "SP" -> sp;
         case "AF" -> af;
         case "BC" -> bc;
         case "DE" -> de;
         case "HL" -> hl;
         case "IX" -> ix;
         case "IY" -> iy;
         case "AF2" -> af2;
         case "BC2" -> bc2;
         case "DE2" -> de2;
         case "HL2" -> hl2;
         case "A" -> af >>> 8;
         case "F" -> af & 255;
         case "B" -> bc >>> 8;
         case "C" -> bc & 255;
         case "D" -> de >>> 8;
         case "E" -> de & 255;
         case "H" -> hl >>> 8;
         case "L" -> hl & 255;
         case "I" -> i;
         case "R" -> r;
         case "IM" -> im;
         case "IFF1" -> iff1 ? 1 : 0;
         case "IFF2" -> iff2 ? 1 : 0;
         case "HALT" -> halted ? 1 : 0;
         default -> throw new IllegalArgumentException("Unknown register");
      };
      boolean word = switch(name) {
         case "PC", "SP", "AF", "BC", "DE", "HL", "IX", "IY", "AF2", "BC2", "DE2", "HL2" -> true;
         default -> false;
      };
      return new Register(name, value, word);
   }

   @Override public Disassembler.Instruction decode(DebugState state, int pc) {
      var instruction = Z80Disassembler.decode(pc, state::peek);
      return new Disassembler.Instruction(instruction.length(), instruction.text());
   }
}
