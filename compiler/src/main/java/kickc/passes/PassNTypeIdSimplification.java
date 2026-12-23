package kickc.passes;

import kickc.model.Program;
import kickc.model.iterator.ProgramExpressionIterator;
import kickc.model.iterator.ProgramExpressionUnary;
import kickc.model.operators.OperatorTypeId;
import kickc.model.operators.Operators;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeInference;
import kickc.model.values.ConstantRef;
import kickc.model.values.RValue;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Converts typeid() operators to constants
 */
public class PassNTypeIdSimplification extends Pass2SsaOptimization {

   public PassNTypeIdSimplification(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      AtomicBoolean modified = new AtomicBoolean(false);
      ProgramExpressionIterator.execute(getProgram(), (programExpression, currentStmt, stmtIt, currentBlock) -> {
         if(programExpression instanceof ProgramExpressionUnary) {
            ProgramExpressionUnary unary = (ProgramExpressionUnary) programExpression;
            if(Operators.TYPEID.equals(unary.getOperator())) {
               RValue rValue = unary.getOperand();
               SymbolType symbolType = SymbolTypeInference.inferType(getProgramScope(), rValue);
               if(SymbolType.VAR.equals(symbolType) || SymbolType.NUMBER.equals(symbolType)) {

               }  else {
                  getLog().append("Resolving typeid() " + currentStmt.toString(getProgram(), false));
                  ConstantRef typeIDConstantVar = OperatorTypeId.getTypeIdConstantVar(getProgramScope(), symbolType);
                  unary.set(typeIDConstantVar);
                  modified.set(true);
               }
            }
         }
      });

      return modified.get();
   }
}
