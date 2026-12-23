package kickc.model.operators;

import kickc.model.CompileError;
import kickc.model.ConstantNotLiteral;
import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;
import kickc.model.values.*;

/** Unary Cast to double word operator ( (dword) x ) */
public class OperatorCastDWord extends OperatorCast {

   public OperatorCastDWord(int precedence) {
      super("((dword))", "_dword_", precedence, SymbolType.DWORD);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral value, ProgramScope scope) {
      if(value instanceof ConstantInteger) {
         return new ConstantInteger(0xffffffffL & ((ConstantInteger) value).getValue(), SymbolType.DWORD);
      } else if(value instanceof ConstantChar) {
         return new ConstantInteger(((ConstantChar) value).getInteger(), SymbolType.DWORD);
      } else if(value instanceof ConstantPointer) {
         return new ConstantInteger(0xffff & ((ConstantPointer) value).getLocation(), SymbolType.DWORD);
      } else if(value instanceof ConstantString) {
         throw ConstantNotLiteral.getException();
      }
      throw new CompileError("Calculation not implemented " + getOperator() + " " + value );
   }


   @Override
   public SymbolType inferType(SymbolType operandType) {
      return SymbolType.DWORD;
   }
}
