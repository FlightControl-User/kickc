package kickc.passes;

import kickc.model.CompileError;
import kickc.model.ProcedureCompilation;
import kickc.model.Program;
import kickc.model.StatementSequence;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementJump;
import kickc.model.symbols.Label;
import kickc.model.symbols.Procedure;
import kickc.model.values.LabelRef;

/**
 * Assert that all jump labels exist
 */
public class Pass1AssertJumpLabels extends Pass1Base {

   public Pass1AssertJumpLabels(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      for(Procedure procedure : getProgram().getScope().getAllProcedures(true)) {
         if(procedure.isDeclaredIntrinsic())
            continue;
         final ProcedureCompilation procedureCompilation = getProgram().getProcedureCompilation(procedure.getRef());
         StatementSequence statementSequence = procedureCompilation.getStatementSequence();
         for(Statement statement : statementSequence.getStatements()) {
            if(statement instanceof StatementJump) {
               LabelRef jumpLabel = ((StatementJump) statement).getDestination();
               Label label = getProgramScope().getLabel(jumpLabel);
               if(label==null) {
                  throw new CompileError("goto label undefined '"+jumpLabel.getLocalName()+"'", statement);
               }
            }
         }
      }

      return false;
   }

}
