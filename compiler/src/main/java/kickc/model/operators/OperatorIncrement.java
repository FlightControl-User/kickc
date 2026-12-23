package kickc.model.operators;

import kickc.model.ConstantNotLiteral;
import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;
import kickc.model.values.ConstantInteger;
import kickc.model.values.ConstantLiteral;
import kickc.model.values.ConstantPointer;

/** Unary Increment operator (++) */
public class OperatorIncrement extends OperatorUnary {

   public OperatorIncrement(int precedence) {
      super("++", "_inc_", precedence);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral operand, ProgramScope scope) {
      if(operand instanceof ConstantInteger ) {
         return new ConstantInteger(((ConstantInteger) operand).getInteger() + 1);
      } else if(operand instanceof ConstantPointer) {
         return new ConstantPointer(0xffff&(((ConstantPointer) operand).getLocation()+1), ((ConstantPointer) operand).getElementType());
      }
      throw ConstantNotLiteral.getException();
   }

   @Override
   public SymbolType inferType(SymbolType operandType) {
      return operandType;
   }
}
