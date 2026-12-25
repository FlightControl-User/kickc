package kickc.runtime.pet;

import java.util.StringJoiner;
import java.util.function.IntUnaryOperator;

/** Decodes documented MC6809 instructions using side-effect-free bus reads. */
public final class Mc6809Disassembler {
   public record Instruction(String text, int length, boolean call, boolean returns) {}
   public enum Flow { NORMAL, CALL, RETURN }

   private static final String[] BRANCH = {
         "bra", "brn", "bhi", "bls", "bcc", "bcs", "bne", "beq",
         "bvc", "bvs", "bpl", "bmi", "bge", "blt", "bgt", "ble"};
   private static final String[] UNARY = {
         "neg", null, null, "com", "lsr", null, "ror", "asr",
         "asl", "rol", "dec", null, "inc", "tst", "jmp", "clr"};
   private static final String[] GROUP_A = {
         "suba", "cmpa", "sbca", "subd", "anda", "bita", "lda", "sta",
         "eora", "adca", "ora", "adda", "cmpx", "jsr", "ldx", "stx"};
   private static final String[] GROUP_B = {
         "subb", "cmpb", "sbcb", "addd", "andb", "bitb", "ldb", "stb",
         "eorb", "adcb", "orb", "addb", "ldd", "std", "ldu", "stu"};
   private static final String[] REGISTERS = {
         "d", "x", "y", "u", "s", "pc", null, null, "a", "b", "cc", "dp", null, null, null, null};
   private static final String[] STACK = {"cc", "a", "b", "dp", "x", "y", "u", "pc"};

   private final int start;
   private final IntUnaryOperator peek;
   private int length;

   private Mc6809Disassembler(int pc, IntUnaryOperator peek) {
      this.start = pc;
      this.peek = peek;
   }

   public static Instruction decode(int pc, IntUnaryOperator peek) {
      var cursor = new Mc6809Disassembler(pc, peek);
      int first = cursor.next();
      String text = cursor.instruction(first);
      // An unknown opcode or postbyte can be data. Resume decoding at the next byte.
      if(text == null) return new Instruction(".byte " + hexByte(first), 1, false, false);
      Flow flow = classify(first, pc, peek);
      return new Instruction(text, cursor.length, flow == Flow.CALL, flow == Flow.RETURN);
   }

   /** The debugger can track call depth without formatting an instruction on every step. */
   public static Flow flow(int pc, IntUnaryOperator peek) {
      return classify(peek.applyAsInt(pc & 0xffff) & 255, pc, peek);
   }

   private static Flow classify(int first, int pc, IntUnaryOperator peek) {
      return switch(first) {
         case 0x17, 0x3f, 0x8d, 0x9d, 0xbd -> Flow.CALL; // LBSR, SWI, BSR, JSR
         case 0xad -> validIndex(peek.applyAsInt((pc + 1) & 0xffff) & 255) ? Flow.CALL : Flow.NORMAL;
         case 0x10, 0x11 -> (peek.applyAsInt((pc + 1) & 0xffff) & 255) == 0x3f ? Flow.CALL : Flow.NORMAL;
         case 0x39, 0x3b -> Flow.RETURN;
         case 0x35, 0x37 -> (peek.applyAsInt((pc + 1) & 0xffff) & 0x80) != 0 ? Flow.RETURN : Flow.NORMAL;
         default -> Flow.NORMAL;
      };
   }

   private int next() { return peek.applyAsInt((start + length++) & 0xffff) & 255; }
   private int word() { return next() << 8 | next(); }
   private static String hexByte(int n) { return "$%02X".formatted(n); }
   private static String address(int n) { return "$%04X".formatted(n & 0xffff); }

   private String relative(boolean wide) {
      int displacement = wide ? (short)word() : (byte)next();
      return address(start + length + displacement);
   }

   private String instruction(int first) {
      int op = first == 0x10 || first == 0x11 ? first << 8 | next() : first;
      if(op >= 0x20 && op <= 0x2f) return BRANCH[op & 15] + " " + relative(false);
      if(op >= 0x1021 && op <= 0x102f) return "l" + BRANCH[op & 15] + " " + relative(true);
      if(op < 0x10 || op >= 0x40 && op < 0x80) return unary(op);
      if(op == 0x8d) return "bsr " + relative(false);
      if((op & 0x80) != 0) return arithmetic(op);
      return switch(op) {
         case 0x12 -> "nop";
         case 0x13 -> "sync";
         case 0x16 -> "lbra " + relative(true);
         case 0x17 -> "lbsr " + relative(true);
         case 0x19 -> "daa";
         case 0x1a -> "orcc #" + hexByte(next());
         case 0x1c -> "andcc #" + hexByte(next());
         case 0x1d -> "sex";
         case 0x1e, 0x1f -> transfer(op);
         case 0x30 -> indexed("leax");
         case 0x31 -> indexed("leay");
         case 0x32 -> indexed("leas");
         case 0x33 -> indexed("leau");
         case 0x34, 0x35, 0x36, 0x37 -> stack(op);
         case 0x39 -> "rts";
         case 0x3a -> "abx";
         case 0x3b -> "rti";
         case 0x3c -> "cwai #" + hexByte(next());
         case 0x3d -> "mul";
         case 0x3f -> "swi";
         case 0x103f -> "swi2";
         case 0x113f -> "swi3";
         default -> null;
      };
   }

   private String unary(int op) {
      String mnemonic = UNARY[op & 15];
      if(mnemonic == null) return null;
      return switch(op >> 4) {
         case 0 -> mnemonic + " <" + hexByte(next());
         case 4 -> op == 0x4e ? null : mnemonic + "a";
         case 5 -> op == 0x5e ? null : mnemonic + "b";
         case 6 -> indexed(mnemonic);
         default -> mnemonic + " " + address(word());
      };
   }

   private String arithmetic(int op) {
      // The four columns of each opcode group differ only in addressing mode (bits 4 and 5).
      int column = op >> 4 & 3;
      int low = op & 15;
      String mnemonic = op < 0x100 ? ((op & 0x40) == 0 ? GROUP_A : GROUP_B)[low] : switch(op & ~0x30) {
         case 0x1083 -> "cmpd";
         case 0x108c -> "cmpy";
         case 0x108e -> "ldy";
         case 0x108f -> "sty";
         case 0x10ce -> "lds";
         case 0x10cf -> "sts";
         case 0x1183 -> "cmpu";
         case 0x118c -> "cmps";
         default -> null;
      };
      if(mnemonic == null) return null;
      return switch(column) {
         case 0 -> switch(low) {
            case 7, 13, 15 -> null; // No immediate stores.
            case 3, 12, 14 -> mnemonic + " #" + address(word());
            default -> mnemonic + " #" + hexByte(next());
         };
         case 1 -> mnemonic + " <" + hexByte(next());
         case 2 -> indexed(mnemonic);
         default -> mnemonic + " " + address(word());
      };
   }

   private String transfer(int op) {
      int post = next();
      String src = REGISTERS[post >> 4];
      String dst = REGISTERS[post & 15];
      if(src == null || dst == null || ((post >> 4 ^ post) & 8) != 0) return null;
      return (op == 0x1e ? "exg " : "tfr ") + src + "," + dst;
   }

   private String stack(int op) {
      String mnemonic = switch(op) {
         case 0x34 -> "pshs";
         case 0x35 -> "puls";
         case 0x36 -> "pshu";
         default -> "pulu";
      };
      int mask = next();
      var list = new StringJoiner(",");
      for(int bit = 0; bit < 8; bit++)
         if((mask & (1 << bit)) != 0) list.add(bit == 6 && op >= 0x36 ? "s" : STACK[bit]);
      return mnemonic + " " + (mask == 0 ? "#$00" : list);
   }

   /** Motorola M6809 Programming Manual, Table 2-1. */
   private static boolean validIndex(int post) {
      if(post < 0x80) return true;
      return switch(post & 15) {
         case 0, 2 -> (post & 0x10) == 0; // Single-byte increments cannot access indirect pointers.
         case 7, 10, 14 -> false;
         case 15 -> post == 0x9f; // Extended indirect.
         default -> true;
      };
   }

   private String indexed(String mnemonic) {
      int post = next();
      if(!validIndex(post)) return null;
      char base = "xyus".charAt(post >> 5 & 3);
      if(post < 0x80) {
         int signed5 = (post & 15) - (post & 16);
         return mnemonic + " " + signed5 + "," + base;
      }
      boolean indirect = (post & 0x10) != 0;
      String operand = switch(post & 15) {
         case 0 -> "," + base + "+";
         case 1 -> "," + base + "++";
         case 2 -> ",-" + base;
         case 3 -> ",--" + base;
         case 4 -> "," + base;
         case 5 -> "b," + base;
         case 6 -> "a," + base;
         case 8 -> (byte)next() + "," + base;
         case 9 -> (short)word() + "," + base;
         case 11 -> "d," + base;
         case 12, 13 -> relative((post & 1) != 0) + ",pcr";
         case 15 -> address(word());
         default -> throw new AssertionError(post);
      };
      return mnemonic + " " + (indirect ? "[" + operand + "]" : operand);
   }
}
