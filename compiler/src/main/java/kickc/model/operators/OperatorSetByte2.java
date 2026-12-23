package kickc.model.operators;

import kickc.model.CompileError;
import kickc.model.types.SymbolType;
import kickc.model.values.ConstantLiteral;

/** Binary SetByte2 Operator ( w byte2= b ) */
public class OperatorSetByte2 extends OperatorBinary {

   public OperatorSetByte2(int precedence) {
      super("byte2=", "_setbyte2_", precedence, false);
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
