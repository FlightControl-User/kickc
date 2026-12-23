package kickc.passes.unwinding;

import kickc.model.Graph;
import kickc.model.Initializers;
import kickc.model.InternalError;
import kickc.model.Program;
import kickc.model.statements.Statement;
import kickc.model.symbols.ArraySpec;
import kickc.model.symbols.ProgramScope;
import kickc.model.symbols.StructDefinition;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeStruct;
import kickc.model.values.LValue;
import kickc.model.values.MemsetValue;
import kickc.model.values.RValue;

import java.util.ListIterator;

/** Value Source for a zero value. */
public class ValueSourceZero extends ValueSourceBase {

   private final SymbolType symbolType;
   private final ArraySpec arraySpec;

   public ValueSourceZero(SymbolType symbolType, ArraySpec arraySpec) {
      this.symbolType = symbolType;
      this.arraySpec = arraySpec;
   }

   @Override
   public SymbolType getSymbolType() {
      return symbolType;
   }

   @Override
   public ArraySpec getArraySpec() {
      return arraySpec;
   }

   @Override
   protected boolean isStructClassic() {
      return getSymbolType() instanceof SymbolTypeStruct;
   }

   @Override
   public RValue getSimpleValue(ProgramScope programScope) {
      return Initializers.createZeroValue(new Initializers.ValueTypeSpec(getSymbolType()), null);
   }

   @Override
   public ValueSource getMemberUnwinding(String memberName, Program program, ProgramScope programScope, Statement currentStmt, ListIterator<Statement> stmtIt, Graph.Block currentBlock) {
      StructDefinition structDefinition = ((SymbolTypeStruct) getSymbolType()).getStructDefinition(programScope);
      final SymbolType memberType = structDefinition.getMember(memberName).getType();
      final ArraySpec memberArraySpec = structDefinition.getMember(memberName).getArraySpec();
      return new ValueSourceZero(memberType, memberArraySpec);
   }

   @Override
   public LValue getBulkLValue(ProgramScope scope) {
      throw new InternalError("Not a legal LValue!");
   }

   @Override
   public RValue getBulkRValue(ProgramScope scope) {
      return new MemsetValue(getByteSize(scope), getSymbolType());
   }

}
