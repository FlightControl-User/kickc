package kickc.passes;

import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementReturn;
import kickc.model.symbols.Procedure;
import kickc.model.symbols.Scope;
import kickc.model.values.ScopeRef;

/** Asserts that the program does not contain returns with values in PHI-call procedures (as they have been replaced with assignments) */
public class Pass2AssertNoReturnValues extends Pass2SsaAssertion {

   public Pass2AssertNoReturnValues(Program program) {
      super(program);
   }

   @Override
   public void check() throws AssertionFailed {
      for(var block : getGraph().getAllBlocks()) {
         ScopeRef blockScopeRef = block.getScope();
         Scope scope = getScope().getScope(blockScopeRef);
         if(scope instanceof Procedure) {
            Procedure procedure = (Procedure) scope;
            if(Procedure.CallingConvention.PHI_CALL.equals(procedure.getCallingConvention())) {
               for(Statement statement : block.getStatements()) {
                  if(statement instanceof StatementReturn) {
                     StatementReturn aReturn = (StatementReturn) statement;
                     if(aReturn.getValue() != null) {
                        throw new AssertionFailed("No return values allowed! " + aReturn);
                     }
                  }
               }
            }
         }
      }
   }

}
