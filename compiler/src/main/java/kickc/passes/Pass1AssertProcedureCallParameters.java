package kickc.passes;

import kickc.model.CompileError;
import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementCall;
import kickc.model.symbols.Procedure;
import kickc.model.symbols.Variable;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeConversion;
import kickc.model.types.SymbolTypeInference;
import kickc.model.types.SymbolTypePointer;
import kickc.model.values.ConstantInteger;
import kickc.model.values.RValue;

import java.util.List;

/**
 * Asserts that all calls have parameters of the types that the procedure expects
 */
public class Pass1AssertProcedureCallParameters extends Pass1Base {

   public Pass1AssertProcedureCallParameters(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      for(var block : getGraph().getAllBlocks()) {
         for(Statement statement : block.getStatements()) {
            if(statement instanceof StatementCall) {
               StatementCall call = (StatementCall) statement;
               Procedure procedure = getProgramScope().getProcedure(call.getProcedure());
               List<Variable> declParameters = procedure.getParameters();
               List<RValue> callParameters = call.getParameters();
               if(callParameters.size()!=declParameters.size()) {
                  throw new CompileError("Wrong number of parameters in call "+call.toString(getProgram(), false)+" expected "+procedure.toString(getProgram()), statement);
               }
               for(int i = 0; i < declParameters.size(); i++) {
                  Variable declParameter = declParameters.get(i);
                  RValue callParameter = callParameters.get(i);
                  SymbolType callParameterType = SymbolTypeInference.inferType(getProgramScope(), callParameter);
                  SymbolType declParameterType = declParameter.getType();

                  if(declParameterType instanceof SymbolTypePointer) {
                     if(callParameter instanceof ConstantInteger && ((ConstantInteger) callParameter).getInteger().equals(0L))
                        // A null-pointer assignment is OK!
                        continue;
                  }
                  if(!SymbolTypeConversion.assignmentTypeMatch(declParameterType, callParameterType)) {
                     throw new CompileError("Parameters type mismatch in call "+call.toString(getProgram(), true, false)+" expected "+procedure.toString(getProgram(), true), statement);
                  }
               }
            }
         }
      }

      return false;
   }


}
