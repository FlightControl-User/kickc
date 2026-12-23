package kickc.passes.calcs;

import kickc.CompileLog;
import kickc.model.ControlFlowGraph;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.symbols.ProgramScope;

/**
 * Pass N Calculation base class
 */
public abstract class PassNCalcBase<Data> {

   private Program program;

   public PassNCalcBase(Program program) {
      this.program = program;
   }

   public abstract Data calculate();

   public Program getProgram() {
      return program;
   }

   public ProgramScope getScope() {
      return program.getScope();
   }

   public CompileLog getLog() {
      return program.getLog();
   }

   public Graph getGraph() {
      return program.getGraph();
   }

}
