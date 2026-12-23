package kickc.passes;

import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.statements.StatementAssignment;
import kickc.model.symbols.Variable;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeConversion;
import kickc.model.types.SymbolTypeInference;
import kickc.model.types.SymbolTypePointer;
import kickc.model.values.AssignmentRValue;
import kickc.model.values.ConstantInteger;
import kickc.model.values.ConstantValue;
import kickc.model.values.LValue;
import kickc.model.values.RValue;

/**
 * Asserts that types match in all assignments and calculations
 */
public class PassNAssertTypeMatch extends Pass2SsaAssertion {

   public PassNAssertTypeMatch(Program program) {
      super(program);
   }

   @Override
   public void check() throws AssertionFailed {
      for(var statement : getGraph().getAllStatements()) {
         if(statement instanceof final StatementAssignment assignment) {
            checkAssignment(assignment);
         }
         // TODO: Implement checking for calls / ...
      }
      for(Variable var : getScope().getAllVars(true)) {
         if(var.getInitValue()!=null) {
            checkVarInit(var);
         }
      }

   }

   private void checkVarInit(Variable variable) {

      SymbolType lValueType = variable.getType();
      final ConstantValue rValue = variable.getInitValue();

      // Test NULL pointer assignment
      if(lValueType instanceof SymbolTypePointer) {
         if(rValue instanceof ConstantInteger && ((ConstantInteger) rValue).getInteger().equals(0L))
            // A null-pointer assignment is OK!
            return;
      }


      SymbolType rValueType = rValue.getType(getScope());
      if(SymbolTypeConversion.assignmentTypeMatch(lValueType, rValueType)) return;
      // Types do not match
      getLog().append("ERROR! Type mismatch (" + lValueType.toCDecl() + ") cannot be assigned from (" + rValueType.toCDecl() + "). In initialization of " + variable.toString(getProgram()));
      throw new CompileError("Type mismatch (" + lValueType.toCDecl() + ") cannot be assigned from (" + rValueType.toCDecl() + "). In initialization of " + variable.toString(getProgram()));
   }

   private void checkAssignment(StatementAssignment statement) {
      LValue lValue = statement.getlValue();
      SymbolType lValueType = SymbolTypeInference.inferType(getScope(), lValue);
      // Test NULL pointer assignment
      if(lValueType instanceof SymbolTypePointer) {
         final RValue rValue = statement.getrValue2();
         if(rValue instanceof ConstantInteger && ((ConstantInteger) rValue).getInteger().equals(0L))
            // A null-pointer assignment is OK!
            return;
      }

      SymbolType rValueType = SymbolTypeInference.inferType(getScope(), new AssignmentRValue(statement));
      if(SymbolTypeConversion.assignmentTypeMatch(lValueType, rValueType)) return;
      // Types do not match
      getLog().append("ERROR! Type mismatch (" + lValueType.toCDecl() + ") cannot be assigned from (" + rValueType.toCDecl() + "). In " + statement.toString(getProgram(), false));
      throw new CompileError("Type mismatch (" + lValueType.toCDecl() + ") cannot be assigned from (" + rValueType.toCDecl() + "). In " + statement.toString(getProgram(), false), statement.getSource());
   }

}
