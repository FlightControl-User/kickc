package kickc.runtime.pet;

/**
 * Instruction-level Motorola MC6809 for the SuperPET. The board advances its
 * peripherals by the cycle count returned by each step. Timing and postbytes
 * follow the Motorola MC6809/MC6809E programming manual, appendices C and D,
 * and the MC6809 data sheet, table 2.
 */
public final class Mc6809 {
   public interface Bus {
      int read(int address);
      void write(int address, int value);
   }

   private static final int E = 0x80, F = 0x40, H = 0x20, I = 0x10, N = 8, Z = 4, V = 2, C = 1;

   private final Bus bus;
   private int a, b, x, y, u, s, pc, dp, cc;
   private boolean irq, firq, nmi, nmiEnabled, nmiPending, interruptTaken;
   private boolean sync, cwai;
   private int instructionPc, extraCycles;

   public Mc6809(Bus bus) {
      this.bus = bus;
   }

   public void reset() {
      a = b = x = y = u = s = dp = 0;
      cc = F | I;
      irq = firq = nmi = nmiEnabled = nmiPending = interruptTaken = false;
      sync = cwai = false;
      pc = read16(0xfffe);
   }

   /** Copy an instruction boundary, retaining this board's memory bus. */
   public void restore(Mc6809 source) {
      a = source.a;
      b = source.b;
      x = source.x;
      y = source.y;
      u = source.u;
      s = source.s;
      dp = source.dp;
      cc = source.cc;
      pc = source.pc;
      irq = source.irq;
      firq = source.firq;
      nmi = source.nmi;
      nmiEnabled = source.nmiEnabled;
      nmiPending = source.nmiPending;
      interruptTaken = source.interruptTaken;
      sync = source.sync;
      cwai = source.cwai;
   }

   public int a() { return a; }
   public int b() { return b; }
   public int d() { return a << 8 | b; }
   public int x() { return x; }
   public int y() { return y; }
   public int u() { return u; }
   public int s() { return s; }
   public int pc() { return pc; }
   public int dp() { return dp; }
   public int cc() { return cc; }
   public boolean waiting() { return sync || cwai; }
   public boolean interruptTaken() { return interruptTaken; }

   public void pc(int value) {
      pc = value & 0xffff;
      sync = cwai = false;
   }

   public void s(int value) {
      s = value & 0xffff;
      nmiEnabled = true;
   }

   public void irq(boolean asserted) { irq = asserted; }
   public void firq(boolean asserted) { firq = asserted; }

   public void nmi(boolean asserted) {
      if(nmiEnabled && asserted && !nmi) nmiPending = true;
      nmi = asserted;
   }

   public boolean interruptPending() {
      return nmiPending || firq && (cc & F) == 0 || irq && (cc & I) == 0;
   }

   /** Execute one instruction, one hardware interrupt entry, or one idle clock. */
   public int step() {
      interruptTaken = interruptPending();
      if(interruptTaken) return interrupt();
      // A masked request can release SYNC. CWAI needs an accepted interrupt.
      if(irq || firq) sync = false;
      if(waiting()) return 1;
      instructionPc = pc;
      extraCycles = 0;
      int op = fetch();
      if(op == 0x10 || op == 0x11) op = op << 8 | fetch();
      int cycles = execute(op);
      return cycles + extraCycles;
   }

   private int execute(int op) {
      if(op < 0x10 || op >= 0x40 && op < 0x80) return unaryGroup(op);
      if((op & 0xff) >= 0x80) return arithmetic(op);
      if(op >= 0x20 && op <= 0x2f) {
         int offset = (byte)fetch();
         if(condition(op)) pc = (pc + offset) & 0xffff;
         return 3;
      }
      if(op >= 0x1021 && op <= 0x102f) {
         int offset = fetch16();
         if(!condition(op)) return 5;
         pc = (pc + offset) & 0xffff;
         return 6;
      }
      switch(op) {
         case 0x12: return 2; // NOP
         case 0x13: sync = true; return 4;
         case 0x16, 0x17: { // LBRA / LBSR
            int offset = fetch16();
            if(op == 0x17) s = push16(s, pc);
            pc = (pc + offset) & 0xffff;
            return op == 0x17 ? 9 : 5;
         }
         case 0x19: { // DAA
            int correction = (cc & H) != 0 || (a & 15) > 9 ? 6 : 0;
            if((cc & C) != 0 || a > 0x99) correction += 0x60;
            if(a + correction > 255) cc |= C;
            a = logic8(a + correction);
            return 2;
         }
         case 0x1a: cc |= fetch(); return 3;
         case 0x1c: cc &= fetch(); return 3;
         case 0x1d: // SEX
            a = b >= 128 ? 255 : 0;
            nz(d(), 0xffff);
            return 2;
         case 0x1e, 0x1f: { // EXG / TFR
            int post = fetch();
            int src = post >>> 4, dst = post & 15;
            if(((src ^ dst) & 8) != 0) throw invalid("transfer postbyte", post);
            int value = register(src);
            if(op == 0x1e) register(src, register(dst));
            register(dst, value);
            return op == 0x1e ? 8 : 6;
         }
         case 0x30, 0x31, 0x32, 0x33: {
            int target = indexed();
            switch(op) {
               case 0x30 -> x = target;
               case 0x31 -> y = target;
               case 0x32 -> s(target);
               case 0x33 -> u = target;
            }
            if(op <= 0x31) flag(Z, target == 0);
            return 4;
         }
         case 0x34, 0x35, 0x36, 0x37: {
            int mask = fetch();
            if((op & 1) == 0) push(op == 0x34, mask);
            else pull(op == 0x35, mask);
            return 5 + Integer.bitCount(mask) + Integer.bitCount(mask & 0xf0);
         }
         case 0x39: pull(true, 0x80); return 5; // RTS
         case 0x3a: x = (x + b) & 0xffff; return 3; // ABX
         case 0x3b: // RTI
            pull(true, 1);
            if((cc & E) == 0) {
               pull(true, 0x80);
               return 6;
            }
            pull(true, 0xfe);
            return 15;
         case 0x3c: // CWAI
            cc = (cc & fetch()) | E;
            push(true, 0xff);
            cwai = true;
            return 20;
         case 0x3d: { // MUL
            int product = a * b;
            flag(Z, product == 0);
            flag(C, (product & 0x80) != 0);
            d(product);
            return 11;
         }
         case 0x3f, 0x103f, 0x113f: // SWI / SWI2 / SWI3
            cc |= E;
            push(true, 0xff);
            if(op == 0x3f) cc |= F | I;
            pc = read16(op == 0x3f ? 0xfffa : op == 0x103f ? 0xfff4 : 0xfff2);
            return op == 0x3f ? 19 : 20;
         default: throw invalid("opcode", op);
      }
   }

   private boolean condition(int op) {
      boolean less = ((cc & N) != 0) != ((cc & V) != 0);
      boolean take = switch(op & 14) {
         case 0 -> true; // BRA
         case 2 -> (cc & (C | Z)) == 0; // BHI
         case 4 -> (cc & C) == 0;
         case 6 -> (cc & Z) == 0;
         case 8 -> (cc & V) == 0;
         case 10 -> (cc & N) == 0;
         case 12 -> !less; // BGE
         default -> !less && (cc & Z) == 0; // BGT
      };
      return take != ((op & 1) != 0);
   }

   private int interrupt() {
      boolean fast = !nmiPending && firq && (cc & F) == 0;
      int vector = nmiPending ? 0xfffc : fast ? 0xfff6 : 0xfff8;
      nmiPending = false;
      int cycles = 7; // CWAI has already stacked the entire state.
      if(!cwai) {
         flag(E, !fast);
         push(true, fast ? 0x81 : 0xff);
         cycles = fast ? 10 : 19;
      }
      sync = cwai = false;
      cc |= vector == 0xfff8 ? I : I | F;
      pc = read16(vector);
      return cycles;
   }

   private void push(boolean system, int mask) {
      int sp = system ? s : u;
      if((mask & 0x80) != 0) sp = push16(sp, pc);
      if((mask & 0x40) != 0) sp = push16(sp, system ? u : s);
      if((mask & 0x20) != 0) sp = push16(sp, y);
      if((mask & 0x10) != 0) sp = push16(sp, x);
      if((mask & 0x08) != 0) write(--sp, dp);
      if((mask & 0x04) != 0) write(--sp, b);
      if((mask & 0x02) != 0) write(--sp, a);
      if((mask & 0x01) != 0) write(--sp, cc);
      if(system) s = sp & 0xffff;
      else u = sp & 0xffff;
   }

   private int push16(int sp, int value) {
      write(--sp, value);
      write(--sp, value >>> 8);
      return sp & 0xffff;
   }

   private void pull(boolean system, int mask) {
      int sp = system ? s : u;
      if((mask & 0x01) != 0) cc = read(sp++);
      if((mask & 0x02) != 0) a = read(sp++);
      if((mask & 0x04) != 0) b = read(sp++);
      if((mask & 0x08) != 0) dp = read(sp++);
      if((mask & 0x10) != 0) { x = read16(sp); sp += 2; }
      if((mask & 0x20) != 0) { y = read16(sp); sp += 2; }
      if((mask & 0x40) != 0) {
         if(system) u = read16(sp);
         else s(read16(sp));
         sp += 2;
      }
      if((mask & 0x80) != 0) { pc = read16(sp); sp += 2; }
      if(system) s = sp & 0xffff;
      else u = sp & 0xffff;
   }

   // Direct, accumulator, indexed and extended forms share the low nibble.
   private int unaryGroup(int op) {
      int fn = op & 15;
      int group = op >>> 4;
      if(group == 4 || group == 5) {
         if(group == 4) a = unary(fn, a);
         else b = unary(fn, b);
         return 2;
      }
      int address = switch(group) {
         case 0 -> direct();
         case 6 -> indexed();
         default -> fetch16();
      };
      if(fn == 14) {
         pc = address;
         return group == 7 ? 4 : 3;
      }
      int value = unary(fn, read(address));
      if(fn != 13) write(address, value); // TST only reads its operand.
      return group == 7 ? 7 : 6;
   }

   private int unary(int fn, int value) {
      switch(fn) {
         case 0: return subtract(0, value, 0, 0xff); // NEG
         case 3: cc |= C; return logic8(~value); // COM
         case 4, 6, 7: { // LSR, ROR and ASR leave V untouched.
            int high = fn == 7 ? value & 128 : fn == 6 ? (cc & C) << 7 : 0;
            flag(C, (value & 1) != 0);
            return nz(high | value >>> 1, 0xff);
         }
         case 8, 9: { // ASL / ROL
            int result = (value << 1) | (fn == 9 ? cc & C : 0);
            flag(C, value >= 128);
            flag(V, ((value ^ result) & 128) != 0);
            return nz(result, 0xff);
         }
         case 10: // DEC
            flag(V, value == 0x80);
            return nz(value - 1, 0xff);
         case 12: // INC
            flag(V, value == 0x7f);
            return nz(value + 1, 0xff);
         case 13: return logic8(value);
         case 15: cc &= ~C; return logic8(0);
         default: throw invalid("unary function", fn);
      }
   }

   private int arithmetic(int op) {
      int fn = op & 15;
      if(op > 0xff || fn == 3 || fn >= 12) return wordOperation(op);
      boolean useB = (op & 0x40) != 0;
      int acc = useB ? b : a;
      int address = operand(op, fn == 7 ? 0 : 1);
      if(fn == 7) {
         write(address, logic8(acc));
         return 2;
      }
      int value = read(address);
      switch(fn) {
         case 0: acc = subtract(acc, value, 0, 0xff); break;
         case 1: subtract(acc, value, 0, 0xff); return 2; // CMP
         case 2: acc = subtract(acc, value, cc & C, 0xff); break;
         case 4: acc = logic8(acc & value); break;
         case 5: logic8(acc & value); return 2; // BIT
         case 6: acc = logic8(value); break;
         case 8: acc = logic8(acc ^ value); break;
         case 9: acc = add(acc, value, cc & C, 0xff); break;
         case 10: acc = logic8(acc | value); break;
         case 11: acc = add(acc, value, 0, 0xff); break;
         default: throw invalid("opcode", op);
      }
      if(useB) b = acc;
      else a = acc;
      return 2;
   }

   private int wordOperation(int op) {
      // Removing the addressing bits keeps the prefix and destination intact.
      int family = op & ~0x30;
      if(family == 0x8d) {
         if(op == 0x8d) { // BSR
            int offset = (byte)fetch();
            s = push16(s, pc);
            pc = (pc + offset) & 0xffff;
            return 7;
         }
         int address = operand(op, 0);
         s = push16(s, pc);
         pc = address;
         return 5; // JSR
      }
      int prefix = op > 0xff ? 1 : 0;
      switch(family) {
         case 0x83, 0xc3, 0x8c, 0x1083, 0x108c, 0x1183, 0x118c: {
            int value = read16(operand(op, 2));
            switch(family) {
               case 0x83 -> d(subtract(d(), value, 0, 0xffff));
               case 0xc3 -> d(add(d(), value, 0, 0xffff));
               case 0x8c -> subtract(x, value, 0, 0xffff);
               case 0x1083 -> subtract(d(), value, 0, 0xffff);
               case 0x108c -> subtract(y, value, 0, 0xffff);
               case 0x1183 -> subtract(u, value, 0, 0xffff);
               case 0x118c -> subtract(s, value, 0, 0xffff);
            }
            return 4 + prefix;
         }
         case 0xcc, 0xcd, 0x8e, 0x8f, 0xce, 0xcf, 0x108e, 0x108f, 0x10ce, 0x10cf: {
            int reg = switch(family & ~1) {
               case 0xcc -> 0; // D
               case 0x8e -> 1; // X
               case 0x108e -> 2; // Y
               case 0xce -> 3; // U
               default -> 4; // S
            };
            boolean store = (op & 1) != 0;
            int address = operand(op, store ? 0 : 2);
            int value = store ? register(reg) : read16(address);
            if(store) {
               write(address, value >>> 8);
               write(address + 1, value);
            } else {
               register(reg, value);
            }
            cc &= ~V;
            nz(value, 0xffff);
            return 3 + prefix;
         }
         default: throw invalid("opcode", op);
      }
   }

   private void flag(int mask, boolean set) {
      if(set) cc |= mask;
      else cc &= ~mask;
   }

   private int nz(int value, int mask) {
      value &= mask;
      flag(N, value > (mask >>> 1));
      flag(Z, value == 0);
      return value;
   }

   private int logic8(int value) {
      cc &= ~V;
      return nz(value, 0xff);
   }

   private int add(int left, int right, int carry, int mask) {
      int result = left + right + carry;
      if(mask == 0xff) flag(H, ((left ^ right ^ result) & 16) != 0);
      flag(C, result > mask);
      flag(V, ((left ^ result) & (right ^ result) & ((mask + 1) >>> 1)) != 0);
      return nz(result, mask);
   }

   private int subtract(int left, int right, int borrow, int mask) {
      int result = left - right - borrow;
      flag(C, result < 0);
      flag(V, ((left ^ right) & (left ^ result) & ((mask + 1) >>> 1)) != 0);
      return nz(result, mask);
   }

   private void d(int value) {
      a = value >>> 8;
      b = value & 255;
   }

   // EXG/TFR postbyte register numbers.
   private int register(int code) {
      return switch(code) {
         case 0 -> d();
         case 1 -> x;
         case 2 -> y;
         case 3 -> u;
         case 4 -> s;
         case 5 -> pc;
         case 8 -> a;
         case 9 -> b;
         case 10 -> cc;
         case 11 -> dp;
         default -> throw invalid("register", code);
      };
   }

   private void register(int code, int value) {
      switch(code) {
         case 0 -> d(value);
         case 1 -> x = value;
         case 2 -> y = value;
         case 3 -> u = value;
         case 4 -> s(value);
         case 5 -> pc = value;
         case 8 -> a = value;
         case 9 -> b = value;
         case 10 -> cc = value;
         case 11 -> dp = value;
         default -> throw invalid("register", code);
      }
   }

   private int direct() {
      return dp << 8 | fetch();
   }

   /** The base cycles in the arithmetic groups include the immediate operand. */
   private int operand(int op, int immediateBytes) {
      switch((op >>> 4) & 3) {
         case 0:
            if(immediateBytes == 0) throw invalid("opcode", op);
            int address = pc;
            pc = (pc + immediateBytes) & 0xffff;
            return address;
         case 1: extraCycles += 2; return direct();
         case 2: extraCycles += 2; return indexed();
         default: extraCycles += 3; return fetch16();
      }
   }

   private int indexed() {
      int post = fetch();
      int reg = 1 + ((post >>> 5) & 3); // X, Y, U, S
      int base = register(reg);
      if(post < 128) {
         extraCycles++;
         int offset = (post & 31) - ((post & 16) << 1);
         return (base + offset) & 0xffff;
      }
      boolean indirect = (post & 16) != 0;
      int address;
      switch(post & 15) {
         case 0, 1, 2, 3: {
            int size = 1 + (post & 1);
            if(indirect && size == 1) throw invalid("indexed postbyte", post);
            boolean decrement = (post & 2) != 0;
            int next = (base + (decrement ? -size : size)) & 0xffff;
            register(reg, next);
            address = decrement ? next : base;
            extraCycles += 1 + size;
            break;
         }
         case 4: address = base; break;
         case 5: address = base + (byte)b; extraCycles++; break;
         case 6: address = base + (byte)a; extraCycles++; break;
         case 8: address = base + (byte)fetch(); extraCycles++; break;
         case 9: address = base + fetch16(); extraCycles += 4; break;
         case 11: address = base + d(); extraCycles += 4; break;
         case 12: address = (byte)fetch() + pc; extraCycles++; break;
         case 13: address = fetch16() + pc; extraCycles += 5; break;
         case 15:
            if(post != 0x9f) throw invalid("indexed postbyte", post);
            address = fetch16();
            extraCycles += 2;
            break;
         default: throw invalid("indexed postbyte", post);
      }
      if(!indirect) return address & 0xffff;
      extraCycles += 3;
      return read16(address);
   }

   private int read(int address) {
      return bus.read(address & 0xffff) & 255;
   }

   private void write(int address, int value) {
      bus.write(address & 0xffff, value & 255);
   }

   private int read16(int address) {
      return read(address) << 8 | read(address + 1);
   }

   private int fetch() {
      int value = read(pc);
      pc = (pc + 1) & 0xffff;
      return value;
   }

   private int fetch16() {
      return fetch() << 8 | fetch();
   }

   private IllegalStateException invalid(String field, int value) {
      return new IllegalStateException("Invalid 6809 %s $%02X at $%04X".formatted(field, value, instructionPc));
   }
}
