package kickc.passes;

import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.iterator.ProgramValueIterator;
import kickc.model.symbols.Scope;
import kickc.model.symbols.Symbol;
import kickc.model.values.ForwardVariableRef;
import kickc.model.values.Value;

/** Pass that resolves all forward variable references - and fails if they cannot be resolved*/
public class Pass1ResolveForwardReferences extends Pass1Base {

   public Pass1ResolveForwardReferences(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      ProgramValueIterator.execute(getGraph(), (programValue, currentStmt, stmtIt, currentBlock) -> {
         Value rValue = programValue.get();
         if(rValue instanceof ForwardVariableRef) {
            String varName = ((ForwardVariableRef) rValue).getName();
            Scope currentScope = getProgramScope().getScope(currentBlock.getScope());
            Symbol symbol = currentScope.findSymbol(varName);
            if(symbol!=null) {
               getLog().append("Resolved forward reference " + varName+" to "+symbol.toString(getProgram()));
               programValue.set(symbol.getRef());
            }  else {
               getLog().append("ERROR! Unknown variable " + varName);
               throw new CompileError("Unknown variable " + varName, currentStmt.getSource());
            }
         }
      });
      return false;
   }

}
