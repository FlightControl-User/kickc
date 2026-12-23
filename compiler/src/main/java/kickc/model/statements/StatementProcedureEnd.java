package kickc.model.statements;

import kickc.model.Comment;
import kickc.model.values.ProcedureRef;
import kickc.model.Program;

import java.util.List;

/**
 * Procedure declaration in SSA
 */
public class StatementProcedureEnd extends StatementBase {

   private ProcedureRef procedure;

   public StatementProcedureEnd(ProcedureRef procedure, StatementSource source, List<Comment> comments) {
      super(source, comments);
      this.procedure = procedure;
   }

   public ProcedureRef getProcedure() {
      return procedure;
   }

   @Override
   public String toString(Program program, boolean aliveInfo) {
      return super.idxString() + "endproc // " + procedure.getFullName() + "()" + (aliveInfo ? super.aliveString(program) : "");
   }
}
