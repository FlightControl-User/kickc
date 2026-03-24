# KickC Coalesce Logic — Performance Analysis & Bug Report

**Date:** 2026-03-22  
**Scope:** All Java passes involved in memory register coalescing  
**Files analysed:**

| File | Lines |
|------|-------|
| `Pass3PhiMemCoalesce.java` | 151 |
| `Pass4MemoryCoalesce.java` | 398 |
| `Pass4MemoryCoalesceAssignment.java` | 167 |
| `Pass4MemoryCoalesceCallGraph.java` | 131 |
| `Pass4MemoryCoalesceExhaustive.java` | 63 |
| `LiveRangeEquivalenceClass.java` | 203 |
| `LiveRangeEquivalenceClassSet.java` | 126 |
| `LiveRange.java` | 192 |
| `Pass4RegisterUpliftCombinations.java` | 259 |

---

## 1. Summary

The coalescing pipeline runs in four sequential passes:

```
Pass3PhiMemCoalesce          — early SSA phi-copy elimination
Pass4MemoryCoalesceAssignment — score-guided assignment coalescing   ← primary bottleneck
Pass4MemoryCoalesceCallGraph  — call-graph-guided ZP coalescing
Pass4MemoryCoalesceExhaustive — brute-force ZP coalescing (opt-in via -Ocoalesce)
```

Each pass operates on a `LiveRangeEquivalenceClassSet` (a list of `LiveRangeEquivalenceClass` objects).  
The dominant cost is `canCoalesceClobber()`, which calls **full ASM code generation** for every
candidate pair tested. Everything else is proportional to N² (number of equivalence classes).

---

## 2. Complexity Analysis of the Current Implementation

### 2.1 Pass4MemoryCoalesceAssignment — outer loop

```java
do {
    // Rebuild ALL equivalence-class scores from scratch — O(N²·V²)
    CoalesceLiveRangeEquivalenceClassScores scores = new CoalesceLiveRangeEquivalenceClassScores(...);
    List<...> candidates = scores.getCoalesceCandidates();   // O(N² log N)
    for (candidate : candidates) {
        attemptCoalesce(candidate, ...);   // O(ASM-gen) per attempt
    }
} while (change);
```

Let **N** = number of equivalence classes, **V** = average variables per class,
**S** = number of statements, **A** = cost of one full ASM code generation.

| Step | Cost per outer iteration |
|------|--------------------------|
| `CoalesceVarScores` constructor | O(S · V) |
| `CoalesceLiveRangeEquivalenceClassScores` constructor | O(N² · V²) |
| `getCoalesceCandidates()` (sort + dedup) | O(N² log N²) + **O(N⁴) dedup** (see BUG-1, §4) |
| `attemptCoalesce` × candidates | O(N² · A) in the worst case |

The outer loop repeats until no more merges happen. Each successful merge reduces N by 1,
so in the worst case there are N outer iterations, giving **O(N³ · V² + N³ · A)** total.

### 2.2 Pass4MemoryCoalesceExhaustive — double nested loop

```java
do {
    for (thisEC : allECs) {
        for (otherEC : allECs) {
            attemptCoalesce(...)   // restarts on first success
        }
    }
} while (change);
```

Worst-case cost per outer iteration: **O(N² · A)**.  
With N outer iterations: **O(N³ · A)**.  
For large programs A dominates, so this is the most expensive pass.

### 2.3 ASM generation cost (A) — the real bottleneck

`canCoalesceClobber()` invokes:
1. `Pass4RegistersFinalize.allocate()` — re-allocates all registers
2. `Pass4CodeGeneration.generate()` — full ASM generation for the entire program
3. `Pass4AssertNoCpuClobber.hasClobberProblem()` — walks all ASM

For a program with many procedures and a large CFG, **A is O(B·I)** where B = number of basic blocks
and I = average instructions per block.  All three steps are repeated for *every* candidate pair.

---

## 3. Performance Optimizations

### OPT-1 — Early-exit cheap guards before calling `canCoalesceClobber()` ✅ Implemented

**Category:** Ordering / short-circuit  
**File:** `Pass4MemoryCoalesce.java` — `canCoalesce()`  
**Complexity to implement:** Low  
**Estimated speed gain:** 20–50% reduction in `canCoalesce` calls for typical programs  
**Status:** ✅ Implemented 2026-03-23 — see §5 for details

**Problem:**  
`canCoalesce()` runs eight checks in order. `canCoalesceClobber()` (the most expensive, full
ASM re-generation) is the **last** check. However, `canCoalesceThreads()` (call-graph traversal,
O(V·callgraph_depth)) sat *before* the two cheap O(1) import/export checks. The corrected order is:

```
canCoalesceNotEqual      ← O(1) identity
canCoalesceCompatible    ← O(1) register reads
canCoalesceSegments      ← O(1) field compare
canCoalesceImport        ← O(1) set isEmpty      ← moved up from position 6
canCoalesceExport        ← O(1) field read        ← moved up from position 7
canCoalesceVolatile      ← O(V) set lookup
canCoalesceThreads       ← O(V · call-graph depth)
canCoalesceClobber       ← O(A) full ASM gen
```

**Implemented change** (`Pass4MemoryCoalesce.java`):

```java
if (!canCoalesceNotEqual(ec1, ec2))      return false;
if (!canCoalesceCompatible(ec1, ec2, p)) return false;
if (!canCoalesceSegments(ec1, ec2, p))   return false;
if (!canCoalesceImport(ec1, ec2, p))     return false;   // moved up
if (!canCoalesceExport(ec1, ec2, p))     return false;   // moved up
if (!canCoalesceVolatile(ec1, ec2, p))   return false;
if (!canCoalesceThreads(ec1, ec2, t, p)) return false;
if (!canCoalesceClobber(ec1, ec2, u, p)) return false;
```

---

### OPT-2 — Cache the score matrix; only invalidate merged classes

**Category:** Incremental / caching  
**File:** `Pass4MemoryCoalesceAssignment.java`  
**Complexity to implement:** Medium  
**Estimated speed gain:** 60–80% for programs with many classes (the N² rebuild disappears)

**Problem:**  
After each successful coalesce of `(ec1, ec2)` into `ec1'`, the entire
`CoalesceLiveRangeEquivalenceClassScores` is rebuilt from scratch. But only the rows/columns
involving `ec1` or `ec2` actually change. For N equivalence classes, this wastes O(N² · V²) work
per merge.

**Recommended change:**  
Keep a mutable score matrix as a field of the coalescer. After a merge:
1. Remove the row/column for `ec2`.
2. Recompute the row/column for `ec1'` only (O(N · V²) instead of O(N² · V²)).

```java
// pseudocode
private MutableScoreMatrix scoreMatrix;

public void coalesce() {
    scoreMatrix = new MutableScoreMatrix(program);
    boolean change;
    do {
        change = false;
        List<Candidate> candidates = scoreMatrix.getCandidatesSorted();
        for (Candidate c : candidates) {
            if (attemptCoalesce(c, ...)) {
                scoreMatrix.invalidate(c.ec1, c.ec2);   // remove ec2, recompute ec1
                change = true;
                break;   // restart with updated matrix
            }
        }
    } while (change);
}
```

---

### OPT-3 — `getCoalesceCandidates()` deduplication is O(N⁴) — replace with HashSet

**Category:** Algorithmic — data structure  
**File:** `Pass4MemoryCoalesceAssignment.java` — `CoalesceLiveRangeEquivalenceClassScores.getCoalesceCandidates()`  
**Complexity to implement:** Low  
**Estimated speed gain:** 10–40% of candidate-building time for large N

**Problem:**  
```java
if (!candidates.contains(candidate)) {   // O(N²) per call — candidates.contains uses equals()
    candidates.add(candidate);
}
```
This is called O(N²) times, giving **O(N⁴) total** for deduplication.

`LiveRangeEquivalenceClassCoalesceCandidate.hashCode()` is already implemented correctly as
`ec1.hashCode() + ec2.hashCode()` (commutative). A `LinkedHashSet` would deduplicate in O(1)
amortised:

```java
LinkedHashSet<Candidate> seen = new LinkedHashSet<>();
for (LiveRangeEquivalenceClass ec1 : scores.keySet()) {
    for (LiveRangeEquivalenceClass ec2 : scores.get(ec1).keySet()) {
        seen.add(new Candidate(ec1, ec2, scores.get(ec1).get(ec2)));
    }
}
List<Candidate> candidates = new ArrayList<>(seen);
candidates.sort((a, b) -> b.getScore() - a.getScore());
return candidates;
```

---

### OPT-4 — `CoalesceVarScores` uses `LinkedHashMap` for outer and inner maps; replace inner with `HashMap`

**Category:** Data structure selection  
**File:** `Pass4MemoryCoalesceAssignment.java` — `CoalesceVarScores`  
**Complexity to implement:** Trivial  
**Estimated speed gain:** 5–15%

**Problem:**  
`scores` is `LinkedHashMap<VariableRef, LinkedHashMap<VariableRef, Integer>>`.
The inner map is used only for `get`/`put`; insertion order is never needed.
`HashMap` has lower constant-factor overhead.

**Recommended change:**
```java
private Map<VariableRef, Map<VariableRef, Integer>> scores = new HashMap<>();
// inner: HashMap instead of LinkedHashMap
scores.computeIfAbsent(var1, k -> new HashMap<>()).put(var2, score);
```

---

### OPT-5 — `Pass4MemoryCoalesceExhaustive` restarts from the beginning after every single merge

**Category:** Algorithmic — iteration strategy  
**File:** `Pass4MemoryCoalesceExhaustive.java`  
**Complexity to implement:** Low  
**Estimated speed gain:** Up to 50% fewer iterations in programs with many mergeable classes

**Problem:**  
```java
for (thisEC : allECs) {
    for (otherEC : allECs) {
        if (attemptCoalesce(...)) return true;   // immediately exits, outer loop restarts
    }
}
```
After merging `(ec1, ec2)`, only the classes *involving* `ec1` need to be re-tested.
Returning immediately and restarting causes `O(k)` already-tested pairs to be retested,
where `k` = index of the successful pair.

**Recommended change:**  
Keep a work-queue of "dirty" classes (those that changed). On merge, add the merged class
to the queue instead of restarting from index 0:

```java
Deque<LiveRangeEquivalenceClass> workQueue = new ArrayDeque<>(lrecs);
while (!workQueue.isEmpty()) {
    LiveRangeEquivalenceClass ec = workQueue.poll();
    for (LiveRangeEquivalenceClass other : snapshot(lrecs)) {
        if (attemptCoalesce(ec, other, ...)) {
            workQueue.addFirst(ec);   // ec may have grown — recheck it
            break;
        }
    }
}
```

---

### OPT-6 — `canCoalesceClobber()` resets and regenerates the *entire* program's ASM for every candidate

**Category:** Algorithmic — scope reduction  
**File:** `Pass4MemoryCoalesce.java` — `canCoalesceClobber()`  
**Complexity to implement:** Low (sub-step A) → High (sub-step B)  
**Estimated speed gain:** 5–15% immediately (sub-step A); 2–10× on large programs (sub-step B)

**Problem — three steps, only one is real work for memory coalescing:**  
`generateCombinationAsm` runs three sequential steps each time a candidate pair is tested:

```
1. Pass4RegistersFinalize.allocate()          re-allocates all N registers to ZP
2. Pass4CodeGeneration.generate()             full ASM generation for ALL procedures
3. Pass4AssertNoCpuClobber.hasClobberProblem() walks ALL generated ASM
```

Step 3 is the key issue. Inside `hasClobberProblem()` the very first thing the loop body does is:

```java
if (aliveVarRegister.isMem()) {
    // No need to check a zp-register - here we are only interested in CPU registers
    continue;
}
```

Because `canCoalesceCompatible()` already guarantees both equivalence classes are in memory
(`if (!register1.isMem() || !register2.isMem()) return false`), and `allocate()` resets
everything back to ZP first, **every alive variable will hit that `continue`**. The clobber
check unconditionally returns `false` for every memory coalesce candidate. It is a structural
no-op that was inherited from `Pass4RegisterUpliftCombinations` where it genuinely matters
(uplift moves variables into A/X/Y; memory coalescing never does).

Of the three steps, the relevance for memory coalescing is:

| Step | Relevant? | Reason |
|------|-----------|--------|
| `isAllocationOverlapping()` | **Yes** | Detects two variables with overlapping effective live ranges landing on the same ZP address |
| `Pass4CodeGeneration.generate()` | **Partially** | Needed only to check fragment availability: when coalescing makes two operands of the same statement share an address the fragment signature changes (e.g. `vbuz1=vbuz2_plus_vbuz3` → `vbuz1=vbuz1_plus_vbuz2`) and the new template may not exist |
| `hasClobberProblem()` | **Never** | Skips all memory-allocated variables explicitly; always returns `false` |

**Two-stage recommended fix:**

**Sub-step A (Low effort) — eliminate the dead clobber check:**  
Replace the reuse of `generateCombinationAsm()` in `canCoalesceClobber()` with a dedicated
memory-coalesce helper that omits the `hasClobberProblem()` call:

```java
private static boolean canCoalesceMemory(LiveRangeEquivalenceClass ec1,
                                          LiveRangeEquivalenceClass ec2,
                                          Set<String> unknownFragments,
                                          Program program) {
    Registers.Register register1 = ec1.getRegister();
    RegisterCombination combination = new RegisterCombination();
    combination.setRegister(ec2, register1);
    // Reset + apply combination
    new Pass4RegistersFinalize(program).allocate(false, false);
    combination.allocate(program);
    // 1. Live-range overlap at allocation level
    if (Pass4RegisterUpliftCombinations.isAllocationOverlapping(program)) return false;
    // 2. Fragment availability check (hasClobberProblem intentionally omitted —
    //    it is always false for memory registers; see COALESCE_ANALYSIS.md §3 OPT-6)
    try {
        program.clearPhiTransitions();
        new Pass4CodeGeneration(program, false, program.isWarnFragmentMissing())
            .generate(program.getAsmExportLibraryName());
    } catch (AsmFragmentTemplateSynthesizer.UnknownFragmentException e) {
        unknownFragments.add(e.getFragmentSignature());
        return false;
    }
    return true;
}
```

**Sub-step B (High effort) — scope-limited code generation:**  
Even after sub-step A, `Pass4CodeGeneration.generate()` still regenerates ASM for ALL
procedures even when the coalesced variables appear in only one. Collect the set of procedures
containing any variable from `ec1` or `ec2`, regenerate ASM only for those (plus their
call-chain for phi-transition fragment generation), and skip all other procedures. This
requires a scoped variant of `Pass4CodeGeneration.generate()`.

**Applicability to `Pass4RegisterUpliftCombinations`:**

| Sub-step | Applicable to uplift? | Reason |
|----------|----------------------|--------|
| **6A** — drop `hasClobberProblem()` | ❌ No | Uplift moves variables *into* A/X/Y; the clobber check is the reason the function exists for uplift |
| **6B** — scoped generation | ⚠️ Partially | `performUplift()` already iterates per scope, but `generateCombinationAsm()` still regenerates the whole program per combination. Two extra constraints apply: (1) the minimum scope for a correct clobber check is the tested procedure **plus its full call chain** (clobber propagates through JSR); (2) `getAsmScore()` needs ASM for all chunks. The scoring constraint can be resolved by caching the scores of all other scopes from one full-program pass at the start, then only regenerating the current scope per combination. |

---

### OPT-7 — `LiveRangeEquivalenceClass.contains()` uses `List.contains()` — O(V) linear scan

**Category:** Data structure  
**File:** `LiveRangeEquivalenceClass.java`  
**Complexity to implement:** Low  
**Estimated speed gain:** Small constant factor (called in hot paths)

**Problem:**  
```java
public boolean contains(VariableRef variable) {
    return variables.contains(variable);   // ArrayList.contains — O(V)
}
```
`variables` is an `ArrayList`. For equivalence classes with many variables (after many merges),
this is O(V). `addVariable` and `contains` are both in hot paths during coalescing.

**Recommended change:**  
Add a parallel `HashSet<VariableRef> variableSet` field that is kept in sync with the list:

```java
private List<VariableRef> variables = new ArrayList<>();
private Set<VariableRef> variableSet = new HashSet<>();

public void addVariable(VariableRef v) {
    if (variableSet.contains(v)) return;   // O(1) early exit
    variableSet.add(v);
    variables.add(v);
    ...
}

public boolean contains(VariableRef v) {
    return variableSet.contains(v);   // O(1)
}
```

---

### OPT-8 — `LiveRangeEquivalenceClassSet.consolidate()` calls `equivalenceClasses.remove()` — O(N)

**Category:** Data structure  
**File:** `LiveRangeEquivalenceClassSet.java` — `consolidate()`  
**Complexity to implement:** Medium  
**Estimated speed gain:** 5–10% on large N

**Problem:**  
```java
public void consolidate(LiveRangeEquivalenceClass ec, LiveRangeEquivalenceClass other) {
    ec.addAll(other);
    equivalenceClasses.remove(other);   // ArrayList.remove — O(N) scan
}
```
Called O(N) times during coalescing, giving O(N²) total for list removal.

**Recommended change:**  
Change `equivalenceClasses` from `ArrayList` to `LinkedHashSet` (or maintain a separate index).
`LinkedHashSet.remove()` is O(1) amortised. Iteration order is preserved.

---

### OPT-9 — `CoalesceLiveRangeEquivalenceClassScores` scores all pairs including impossible ones ✅ Implemented

**Category:** Algorithmic — candidate pruning  
**File:** `Pass4MemoryCoalesceAssignment.java`  
**Complexity to implement:** Medium  
**Estimated speed gain:** 30–60% of score computation time  
**Status:** ✅ Implemented 2026-03-23 — see §5.1 for details

**Problem:**  
The inner constructor loops over **all N² pairs** to compute scores, including pairs that would
trivially fail the cheap pre-checks (different segments, different sizes, reserved ZP, etc.).
These pairs will never be candidates, but their score computation consumes O(V²) work.

**Recommended change:**  
Pre-filter the pair space before score computation using the cheap checks:

```java
for (LiveRangeEquivalenceClass ec1 : allECs) {
    for (LiveRangeEquivalenceClass ec2 : allECs) {
        if (ec1 == ec2) continue;
        if (!canCoalesceCompatible(ec1, ec2, program)) continue;   // cheap
        if (!canCoalesceSegments(ec1, ec2, program)) continue;     // cheap
        if (!canCoalesceImport(ec1, ec2, program)) continue;       // cheap
        incScore(ec1, ec2, varScores);
    }
}
```

---

### OPT-10 — `Pass4MemoryCoalesceCallGraph` rebuilds `allCallingScopes` for each EC on every outer iteration ✅ Implemented

**Category:** Caching  
**File:** `Pass4MemoryCoalesceCallGraph.java`  
**Complexity to implement:** Low  
**Estimated speed gain:** 10–20% of call-graph pass time  
**Status:** ✅ Implemented 2026-03-23 — see §5.1 for details

**Problem:**  
```java
for (LiveRangeEquivalenceClass thisEC : allECs) {
    Set<ScopeRef> allCallingScopes = new LinkedHashSet<>();
    for (ScopeRef ecScope : getEquivalenceClassScopes(thisEC)) {
        allCallingScopes.addAll(callGraph.getRecursiveCallerProcs(ecScope));
    }
    ...
}
```
The call graph does not change between iterations. `getRecursiveCallerProcs` for each scope can
be computed once and cached in a `Map<ScopeRef, Set<ScopeRef>>` before the outer loop.

---

## 4. Bugs Found

### BUG-1 — `getCoalesceCandidates()` deduplication uses `List.contains()` — O(N⁴) and semantically fragile

**File:** `Pass4MemoryCoalesceAssignment.java`  
**Severity:** Correctness + Performance  
**Lines:** 148–160

```java
if (!candidates.contains(candidate)) {
    candidates.add(candidate);
}
```

`candidates.contains(candidate)` uses `LiveRangeEquivalenceClassCoalesceCandidate.equals()`,
which correctly treats `(ec1, ec2)` and `(ec2, ec1)` as equal. However, the **same pair can
appear with two different scores** — once as `(ec1→ec2, score_ab)` and once as `(ec2→ec1, score_ba)`.

Since scores are built symmetrically (both `(a,b)` and `(b,a)` are added to the score matrix
in `incScore`), the pair is guaranteed to appear twice in the score map, with potentially
different Integer object references. The first occurrence wins because the second is deduplicated
away. This means the **final score used for sorting depends on the iteration order of the
`LinkedHashMap`**, which is insertion-order — not score-order.

This is a **non-determinism hazard**: on different JVM runs or after refactoring map insertions,
the order in which `(ec1, ec2)` vs `(ec2, ec1)` entries are iterated may change, causing
different coalesce decisions and different generated ASM.

**Fix:**  
Use a `LinkedHashSet` for deduplication (as described in OPT-3), and when the same pair is
encountered a second time, keep the **maximum** score:

```java
Map<Candidate, Integer> bestScore = new LinkedHashMap<>();
for (LiveRangeEquivalenceClass ec1 : scores.keySet()) {
    for (LiveRangeEquivalenceClass ec2 : scores.get(ec1).keySet()) {
        Candidate c = new Candidate(ec1, ec2, 0);
        int s = scores.get(ec1).get(ec2);
        bestScore.merge(c, s, Math::max);
    }
}
List<Candidate> candidates = bestScore.entrySet().stream()
    .map(e -> new Candidate(e.getKey().getEc1(), e.getKey().getEc2(), e.getValue()))
    .sorted((a, b) -> b.getScore() - a.getScore())
    .collect(Collectors.toList());
```

---

### BUG-2 — `LiveRangeEquivalenceClass.addAll()` does not merge metadata sets

**File:** `LiveRangeEquivalenceClass.java` — `addAll()`  
**Severity:** Correctness  
**Lines:** 120–127

```java
public void addAll(LiveRangeEquivalenceClass other) {
    liveRange.add(other.liveRange);
    variables.addAll(other.variables);
    for (VariableRef varRef : other.variables) {
        set.setVarClass(varRef, this);
    }
}
```

**Missing:** the four metadata caches are NOT updated when merging:

- `baseNameVariables`
- `volatileVariables`
- `asmImportLibraryVariables`
- `asmExportLibraryProcedure`

This means after a `consolidate()`, the merged class loses the metadata from `other`. Subsequent
calls to `hasVolatile()`, `hasImport()`, `hasExport()`, and `getSingleVariableBase()` on the
merged class will return **stale / incorrect results**.

For example: if `ec2` contains a volatile variable and `ec1` does not, merging them via
`consolidate(ec1, ec2)` causes the merged class to silently lose its volatile flag. Future
`canCoalesceVolatile()` checks on the merged class will incorrectly allow coalescence that
should be rejected.

**Fix:**  
```java
public void addAll(LiveRangeEquivalenceClass other) {
    liveRange.add(other.liveRange);
    variables.addAll(other.variables);
    baseNameVariables.addAll(other.baseNameVariables);
    volatileVariables.addAll(other.volatileVariables);
    asmImportLibraryVariables.addAll(other.asmImportLibraryVariables);
    if (other.asmExportLibraryProcedure != null) {
        if (asmExportLibraryProcedure == null) {
            asmExportLibraryProcedure = other.asmExportLibraryProcedure;
        } else if (!asmExportLibraryProcedure.equals(other.asmExportLibraryProcedure)) {
            throw new RuntimeException("Compilation error! Merging ECs with different export procedures: "
                + asmExportLibraryProcedure.getFullName() + " vs " + other.asmExportLibraryProcedure.getFullName());
        }
    }
    for (VariableRef varRef : other.variables) {
        set.setVarClass(varRef, this);
    }
}
```

---

### BUG-3 — `Pass4MemoryCoalesceExhaustive` iterates a live list while modifying it via `consolidate()`

**File:** `Pass4MemoryCoalesceExhaustive.java`  
**Severity:** Potential `ConcurrentModificationException` / undefined iteration  
**Lines:** 49–56

```java
for (LiveRangeEquivalenceClass thisEC : liveRangeEquivalenceClassSet.getEquivalenceClasses()) {
    for (LiveRangeEquivalenceClass otherEC : liveRangeEquivalenceClassSet.getEquivalenceClasses()) {
        boolean modified = Pass4MemoryCoalesce.attemptCoalesce(...);
        if (modified) return true;   // exits before the list mutation causes problems
    }
}
```

`attemptCoalesce` calls `liveRangeEquivalenceClassSet.consolidate()`, which calls
`equivalenceClasses.remove(other)` on the same `ArrayList` being iterated. The `return true`
immediately after prevents a `ConcurrentModificationException` in most runs, but the
`equivalenceClasses` list is obtained by `getEquivalenceClasses()`, which returns a **direct
reference** to the internal list. The `for-each` loop internally holds an `Iterator`; once
`remove()` is called on the list through a different path, the iterator's `modCount` is
invalidated.

In practice the early `return true` hides this, but it is a fragile contract. If a future
refactor removes the early return or wraps it, this becomes a live bug.

**Fix:**  
Take a snapshot before iteration:
```java
List<LiveRangeEquivalenceClass> snapshot =
    new ArrayList<>(liveRangeEquivalenceClassSet.getEquivalenceClasses());
for (LiveRangeEquivalenceClass thisEC : snapshot) {
    for (LiveRangeEquivalenceClass otherEC : snapshot) {
        ...
    }
}
```
Or have `getEquivalenceClasses()` return an unmodifiable view, and expose a separate
`getEquivalenceClassesSnapshot()` for passes that may modify during iteration.

---

### BUG-4 — `canCoalesceThreads()` uses `toArray()[0]` without size check

**File:** `Pass4MemoryCoalesce.java`  
**Severity:** Potential `ArrayIndexOutOfBoundsException`  
**Lines:** 134–137

```java
Procedure proc1 = program.getScope().getProcedure((ProcedureRef) threads1.toArray()[0]);
Procedure proc2 = program.getScope().getProcedure((ProcedureRef) threads2.toArray()[0]);
if (proc1.isAsmExportLibraryProcedure() && proc2.isAsmExportLibraryProcedure()) {
```

The code checks `threads1.isEmpty()` and `threads2.isEmpty()` above (and returns `false` if
either is empty). So it is true that both are non-empty at this point. However, the code
immediately accesses `threads1.toArray()[0]` without checking `size() >= 1` — while the
preceding check does handle empty, it does **not** handle the case where the `isEmpty()` check
and the `toArray()` call are non-atomic in a multi-threaded context (minor), and more
importantly the code relies on `toArray()[0]` implicitly asserting size ≥ 1 with no error
message if that assumption is broken by a future change.

**Fix (defensive):**
```java
if (threads1.isEmpty() || threads2.isEmpty()) return false;
ScopeRef head1 = threads1.iterator().next();
ScopeRef head2 = threads2.iterator().next();
Procedure proc1 = program.getScope().getProcedure((ProcedureRef) head1);
Procedure proc2 = program.getScope().getProcedure((ProcedureRef) head2);
```
Use `iterator().next()` rather than `toArray()[0]` — cleaner, no array allocation, no implicit cast risk.

---

### BUG-5 — `CoalesceVarScores` scores ALL variable pairs, including variables in the same equivalence class

**File:** `Pass4MemoryCoalesceAssignment.java`  
**Severity:** Minor correctness / wasted work  
**Lines:** 61–72

```java
for (VariableRef definedVar : definedVars) {
    for (VariableRef usedVar : usedVars) {
        incScore(definedVar, usedVar);
    }
}
```

If `definedVar` and `usedVar` are already in the **same** equivalence class, scoring them
is wasted — they cannot be merged further. The resulting score inflates the apparent benefit
of the already-merged class, which is then passed to `CoalesceLiveRangeEquivalenceClassScores`
where it would be filtered by the same-class check anyway. However the inflated per-variable
scores are never used beneficially.

**Fix:**
```java
LiveRangeEquivalenceClassSet lrecs = program.getLiveRangeEquivalenceClassSet();
for (VariableRef definedVar : definedVars) {
    for (VariableRef usedVar : usedVars) {
        if (lrecs.getEquivalenceClass(definedVar) != lrecs.getEquivalenceClass(usedVar)) {
            incScore(definedVar, usedVar);
        }
    }
}
```

---

## 5. Optimization Priority Table

| # | Category | File | Effort | Speed Gain | Risk | Status |
|---|----------|------|--------|-----------|------|--------|
| OPT-3 | Algorithmic – dedup | CoalesceAssignment | **Low** | 10–40% cand. build | Low | ✅ Implemented |
| OPT-4 | Data structure | CoalesceAssignment | **Trivial** | 5–15% | None | ✅ Implemented |
| OPT-7 | Data structure | LiveRangeEquivalenceClass | **Low** | Small constant | Low | ✅ Implemented |
| OPT-8 | Data structure | LiveRangeEquivalenceClassSet | **Medium** | 5–10% | Low | |
| OPT-1 | Guard ordering | Pass4MemoryCoalesce | **Low** | 20–50% | Low | ✅ Implemented |
| OPT-9 | Candidate pruning | CoalesceAssignment | **Medium** | 30–60% score comp | Medium | ✅ Implemented |
| OPT-10 | Caching | CoalesceCallGraph | **Low** | 10–20% | Low | ✅ Implemented |
| OPT-2 | Incremental matrix | CoalesceAssignment | **Medium** | 60–80% matrix rebuild | Medium | |
| OPT-5 | Work queue | CoalesceExhaustive | **Low** | up to 50% iter | Low | |
| OPT-6 | Scoped ASM gen / dead clobber removal | Pass4MemoryCoalesce | **Low→High** | 5–15% (A); 2–10× (B) | Low→High | |

---

## 5.1 Implemented Optimizations

### OPT-1 — Implemented (2026-03-23)

**`Pass4MemoryCoalesce.java` — `canCoalesce()`**

The two O(1) guards `canCoalesceImport()` and `canCoalesceExport()` were moved from positions 6–7
to positions 4–5, immediately after the three cheapest O(1) checks and *before* the O(V)
`canCoalesceVolatile()` and the O(V·callgraph_depth) `canCoalesceThreads()` checks.

**Before:**
```
canCoalesceNotEqual       O(1)
canCoalesceCompatible     O(1)
canCoalesceSegments       O(1)
canCoalesceVolatile       O(V)
canCoalesceThreads        O(V·depth)   ← expensive
canCoalesceImport         O(1)         ← was here
canCoalesceExport         O(1)         ← was here
canCoalesceClobber        O(A)
```

**After:**
```
canCoalesceNotEqual       O(1)
canCoalesceCompatible     O(1)
canCoalesceSegments       O(1)
canCoalesceImport         O(1)         ← moved up
canCoalesceExport         O(1)         ← moved up
canCoalesceVolatile       O(V)
canCoalesceThreads        O(V·depth)
canCoalesceClobber        O(A)
```

Any pair that would be blocked by an import/export constraint (common in library builds) is now
rejected before the call-graph traversal, saving O(V·depth) per blocked pair.  
Regression tested: `TestRuntime` 30/30 ✅

---

### OPT-3 — Implemented (2026-03-22)

**`Pass4MemoryCoalesceAssignment.java` — `CoalesceLiveRangeEquivalenceClassScores`**

The constructor previously iterated all N² ordered pairs, calling `incScore(ec1, ec2)` and
`incScore(ec2, ec1)` for every pair. Because `CoalesceVarScores` is symmetric
(`getScore(a,b) == getScore(b,a)`), both calls produce identical scores — half the work was
wasted and the score map had 2× as many entries as necessary.

**Change 1 — Upper-triangle constructor:**  
```java
// before: O(N²) pairs, each pair scored twice
for (ec1 : allECs) for (ec2 : allECs) if (ec1 != ec2) incScore(ec1, ec2, ...);

// after: O(N²/2) pairs, each pair scored once
for (int i = 0; i < allECs.size(); i++)
    for (int j = i+1; j < allECs.size(); j++)
        incScore(allECs.get(i), allECs.get(j), ...);
```

**Change 2 — `getCoalesceCandidates()` no longer needs deduplication:**  
Since the map now contains exactly one entry per unordered pair, the previous BUG-1 fix
(`LinkedHashMap` + `merge` + stream) is replaced with a plain iterate-and-sort:
```java
for (outer : scores.entrySet())
    for (inner : outer.getValue().entrySet())
        candidates.add(new Candidate(outer.getKey(), inner.getKey(), inner.getValue()));
candidates.sort(...);
```

**Net effect:** ~50% reduction in `incScore` calls, ~50% smaller score map,
zero deduplication overhead, no stream allocation.  
Regression tested: `TestRuntime` 30/30 ✅

---

### OPT-4 — Implemented (2026-03-22)

**`Pass4MemoryCoalesceAssignment.java` — `CoalesceVarScores` and `CoalesceLiveRangeEquivalenceClassScores`**

Replaced `LinkedHashMap` with `HashMap` where insertion order is never observed:

| Map | Change | Reason |
|-----|--------|--------|
| `CoalesceVarScores.scores` (outer) | `LinkedHashMap` → `HashMap` | Only accessed via `getScore()`/`setScore()` — pure lookups, never iterated |
| `CoalesceVarScores.scores` (inner) | `LinkedHashMap` → `HashMap` | Same — `get`/`put` only |
| `CoalesceLiveRangeEquivalenceClassScores.scores` (outer) | **Kept `LinkedHashMap`** | Iterated in `getCoalesceCandidates()` — `HashMap` iteration non-determinism changes tie-breaking for equal-score candidates, producing different ASM (confirmed by `testKnightTour` failure) |
| `CoalesceLiveRangeEquivalenceClassScores.scores` (inner) | `LinkedHashMap` → `HashMap` | `get`/`put` only via `getScore()`/`setScore()`, never iterated |

**Net effect:** Reduced constant-factor overhead for all `getScore`/`setScore` operations in
the hot inner loop of the score-building phase. No algorithmic change.  
Regression tested: `TestRuntime` 30/30 ✅

---

### OPT-9 — Implemented (2026-03-23)

**`Pass4MemoryCoalesceAssignment.java` — `CoalesceLiveRangeEquivalenceClassScores` constructor and `getCoalesceCandidates()`**

Two related changes were made together:

**Change 1 — Upper-triangle loop + pre-filter guards:**  
The constructor previously iterated all N² ordered pairs via a double `for-each`, scoring every
pair in both directions even though `incScore(ec1, ec2)` and `incScore(ec2, ec1)` produce
identical results (because `CoalesceVarScores` is symmetric). It was also called for pairs that
can never coalesce (incompatible type/size, different segment, imported).

The constructor now uses an upper-triangle index loop, so each unordered pair is visited exactly
once (N²/2 iterations). Before calling the O(V²) `incScore`, three cheap O(1) guards filter out
permanently-incompatible pairs:

```java
for (int i = 0; i < allECs.size(); i++) {
    LiveRangeEquivalenceClass ec1 = allECs.get(i);
    for (int j = i + 1; j < allECs.size(); j++) {
        LiveRangeEquivalenceClass ec2 = allECs.get(j);
        if (!Pass4MemoryCoalesce.canCoalesceCompatible(ec1, ec2, program)) continue;  // O(1)
        if (!Pass4MemoryCoalesce.canCoalesceSegments(ec1, ec2, program))   continue;  // O(1)
        if (!Pass4MemoryCoalesce.canCoalesceImport(ec1, ec2, program))     continue;  // O(1)
        incScore(ec1, ec2, varScores);                                                // O(V²)
    }
}
```

`canCoalesceCompatible`, `canCoalesceSegments`, and `canCoalesceImport` were widened from
`private` to package-private in `Pass4MemoryCoalesce.java` to allow this reuse.

**Change 2 — Remove O(N²) `contains()` dedup from `getCoalesceCandidates()`:**  
The old constructor produced duplicate (ec1, ec2) and (ec2, ec1) entries, requiring an O(N²)
`List.contains()` dedup on every addition (total O(N⁴)). The upper-triangle loop guarantees
each pair appears in the score map exactly once, so the `contains()` check was removed entirely.

**Net effect:**
- ~50% fewer `incScore` calls
- 30–60% fewer calls overall when many pairs are filtered by the pre-guards
- O(N⁴) dedup replaced by O(1) no-op
- Smaller score map (one entry per pair instead of two)

Regression tested: `TestRuntime` 30/30 ✅

---

### OPT-10 — Implemented (2026-03-23)

**`Pass4MemoryCoalesceCallGraph.java` — `coalesce()` public and private methods**

`getRecursiveCallerProcs(scopeRef)` builds a fresh `ArrayList` via recursive call-graph
traversal on every call — O(depth) per invocation. It was called for every scope in every
equivalence class on every outer `do-while` iteration, even though the call graph is
completely immutable during coalescing.

A `Map<ScopeRef, Collection<ScopeRef>> callerProcsCache` is now built once in the public
`coalesce()` method and passed to the inner `coalesce()` method across all iterations.
The hot scope-lookup uses `computeIfAbsent`:

```java
// public coalesce() — built once for the lifetime of this coalesce pass
CallGraph callGraph = getProgram().getCallGraph();
Map<ScopeRef, Collection<ScopeRef>> callerProcsCache = new HashMap<>();
do {
    modified = coalesce(..., callGraph, callerProcsCache);
} while (modified);

// inside the inner loop (was: callGraph.getRecursiveCallerProcs(ecScope))
allCallingScopes.addAll(
    callerProcsCache.computeIfAbsent(ecScope, callGraph::getRecursiveCallerProcs)
);
```

Each unique `ScopeRef` now traverses the call graph at most once per compiler run regardless
of how many outer iterations the pass makes.

**Net effect:** 10–20% reduction of call-graph pass time in programs with many equivalence
classes and multiple outer iterations.  
Regression tested: `TestRuntime` 30/30 ✅

---

## 6. Bug Priority Table

| # | File | Severity | Impact | Fix effort | Status |
|---|------|----------|--------|-----------|--------|
| BUG-2 | LiveRangeEquivalenceClass | **High** | Stale metadata after merge; wrong coalesce decisions | Low | ✅ Fixed |
| BUG-1 | CoalesceAssignment | **Medium** | Non-deterministic sort order; different ASM on different runs | Low | ✅ Fixed |
| BUG-3 | CoalesceExhaustive | **Medium** | Fragile iterator invalidation, hidden by early return | Low | ✅ Fixed |
| BUG-5 | CoalesceAssignment | **Low** | Inflated scores for already-merged pairs | Low | ✅ Fixed |
| BUG-4 | Pass4MemoryCoalesce | **Low** | Implicit size assumption, no array OOB in current code | Trivial | ✅ Fixed |

### Fixes Applied (2026-03-22)

All five bugs were fixed and regression-tested against the full `TestRuntime` suite (30 tests, 0 failures).

#### BUG-2 — `LiveRangeEquivalenceClass.addAll()` now merges all metadata

`LiveRangeEquivalenceClass.java` — `addAll()` now merges:
- `baseNameVariables`
- `volatileVariables`
- `asmImportLibraryVariables`
- `asmExportLibraryProcedure` (with conflict detection)

#### BUG-3 — `Pass4MemoryCoalesceExhaustive` now iterates a snapshot

`Pass4MemoryCoalesceExhaustive.java` — takes `new ArrayList<>(liveRangeEquivalenceClassSet.getEquivalenceClasses())` before iterating so that `consolidate()` cannot invalidate the iterator.

#### BUG-1 — `getCoalesceCandidates()` now uses max-score dedup map

`Pass4MemoryCoalesceAssignment.java` — replaced `List.contains()` O(N⁴) dedup with a `LinkedHashMap` keyed on the unordered candidate pair using `merge(..., Math::max)`, guaranteeing deterministic highest-score selection.

#### BUG-5 — `CoalesceVarScores` now skips same-equivalence-class pairs

`Pass4MemoryCoalesceAssignment.java` — added a guard inside `CoalesceVarScores` constructor to skip variable pairs where both variables are already in the same equivalence class.

#### BUG-4 — `canCoalesceThreads()` now uses `iterator().next()`

`Pass4MemoryCoalesce.java` — replaced `toArray()[0]` with `threads1.iterator().next()` / `threads2.iterator().next()`.

---

## 7. Recommended Implementation Order

The following order maximises impact with minimum risk:

1. **BUG-2** — Fix `addAll()` to merge metadata. Correctness fix, zero observable performance
   change, easy to test.
2. **BUG-3** — Snapshot the EC list before iteration in `CoalesceExhaustive`. One line change.
3. **OPT-3 + BUG-1** — Replace `List.contains` dedup with `LinkedHashSet` + max-score merge.
   Fixes the non-determinism bug and removes O(N⁴) dedup in one change.
4. **OPT-4** — Switch inner map from `LinkedHashMap` to `HashMap`. Trivial.
5. **OPT-7** — Add `variableSet: HashSet` to `LiveRangeEquivalenceClass`. Low risk, hot path.
6. **OPT-1** — Reorder `canCoalesceThreads` after `canCoalesceImport/Export`. One line move.
7. **OPT-9 + BUG-5** — Pre-filter pairs before scoring, skip same-EC pairs.
8. **OPT-10** — Cache call-graph scope lookups.
9. **OPT-5** — Work-queue in `CoalesceExhaustive`.
10. **OPT-2** — Incremental score matrix invalidation.
11. **OPT-8** — Switch `equivalenceClasses` to `LinkedHashSet`.
12. **OPT-6** — Scoped ASM generation (major refactor, significant payoff for large programs).

---

## 8. Appendix — Call Chains for the Critical Path

```
Pass4MemoryCoalesceAssignment.coalesce()
  └─ CoalesceLiveRangeEquivalenceClassScores.<init>()          O(N²·V²)
       └─ incScore()                                           × N²
            └─ CoalesceVarScores.getScore()                    O(1)
  └─ getCoalesceCandidates()                                   O(N²·logN + N⁴ dedup BUG-1)
  └─ attemptCoalesce()                                         × up to N² candidates
       └─ canCoalesce()
            ├─ canCoalesceNotEqual()                           O(1)
            ├─ canCoalesceCompatible()                         O(1)
            ├─ canCoalesceSegments()                           O(1)
            ├─ canCoalesceImport()                             O(1)  [OPT-1: moved before Volatile/Threads]
            ├─ canCoalesceExport()                             O(1)  [OPT-1: moved before Volatile/Threads]
            ├─ canCoalesceVolatile()                           O(1)  [uses cached sets]
            ├─ canCoalesceThreads()                            O(V·callgraph_depth)
            └─ canCoalesceClobber()                            O(A) ← DOMINANT COST
                 └─ generateCombinationAsm()
                      ├─ Pass4RegistersFinalize.allocate()     O(N·V)
                      ├─ isAllocationOverlapping()             O(S·V) — needed
                      ├─ Pass4CodeGeneration.generate()        O(B·I) FULL PROGRAM — needed (fragment availability)
                      └─ Pass4AssertNoCpuClobber.check()       O(ASM size) — NO-OP for memory coalescing
                                                               (skips all isMem() variables; always returns false)
       └─ consolidate()
            └─ equivalenceClasses.remove()                     O(N)  BUG-3 / OPT-8
            └─ addAll()                                        missing metadata BUG-2 (fixed)
```


