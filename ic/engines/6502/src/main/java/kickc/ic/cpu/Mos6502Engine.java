package kickc.ic.cpu;

import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;

/** Common 6502 execution. The module's instruction table controls which encodings are legal. */
public class Mos6502Engine extends CpuEngine {
   protected record ResolvedAddress(int address, boolean pageCrossed) {
   }

   private record Operand(int value, boolean pageCrossed) {
   }

   protected int basePage;
   protected int stackPage = 0x100;

   public Mos6502Engine(CpuBus bus) {
      super(bus);
   }

   @Override public void reset(int start) {
      super.reset(start);
      basePage = 0;
      stackPage = 0x100;
   }

   @Override public void copyStateFrom(CpuEngine source) {
      super.copyStateFrom(source);
      var other = (Mos6502Engine) source;
      basePage = other.basePage;
      stackPage = other.stackPage;
   }

   protected boolean nmos() { return true; }

   @Override public void execute(CpuOpcode opcode) {
      String mnemonic = opcode.getMnemonic();
      CpuAddressingMode mode = opcode.getAddressingMode();

      switch(mnemonic) {
         case "adc":
            adc(readOperandValue(mode, mnemonic));
            return;
         case "and":
            a = a & readOperandValue(mode, mnemonic);
            setZN(a);
            return;
         case "asl":
            shiftLeft(mode);
            return;
         case "bcc":
            branch(!getFlag(FLAG_CARRY));
            return;
         case "bcs":
            branch(getFlag(FLAG_CARRY));
            return;
         case "beq":
            branch(getFlag(FLAG_ZERO));
            return;
         case "bit": {
            int value = readOperandValue(mode, mnemonic);
            setFlag(FLAG_ZERO, ((a & value) & 0xff) == 0);
            if(mode != CpuAddressingMode.IMM || immediateBitSetsNV()) setNV(value);
            return;
         }
         case "bmi":
            branch(getFlag(FLAG_NEGATIVE));
            return;
         case "bne":
            branch(!getFlag(FLAG_ZERO));
            return;
         case "bpl":
            branch(!getFlag(FLAG_NEGATIVE));
            return;
         case "brk":
            pc = (pc + 1) & 0xffff;
            serviceInterrupt(0xfffe, true, false);
            return;
         case "bvc":
            branch(!getFlag(FLAG_OVERFLOW));
            return;
         case "bvs":
            branch(getFlag(FLAG_OVERFLOW));
            return;
         case "clc":
            setFlag(FLAG_CARRY, false);
            return;
         case "cld":
            setFlag(FLAG_DECIMAL, false);
            return;
         case "cli":
            setFlag(FLAG_INTERRUPT_DISABLE, false);
            return;
         case "clv":
            setFlag(FLAG_OVERFLOW, false);
            return;
         case "cmp":
            compare(a, readOperandValue(mode, mnemonic));
            return;
         case "cpx":
            compare(x, readOperandValue(mode, mnemonic));
            return;
         case "cpy":
            compare(y, readOperandValue(mode, mnemonic));
            return;
         case "dec":
            decrement(mode);
            return;
         case "dex":
            x = (x - 1) & 0xff;
            setZN(x);
            return;
         case "dey":
            y = (y - 1) & 0xff;
            setZN(y);
            return;
         case "eor":
            a = a ^ readOperandValue(mode, mnemonic);
            setZN(a);
            return;
         case "inc":
            increment(mode);
            return;
         case "inx":
            x = (x + 1) & 0xff;
            setZN(x);
            return;
         case "iny":
            y = (y + 1) & 0xff;
            setZN(y);
            return;
         case "jmp":
         case "jsr": {
            int operand = fetch16();
            int target = switch(mode) {
               case IND -> nmos() ? read16JmpIndirectBug(operand) : read16(operand);
               case IAX -> read16(operand + x);
               default -> operand;
            };
            if(mnemonic.equals("jsr")) push16(pc - 1);
            pc = target;
            return;
         }
         case "lda":
            a = readOperandValue(mode, mnemonic);
            setZN(a);
            return;
         case "ldx":
            x = readOperandValue(mode, mnemonic);
            setZN(x);
            return;
         case "ldy":
            y = readOperandValue(mode, mnemonic);
            setZN(y);
            return;
         case "lsr":
            shiftRight(mode);
            return;
         case "nop":
            if(mode != CpuAddressingMode.NON) readOperandValue(mode, mnemonic);
            return;
         case "ora":
            a = a | readOperandValue(mode, mnemonic);
            setZN(a);
            return;
         case "pha":
            push8(a);
            return;
         case "php":
            push8(normalizeStatus(p) | FLAG_BREAK);
            return;
         case "pla":
            a = pop8();
            setZN(a);
            return;
         case "plp":
            p = statusFromStack(pop8());
            return;
         case "rol":
            rotateLeft(mode);
            return;
         case "ror":
            rotateRight(mode);
            return;
         case "rti":
            p = statusFromStack(pop8());
            pc = pop16();
            return;
         case "rts":
            pc = (pop16() + 1) & 0xffff;
            return;
         case "sbc":
            sbc(readOperandValue(mode, mnemonic));
            return;
         case "sec":
            setFlag(FLAG_CARRY, true);
            return;
         case "sed":
            setFlag(FLAG_DECIMAL, true);
            return;
         case "sei":
            setFlag(FLAG_INTERRUPT_DISABLE, true);
            return;
         case "sta":
            storeAccumulator(mode, resolveWriteAddress(mode));
            return;
         case "stx":
            write8(resolveWriteAddress(mode), x);
            return;
         case "sty":
            write8(resolveWriteAddress(mode), y);
            return;
         case "tax":
            x = a & 0xff;
            setZN(x);
            return;
         case "tay":
            y = a & 0xff;
            setZN(y);
            return;
         case "tsx":
            x = sp & 0xff;
            setZN(x);
            return;
         case "txa":
            a = x & 0xff;
            setZN(a);
            return;
         case "tya":
            a = y & 0xff;
            setZN(a);
            return;
         case "txs":
            bus.changingStackPointer();
            sp = x & 0xff;
            return;

         default:
            executeExtended(opcode);
      }
   }

   protected boolean immediateBitSetsNV() { return false; }

   protected void executeExtended(CpuOpcode opcode) {
      throw new UnsupportedOperationException("Unsupported mnemonic " + opcode.getMnemonic());
   }

   protected void setNV(int value) {
      setFlag(FLAG_OVERFLOW, (value & 0x40) != 0);
      setFlag(FLAG_NEGATIVE, (value & 0x80) != 0);
   }

   private Operand readOperand(CpuAddressingMode mode, String mnemonic) {
      if(CpuAddressingMode.IMM.equals(mode)) {
         return new Operand(fetch8(), false);
      }
      ResolvedAddress resolvedAddress = resolveAddress(mode);
      if(resolvedAddress.pageCrossed() && hasReadPageCrossPenalty(mnemonic, mode)) {
         bus.advance(1);
      }
      return new Operand(readData(mode, mnemonic, resolvedAddress.address()), resolvedAddress.pageCrossed());
   }

   /** The 6509 selects a different bank for LDA/STA (zp),Y data transfers. */
   protected int readData(CpuAddressingMode mode, String mnemonic, int address) {
      return read8(address);
   }

   protected void storeAccumulator(CpuAddressingMode mode, int address) {
      write8(address, a);
   }

   protected int readOperandValue(CpuAddressingMode mode, String mnemonic) {
      return readOperand(mode, mnemonic).value();
   }

   protected int resolveWriteAddress(CpuAddressingMode mode) {
      return resolveAddress(mode).address();
   }

   protected ResolvedAddress resolveAddress(CpuAddressingMode mode) {
      if(CpuAddressingMode.ZP.equals(mode)) {
         return new ResolvedAddress(basePage | fetch8(), false);
      }
      if(CpuAddressingMode.ZPX.equals(mode)) {
         return new ResolvedAddress(basePage | ((fetch8() + x) & 0xff), false);
      }
      if(CpuAddressingMode.ZPY.equals(mode)) {
         return new ResolvedAddress(basePage | ((fetch8() + y) & 0xff), false);
      }
      if(CpuAddressingMode.ABS.equals(mode)) {
         return new ResolvedAddress(fetch16(), false);
      }
      if(CpuAddressingMode.ABX.equals(mode)) {
         int base = fetch16();
         int address = (base + x) & 0xffff;
         return new ResolvedAddress(address, pageCrossed(base, address));
      }
      if(CpuAddressingMode.ABY.equals(mode)) {
         int base = fetch16();
         int address = (base + y) & 0xffff;
         return new ResolvedAddress(address, pageCrossed(base, address));
      }
      if(CpuAddressingMode.IZX.equals(mode)) {
         int zp = (fetch8() + x) & 0xff;
         return new ResolvedAddress(read16Zp(zp), false);
      }
      if(CpuAddressingMode.IZY.equals(mode)) {
         int zp = fetch8();
         int base = read16Zp(zp);
         int address = (base + y) & 0xffff;
         return new ResolvedAddress(address, pageCrossed(base, address));
      }
      throw new UnsupportedOperationException("Unsupported addressing mode " + mode);
   }

   protected void branch(boolean condition) {
      int offset = (byte) fetch8();
      if(condition) {
         int oldPc = pc;
         pc = (pc + offset) & 0xffff;
         bus.advance(1);
         if(pageCrossed(oldPc, pc)) {
            bus.advance(1);
         }
      }
   }

   // NMOS read-modify-write instructions put the original byte on the bus first.
   // In particular ASL $D019 depends on this write to acknowledge a raster IRQ.
   protected int readForModify(int address) {
      int value = read8(address);
      if(bus.emulateDummyWrites()) write8(address, value);
      return value;
   }

   private void shiftLeft(CpuAddressingMode mode) {
      if(CpuAddressingMode.NON.equals(mode)) {
         setFlag(FLAG_CARRY, (a & 0x80) != 0);
         a = (a << 1) & 0xff;
         setZN(a);
      } else {
         int address = resolveWriteAddress(mode);
         int value = readForModify(address);
         setFlag(FLAG_CARRY, (value & 0x80) != 0);
         value = (value << 1) & 0xff;
         write8(address, value);
         setZN(value);
      }
   }

   private void shiftRight(CpuAddressingMode mode) {
      if(CpuAddressingMode.NON.equals(mode)) {
         setFlag(FLAG_CARRY, (a & 0x01) != 0);
         a = (a >> 1) & 0xff;
         setZN(a);
      } else {
         int address = resolveWriteAddress(mode);
         int value = readForModify(address);
         setFlag(FLAG_CARRY, (value & 0x01) != 0);
         value = (value >> 1) & 0xff;
         write8(address, value);
         setZN(value);
      }
   }

   private void rotateLeft(CpuAddressingMode mode) {
      int carryIn = getFlag(FLAG_CARRY) ? 1 : 0;
      if(CpuAddressingMode.NON.equals(mode)) {
         int value = a;
         setFlag(FLAG_CARRY, (value & 0x80) != 0);
         a = ((value << 1) | carryIn) & 0xff;
         setZN(a);
      } else {
         int address = resolveWriteAddress(mode);
         int value = readForModify(address);
         setFlag(FLAG_CARRY, (value & 0x80) != 0);
         value = ((value << 1) | carryIn) & 0xff;
         write8(address, value);
         setZN(value);
      }
   }

   private void rotateRight(CpuAddressingMode mode) {
      int carryIn = getFlag(FLAG_CARRY) ? 0x80 : 0x00;
      if(CpuAddressingMode.NON.equals(mode)) {
         int value = a;
         setFlag(FLAG_CARRY, (value & 0x01) != 0);
         a = ((value >> 1) | carryIn) & 0xff;
         setZN(a);
      } else {
         int address = resolveWriteAddress(mode);
         int value = readForModify(address);
         setFlag(FLAG_CARRY, (value & 0x01) != 0);
         value = ((value >> 1) | carryIn) & 0xff;
         write8(address, value);
         setZN(value);
      }
   }

   private void increment(CpuAddressingMode mode) {
      if(mode == CpuAddressingMode.NON) {
         setZN(a = (a + 1) & 255);
         return;
      }
      int address = resolveWriteAddress(mode);
      int value = (readForModify(address) + 1) & 0xff;
      write8(address, value);
      setZN(value);
   }

   private void decrement(CpuAddressingMode mode) {
      if(mode == CpuAddressingMode.NON) {
         setZN(a = (a - 1) & 255);
         return;
      }
      int address = resolveWriteAddress(mode);
      int value = (readForModify(address) - 1) & 0xff;
      write8(address, value);
      setZN(value);
   }

   protected void compare(int registerValue, int value) {
      int diff = (registerValue - value) & 0x1ff;
      setFlag(FLAG_CARRY, (registerValue & 0xff) >= (value & 0xff));
      setFlag(FLAG_ZERO, ((registerValue - value) & 0xff) == 0);
      setFlag(FLAG_NEGATIVE, (diff & 0x80) != 0);
   }

   protected void adc(int value) {
      int carryIn = getFlag(FLAG_CARRY) ? 1 : 0;
      int sum = a + value + carryIn;
      setFlag(FLAG_OVERFLOW, (~(a ^ value) & (a ^ sum) & 0x80) != 0);

      if(getFlag(FLAG_DECIMAL)) {
         int low = (a & 0x0f) + (value & 0x0f) + carryIn;
         int high = (a & 0xf0) + (value & 0xf0);
         if(low > 0x09) {
            low += 0x06;
            high += 0x10;
         }
         if((high & 0x1f0) > 0x90) {
            high += 0x60;
         }
         setFlag(FLAG_CARRY, high > 0xff);
         a = (low & 0x0f) | (high & 0xf0);
      } else {
         setFlag(FLAG_CARRY, sum > 0xff);
         a = sum & 0xff;
      }

      setZN(a);
   }

   protected void sbc(int value) {
      int carryIn = getFlag(FLAG_CARRY) ? 1 : 0;
      int diff = a - value - (1 - carryIn);
      setFlag(FLAG_OVERFLOW, ((a ^ value) & (a ^ diff) & 0x80) != 0);
      setFlag(FLAG_CARRY, diff >= 0);

      if(getFlag(FLAG_DECIMAL)) {
         int low = (a & 0x0f) - (value & 0x0f) - (1 - carryIn);
         int high = (a & 0xf0) - (value & 0xf0);
         if(low < 0) {
            low -= 0x06;
            high -= 0x10;
         }
         if(high < 0) {
            high -= 0x60;
         }
         a = (low & 0x0f) | (high & 0xf0);
      } else {
         a = diff & 0xff;
      }

      setZN(a);
   }

   @Override public void interrupt(int vector) {
      serviceInterrupt(vector, false, true);
   }

   private void serviceInterrupt(int vectorAddress, boolean breakFlag, boolean addCycles) {
      if(addCycles) {
         bus.advance(7);
      }
      push16(pc);
      push8((normalizeStatus(p) & ~FLAG_BREAK) | (breakFlag ? FLAG_BREAK : 0));
      setFlag(FLAG_INTERRUPT_DISABLE, true);
      if(!nmos()) setFlag(FLAG_DECIMAL, false);
      pc = read16(vectorAddress);
   }

   private boolean hasReadPageCrossPenalty(String mnemonic, CpuAddressingMode mode) {
      if(!(CpuAddressingMode.ABX.equals(mode) || CpuAddressingMode.ABY.equals(mode) || CpuAddressingMode.IZY.equals(mode))) {
         return false;
      }
      return switch(mnemonic) {
         case "adc", "and", "cmp", "eor", "lda", "ldx", "ldy", "ora", "sbc", "las", "lax", "nop" -> true;
         default -> false;
      };
   }

   protected boolean pageCrossed(int baseAddress, int effectiveAddress) {
      return (baseAddress & 0xff00) != (effectiveAddress & 0xff00);
   }

   protected int fetch8() {
      int value = bus.fetch(pc);
      pc = (pc + 1) & 0xffff;
      return value;
   }

   protected int fetch16() {
      int lo = fetch8();
      int hi = fetch8();
      return lo | (hi << 8);
   }

   protected int read8(int address) {
      return bus.read(address & 0xffff);
   }

   protected void write8(int address, int value) {
      bus.write(address & 0xffff, value & 255);
   }

   protected int read16(int addr) {
      int lo = read8(addr);
      int hi = read8((addr + 1) & 0xffff);
      return lo | (hi << 8);
   }

   protected int read16Zp(int addr) {
      int zp = addr & 0xff;
      int lo = read8(basePage | zp);
      int hi = read8(basePage | ((zp + 1) & 0xff));
      return lo | (hi << 8);
   }

   private int read16JmpIndirectBug(int addr) {
      int lo = read8(addr);
      int hi = read8((addr & 0xff00) | ((addr + 1) & 0x00ff));
      return lo | (hi << 8);
   }

   protected int stackAddress(int offset) {
      return stackPage | ((sp + offset) & 255);
   }

   protected void adjustStack(int delta) {
      int address = stackAddress(delta);
      sp = address & 255;
      stackPage = address & 0xff00;
   }

   protected void push8(int value) {
      push8(value, false);
   }

   protected void push8(int value, boolean returnByte) {
      bus.push(stackPage | sp, value & 255, returnByte);
      adjustStack(-1);
   }

   protected void push16(int value) {
      push8((value >> 8) & 0xff, true);
      push8(value & 0xff, true);
   }

   protected int pop8() {
      return pop8(false);
   }

   protected int pop8(boolean returnByte) {
      int value = bus.pop(stackAddress(1), returnByte);
      adjustStack(1);
      return value;
   }

   protected int pop16() {
      int lo = pop8(true);
      int hi = pop8(true);
      return lo | (hi << 8);
   }

   protected int statusFromStack(int status) {
      return normalizeStatus(status) & ~FLAG_BREAK;
   }
}
