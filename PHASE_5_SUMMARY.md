# Phase 5 Summary - What's Remaining

**Date:** 2026-03-26  
**Analysis of:** KickC ROADMAP_UPLIFT.md Phase 5 section

---

## Executive Summary

**Phase 5 is approximately 30% implemented.**

The infrastructure (Tasks 1-3 infrastructure) is 60% done, but the critical optimizations (Tasks 2-4) need implementation. 

### What's Done ✅
- Scope-limited overlap checking (OPT-U4)
- Allocation snapshots & fast restore (OPT-U3)
- Affected scope computation
- Full-program fallback verification framework

### What's Missing ❌
- Baseline ASM & score capture (Task 1)
- Delta ASM regeneration (Task 2) - THE MAIN OPTIMIZATION
- Scope-limited clobber checking (Task 4) - THE RISKY PART
- Delta score computation (Task 3)
- Safety verification mode (Task 5)

---

## What Phase 5 Is About

**Goal:** Stop regenerating the entire program for every tested uplift combination.

**Current Cost:** For each combination tested:
1. Reset allocation (~100ms)
2. Apply combination (~10ms)
3. **Generate FULL PROGRAM ASM** ← **EXPENSIVE** (~500ms-5s)
4. Check clobber on FULL program (~100ms)
5. Score entire ASM (~100ms)

**Total per combination:** ~700ms-5.2s  
**With 100 combinations:** 70s-520s PER SCOPE

**With Phase 5:** Only regenerate changed scopes (5-30% of program)
**Expected:** 10-50x faster

---

## The 5 Tasks

### Task 1: Capture Baseline ASM & Score
**What:** Before uplift starts, save the current ASM and its score.  
**Why:** Everything else is computed as a delta from this baseline.  
**Effort:** 2-3 hours  
**Risk:** Very low (read-only)

```
Baseline = (AsmProgram, Score, LoopDepthCache)
```

**Status:** Ready to implement  
**Files:** New class `RegisterUpliftBaselineSnapshot.java`

---

### Task 2: Delta ASM Regeneration (MAIN OPTIMIZATION)
**What:** Instead of regenerating the full program, only regenerate the changed scopes.  
**Why:** This is the biggest speedup opportunity.  
**How:**
1. Identify which scopes changed in the combination (already computed)
2. Only generate ASM for those scopes
3. Merge with baseline ASM for unchanged scopes

**Effort:** 8-12 hours  
**Risk:** Medium (scoping must be correct, but testable)

**Status:** Needs implementation  
**Files:** 
- Modify `Pass4RegisterUpliftCombinations.generateCombinationAsm()`
- Extend `Pass4CodeGeneration.generateDelta()`

**Key Insight:** `Pass4CodeGeneration` already has a `scopeFilter` parameter!

---

### Task 3: Delta Score Computation
**What:** Score only the changed scopes and add to baseline.  
**Why:** Avoid scoring the entire program.  
**How:**
```
DeltaScore = Baseline + (Score(ChangedScopes) - Baseline(ChangedScopes))
```

**Effort:** 4-6 hours  
**Risk:** Medium (scoring logic must be correct)

**Status:** Needs implementation  
**Files:** Modify `Pass4RegisterUpliftCombinations.chooseBestUpliftCombination()`

---

### Task 4: Scope-Limited Clobber Checking (CRITICAL!)
**What:** Only check clobber in the affected scopes, not the whole program.  
**Why:** Clobber verification is expensive, and most of program doesn't change.  
**How:**
1. Iterate only blocks in affected scopes
2. Check which registers are clobbered
3. Check if any clobbered registers contain live values
4. **CRITICAL:** Check phi transitions at scope boundaries

**Effort:** 16-24 hours  
**Risk:** HIGH (this is where silent bugs hide!)

**Main correctness concerns:**
- Phi transitions between affected/unaffected scopes ← **KEY ISSUE**
- Call prepare/finalize sequences
- Recursion
- Globals in ROOT scope
- Interrupt handlers

**Status:** Needs implementation  
**Files:** Modify `Pass4AssertNoCpuClobber`

**Why so much effort?** Phi transitions are tricky:
- When changed scope calls unchanged scope, must verify register compatibility
- When changed scope returns to unchanged scope, must verify register compatibility
- When caller/callee relationship changes, must verify everything matches

---

### Task 5: Safety Verification Mode
**What:** Keep an always-on verification that compares delta results against full-program results.  
**Why:** Catch Phase 5 bugs before they cause silent code generation errors.  
**How:**
```
if (delta_enabled && delta_passed) {
    full_result = full_generation(same_combination);
    if (delta_score != full_score) {
        LOG_WARNING();
        use_full_score();  // Conservative
    }
}
```

**Effort:** 2-4 hours  
**Risk:** Very low (safety wrapper)

**Status:** Needs implementation  
**Files:** Modify `Compiler.java`, `Pass4RegisterUpliftCombinations.java`

---

## Implementation Order

1. **Task 1** (2-3h) - Enables Task 2-3
2. **Task 2** (8-12h) - Main optimization  
3. **Task 3** (4-6h) - Completes optimization  
4. **Task 4** (16-24h) - Critical correctness (do slowly, carefully, with lots of testing)
5. **Task 5** (2-4h) - Safety wrapper

**Total:** 32-49 hours (should plan for 40-50 hours + regression testing)

---

## How to Implement Each Task

### Task 1: Capture Baseline
```
In performUplift():
  1. Get loop depth cache
  2. Clone current ASM: baselineAsm = program.getAsm()
  3. Compute score: baselineScore = getAsmScore(program)
  4. Create: baseline = new RegisterUpliftBaselineSnapshot(baselineAsm, baselineScore, cache)
  5. Pass baseline to chooseBestUpliftCombination()
```

### Task 2: Delta Regeneration
```
In generateDeltaCombinationAsm():
  1. Restore allocation from snapshot
  2. Apply combination
  3. Get affected scopes (already done via getAffectedScopes())
  4. Call: Pass4CodeGeneration(...).generateDelta(..., affectedScopes)
  5. Merge: mergeBaselineWithDelta(baseline, changedScopes)
```

### Task 3: Delta Scoring
```
In getDeltaScore():
  1. Score only changed scopes: newScore(changedScopes)
  2. Score baseline for same scopes: oldScore(changedScopes)
  3. Return: baseline + (newScore - oldScore)
```

### Task 4: Scope-Limited Clobber Checking
```
In hasClobberProblemInScopes():
  1. For each block in affected scopes:
     - Track live registers through statements
     - Check for clobbering
  2. For each transition to unaffected scope:
     - Check phi compatibility
     - Verify register assignments match
```

### Task 5: Safety Mode
```
In chooseBestUpliftCombination() after loop:
  1. If delta was used and found best:
     - Run full-program generation
     - Compare scores
     - If mismatch > threshold: log warning, use full score
```

---

## Testing & Verification

### Must-Pass Tests
- [ ] Existing regression test suite (100% pass rate)
- [ ] Uplift-specific runtime tests
- [ ] Program compilation tests

### New Tests (Create)
- [ ] Delta ASM == Full ASM (on multiple programs)
- [ ] Delta score == Full score (on multiple programs)
- [ ] Scoped clobber == Full clobber (on multiple programs)
- [ ] Recursive programs (no regressions)
- [ ] Interrupt handlers (no regressions)
- [ ] Global variables (correct behavior)

### Verification Strategy
1. Implement with **verification mode always ON**
2. Run full regression suite
3. If all pass, keep verification ON for 1 month in releases
4. Only disable verification in next version if zero issues reported

---

## Why Phase 5 is Hard

### The Risky Part: Scope-Limited Clobber Checking

When you only check certain scopes for clobber problems, you can miss bugs at scope boundaries.

**Example Problem:**
```
Procedure A (affected scope):
  call B()      ← must preserve A's live registers
  use result

Procedure B (unaffected scope):
  jsr B
  
If A's live registers don't match B's saved/restored registers,
SILENT CODE CORRUPTION occurs.
```

This is why Task 4 is 16-24 hours. You must:
1. Understand call graphs
2. Understand register conventions
3. Understand phi transitions
4. Test recursion and edge cases
5. Have comprehensive test coverage

**Rule:** If you're not 100% confident in Task 4, keep verification mode ON.

---

## Performance Expectations

### Current Uplift Performance (Without Phase 5)
- Large program: 300+ combinations per scope
- Time per combination: 0.5-5 seconds
- Total uplift time: 2.5-25 minutes PER SCOPE
- Full program with 5 scopes: 12-125 minutes

### With Phase 5 (Goal)
- Time per combination: 50-500ms (10x faster)
- Total uplift time: 25-2.5 minutes PER SCOPE
- Full program with 5 scopes: 2-12 minutes

**Expected improvement:** 5-50x speedup (average 10-15x)

---

## Roadmap Context

Phase 5 is the 5th of 8 phases:

1. ✅ **Phase 0** - Instrumentation & baseline (DONE)
2. ? **Phase 1** - Better search ordering (UNKNOWN)
3. ? **Phase 2** - Cheap pruning before ASM generation (UNKNOWN)
4. ? **Phase 3** - Faster allocation reset (PARTIALLY DONE - snapshot exists)
5. ❌ **Phase 4** - Statement-local memoization (NOT DONE)
6. ❌ **Phase 5** - Delta ASM regeneration (30% DONE) ← YOU ARE HERE
7. ❌ **Phase 6** - Replace cartesian search with smarter search
8. ❌ **Phase 7** - Constraint-based allocator

**Phase 5 is a critical stepping stone** to later phases. Get it right and stable.

---

## Files to Modify

| File | Changes | Lines | Priority |
|------|---------|-------|----------|
| Pass4RegisterUpliftCombinations.java | Main logic | ~400 | P0 |
| Pass4CodeGeneration.java | Add generateDelta() | ~50 | P0 |
| Pass4AssertNoCpuClobber.java | Add scope-limited check | ~150 | P0 |
| Compiler.java | Add flag | ~10 | P1 |
| NEW: RegisterUpliftBaselineSnapshot.java | New class | ~40 | P0 |

**Total new lines:** ~650 lines (including tests, documentation)

---

## Success Criteria

- ✅ Uplift time: 10-50x faster measured
- ✅ All regression tests: 100% pass
- ✅ New Phase 5 tests: 100% pass
- ✅ Zero new clobber bugs reported
- ✅ Final code quality: same or better
- ✅ Safety verification mode: works and can be toggled

---

## Key Takeaways

1. **Phase 5 is 30% done** - mostly infrastructure exists
2. **Task 2 (delta regeneration) is the big win** - 10x speedup
3. **Task 4 (clobber checking) is the risky part** - needs careful implementation
4. **Verification mode is essential** - safety first
5. **Total effort: 40-50 hours** including testing
6. **Critical path: Task 1 → Task 2 → Task 4**

---

**Prepared:** 2026-03-26  
**Prepared by:** Analysis of ROADMAP_UPLIFT.md + Source code review

