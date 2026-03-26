package dk.camelot64.kickc.model;

import dk.camelot64.kickc.model.values.ScopeRef;

import java.util.*;

/**
 * Conservative, statement-local conflict summaries used for cheap uplift prechecks.
 */
public class RegisterUpliftLocalConflictSummary {

   private final Map<ScopeRef, List<StatementSummary>> summariesByScope;

   public RegisterUpliftLocalConflictSummary() {
      this.summariesByScope = new LinkedHashMap<>();
   }

   public void addStatementSummary(
         ScopeRef scope,
         Integer statementIndex,
         Set<LiveRangeEquivalenceClass> referencedClasses,
         Set<LiveRangeEquivalenceClass> assignedClasses,
         Set<LiveRangeEquivalenceClass> aliveClasses,
         Set<Registers.Register> alwaysClobberedRegisters) {
      StatementSummary summary = new StatementSummary(
            statementIndex,
            copy(referencedClasses),
            copy(assignedClasses),
            copy(aliveClasses),
            copy(alwaysClobberedRegisters));
      summariesByScope.computeIfAbsent(scope, ignored -> new ArrayList<>()).add(summary);
   }

   public Collection<StatementSummary> getSummaries(ScopeRef scope) {
      return summariesByScope.getOrDefault(scope, Collections.emptyList());
   }

   public Collection<StatementSummary> getSummaries(Set<ScopeRef> scopes) {
      if(scopes == null || scopes.isEmpty()) {
         return Collections.emptyList();
      }
      List<StatementSummary> result = new ArrayList<>();
      for(ScopeRef scope : scopes) {
         result.addAll(getSummaries(scope));
      }
      return result;
   }

   public Collection<StatementSummary> getAllSummaries() {
      List<StatementSummary> result = new ArrayList<>();
      for(List<StatementSummary> scopeSummaries : summariesByScope.values()) {
         result.addAll(scopeSummaries);
      }
      return result;
   }

   private static <T> Set<T> copy(Set<T> values) {
      if(values == null || values.isEmpty()) {
         return Collections.emptySet();
      }
      return Collections.unmodifiableSet(new LinkedHashSet<>(values));
   }

   public static class StatementSummary {
      private final Integer statementIndex;
      private final Set<LiveRangeEquivalenceClass> referencedClasses;
      private final Set<LiveRangeEquivalenceClass> assignedClasses;
      private final Set<LiveRangeEquivalenceClass> aliveClasses;
      private final Set<Registers.Register> alwaysClobberedRegisters;

      public StatementSummary(
            Integer statementIndex,
            Set<LiveRangeEquivalenceClass> referencedClasses,
            Set<LiveRangeEquivalenceClass> assignedClasses,
            Set<LiveRangeEquivalenceClass> aliveClasses,
            Set<Registers.Register> alwaysClobberedRegisters) {
         this.statementIndex = statementIndex;
         this.referencedClasses = referencedClasses;
         this.assignedClasses = assignedClasses;
         this.aliveClasses = aliveClasses;
         this.alwaysClobberedRegisters = alwaysClobberedRegisters;
      }

      public Integer getStatementIndex() {
         return statementIndex;
      }

      public Set<LiveRangeEquivalenceClass> getReferencedClasses() {
         return referencedClasses;
      }

      public Set<LiveRangeEquivalenceClass> getAssignedClasses() {
         return assignedClasses;
      }

      public Set<LiveRangeEquivalenceClass> getAliveClasses() {
         return aliveClasses;
      }

      public Set<Registers.Register> getAlwaysClobberedRegisters() {
         return alwaysClobberedRegisters;
      }
   }
}


