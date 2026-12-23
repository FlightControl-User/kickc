package kickc.passes;

import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.symbols.Variable;

/** Pass that checks that all variables declared have a definition*/
public class Pass1AssertVariableDefined extends Pass1Base {

   public Pass1AssertVariableDefined(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      for(Variable var : getProgramScope().getAllVars(true)) {
         if(var.isDeclarationOnly() && !var.isAsmImportLibraryGlobal())
            throw new CompileError("Error! Variable is declared but never defined: " +  var.getFullName());
      }
      return false;
   }

}
