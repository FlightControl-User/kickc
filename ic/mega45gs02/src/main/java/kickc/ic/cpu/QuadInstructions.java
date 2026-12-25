package kickc.ic.cpu;

import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;

import static kickc.ic.CpuEngine.*;

/** 45GS02 instructions with the NEG NEG prefix. Q aliases A, X, Y, Z from low to high. */
final class QuadInstructions {
   private QuadInstructions() {}

   static void execute(MegaEngine cpu, CpuOpcode opcode) {
      String mnemonic = opcode.getMnemonic();
      boolean implied = opcode.getAddressingMode() == CpuAddressingMode.NON;
      int address = implied ? 0 : cpu.resolveWriteAddress(opcode.getAddressingMode());
      int q = cpu.getAccumulator() | cpu.getX() << 8 | cpu.getY() << 16 | cpu.getZ() << 24;
      if(mnemonic.equals("stq")) {
         // Both NEG prefixes execute. The second restores A and sets N/Z from that byte.
         cpu.setZN(cpu.getAccumulator());
         writeQuad(cpu, address, q);
         return;
      }

      int operand = implied ? q : readQuad(cpu, address);
      switch(mnemonic) {
         case "ldq" -> setQ(cpu, operand);
         case "andq" -> setQ(cpu, q & operand);
         case "orq" -> setQ(cpu, q | operand);
         case "eorq" -> setQ(cpu, q ^ operand);
         case "adcq", "sbcq" -> {
            if(cpu.getFlag(FLAG_DECIMAL))
               throw new UnsupportedOperationException(mnemonic + " is reserved in decimal mode");
            int rhs = mnemonic.equals("sbcq") ? ~operand : operand;
            long sum = Integer.toUnsignedLong(q) + Integer.toUnsignedLong(rhs) + (cpu.getFlag(FLAG_CARRY) ? 1 : 0);
            cpu.setFlag(FLAG_CARRY, sum > 0xffff_ffffL);
            cpu.setFlag(FLAG_OVERFLOW, ((q ^ (int) sum) & (rhs ^ (int) sum)) < 0);
            setQ(cpu, (int) sum);
         }
         case "cpq" -> {
            cpu.setFlag(FLAG_CARRY, Integer.compareUnsigned(q, operand) >= 0);
            setQuadZN(cpu, q - operand);
         }
         case "bitq" -> {
            cpu.setFlag(FLAG_ZERO, (q & operand) == 0);
            cpu.setFlag(FLAG_NEGATIVE, operand < 0);
            cpu.setFlag(FLAG_OVERFLOW, (operand & 0x4000_0000) != 0);
         }
         default -> {
            int result = modify(cpu, mnemonic, operand);
            if(implied) {
               setQ(cpu, result);
            } else {
               writeQuad(cpu, address, result);
               setQuadZN(cpu, result);
            }
         }
      }
   }

   private static int modify(MegaEngine cpu, String mnemonic, int value) {
      int carry = cpu.getFlag(FLAG_CARRY) ? 1 : 0;
      return switch(mnemonic) {
         case "inq" -> value + 1;
         case "deq" -> value - 1;
         case "aslq", "rolq" -> {
            cpu.setFlag(FLAG_CARRY, value < 0);
            yield (value << 1) | (mnemonic.equals("rolq") ? carry : 0);
         }
         case "asrq", "lsrq", "rorq" -> {
            cpu.setFlag(FLAG_CARRY, (value & 1) != 0);
            if(mnemonic.equals("asrq")) yield value >> 1;
            yield (value >>> 1) | (mnemonic.equals("rorq") ? carry << 31 : 0);
         }
         default -> throw new UnsupportedOperationException("Unsupported quad instruction " + mnemonic);
      };
   }

   private static void setQ(MegaEngine cpu, int value) {
      cpu.setAccumulator(value);
      cpu.setX(value >>> 8);
      cpu.setY(value >>> 16);
      cpu.setZ(value >>> 24);
      setQuadZN(cpu, value);
   }

   private static void setQuadZN(MegaEngine cpu, int value) {
      cpu.setFlag(FLAG_ZERO, value == 0);
      cpu.setFlag(FLAG_NEGATIVE, value < 0);
   }

   private static int readQuad(MegaEngine cpu, int address) {
      return cpu.read8(address) | cpu.read8(address + 1) << 8
            | cpu.read8(address + 2) << 16 | cpu.read8(address + 3) << 24;
   }

   private static void writeQuad(MegaEngine cpu, int address, int value) {
      for(int i = 0; i < 4; i++) cpu.write8(address + i, value >>> (8 * i));
   }
}
