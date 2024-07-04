package dk.camelot64.kickc.passes.calcs;

import dk.camelot64.kickc.model.CallGraph;
import dk.camelot64.kickc.model.ControlFlowBlock;
import dk.camelot64.kickc.model.Graph;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.iterator.ProgramValue;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.statements.StatementCallExecute;
import dk.camelot64.kickc.model.statements.StatementCallPointer;
import dk.camelot64.kickc.model.statements.StatementCalling;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Scope;
import dk.camelot64.kickc.model.symbols.Symbol;
import dk.camelot64.kickc.model.values.*;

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
