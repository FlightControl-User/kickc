package kickc.ic;

import java.util.function.IntUnaryOperator;

/**
 * Decode Z80 instructions from a side-effect-free view of the CPU address space.
 * The decoder also handles redundant prefixes, index halves and indexed CB copies.
 * @see <a href="https://www.zilog.com/docs/z80/um0080.pdf">Z80 CPU User Manual, instruction set</a>
 */
public final class Z80Disassembler {
   public record Instruction(String text, int length) {}
   public enum Flow { OTHER, CALL, RETURN }

   private static final String[] REG = {"b", "c", "d", "e", "h", "l", "(hl)", "a"};
   private static final String[] PAIR = {"bc", "de", "hl", "sp"};
   private static final String[] CONDITION = {"nz", "z", "nc", "c", "po", "pe", "p", "m"};
   private static final int[] FLAG = {0x40, 0x01, 0x04, 0x80};
   private static final String[] ALU = {"add a,", "adc a,", "sub ", "sbc a,", "and ", "xor ", "or ", "cp "};
   private static final String[] ACCUMULATOR = {"rlca", "rrca", "rla", "rra", "daa", "cpl", "scf", "ccf"};
   private static final String[] SHIFT = {"rlc", "rrc", "rl", "rr", "sla", "sra", "sll", "srl"};
   private static final String[] BIT = {"", "bit ", "res ", "set "};
   private static final String[] SPECIAL = {"ld i,a", "ld r,a", "ld a,i", "ld a,r", "rrd", "rld", "nop", "nop"};
   private static final int[] IM = {0, 0, 1, 2, 0, 0, 1, 2};
   private static final String[][] BLOCK = {
         {"ldi", "cpi", "ini", "outi"}, {"ldd", "cpd", "ind", "outd"},
         {"ldir", "cpir", "inir", "otir"}, {"lddr", "cpdr", "indr", "otdr"}
   };

   private final int pc;
   private final IntUnaryOperator peek;
   private int length;
   private String index;

   private Z80Disassembler(int pc, IntUnaryOperator peek) {
      this.pc = pc;
      this.peek = peek;
   }

   public static Instruction decode(int pc, IntUnaryOperator peek) {
      var cursor = new Z80Disassembler(pc, peek);
      int opcode = cursor.opcode();
      if(opcode < 0) return new Instruction(".byte " + hex(peek.applyAsInt(pc & 0xffff) & 255), 1);
      String text = switch(opcode) {
         case 0xcb -> cursor.bits();
         case 0xed -> cursor.extended();
         default -> cursor.base(opcode);
      };
      return new Instruction(text, cursor.length);
   }

   /** Classify only taken calls and returns, using F before execution. No operand formatting. */
   public static Flow flow(int pc, int flags, IntUnaryOperator peek) {
      var cursor = new Z80Disassembler(pc, peek);
      int op = cursor.opcode();
      if(op < 0) return Flow.OTHER;
      if(op == 0xed) return (cursor.next() & 0xc7) == 0x45 ? Flow.RETURN : Flow.OTHER;
      if(op == 0xcd || (op & 0xc7) == 0xc7) return Flow.CALL; // CALL nn or RST
      if(op == 0xc9) return Flow.RETURN;
      if((op & 0xc3) == 0xc0) { // RET cc or CALL cc,nn
         boolean set = (flags & FLAG[(op >>> 4) & 3]) != 0;
         if(set == ((op & 8) != 0)) return (op & 4) == 0 ? Flow.RETURN : Flow.CALL;
      }
      return Flow.OTHER;
   }

   /** The last DD or FD wins. An address space full of prefixes has no opcode. */
   private int opcode() {
      while(length < 65536) {
         int op = next();
         if(op == 0xdd) index = "ix";
         else if(op == 0xfd) index = "iy";
         else return op;
      }
      return -1;
   }

   private int next() { return peek.applyAsInt((pc + length++) & 0xffff) & 255; }
   private static String hex(int value) { return "$%02X".formatted(value); }
   private static String address(int value) { return "$%04X".formatted(value & 0xffff); }
   private String word() { return address(next() | next() << 8); }

   private String relative() {
      int delta = (byte)next();
      return address(pc + length + delta);
   }

   private String indirect() {
      if(index == null) return "(hl)";
      int delta = (byte)next();
      return "(" + index + (delta < 0 ? "-" : "+") + hex(Math.abs(delta)) + ")";
   }

   private String pair(int p) { return p == 2 && index != null ? index : PAIR[p]; }
   private String stack(int p) { return p == 3 ? "af" : pair(p); }

   private String reg(int n) {
      if(n == 6) return indirect();
      if(index != null && (n == 4 || n == 5)) return index + REG[n];
      return REG[n];
   }

   private static String load(boolean read, String destination, String source) {
      return "ld " + (read ? destination + "," + source : source + "," + destination);
   }

   private String base(int op) {
      int y = op >> 3 & 7, z = op & 7, p = y >> 1;
      boolean odd = (y & 1) != 0;
      if(op < 0x40) return switch(z) {
         case 0 -> switch(y) {
            case 0 -> "nop";
            case 1 -> "ex af,af'";
            case 2 -> "djnz " + relative();
            case 3 -> "jr " + relative();
            default -> "jr " + CONDITION[y - 4] + "," + relative();
         };
         case 1 -> odd ? "add " + pair(2) + "," + pair(p) : "ld " + pair(p) + "," + word();
         case 2 -> load(odd, p == 2 ? pair(2) : "a", "(" + (p < 2 ? PAIR[p] : word()) + ")");
         case 3 -> (odd ? "dec " : "inc ") + pair(p);
         case 4 -> "inc " + reg(y);
         case 5 -> "dec " + reg(y);
         case 6 -> "ld " + reg(y) + "," + hex(next());
         default -> ACCUMULATOR[y];
      };
      if(op < 0x80) {
         if(op == 0x76) return "halt";
         // LD H,(IX+d) and LD (IY+d),L still access ordinary H and L.
         return "ld " + (z == 6 ? REG[y] : reg(y)) + "," + (y == 6 ? REG[z] : reg(z));
      }
      if(op < 0xc0) return ALU[y] + reg(z);
      return switch(z) {
         case 0 -> "ret " + CONDITION[y];
         case 1 -> !odd ? "pop " + stack(p) : switch(p) {
            case 0 -> "ret";
            case 1 -> "exx";
            case 2 -> "jp (" + pair(2) + ")";
            default -> "ld sp," + pair(2);
         };
         case 2 -> "jp " + CONDITION[y] + "," + word();
         case 3 -> switch(y) {
            case 0 -> "jp " + word();
            case 2 -> "out (" + hex(next()) + "),a";
            case 3 -> "in a,(" + hex(next()) + ")";
            case 4 -> "ex (sp)," + pair(2);
            case 5 -> "ex de,hl";
            case 6 -> "di";
            default -> "ei";
         };
         case 4 -> "call " + CONDITION[y] + "," + word();
         case 5 -> odd ? "call " + word() : "push " + stack(p);
         case 6 -> ALU[y] + hex(next());
         default -> "rst " + hex(y << 3);
      };
   }

   private String bits() {
      String memory = index == null ? null : indirect();
      int op = next(), group = op >>> 6, y = op >> 3 & 7, z = op & 7;
      String operation = group == 0 ? SHIFT[y] + " " : BIT[group] + y + ",";
      if(memory == null) return operation + REG[z];
      return operation + memory + (group == 1 || z == 6 ? "" : "," + REG[z]);
   }

   /** ED uses the regular register file even after an index prefix. */
   private String extended() {
      int op = next(), y = op >> 3 & 7, z = op & 7;
      if((op & 0xe4) == 0xa0) return BLOCK[y - 4][z];
      if((op & 0xc0) != 0x40) return "nop";
      boolean odd = (y & 1) != 0;
      String pair = PAIR[y >> 1];
      return switch(z) {
         case 0 -> y == 6 ? "in (c)" : "in " + REG[y] + ",(c)";
         case 1 -> "out (c)," + (y == 6 ? "0" : REG[y]);
         case 2 -> (odd ? "adc hl," : "sbc hl,") + pair;
         case 3 -> load(odd, pair, "(" + word() + ")");
         case 4 -> "neg";
         case 5 -> op == 0x4d ? "reti" : "retn";
         case 6 -> "im " + IM[y];
         default -> SPECIAL[y];
      };
   }
}
