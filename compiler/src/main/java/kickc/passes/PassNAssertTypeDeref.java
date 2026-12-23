package kickc.passes;

import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.iterator.ProgramValueIterator;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeInference;
import kickc.model.types.SymbolTypePointer;
import kickc.model.values.PointerDereference;
import kickc.model.values.RValue;

/**
 * Asserts that all dereferenced values are pointers.
 */
public class PassNAssertTypeDeref extends Pass2SsaAssertion {

   public PassNAssertTypeDeref(Program program) {
      super(program);
   }

   @Override
   public void check() throws AssertionFailed {
      ProgramValueIterator.execute(getProgram(), (programValue, currentStmt, stmtIt, currentBlock) -> {
         if(programValue.get() instanceof PointerDereference) {
            RValue pointer = ((PointerDereference) programValue.get()).getPointer();
            SymbolType pointertype = SymbolTypeInference.inferType(getProgram().getScope(), pointer);
            if(!SymbolType.VAR.equals(pointertype) && !(pointertype instanceof SymbolTypePointer))
               throw new CompileError("Dereferencing a non-pointer type "+ pointertype.toCDecl(), currentStmt);
         }
      });
   }


}
