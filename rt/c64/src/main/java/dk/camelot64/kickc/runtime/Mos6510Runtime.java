package dk.camelot64.kickc.runtime;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuOpcode;

import static dk.camelot64.cpufamily6502.CpuAddressingMode.*;

/** NMOS execution from RT with the 6510's on-chip data direction register and I/O latch. */
public abstract class Mos6510Runtime extends InProcess6502Runtime {
   private int direction;
   private int latch;

   protected Mos6510Runtime() {
      super(false);
      setBreakStopsExecution(false);
   }

   protected final void copy6510StateFrom(Mos6510Runtime source) {
      copyCpuStateFrom(source);
      direction = source.direction;
      latch = source.latch;
   }

   @Override
   public void resetTo(int address) {
      super.resetTo(address);
      direction = latch = 0;
      setStatus(0x24);
      setStackPointer(0xfd);
   }

   @Override
   public void resetFromVector() {
      // Reset the port before sampling the vector, even if firmware was banked out.
      resetTo(0);
      advance(7);
      setProgramCounter(read(0xfffc) | read(0xfffd) << 8);
   }

   protected abstract int portInputs();

   /** Effective I/O lines, including pull-ups on pins configured as inputs. */
   public final int processorPort() {
      return (direction & latch) | (~direction & portInputs() & 0x3f);
   }

   protected abstract int busRead(int address, boolean peek);
   protected abstract void busWrite(int address, int value);

   private int access(int address, boolean peek) {
      return switch(address) {
         case 0 -> direction;
         case 1 -> processorPort();
         default -> busRead(address, peek);
      };
   }

   @Override
   public final int peek(int address) {
      return access(address & 0xffff, true);
   }

   @Override
   public final int read(int address) {
      return access(address & 0xffff, false);
   }

   @Override
   public final void write(int address, int value) {
      switch(address & 0xffff) {
         case 0 -> direction = value & 255;
         case 1 -> latch = value & 255;
         default -> busWrite(address & 0xffff, value & 255);
      }
   }

   @Override
   protected boolean emulateDummyWrites() {
      return true;
   }

   @Override
   protected boolean returnedFromProgram(boolean service) {
      return false;
   }

   @Override
   protected boolean hostKernalVisible() {
      return false;
   }

   // Encodings absent from the compiler's opcode list. Leave JAM as an explicit stop.
   private static final Aliases EXTRA = new Aliases();

   private static final class Aliases extends Cpu65xx {
      private final CpuOpcode[] table = new CpuOpcode[256];

      private Aliases() {
         super("6510 aliases", false);
         for(int code : new int[]{0x1a, 0x3a, 0x5a, 0x7a, 0xda, 0xfa})
            addOpcode(code, "nop", NON, 2, "");
         for(int code : new int[]{0x80, 0x82, 0x89, 0xc2, 0xe2})
            addOpcode(code, "nop", IMM, 2, "");
         for(int code : new int[]{0x04, 0x44, 0x64})
            addOpcode(code, "nop", ZP, 3, "");
         for(int code : new int[]{0x14, 0x34, 0x54, 0x74, 0xd4, 0xf4})
            addOpcode(code, "nop", ZPX, 4, "");
         addOpcode(0x0c, "nop", ABS, 4, "");
         for(int code : new int[]{0x1c, 0x3c, 0x5c, 0x7c, 0xdc, 0xfc})
            addOpcode(code, "nop", ABX, 4.5, "");
         addOpcode(0xeb, "sbc", IMM, 2, "Acvnz");
         for(CpuOpcode opcode : getAllOpcodes()) table[opcode.getOpcode()[0]] = opcode;
      }
   }

   @Override
   protected CpuOpcode decodeOpcode(int code) {
      CpuOpcode opcode = super.decodeOpcode(code);
      return opcode == null ? EXTRA.table[code] : opcode;
   }
}
