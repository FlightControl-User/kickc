package kickc.passes;

import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.ProcedureModifiedVars;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementCalling;
import kickc.model.statements.StatementLValue;
import kickc.model.symbols.Procedure;
import kickc.model.values.LValue;
import kickc.model.values.ProcedureRef;
import kickc.model.values.ScopeRef;
import kickc.model.values.VariableRef;

import java.util.*;

/** Find all variables from an outer scope modified in an inner scope (ie. a procedure) */
public class Pass1ModifiedVarsAnalysis extends Pass1Base {

   public Pass1ModifiedVarsAnalysis(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      Map<ProcedureRef, Set<VariableRef>> modified = new LinkedHashMap<>();
      Collection<Procedure> allProcedures = getProgramScope().getAllProcedures(true);
      for(Procedure procedure : allProcedures) {
         Set<VariableRef> modifiedVars = getModifiedVars(procedure, new HashSet<>());
         modified.put(procedure.getRef(), modifiedVars);
      }
      getProgram().setProcedureModifiedVars(new ProcedureModifiedVars(modified));
      return false;
   }

   /**
    * Get all outside variables modified by a procedure (or any sub-procedure called by the procedure).
    *
    * @param procedure The procedure to examine
    * @return All variables declared outside the procedure modified inside the procedure.
    */
   private Set<VariableRef> getModifiedVars(Procedure procedure, Set<ProcedureRef> visited) {
      // Avoid recursion
      if(visited.contains(procedure.getRef()))
         return new LinkedHashSet<>();
      visited.add(procedure.getRef());

      Set<VariableRef> modified = new LinkedHashSet<>();
      ScopeRef procScope = procedure.getRef();
      List<Graph.Block> procBlocks = getProgram().getGraph().getScopeBlocks(procScope);
      for(var block : procBlocks) {
         for(Statement statement : block.getStatements()) {
            if(statement instanceof StatementLValue) {
               LValue lValue = ((StatementLValue) statement).getlValue();
               if(lValue instanceof VariableRef) {
                  VariableRef var = (VariableRef) lValue;
                  if(!var.getScopeNames().equals(procScope.getFullName())) {
                     modified.add(var);
                  }
               }
               if(statement instanceof StatementCalling) {
                  ProcedureRef called = ((StatementCalling) statement).getProcedure();
                  Procedure calledProc = getProgramScope().getProcedure(called);
                  modified.addAll(getModifiedVars(calledProc, visited));
               }
            }
         }
      }
      return modified;
   }


}
