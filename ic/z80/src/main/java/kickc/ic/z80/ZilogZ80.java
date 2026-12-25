package kickc.ic.z80;

import kickc.ic.Z80;

/**
 * NMOS Z80. Instruction timings include the M1 fetches. Repeating block operations
 * retire one transfer at a time so an interrupt can resume at the ED prefix.
 * @see <a href="https://www.zilog.com/docs/z80/um0080.pdf">Zilog Z80 CPU User Manual</a>
 * @see <a href="https://www.z80.info/zip/z80-documented.pdf">The Undocumented Z80 Documented</a>
 */
public final class ZilogZ80 implements Z80 {
   public static final class Module implements Z80.Module {
      @Override public String id() { return "z80"; }
      @Override public Z80 create(Bus bus) { return new ZilogZ80(bus); }
   }

   private static final int S = 128, Z = 64, Y = 32, H = 16, X = 8, PV = 4, N = 2, C = 1;
   private static final int XY = X | Y, SZPV = S | Z | PV;
   private final Bus bus;
   private int a, f, bc, de, hl, ix, iy, pc, sp;
   private int af2, bc2, de2, hl2;
   private int i, r, im;
   private boolean iff1, iff2, halted, irq, nmi, taken, eiDelay;
   // Internal address latch for BIT (HL) and flag latch for SCF/CCF.
   private int wz, q;
   private boolean wroteFlags, loadedIR;

   private ZilogZ80(Bus bus) {
      this.bus = bus;
      reset();
   }

   @Override public void reset() {
      a = f = 0xff;
      sp = 0xffff;
      pc = bc = de = hl = ix = iy = af2 = bc2 = de2 = hl2 = 0;
      i = r = im = wz = q = 0;
      iff1 = iff2 = halted = irq = nmi = taken = eiDelay = wroteFlags = loadedIR = false;
   }

   @Override public void copyStateFrom(Z80 saved) {
      if(!(saved instanceof ZilogZ80 other)) throw new IllegalArgumentException("Expected a Z80 checkpoint");
      a = other.a;
      f = other.f;
      bc = other.bc;
      de = other.de;
      hl = other.hl;
      ix = other.ix;
      iy = other.iy;
      pc = other.pc;
      sp = other.sp;
      af2 = other.af2;
      bc2 = other.bc2;
      de2 = other.de2;
      hl2 = other.hl2;
      i = other.i;
      r = other.r;
      im = other.im;
      iff1 = other.iff1;
      iff2 = other.iff2;
      halted = other.halted;
      irq = other.irq;
      nmi = other.nmi;
      taken = other.taken;
      eiDelay = other.eiDelay;
      wz = other.wz;
      q = other.q;
      wroteFlags = other.wroteFlags;
      loadedIR = other.loadedIR;
   }

   @Override public int pc() { return pc; }
   @Override public int sp() { return sp; }
   @Override public int af() { return a << 8 | f; }
   @Override public int bc() { return bc; }
   @Override public int de() { return de; }
   @Override public int hl() { return hl; }
   @Override public int ix() { return ix; }
   @Override public int iy() { return iy; }
   @Override public int af2() { return af2; }
   @Override public int bc2() { return bc2; }
   @Override public int de2() { return de2; }
   @Override public int hl2() { return hl2; }
   @Override public int i() { return i; }
   @Override public int r() { return r; }
   @Override public int im() { return im; }
   @Override public boolean iff1() { return iff1; }
   @Override public boolean iff2() { return iff2; }
   @Override public boolean halted() { return halted; }
   @Override public void pc(int value) { pc = value & 65535; halted = false; }
   @Override public void sp(int value) { sp = value & 65535; }
   @Override public void af(int value) { a = value >>> 8 & 255; f = value & 255; }
   @Override public void bc(int value) { bc = value & 65535; }
   @Override public void de(int value) { de = value & 65535; }
   @Override public void hl(int value) { hl = value & 65535; }
   @Override public void irq(boolean asserted) { irq = asserted; }
   @Override public void nmi() { nmi = true; }
   @Override public boolean interruptTaken() { return taken; }

   private int read(int address) { return bus.read(address & 65535) & 255; }
   private void write(int address, int value) { bus.write(address & 65535, value & 255); }
   private int word(int address) { return read(address) | read(address + 1) << 8; }
   private void storeWord(int address, int value) {
      write(address, value);
      write(address + 1, value >>> 8);
   }

   private int next() {
      int value = read(pc);
      pc = pc + 1 & 65535;
      return value;
   }

   private int immediate() { return next() | next() << 8; }

   private void refresh() { r = (r & 128) | (r + 1 & 127); }

   private int opcode() {
      refresh();
      return next();
   }

   private int pop() {
      int value = word(sp);
      sp(sp + 2);
      return value;
   }

   private void push(int value) {
      write(sp - 1, value >>> 8);
      write(sp - 2, value);
      sp(sp - 2);
   }

   @Override public int step() {
      taken = nmi || (irq && iff1 && !eiDelay);
      eiDelay = false;
      wroteFlags = false;
      // NMOS quirk when an interrupt follows LD A,I or LD A,R.
      if(taken && loadedIR) f &= ~PV;
      loadedIR = false;
      int clocks;
      if(taken) {
         refresh();
         halted = iff1 = false;
         if(nmi) {
            nmi = false;
            push(pc);
            pc = wz = 0x66;
            clocks = 11;
         } else {
            iff2 = false;
            int vector = bus.acknowledge() & 255;
            if(im == 0) clocks = decode(vector) + 2;
            else {
               push(pc);
               pc = wz = im == 1 ? 0x38 : word(i << 8 | vector);
               clocks = im == 1 ? 13 : 19;
            }
         }
      } else if(halted) {
         refresh();
         read(pc);
         clocks = 4;
      } else clocks = decode(opcode());
      q = wroteFlags ? f : 0;
      return clocks;
   }

   private int decode(int op) {
      int index = 0, prefix = 0;
      while(op == 0xdd || op == 0xfd) {
         index = op;
         prefix += 4;
         // An address space containing only prefixes must still yield to the host.
         if(prefix == 65536 * 4) return prefix;
         op = opcode();
      }
      return prefix + switch(op) {
         case 0xcb -> index == 0 ? bits(opcode(), hl, false) : bitsAtIndex(index);
         case 0xed -> extended(opcode());
         default -> base(op, index);
      };
   }

   private int pair(int code, int index) {
      return switch(code) {
         case 0 -> bc;
         case 1 -> de;
         case 2 -> index == 0xdd ? ix : index == 0xfd ? iy : hl;
         default -> sp;
      };
   }

   private void pair(int code, int index, int value) {
      value &= 65535;
      switch(code) {
         case 0 -> bc = value;
         case 1 -> de = value;
         case 2 -> {
            if(index == 0xdd) ix = value;
            else if(index == 0xfd) iy = value;
            else hl = value;
         }
         case 3 -> sp = value;
      }
   }

   private int reg(int code, int index, int address) {
      return switch(code) {
         case 6 -> read(address);
         case 7 -> a;
         default -> {
            int value = pair(code >>> 1, index);
            yield (code & 1) == 0 ? value >>> 8 : value & 255;
         }
      };
   }

   private void reg(int code, int index, int address, int value) {
      value &= 255;
      switch(code) {
         case 6 -> write(address, value);
         case 7 -> a = value;
         default -> {
            int p = code >>> 1;
            int old = pair(p, index);
            pair(p, index, (code & 1) == 0 ? value << 8 | old & 255 : old & 0xff00 | value);
         }
      }
   }

   private int indexed(int index) {
      return wz = pair(2, index) + (byte)next() & 65535;
   }

   private boolean condition(int code) {
      int mask = switch(code >>> 1) {
         case 0 -> Z;
         case 1 -> C;
         case 2 -> PV;
         default -> S;
      };
      return ((f & mask) != 0) == ((code & 1) != 0);
   }

   // The Z80 opcode matrix uses the two high bits as a group and two
   // three-bit fields as register, condition and ALU selectors.
   private int base(int op, int index) {
      int y = op >>> 3 & 7, z = op & 7, p = y >>> 1;
      boolean odd = (y & 1) != 0;
      if(op >= 0xc0) return control(y, z, index);
      if(op >= 0x80) {
         int address = z == 6 && index != 0 ? indexed(index) : hl;
         alu(y, reg(z, index, address));
         return z != 6 ? 4 : index == 0 ? 7 : 15;
      }
      if(op >= 0x40) {
         if(op == 0x76) {
            halted = true;
            return 4;
         }
         boolean indirect = y == 6 || z == 6;
         int address = indirect && index != 0 ? indexed(index) : hl;
         // LD H,(IX+d) and LD (IX+d),L use ordinary H and L.
         int regs = indirect ? 0 : index;
         reg(y, regs, address, reg(z, regs, address));
         return !indirect ? 4 : index == 0 ? 7 : 15;
      }
      return switch(z) {
         case 0 -> relative(y);
         case 1 -> {
            if(odd) addWord(index, pair(p, index), false, false);
            else pair(p, index, immediate());
            yield odd ? 11 : 10;
         }
         case 2 -> transfer(p, index, odd);
         case 3 -> {
            pair(p, index, pair(p, index) + (odd ? -1 : 1));
            yield 6;
         }
         case 4, 5 -> {
            int address = y == 6 && index != 0 ? indexed(index) : hl;
            int old = reg(y, index, address);
            int result = old + (z == 4 ? 1 : -1) & 255;
            flags((f & C) | sz(result) | ((old ^ result) & H) | (z == 5 ? N : 0)
                  | (old == (z == 4 ? 0x7f : 0x80) ? PV : 0));
            reg(y, index, address, result);
            yield y != 6 ? 4 : index == 0 ? 11 : 19;
         }
         case 6 -> {
            int address = y == 6 && index != 0 ? indexed(index) : hl;
            reg(y, index, address, next());
            yield y != 6 ? 7 : index == 0 ? 10 : 15;
         }
         default -> {
            accumulator(y);
            yield 4;
         }
      };
   }

   private int relative(int op) {
      if(op == 0) return 4;
      if(op == 1) {
         int old = af();
         af(af2);
         af2 = old;
         return 4;
      }
      int delta = (byte)next();
      if(op == 2) {
         bc(bc - 0x100);
         if(bc < 256) return 8;
      } else if(op != 3 && !condition(op - 4)) return 7;
      pc = wz = pc + delta & 65535;
      return op == 2 ? 13 : 12;
   }

   private int transfer(int p, int index, boolean load) {
      int address = p < 2 ? pair(p, 0) : immediate();
      wz = address + 1 & 65535;
      if(p == 2) {
         if(load) pair(2, index, word(address));
         else storeWord(address, pair(2, index));
         return 16;
      }
      if(load) a = read(address);
      else {
         write(address, a);
         wz = a << 8 | wz & 255;
      }
      return p == 3 ? 13 : 7;
   }

   private int control(int y, int z, int index) {
      int p = y >>> 1;
      boolean odd = (y & 1) != 0;
      switch(z) {
         case 0 -> { // RET cc
            if(!condition(y)) return 5;
            pc = wz = pop();
            return 11;
         }
         case 1 -> {
            if(!odd) {
               if(p == 3) af(pop());
               else pair(p, index, pop());
               return 10;
            }
            switch(p) {
               case 0 -> {
                  pc = wz = pop();
                  return 10;
               }
               case 1 -> { // EXX
                  int t = bc; bc = bc2; bc2 = t;
                  t = de; de = de2; de2 = t;
                  t = hl; hl = hl2; hl2 = t;
                  return 4;
               }
               case 2 -> {
                  pc = pair(2, index);
                  return 4;
               }
               default -> {
                  sp = pair(2, index);
                  return 6;
               }
            }
         }
         case 2 -> {
            wz = immediate();
            if(condition(y)) pc = wz;
            return 10;
         }
         case 3 -> {
            switch(y) {
               case 0 -> {
                  pc = wz = immediate();
                  return 10;
               }
               case 2, 3 -> {
                  int port = a << 8 | next();
                  if(y == 2) {
                     bus.out(port, a);
                     wz = a << 8 | (port + 1 & 255);
                  } else {
                     a = bus.in(port) & 255;
                     wz = port + 1 & 65535;
                  }
                  return 11;
               }
               case 4 -> { // EX (SP),HL/IX/IY
                  int old = pair(2, index);
                  wz = word(sp);
                  write(sp + 1, old >>> 8);
                  write(sp, old);
                  pair(2, index, wz);
                  return 19;
               }
               case 5 -> { // EX DE,HL ignores index prefixes
                  int old = hl;
                  hl = de;
                  de = old;
               }
               case 6, 7 -> iff1 = iff2 = eiDelay = y == 7;
               default -> throw new AssertionError("Unexpected CB prefix");
            }
            return 4;
         }
         case 4, 5 -> {
            if(z == 5 && !odd) {
               push(p == 3 ? af() : pair(p, index));
               return 11;
            }
            wz = immediate();
            if(z == 4 && !condition(y)) return 10;
            push(pc);
            pc = wz;
            return 17;
         }
         case 6 -> {
            alu(y, next());
            return 7;
         }
         default -> {
            push(pc);
            pc = wz = y * 8;
            return 11;
         }
      }
   }

   private void flags(int value) {
      f = value;
      wroteFlags = true;
   }

   private static int sz(int value) {
      return (value & (S | XY)) | (value == 0 ? Z : 0);
   }

   private static int parity(int value) {
      return (Integer.bitCount(value & 255) & 1) == 0 ? PV : 0;
   }

   private static int szp(int value) { return sz(value) | parity(value); }

   private void alu(int op, int operand) {
      switch(op) {
         case 4 -> flags(szp(a &= operand) | H);
         case 5 -> flags(szp(a ^= operand));
         case 6 -> flags(szp(a |= operand));
         default -> {
            boolean sub = op >= 2;
            int carry = op == 1 || op == 3 ? f & C : 0;
            int sum = sub ? a - operand - carry : a + operand + carry;
            int result = sum & 255;
            int overflow = (sub ? a ^ operand : ~(a ^ operand)) & (a ^ result);
            int status = sz(result) | ((a ^ operand ^ result) & H) | (sub ? N : 0)
                  | ((sum >>> 8) & C) | ((overflow & S) != 0 ? PV : 0);
            if(op == 7) status = status & ~XY | operand & XY; // CP
            else a = result;
            flags(status);
         }
      }
   }

   private void addWord(int index, int operand, boolean withCarry, boolean sub) {
      int left = pair(2, index);
      int carry = withCarry ? f & C : 0;
      int sum = sub ? left - operand - carry : left + operand + carry;
      int result = sum & 65535;
      int status = (result >>> 8 & XY) | (sum >>> 16 & C) | ((left ^ operand ^ sum) >>> 8 & H);
      if(withCarry) {
         int overflow = (sub ? left ^ operand : ~(left ^ operand)) & (left ^ result);
         status |= (sub ? N : 0) | (result >>> 8 & S) | (result == 0 ? Z : 0) | ((overflow & 0x8000) != 0 ? PV : 0);
      } else status |= f & SZPV;
      flags(status);
      wz = left + 1 & 65535;
      pair(2, index, result);
   }

   private void accumulator(int op) {
      switch(op) {
         case 0, 1, 2, 3 -> {
            int keep = f & SZPV;
            a = rotate(op, a);
            flags(keep | (a & XY) | (f & C));
         }
         case 4 -> { // DAA
            int adjust = (f & H) != 0 || (a & 15) > 9 ? 6 : 0;
            boolean carry = (f & C) != 0 || a > 0x99;
            if(carry) adjust |= 0x60;
            int old = a;
            a = ((f & N) == 0 ? a + adjust : a - adjust) & 255;
            flags(szp(a) | (f & N) | (carry ? C : 0) | ((old ^ a) & H));
         }
         case 5 -> {
            a ^= 255;
            flags((f & (SZPV | C)) | H | N | (a & XY));
         }
         case 6, 7 -> flags((f & SZPV) | (((q ^ f) | a) & XY) | (op == 6 || (f & C) == 0 ? C : H));
      }
   }

   private int rotate(int op, int value) {
      int carry = (op & 1) == 0 ? value >>> 7 : value & 1;
      int result = switch(op) {
         case 0 -> value << 1 | carry;
         case 1 -> value >>> 1 | carry << 7;
         case 2 -> value << 1 | f & C;
         case 3 -> value >>> 1 | (f & C) << 7;
         case 4 -> value << 1;
         case 5 -> value >>> 1 | value & S;
         case 6 -> value << 1 | 1; // SLL
         default -> value >>> 1;
      } & 255;
      flags(szp(result) | carry);
      return result;
   }

   private int bitsAtIndex(int index) {
      int address = indexed(index);
      // The final byte of DD/FD CB d op is a data read, not another M1.
      return bits(next(), address, true);
   }

   private int bits(int op, int address, boolean indexed) {
      int group = op >>> 6, y = op >>> 3 & 7, z = op & 7;
      int source = indexed ? 6 : z;
      int value = reg(source, 0, address);
      int mask = 1 << y;
      if(group == 1) {
         int xy = (source == 6 ? wz >>> 8 : value) & XY;
         flags((f & C) | H | xy | (value & mask & S) | ((value & mask) == 0 ? Z | PV : 0));
         return indexed ? 16 : z == 6 ? 12 : 8;
      }
      int result = switch(group) {
         case 0 -> rotate(y, value);
         case 2 -> value & ~mask;
         default -> value | mask;
      };
      reg(source, 0, address, result);
      if(indexed && z != 6) reg(z, 0, address, result);
      return indexed ? 19 : z == 6 ? 15 : 8;
   }

   private int extended(int op) {
      if((op & 0xe4) == 0xa0) return block(op);
      if((op & 0xc0) != 0x40) return 8; // undefined ED opcodes are two-byte NOPs
      int y = op >>> 3 & 7, p = y >>> 1;
      boolean odd = (y & 1) != 0;
      switch(op & 7) {
         case 0 -> { // IN r,(C), including flags-only IN (C)
            wz = bc + 1 & 65535;
            int value = bus.in(bc) & 255;
            if(y != 6) reg(y, 0, 0, value);
            flags((f & C) | szp(value));
            return 12;
         }
         case 1 -> {
            wz = bc + 1 & 65535;
            bus.out(bc, y == 6 ? 0 : reg(y, 0, 0));
            return 12;
         }
         case 2 -> {
            addWord(0, pair(p, 0), true, !odd);
            return 15;
         }
         case 3 -> {
            int address = immediate();
            wz = address + 1 & 65535;
            if(odd) pair(p, 0, word(address));
            else storeWord(address, pair(p, 0));
            return 20;
         }
         case 4 -> {
            int old = a;
            a = 0;
            alu(2, old);
            return 8;
         }
         case 5 -> {
            iff1 = iff2;
            pc = wz = pop();
            return 14;
         }
         case 6 -> {
            im = switch(y & 3) {
               case 2 -> 1;
               case 3 -> 2;
               default -> 0;
            };
            return 8;
         }
         default -> {
            switch(y) {
               case 0 -> i = a;
               case 1 -> r = a;
               case 2, 3 -> {
                  a = y == 2 ? i : r;
                  flags((f & C) | sz(a) | (iff2 ? PV : 0));
                  loadedIR = true;
               }
               case 4, 5 -> { // RRD / RLD
                  int old = read(hl);
                  write(hl, odd ? old << 4 | a & 15 : a << 4 | old >>> 4);
                  a = a & 0xf0 | (odd ? old >>> 4 : old & 15);
                  wz = hl + 1 & 65535;
                  flags((f & C) | szp(a));
                  return 18;
               }
               default -> { return 8; }
            }
            return 9;
         }
      }
   }

   private int block(int op) {
      int delta = (op & 8) == 0 ? 1 : -1;
      boolean again;
      if((op & 2) == 0) {
         int value = read(hl);
         hl(hl + delta);
         bc(bc - 1);
         again = bc != 0;
         int status = again ? PV : 0;
         int temp;
         if((op & 1) == 0) { // LDI / LDD
            write(de, value);
            de(de + delta);
            status |= f & (S | Z | C);
            temp = a + value;
         } else { // CPI / CPD
            int result = a - value & 255;
            again &= result != 0;
            int half = (a ^ value ^ result) & H;
            status |= (f & C) | N | (sz(result) & (S | Z)) | half;
            temp = result - (half >>> 4);
            wz = wz + delta & 65535;
         }
         flags(status | (temp & X) | (temp << 4 & Y));
      } else {
         int value, addend;
         if((op & 1) == 0) { // INI / IND address the port before decrementing B
            value = bus.in(bc) & 255;
            write(hl, value);
            wz = bc + delta & 65535;
            bc(bc - 0x100);
            addend = bc + delta & 255;
         } else { // OUTI / OUTD address it after decrementing B
            value = read(hl);
            bc(bc - 0x100);
            bus.out(bc, value);
            wz = bc + delta & 65535;
            addend = hl + delta & 255;
         }
         hl(hl + delta);
         int sum = value + addend;
         int b = bc >>> 8;
         flags(sz(b) | (value >>> 6 & N) | (sum > 255 ? C | H : 0) | parity((sum & 7) ^ b));
         again = b != 0;
      }
      if(again && (op & 16) != 0) {
         pc = pc - 2 & 65535;
         wz = pc + 1 & 65535;
         flags(f & ~XY | (pc >>> 8 & XY));
         return 21;
      }
      return 16;
   }
}
