package kickc.model.operators;

import kickc.model.CompileError;
import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;
import kickc.model.values.ConstantInteger;
import kickc.model.values.ConstantLiteral;

/** Unary Cast to unsigned number  operator ( (unumber) x ) */
public class OperatorCastUNumber extends OperatorCast {

   public OperatorCastUNumber(int precedence) {
      super("((unumber))", "_unumber_", precedence, SymbolType.UNUMBER);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral value, ProgramScope scope) {
      if(value instanceof ConstantInteger)
         return new ConstantInteger(((ConstantInteger) value).getValue(), SymbolType.UNUMBER);
      throw new CompileError("Calculation not implemented " + getOperator() + " " + value );
   }

   @Override
   public SymbolType inferType(SymbolType operandType) {
      return SymbolType.UNUMBER;
   }
}
