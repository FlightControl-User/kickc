package kickc.passes;

import kickc.model.CompileError;
import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementLValue;
import kickc.model.symbols.Variable;
import kickc.model.values.VariableRef;

/**
 * Checks that no-modify variables are not assigned
 */
public class Pass1AssertNoModifyVars extends Pass1Base {

   public Pass1AssertNoModifyVars(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      for(var statement : getGraph().getAllStatements()) {
         if (statement instanceof StatementLValue) {
            StatementLValue statementLValue = (StatementLValue) statement;
            if (!statementLValue.isInitialAssignment()
                && statementLValue.getlValue() instanceof VariableRef) {
               Variable assignedVar = getProgramScope().getVariable(
                   (VariableRef) statementLValue.getlValue());
               if (assignedVar.isNoModify()) {
                  throw new CompileError(
                      "const variable may not be modified! " + assignedVar.toString(), statement);
               }
            }
         }
      }
      return false;
   }
}
