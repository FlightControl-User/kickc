package kickc.model.values;

import kickc.model.InternalError;
import kickc.model.symbols.Variable;

/** A reference to a variable from the symbol table */
public class VariableRef extends SymbolVariableRef implements RValue, LValue {

   public VariableRef(String fullName) {
      super(fullName);
   }

   public VariableRef(Variable variable) {
      this(variable.getFullName());
      if(!variable.isVariable())
         throw new InternalError("VariableRef not allowed for non-variable "+variable.toString());
   }

}