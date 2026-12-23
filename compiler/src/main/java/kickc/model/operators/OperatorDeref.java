package kickc.model.operators;

import kickc.model.CompileError;
import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypePointer;
import kickc.model.values.ConstantLiteral;

/** Unary Pointer Dereference Operator (*p) */
public class OperatorDeref extends OperatorUnary {

   public OperatorDeref(int precedence) {
      super("*", "_deref_", precedence);
   }

   @Override
   public ConstantLiteral calculateLiteral(ConstantLiteral operand, ProgramScope scope) {
      throw new CompileError("Calculation not implemented " + getOperator() + " " + operand );
   }

   @Override
   public SymbolType inferType(SymbolType operandType) {
      if(operandType instanceof SymbolTypePointer) {
         return ((SymbolTypePointer) operandType).getElementType();
      }
      throw new CompileError("Type error: Dereferencing a non-pointer " + operandType);
   }

}
