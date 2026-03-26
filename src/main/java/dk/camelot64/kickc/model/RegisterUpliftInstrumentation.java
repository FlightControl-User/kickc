package dk.camelot64.kickc.model;

import dk.camelot64.kickc.model.values.ScopeRef;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Instrumentation data for register uplift.
 * Stores raw counters and nanosecond timings; formatting is only applied when building the log summary.
 */
public class RegisterUpliftInstrumentation {

   private long potentialRegisterInitializeNanos;
   private long potentialRegisterAnalysisNanos;
   private int potentialRegisterAnalysisIterations;
   private int potentialRegisterAnalysisChangedIterations;

   private long scopeInvocations;
   private long totalCombinationSpace;
   private long combinationsTested;
   private long combinationsAcceptedAndScored;
   private long overlapRejections;
   private long localPrecheckRejections;
   private long optimisticBoundRejections;
   private long missingFragmentRejections;
   private long clobberRejections;
   private long statementMemoHits;
   private long statementMemoMisses;
   private long scopeLocalCodegenAttempts;
   private long fullCodegenAttempts;

   private long allocationResetNanos;
   private long snapshotRestorations;
   private long overlapCheckNanos;
   private long localPrecheckNanos;
   private long optimisticBoundNanos;
   private long codeGenerationNanos;
   private long clobberCheckNanos;
   private long scoreCalculationNanos;
   private long scopeEvaluationNanos;
   private long adaptiveBudgetedScopes;
   private long earlyStoppedScopes;

   private final Map<ScopeRef, ScopeStats> scopeStats;

   public RegisterUpliftInstrumentation() {
      this.scopeStats = new LinkedHashMap<>();
   }

   public void reset() {
      potentialRegisterInitializeNanos = 0L;
      potentialRegisterAnalysisNanos = 0L;
      potentialRegisterAnalysisIterations = 0;
      potentialRegisterAnalysisChangedIterations = 0;
      scopeInvocations = 0L;
      totalCombinationSpace = 0L;
      combinationsTested = 0L;
      combinationsAcceptedAndScored = 0L;
      overlapRejections = 0L;
      localPrecheckRejections = 0L;
      optimisticBoundRejections = 0L;
      missingFragmentRejections = 0L;
      clobberRejections = 0L;
      statementMemoHits = 0L;
      statementMemoMisses = 0L;
      scopeLocalCodegenAttempts = 0L;
      fullCodegenAttempts = 0L;
      allocationResetNanos = 0L;
      snapshotRestorations = 0L;
      overlapCheckNanos = 0L;
      localPrecheckNanos = 0L;
      optimisticBoundNanos = 0L;
      codeGenerationNanos = 0L;
      clobberCheckNanos = 0L;
      scoreCalculationNanos = 0L;
      scopeEvaluationNanos = 0L;
      adaptiveBudgetedScopes = 0L;
      earlyStoppedScopes = 0L;
      scopeStats.clear();
   }

   public void addPotentialRegisterInitializeTime(long nanos) {
      this.potentialRegisterInitializeNanos += nanos;
   }

   public void addPotentialRegisterAnalysisIteration(long nanos, boolean changed) {
      this.potentialRegisterAnalysisIterations++;
      this.potentialRegisterAnalysisNanos += nanos;
      if(changed) {
         this.potentialRegisterAnalysisChangedIterations++;
      }
   }

   public void recordScopePreparation(ScopeRef scopeRef, Collection<LiveRangeEquivalenceClass> equivalenceClasses, RegisterPotentials registerPotentials, long combinationSpace, int effectiveCap) {
      ScopeStats scope = getScopeStats(scopeRef);
      int equivalenceClassCount = equivalenceClasses.size();
      if(equivalenceClassCount >= scope.equivalenceClassCount) {
         scope.latestPotentialRegisterProfile = buildPotentialRegisterProfile(equivalenceClasses, registerPotentials);
      }
      scope.equivalenceClassCount = Math.max(scope.equivalenceClassCount, equivalenceClassCount);
      scope.totalCombinationSpace += combinationSpace;
      scope.lastEffectiveCap = effectiveCap;
      if(effectiveCap < combinationSpace) {
         scope.adaptiveBudgetInvocations++;
         adaptiveBudgetedScopes++;
      }
      totalCombinationSpace += combinationSpace;
   }

   public void addAttemptTimings(long allocationResetNanos, long overlapCheckNanos, long localPrecheckNanos, long codeGenerationNanos, long clobberCheckNanos) {
      this.allocationResetNanos += allocationResetNanos;
      this.overlapCheckNanos += overlapCheckNanos;
      this.localPrecheckNanos += localPrecheckNanos;
      this.codeGenerationNanos += codeGenerationNanos;
      this.clobberCheckNanos += clobberCheckNanos;
   }

   public void recordSnapshotRestoration() {
      this.snapshotRestorations++;
   }

   public void addScoreTime(long scoreCalculationNanos) {
      this.scoreCalculationNanos += scoreCalculationNanos;
   }

   public void addOptimisticBoundTime(long optimisticBoundNanos) {
      this.optimisticBoundNanos += optimisticBoundNanos;
   }

   public void recordCombinationTested() {
      this.combinationsTested++;
   }

   public void recordCombinationAcceptedAndScored() {
      this.combinationsAcceptedAndScored++;
   }

   public void recordOverlapRejection() {
      this.overlapRejections++;
   }

   public void recordMissingFragmentRejection() {
      this.missingFragmentRejections++;
   }

   public void recordLocalPrecheckRejection() {
      this.localPrecheckRejections++;
   }

   public void recordOptimisticBoundRejection() {
      this.optimisticBoundRejections++;
   }

   public void recordClobberRejection() {
      this.clobberRejections++;
   }

   public void recordStatementMemoHit() {
      this.statementMemoHits++;
   }

   public void recordStatementMemoMiss() {
      this.statementMemoMisses++;
   }

   public void recordScopeLocalCodegen() {
      this.scopeLocalCodegenAttempts++;
   }

   public void recordFullCodegen() {
      this.fullCodegenAttempts++;
   }

   public void recordScopeResult(ScopeRef scopeRef, long testedCombinations, long acceptedCombinations, Integer bestScore, long elapsedNanos, boolean limited, boolean earlyStopped) {
      scopeInvocations++;
      scopeEvaluationNanos += elapsedNanos;
      ScopeStats scope = getScopeStats(scopeRef);
      scope.invocations++;
      scope.testedCombinations += testedCombinations;
      scope.acceptedCombinations += acceptedCombinations;
      scope.elapsedNanos += elapsedNanos;
      if(limited) {
         scope.limitedInvocations++;
      }
      if(earlyStopped) {
         scope.earlyStopInvocations++;
         earlyStoppedScopes++;
      }
      if(bestScore != null) {
         if(scope.bestScore == null || bestScore < scope.bestScore) {
            scope.bestScore = bestScore;
         }
      }
   }

   public String toLogString() {
      StringBuilder out = new StringBuilder();
      out.append("REGISTER UPLIFT PROFILE\n");
      out.append("Potential register init      : ").append(formatMillis(potentialRegisterInitializeNanos)).append("\n");
      out.append("Potential register analysis  : ").append(formatMillis(potentialRegisterAnalysisNanos))
            .append(" across ").append(potentialRegisterAnalysisIterations).append(" iterations")
            .append(" (").append(potentialRegisterAnalysisChangedIterations).append(" changed)").append("\n");
      out.append("Scope evaluations            : ").append(scopeInvocations)
            .append(" invocations over ").append(scopeStats.size()).append(" scopes\n");
      out.append("Adaptive budgeted scopes     : ").append(adaptiveBudgetedScopes).append("\n");
      out.append("Early stopped scopes         : ").append(earlyStoppedScopes).append("\n");
      out.append("Combination space            : ").append(totalCombinationSpace).append(" possible\n");
      out.append("Combinations tested          : ").append(combinationsTested).append("\n");
      out.append("Accepted + scored            : ").append(combinationsAcceptedAndScored).append("\n");
      out.append("Rejected overlap             : ").append(overlapRejections).append("\n");
      out.append("Rejected local precheck      : ").append(localPrecheckRejections).append("\n");
      out.append("Rejected optimistic bound    : ").append(optimisticBoundRejections).append("\n");
      out.append("Rejected missing fragment    : ").append(missingFragmentRejections).append("\n");
      out.append("Rejected clobber             : ").append(clobberRejections).append("\n");
      out.append("Statement memo hits          : ").append(statementMemoHits).append("\n");
      out.append("Statement memo misses        : ").append(statementMemoMisses).append("\n");
      out.append("Scope-local codegen attempts : ").append(scopeLocalCodegenAttempts).append("\n");
      out.append("Full codegen attempts        : ").append(fullCodegenAttempts).append("\n");
      out.append("Allocation reset time        : ").append(formatMillis(allocationResetNanos)).append("\n");
      out.append("Snapshot restorations        : ").append(snapshotRestorations).append("\n");
      out.append("Overlap check time           : ").append(formatMillis(overlapCheckNanos)).append("\n");
      out.append("Local precheck time          : ").append(formatMillis(localPrecheckNanos)).append("\n");
      out.append("Optimistic bound time        : ").append(formatMillis(optimisticBoundNanos)).append("\n");
      out.append("Code generation time         : ").append(formatMillis(codeGenerationNanos)).append("\n");
      out.append("Clobber check time           : ").append(formatMillis(clobberCheckNanos)).append("\n");
      out.append("Score calculation time       : ").append(formatMillis(scoreCalculationNanos)).append("\n");
      out.append("Scope search time            : ").append(formatMillis(scopeEvaluationNanos)).append("\n");

      List<ScopeStats> slowestScopes = scopeStats.values().stream()
            .sorted(Comparator.comparingLong(ScopeStats::getElapsedNanos).reversed())
            .limit(5)
            .collect(Collectors.toList());
      if(!slowestScopes.isEmpty()) {
         out.append("Slowest uplift scopes\n");
         for(ScopeStats scope : slowestScopes) {
            out.append("  [").append(scope.scopeRef).append("] ")
                  .append(formatMillis(scope.elapsedNanos))
                  .append(" tested ").append(scope.testedCombinations).append("/").append(scope.totalCombinationSpace)
                  .append(" accepted ").append(scope.acceptedCombinations);
            if(scope.bestScore != null) {
               out.append(" best ").append(scope.bestScore);
            }
            out.append(" ecs ").append(scope.equivalenceClassCount);
            if(scope.latestPotentialRegisterProfile != null) {
               out.append(" profile ").append(scope.latestPotentialRegisterProfile);
            }
            if(scope.lastEffectiveCap > 0) {
               out.append(" cap ").append(scope.lastEffectiveCap);
            }
            if(scope.limitedInvocations > 0) {
               out.append(" limited ").append(scope.limitedInvocations).append("x");
            }
            if(scope.earlyStopInvocations > 0) {
               out.append(" early-stop ").append(scope.earlyStopInvocations).append("x");
            }
            out.append("\n");
         }
      }
      return out.toString();
   }

   private ScopeStats getScopeStats(ScopeRef scopeRef) {
      return scopeStats.computeIfAbsent(scopeRef, ScopeStats::new);
   }

   private static String buildPotentialRegisterProfile(Collection<LiveRangeEquivalenceClass> equivalenceClasses, RegisterPotentials registerPotentials) {
      if(equivalenceClasses == null || equivalenceClasses.isEmpty()) {
         return "-";
      }
      return equivalenceClasses.stream()
            .map(ec -> {
               List<Registers.Register> potentials = registerPotentials.getPotentialRegisters(ec);
               return String.valueOf(potentials == null ? 0 : potentials.size());
            })
            .collect(Collectors.joining("x"));
   }

   private static String formatMillis(long nanos) {
      return String.format(Locale.ENGLISH, "%.3f ms", nanos / 1_000_000.0);
   }

   private static class ScopeStats {
      private final ScopeRef scopeRef;
      private int invocations;
      private int limitedInvocations;
      private int adaptiveBudgetInvocations;
      private int earlyStopInvocations;
      private long totalCombinationSpace;
      private long testedCombinations;
      private long acceptedCombinations;
      private long elapsedNanos;
      private Integer bestScore;
      private int equivalenceClassCount;
      private String latestPotentialRegisterProfile;
      private int lastEffectiveCap;

      private ScopeStats(ScopeRef scopeRef) {
         this.scopeRef = scopeRef;
      }

      public long getElapsedNanos() {
         return elapsedNanos;
      }
   }
}









