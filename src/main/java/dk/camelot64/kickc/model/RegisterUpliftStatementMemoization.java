package dk.camelot64.kickc.model;

import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.*;

/**
 * Phase 4 cache for statement-local uplift evaluation.
 *
 * Key: statement index + local EC/register assignment pattern.
 * Value: statement-local outcome (clobber mask or missing fragment).
 */
public class RegisterUpliftStatementMemoization {

   private final Map<Key, Result> statementResults;

   public RegisterUpliftStatementMemoization() {
      this.statementResults = new LinkedHashMap<>();
   }

   public Result get(Key key) {
      return statementResults.get(key);
   }

   public void put(Key key, Result result) {
      statementResults.put(key, result);
   }

   public static Key buildKey(Integer statementIndex, Collection<LiveRangeEquivalenceClass> keyClasses, Program program) {
      List<String> classAssignments = new ArrayList<>();
      SymbolInfos symbolInfos = program.getSymbolInfos();
      for(LiveRangeEquivalenceClass ec : keyClasses) {
         if(ec.getVariables().isEmpty()) continue;
         VariableRef varRef = ec.getVariables().get(0);
         Variable variable = symbolInfos.getVariable(varRef);
         Registers.Register allocation = variable.getAllocation();
         classAssignments.add(varRef + "=" + (allocation == null ? "-" : allocation.toString()));
      }
      Collections.sort(classAssignments);
      return new Key(statementIndex, classAssignments);
   }

   public static Result clobber(Collection<Registers.Register> clobberedRegisters) {
      return new Result(clobberedRegisters, null);
   }

   public static Result missingFragment(String fragmentSignature) {
      return new Result(Collections.emptySet(), fragmentSignature);
   }

   public static class Key {
      private final Integer statementIndex;
      private final List<String> classAssignments;

      public Key(Integer statementIndex, List<String> classAssignments) {
         this.statementIndex = statementIndex;
         this.classAssignments = classAssignments;
      }

      @Override
      public boolean equals(Object o) {
         if(this == o) return true;
         if(o == null || getClass() != o.getClass()) return false;
         Key key = (Key) o;
         return Objects.equals(statementIndex, key.statementIndex) && Objects.equals(classAssignments, key.classAssignments);
      }

      @Override
      public int hashCode() {
         return Objects.hash(statementIndex, classAssignments);
      }
   }

   public static class Result {
      private final Set<Registers.Register> clobberedRegisters;
      private final String missingFragmentSignature;

      private Result(Collection<Registers.Register> clobberedRegisters, String missingFragmentSignature) {
         this.clobberedRegisters = Collections.unmodifiableSet(new LinkedHashSet<>(clobberedRegisters));
         this.missingFragmentSignature = missingFragmentSignature;
      }

      public Set<Registers.Register> getClobberedRegisters() {
         return clobberedRegisters;
      }

      public String getMissingFragmentSignature() {
         return missingFragmentSignature;
      }

      public boolean isMissingFragment() {
         return missingFragmentSignature != null;
      }
   }
}

