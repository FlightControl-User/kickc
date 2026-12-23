package kickc.passes;

import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.iterator.ProgramValue;
import kickc.model.iterator.ProgramValueIterator;
import kickc.model.symbols.Variable;
import kickc.model.values.ForwardVariableRef;
import kickc.model.values.Value;
import kickc.model.values.VariableRef;

/** Asserts that the program does not contain any RValues that are forward-reference or unversioned */
public class Pass2AssertRValues extends Pass2SsaAssertion {

   public Pass2AssertRValues(Program program) {
      super(program);
   }

   @Override
   public void check() throws AssertionFailed {
      ProgramValueIterator.execute(getGraph(), (programValue, currentStmt, stmtIt, currentBlock) -> {
         Value rValue = programValue.get();
         if(rValue instanceof ForwardVariableRef) {
            throw new CompileError("No forward references allowed "+currentStmt.toString(getProgram(), false), currentStmt.getSource());
         }
         if(programValue instanceof ProgramValue.ProgramValueParamValue) {
            // ParamValues are allowed to be unversioned
            return;
         }
         if(rValue instanceof VariableRef) {
            Variable variable = getScope().getVariable((VariableRef) rValue);
            if(variable.isKindPhiMaster()) {
               throw new CompileError("No unversioned variable references allowed "+currentStmt.toString(getProgram(), false), currentStmt.getSource());
            }
         }
      });
   }

}
