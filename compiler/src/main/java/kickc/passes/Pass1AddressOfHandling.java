package kickc.passes;

import kickc.model.Program;
import kickc.model.iterator.ProgramExpressionIterator;
import kickc.model.iterator.ProgramExpressionUnary;
import kickc.model.iterator.ProgramValueIterator;
import kickc.model.operators.Operators;
import kickc.model.statements.Statement;
import kickc.model.symbols.Procedure;
import kickc.model.symbols.Symbol;
import kickc.model.symbols.Variable;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeStruct;
import kickc.model.values.ConstantSymbolPointer;
import kickc.model.values.RValue;
import kickc.model.values.SymbolRef;
import kickc.model.values.Value;

/**
 * Update variables properly if address-of is used
 */
public class Pass1AddressOfHandling extends Pass2SsaOptimization {

   public Pass1AddressOfHandling(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      // Expressions using & operator
      ProgramExpressionIterator.execute(getProgram(), (programExpression, currentStmt, stmtIt, currentBlock) -> {
         if(Operators.ADDRESS_OF.equals(programExpression.getOperator())) {
            RValue rValue = ((ProgramExpressionUnary) programExpression).getOperand();
            updateAddressOfValue(rValue, currentStmt);
         }
      });
      ProgramValueIterator.execute(getProgram(), (programValue, currentStmt, stmtIt, currentBlock) -> {
         if(programValue.get() instanceof ConstantSymbolPointer) {
            // Values containing constant pointers
            Value value = ((ConstantSymbolPointer) programValue.get()).getToSymbol();
            updateAddressOfValue(value, currentStmt);
         }
      });
      return false;
   }

   /**
    * Modify variable/procedure affected by address-of
    *
    * @param value The value affected by address-of
    * @param currentStmt The current statement
    */
   private void updateAddressOfValue(Value value, Statement currentStmt) {
      if(value instanceof SymbolRef) {
         Symbol toSymbol = getProgramScope().getSymbol((SymbolRef) value);
         final String stmtStr = currentStmt == null ? toSymbol.toString(getProgram()) : currentStmt.toString(getProgram(), false);
         if(toSymbol instanceof Variable) {
            final Variable variable = (Variable) toSymbol;
            if(!variable.isNoModify() && !variable.isVolatile()) {
               if(variable.getArraySpec() != null)
                  return;

               if(variable.getType() instanceof SymbolTypeStruct) {
                  variable.setKind(Variable.Kind.LOAD_STORE);
                  SymbolType typeQualified = variable.getType().getQualified(true, variable.getType().isNomodify());
                  variable.setType(typeQualified);
                  variable.setStructUnwind(false);
                  getLog().append("Setting struct to load/store in variable affected by address-of " + stmtStr);
                  //getLog().append("Setting struct to load/store in variable affected by address-of: " + variable.toString() + " in " + stmtStr);
               } else {
                  variable.setKind(Variable.Kind.LOAD_STORE);
                  SymbolType typeQualified = variable.getType().getQualified(true, variable.getType().isNomodify());
                  variable.setType(typeQualified);
                  getLog().append("Setting inferred volatile on symbol affected by address-of " + stmtStr);
                  //getLog().append("Setting inferred volatile on symbol affected by address-of: " + variable.toString() + " in " + stmtStr);
               }
            }
         } else if(toSymbol instanceof Procedure procedure) {
            if(procedure.getParameters().size() > 0 || !SymbolType.VOID.equals(procedure.getReturnType())) {
               procedure.setCallingConvention(Procedure.CallingConvention.STACK_CALL);
               getLog().append("Setting inferred __stackcall on procedure affected by address-of " + toSymbol.toString(getProgram()) + " caused by statement " + stmtStr);
            }
         }
      }
   }


}
