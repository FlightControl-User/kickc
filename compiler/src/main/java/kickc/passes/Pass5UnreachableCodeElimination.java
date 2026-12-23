package kickc.passes;

import kickc.asm.AsmChunk;
import kickc.asm.AsmComment;
import kickc.asm.AsmInstruction;
import kickc.asm.AsmLine;
import kickc.model.Program;

import java.util.ListIterator;

/**
 * Optimize assembler code by removing anything following an RTS or JMP (meaning they will never execute.) - until the next label/scope occurs.
 * Such JMP's can occur when double JMP's are eliminated
 */
public class Pass5UnreachableCodeElimination extends Pass5AsmOptimization {

   public Pass5UnreachableCodeElimination(Program program) {
      super(program);
   }

   public boolean optimize() {
      boolean optimized = false;

      // Find RTS/JMP followed by code
      boolean afterExit = false;
      for(AsmChunk chunk : getAsmProgram().getChunks()) {
         ListIterator<AsmLine> lineIt = chunk.getLines().listIterator();
         while(lineIt.hasNext()) {
            AsmLine line = lineIt.next();
            if(line instanceof AsmInstruction) {
               if(afterExit) {
                  getLog().append("Removing unreachable instruction " + line.toString());
                  lineIt.remove();
                  optimized = true;
               } else {
                  AsmInstruction asmInstruction = (AsmInstruction) line;
                  if(asmInstruction.getCpuOpcode().getMnemonic().equals("rts") || asmInstruction.getCpuOpcode().getMnemonic().equals("jmp")) {
                     afterExit = true;
                  }
               }
            } else if(line instanceof AsmComment) {
               // ignore comments
            } else {
               afterExit = false;
            }
         }
      }

      return optimized;
   }
}
