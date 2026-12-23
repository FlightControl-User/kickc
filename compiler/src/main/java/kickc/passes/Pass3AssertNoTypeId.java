package kickc.passes;

import kickc.model.InternalError;
import kickc.model.Program;
import kickc.model.iterator.ProgramValueIterator;
import kickc.model.operators.Operators;
import kickc.model.values.ConstantUnary;
import kickc.model.values.Value;

/**
 * Assert that no typeid() expressions exist in the code anymore (they must have been resolved to constants in phase 1-2)
 */
public class Pass3AssertNoTypeId extends Pass2SsaAssertion {

   public Pass3AssertNoTypeId(Program program) {
      super(program);
   }

   @Override
   public void check() throws AssertionFailed {
      ProgramValueIterator.execute(getProgram(), (programValue, currentStmt, stmtIt, currentBlock) -> {
         Value value = programValue.get();
         if(value instanceof ConstantUnary) {
            if(Operators.TYPEID.equals(((ConstantUnary) value).getOperator())) {
               throw new InternalError(
                     "Error! Typeid() not resolved during compile. " +
                           "\n statement: " + currentStmt.toString(getProgram(), false)
                     , currentStmt.getSource()
               );
            }
         }
      });
   }
}
