package kickc.model.symbols;

import kickc.model.Program;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeTypeDefScope;

public class TypeDefsScope extends Scope {

   public TypeDefsScope(String name, Scope parentScope) {
      super(name, parentScope, parentScope.getSegmentData());
   }

   @Override
   public SymbolType getType() {
      return new SymbolTypeTypeDefScope();
   }

   @Override
   public String toString(Program program) {
      return "typedefs";
   }
}
