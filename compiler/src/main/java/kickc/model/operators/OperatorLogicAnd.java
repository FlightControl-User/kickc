package kickc.model.operators;

import kickc.model.types.SymbolType;
import kickc.model.values.ConstantBool;
import kickc.model.values.ConstantLiteral;

/** Binary logic and Operator ( x && y ) */
public class OperatorLogicAnd extends OperatorBinary {

   public OperatorLogicAnd(int precedence) {
      super("&&", "_and_", precedence, true);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral left, ConstantLiteral right) {
      return new ConstantBool(getBool(left) && getBool(right));
   }

   @Override
   public SymbolType inferType(SymbolType left, SymbolType right) {
      return SymbolType.BOOLEAN;
   }


}
