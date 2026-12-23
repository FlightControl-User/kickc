package kickc.model.symbols;

import kickc.model.values.SymbolRef;
import kickc.model.types.SymbolType;
import kickc.model.values.Value;

/** A Symbol (variable, jump label, etc.) */
public interface Symbol extends Value {

   String getLocalName();

   String getFullName();

   SymbolType getType();

   Scope getScope();

   void setScope(Scope scope);

   int getScopeDepth();

   SymbolRef getRef();

   Procedure getContainingProcedure();
}
