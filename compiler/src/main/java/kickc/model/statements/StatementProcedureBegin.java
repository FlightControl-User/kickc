package kickc.model.statements;

import kickc.model.Comment;
import kickc.model.values.ProcedureRef;
import kickc.model.Program;

import java.util.List;

/** Procedure declaration in SSA */
public class StatementProcedureBegin extends StatementBase {

   private ProcedureRef procedure;

   private Strategy strategy;

   public StatementProcedureBegin(ProcedureRef procedure,StatementSource source, List<Comment> comments) {
      super(source, comments);
      this.procedure = procedure;
   }

   public ProcedureRef getProcedure() {
      return procedure;
   }

   public Strategy getStrategy() {
      return strategy;
   }

   public void setStrategy(Strategy strategy) {
      this.strategy = strategy;
   }

   @Override
   public String toString(Program program, boolean aliveInfo) {
      return super.idxString() + "proc " + procedure.toString(program) + (aliveInfo ? super.aliveString(program) : "");
   }

   public static enum Strategy {
      PASS_BY_REGISTER,
      INLINE
   }

}
