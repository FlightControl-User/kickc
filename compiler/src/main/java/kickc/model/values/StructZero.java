package kickc.model.values;

import kickc.model.ConstantNotLiteral;
import kickc.model.Program;
import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeStruct;

/**
 * An zero-filled struct.
 */
public class StructZero implements ConstantValue {

   private SymbolTypeStruct typeStruct;

   public StructZero(SymbolTypeStruct typeStruct) {
      this.typeStruct = typeStruct;
   }

   public SymbolTypeStruct getTypeStruct() {
      return typeStruct;
   }

   @Override
   public SymbolType getType(ProgramScope scope) {
      return typeStruct;
   }

   @Override
   public ConstantLiteral calculateLiteral(ProgramScope scope) {
      throw ConstantNotLiteral.getException();
   }

   @Override
   public String toString(Program program) {
      return "{}";
   }
}
