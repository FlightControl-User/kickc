# Phase 5 - Scope-local / Delta ASM Regeneration: Implementation Analysis

**Analysis Date:** 2026-03-26  
**Based on:** ROADMAP_UPLIFT.md + Pass4RegisterUpliftCombinations.java code review

---

## Executive Summary

Phase 5 is **NOT YET FULLY IMPLEMENTED**, but there is already **partial groundwork** in place:

### Already Implemented (Partial Phase 5 work):
- ✅ Scope-limited overlap checking (`OPT-U4`)
- ✅ AllocationSnapshot + fast restore mechanism (`OPT-U3`)
- ✅ Full-program verification fallback for scoped results
- ✅ Affected scope computation (caller tracking)

### Still Missing (Core Phase 5 work):
- ❌ Baseline ASM + baseline score capture
- ❌ Delta ASM regeneration (only changed scopes)
- ❌ Delta score computation
- ❌ Scope-limited clobber checking
- ❌ Safe early-exit when delta regeneration is complete

---

## What Phase 5 Should Do

From ROADMAP_UPLIFT.md lines 383-428:

### Goal
Stop regenerating the whole program for every tested uplift combination.

### Required Actions

1. **Define a baseline ASM and baseline score**
   - Capture the initial full-program ASM before uplift starts
   - Store its score as a reference point

2. **Regenerate only changed scopes and any necessary callers/call sites**
   - Instead of calling `Pass4CodeGeneration(program, ...).generate()` with whole program
   - Identify which scopes changed in the current combination
   - Only regenerate ASM for those scopes + their callers

3. **Compute score as a delta from the baseline**
   - Don't score the entire regenerated ASM
   - Score only the changed portions
   - Add delta to baseline to get total

4. **Limit clobber checks to affected regions where safe**
   - Currently `Pass4AssertNoCpuClobber(...).hasClobberProblem(false)` checks entire program
   - Should only check blocks/procedures that were affected by the combination change

5. **Keep optional full-program verification behind a debug or safety mode**
   - Safety fallback: after delta choice is made, verify it with full-program generation
   - Similar to the existing logic at lines 101-115 in Pass4RegisterUpliftCombinations.java

---

## Current State of Implementation

### What's Already There

#### 1. Scope-Limited Overlap Check (OPT-U4)
**Location:** Pass4RegisterUpliftCombinations.java:178-184

```java
if(scope != null && !ScopeRef.ROOT.equals(scope)) {
   Set<ScopeRef> changedScopes = getAffectedScopes(program, scope);
   overlapping = isAllocationOverlapping(program, changedScopes);
} else {
   overlapping = isAllocationOverlapping(program);
}
```

**Status:** ✅ Implemented  
**How it helps Phase 5:** Already knows which scopes are affected by a combination

#### 2. Allocation Snapshot + Fast Restore (OPT-U3)
**Location:** Pass4RegisterUpliftCombinations.java:169-177

```java
if(snapshot != null) {
   // Phase 3: fast restore of scope-EC variable allocations only
   snapshot.restore(program.getSymbolInfos());
   program.getRegisterUpliftInstrumentation().recordSnapshotRestoration();
} else {
   new Pass4RegistersFinalize(program).allocate(false, false);
}
```

**Status:** ✅ Implemented  
**How it helps Phase 5:** Faster allocation reset, but still regenerates full program ASM

#### 3. Affected Scopes Computation
**Location:** Pass4RegisterUpliftCombinations.java:340-350

```java
private static Set<ScopeRef> getAffectedScopes(Program program, ScopeRef scope) {
   if(scope == null || ScopeRef.ROOT.equals(scope)) {
      return Collections.emptySet();
   }
   Set<ScopeRef> changedScopes = new LinkedHashSet<>();
   changedScopes.add(scope);
   changedScopes.addAll(program.getCallGraph().getCallerProcs(scope));
   return changedScopes;
}
```

**Status:** ✅ Implemented  
**How it helps Phase 5:** Already identifies which procs must be regenerated

#### 4. Full-Program Fallback Verification
**Location:** Pass4RegisterUpliftCombinations.java:101-115

```java
if(scope != null && !ScopeRef.ROOT.equals(scope)) {
   // Phase 5 safety: verify any new scoped best candidate with full-program generation/checking
   // before accepting it as the global best.
   AttemptResult fullAttemptResult = generateCombinationAsm(combination, program, unknownFragments, null, null);
   // ... check fullAttemptResult ...
}
```

**Status:** ✅ Partially implemented (safety mechanism exists, but not used for delta regeneration)  
**How it helps Phase 5:** Framework for fallback verification

---

## What Still Needs Implementation

### Task 1: Capture Baseline ASM and Score

**Where:** In `Pass4RegisterUpliftCombinations.performUplift()` method

**What to do:**
- Before entering the uplift loop, capture:
  - The current `program.getAsm()` (as a copy/snapshot)
  - Call `getAsmScore(program)` and store as baseline
- Store these in a new class `BaselineAsmAndScore` or similar

**Why:** Everything else is computed as a delta from this baseline

**Complexity:** Low
**Risk:** Very low (read-only capture)

---

### Task 2: Implement Scope-Limited ASM Regeneration

**Where:** `generateCombinationAsm()` method needs a new path

**What to do:**

1. Create a new method signature:
   ```java
   public static AttemptResult generateDeltaCombinationAsm(
       RegisterCombination combination,
       Program program,
       Set<String> unknownFragments,
       ScopeRef scope,
       BaselineAsmAndScore baseline,
       AllocationSnapshot snapshot
   )
   ```

2. In this method:
   - Restore allocation from snapshot
   - Apply combination
   - Instead of calling `new Pass4CodeGeneration(program, ...).generate(program.getAsmExportLibraryName())`
   - Call `new Pass4CodeGeneration(program, ...).generate(program.getAsmExportLibraryName(), scopeFilter)` 
     - where `scopeFilter` is `getAffectedScopes(program, scope)`
   - Keep the baseline ASM + concatenate only the changed chunks

3. Key insight: `Pass4CodeGeneration` already has a `scopeFilter` parameter (per roadmap)

**Complexity:** Medium
**Risk:** Medium (scope filtering must be correct)

**Verification:** Compare full regeneration + scoped regeneration on same input → should be identical

---

### Task 3: Implement Delta Score Computation

**Where:** Scoring logic in `chooseBestUpliftCombination()`

**What to do:**

1. Create a delta-aware scoring function:
   ```java
   int getDeltaScore(Program program, AsmProgram changedAsm, int baselineScore, 
                     Set<ScopeRef> changedScopes, Map<Integer, Integer> loopDepthCache)
   ```

2. Logic:
   - Score the changed scopes only (already have their ASM chunks)
   - Get baseline score for unchanged scopes
   - Return sum

3. Hook it into `chooseBestUpliftCombination()`:
   ```java
   if(deltaRegenerationEnabled && scope != null) {
       combinationScore = getDeltaScore(program, changedAsm, baselineScore, changedScopes, loopDepthCache);
   } else {
       combinationScore = getAsmScore(program, loopDepthCache);
   }
   ```

**Complexity:** Medium  
**Risk:** Medium (scoring model must be correct)

**Verification:** Compare delta score + baseline vs. full-program score → must be identical

---

### Task 4: Implement Scope-Limited Clobber Checking

**Where:** `Pass4AssertNoCpuClobber` or in `generateCombinationAsm()`

**What to do:**

1. Create scope-limited version:
   ```java
   boolean hasClobberProblemInScopes(Program program, Set<ScopeRef> changedScopes, boolean fail)
   ```

2. Instead of walking all ASM blocks, only walk blocks in `changedScopes`

3. For each block, check:
   - What values are live into the block
   - What registers are clobbered within the block
   - If any live value's register is clobbered → error

4. Key issue: **Phi transitions at block boundaries**
   - When a changed scope calls or is called by an unchanged scope, need to check register compatibility
   - This is listed as a main correctness concern in the roadmap

**Complexity:** High  
**Risk:** High (this is where silent bugs can hide)

**Verification:** 
- Run full clobber check
- Run scoped clobber check
- Must both pass or both fail on same input

---

### Task 5: Make Delta Regeneration Optional and Safe

**Where:** `Compiler.pass4RegisterAllocation()` and `Pass4RegisterUpliftCombinations`

**What to do:**

1. Add a compiler flag (e.g., `enableDeltaRegenerationInUplift`)

2. Add a verification mode:
   ```java
   if(enableDeltaRegenerationInUplift) {
       // Use delta path for faster iteration
       AttemptResult result = generateDeltaCombinationAsm(...);
       // After best is found, verify with full generation
       AttemptResult verification = generateCombinationAsm(...full program...);
       if(verification.success != result.success || verification.rejectionReason != result.rejectionReason) {
           throw new CompileError("Delta regeneration verification failed!");
       }
   }
   ```

3. Start with verification mode always enabled until proven stable

**Complexity:** Low  
**Risk:** Low (safety feature)

---

## Implementation Order Recommendation

1. **Task 1** - Capture baseline (safest, lowest risk, enables everything else)
2. **Task 2** - Delta ASM regeneration (medium effort, medium risk, biggest payoff)
3. **Task 4** - Scope-limited clobber checking (critical correctness, highest risk)
4. **Task 3** - Delta score computation (depends on Task 2)
5. **Task 5** - Safety mode and verification (polish)

**Note:** Run regression tests after each task.

---

## Key Files to Modify

1. `src/main/java/dk/camelot64/kickc/passes/Pass4RegisterUpliftCombinations.java`
   - Add delta regeneration methods
   - Modify `chooseBestUpliftCombination()`
   - Modify `generateCombinationAsm()` to support scope-limited generation

2. `src/main/java/dk/camelot64/kickc/passes/Pass4CodeGeneration.java`
   - Ensure `scopeFilter` parameter works correctly
   - May need to extend to support delta generation

3. `src/main/java/dk/camelot64/kickc/passes/Pass4AssertNoCpuClobber.java`
   - Add scope-limited clobber checking method

4. `src/main/java/dk/camelot64/kickc/Compiler.java`
   - Add `enableDeltaRegenerationInUplift` flag
   - Pass it to uplift passes

5. New classes (optional):
   - `BaselineAsmAndScore.java` - holds baseline state
   - `DeltaUpliftVerifier.java` - handles verification logic

---

## Testing Strategy

### Regression Tests (must pass)
- `TestRuntimeAll.java` - full runtime suite
- `TestRuntimeUplifted.java` - uplift-specific tests
- `TestPrograms.java` - program compilation suite

### Specific Phase 5 Tests (new)
1. **Correctness:**
   - Compile same program with delta vs. full regeneration → ASM must be identical
   - Clobber check: scoped vs. full check → same result

2. **Performance:**
   - Measure time: before Phase 5 vs. with Phase 5
   - Track metric: total codegen time inside uplift loop
   - Track metric: total clobber-check time inside uplift loop

3. **Edge cases:**
   - Recursive calls
   - Globals in ROOT scope
   - Interrupt handlers
   - Phi-heavy control flow
   - Call prepare/finalize sequences

---

## Risk Assessment

| Task | Risk Level | Mitigation |
|------|------------|-----------|
| Task 1 (Baseline) | Very Low | Snapshot is read-only |
| Task 2 (Delta ASM) | Medium | Verify scoped ASM == full ASM before shipping |
| Task 3 (Delta Score) | Medium | Compare delta score == full score before shipping |
| Task 4 (Clobber) | **HIGH** | This is where silent bugs hide. Start with verification mode always on. |
| Task 5 (Safety) | Low | Verification mode catches issues |

**Critical:** Task 4 (scope-limited clobber checking) is the highest risk. This is where the roadmap lists correctness concerns:
- globals in ROOT
- phi transitions  ← **Key issue**
- call prepare/finalize
- recursion
- inline asm/library edges
- interrupts

**Recommendation:** Implement Task 4 with an always-on fallback to full-program verification until the implementation is battle-tested.

---

## Success Criteria

- ✅ All regression tests pass
- ✅ Delta regeneration produces identical ASM to full regeneration
- ✅ Uplift time decreases measurably on large programs
- ✅ No new clobber regressions
- ✅ Safety verification mode can be toggled on/off without changing results

