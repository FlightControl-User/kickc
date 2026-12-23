package kickc.model.operators;

import kickc.model.CompileError;
import kickc.model.types.SymbolType;
import kickc.model.values.ConstantLiteral;

/** Binary SetWord1 Operator ( w word1= b ) */
public class OperatorSetWord1 extends OperatorBinary {

   public OperatorSetWord1(int precedence) {
      super("word1=", "_setword1_", precedence, false);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral left, ConstantLiteral right) {
      throw new CompileError("Calculation not implemented " + left + " " + getOperator() + " " + right);
   }

   @Override
   public SymbolType inferType(SymbolType left, SymbolType right) {
      return left;
   }

}
