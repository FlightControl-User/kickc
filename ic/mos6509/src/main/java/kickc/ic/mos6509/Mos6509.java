package kickc.ic.mos6509;

import kickc.cpu.Cpu65xx;
import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;
import kickc.ic.BankedCpu;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.cpu.Mos6502XCycles;
import kickc.ic.cpu.Mos6502XInstructions;

import java.util.List;

/**
 * The MOS 6509 adds four bank pins to an NMOS 6502. The data cycles of
 * LDA/STA (zp),Y select the second register, including the speculative read
 * before page correction. Pointer, stack and vector fetches use register 0.
 * @see <a href="https://vice-emu.sourceforge.io/vice_1.html">CBM-II banking</a>
 */
public final class Mos6509 implements CpuModule {
   private static final Cpu65xx INSTRUCTIONS = new Mos6502XInstructions("mos6509");
   private static final CpuOpcode[] DECODE = new CpuOpcode[256];
   static {
      for(CpuOpcode op : INSTRUCTIONS.getAllOpcodes()) DECODE[op.getOpcode()[0]] = op;
   }

   @Override public String id() { return "mos6509"; }
   @Override public List<String> aliases() { return List.of("6509"); }
   @Override public Cpu65xx instructionSet() { return INSTRUCTIONS; }
   @Override public CpuEngine create(CpuBus bus) { return new Engine(bus); }

   private static final class Engine extends Mos6502XCycles implements BankedCpu {
      private int execution = 15, indirect = 15;
      private boolean indirectAccess;

      Engine(CpuBus bus) { super(bus, DECODE); }

      @Override public void reset(int start) {
         super.reset(start);
         execution = indirect = 15;
         indirectAccess = false;
      }

      @Override public void startFromResetVector() {
         execution = indirect = 15;
         sp = 0xfd;
         p = FLAG_UNUSED | FLAG_INTERRUPT_DISABLE;
         bus.advance(7);
         super.startFromResetVector();
      }

      @Override public void copyStateFrom(CpuEngine source) {
         var other = (Engine)source;
         super.copyStateFrom(other);
         execution = other.execution;
         indirect = other.indirect;
      }

      @Override public int executionBank() { return execution; }
      @Override public int indirectBank() { return indirect; }
      @Override public int currentBank() { return indirectAccess ? indirect : execution; }

      @Override public int readBank(int register) {
         return switch(register) {
            case 0 -> execution;
            case 1 -> indirect;
            default -> throw new IllegalArgumentException("Invalid 6509 register " + register);
         };
      }

      @Override public void writeBank(int register, int value) {
         switch(register) {
            case 0 -> execution = value & 15;
            case 1 -> indirect = value & 15;
            default -> throw new IllegalArgumentException("Invalid 6509 register " + register);
         }
      }

      @Override protected int readData(CpuAddressingMode mode, String mnemonic, int address) {
         // Even the dummy read before STA must select the destination bank.
         // A spurious read of bank 15:$DE07 during the RAM test acknowledges
         // the keyboard timer interrupt before its handler can run.
         indirectAccess = mode == CpuAddressingMode.IZY && (mnemonic.equals("lda") || mnemonic.equals("sta"));
         try {
            return super.readData(mode, mnemonic, address);
         } finally {
            indirectAccess = false;
         }
      }

      @Override protected void storeAccumulator(CpuAddressingMode mode, int address) {
         indirectAccess = mode == CpuAddressingMode.IZY;
         try {
            super.storeAccumulator(mode, address);
         } finally {
            indirectAccess = false;
         }
      }
   }
}
