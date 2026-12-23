package kickc.model.values;

import kickc.model.Program;
import kickc.model.types.SymbolType;

/** A value pushed to the stack. */
public class StackPushValue implements LValue {

   /** The type of value being pushed. */
   private SymbolType type;

   public StackPushValue(SymbolType type) {
      this.type = type;
   }

   public SymbolType getType() {
      return type;
   }

   @Override
   public String toString(Program program) {
      return "stackpush(" + type.toCDecl() + ")";
   }
}
