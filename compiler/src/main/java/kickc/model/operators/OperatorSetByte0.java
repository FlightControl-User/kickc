package kickc.model.operators;

import kickc.model.CompileError;
import kickc.model.types.SymbolType;
import kickc.model.values.ConstantLiteral;

/** Binary SetByte0 Operator ( w byte0= b ) */
public class OperatorSetByte0 extends OperatorBinary {

   public OperatorSetByte0(int precedence) {
      super("byte0=", "_setbyte0_", precedence, false);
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
