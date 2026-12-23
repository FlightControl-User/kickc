package kickc.model.operators;

import kickc.model.types.SymbolType;
import kickc.model.values.ConstantBool;
import kickc.model.values.ConstantLiteral;

/** Binary logic or Operator ( x || y ) */
public class OperatorLogicOr extends OperatorBinary {

   public OperatorLogicOr(int precedence) {
      super("||", "_or_", precedence, true);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral left, ConstantLiteral right) {
      return new ConstantBool(getBool(left) || getBool(right));
   }

   @Override
   public SymbolType inferType(SymbolType left, SymbolType right) {
      return SymbolType.BOOLEAN;
   }

}
