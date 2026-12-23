package kickc.passes;

import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.symbols.Variable;
import kickc.model.values.ScopeRef;

/**
 * Checks that no local variables with arrays and hard-coded addresses exist
 */
public class Pass1AssertNoLocalAddressArray extends Pass1Base {

   public Pass1AssertNoLocalAddressArray(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      for(Variable variable : getProgramScope().getAllVars(true)) {
         if(!ScopeRef.ROOT.equals(variable.getScope().getRef()) && variable.isArray() && variable.getMemoryAddress()!=null)
            throw new CompileError("Error! Local array variables with __address() not allowed. "+variable.toString(getProgram()));
      }
      return false;
   }
}
