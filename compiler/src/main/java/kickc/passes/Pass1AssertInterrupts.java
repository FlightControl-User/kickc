package kickc.passes;

import kickc.model.CompileError;
import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.statements.StatementCalling;
import kickc.model.symbols.Procedure;
import kickc.model.types.SymbolType;
import kickc.model.values.ProcedureRef;

/** Asserts that interrupts are never called and are not declared inline */
public class Pass1AssertInterrupts extends Pass1Base {

   public Pass1AssertInterrupts(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      for(Statement statement : getGraph().getAllStatements()) {
         if(statement instanceof StatementCalling) {
            ProcedureRef procedureRef = ((StatementCalling) statement).getProcedure();
            Procedure procedure = getProgramScope().getProcedure(procedureRef);
            if(procedure.getInterruptType() != null) {
               throw new CompileError("Interrupts cannot be called.", statement.getSource());
            }
         }
      }
      for(Procedure procedure : getProgramScope().getAllProcedures(true)) {
         if(procedure.getInterruptType()!=null) {
            if(procedure.isDeclaredInline()) {
               throw new CompileError("Interrupts cannot be inlined. " + procedure.toString());
            }
            if(procedure.getParameters().size()>0) {
               throw new CompileError("Interrupts cannot have parameters. " + procedure.toString());
            }
            if(!SymbolType.VOID.equals(procedure.getReturnType())) {
               throw new CompileError("Interrupts cannot return anything. " + procedure.toString());
            }
         }
      }
      return false;
   }


}
