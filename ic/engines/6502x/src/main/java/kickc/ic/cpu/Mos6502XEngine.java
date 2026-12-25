package kickc.ic.cpu;

import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;

/** NMOS extensions shared by the 6502X and 6510. */
public class Mos6502XEngine extends Mos6502Engine {
   public Mos6502XEngine(CpuBus bus) {
      super(bus);
   }

   @Override protected void executeExtended(CpuOpcode opcode) {
      String mnemonic = opcode.getMnemonic();
      CpuAddressingMode mode = opcode.getAddressingMode();
      switch(mnemonic) {
         // axs / SBX: X = (A & X) - imm  (like CMP but result in X)
         case "axs": {
            int imm = readOperandValue(mode, mnemonic);
            int ax  = a & x;
            int res = ax - imm;
            setFlag(FLAG_CARRY, ax >= imm);
            x = res & 0xff;
            setZN(x);
            return;
         }
         // lax: load A and X from memory
         case "lax": {
            int val = readOperandValue(mode, mnemonic);
            a = val; x = val;
            setZN(a);
            return;
         }
         // sax: store A AND X
         case "sax":
            write8(resolveWriteAddress(mode), a & x);
            return;
         // dcp: DEC then CMP
         case "dcp": {
            int addr = resolveWriteAddress(mode);
            int val  = (readForModify(addr) - 1) & 0xff;
            write8(addr, val);
            compare(a, val);
            return;
         }
         // isc: INC then SBC
         case "isc": {
            int addr = resolveWriteAddress(mode);
            int val  = (readForModify(addr) + 1) & 0xff;
            write8(addr, val);
            sbc(val);
            return;
         }
         // slo: ASL then ORA
         case "slo": {
            int addr = resolveWriteAddress(mode);
            int val  = readForModify(addr);
            setFlag(FLAG_CARRY, (val & 0x80) != 0);
            val = (val << 1) & 0xff;
            write8(addr, val);
            a = (a | val) & 0xff;
            setZN(a);
            return;
         }
         // rla: ROL then AND
         case "rla": {
            int addr    = resolveWriteAddress(mode);
            int val     = readForModify(addr);
            int newCarry = (val >> 7) & 1;
            val = ((val << 1) | (getFlag(FLAG_CARRY) ? 1 : 0)) & 0xff;
            setFlag(FLAG_CARRY, newCarry != 0);
            write8(addr, val);
            a = (a & val) & 0xff;
            setZN(a);
            return;
         }
         // sre: LSR then EOR
         case "sre": {
            int addr = resolveWriteAddress(mode);
            int val  = readForModify(addr);
            setFlag(FLAG_CARRY, (val & 0x01) != 0);
            val = (val >> 1) & 0xff;
            write8(addr, val);
            a = (a ^ val) & 0xff;
            setZN(a);
            return;
         }
         // rra: ROR then ADC
         case "rra": {
            int addr     = resolveWriteAddress(mode);
            int val      = readForModify(addr);
            int newCarry = val & 1;
            val = ((val >> 1) | (getFlag(FLAG_CARRY) ? 0x80 : 0)) & 0xff;
            setFlag(FLAG_CARRY, newCarry != 0);
            write8(addr, val);
            adc(val);
            return;
         }
         // anc / anc2: AND then copy N to C
         case "anc": case "anc2":
            a = (a & readOperandValue(mode, mnemonic)) & 0xff;
            setZN(a);
            setFlag(FLAG_CARRY, getFlag(FLAG_NEGATIVE));
            return;
         // alr: AND then LSR A
         case "alr":
            a = (a & readOperandValue(mode, mnemonic)) & 0xff;
            setFlag(FLAG_CARRY, (a & 0x01) != 0);
            a = (a >> 1) & 0xff;
            setZN(a);
            return;
         // arr: AND then ROR A (with complex V/C flags)
         case "arr": {
            a = (a & readOperandValue(mode, mnemonic)) & 0xff;
            int oldCarry = getFlag(FLAG_CARRY) ? 1 : 0;
            a = ((a >> 1) | (oldCarry << 7)) & 0xff;
            setZN(a);
            setFlag(FLAG_CARRY,    (a & 0x40) != 0);
            setFlag(FLAG_OVERFLOW, ((a & 0x40) ^ ((a & 0x20) << 1)) != 0);
            return;
         }
         // xaa: unstable, approximate as TXA then AND
         case "xaa":
            a = (x & readOperandValue(mode, mnemonic)) & 0xff;
            setZN(a);
            return;
         // las: SP = A = X = mem AND SP
         case "las": {
            bus.changingStackPointer();
            int val = readOperandValue(mode, mnemonic) & sp;
            sp = val; a = val; x = val;
            setZN(a);
            return;
         }
         // Unstable NMOS stores. Approximate the high-byte mask on page crossings.
         case "tas": case "shy": case "shx": case "ahx": {
            if (bus.monitored()) throw new UnsupportedOperationException("Unmodeled store " + mnemonic);
            ResolvedAddress dest = resolveAddress(mode);
            int address = dest.address();
            int mask = (address >>> 8) + (dest.pageCrossed() ? 0 : 1);
            if(mnemonic.equals("tas")) sp = a & x;
            int value = mask & switch(mnemonic) {
               case "shy" -> y;
               case "shx" -> x;
               default -> a & x;
            };
            if(dest.pageCrossed()) address = (value << 8) | (address & 255);
            write8(address, value);
            return;
         }

         default:
            super.executeExtended(opcode);
      }
   }
}
