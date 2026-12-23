package dk.camelot64.kickciq;

import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Illegal;

/** Decode RAM directly, including programs built without source maps. */
final class Disassembler {
   private static final CpuOpcode[] TABLE = new CpuOpcode[256];

   static {
      for(CpuOpcode op : Cpu6502Illegal.INSTANCE.getAllOpcodes())
         if(op.getOpcode().length == 1) TABLE[op.getOpcode()[0] & 255] = op;
   }

   static CpuOpcode opcode(int code) {
      return TABLE[code & 255];
   }

   static String hex(int address) {
      return String.format("$%04X", address & 65535);
   }

   static int length(byte[] ram, int pc) {
      CpuOpcode op = opcode(ram[pc]);
      return op == null ? 1 : op.getBytes();
   }

   static String decode(byte[] ram, int pc) {
      CpuOpcode op = opcode(ram[pc]);
      if(op == null) return String.format(".byte $%02X", ram[pc]);
      int lo = ram[(pc + 1) & 65535] & 255;
      int hi = ram[(pc + 2) & 65535] & 255;
      String operand = op.getBytes() == 3 ? hex(lo + (hi << 8)) : String.format("$%02X", lo);
      if(op.getAddressingMode() == CpuAddressingMode.REL) operand = hex(pc + 2 + (byte)lo);
      return op.getAsm(operand, null, null);
   }
}
