package kickc.ic.cpu;

import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;

public final class HudsonEngine extends CmosEngine {
   private final int[] memoryPageRegisters = new int[8];

   public HudsonEngine(CpuBus bus) {
      super(bus);
   }

   @Override public void reset(int start) {
      super.reset(start);
      java.util.Arrays.fill(memoryPageRegisters, 0);
      p = 0;
   }

   @Override public void copyStateFrom(CpuEngine source) {
      super.copyStateFrom(source);
      System.arraycopy(((HudsonEngine) source).memoryPageRegisters, 0, memoryPageRegisters, 0, memoryPageRegisters.length);
   }

   @Override protected int normalizeStatus(int status) { return status & 255; }

   @Override protected boolean immediateBitSetsNV() { return true; }

   @Override protected void bitUpdateFlags(int old, int value) {
      setNV(old);
      setFlag(FLAG_ZERO, value == 0);
   }

   @Override public void execute(CpuOpcode opcode) {
      String mnemonic = opcode.getMnemonic();
      boolean transfer = getFlag(FLAG_UNUSED);
      setFlag(FLAG_UNUSED, false);
      switch(mnemonic) {
         case "cla" -> a = 0;
         case "clx" -> x = 0;
         case "cly" -> y = 0;
         case "sax" -> { int tmp = a; a = x; x = tmp; }
         case "say" -> { int tmp = a; a = y; y = tmp; }
         case "sxy" -> { int tmp = x; x = y; y = tmp; }
         case "bsr" -> {
            int offset = (byte)fetch8();
            push16(pc - 1);
            pc = (pc + offset) & 0xffff;
         }
         case "set" -> setFlag(FLAG_UNUSED, true);
         case "adc", "sbc", "and", "ora", "eor" -> {
            if(transfer) {
               int saved = a;
               a = read8(x);
               super.execute(opcode);
               write8(x, a);
               a = saved;
               bus.advance(3);
            } else super.execute(opcode);
         }
         case "tst" -> {
            int mask = fetch8();
            int address = switch(opcode.getAddressingMode()) {
               case IZP -> fetch8();
               case IZPX -> (fetch8() + x) & 255;
               case IAB -> fetch16();
               case IABX -> (fetch16() + x) & 0xffff;
               default -> throw new IllegalStateException("Invalid TST mode");
            };
            int value = read8(address);
            setNV(value);
            setFlag(FLAG_ZERO, (mask & value) == 0);
         }
         case "tam", "tma" -> {
            // Preserve mapper register readback while RT memory stays flat.
            int mask = fetch8();
            for(int i = 0; i < 8; i++) {
               if((mask & (1 << i)) == 0) continue;
               if(mnemonic.equals("tam")) memoryPageRegisters[i] = a;
               else a = memoryPageRegisters[i];
            }
         }
         case "tii", "tdd", "tin", "tia" -> blockTransfer(mnemonic, (int) opcode.getCycles());
         case "st0", "st1", "st2" -> fetch8(); // No external video controller in RT.
         case "csh", "csl" -> { /* The runner controls the clock. */ }
         default -> super.execute(opcode);
      }
   }

   private void blockTransfer(String mnemonic, int chargedCycles) {
      int source = fetch16();
      int destination = fetch16();
      int length = fetch16();
      if(length == 0) length = 65536;
      push8(y);
      push8(a);
      push8(x);
      int step = mnemonic.equals("tdd") ? -1 : 1;
      for(int i = 0; i < length; i++) {
         int offset = switch(mnemonic) {
            case "tin" -> 0;
            case "tia" -> i & 1;
            default -> i * step;
         };
         write8(destination + offset, read8(source + i * step));
      }
      x = pop8();
      a = pop8();
      y = pop8();
      bus.advance(17 + 6 * length - chargedCycles);
   }
}
