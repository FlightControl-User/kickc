# Phase 5 Implementation Checklist

## Overview
This is an actionable checklist for implementing Phase 5 - Scope-local / Delta ASM Regeneration.

---

## Phase 5 Tasks

### ✅ Task 1: Baseline ASM + Score Capture
**Status:** Ready to implement  
**Effort:** 🟢 Low (2-3 hours)  
**Risk:** 🟢 Low

- [ ] Create new class: `RegisterUpliftBaselineSnapshot.java`
- [ ] Add fields:
  - [ ] `AsmProgram baselineAsm`
  - [ ] `int baselineScore`
  - [ ] `Map<Integer, Integer> loopDepthCache`
- [ ] Add getters for all three
- [ ] Modify `performUplift()` to capture baseline:
  - [ ] Call `buildStmtLoopDepthCache(program)` 
  - [ ] Get current `program.getAsm()`
  - [ ] Call `getAsmScore(program, loopDepthCache)`
  - [ ] Create `RegisterUpliftBaselineSnapshot` instance
  - [ ] Store in local variable for passing to `chooseBestUpliftCombination()`
- [ ] Add instrumentation logging:
  - [ ] Log baseline score
  - [ ] Log that baseline was captured
- [ ] **Testing:**
  - [ ] Baseline score should remain constant across test suite
  - [ ] No performance regression from capture

---

### ❌ Task 2: Delta ASM Regeneration
**Status:** Needs implementation  
**Effort:** 🟡 Medium (8-12 hours)  
**Risk:** 🟡 Medium

- [ ] Add new method: `generateDeltaCombinationAsm()` in Pass4RegisterUpliftCombinations
  - [ ] Accept same parameters as `generateCombinationAsm()` + baseline + snapshot
  - [ ] Implement allocation reset (same as current)
  - [ ] Implement combination allocation (same as current)
  - [ ] Implement scope-limited overlap check (reuse existing OPT-U4)
  - [ ] Compute `changedScopes = getAffectedScopes(program, scope)`
  - [ ] Call `Pass4CodeGeneration(...).generateDelta(..., changedScopes)`
  - [ ] Implement `mergeBaselineWithDelta()` helper
  - [ ] Handle missing fragments gracefully
  - [ ] Return AttemptResult

- [ ] Extend `Pass4CodeGeneration`:
  - [ ] Add method: `generateDelta(String exportLib, Set<ScopeRef> scopeFilter)`
  - [ ] Verify existing `scopeFilter` parameter works correctly
  - [ ] Test that `scopeFilter` prevents generation of non-affected scopes
  - [ ] Test that affected scopes ARE fully generated

- [ ] Implement `mergeBaselineWithDelta()` helper:
  - [ ] Iterate baseline ASM chunks
  - [ ] For each chunk, check if in `changedScopes`
  - [ ] If yes: use new chunk from current generation
  - [ ] If no: keep baseline chunk
  - [ ] Assemble merged AsmProgram
  - [ ] Set it as `program.getAsm()`

- [ ] **Testing:**
  - [ ] Delta ASM chunk count should be reasonable (not generate whole program)
  - [ ] Merged ASM + baseline should be identical to full-program generation
  - [ ] No segfaults or exceptions during merge
  - [ ] Comparison: `fullAsm == mergedAsm` for sample programs

---

### ❌ Task 3: Delta Score Computation
**Status:** Depends on Task 2  
**Effort:** 🟡 Medium (4-6 hours)  
**Risk:** 🟡 Medium

- [ ] Create method: `getDeltaScore()` in Pass4RegisterUpliftCombinations
  - [ ] Accept: `program, baseline, changedScopes, loopDepthCache`
  - [ ] Get baseline score
  - [ ] Calculate score contribution from `changedScopes` ONLY
  - [ ] Subtract baseline contribution from same scopes
  - [ ] Return: `baselineScore + (newDelta - oldDelta)`

- [ ] Modify `chooseBestUpliftCombination()`:
  - [ ] After `generateDeltaCombinationAsm()` succeeds
  - [ ] Replace full scoring with delta scoring:
    ```
    if(baseline != null && scope != null) {
        combinationScore = getDeltaScore(program, baseline, changedScopes, loopDepthCache);
    } else {
        combinationScore = getAsmScore(program, loopDepthCache);
    }
    ```
  - [ ] Pass `changedScopes` to delta scoring method

- [ ] **Testing:**
  - [ ] Delta score + baseline == full-program score (exact match)
  - [ ] Verify on: simple programs, programs with recursion, interrupt handlers
  - [ ] Verify on: ROOT scope changes vs. procedure scope changes
  - [ ] Verify that early-stop (score == 0) works correctly

---

### ❌ Task 4: Scope-Limited Clobber Checking
**Status:** Most critical, needs careful implementation  
**Effort:** 🔴 High (16-24 hours)  
**Risk:** 🔴 High (silent bugs possible!)

- [ ] Add method: `hasClobberProblemInScopes()` in Pass4AssertNoCpuClobber
  - [ ] Accept: `Set<ScopeRef> affectedScopes, boolean fail`
  - [ ] Iterate only blocks in affected scopes
  - [ ] For each block:
    - [ ] Call `hasClobberProblemInBlock(block, affectedScopes, fail)`
    - [ ] If found: return true (or throw if fail==true)

- [ ] Implement: `hasClobberProblemInBlock()`
  - [ ] Track live registers through statements
  - [ ] For each statement:
    - [ ] Get clobbered registers
    - [ ] Check if any are in `liveRegisters`
    - [ ] If yes: clobber problem found
    - [ ] Update `liveRegisters` for next statement

- [ ] Implement: `hasClobberProblemInPhiTransitions()` (CRITICAL!)
  - [ ] For each block in `affectedScopes`
  - [ ] For each successor outside `affectedScopes`
  - [ ] Get phi functions at successor
  - [ ] Verify register assignments are compatible
  - [ ] Check that caller's outgoing values match callee's incoming values
  - [ ] THIS IS WHERE BUGS HIDE - be extra careful!

- [ ] Edge cases to handle:
  - [ ] Calls from affected scope to unaffected scope
  - [ ] Returns from affected scope (where callers are unaffected)
  - [ ] Global variables in ROOT (should still be checked)
  - [ ] Recursive calls
  - [ ] Interrupt handlers and their clobber requirements
  - [ ] Multi-register values (e.g., 16-bit values in A:Y)

- [ ] **Testing:**
  - [ ] For known-good program: `scopedClobberCheck == fullClobberCheck`
  - [ ] Recursive programs: compile without regressions
  - [ ] Programs with interrupts: no new regressions
  - [ ] Programs with global variables: correct clobber checking
  - [ ] Phi-heavy programs: no false positives/negatives
  - [ ] **Create explicit regression test for each edge case**

---

### ❌ Task 5: Safety Mode + Verification
**Status:** Polish layer  
**Effort:** 🟢 Low (2-4 hours)  
**Risk:** 🟢 Low

- [ ] Add compiler flag:
  - [ ] In `Compiler.java`: `private boolean enableDeltaRegenerationInUplift = false;`
  - [ ] Add setter: `setEnableDeltaRegenerationInUplift(boolean enable)`
  - [ ] Pass flag to uplift logic

- [ ] Implement verification wrapper in `chooseBestUpliftCombination()`:
  - [ ] When delta score found (and scope != null)
  - [ ] After loop completes with best combination found
  - [ ] Call full-program generation with best combination
  - [ ] Compare: `deltaScore vs fullScore`
  - [ ] If mismatch > threshold: log warning, use full score
  - [ ] This catches phase 5 bugs before they ship

- [ ] Add verification for ASM equivalence:
  - [ ] Compare: `deltaAsm vs fullAsm`
  - [ ] If different: log detailed comparison, use full ASM
  - [ ] This catches regeneration bugs

- [ ] Add verification for clobber checking:
  - [ ] Compare: `scopedClobberResult vs fullClobberResult`
  - [ ] If different: log warning
  - [ ] Conservatively use full clobber check

- [ ] **Testing:**
  - [ ] Verification mode catches intentional bugs (e.g., wrong delta score)
  - [ ] No performance penalty when verification passes
  - [ ] Clear error messages when verification fails

---

## Cross-Cutting Concerns

### Performance Instrumentation
- [ ] Add timers in `generateDeltaCombinationAsm()`:
  - [ ] Time: baseline capture
  - [ ] Time: delta ASM regeneration
  - [ ] Time: delta score computation
  - [ ] Time: scope-limited clobber check
- [ ] Compare against full-program timings
- [ ] Goal: 10-50x speedup in uplift loop

### Logging & Debugging
- [ ] Log when delta mode is enabled
- [ ] Log baseline score
- [ ] Log affected scopes per combination
- [ ] Log delta scores vs. full scores (when different)
- [ ] Log clobber check results (scoped vs. full)
- [ ] Log merge process (which chunks from baseline, which new)

### Code Organization
- [ ] Keep Phase 5 code in existing files, don't create new passes
- [ ] Use comments to mark Phase 5 sections:
  ```java
  // Phase 5: delta ASM regeneration
  // ...
  ```
- [ ] Keep fallback to full-program path always available
- [ ] No breaking changes to existing API

---

## Regression Testing Checklist

### Must Pass (Existing Test Suites)
- [ ] `TestRuntimeAll.java` - full runtime suite
- [ ] `TestRuntimeUplifted.java` - uplift-specific tests  
- [ ] `TestPrograms.java` - program compilation
- [ ] `TestProgramsFast.java` - fast smoke tests

### New Phase 5 Tests (Create if missing)
- [ ] Test: Delta ASM == Full ASM on simple program
- [ ] Test: Delta ASM == Full ASM on recursive program
- [ ] Test: Delta ASM == Full ASM with interrupts
- [ ] Test: Delta score == Full score
- [ ] Test: Scoped clobber check == Full clobber check
- [ ] Test: Early-stop optimization works (score == 0)

### Edge Case Tests
- [ ] Program with only ROOT scope changes
- [ ] Program with only procedure scope changes
- [ ] Program with caller-callee changes
- [ ] Program with recursive calls
- [ ] Program with interrupt handlers
- [ ] Program with global variables
- [ ] Program with phi-heavy control flow
- [ ] Program with inline asm
- [ ] Program with library calls (external scope)

---

## Definition of Done

Phase 5 is complete when:

- [ ] ✅ All 5 tasks implemented
- [ ] ✅ All regression tests pass
- [ ] ✅ All new Phase 5 tests pass
- [ ] ✅ No performance regression
- [ ] ✅ Measured speedup: 10-50x on uplift loop
- [ ] ✅ No new CVE/security issues
- [ ] ✅ Code reviewed by maintainers
- [ ] ✅ Documentation updated
- [ ] ✅ Verification mode can be toggled and passes all tests

---

## Timeline Estimate

| Task | Effort | Dependencies | Est. Duration |
|------|--------|--------------|----------------|
| 1 | Low | None | 2-3 hours |
| 2 | Medium | Task 1 | 8-12 hours |
| 3 | Medium | Task 1,2 | 4-6 hours |
| 4 | **High** | Task 1,2,3 | **16-24 hours** |
| 5 | Low | Task 1-4 | 2-4 hours |
| **Regression Testing** | **Medium** | Tasks 1-5 | **8-12 hours** |
| **Documentation** | Low | Tasks 1-5 | 2 hours |

**Total: 42-63 hours (1-2 weeks with testing)**

**Critical Path:** Task 1 → Task 2 → Task 4 (24-39 hours minimum)

---

## Risk Mitigation Strategy

1. **Implement Task 1 first** - lowest risk, enables everything
2. **Always run regression tests** after each task
3. **Use verification mode** until Phase 5 is battle-tested
4. **Start with verification mode ALWAYS ON** in production builds
5. **Only disable verification** in -Ofast mode after 1 month of no issues
6. **Keep full-program fallback** always available (don't delete code path)
7. **Create detailed logging** to debug issues if they occur
8. **Test on real programs** from user community, not just test suite

---

## Success Metrics

- [ ] Uplift compile time: 10-50x faster on large programs
- [ ] Zero new regressions in test suite
- [ ] Final code quality: same or better than current
- [ ] Binary size: same or smaller
- [ ] Zero clobber-related bugs reported post-ship

---

**Created:** 2026-03-26  
**Last Updated:** 2026-03-26  
**Status:** Ready to implement Task 1

