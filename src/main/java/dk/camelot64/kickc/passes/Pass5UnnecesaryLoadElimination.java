package dk.camelot64.kickc.passes;

import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.asm.AsmChunk;
import dk.camelot64.kickc.asm.AsmInstruction;
import dk.camelot64.kickc.asm.AsmLine;
import dk.camelot64.kickc.asm.AsmProgramStaticRegisterValues;
import dk.camelot64.kickc.asm.AsmProgramStaticRegisterValues.AsmRegisterValues;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.synthesis.FragmentGlobalAliases;
import dk.camelot64.kickc.model.Program;

import java.util.List;
import java.util.ListIterator;
import java.util.function.Function;

/**
 * Maps out register values entering all instructions. Removes unnecessary loads / clears / sets
 */
public class Pass5UnnecesaryLoadElimination extends Pass5AsmOptimization {

   /** One row per load. Prefer the register itself, then a native transfer in table order. */
   private record LoadRule(String mnemonic, RegisterId reg,
                           Function<AsmRegisterValues, String> immediate,
                           Function<AsmRegisterValues, String> memory) {
      boolean matches(AsmRegisterValues values, String operand, CpuAddressingMode mode) {
         if(mode == CpuAddressingMode.IMM)
            return AsmProgramStaticRegisterValues.matchImm(immediate.apply(values), operand);
         return operand != null && operand.equals(memory.apply(values));
      }
   }

   private static final List<LoadRule> LOADS = List.of(
         new LoadRule("lda", RegisterId.A, AsmRegisterValues::getA, AsmRegisterValues::getaMem),
         new LoadRule("ldx", RegisterId.X, AsmRegisterValues::getX, AsmRegisterValues::getxMem),
         new LoadRule("ldy", RegisterId.Y, AsmRegisterValues::getY, AsmRegisterValues::getyMem),
         new LoadRule("ldz", RegisterId.Z, AsmRegisterValues::getZ, AsmRegisterValues::getzMem));

   private final FragmentGlobalAliases aliases;

   public Pass5UnnecesaryLoadElimination(Program program) {
      super(program);
      this.aliases = new FragmentGlobalAliases(program);
   }

   @Override
   public boolean optimize() {
      AsmProgramStaticRegisterValues staticValues = new AsmProgramStaticRegisterValues(getAsmProgram(), aliases);
      boolean modified = false;

      for(AsmChunk chunk : getAsmProgram().getChunks()) {
         List<AsmLine> lines = chunk.getLines();
         ListIterator<AsmLine> lineIt = lines.listIterator();
         while(lineIt.hasNext()) {
            AsmLine line = lineIt.next();
            if(line instanceof AsmInstruction) {
               AsmInstruction instruction = (AsmInstruction) line;
               if(instruction.isNoOptimize()) {
                  continue;
               }
               CpuOpcode cpuOpcode = instruction.getCpuOpcode();

               AsmRegisterValues values = staticValues.getValues(instruction);
               String mnemonic = cpuOpcode.getMnemonic();
               if(("clc".equals(mnemonic) && Boolean.FALSE.equals(values.getFlagC()))
                     || ("sec".equals(mnemonic) && Boolean.TRUE.equals(values.getFlagC()))) {
                  modified |= remove(lineIt);
                  continue;
               }

               CpuAddressingMode mode = cpuOpcode.getAddressingMode();
               if(mode != CpuAddressingMode.IMM && mode != CpuAddressingMode.ZP && mode != CpuAddressingMode.ABS)
                  continue;
               for(LoadRule load : LOADS) {
                  if(!load.mnemonic().equals(mnemonic)) continue;
                  String operand = instruction.getOperand1();
                  if(load.matches(values, operand, mode)) {
                     // A matching register can still have stale flags, e.g. after INC
                     // on a different byte between STA tmp and LDA tmp / BEQ.
                     if(readsLoadFlags(lines, lineIt.nextIndex())) break;
                     // A reload also sets N/Z. Only extend elimination across a proven
                     // indirect store if both flags are overwritten before observation.
                     if(mode == CpuAddressingMode.ZP && values.reusedGlobal(instruction)) {
                        if(!lineIt.hasNext() || !(lines.get(lineIt.nextIndex()) instanceof AsmInstruction next)) break;
                        var effects = next.getCpuOpcode().getClobber();
                        if(!effects.isFlagN() || !effects.isFlagZ()) break;
                     }
                     modified |= remove(lineIt);
                     break;
                  }
                  for(LoadRule source : LOADS) {
                     if(source == load || !source.matches(values, operand, mode)) continue;
                     var transfer = new MicroOp.Transfer(source.reg(), load.reg())
                           .opcode(getAsmProgram().getTargetCpu().getCpu65xx());
                     if(transfer == null) continue;
                     getLog().append("Replacing instruction " + instruction + " with " + transfer.getMnemonic());
                     instruction.setCpuOpcode(transfer);
                     instruction.setOperand1(null);
                     modified = true;
                     break;
                  }
                  break;
               }
            }
         }
      }
      return modified;
   }

   /** A fragment may use just the N/Z side effects of a load to test a value. */
   private static boolean readsLoadFlags(List<AsmLine> lines, int start) {
      boolean negative = true;
      boolean zero = true;
      for(int i = start; i < lines.size() && (negative || zero); i++) {
         if(!(lines.get(i) instanceof AsmInstruction next)) continue;
         CpuOpcode opcode = next.getCpuOpcode();
         switch(opcode.getMnemonic()) {
            case "beq", "bne", "lbeq", "lbne" -> { if(zero) return true; }
            case "bmi", "bpl", "lbmi", "lbpl" -> { if(negative) return true; }
            case "php" -> { return true; }
         }
         negative &= !opcode.getClobber().isFlagN();
         zero &= !opcode.getClobber().isFlagZ();
      }
      return false;
   }

}
