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
         Program program
   ) {
      int bestScore = Integer.MAX_VALUE;
      RegisterCombination bestCombination = null;
      int countCombinations = 0;
      // OPT-U10: pre-compute statement-index → loop-depth map once for all combination scoring in this scope
      Map<Integer, Integer> loopDepthCache = buildStmtLoopDepthCache(program);
      while(combinationIterator.hasNext() && countCombinations < maxCombinations) {
         countCombinations++;
         if(countCombinations % 10000 == 0) {
            program.getLog().append("Uplift attempts [" + scope + "] " + countCombinations + "/" + combinationIterator.getNumIterations() + " (limiting to " + maxCombinations + ")");
         }
         RegisterCombination combination = combinationIterator.next();
         if(!generateCombinationAsm(combination, program, unknownFragments, scope)) {
            continue;
         }
         // If no clobber - Find value of the resulting allocation
         int combinationScore = getAsmScore(program, loopDepthCache);  // OPT-U10: use cached loop depths
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + scope + "] ");
            msg.append(combinationScore);
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         if(combinationScore < bestScore) {
            bestScore = combinationScore;
            bestCombination = combination;
            if(bestScore == 0) break;  // OPT-U9: perfect score — cannot do better
         }
      }
      if(bestCombination != null) {
         // Save the best combination in the equivalence class
         bestCombination.store(program.getLiveRangeEquivalenceClassSet());
         program.getLog().append("Uplifting [" + scope + "] best " + bestScore + " combination " + bestCombination.toString());
      }
      if(combinationIterator.hasNext()) {
         program.getLog().append("Limited combination testing to " + countCombinations + " combinations of " + combinationIterator.getNumIterations() + " possible.");
      }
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
    * @return true if the generation was successful
    */
   public static boolean generateCombinationAsm(
         RegisterCombination combination,
         Program program,
         Set<String> unknownFragments,
         ScopeRef scope) {
      // Reset register allocation to original zero page allocation
      new Pass4RegistersFinalize(program).allocate(false, false);
      // Apply the uplift combination
      combination.allocate(program);
      // OPT-U4: scope-limited overlap check — when scope is a known procedure (not ROOT/null),
      // only check blocks in that scope plus its direct callers, since only those ECs changed.
      boolean overlapping;
      if(scope != null && !ScopeRef.ROOT.equals(scope)) {
         Set<ScopeRef> changedScopes = new LinkedHashSet<>();
         changedScopes.add(scope);
         changedScopes.addAll(program.getCallGraph().getCallerProcs(scope));
         overlapping = isAllocationOverlapping(program, changedScopes);
      } else {
         overlapping = isAllocationOverlapping(program);
      }
      if(overlapping) {
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + (scope == null ? "" : scope) + "] ");
            msg.append("overlapping");
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         return false;
      }
      // Generate ASM
      try {
         program.clearPhiTransitions();
         new Pass4CodeGeneration(program, false, program.isWarnFragmentMissing()).generate(program.getAsmExportLibraryName());
      } catch(AsmFragmentTemplateSynthesizer.UnknownFragmentException e) {
         unknownFragments.add(e.getFragmentSignature());
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + (scope == null ? "" : scope) + "] ");
            msg.append("missing fragment " + e.getFragmentSignature());
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         return false;
      }
      boolean hasClobberProblem = new Pass4AssertNoCpuClobber(program).hasClobberProblem(false);
      if(hasClobberProblem) {
         if(program.getLog().isVerboseUplift()) {
            StringBuilder msg = new StringBuilder();
            msg.append("Uplift attempt [" + (scope == null ? "" : scope) + "] ");
            msg.append("clobber");
            msg.append(" allocation: ").append(combination.toString());
            program.getLog().append(msg.toString());
         }
         return false;
      }
      return true;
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
    *
    * @param program The program
    * @param scopeFilter Set of scopes to check — typically the changed scope plus its direct callers
    * @return true if the register allocation contains an overlapping allocation in the filtered scopes.
    */
   static boolean isAllocationOverlapping(Program program, Set<ScopeRef> scopeFilter) {
      for(Graph.Block block : program.getGraph().getAllBlocks()) {
         if(!scopeFilter.contains(block.getScope())) continue;
         for(Statement statement : block.getStatements()) {
            if(isStatementAllocationOverlapping(program, statement)) return true;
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
      List<RegisterUpliftScope> registerUpliftScopes = getProgram().getRegisterUpliftProgram().getRegisterUpliftScopes();
      for(RegisterUpliftScope upliftScope : registerUpliftScopes) {
         RegisterCombinationIterator combinationIterator = upliftScope.getCombinationIterator(getProgram().getRegisterPotentials());
         chooseBestUpliftCombination(
               combinationIterator,
               maxCombinations,
               unknownFragments,
               upliftScope.getScopeRef(),
               getProgram());
      }

      if(unknownFragments.size() > 0) {
         getLog().append("MISSING FRAGMENTS");
         for(String unknownFragment : unknownFragments) {
            getLog().append("  " + unknownFragment);
         }
      }
   }

}

