package kickc.passes;

import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.iterator.ProgramValueIterator;
import kickc.model.symbols.StructDefinition;
import kickc.model.symbols.Variable;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeInference;
import kickc.model.types.SymbolTypePointer;
import kickc.model.types.SymbolTypeStruct;
import kickc.model.values.StructMemberRef;

/**
 * Asserts that all struct references point to members that exist
 */
public class PassNAssertStructMembers extends Pass2SsaOptimization {

   public PassNAssertStructMembers(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      ProgramValueIterator.execute(getGraph(), (programValue, currentStmt, stmtIt, currentBlock) -> {
         if(programValue.get() instanceof StructMemberRef) {
            StructMemberRef structMemberRef = (StructMemberRef) programValue.get();
            SymbolType type = SymbolTypeInference.inferType(getProgramScope(), structMemberRef.getStruct());
            if(type instanceof SymbolTypeStruct) {
               SymbolTypeStruct structType = (SymbolTypeStruct) type;
               StructDefinition structDefinition = structType.getStructDefinition(getProgramScope());
               Variable member = structDefinition.getMember(structMemberRef.getMemberName());
               if(member==null) {
                  throw new CompileError("Unknown struct member "+structMemberRef.getMemberName()+" in struct "+ structType.toCDecl(), currentStmt);
               }
            } else {
               if(type instanceof SymbolTypePointer)
                  throw new CompileError("member '"+structMemberRef.getMemberName()+"' reference type '"+type.toCDecl()+"' is a pointer; did you mean to use '->'?", currentStmt);
               else
                  throw new CompileError("member '"+structMemberRef.getMemberName()+"' reference operator '.'/'->' applied to a non-struct", currentStmt);
            }
         }
      });
      return false;
   }


}
