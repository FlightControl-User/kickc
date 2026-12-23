package kickc.passes.unwinding;

import kickc.model.Graph;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.symbols.ArraySpec;
import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeStruct;
import kickc.model.values.CastValue;
import kickc.model.values.LValue;
import kickc.model.values.RValue;

import java.util.ListIterator;

/**
 * A cast of a simple value
 */
public class ValueSourceCastValue extends ValueSourceBase {

   private final SymbolType toType;
   private final ValueSource subValueSource;

   public ValueSourceCastValue(SymbolType toType, ValueSource subValueSource) {
      this.toType = toType;
      this.subValueSource = subValueSource;
   }

   @Override
   public SymbolType getSymbolType() {
      return toType;
   }

   @Override
   public ArraySpec getArraySpec() {
      return null;
   }

   @Override
   protected boolean isStructClassic() {
      return getSymbolType() instanceof SymbolTypeStruct;
   }

   @Override
   public RValue getSimpleValue(ProgramScope programScope) {
      return new CastValue(toType, subValueSource.getSimpleValue(programScope));
   }

   @Override
   public LValue getBulkLValue(ProgramScope scope) {
      throw new InternalError("Not a valid LValue!");
   }

   @Override
   public RValue getBulkRValue(ProgramScope scope) {
      throw new InternalError("Not supported ");
   }

   @Override
   public ValueSource getMemberUnwinding(String memberName, Program program, ProgramScope programScope, Statement currentStmt, ListIterator<Statement> stmtIt, Graph.Block currentBlock) {
      throw new InternalError("Not supported ");
   }
}
