package kickc.passes.calcs;

import kickc.model.CallGraph;
import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.iterator.ProgramValue;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementCallExecute;
import kickc.model.statements.StatementCallPointer;
import kickc.model.statements.StatementCalling;
import kickc.model.symbols.Procedure;
import kickc.model.symbols.Scope;
import kickc.model.symbols.Symbol;
import kickc.model.values.*;

/** Finds the call graph for the control flow graph - identifies all calls in all scopes and creates a graph from these. */
public class PassNCalcCallGraph extends PassNCalcBase<CallGraph> {

   public PassNCalcCallGraph(Program program) {
      super(program);
   }

   public CallGraph calculate() {
      CallGraph callGraph = new CallGraph();
      for(var block : getGraph().getAllBlocks()) {
         ScopeRef scopeRef = getScopeRef(block, getProgram());
         callGraph.addProcedure(block.getScope().getFullName());
         CallGraph.CallBlock callBlock = callGraph.getOrCreateCallBlock(scopeRef);
         for(Statement statement : block.getStatements()) {
            if(statement instanceof StatementCalling) {
               ProcedureRef procedure = ((StatementCalling) statement).getProcedure();
//               CallGraph.CallBlock callBlock = callGraph.getOrCreateCallBlock(scopeRef);
               callBlock.addCall(procedure, (StatementCalling) statement);
            }
//            if(statement instanceof StatementCallExecute) {
//               RValue rVal = ((StatementCallExecute) statement).getProcedureRVal();
//               if(rVal instanceof PointerDereferenceSimple ptrDefRefSimple) {
//                   RValue ptr = ptrDefRefSimple.getPointer();
//                   if(ptr instanceof VariableRef varRef) {
//                      String ptrName = varRef.getLocalName();
//                      if(ptrName.startsWith("putc")) {
//                        callBlock.addCall(new ProcedureRef("cputc"), (StatementCalling) statement);
//                      }
//                   }
//               }
//            }
         }
      }
      return callGraph;
   }

   /**
    * Gets a reference to the scope of a block
    *
    * @param block The block
    * @return The scope containing the block. The outermost scope has a label containing an empty string.
    */
   public static ScopeRef getScopeRef(Graph.Block block, Program program) {
      Symbol blockSymbol = program.getScope().getSymbol(block.getLabel());
      if(blockSymbol instanceof Procedure) {
         return ((Procedure) blockSymbol).getRef();
      } else {
         Scope blockScope = blockSymbol.getScope();
         return blockScope.getRef();
      }
   }


}
