package kickc.passes;

/**
 * If any block starts with a call to another method (or it is empty) - add an initial NOP operation (empty phi block).
 * This ensures that the live range propagation can propagate from method out to caller properly.
 */

import kickc.model.Comment;
import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementCalling;
import kickc.model.statements.StatementPhiBlock;

import java.util.List;

public class Pass3AddNopBeforeCallOns extends Pass2Base {

   public Pass3AddNopBeforeCallOns(Program program) {
      super(program);
   }

   /**
    * Create index numbers for all statements in the control flow graph.
    */
   public void generate() {
      for(var block : getProgram().getGraph().getAllBlocks()) {
         List<Statement> statements = block.getStatements();
         if(statements.size() == 0) {
            statements.add(0, new StatementPhiBlock(Comment.NO_COMMENTS));
            getLog().append("Adding NOP phi() at start of " + block.getLabel());
         } else {
            Statement firstStmt = statements.get(0);
            if(firstStmt instanceof StatementCalling) {
               statements.add(0, new StatementPhiBlock(Comment.NO_COMMENTS));
               getLog().append("Adding NOP phi() at start of " + block.getLabel());
            }
         }
      }
   }

}
