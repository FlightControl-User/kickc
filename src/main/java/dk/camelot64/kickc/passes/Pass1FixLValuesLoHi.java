package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.VariableBuilder;
import dk.camelot64.kickc.model.operators.AssignmentField;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.statements.StatementAssignment;
import dk.camelot64.kickc.model.statements.StatementLValue;
import dk.camelot64.kickc.model.symbols.ProgramScope;
import dk.camelot64.kickc.model.symbols.Scope;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeInference;
import dk.camelot64.kickc.model.values.*;
import dk.camelot64.kickc.passes.utils.VarAssignments;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;

/**
 * Replaces all LValue intermediate lo/hi-assignments with a separate assignment to the modified variable.
 * <br>Example: <code>&lt;plotter = x &amp; 8 </code>
 * <br>Becomes: <code> $1 =x &amp; 8 ,  plotter = plotter lo= $1 </code>
 */
public class Pass1FixLValuesLoHi extends Pass1Base {

   public Pass1FixLValuesLoHi(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      List<VariableRef> intermediates = new ArrayList<>();

      ProgramScope programScope = getProgram().getScope();
      for(var block : getProgram().getGraph().getAllBlocks()) {
         List<Statement> statements = block.getStatements();
         ListIterator<Statement> statementsIt = statements.listIterator();
         while(statementsIt.hasNext()) {
            Statement statement = statementsIt.next();
            if(!(statement instanceof StatementLValue statementLValue) ||
                  !(statementLValue.getlValue() instanceof LvalueIntermediate intermediate))
               continue;
            final List<VarAssignments.VarAssignment> assignments = VarAssignments.get(intermediate.getVariable(), getGraph(), programScope);
            if(assignments.size() != 1)
               continue;
            final VarAssignments.VarAssignment assignment = assignments.get(0);
            if(assignment.type != VarAssignments.VarAssignment.Type.STATEMENT_LVALUE ||
                  !(assignment.statementLValue instanceof StatementAssignment read) || read.getrValue1() != null)
               continue;
            final AssignmentField field = AssignmentField.forRead(read.getOperator());
            if(field == null)
               continue;

            final Scope currentScope = programScope.getScope(block.getScope());
            fixLoHiLValue(programScope, currentScope, statementsIt, statementLValue, read.getrValue2(), field);
            intermediates.add(intermediate.getVariable());
         }
      }

      // Remove intermediates from the code
      Pass2SsaOptimization.removeAssignments(getGraph(), intermediates);
      Pass2SsaOptimization.deleteSymbols(programScope, intermediates);

      return false;
   }

   private void fixLoHiLValue(
         ProgramScope programScope,
         Scope currentScope,
         ListIterator<Statement> statementsIt,
         StatementLValue statementLValue,
         RValue intermediateValue,
         AssignmentField field) {
      // Check the storage being updated, before the read operator reduces its type to BYTE or WORD.
      final SymbolType base = SymbolTypeInference.inferType(programScope, intermediateValue);
      final int bytes = base == null ? -1 : base.getSizeBytes();
      if(bytes > 0 && !field.fits(bytes))
         throw new CompileError("Cannot assign " + field.read().getOperator().trim().toUpperCase(Locale.ROOT)
               + " to a " + bytes + "-byte value. The field requires at least " + (field.offset() + field.width())
               + " bytes.", statementLValue.getSource());

      // Let assignment put value into a tmp Var
      SymbolType type = field.read().inferType(base).getQualified(false, false);
      Variable tmpVar = VariableBuilder.createIntermediate(currentScope, type, getProgram());
      SymbolVariableRef tmpVarRef = tmpVar.getRef();
      statementLValue.setlValue((LValue) tmpVarRef);
      // Update the original lvalue with the converted field value.
      final LValue lValue = Pass0GenerateStatementSequence.copyLValue((LValue) intermediateValue);
      Statement setLoHiAssignment = new StatementAssignment(lValue, intermediateValue, field.write(), tmpVarRef, true, statementLValue.getSource(), new ArrayList<>());
      statementsIt.add(setLoHiAssignment);
      if(getLog().isVerbosePass1CreateSsa()) {
         getLog().append("Fixing lo/hi-lvalue with new tmpVar " + tmpVarRef + " " + statementLValue.toString());
      }
   }

}
