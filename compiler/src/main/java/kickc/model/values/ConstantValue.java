package kickc.model.values;

import kickc.model.symbols.ProgramScope;
import kickc.model.types.SymbolType;

/** A constant value. The value might be calculated through a constant expression. */
public interface ConstantValue extends RValue {

   SymbolType getType(ProgramScope scope);

   ConstantLiteral calculateLiteral(ProgramScope scope);

}
