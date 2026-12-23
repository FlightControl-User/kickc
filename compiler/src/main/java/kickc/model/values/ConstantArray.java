package kickc.model.values;

import kickc.model.types.SymbolType;

/**
 * An array initialized with constant values.
 */
public interface ConstantArray extends ConstantValue {

   SymbolType getElementType();

   ConstantValue getSize();

}
