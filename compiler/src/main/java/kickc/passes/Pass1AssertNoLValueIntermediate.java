package kickc.passes;

import kickc.model.CompileError;
import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementLValue;
import kickc.model.values.LValue;
import kickc.model.values.LvalueIntermediate;
import kickc.model.values.VariableRef;
import kickc.passes.utils.VarAssignments;

import java.util.List;

/**
 * Asserts that all intermediate lvalues have been replaced by something else
 */
public class Pass1AssertNoLValueIntermediate extends Pass1Base {

   public Pass1AssertNoLValueIntermediate(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      for(var statement : getGraph().getAllStatements()) {
         if(statement instanceof StatementLValue) {
            LValue lValue = ((StatementLValue) statement).getlValue();
            if(lValue instanceof LvalueIntermediate) {
               VariableRef intermediateVar = ((LvalueIntermediate) lValue).getVariable();
               final List<VarAssignments.VarAssignment> varAssignments = VarAssignments.get(intermediateVar, getGraph(), getProgramScope());
               final VarAssignments.VarAssignment varAssignment = varAssignments.get(0);
               throw new CompileError("LValue is illegal. " + statement + " - definition of lValue " + varAssignment, varAssignment.getSource());
            }
         }
      }
      return false;
   }


}
