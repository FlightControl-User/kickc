package kickc.model.symbols;


import kickc.model.Program;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeEnum;

public class EnumDefinition extends Scope {

   public EnumDefinition(String name, Scope parentScope) {
      super(name, parentScope, parentScope.getSegmentData());
   }

   @Override
   public SymbolType getType() {
      return new SymbolTypeEnum(this, false, false);
   }

   @Override
   public String toString(Program program) {
      return "enum-"+getFullName();
   }


}
