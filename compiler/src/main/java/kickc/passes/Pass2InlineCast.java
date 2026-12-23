package kickc.passes;

import kickc.model.Program;
import kickc.model.operators.OperatorCast;
import kickc.model.statements.StatementAssignment;
import kickc.model.types.SymbolType;
import kickc.model.values.CastValue;

/** Convert unary cast operator to CastValue */
public class Pass2InlineCast extends Pass2SsaOptimization {

   public Pass2InlineCast(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      boolean optimized = false;
      for(var statement : getGraph().getAllStatements()) {
         if(statement instanceof StatementAssignment assignment) {
            if(assignment.getrValue1()==null && assignment.getOperator() instanceof OperatorCast) {
               SymbolType toType = ((OperatorCast) assignment.getOperator()).getToType();
               assignment.setrValue2(new CastValue(toType, assignment.getrValue2()));
               assignment.setOperator(null);
               getLog().append("Inlining cast "+assignment.toString(getProgram(), false));
               optimized = true;
            }
         }
      }
      return optimized;
   }


}
