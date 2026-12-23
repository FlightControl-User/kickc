package kickc.passes.calcs;


import kickc.model.Program;
import kickc.model.SymbolInfos;
import kickc.model.symbols.ProgramScope;
import kickc.model.symbols.Scope;
import kickc.model.symbols.Symbol;
import kickc.model.values.SymbolRef;

import java.util.LinkedHashMap;

/** Create the symbol table cache */
public class PassNCalcSymbolInfos extends PassNCalcBase<SymbolInfos> {

   public PassNCalcSymbolInfos(Program program) {
      super(program);
   }

   /**
    * Create map from statement index to block
    */
   @Override
   public SymbolInfos calculate() {
      LinkedHashMap<SymbolRef, Symbol> symbolCache = new LinkedHashMap<>();
      ProgramScope scope = getProgram().getScope();
      generateCache(symbolCache, scope);
      SymbolInfos symbolInfos = new SymbolInfos(symbolCache);
      return symbolInfos;
   }

   private void generateCache(LinkedHashMap<SymbolRef, Symbol> symbolCache, Scope scope) {
      for(Symbol symbol : scope.getAllSymbols()) {
         symbolCache.put(symbol.getRef(), symbol);
         if(symbol instanceof Scope) {
            generateCache(symbolCache, (Scope) symbol);
         }
      }
   }

}
