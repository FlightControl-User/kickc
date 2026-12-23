package kickc.passes;

import kickc.model.CallGraph;
import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.symbols.Procedure;
import kickc.model.values.ScopeRef;

import java.util.Collection;

/** Asserts that the program has no recursive calls */
public class Pass1AssertNoRecursion extends Pass1Base {

   public Pass1AssertNoRecursion(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      CallGraph callGraph = getProgram().getCallGraph();
      Collection<Procedure> procedures = getProgramScope().getAllProcedures(true);
      for(Procedure procedure : procedures) {
         Collection<ScopeRef> recursiveCalls = callGraph.getRecursiveCalls(procedure.getRef());
         if(recursiveCalls.contains(procedure.getRef()) && !Procedure.CallingConvention.STACK_CALL.equals(procedure.getCallingConvention())) {
            throw new CompileError("ERROR! Recursion not allowed! Occurs in " + procedure.getRef());
         }
      }
      return false;
   }


}
