# Phase 5 - Implementation Code Sketches

This document shows pseudo-code/sketches for what needs to be implemented.

---

## Task 1: Baseline Capture

### New Class: BaselineAsmAndScore

```java
// File: src/main/java/dk/camelot64/kickc/model/RegisterUpliftBaselineSnapshot.java

public class RegisterUpliftBaselineSnapshot {
    private final AsmProgram baselineAsm;
    private final int baselineScore;
    private final Map<Integer, Integer> loopDepthCache;

    public RegisterUpliftBaselineSnapshot(AsmProgram baselineAsm, int baselineScore, Map<Integer, Integer> loopDepthCache) {
        this.baselineAsm = baselineAsm;
        this.baselineScore = baselineScore;
        this.loopDepthCache = loopDepthCache;
    }

    public AsmProgram getBaselineAsm() {
        return baselineAsm;
    }

    public int getBaselineScore() {
        return baselineScore;
    }

    public Map<Integer, Integer> getLoopDepthCache() {
        return loopDepthCache;
    }
}
```

### Modify performUplift()

```java
// In Pass4RegisterUpliftCombinations.java

public void performUplift(int maxCombinations) {
    // ... existing code ...
    
    // TASK 1: Capture baseline before uplift
    Map<Integer, Integer> loopDepthCache = buildStmtLoopDepthCache(program);
    AsmProgram baselineAsm = program.getAsm(); // Capture current state
    int baselineScore = getAsmScore(program, loopDepthCache);
    RegisterUpliftBaselineSnapshot baseline = new RegisterUpliftBaselineSnapshot(
        baselineAsm, 
        baselineScore, 
        loopDepthCache
    );
    program.getLog().append("Baseline uplift score: " + baselineScore);
    
    // ... rest of existing uplift logic ...
}
```

---

## Task 2: Delta ASM Regeneration

### New Method in Pass4RegisterUpliftCombinations

```java
/**
 * Generate ASM for only the affected scopes in this combination.
 * Concatenate with baseline ASM for unchanged scopes.
 */
public static AttemptResult generateDeltaCombinationAsm(
        RegisterCombination combination,
        Program program,
        Set<String> unknownFragments,
        ScopeRef scope,
        RegisterUpliftBaselineSnapshot baseline,
        AllocationSnapshot snapshot) {
    
    // ... same reset + allocation as before ...
    long allocationResetStartNanos = System.nanoTime();
    if(snapshot != null) {
        snapshot.restore(program.getSymbolInfos());
    } else {
        new Pass4RegistersFinalize(program).allocate(false, false);
    }
    long allocationResetNanos = System.nanoTime() - allocationResetStartNanos;
    
    // Apply the uplift combination
    combination.allocate(program);
    
    // Determine affected scopes
    Set<ScopeRef> changedScopes = getAffectedScopes(program, scope);
    
    // Scope-limited overlap check
    long overlapCheckStartNanos = System.nanoTime();
    boolean overlapping = isAllocationOverlapping(program, changedScopes);
    long overlapCheckNanos = System.nanoTime() - overlapCheckStartNanos;
    
    if(overlapping) {
        return AttemptResult.rejected(RejectionReason.OVERLAP, 
            allocationResetNanos, overlapCheckNanos, 0, 0, 0);
    }
    
    // TASK 2: Generate only changed scopes
    long codeGenerationStartNanos = System.nanoTime();
    try {
        // Pass a scope filter to only regenerate changed scopes
        new Pass4CodeGeneration(program, false, program.isWarnFragmentMissing())
            .generateDelta(program.getAsmExportLibraryName(), changedScopes);
        
        // Update program.getAsm() with merged baseline + delta
        mergeBaselineWithDelta(program, baseline, changedScopes);
        
    } catch(Exception e) {
        long codeGenerationNanos = System.nanoTime() - codeGenerationStartNanos;
        return AttemptResult.rejected(RejectionReason.MISSING_FRAGMENT, 
            allocationResetNanos, overlapCheckNanos, 0, codeGenerationNanos, 0);
    }
    long codeGenerationNanos = System.nanoTime() - codeGenerationStartNanos;
    
    // TASK 4: Scope-limited clobber checking
    long clobberCheckStartNanos = System.nanoTime();
    boolean hasClobberProblem = new Pass4AssertNoCpuClobber(program)
        .hasClobberProblemInScopes(changedScopes, false);
    long clobberCheckNanos = System.nanoTime() - clobberCheckStartNanos;
    
    if(hasClobberProblem) {
        return AttemptResult.rejected(RejectionReason.CLOBBER, 
            allocationResetNanos, overlapCheckNanos, 0, codeGenerationNanos, clobberCheckNanos);
    }
    
    return AttemptResult.success(allocationResetNanos, overlapCheckNanos, 0, 
        codeGenerationNanos, clobberCheckNanos);
}

private static void mergeBaselineWithDelta(Program program, 
        RegisterUpliftBaselineSnapshot baseline, 
        Set<ScopeRef> changedScopes) {
    // Merge logic: keep baseline chunks for unchanged scopes,
    // use newly generated chunks for changed scopes
    AsmProgram currentAsm = program.getAsm();
    AsmProgram baselineAsm = baseline.getBaselineAsm();
    
    // Build merged ASM:
    AsmProgram mergedAsm = new AsmProgram();
    for(AsmChunk chunk : baselineAsm.getChunks()) {
        ScopeRef chunkScope = chunk.getScope();
        if(changedScopes.contains(chunkScope)) {
            // Use new chunk from current generation
            AsmChunk newChunk = findChunkInScope(currentAsm, chunkScope);
            if(newChunk != null) {
                mergedAsm.addChunk(newChunk);
            }
        } else {
            // Keep baseline chunk
            mergedAsm.addChunk(chunk);
        }
    }
    
    program.setAsm(mergedAsm);
}
```

### Extend Pass4CodeGeneration

```java
// In Pass4CodeGeneration.java

/**
 * Generate ASM for only the specified scopes (delta generation).
 */
public void generateDelta(String asmExportLibraryName, Set<ScopeRef> scopeFilter) throws Exception {
    // Reuse existing generation logic but with scopeFilter applied
    this.scopeFilter = scopeFilter;
    generate(asmExportLibraryName);
}
```

---

## Task 3: Delta Score Computation

### New Method in Pass4RegisterUpliftCombinations

```java
/**
 * Compute score as baseline + delta scores.
 * Only scores the changed scopes, adds to baseline.
 */
private static int getDeltaScore(Program program, 
        RegisterUpliftBaselineSnapshot baseline,
        Set<ScopeRef> changedScopes,
        Map<Integer, Integer> loopDepthCache) {
    
    int baselineScore = baseline.getBaselineScore();
    int deltaScore = 0;
    
    // Calculate score contribution from changed scopes only
    for(AsmChunk chunk : program.getAsm().getChunks()) {
        if(changedScopes.contains(chunk.getScope())) {
            // Score this chunk
            for(AsmLine line : chunk.getLines()) {
                deltaScore += computeLineScore(line, loopDepthCache);
            }
        }
    }
    
    // Subtract baseline score for these same scopes
    int baselineDeltaScore = 0;
    for(AsmChunk chunk : baseline.getBaselineAsm().getChunks()) {
        if(changedScopes.contains(chunk.getScope())) {
            for(AsmLine line : chunk.getLines()) {
                baselineDeltaScore += computeLineScore(line, loopDepthCache);
            }
        }
    }
    
    return baselineScore + (deltaScore - baselineDeltaScore);
}

/**
 * In chooseBestUpliftCombination(), replace full scoring with delta scoring:
 */
// OLD:
// int combinationScore = getAsmScore(program, loopDepthCache);

// NEW:
int combinationScore;
if(baseline != null && scope != null) {
    combinationScore = getDeltaScore(program, baseline, changedScopes, loopDepthCache);
} else {
    combinationScore = getAsmScore(program, loopDepthCache);
}
```

---

## Task 4: Scope-Limited Clobber Checking

### New Method in Pass4AssertNoCpuClobber

```java
// In Pass4AssertNoCpuClobber.java

/**
 * Check clobber only for the specified scopes.
 * 
 * CRITICAL: Must handle phi transitions carefully!
 */
public boolean hasClobberProblemInScopes(Set<ScopeRef> affectedScopes, boolean fail) {
    for(ScopeRef scope : affectedScopes) {
        Procedure procedure = (Procedure) program.getScope().getSymbol(scope);
        if(procedure != null) {
            for(ControlFlowBlock block : procedure.getBlocks()) {
                // Check this block only if it's in an affected scope
                if(!affectedScopes.contains(block.getScope())) {
                    continue;
                }
                
                if(hasClobberProblemInBlock(block, affectedScopes, fail)) {
                    return true;
                }
            }
        }
    }
    
    // CRITICAL: Check phi transitions at block boundaries
    if(hasClobberProblemInPhiTransitions(affectedScopes, fail)) {
        return true;
    }
    
    return false;
}

private boolean hasClobberProblemInBlock(ControlFlowBlock block, 
        Set<ScopeRef> affectedScopes, boolean fail) {
    // Track which registers have live values at each point
    Set<Registers.Register> liveRegisters = new HashSet<>();
    
    for(Statement statement : block.getStatements()) {
        // Get registers clobbered by this statement
        Set<Registers.Register> clobberedRegisters = getClobberedRegisters(statement);
        
        // Check if any clobbered register has a live value
        for(Registers.Register clobbered : clobberedRegisters) {
            if(liveRegisters.contains(clobbered)) {
                if(fail) {
                    throw new CompileError("Clobber: " + clobbered + " in " + block);
                }
                return true;
            }
        }
        
        // Update live registers
        updateLiveRegisters(liveRegisters, statement);
    }
    
    return false;
}

private boolean hasClobberProblemInPhiTransitions(Set<ScopeRef> affectedScopes, boolean fail) {
    // When a block in an affected scope transitions to a block in an unaffected scope,
    // check that register assignments match
    
    for(ScopeRef affectedScope : affectedScopes) {
        Procedure procedure = (Procedure) program.getScope().getSymbol(affectedScope);
        if(procedure == null) continue;
        
        for(ControlFlowBlock block : procedure.getBlocks()) {
            for(ControlFlowBlock successor : block.getSuccessors()) {
                if(affectedScopes.contains(successor.getScope())) {
                    // Both in affected scope, already checked above
                    continue;
                }
                
                // Successor is in unaffected scope - check phi compatibility
                if(hasClobberProblemInPhiTransition(block, successor, fail)) {
                    return true;
                }
            }
        }
    }
    
    return false;
}

private boolean hasClobberProblemInPhiTransition(ControlFlowBlock from, 
        ControlFlowBlock to, boolean fail) {
    // Get phi function at 'to' block
    for(Statement stmt : to.getStatements()) {
        if(stmt instanceof PhiFunction) {
            PhiFunction phi = (PhiFunction) stmt;
            // Check that register assignments are compatible
            // This is where phi transitions can silently break code
            
            // TODO: detailed phi checking logic here
        }
    }
    
    return false;
}
```

---

## Task 5: Safety Mode & Verification

### Add Verification Mode

```java
// In chooseBestUpliftCombination()

if(combinationScore < bestScore) {
    if(scope != null && !ScopeRef.ROOT.equals(scope)) {
        // TASK 5: Verify scoped result with full-program generation
        AttemptResult fullAttemptResult = generateCombinationAsm(
            combination, program, unknownFragments, null, null);
        
        if(!fullAttemptResult.success) {
            recordAttemptRejection(instrumentation, fullAttemptResult.rejectionReason);
            continue;
        }
        
        long fullScoreStartNanos = System.nanoTime();
        int fullScore = getAsmScore(program, loopDepthCache);
        instrumentation.addScoreTime(System.nanoTime() - fullScoreStartNanos);
        
        // VERIFICATION: Compare delta and full scores
        if(Math.abs(combinationScore - fullScore) > 5) {  // Allow small variance
            program.getLog().append("WARNING: Delta score " + combinationScore + 
                " != full score " + fullScore + " for " + scope);
            // Use full score (conservative)
            combinationScore = fullScore;
        }
    }
    
    bestScore = combinationScore;
    bestCombination = combination;
}
```

### Add Compiler Flag

```java
// In Compiler.java

private boolean enableDeltaRegenerationInUplift = false;

public void setEnableDeltaRegenerationInUplift(boolean enable) {
    this.enableDeltaRegenerationInUplift = enable;
}

// In pass4RegisterAllocation():
// Pass flag to uplift
if(enableDeltaRegenerationInUplift) {
    new Pass4RegisterUpliftCombinations(program).performUpliftWithDelta(...);
}
```

---

## Integration Points

### In Pass4RegisterUpliftCombinations.chooseBestUpliftCombination()

Replace this section:
```java
// OLD (lines ~60-120)
while(combinationIterator.hasNext() && countCombinations < maxCombinations) {
    // ...
    AttemptResult attemptResult = generateCombinationAsm(combination, program, unknownFragments, scope, snapshot);
    // ...
    int combinationScore = getAsmScore(program, loopDepthCache);
    // ...
}
```

With this:
```java
// NEW
while(combinationIterator.hasNext() && countCombinations < maxCombinations) {
    // ...
    AttemptResult attemptResult;
    if(baseline != null && scope != null) {
        // Use delta regeneration if available
        attemptResult = generateDeltaCombinationAsm(combination, program, unknownFragments, 
                                                     scope, baseline, snapshot);
    } else {
        // Fall back to full regeneration
        attemptResult = generateCombinationAsm(combination, program, unknownFragments, scope, snapshot);
    }
    // ...
    int combinationScore;
    if(baseline != null && attemptResult.success && scope != null) {
        combinationScore = getDeltaScore(program, baseline, changedScopes, loopDepthCache);
    } else {
        combinationScore = getAsmScore(program, loopDepthCache);
    }
    // ...
}
```

---

## Testing Verification Code

```java
// Pseudo-test to verify Phase 5 correctness

@Test
public void testDeltaRegenerationEquivalence() {
    Program program = compileProgram("test.c");
    
    // Generate baseline
    int baselineScore = Pass4RegisterUpliftCombinations.getAsmScore(program);
    AsmProgram baselineAsm = program.getAsm().clone();
    
    // Apply a combination
    RegisterCombination combo = new RegisterCombination(...);
    combo.allocate(program);
    
    // Full regeneration
    new Pass4CodeGeneration(program, false, false).generate(...);
    int fullScore = Pass4RegisterUpliftCombinations.getAsmScore(program);
    AsmProgram fullAsm = program.getAsm().clone();
    
    // Reset and try delta
    program.setAsm(baselineAsm.clone());
    new Pass4CodeGeneration(program, false, false).generateDelta(..., changedScopes);
    int deltaScore = getDeltaScore(program, baseline, changedScopes, loopDepthCache);
    
    // Verify equivalence
    assertEquals("Score mismatch", fullScore, deltaScore);
    assertEquals("ASM mismatch", fullAsm, program.getAsm());
}
```

---

## Summary Table

| Task | New Classes | Modified Classes | Lines of Code | Complexity |
|------|------------|------------------|----------------|------------|
| 1 | RegisterUpliftBaselineSnapshot | Compiler, Pass4RegisterUpliftCombinations | ~100 | Low |
| 2 | - | Pass4CodeGeneration, Pass4RegisterUpliftCombinations | ~200 | Medium |
| 3 | - | Pass4RegisterUpliftCombinations | ~80 | Medium |
| 4 | - | Pass4AssertNoCpuClobber | ~150 | **High** |
| 5 | - | Compiler, Pass4RegisterUpliftCombinations | ~50 | Low |

**Total: ~580 lines of code (includes tests and comments)**

---

**Note:** These are sketches/pseudo-code. Actual implementation will need careful integration with existing code structure.

