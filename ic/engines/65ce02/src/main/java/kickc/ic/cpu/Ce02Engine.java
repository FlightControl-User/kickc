package kickc.ic.cpu;

import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;

/** CE02 register, stack, addressing and instruction extensions. */
public class Ce02Engine extends CmosEngine {
   public Ce02Engine(CpuBus bus) {
      super(bus);
   }

   @Override public boolean isReturn(int opcode) {
      return opcode == 0x62 || super.isReturn(opcode);
   }

   @Override protected int normalizeStatus(int status) { return status & 255; }

   @Override protected int statusFromStack(int status) {
      // PLP and RTI leave the E bit unchanged.
      return super.statusFromStack((status & ~FLAG_UNUSED) | (p & FLAG_UNUSED));
   }

   @Override protected int stackAddress(int offset) {
      if(!getFlag(FLAG_UNUSED)) return (stackPage + sp + offset) & 0xffff;
      return super.stackAddress(offset);
   }

   @Override protected ResolvedAddress resolveAddress(CpuAddressingMode mode) {
      if(mode == CpuAddressingMode.IZZ) return new ResolvedAddress((read16Zp(fetch8()) + z) & 0xffff, false);
      if(mode == CpuAddressingMode.ISY) {
         int pointer = stackAddress(fetch8());
         return new ResolvedAddress((read16(pointer) + y) & 0xffff, false);
      }
      return super.resolveAddress(mode);
   }

   @Override protected void executeExtended(CpuOpcode opcode) {
      String mnemonic = opcode.getMnemonic();
      CpuAddressingMode mode = opcode.getAddressingMode();
      switch(mnemonic) {
         case "phz" -> push8(z);
         case "plz" -> setZN(z = pop8());
         case "stz" -> write8(resolveWriteAddress(mode), z);
         case "ldz" -> setZN(z = readOperandValue(mode, mnemonic));
         case "cpz" -> compare(z, readOperandValue(mode, mnemonic));
         case "inz" -> setZN(z = (z + 1) & 255);
         case "dez" -> setZN(z = (z - 1) & 255);
         case "taz" -> setZN(z = a);
         case "tza" -> setZN(a = z);
         case "tab" -> basePage = a << 8;
         case "tba" -> setZN(a = basePage >>> 8);
         case "tsy" -> setZN(y = stackPage >>> 8);
         case "tys" -> {
            bus.changingStackPointer();
            stackPage = y << 8;
         }
         case "cle" -> setFlag(FLAG_UNUSED, false);
         case "see" -> setFlag(FLAG_UNUSED, true);
         case "neg" -> setZN(a = -a & 255);
         case "asr" -> {
            int address = mode == CpuAddressingMode.NON ? -1 : resolveWriteAddress(mode);
            int value = address < 0 ? a : read8(address);
            setFlag(FLAG_CARRY, (value & 1) != 0);
            value = (value >>> 1) | (value & 0x80);
            if(address < 0) a = value;
            else write8(address, value);
            setZN(value);
         }
         case "phw" -> {
            int word = mode == CpuAddressingMode.IMW ? fetch16() : read16(fetch16());
            // PHW pushes the low byte first, unlike a subroutine return address.
            push8(word & 255);
            push8(word >>> 8);
         }
         case "inw", "dew", "asw", "row" -> {
            int address = resolveWriteAddress(mode);
            int word = read16(address);
            int result = switch(mnemonic) {
               case "inw" -> word + 1;
               case "dew" -> word - 1;
               default -> {
                  int carry = mnemonic.equals("row") && getFlag(FLAG_CARRY) ? 1 : 0;
                  setFlag(FLAG_CARRY, (word & 0x8000) != 0);
                  yield (word << 1) | carry;
               }
            };
            write8(address, result);
            write8(address + 1, result >>> 8);
            setFlag(FLAG_ZERO, (result & 0xffff) == 0);
            setFlag(FLAG_NEGATIVE, (result & 0x8000) != 0);
         }
         case "rtn" -> {
            int discard = fetch8();
            pc = (pop16() + 1) & 0xffff;
            adjustStack(discard);
         }
         case "lbsr", "lbra", "lbcc", "lbcs", "lbne", "lbeq", "lbvc", "lbvs", "lbmi", "lbpl" -> {
            int displacement = fetch16();
            boolean taken = switch(mnemonic) {
               case "lbcc" -> !getFlag(FLAG_CARRY);
               case "lbcs" -> getFlag(FLAG_CARRY);
               case "lbne" -> !getFlag(FLAG_ZERO);
               case "lbeq" -> getFlag(FLAG_ZERO);
               case "lbvc" -> !getFlag(FLAG_OVERFLOW);
               case "lbvs" -> getFlag(FLAG_OVERFLOW);
               case "lbmi" -> getFlag(FLAG_NEGATIVE);
               case "lbpl" -> !getFlag(FLAG_NEGATIVE);
               default -> true;
            };
            if(mnemonic.equals("lbsr")) push16(pc - 1);
            // Long branches measure displacement from the high operand byte.
            if(taken) pc = (pc - 1 + displacement) & 0xffff;
         }
         case "map", "eom" -> { /* Flat RT has no external memory mapper. */ }
         default -> super.executeExtended(opcode);
      }
   }
}
