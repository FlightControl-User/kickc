package dk.camelot64.kickc.asm;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.model.PhiTransitions;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.statements.StatementSource;
import dk.camelot64.kickc.model.values.ScopeRef;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;

/**
 * A list of asm chunks of an ASM program.
 */
public class AsmChunks {

   /**
    * The lines of the chunk.
    */
   private List<AsmChunk> chunks;

   public AsmChunks() {
      this.chunks = new ArrayList<AsmChunk>();
   }

   public void addChunk(AsmChunk asmChunk) {
      chunks.add(asmChunk);
   }

   public String toString() {
      StringBuilder asm = new StringBuilder();
      for(AsmChunk asmChunk : chunks) {
         asm.append(asmChunk.toString());
      }
      return asm.toString();
   }
}
