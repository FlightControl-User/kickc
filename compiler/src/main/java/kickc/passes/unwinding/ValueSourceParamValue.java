package kickc.passes.unwinding;

import kickc.model.Graph;
import kickc.model.InternalError;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.symbols.ArraySpec;
import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;
import kickc.model.values.LValue;
import kickc.model.values.ParamValue;
import kickc.model.values.RValue;
import kickc.model.values.VariableRef;

import java.util.ListIterator;

/** A parameter value list. */
public class ValueSourceParamValue extends ValueSourceBase {

   private final ValueSource valueSource;

   public ValueSourceParamValue(ValueSource valueSource) {
      this.valueSource = valueSource;
   }

   public ValueSource getValueSource() {
      return valueSource;
   }

   @Override
   public SymbolType getSymbolType() {
      return valueSource.getSymbolType();
   }

   @Override
   public ArraySpec getArraySpec() {
      return null;
   }

   @Override
   protected boolean isStructClassic() {
      return false;
   }

   @Override
   public RValue getSimpleValue(ProgramScope programScope) {
      return new ParamValue((VariableRef) valueSource.getSimpleValue(programScope));
   }

   @Override
   public LValue getBulkLValue(ProgramScope scope) {
      throw new InternalError("Not a bulk value");
   }

   @Override
   public RValue getBulkRValue(ProgramScope scope) {
      throw new InternalError("Not a bulk value");
   }

   @Override
   public ValueSource getMemberUnwinding(String memberName, Program program, ProgramScope programScope, Statement currentStmt, ListIterator<Statement> stmtIt, Graph.Block currentBlock) {
      final ValueSource memberUnwinding = valueSource.getMemberUnwinding(memberName, program, programScope, currentStmt, stmtIt, currentBlock);
      return new ValueSourceParamValue(memberUnwinding);
   }

}
