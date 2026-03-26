package dk.camelot64.kickc.model;

import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A lightweight snapshot of variable register allocations for a fixed set of equivalence classes.
 * <p>
 * Phase 3 uplift optimization: instead of calling {@code Pass4RegistersFinalize.allocate(false, false)}
 * (which iterates ALL equivalence classes and ALL variables in the program) on every combination
 * attempt, we capture a baseline snapshot once per scope and restore only the affected variables
 * between attempts. This reduces the per-combination reset cost from O(all ECs) to O(scope ECs).
 * </p>
 */
public class AllocationSnapshot {

   /** Saved allocation per variable reference. */
   private final Map<VariableRef, Registers.Register> saved;

   private AllocationSnapshot(Map<VariableRef, Registers.Register> saved) {
      this.saved = saved;
   }

   /**
    * Capture the current {@link Variable#getAllocation()} value for every variable
    * in the given equivalence classes.
    *
    * @param equivalenceClasses The equivalence classes to cover (typically one uplift scope)
    * @param symbolInfos Used for variable lookup
    * @return A snapshot ready for repeated restores
    */
   public static AllocationSnapshot capture(Collection<LiveRangeEquivalenceClass> equivalenceClasses, SymbolInfos symbolInfos) {
      Map<VariableRef, Registers.Register> saved = new LinkedHashMap<>();
      for(LiveRangeEquivalenceClass ec : equivalenceClasses) {
         for(VariableRef varRef : ec.getVariables()) {
            Variable variable = symbolInfos.getVariable(varRef);
            saved.put(varRef, variable.getAllocation());
         }
      }
      return new AllocationSnapshot(saved);
   }

   /**
    * Restore all captured variable allocations to their snapshot values.
    * This is the fast per-combination replacement for a full {@code Pass4RegistersFinalize.allocate(false,false)}.
    *
    * @param symbolInfos Used for variable lookup
    */
   public void restore(SymbolInfos symbolInfos) {
      for(Map.Entry<VariableRef, Registers.Register> entry : saved.entrySet()) {
         Variable variable = symbolInfos.getVariable(entry.getKey());
         variable.setAllocation(entry.getValue());
      }
   }
}

