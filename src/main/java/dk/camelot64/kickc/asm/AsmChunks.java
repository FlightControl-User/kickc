package dk.camelot64.kickc.asm;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.model.PhiTransitions;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.statements.StatementSource;
import dk.camelot64.kickc.model.values.ScopeRef;

import java.util.*;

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

   public AsmChunks(List<AsmChunk> asmChunks) {
      this.chunks = asmChunks;
   }

   public void addChunk(AsmChunk asmChunk) {
      chunks.add(asmChunk);
   }

   public Collection<AsmChunk> getChunks() {
      return chunks;
   }

   /** Get ASM chunk by source identifier.
    *
    * @param source The source indicator to get the chunk for
    * @return The chunk with the line that has the passed source. Null if not found
    */
   public AsmChunk getChunkSource(String source) {
      for(AsmChunk chunk : chunks) {
         if(chunk.getSource().equals(source)) {
            return chunk;
         }
      }
      return null;
   }

   /** Get all ASM chunks from the start till source identifier, the source chunk is not included!
    *
    * @param source The source indicator to get the chunks
    * @return The chunks with the lines till the passed source. Null if not found
    */
   public AsmChunks getChunksTillSource(String source) {
      AsmChunks chunksScope = new AsmChunks();
      for(AsmChunk chunk : chunks) {
         if(chunk.getSource().equals(source)) {
            return chunksScope;
         }
         chunksScope.addChunk(chunk);
      }
      return chunksScope;
   }

   /** Get all ASM chunks from a source till a source identifier, the source1 chunk is not included!
    *
    * @param source1 The source indicator from the chunks
    * @param source2 The source indicator till the chunks
    * @return The chunks between the passed sources. Null if not found
    */
   public AsmChunks getChunksFromSourceTillSource(String source1, String source2) {
      AsmChunks chunksScope = new AsmChunks();
      boolean source1Found = false;
      for(AsmChunk chunk : chunks) {
         if(chunk.getSource().equals(source1)) {
            source1Found = true;
            continue;
         }
         if(chunk.getSource().equals(source2)) {
            return chunksScope;
         }
         if(source1Found)
            chunksScope.addChunk(chunk);
      }
      return chunksScope;
   }

   /** Get all ASM chunks from the source identifier till the end, exclusive the source.
    *
    * @param source The source indicator to get the chunks from.
    * @return The chunks with the lines from the passed source till the end. Null if not found
    */
   public AsmChunks getChunksFromSourceExclusive(String source) {
      AsmChunks chunksScope = new AsmChunks();
      boolean sourceFound = false;
      for(AsmChunk chunk : chunks) {
         if(chunk.getSource().equals(source)) {
            sourceFound = true;
            continue;
         }
         if(sourceFound)
            chunksScope.addChunk(chunk);
      }
      return chunksScope;
   }

   /** Get ASM chunk by scope and potential source identifier.
    *
    * @param scopeRef The scope reference indicator to get the chunk for
    * @return The chunk with the line that has the passed source. Null if not found
    */
   public AsmChunks getChunksScope(ScopeRef scopeRef) {
      AsmChunks chunksScope = new AsmChunks();
      for(AsmChunk chunk : chunks) {
         if(chunk.getScopeLabel().equals(scopeRef.getLocalName())) {
            chunksScope.addChunk(chunk);
         }
      }
      return chunksScope;
   }


   public String toString() {
      StringBuilder asm = new StringBuilder();
      for(AsmChunk asmChunk : chunks) {
         asm.append(asmChunk.toString());
      }
      return asm.toString();
   }
}
