package kickc.passes;

import kickc.model.GraphBaseVisitor;
import kickc.model.Program;
import kickc.model.statements.StatementLabel;

/** Asserts that the graph contains no label statements */
public class Pass2AssertNoLabels extends Pass2SsaAssertion {

   public Pass2AssertNoLabels(Program program) {
      super(program);
   }

   @Override
   public void check() throws AssertionFailed {

      GraphBaseVisitor<Void> checkCalls = new GraphBaseVisitor<Void>() {

         @Override
         public Void visitJumpTarget(StatementLabel jumpTarget) {
            throw new AssertionFailed("No label statements allowed! " + jumpTarget);
         }
      };
      checkCalls.visitGraph(getGraph());
   }

}
