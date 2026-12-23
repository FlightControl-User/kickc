package kickc.model.operators;

import kickc.model.InternalError;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeConversion;
import kickc.model.types.SymbolTypeInteger;
import kickc.model.types.SymbolTypePointer;
import kickc.model.values.*;

/** Binary minus Operator ( x - y ) */
public class OperatorMinus extends OperatorBinary {

   public OperatorMinus(int precedence) {
      super("-", "_minus_", precedence, false);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral left, ConstantLiteral right) {
      if(left instanceof ConstantEnumerable && right instanceof ConstantEnumerable) {
         long val = ((ConstantEnumerable) left).getInteger() - ((ConstantEnumerable) right).getInteger();
         return new ConstantInteger(val);
      }
      throw new InternalError("Calculation not implemented " + left + " " + getOperator() + " " + right);
   }

   @Override
   public SymbolType inferType(SymbolType type1, SymbolType type2) {
      // Handle pointer types
      if(type1 instanceof SymbolTypePointer && SymbolType.isInteger(type2)) {
         return new SymbolTypePointer(((SymbolTypePointer) type1).getElementType());
      } else if(type1 instanceof SymbolTypePointer && type2 instanceof SymbolTypePointer) {
         return SymbolType.WORD;
      }
      // Handle numeric types through proper promotion
      if(SymbolType.isInteger(type1) && SymbolType.isInteger(type2)) {
         return SymbolTypeConversion.convertedMathType((SymbolTypeInteger) type1, (SymbolTypeInteger) type2);
      }
      throw new InternalError("Type inference case not handled " + type1 + " " + getOperator() + " " + type2);
   }

}
