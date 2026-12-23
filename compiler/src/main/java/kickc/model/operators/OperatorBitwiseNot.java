package kickc.model.operators;

import kickc.model.CompileError;
import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;
import kickc.model.values.ConstantInteger;
import kickc.model.values.ConstantLiteral;

/** Unary bitwise Not operator (~b) */
public class OperatorBitwiseNot extends OperatorUnary {

   public OperatorBitwiseNot(int precedence) {
      super("~", "_bnot_", precedence);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral left, ProgramScope scope) {
      if(left instanceof ConstantInteger) {
         return new ConstantInteger(Math.abs(~((ConstantInteger) left).getInteger()));
      }
      throw new CompileError("Calculation not implemented " + getOperator() + " " + left );
   }

   @Override
   public SymbolType inferType(SymbolType operandType) {
      return operandType;
   }

}
