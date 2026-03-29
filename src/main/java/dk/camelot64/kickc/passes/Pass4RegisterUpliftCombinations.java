package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.asm.AsmChunk;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTemplateSynthesizer;
import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.ScopeRef;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.*;

/*** Attempt to uplift live range equivalence classes to registers (instead of ZP) in each scope */
public class Pass4RegisterUpliftCombinations extends Pass2Base {

   public Pass4RegisterUpliftCombinations(Program program) {
      super(program);
   }

   /**
    * Iterate combinations and choose the combination that provides the best ASM score.
    * Stores the best combination directly in the {@link LiveRangeEquivalenceClassSet}.
    *
    * @param combinationIterator The combination iterator used for supplying different register allocations to test
    * @param maxCombinations The maximal number of combinations to test. It the iterator has more combinations he rest is skipped (and a message logged)
    * @param unknownFragments Receives any unknown ASM fragments encountered during the combination search
    * @param scope The scope where the variables are being tested. (Only used for logging)
    * @param program The program to test (used for accessing global data structures)
    */
   static void chooseBestUpliftCombination(
         RegisterCombinationIterator combinationIterator, int maxCombinations,
         Set<String> unknownFragments,
         ScopeRef scope,
         Program program,
         OptimisticBound optimisticBound,
         AllocationSnapshot snapshot,
         RegisterUpliftBaselineSnapshot baselineSnapshot
   ) {
      long scopeStartNanos = System.nanoTime();
      RegisterUpliftInstrumentation instrumentation = program.getRegisterUpliftInstrumentation();
      // Phase 5: track partial score (from scoped codegen) and full score separately.
      // bestPartialScore is used for the main comparison loop and the optimistic bound so that
      // scoped-codegen scores are always compared with other scoped-codegen scores — never with
      // full-program scores.  Initialising from the pre-computed baseline means we only accept
      // combinations that actually improve on the baseline ZP allocation, which prevents a
      // regression where the best-so-far is set to a combination that is worse than baseline.
      int bestFullScore = Integer.MAX_VALUE;
      int bestPartialScore = baselineSnapshot != null
            ? baselineSnapshot.getBaselineScore()
            : (optimisticBound != null && optimisticBound.getBaselineScore() != null)
            ? optimisticBound.getBaselineScore()
            : Integer.MAX_VALUE;
      RegisterCombination bestCombination = null;
      int countCombinations = 0;
      int acceptedCombinations = 0;
      int totalIterations = combinationIterator.getNumIterations();
      boolean earlyStopped = false;
      // OPT-U10: pre-compute statement-index → loop-depth map once for all combination scoring in this scope
      Map<Integer, Integer> loopDepthCache = baselineSnapshot != null
            ? baselineSnapshot.getLoopDepthCache()
            : buildStmtLoopDepthCache(program);
      while(combinationIterator.hasNext() && countCombinations < maxCombinations) {
         countCombinations++;
         instrumentation.recordCombinationTested();
         if(countCombinations % 10000 == 0) {
            program.getLog().append("Uplift attempts [" + scope + "] " + countCombinations + "/" + totalIterations + " (limiting to " + maxCombinations + ")");
         }
         RegisterCombination combination = combinationIterator.next();
         if(bestCombination != null && optimisticBound != null) {
            long optimisticBoundStartNanos = System.nanoTime();
            boolean rejectedByBound = optimisticBound.cannotBeatBest(combination, bestPartialScore);
            instrumentation.addOptimisticBoundTime(System.nanoTime() - optimisticBoundStartNanos);
            if(rejectedByBound) {
               instrumentation.recordOptimisticBoundRejection();
               continue;
            }
         }
         AttemptResult attemptResult;
         if(program.isUpliftDeltaMode() && scope != null && !ScopeRef.ROOT.equals(scope) && baselineSnapshot != null) {
            attemptResult = generateDeltaCombinationAsm(combination, program, unknownFragments, scope, baselineSnapshot, snapshot);
         } else {
            attemptResult = generateCombinationAsm(combination, program, unknownFragments, scope, snapshot);
         }
         instrumentation.addAttemptTimings(
               attemptResult.allocationResetNanos,
               attemptResult.overlapCheckNanos,
               attemptResult.localPrecheckNanos,
               attemptResult.codeGenerationNanos,
               attemptResult.clobberCheckNanos);
         if(!attemptResult.success) {
            recordAttemptRejection(instrumentation, attemptResult.rejectionReason);
            continue;
         }
         // If no clobber - Find value of the resulting allocation
         long scoreStartNanos = System.nanoTime();
         int combinationScore;
         if(program.isUpliftDeltaMode() && scope != null && !ScopeRef.ROOT.equals(scope) && baselineSnapshot != null && attemptResult.getChangedScopes() != null) {
            combinationScore = getDeltaScore(program, baselineSnapshot, attemptResult.getChangedScopes(), loopDepthCache);
         } else {
            combinationScore = getAsmScore(program, loopDepthCache);  // OPT-U10: use cached loop depths
         }
         instrumentation.addScoreTime(System.nanoTime() - scoreStartNanos);
         instrumentation.recordCombinationAcceptedAndScored();
         acceptedCombinations++;
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + scope + "] ");
            msg.append(combinationScore);
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         if(combinationScore < bestPartialScore) {
            if(scope != null && !ScopeRef.ROOT.equals(scope)) {
               if(program.isUpliftDeltaMode()) {
                  // Phase 5 delta mode (default): trust the partial/scoped score.
                  // No full-program codegen in the hot loop — correctness is guaranteed by
                  // the unconditional full codegen + clobber assertion that Compiler runs after
                  // all uplift scopes are processed.
                  bestPartialScore = combinationScore;
                  // bestFullScore stays MAX_VALUE until the post-loop confirm below.
               } else {
                  // Verify mode (-OupliftVerify): run full-program generation for every partial
                  // improvement as a second-opinion check.  Slower but useful for debugging.
                  AttemptResult fullAttemptResult = generateCombinationAsm(combination, program, unknownFragments, null, null);
                  instrumentation.addAttemptTimings(
                        fullAttemptResult.allocationResetNanos,
                        fullAttemptResult.overlapCheckNanos,
                        fullAttemptResult.localPrecheckNanos,
                        fullAttemptResult.codeGenerationNanos,
                        fullAttemptResult.clobberCheckNanos);
                  if(!fullAttemptResult.success) {
                     recordAttemptRejection(instrumentation, fullAttemptResult.rejectionReason);
                     continue;
                  }
                  long fullScoreStartNanos = System.nanoTime();
                  int fullScore = getAsmScore(program, loopDepthCache);
                  instrumentation.addScoreTime(System.nanoTime() - fullScoreStartNanos);
                  if(fullScore >= bestFullScore) {
                     // Full score did not improve — keep existing thresholds so the optimistic
                     // bound and partial comparisons remain anchored to the current actual best.
                     continue;
                  }
                  // Both partial and full scores improved — accept this combination.
                  bestPartialScore = combinationScore;
                  bestFullScore = fullScore;
               }
            } else {
               // ROOT / null scope: full codegen was used, so partial score == full score.
               bestPartialScore = combinationScore;
               bestFullScore = combinationScore;
            }
            bestCombination = combination;
            if(bestFullScore == 0) break;  // OPT-U9: perfect score — cannot do better
         }
      }
      if(bestCombination != null) {
         // In delta mode the full score was never computed inside the loop for non-ROOT scopes.
         // Run one final full-program codegen now to get the true score for the log and to leave
         // program.getAsm() in a consistent full-program state for the rest of the pipeline.
         // IMPORTANT: the confirm must run BEFORE store() so that a full-program clobber failure
         // does not permanently corrupt the LiveRangeEquivalenceClassSet with an invalid register
         // assignment.  (Storing first and then failing the confirm was the root cause of the
         // "best 2147483647 combination reg byte y" clobber bug.)
         if(program.isUpliftDeltaMode() && scope != null && !ScopeRef.ROOT.equals(scope) && bestFullScore == Integer.MAX_VALUE) {
            AttemptResult confirmResult = generateCombinationAsm(bestCombination, program, unknownFragments, null, null);
            instrumentation.addAttemptTimings(
                  confirmResult.allocationResetNanos,
                  confirmResult.overlapCheckNanos,
                  confirmResult.localPrecheckNanos,
                  confirmResult.codeGenerationNanos,
                  confirmResult.clobberCheckNanos);
            if(confirmResult.isSuccess()) {
               bestFullScore = getAsmScore(program, loopDepthCache);
               // Confirm passed – now safe to make the combination persistent.
               bestCombination.store(program.getLiveRangeEquivalenceClassSet());
            } else {
               // Full-program validation rejected the combination (clobber/overlap/etc.).
               // The scoped codegen was too optimistic – discard this combination entirely and
               // keep the existing ZP allocation.  Resetting via Pass4RegistersFinalize reads
               // the (unmodified) EC set, which still holds the last-good/ZP registers.
               program.getLog().append("Uplift confirm FAILED [" + scope + "] full-program clobber detected – keeping ZP allocation for " + bestCombination.toString().trim());
               instrumentation.recordClobberRejection();
               new Pass4RegistersFinalize(program).allocate(false, false);
               bestCombination = null;
            }
         } else {
            // Non-delta mode or ROOT scope: full score was already verified in the loop, store immediately.
            bestCombination.store(program.getLiveRangeEquivalenceClassSet());
         }
         if(bestCombination != null) {
            program.getLog().append("Uplifting [" + scope + "] best " + bestFullScore + " combination " + bestCombination.toString());
         }
      }
      boolean limited = combinationIterator.hasNext();
      instrumentation.recordScopeResult(scope, countCombinations, acceptedCombinations, bestCombination != null ? bestFullScore : null, System.nanoTime() - scopeStartNanos, limited, earlyStopped);
      if(limited) {
         program.getLog().append("Limited combination testing to " + countCombinations + " combinations of " + combinationIterator.getNumIterations() + " possible.");
      }
      if(earlyStopped) {
         program.getLog().append("Early stop uplift search [" + scope + "] after " + countCombinations + " attempts.");
      }
   }

   private static void recordAttemptRejection(RegisterUpliftInstrumentation instrumentation, RejectionReason rejectionReason) {
      if(RejectionReason.OVERLAP.equals(rejectionReason)) {
         instrumentation.recordOverlapRejection();
      } else if(RejectionReason.LOCAL_PRECHECK.equals(rejectionReason)) {
         instrumentation.recordLocalPrecheckRejection();
      } else if(RejectionReason.MISSING_FRAGMENT.equals(rejectionReason)) {
         instrumentation.recordMissingFragmentRejection();
      } else if(RejectionReason.CLOBBER.equals(rejectionReason)) {
         instrumentation.recordClobberRejection();
      }
   }

   public static AttemptResult generateCombinationAsm(
         RegisterCombination combination,
         Program program,
         Set<String> unknownFragments,
         ScopeRef scope) {
      return generateCombinationAsm(combination, program, unknownFragments, scope, null);
   }

   /**
    * Attempt generate ASM with a specific register combination.
    * The generation may result in failure if
    * <ul>
    * <li>The combination has assigned the same register to variables with overlapping live ranges</li>
    * <li>The register combination results in clobbering registers containing values that are still alive</li>
    * <li>some ASM fragments are missing </li>
    * <li>the ALU register is used in a non-applicable way</li>
    * </ul>
    *
    * @param combination The register allocation combination
    * @param unknownFragments Will receive any AsmFragments that can not be found during the ASM code generation
    * @param scope The scope where the combination is tested. Used for logging and for OPT-U4 scope-limited overlap check.
    * @param snapshot Phase 3: optional pre-captured allocation snapshot for fast restore. Pass null to use a full reset.
    * @return the AttemptResult describing success or rejection reason
    */
   public static AttemptResult generateCombinationAsm(
         RegisterCombination combination,
         Program program,
         Set<String> unknownFragments,
         ScopeRef scope,
         AllocationSnapshot snapshot) {
      // Reset register allocation to original zero page allocation
      long allocationResetStartNanos = System.nanoTime();
      if(snapshot != null) {
         // Phase 3: fast restore of scope-EC variable allocations only
         snapshot.restore(program.getSymbolInfos());
         program.getRegisterUpliftInstrumentation().recordSnapshotRestoration();
      } else {
         new Pass4RegistersFinalize(program).allocate(false, false);
      }
      long allocationResetNanos = System.nanoTime() - allocationResetStartNanos;
      // Apply the uplift combination
      combination.allocate(program);
      // OPT-U4: scope-limited overlap check — when scope is a known procedure (not ROOT/null),
      // only check blocks in that scope plus its direct callers, since only those ECs changed.
      long overlapCheckStartNanos = System.nanoTime();
      boolean overlapping;
      if(scope != null && !ScopeRef.ROOT.equals(scope)) {
         Set<ScopeRef> changedScopes = getAffectedScopes(program, scope);
         overlapping = isAllocationOverlapping(program, changedScopes);
      } else {
         overlapping = isAllocationOverlapping(program);
      }
      long overlapCheckNanos = System.nanoTime() - overlapCheckStartNanos;
      if(overlapping) {
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + (scope == null ? "" : scope) + "] ");
            msg.append("overlapping");
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         return AttemptResult.rejected(RejectionReason.OVERLAP, allocationResetNanos, overlapCheckNanos, 0L, 0L, 0L);
      }
      long localPrecheckStartNanos = System.nanoTime();
      if(hasLocalConflictPrecheckFailure(program, scope)) {
         long localPrecheckNanos = System.nanoTime() - localPrecheckStartNanos;
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + (scope == null ? "" : scope) + "] ");
            msg.append("local-precheck");
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         return AttemptResult.rejected(RejectionReason.LOCAL_PRECHECK, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, 0L, 0L);
      }
      long localPrecheckNanos = System.nanoTime() - localPrecheckStartNanos;
      // Generate ASM
      long codeGenerationStartNanos = System.nanoTime();
      long codeGenerationNanos;
      try {
         program.clearPhiTransitions();
         Pass4CodeGeneration codeGeneration = new Pass4CodeGeneration(program, false, program.isWarnFragmentMissing());
         if(scope != null && !ScopeRef.ROOT.equals(scope)) {
            // Phase 5: generate only affected procedure scopes (the changed scope + direct callers).
            codeGeneration.setScopeFilter(getAffectedScopes(program, scope));
            program.getRegisterUpliftInstrumentation().recordScopeLocalCodegen();
         } else {
            program.getRegisterUpliftInstrumentation().recordFullCodegen();
         }
         codeGeneration.generate(program.getAsmExportLibraryName());
         codeGenerationNanos = System.nanoTime() - codeGenerationStartNanos;
      } catch(AsmFragmentTemplateSynthesizer.UnknownFragmentException e) {
         codeGenerationNanos = System.nanoTime() - codeGenerationStartNanos;
         unknownFragments.add(e.getFragmentSignature());
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + (scope == null ? "" : scope) + "] ");
            msg.append("missing fragment " + e.getFragmentSignature());
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         return AttemptResult.rejected(RejectionReason.MISSING_FRAGMENT, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, 0L);
      }
      long clobberCheckStartNanos = System.nanoTime();
      boolean hasClobberProblem = new Pass4AssertNoCpuClobber(program).hasClobberProblem(false);
      long clobberCheckNanos = System.nanoTime() - clobberCheckStartNanos;
      if(hasClobberProblem) {
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + (scope == null ? "" : scope) + "] ");
            msg.append("clobber");
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         return AttemptResult.rejected(RejectionReason.CLOBBER, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, clobberCheckNanos);
      }
      return AttemptResult.success(allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, clobberCheckNanos);
   }

   /**
    * Phase 5: Attempt generate/score with scoped (delta) code generation merged into a baseline ASM.
    */
   public static AttemptResult generateDeltaCombinationAsm(
         RegisterCombination combination,
         Program program,
         Set<String> unknownFragments,
         ScopeRef scope,
         RegisterUpliftBaselineSnapshot baseline,
         AllocationSnapshot snapshot) {
      long allocationResetStartNanos = System.nanoTime();
      if(snapshot != null) {
         snapshot.restore(program.getSymbolInfos());
         program.getRegisterUpliftInstrumentation().recordSnapshotRestoration();
      } else {
         new Pass4RegistersFinalize(program).allocate(false, false);
      }
      long allocationResetNanos = System.nanoTime() - allocationResetStartNanos;

      combination.allocate(program);
      Set<ScopeRef> changedScopes = getAffectedScopes(program, scope);

      long overlapCheckStartNanos = System.nanoTime();
      boolean overlapping = isAllocationOverlapping(program, changedScopes);
      long overlapCheckNanos = System.nanoTime() - overlapCheckStartNanos;
      if(overlapping) {
         if(program.getLog().isVerboseUplift()) {
            program.getLog().append("Uplift attempt [" + scope + "] overlapping allocation: " + combination.toString());
         }
         return AttemptResult.rejected(RejectionReason.OVERLAP, allocationResetNanos, overlapCheckNanos, 0L, 0L, 0L, changedScopes);
      }

      long localPrecheckStartNanos = System.nanoTime();
      if(hasLocalConflictPrecheckFailure(program, scope)) {
         long localPrecheckNanos = System.nanoTime() - localPrecheckStartNanos;
         if(program.getLog().isVerboseUplift()) {
            program.getLog().append("Uplift attempt [" + scope + "] local-precheck allocation: " + combination.toString());
         }
         return AttemptResult.rejected(RejectionReason.LOCAL_PRECHECK, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, 0L, 0L, changedScopes);
      }
      long localPrecheckNanos = System.nanoTime() - localPrecheckStartNanos;

      long codeGenerationStartNanos = System.nanoTime();
      long codeGenerationNanos;
      try {
         program.clearPhiTransitions();
         Pass4CodeGeneration codeGeneration = new Pass4CodeGeneration(program, false, program.isWarnFragmentMissing());
         AsmProgram deltaAsm = codeGeneration.generateDelta(program.getAsmExportLibraryName(), changedScopes);
         mergeBaselineWithDelta(program, baseline.getBaselineAsm(), deltaAsm, changedScopes);
         codeGenerationNanos = System.nanoTime() - codeGenerationStartNanos;
      } catch(AsmFragmentTemplateSynthesizer.UnknownFragmentException e) {
         codeGenerationNanos = System.nanoTime() - codeGenerationStartNanos;
         unknownFragments.add(e.getFragmentSignature());
         if(program.getLog().isVerboseUplift()) {
            program.getLog().append("Uplift attempt [" + scope + "] missing fragment " + e.getFragmentSignature() + " allocation: " + combination.toString());
         }
         return AttemptResult.rejected(RejectionReason.MISSING_FRAGMENT, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, 0L, changedScopes);
      }

      long clobberCheckStartNanos = System.nanoTime();
      boolean hasClobberProblem = new Pass4AssertNoCpuClobber(program).hasClobberProblemInScopes(changedScopes, false);
      long clobberCheckNanos = System.nanoTime() - clobberCheckStartNanos;
      if(hasClobberProblem) {
         if(program.getLog().isVerboseUplift()) {
            program.getLog().append("Uplift attempt [" + scope + "] clobber allocation: " + combination.toString());
         }
         return AttemptResult.rejected(RejectionReason.CLOBBER, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, clobberCheckNanos, changedScopes);
      }

      return AttemptResult.success(allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, clobberCheckNanos, changedScopes);
   }

   private static void mergeBaselineWithDelta(
         Program program,
         AsmProgram baselineAsm,
         AsmProgram deltaAsm,
         Set<ScopeRef> changedScopes) {
      AsmProgram merged = new AsmProgram(program.getTargetCpu());
      List<AsmChunk> mergedChunks = merged.getChunks();

      Set<String> changedScopeLabels = new LinkedHashSet<>();
      for(ScopeRef changedScope : changedScopes) {
         changedScopeLabels.add(changedScope.getFullName());
      }

      Map<String, List<AsmChunk>> deltaByScope = new LinkedHashMap<>();
      for(AsmChunk deltaChunk : deltaAsm.getChunks()) {
         deltaByScope.computeIfAbsent(deltaChunk.getScopeLabel(), k -> new ArrayList<>()).add(deltaChunk);
      }

      Set<String> insertedChangedScopes = new LinkedHashSet<>();
      for(AsmChunk baselineChunk : baselineAsm.getChunks()) {
         String baselineScope = baselineChunk.getScopeLabel();
         if(changedScopeLabels.contains(baselineScope)) {
            if(!insertedChangedScopes.contains(baselineScope)) {
               List<AsmChunk> replacements = deltaByScope.get(baselineScope);
               if(replacements != null && !replacements.isEmpty()) {
                  mergedChunks.addAll(replacements);
               } else {
                  // Graceful fallback: keep baseline if a changed scope was not present in delta output.
                  mergedChunks.add(baselineChunk);
               }
               insertedChangedScopes.add(baselineScope);
            }
         } else {
            mergedChunks.add(baselineChunk);
         }
      }

      program.setAsm(merged);
   }

   private static Set<ScopeRef> getAffectedScopes(Program program, ScopeRef scope) {
      if(scope == null || ScopeRef.ROOT.equals(scope)) {
         return Collections.emptySet();
      }
      Set<ScopeRef> changedScopes = new LinkedHashSet<>();
      changedScopes.add(scope);
      changedScopes.addAll(program.getCallGraph().getCallerProcs(scope));
      return changedScopes;
   }

   private static boolean hasLocalConflictPrecheckFailure(Program program, ScopeRef scope) {
      RegisterUpliftLocalConflictSummary conflictSummary = program.getRegisterUpliftLocalConflictSummary();
      if(conflictSummary == null) {
         return false;
      }
      RegisterUpliftStatementMemoization memoization = program.getRegisterUpliftStatementMemoization();
      RegisterUpliftInstrumentation instrumentation = program.getRegisterUpliftInstrumentation();
      Collection<RegisterUpliftLocalConflictSummary.StatementSummary> summaries;
      if(scope != null && !ScopeRef.ROOT.equals(scope)) {
         summaries = conflictSummary.getSummaries(getAffectedScopes(program, scope));
      } else {
         summaries = conflictSummary.getAllSummaries();
      }
      for(RegisterUpliftLocalConflictSummary.StatementSummary summary : summaries) {
         Set<Registers.Register> clobberedRegisters = summary.getAlwaysClobberedRegisters();
         Set<LiveRangeEquivalenceClass> keyClasses = new LinkedHashSet<>(summary.getReferencedClasses());
         keyClasses.addAll(summary.getAssignedClasses());
         keyClasses.addAll(summary.getAliveClasses());
         RegisterUpliftStatementMemoization.Key key = RegisterUpliftStatementMemoization.buildKey(summary.getStatementIndex(), keyClasses, program);
         RegisterUpliftStatementMemoization.Result memoized = memoization.get(key);
         if(memoized != null) {
            instrumentation.recordStatementMemoHit();
            if(!memoized.isMissingFragment()) {
               clobberedRegisters = memoized.getClobberedRegisters();
            }
         } else {
            instrumentation.recordStatementMemoMiss();
         }
         if(clobberedRegisters.isEmpty()) continue;
         for(LiveRangeEquivalenceClass aliveClass : summary.getAliveClasses()) {
            if(summary.getAssignedClasses().contains(aliveClass)) {
               continue;
            }
            Registers.Register register = aliveClass.getRegister();
            if(register != null && clobberedRegisters.contains(register)) {
               return true;
            }
         }
      }
      return false;
   }

   /**
    * Get the score for the generated ASM program.
    * Programs that take less cycles to execute have lower scores.
    * In practice the score is calculated by multiplying cycles of ASM instructions with
    * an estimate of the invocation count based on the loop depth of the instructions (10^depth).
    *
    * @param program The program containing the ASM to check
    * @return The score of the ASM
    */
   public static int getAsmScore(Program program) {
      int score = 0;
      AsmProgram asm = program.getAsm();
      NaturalLoopSet loopSet = program.getLoopSet();
      for(AsmChunk asmChunk : asm.getChunks()) {
         double asmChunkCycles = asmChunk.getCycles();
         if(asmChunkCycles > 0) {
            Integer statementIdx = asmChunk.getStatementIdx();
            int maxLoopDepth = 1;
            if(statementIdx != null) {
               Graph.Block block = program.getStatementInfos().getBlock(statementIdx);
               maxLoopDepth = loopSet.getMaxLoopDepth(block.getLabel());
            }
            score += asmChunkCycles * Math.pow(10, maxLoopDepth);
         }
      }
      return score;
   }

   /**
    * Get the score for the generated ASM program using a pre-computed loop-depth cache.
    * OPT-U10: avoids repeated getBlock()/getMaxLoopDepth() map lookups in the hot combination loop.
    *
    * @param program The program containing the ASM to check
    * @param loopDepthCache Pre-computed map from statement index to max loop depth (see {@link #buildStmtLoopDepthCache})
    * @return The score of the ASM
    */
   static int getAsmScore(Program program, Map<Integer, Integer> loopDepthCache) {
      int score = 0;
      for(AsmChunk asmChunk : program.getAsm().getChunks()) {
         double cycles = asmChunk.getCycles();
         if(cycles > 0) {
            Integer statementIdx = asmChunk.getStatementIdx();
            int depth = (statementIdx != null) ? loopDepthCache.getOrDefault(statementIdx, 1) : 1;
            score += cycles * Math.pow(10, depth);
         }
      }
      return score;
   }

   static int getDeltaScore(
         Program program,
         RegisterUpliftBaselineSnapshot baseline,
         Set<ScopeRef> changedScopes,
         Map<Integer, Integer> loopDepthCache) {
      int newDelta = getAsmScoreForScopes(program.getAsm(), changedScopes, loopDepthCache);
      int oldDelta = getAsmScoreForScopes(baseline.getBaselineAsm(), changedScopes, loopDepthCache);
      return baseline.getBaselineScore() + (newDelta - oldDelta);
   }

   private static int getAsmScoreForScopes(AsmProgram asm, Set<ScopeRef> scopes, Map<Integer, Integer> loopDepthCache) {
      Set<String> scopeLabels = new LinkedHashSet<>();
      for(ScopeRef scope : scopes) {
         scopeLabels.add(scope.getFullName());
      }
      int score = 0;
      for(AsmChunk asmChunk : asm.getChunks()) {
         if(!scopeLabels.contains(asmChunk.getScopeLabel())) {
            continue;
         }
         double cycles = asmChunk.getCycles();
         if(cycles > 0) {
            Integer statementIdx = asmChunk.getStatementIdx();
            int depth = (statementIdx != null) ? loopDepthCache.getOrDefault(statementIdx, 1) : 1;
            score += cycles * Math.pow(10, depth);
         }
      }
      return score;
   }

   /**
    * Build a cache mapping each statement index to the max loop depth of its containing block.
    * OPT-U10: built once per scope's combination search and reused for every getAsmScore call.
    *
    * @param program The program
    * @return Map from statement index to max loop depth (default 1 for entries not in the map)
    */
   private static Map<Integer, Integer> buildStmtLoopDepthCache(Program program) {
      Map<Integer, Integer> cache = new HashMap<>();
      NaturalLoopSet loopSet = program.getLoopSet();
      for(Graph.Block block : program.getGraph().getAllBlocks()) {
         int depth = loopSet.getMaxLoopDepth(block.getLabel());
         for(Statement stmt : block.getStatements()) {
            if(stmt.getIndex() != null) {
               cache.put(stmt.getIndex(), depth);
            }
         }
      }
      return cache;
   }

   /**
    * Check the register allocation for whether a register is being allocated to two variables with overlapping live ranges
    *
    * @param program The program
    * @return true if the register allocation contains an overlapping allocation. false otherwise.
    */
   public static boolean isAllocationOverlapping(Program program) {
      for(var statement : program.getGraph().getAllStatements()) {
         if(isStatementAllocationOverlapping(program, statement)) {
            return true;
         }
      }
      return false;
   }

   /**
    * Check the register allocation for whether a register is being allocated to two variables with overlapping live ranges.
    * OPT-U4: Only examines blocks whose scope is in the given filter set.
    * Use this when only ECs within a known scope have changed, to avoid a full-program scan.
    * Phase 3: uses the precomputed blocks-by-scope index from {@link Program#getBlocksByScopeCache()} to avoid
    * iterating all blocks just to skip the non-matching ones.
    *
    * @param program The program
    * @param scopeFilter Set of scopes to check — typically the changed scope plus its direct callers
    * @return true if the register allocation contains an overlapping allocation in the filtered scopes.
    */
   static boolean isAllocationOverlapping(Program program, Set<ScopeRef> scopeFilter) {
      Map<ScopeRef, List<Graph.Block>> blocksByScope = program.getBlocksByScopeCache();
      for(ScopeRef scopeRef : scopeFilter) {
         List<Graph.Block> blocks = blocksByScope.get(scopeRef);
         if(blocks == null) continue;
         for(Graph.Block block : blocks) {
            for(Statement statement : block.getStatements()) {
               if(isStatementAllocationOverlapping(program, statement)) return true;
            }
         }
      }
      return false;
   }

   /**
    * Determine if a statement has an overlapping register allocation
    *
    * @param program The program
    * @param statement The statement to check
    * @return true if there is an overlapping register allocation
    */
   private static boolean isStatementAllocationOverlapping(Program program, Statement statement) {
      VariableReferenceInfos variableReferenceInfos = program.getVariableReferenceInfos();
      LiveRangeVariablesEffective.AliveCombinations aliveCombinations = program.getLiveRangeVariablesEffective().getAliveCombinations(statement);
      for(LiveRangeVariablesEffective.AliveCombination combination : aliveCombinations.getAll()) {
         LinkedHashMap<Registers.Register, LiveRangeEquivalenceClass> usedRegisters = new LinkedHashMap<>();
         Collection<VariableRef> aliveAtStmt = combination.getEffectiveAliveAtStmt();
         final Collection<VariableRef> stmtDefinedVars = variableReferenceInfos.getDefinedVars(statement);
         if(!aliveAtStmt.containsAll(stmtDefinedVars)) {
            // Also add the variables assigned by the statement. They are written to even if they are not used later - so they are used!
            aliveAtStmt = new LinkedHashSet<>(aliveAtStmt);
            aliveAtStmt.addAll(stmtDefinedVars);
         }
         Pass2AliasElimination.Aliases aliasesAtStmt = combination.getEffectiveAliasesAtStmt();
         for(VariableRef varRef : aliveAtStmt) {
            Variable var = program.getSymbolInfos().getVariable(varRef);
            Registers.Register allocation = var.getAllocation();
            LiveRangeEquivalenceClass allocationClass = usedRegisters.get(allocation);
            if(allocationClass != null && !allocationClass.contains(varRef)) {
               // Examine if the var is an alias of a var in the allocation class
               boolean overlap = true;
               if(aliasesAtStmt != null) {
                  Pass2AliasElimination.AliasSet aliasSet = aliasesAtStmt.findAliasSet(varRef);
                  if(aliasSet != null) {
                     for(VariableRef aliasVar : aliasSet.getVars()) {
                        if(allocationClass.contains(aliasVar)) {
                           overlap = false;
                        }
                     }
                  }
               }
               if(overlap) {
                  if(program.getLog().isVerboseUplift()) {
                     StringBuilder msg = new StringBuilder();
                     msg.append("Overlap register " + allocation + " in " + statement.toString(program, true));
                     program.getLog().append(msg.toString());
                  }
                  return true;
               }
            } else {
               LiveRangeEquivalenceClass varClass =
                     program.getLiveRangeEquivalenceClassSet().getEquivalenceClass(varRef);
               usedRegisters.put(allocation, varClass);
            }
         }
      }
      return false;
   }

   public void performUplift(int maxCombinations) {
      // Test uplift combinations to find the best one.
      Set<String> unknownFragments = new LinkedHashSet<>();
      Map<Integer, Integer> loopDepthCache = buildStmtLoopDepthCache(getProgram());
      int baselineScore = getAsmScore(getProgram(), loopDepthCache);
      RegisterUpliftBaselineSnapshot baselineSnapshot = new RegisterUpliftBaselineSnapshot(getProgram().getAsm(), baselineScore, loopDepthCache);
      getProgram().getLog().append("Uplift baseline captured");
      getProgram().getLog().append("Uplift baseline score: " + baselineScore);
      List<RegisterUpliftScope> registerUpliftScopes = getProgram().getRegisterUpliftProgram().getRegisterUpliftScopes();
      for(RegisterUpliftScope upliftScope : registerUpliftScopes) {
         OptimisticBound optimisticBound = createOptimisticBound(upliftScope, getProgram(), unknownFragments);
         // Phase 3: ensure baseline allocation is established for this scope.
         // createOptimisticBound does a full reset inside when it runs; if it returned null it did not.
         if(optimisticBound == null) {
            new Pass4RegistersFinalize(getProgram()).allocate(false, false);
         }
         // Capture scope-EC variable allocations (now at baseline ZP state) for fast per-combination restore.
         AllocationSnapshot snapshot = AllocationSnapshot.capture(
               upliftScope.getEquivalenceClasses(), getProgram().getSymbolInfos());
         RegisterCombinationIterator combinationIterator = getProgram().getRegisterPotentials().getAllCombinations(upliftScope.getEquivalenceClasses());
         int combinationSpace = combinationIterator.getNumIterations();
         int effectiveMaxCombinations = Math.min(maxCombinations, combinationSpace);
         getProgram().getRegisterUpliftInstrumentation().recordScopePreparation(
               upliftScope.getScopeRef(),
               upliftScope.getEquivalenceClasses(),
               getProgram().getRegisterPotentials(),
               combinationSpace,
               effectiveMaxCombinations);
         chooseBestUpliftCombination(
               combinationIterator,
               effectiveMaxCombinations,
               unknownFragments,
               upliftScope.getScopeRef(),
               getProgram(),
               optimisticBound,
               snapshot,
               baselineSnapshot);
      }

      if(unknownFragments.size() > 0) {
         getLog().append("MISSING FRAGMENTS");
         for(String unknownFragment : unknownFragments) {
            getLog().append("  " + unknownFragment);
         }
      }
   }

   private static OptimisticBound createOptimisticBound(RegisterUpliftScope upliftScope, Program program, Set<String> unknownFragments) {
      RegisterUpliftLocalConflictSummary summary = program.getRegisterUpliftLocalConflictSummary();
      if(summary == null) {
         return null;
      }
      Set<ScopeRef> scopes = new LinkedHashSet<>();
      ScopeRef scopeRef = upliftScope.getScopeRef();
      if(scopeRef != null && !ScopeRef.ROOT.equals(scopeRef)) {
         scopes.add(scopeRef);
         scopes.addAll(program.getCallGraph().getCallerProcs(scopeRef));
      }
      Collection<RegisterUpliftLocalConflictSummary.StatementSummary> summaries = scopes.isEmpty() ? summary.getAllSummaries() : summary.getSummaries(scopes);
      Set<LiveRangeEquivalenceClass> impactfulClasses = new LinkedHashSet<>();
      for(RegisterUpliftLocalConflictSummary.StatementSummary stmtSummary : summaries) {
         impactfulClasses.addAll(stmtSummary.getReferencedClasses());
         impactfulClasses.addAll(stmtSummary.getAssignedClasses());
         impactfulClasses.addAll(stmtSummary.getAliveClasses());
      }

      new Pass4RegistersFinalize(program).allocate(false, false);
      Map<LiveRangeEquivalenceClass, Registers.Register> baselineRegisters = captureCurrentRegisters(program, upliftScope.getEquivalenceClasses());
      AttemptResult baselineAttempt = generateCombinationAsm(new RegisterCombination(), program, unknownFragments, scopeRef);
      if(!baselineAttempt.isSuccess()) {
         return new OptimisticBound(baselineRegisters, impactfulClasses, null);
      }
      int baselineScore = getAsmScore(program);
      return new OptimisticBound(baselineRegisters, impactfulClasses, baselineScore);
   }

   private static Map<LiveRangeEquivalenceClass, Registers.Register> captureCurrentRegisters(Program program, Collection<LiveRangeEquivalenceClass> equivalenceClasses) {
      Map<LiveRangeEquivalenceClass, Registers.Register> captured = new LinkedHashMap<>();
      for(LiveRangeEquivalenceClass equivalenceClass : equivalenceClasses) {
         captured.put(equivalenceClass, getCurrentRegister(program, equivalenceClass));
      }
      return captured;
   }

   private static Registers.Register getCurrentRegister(Program program, LiveRangeEquivalenceClass equivalenceClass) {
      if(equivalenceClass.getVariables().isEmpty()) {
         return null;
      }
      VariableRef variableRef = equivalenceClass.getVariables().get(0);
      Variable variable = program.getSymbolInfos().getVariable(variableRef);
      return variable.getAllocation();
   }

   static int computeEffectiveCombinationLimit(int maxCombinations, int combinationSpace, double scopeWeight) {
      if(combinationSpace <= 0) {
         return 0;
      }
      int hardCap = Math.min(maxCombinations, combinationSpace);
      if(hardCap <= 0) {
         return 1;
      }
      if(combinationSpace <= maxCombinations) {
         return hardCap;
      }
      int reducedCap = Math.max(8, maxCombinations / 2);
      if(combinationSpace > (long) maxCombinations * 100L) {
         reducedCap = Math.max(8, maxCombinations / 3);
      }
      double weightBoost = Math.min(1.0, Math.log10(scopeWeight + 1.0) / 3.0);
      int boostedCap = reducedCap + (int) Math.round((hardCap - reducedCap) * weightBoost);
      return Math.max(1, Math.min(hardCap, boostedCap));
   }

   private static RegisterCombinationIterator createHeuristicIterator(RegisterUpliftScope upliftScope, Program program, VariableRegisterWeights registerWeights) {
      List<LiveRangeEquivalenceClass> orderedClasses = new ArrayList<>(upliftScope.getEquivalenceClasses());
      RegisterPotentials sourcePotentials = program.getRegisterPotentials();
      RegisterPotentials orderedPotentials = new RegisterPotentials();
      for(LiveRangeEquivalenceClass ec : orderedClasses) {
         List<Registers.Register> potentials = sourcePotentials.getPotentialRegisters(ec);
         orderedPotentials.setPotentialRegisters(ec, orderPotentialRegisters(ec, potentials, registerWeights));
      }
      return new RegisterCombinationIterator(orderedClasses, orderedPotentials);
   }

   private static List<Registers.Register> orderPotentialRegisters(
         LiveRangeEquivalenceClass equivalenceClass,
         List<Registers.Register> potentials,
         VariableRegisterWeights registerWeights) {
      if(potentials == null || potentials.size() <= 1) {
         return potentials;
      }
      List<Registers.Register> ordered = new ArrayList<>(potentials);
      final boolean preferCpu = registerWeights.getTotalWeight(equivalenceClass) > 1.0;
      ordered.sort((r1, r2) -> Integer.compare(registerPriority(r1, preferCpu), registerPriority(r2, preferCpu)));
      return ordered;
   }

   private static int registerPriority(Registers.Register register, boolean preferCpu) {
      if(register.equals(Registers.getRegisterA())) return preferCpu ? 0 : 10;
      if(register.equals(Registers.getRegisterX())) return preferCpu ? 1 : 11;
      if(register.equals(Registers.getRegisterY())) return preferCpu ? 2 : 12;
      if(register.equals(Registers.getRegisterZ())) return preferCpu ? 3 : 13;
      if(register.isMem()) return preferCpu ? 20 : 0;
      return 30;
   }

   private enum RejectionReason {
      OVERLAP,
      LOCAL_PRECHECK,
      MISSING_FRAGMENT,
      CLOBBER
   }

   public static class AttemptResult {
      private final boolean success;
      private final RejectionReason rejectionReason;
      private final Set<ScopeRef> changedScopes;
      private final long allocationResetNanos;
      private final long overlapCheckNanos;
      private final long localPrecheckNanos;
      private final long codeGenerationNanos;
      private final long clobberCheckNanos;

      private AttemptResult(boolean success, RejectionReason rejectionReason, Set<ScopeRef> changedScopes, long allocationResetNanos, long overlapCheckNanos, long localPrecheckNanos, long codeGenerationNanos, long clobberCheckNanos) {
         this.success = success;
         this.rejectionReason = rejectionReason;
         this.changedScopes = changedScopes;
         this.allocationResetNanos = allocationResetNanos;
         this.overlapCheckNanos = overlapCheckNanos;
         this.localPrecheckNanos = localPrecheckNanos;
         this.codeGenerationNanos = codeGenerationNanos;
         this.clobberCheckNanos = clobberCheckNanos;
      }

      private static AttemptResult success(long allocationResetNanos, long overlapCheckNanos, long localPrecheckNanos, long codeGenerationNanos, long clobberCheckNanos) {
         return success(allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, clobberCheckNanos, null);
      }

      private static AttemptResult success(long allocationResetNanos, long overlapCheckNanos, long localPrecheckNanos, long codeGenerationNanos, long clobberCheckNanos, Set<ScopeRef> changedScopes) {
         return new AttemptResult(true, null, changedScopes, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, clobberCheckNanos);
      }

      private static AttemptResult rejected(RejectionReason rejectionReason, long allocationResetNanos, long overlapCheckNanos, long localPrecheckNanos, long codeGenerationNanos, long clobberCheckNanos) {
         return rejected(rejectionReason, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, clobberCheckNanos, null);
      }

      private static AttemptResult rejected(RejectionReason rejectionReason, long allocationResetNanos, long overlapCheckNanos, long localPrecheckNanos, long codeGenerationNanos, long clobberCheckNanos, Set<ScopeRef> changedScopes) {
         return new AttemptResult(false, rejectionReason, changedScopes, allocationResetNanos, overlapCheckNanos, localPrecheckNanos, codeGenerationNanos, clobberCheckNanos);
      }

      public boolean isSuccess() {
         return success;
      }

      public Set<ScopeRef> getChangedScopes() {
         return changedScopes;
      }
   }

   static class OptimisticBound {
      private final Map<LiveRangeEquivalenceClass, Registers.Register> baselineRegisters;
      private final Set<LiveRangeEquivalenceClass> impactfulClasses;
      private final Integer baselineScore;

      OptimisticBound(
            Map<LiveRangeEquivalenceClass, Registers.Register> baselineRegisters,
            Set<LiveRangeEquivalenceClass> impactfulClasses,
            Integer baselineScore) {
         this.baselineRegisters = baselineRegisters;
         this.impactfulClasses = impactfulClasses;
         this.baselineScore = baselineScore;
      }

      /**
       * Return the pre-computed partial score of the baseline (ZP) allocation for this scope.
       * Used by {@link #chooseBestUpliftCombination} to initialise {@code bestPartialScore} so that
       * only combinations that genuinely improve on the baseline are accepted.
       * May be {@code null} if the baseline codegen failed.
       */
      Integer getBaselineScore() {
         return baselineScore;
      }

      boolean cannotBeatBest(RegisterCombination combination, int bestScore) {
         if(baselineScore == null || bestScore == Integer.MAX_VALUE) {
            return false;
         }
         for(Map.Entry<LiveRangeEquivalenceClass, Registers.Register> entry : combination.getAllocation().entrySet()) {
            LiveRangeEquivalenceClass equivalenceClass = entry.getKey();
            Registers.Register baselineRegister = baselineRegisters.get(equivalenceClass);
            if(!Objects.equals(baselineRegister, entry.getValue()) && impactfulClasses.contains(equivalenceClass)) {
               return false;
            }
         }
         return baselineScore >= bestScore;
      }
   }

}

