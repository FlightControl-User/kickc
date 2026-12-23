package kickc.model.operators;

import kickc.model.CompileError;
import kickc.model.types.SymbolType;
import kickc.model.values.ConstantLiteral;

/** Binary SetByte3 Operator ( w byte3= b ) */
public class OperatorSetByte3 extends OperatorBinary {

   public OperatorSetByte3(int precedence) {
      super("byte3=", "_setbyte3_", precedence, false);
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
