package kickc.passes;

import kickc.CompileLog;
import kickc.model.ControlFlowGraph;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.symbols.ProgramScope;

/** Base class for a compiler pass */
public class Pass2Base {

   private Program program;

   public Pass2Base(Program program) {
      this.program = program;
   }

   public CompileLog getLog() {
      return program.getLog();
   }

   public ProgramScope getSymbols() {
      return program.getScope();
   }

   public Program getProgram() {
      return program;
   }

   public Graph getGraph() { return program.getGraph(); }

}
