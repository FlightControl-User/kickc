# Phase 5 Implementation Status - Quick Reference

## TL;DR

**Phase 5 is ~30% done.** Core infrastructure exists but main optimization (delta regeneration) is missing.

---

## Implementation Status Matrix

### ✅ DONE (Already in Place)

| Component | Status | File | Lines | Notes |
|-----------|--------|------|-------|-------|
| Scope-limited overlap check (OPT-U4) | ✅ | Pass4RegisterUpliftCombinations.java | 178-184 | Only checks affected scopes |
| Allocation snapshot + restore (OPT-U3) | ✅ | Pass4RegisterUpliftCombinations.java | 169-177 | Fast restore mechanism |
| Affected scope computation | ✅ | Pass4RegisterUpliftCombinations.java | 340-350 | Identifies callers + called scope |
| Full-program fallback verification | ✅ | Pass4RegisterUpliftCombinations.java | 101-115 | Safety mechanism for scoped results |
| Instrumentation framework | ✅ | Pass4RegisterUpliftCombinations.java | Throughout | Tracks timings and rejections |

**Total: 5/8 subtasks**

---

### ❌ TODO (Still Missing)

| Component | Priority | Effort | Risk | Impact | Notes |
|-----------|----------|--------|------|--------|-------|
| **Baseline ASM + score capture** | P0 | 🟢 Low | 🟢 Low | Enables delta computation | Prerequisite for everything |
| **Delta ASM regeneration** | P0 | 🟡 Medium | 🟡 Medium | 10-50x speedup | Main optimization, uses scopeFilter |
| **Scope-limited clobber checking** | P0 | 🔴 High | 🔴 High | Correctness-critical | Hardest part, many edge cases |
| **Delta score computation** | P1 | 🟡 Medium | 🟡 Medium | Scoring correctness | Depends on delta ASM |
| **Safety mode + verification** | P1 | 🟢 Low | 🟢 Low | Bug prevention | Polish, makes delta mode safe |

**Total: 5/10 subtasks**

---

## Current Code Flow (Without Phase 5)

```
performUplift() 
  └─ for each scope:
     └─ for each combination:
        └─ generateCombinationAsm(combination, scope):
           1. Reset full allocation
           2. Apply combination
           3. Check overlap (scoped ✅)
           4. Generate FULL PROGRAM ASM ❌ ← Main bottleneck
           5. Check clobber (FULL PROGRAM) ❌ ← Should be scoped
           6. Score entire program ❌ ← Should be delta
           7. Return result
```

---

## Target Code Flow (With Phase 5)

```
performUplift():
  1. Capture baseline ASM + baseline score          ← NEW (Task 1)
  2. for each scope:
     └─ for each combination:
        └─ generateDeltaCombinationAsm():
           1. Restore allocation from snapshot      ✅ (already done)
           2. Apply combination
           3. Check overlap (scoped)                ✅ (already done)
           4. Identify affected scopes              ✅ (already done)
           5. Generate DELTA ASM (scopes only)      ← NEW (Task 2)
           6. Check clobber (scoped)                ← NEW (Task 4)
           7. Compute delta score                   ← NEW (Task 3)
           8. Return result
        └─ Fallback: full-program verification     ✅ (already framework)
```

**Expected speedup:** 10-50x on large programs (avoids full codegen per combination)

---

## Dependency Graph

```
Task 1: Capture Baseline
    ↓
Task 2: Delta ASM Regeneration ←→ Task 3: Delta Scoring
    ↓
Task 4: Scope-limited Clobber Checking ← **CRITICAL**
    ↓
Task 5: Safety Mode + Verification
```

**Critical Path:** Task 1 → Task 2 → Task 4

---

## Key Code Locations

### To Add
- `Pass4RegisterUpliftCombinations.generateDeltaCombinationAsm()` ← NEW method for Task 2
- `BaselineAsmAndScore.java` ← NEW class for Task 1
- `Pass4CodeGeneration.generateDelta(scopeFilter)` ← EXTEND existing
- `Pass4AssertNoCpuClobber.hasClobberProblemInScopes()` ← NEW method for Task 4

### To Modify
- `Pass4RegisterUpliftCombinations.generateCombinationAsm()` - add delta path
- `Pass4RegisterUpliftCombinations.chooseBestUpliftCombination()` - use delta scoring
- `Pass4RegisterUpliftCombinations.performUplift()` - capture baseline
- `Compiler.java` - add `enableDeltaRegenerationInUplift` flag

### Already Good
- `Pass4CodeGeneration` - already has `scopeFilter` infrastructure
- Allocation snapshot/restore - already implemented
- Scope-limited overlap check - already implemented

---

## Risk Heat Map

```
SAFETY CRITICAL:
  ┌─────────────────────────────────────┐
  │ Task 4: Clobber Checking            │ 🔴 HIGH
  │ ├─ Phi transitions                  │    Must get right
  │ ├─ Call prepare/finalize            │    Silent bugs possible
  │ ├─ Recursion edge cases             │
  │ └─ ROOT globals                     │
  └─────────────────────────────────────┘

MODERATE:
  ├─ Task 2: Delta ASM Regeneration  🟡 MEDIUM
  │   └─ Verify against full ASM
  └─ Task 3: Delta Scoring           🟡 MEDIUM
      └─ Verify against full scoring

SIMPLE:
  ├─ Task 1: Baseline Capture        🟢 LOW
  │   └─ Just snapshot, no logic
  └─ Task 5: Verification Mode       🟢 LOW
      └─ Wrapper with fallback
```

**Most Important:** Get Task 4 right. It's where regressions hide.

---

## Testing Checklist

- [ ] Regression test suite passes
- [ ] Delta ASM === Full ASM (programmatic comparison)
- [ ] Delta score === Full score (programmatic comparison)
- [ ] Clobber check: scoped === full (programmatic comparison)
- [ ] Uprights test programs (nested calls, globals, recursion)
- [ ] Interrupt handlers compile correctly
- [ ] Phi-heavy control flow works
- [ ] Inline asm boundaries respected
- [ ] Performance: measure uplift time reduction
- [ ] Safety: fallback verification mode works

---

## Next Steps

1. **Read:** `Pass4CodeGeneration.java` - understand `scopeFilter` parameter usage
2. **Prototype:** Task 1 - capture baseline (simplest, enables others)
3. **Test:** Delta ASM regeneration without making it mandatory
4. **Review:** Phi transition logic in existing code
5. **Implement:** Task 4 with always-on fallback verification
6. **Validate:** Against test suite
7. **Measure:** Compiler speed improvements

---

**Last Updated:** 2026-03-26  
**Related Files:**  
- `PHASE_5_IMPLEMENTATION_ANALYSIS.md` - detailed analysis  
- `ROADMAP_UPLIFT.md` - original specification (lines 383-428)

