# KickC Register Uplift — Performance Analysis & Optimisation Strategy

**Date:** 2026-03-23  
**Scope:** All Java passes involved in register uplift  
**Companion document:** `COALESCE_ANALYSIS.md`

**Files analysed:**

| File | Lines |
|------|-------|
| `Pass4RegisterUpliftCombinations.java` | 259 |
| `Pass4RegisterUpliftPotentialInitialize.java` | 93 |
| `Pass4RegisterUpliftPotentialRegisterAnalysis.java` | 201 |
| `Pass4RegisterUpliftRemains.java` | 46 |
| `Pass4RegistersFinalize.java` | 277 |
| `Pass4AssertNoCpuClobber.java` | 182 |
| `Pass4CodeGeneration.java` | 1390 |
| `PassNCalcRegisterUpliftProgram.java` | 54 |
| `RegisterUpliftProgram.java` | 46 |
| `RegisterUpliftScope.java` | 69 |
| `RegisterCombination.java` | 59 |
| `RegisterCombinationIterator.java` | 60 |
| `RegisterPotentials.java` | 61 |
| `CallGraph.java` | 391 |
| `LiveRangeVariablesEffectiveCallPaths.java` | 456 |

---

## 1. Summary

The uplift pipeline attempts to promote SSA variables from zero-page (ZP) memory into the
6502's scarce CPU registers (A, X, Y, optionally Z). It runs in four sequential sub-passes:

```
Pass4RegisterUpliftPotentialInitialize       — assign initial candidate registers to each EC
Pass4RegisterUpliftPotentialRegisterAnalysis  — iteratively prune always-clobbered candidates
Pass4RegisterUpliftCombinations.performUplift — per-scope combinatorial search → pick best ASM score
Pass4RegisterUpliftRemains.performUplift      — catch remaining singleton uplifts
```

The **dominant cost** is inside `chooseBestUpliftCombination`:  
for every candidate combination inside every scope, a **full program ASM generation** is
executed. This makes uplift O(P × M × A) where P = number of scopes, M = combination cap
(default 100), and A = cost of one full ASM generation.

For large programs (hundreds of procedures, thousands of statements) uplift is the **single
biggest compile-time bottleneck**, easily dominating all other passes combined.

---

## 1a. Fragment Clobber Infrastructure — Current State

> **Short answer:** No — there is no overall table mapping fragment signature → clobbered
> registers. The per-fragment clobber *class* exists but is lazy, not indexed, and not
> persisted to disk.

### What exists today

| Where | What it provides |
|-------|-----------------|
| `AsmFragmentClobber` | Boolean struct: `{clobberA, clobberX, clobberY, clobberZ}` |
| `AsmFragmentTemplate.getClobber()` | Returns `AsmFragmentClobber` for **one** template |
| `AsmFragmentTemplateSynthesizer.synthesisGraph` | `Map<String, AsmFragmentSynthesis>` — contains all known templates |
| `AsmFragmentTemplateCache` (in memory) | `Map<String, AsmFragmentTemplate>` — maps signature → best template |

### What is missing

1. **No pre-built clobber index** — there is no `Map<String, AsmFragmentClobber>` anywhere.
   To get the clobber for a signature you must: look up the `AsmFragmentTemplate` in the
   `synthesisGraph` or `fragmentCache`, then call `.getClobber()`.

2. **`getClobber()` is lazy** — the clobber field in `AsmFragmentTemplate` starts as `null`.
   It is only populated the first time `getClobber()` (or `getBodyAsm()`) is called, which
   triggers `initAsm()`: the template body is parsed, a dummy instance is assembled through
   `AsmFragmentInstance.generate()`, and the resulting `CpuClobber` is stored. This means
   clobber data has no cost until the template is first used — but also cannot be queried
   without that one-time assembly cost.

3. **The disk cache stores only the ASM body** — the `fragment-cache-mos6502x.asm` file uses
   the format:
   ```
   //FRAGMENT vbuz1=vbuz2_plus_vbuz3
   lda {z2}
   clc
   adc {z3}
   sta {z1}
   ```
   There is **no `CLOBBER:` annotation**. On every new compile run, the lazy `initAsm()`
   re-assembles the body to recompute the clobber — even though the result is deterministic
   and could have been saved.

### Impact on uplift

Because there is no pre-built clobber index, `generateCombinationAsm()` (called for every
combination in every scope) must run the full `Pass4CodeGeneration.generate()` +
`hasClobberProblem()` cycle just to answer the question "does this allocation clobber a live
register?" — a question that could be answered in O(1) per statement if the index existed.

Building the clobber index (ALT-3 in §7) closes this gap. The `AsmFragmentClobber` struct
and `getClobber()` method are already in place; only the pre-computation step, the cache
persistence, and the fast lookup path are new work.

---

## 2. The Uplift Pipeline in Detail

### 2.1 Phase 1 — Potential register initialisation (`Pass4RegisterUpliftPotentialInitialize`)

For each live-range equivalence class (EC):
- If the programmer declared an explicit `register(A)` / `register(X)` / `register(Y)` / ZP
  address: that is the **only** potential.
- Otherwise: the default ZP register + `{A, X, Y, Z}` if the EC is a single byte and not
  volatile.

Result: `RegisterPotentials` maps every EC → `List<Register>`.

### 2.2 Phase 2 — Potential pruning (`Pass4RegisterUpliftPotentialRegisterAnalysis`)

Iterates until fixed point:

```java
do {
    change = new Pass4RegisterUpliftPotentialRegisterAnalysis(program).findPotentialRegisters();
} while (change);
```

Inner loop: for every basic block / statement, iterate all register combinations for
referenced ECs. Generate per-statement ASM (`generateStatementAsm`) — **not** full program
ASM. Compute which registers are clobbered by ALL combinations; remove those from the
potential sets of non-assigned alive variables.

**Cost:** O(B × C_stmt^V_stmt × A_stmt) where B = blocks, C_stmt = max potential
count per variable, V_stmt = max variables per statement, A_stmt = cost of one statement
ASM generation.

Because `generateStatementAsm` is cheap (O(I_stmt)), this phase is not a bottleneck for
typical programs. However, it is iterative and on dense programs with many cross-statement
live variables it can become slow (see OPT-P1, §6).

### 2.3 Phase 3 — Scope grouping (`PassNCalcRegisterUpliftProgram`)

Groups ECs by their owning scope (procedure). Sorts ECs within each scope by descending
variable-register weight (cycles saved). Sorts scopes by descending total weight.

This determines the **order** in which scopes are tested: the heaviest (most time-critical)
scope is uplifted first.

### 2.4 Phase 4 — Combination search (`Pass4RegisterUpliftCombinations.performUplift`)

```java
for (RegisterUpliftScope upliftScope : registerUpliftScopes) {
    RegisterCombinationIterator it = upliftScope.getCombinationIterator(registerPotentials);
    chooseBestUpliftCombination(it, maxCombinations, unknownFragments, scope, program);
}
```

`chooseBestUpliftCombination` inner loop (per scope S):

```
while (iterator.hasNext() && countCombinations < maxCombinations):
    1. generateCombinationAsm(combination, program, ...)   ← DOMINANT COST
       a. Pass4RegistersFinalize.allocate(false, false)    — restore committed state
       b. combination.allocate(program)                    — apply this scope's combo
       c. isAllocationOverlapping(program)                 — reject if ZP collision
       d. Pass4CodeGeneration.generate(...)                — FULL PROGRAM ASM GEN
       e. Pass4AssertNoCpuClobber.hasClobberProblem(false) — FULL PROGRAM CLOBBER CHECK
    2. getAsmScore(program)                                — FULL PROGRAM scoring
    3. track best score
bestCombination.store(program.getLiveRangeEquivalenceClassSet())   — commit best
```

**Crucial state management note:**  
`Pass4RegistersFinalize.allocate(false, false)` does NOT reassign ZP addresses. It
iterates every EC and, for variables with a source-declared `register`, overrides the EC
register. For all other variables it leaves the EC's register unchanged. Then it calls
`storeRegisterAllocation()` which copies the EC register into `Variable.allocation`.

Because earlier scopes' ECs have their best allocation stored by `bestCombination.store()`
into the EC objects, those allocations survive the `allocate(false, false)` reset:  

> **The committed allocations of all previously processed scopes are preserved during later
> scope searches.** Each scope's combination search is done against the true best state of
> all heavier scopes, not against a ZP blank-slate.

### 2.5 Phase 5 — Remaining uplift (`Pass4RegisterUpliftRemains`)

After all scopes have been searched, iterates ECs sorted by weight and tries each remaining
ZP single-byte EC individually against its potential registers. Uses the same
`chooseBestUpliftCombination` machinery, so still calls `generateCombinationAsm` for each
attempt.

---

## 3. Complexity Analysis

Let:
- **P** = number of uplifted scopes (procedures + root)  
- **N_S** = number of uplifable ECs in scope S (byte-sized, non-volatile, with ≥ 2 potentials)  
- **R** = average number of potential registers per EC after pruning (typically 2–4)  
- **M** = `maxCombinations` cap (default 100)  
- **A** = cost of one full `Pass4CodeGeneration.generate()` = O(B × I) where B = blocks, I = instructions/block  
- **B** = total basic blocks in program  
- **I** = average instructions per block  

### 3.1 Phase 2 (potential analysis) cost

```
O( iterations × B × C_stmt^V_stmt × A_stmt )
```

Typically 1–3 outer iterations, V_stmt ≤ 3, C_stmt ≤ 4, A_stmt = O(I_stmt) ≈ constant.
Not a major bottleneck in practice.

### 3.2 Phase 4 (combination search) cost — dominant

For each scope S in order 1..P:

| Step | Cost |
|------|------|
| Combinations generated | `min(R^N_S, M)` ≤ M |
| `isAllocationOverlapping` | O(B × V_alive) |
| `Pass4CodeGeneration.generate()` | O(B × I) = A |
| `hasClobberProblem` | O(ASM chunks) ≈ A |
| `getAsmScore` | O(ASM chunks) ≈ A |
| **Cost per scope** | **M × 3A** |
| **Total (P scopes)** | **P × M × 3A = O(P × M × B × I)** |

For a program with 50 procedures, M=100, B=500 blocks, I=5 instructions, and A = 2500 work
units: **50 × 100 × 7500 = 37,500,000 work units** — purely from uplift.

Coalesce adds only O(N² × A) ≤ O(N² × 7500). Uplift is typically **5–20× more expensive**
than coalesce on the same program.

### 3.3 Phase 5 (remains) cost

Each remaining EC calls `chooseBestUpliftCombination` with 1 EC → R combinations.
With E_remain remaining ECs: O(E_remain × R × A).
Typically small compared to Phase 4.

---

## 4. Why Uplift Requires Whole-Program Generation

This is the most important architectural question. There are **three independent reasons**
why `generateCombinationAsm` must regenerate the full program for a combination tested in
scope S:

### Reason 1 — Cross-procedure effective live ranges (CLOBBER)

`Pass4AssertNoCpuClobber.hasClobberProblem()` calls
`program.getLiveRangeVariablesEffective().getAliveEffective(statement)` for every statement.
The implementation is `LiveRangeVariablesEffectiveCallPaths`, which returns not just variables
alive locally in the current procedure, but **all variables alive in every caller on every
call path that led to this statement**.

Why: the 6502 has shared CPU registers across JSR/RTS. When procedure `bar()` is running,
any variable that a caller (e.g. `main`) holds in register X is still "alive" even though
it is temporarily suspended on the call stack. If `bar` clobbers X, that value is destroyed.

Consequently, when testing a combination for scope S:
- The clobber check for statements inside S inspects the effective live ranges from ALL callers
- If scope S assigns variable `v` to register X, but any caller has a live variable in X at
  the call site, the combination is rejected
- This is **structurally correct** but requires the caller allocations to be known, which
  requires ASM for callers to be generated

**Minimum scope for correct clobber check:**  
`S ∪ { all transitive callers of S }`

For inner-loop procedures (the heaviest scopes, processed first), the transitive caller set
often IS the whole program.

### Reason 2 — Scoring requires caller phi-transitions (SCORE)

`getAsmScore(program)` sums `cycles × 10^loopDepth` across ALL `AsmChunk`s in the entire
program. The score is used to pick the best combination — it must be consistent across all
combinations to be comparable.

When a variable in scope S moves from ZP to register A:
- Statements inside S generate different fragments (e.g. `ldx zp` → no load)
- **Phi-transitions in callers also change**: the calling procedure must prepare the register
  before JSR and may need to preserve/restore it, changing the caller's ASM

If only S's ASM is regenerated and scored, the caller delta is invisible. A combination that
saves 2 cycles in S but costs 5 cycles in the caller (by forcing a register save/restore) would
appear better than it is.

**Minimum scope for correct scoring:**  
`S ∪ { all direct callers of S }` — typically a small set, but requires full ASM for
those callers.

### Reason 3 — Fragment availability spans phi-transitions (FRAGMENTS)

`Pass4CodeGeneration.generate()` throws `UnknownFragmentException` if a required ASM
fragment template is missing. Fragment signatures encode the register allocation of all
operands of a statement. When S's variable moves to register A, the fragment signature of
every statement in S changes — but also the signatures of phi-transition assignments in
callers change, because the caller now prepares a register instead of a ZP address.

**Minimum scope for correct fragment check:**  
`S ∪ { statements in callers that participate in phi-transitions with S }`

### Summary of scope constraints

| Check | Minimum scope | Often equals |
|-------|---------------|--------------|
| Clobber (`hasClobberProblem`) | S + all transitive callers | Full program (for inner loops) |
| Scoring (`getAsmScore`) | S + direct callers | 1–3 procedures |
| Fragment availability | S + phi-transition callers | S + direct callers |

The clobber constraint is the binding one. For the heaviest scopes (inner loop procedures with
many callers), this forces full-program generation. For leaf procedures with a single caller,
the minimum correct scope is just 2 procedures.

---

## 5. Can Uplift Be Performed on a More Limited Scope?

**Yes — partially, in a tiered approach.** The key insight is that the three constraints
have different minimum scopes, and in many real programs only a subset of procedures are
deeply nested.

### 5.1 Caller-Chain Scoped Generation

For testing a combination in scope S, only regenerate:
1. **Scope S itself** (local fragment availability, local clobber detection)
2. **Direct callers of S** (phi-transition fragments, caller-side scoring)
3. **Transitive callers of S** (only for clobber checking — can be done without full ASM
   by using the pre-computed `LiveRangeVariablesEffectiveCallPaths` data directly)

Callees of S are **NOT** required because S's local variable allocations do not affect the
internal code of S's callees (only the call-site preparation in S itself changes).

**Achievable speedup:** For a typical program with average caller-chain depth D and P
procedures, the generation scope shrinks from P procedures to O(D) procedures. For leaf
procedures, D = 1 (only one direct caller). For shallow programs (depth ≤ 3), the speedup
is P/3 for all but the root scope.

### 5.2 Decoupled Clobber Check (No ASM Required)

The full ASM generation is used for clobber checking, but the actual clobber information
can be derived directly from:
- The pre-computed `LiveRangeVariablesEffectiveCallPaths` (which variables are alive at each statement)
- The register potentials after Phase 2 pruning (which registers a statement can clobber)

A **register-level interference check** can replace the ASM-level clobber check:

```
For each statement stmts in scope S:
    clobber = known_clobber_for_fragment(stmt, combination)   // from fragment metadata
    for each var in getAliveEffective(stmt):
        if var.allocation ∈ clobber AND var not assigned by stmt → REJECT
```

This avoids generating any ASM. Fragment metadata (which registers each fragment clobbers)
can be pre-loaded from the fragment cache once, rather than inferred by running the assembler.

**Caveat:** Fragment clobber metadata is not currently structured in KickC. Adding it is a
medium-effort change to the fragment loading system but would permanently eliminate the
`hasClobberProblem` / `generateCombinationAsm` cycle for a large class of common statements.

### 5.3 Topological Scope Ordering (Callees Before Callers)

The current order is **heaviest scope first** (by total register weight). A better ordering
for correctness AND performance is **reverse topological**: process leaf procedures (no
callees) first, then their callers, continuing up to the root.

Benefits:
- When processing caller S, all callee allocations are already committed and correct
- The clobber check for S's combination can use the real callee allocations (not ZP defaults)
- Fragment availability for call-sites in S uses the real callee parameter registers

Hybrid approach: process scopes in **reverse-topological-and-weight** order: within each
topological level, sort by weight descending.

**Implementation effort:** Low — change the sort comparator in `PassNCalcRegisterUpliftProgram`.

---

## 6. Performance Optimisations

### OPT-U1 — Topological scope ordering (callees processed before callers)

**Category:** Algorithm — ordering  
**File:** `PassNCalcRegisterUpliftProgram.java`  
**Complexity to implement:** Low  
**Estimated quality gain:** Better uplift decisions; 5–15% fewer rejected combinations  
**Estimated speed gain:** 5–10% (fewer wasted ASM generations for invalid combinations)

**Problem:**  
Currently scopes are sorted by total register weight. This means inner-loop procedures (heavy)
are processed before their callers. When testing combinations for an inner-loop procedure S,
the effective live ranges for statements in S include caller variables — but those variables
are still at ZP (the caller hasn't been uplifted yet). Once the caller is later uplifted to
register X, the previously committed combination for S might conflict with that — but this
conflict is never rechecked.

**Recommended change:**

```java
// In PassNCalcRegisterUpliftProgram.calculate(), after building upliftScopes:
CallGraph callGraph = getProgram().getCallGraph();
List<RegisterUpliftScope> sorted = topologicalWeightSort(upliftScopes, callGraph);
registerUpliftProgram.setRegisterUpliftScopes(sorted);
```

Topological sort: leaf procedures (no callees with upliftable ECs) first. Within each
topological level, sort by total weight descending. This guarantees that when scope S is
processed, all scopes S calls have already been committed.

---

### OPT-U2 — Caller-chain scoped ASM generation (scope-limited `generateCombinationAsm`)

**Category:** Algorithm — scope reduction  
**File:** `Pass4RegisterUpliftCombinations.java` — `generateCombinationAsm()`  
**Complexity to implement:** High  
**Estimated speed gain:** 2–10× for programs with depth ≤ 3; no gain for flat programs

**Problem:**  
`generateCombinationAsm` calls `Pass4CodeGeneration.generate()` for the **entire program**,
even though only scope S and its callers need to change for the combination to be tested.
Callee procedures of S do not change at all when S's locals move between registers.

**Two-step approach:**

**Step A (scoring only scope S + callers):**

Modify `Pass4CodeGeneration` to accept an optional `Set<ScopeRef>` whitelist. When provided,
only generate ASM for procedures in the whitelist; reuse cached ASM chunks for all others.

```java
// New scoped generation method
public void generateScoped(String libraryName, Set<ScopeRef> scopesToRegenerate) {
    // For blocks in scopesToRegenerate: generate fresh ASM chunks
    // For all other blocks: copy ASM chunks from cached program ASM
    // Then reassemble the full program.getAsm() from the combination
}
```

Cache: at the start of each scope's combination search, generate the "base ASM" with all
committed allocations + S at ZP. Then for each combination in S, only regenerate S + callers.

**Step B (clobber check on pre-computed live ranges, no ASM):**

Replace `hasClobberProblem()` with a register-level check that operates directly on the
`LiveRangeVariablesEffectiveCallPaths` structure (see §5.2).

---

### OPT-U3 — Pre-compute per-scope "base score" and track delta

**Category:** Caching — incremental scoring  
**File:** `Pass4RegisterUpliftCombinations.java`  
**Complexity to implement:** Medium  
**Estimated speed gain:** 30–60% on scoring (eliminates `getAsmScore` full-walk per combination)

**Problem:**  
`getAsmScore(program)` walks ALL `AsmChunk`s for every combination, even though most chunks
belong to scopes other than S and don't change between combinations.

**Recommended change:**  
Before starting S's combination search, compute and cache the score contributions of all
scopes other than S (and S's callers):

```java
int baseScore = 0;
for (AsmChunk chunk : program.getAsm().getChunks()) {
    ScopeRef chunkScope = chunk.getScope();
    if (!isScopeOrCaller(chunkScope, currentScope)) {
        baseScore += scoreChunk(chunk);
    }
}
```

For each combination, recompute only the changed chunks (S + callers) and add `baseScore`:

```java
int combinationScore = baseScore + scoreChunks(regeneratedChunks);
```

---

### OPT-U4 — `isAllocationOverlapping` is O(B × V²) — scope-limit the overlap check

**Category:** Algorithm — scope reduction  
**File:** `Pass4RegisterUpliftCombinations.java` — `isAllocationOverlapping()`  
**Complexity to implement:** Low  
**Estimated speed gain:** 10–30% per combination test

**Problem:**  
`isAllocationOverlapping(program)` iterates ALL statements in the entire program. But when
testing a combination for scope S, only the ECs in S change their registers. An overlap can
only arise at statements in S (or phi-transitions that mix S's variables with callers').

**Recommended change:**

```java
public static boolean isAllocationOverlapping(Program program, Set<ScopeRef> changedScopes) {
    for (Graph.Block block : program.getGraph().getAllBlocks()) {
        if (!changedScopes.contains(block.getScope())) continue;  // skip unchanged scopes
        for (Statement stmt : block.getStatements()) {
            if (isStatementAllocationOverlapping(program, stmt)) return true;
        }
    }
    return false;
}
```

`changedScopes` = the scope being tested + its direct callers.

---

### OPT-U5 — `RegisterCombinationIterator` iterates in linear (mixed-radix) order, not by benefit

**Category:** Algorithm — combination ordering  
**File:** `RegisterCombinationIterator.java`  
**Complexity to implement:** Medium  
**Estimated speed gain:** Better quality under the `maxCombinations` cap; same speed

**Problem:**  
Combinations are enumerated in mixed-radix counting order. The first combination is all-ZP
(the default), and subsequent combinations cycle through registers for the first EC first.
Under the M=100 cap, for a scope with 10 ECs × 4 potentials = 1,048,576 total combinations,
the first 100 vary only the first 3 ECs. The remaining 7 ECs are never tested with non-ZP
registers.

**Recommended change — weight-sorted combination ordering:**  
Sort ECs in the combination iterator by descending weight before generating combinations.
The most impactful ECs (highest register weight) are the first to vary, meaning the M cap
tests the most beneficial assignments first:

```java
// In RegisterUpliftScope.getCombinationIterator():
List<LiveRangeEquivalenceClass> sortedECs = new ArrayList<>(equivalenceClasses);
sortedECs.sort((a, b) -> Double.compare(
    registerWeights.getTotalWeight(b), registerWeights.getTotalWeight(a)));
return new RegisterCombinationIterator(sortedECs, registerPotentials);
```

**Additional change — sample around the current best:**  
After finding a first good combination, try "neighbours" (change one EC register at a time)
before expanding the full search. This is a local search that finds better optima in fewer
iterations:

```java
if (bestCombination != null) {
    for each EC in bestCombination:
        for each alternateRegister in potentials(EC):
            test (bestCombination with EC→alternateRegister)
}
```

---

### OPT-U6 — `Pass4RegisterUpliftPotentialRegisterAnalysis` regenerates full per-statement ASM on every outer iteration

**Category:** Caching  
**File:** `Pass4RegisterUpliftPotentialRegisterAnalysis.java`  
**Complexity to implement:** Low  
**Estimated speed gain:** 30–60% of potential analysis time

**Problem:**  
The outer `do { ... } while(change)` re-runs `findPotentialRegisters()` from scratch on
every iteration. But most statements will not have changed their "always clobbered" set
between iterations — only statements that reference ECs whose potentials were reduced in
the previous iteration can possibly gain new information.

**Recommended change — dirty-set tracking:**  
Maintain a set of ECs whose potentials changed in the last iteration. Only re-examine
statements that reference a dirty EC:

```java
Set<LiveRangeEquivalenceClass> dirtyECs = new HashSet<>(allECs);  // all dirty initially
do {
    Set<LiveRangeEquivalenceClass> nextDirty = new HashSet<>();
    for (block: blocks) {
        for (stmt: statements) {
            Set<LiveRangeEquivalenceClass> referencedECs = getReferencedECs(stmt);
            if (Collections.disjoint(referencedECs, dirtyECs)) continue;  // skip unchanged
            // ... existing logic, add changed ECs to nextDirty
        }
    }
    dirtyECs = nextDirty;
} while (!dirtyECs.isEmpty());
```

---

### OPT-U7 — Fragment availability pre-probing before full combination search

**Category:** Early rejection — fragment pre-check  
**File:** `Pass4RegisterUpliftCombinations.java`  
**Complexity to implement:** Medium  
**Estimated speed gain:** 10–40% in programs with unusual/large fragments

**Problem:**  
Fragment unavailability (`UnknownFragmentException`) is discovered only AFTER
`Pass4CodeGeneration.generate()` has already emitted ASM for potentially hundreds of
statements. Many combinations fail for the same missing fragment but are each tested in full.

**Recommended change — per-statement fragment probe:**  
Before the combination loop, for each statement in scope S, try `generateStatementAsm`
(already used in Phase 2) with each single-EC register option:

```java
// Probe phase (once per scope, before the loop):
Map<LiveRangeEquivalenceClass, Set<Registers.Register>> blockedByFragment = new HashMap<>();
for (stmt in scope S) {
    for (ec in referencedECs(stmt)) {
        for (reg in potentials(ec)) {
            if (!fragmentExistsForStatement(stmt, ec, reg)) {
                blockedByFragment.computeIfAbsent(ec, k -> new HashSet<>()).add(reg);
            }
        }
    }
}
// Use blockedByFragment to build a pruned RegisterPotentials for this scope's iterator
```

This converts fragment failures from O(full ASM gen) per failure to O(single statement ASM)
per probed register, and eliminates all subsequent fragment failures in the combination loop.

---

### OPT-U8 — `Pass4RegisterUpliftRemains` tests ECs one at a time but with full ASM per attempt

**Category:** Batching  
**File:** `Pass4RegisterUpliftRemains.java`  
**Complexity to implement:** Medium  
**Estimated speed gain:** Up to 50% of remains pass time

**Problem:**  
`performUplift()` tests each remaining EC individually with `maxCombinations` attempts. For E
remaining ECs each with R potentials, this is E × R × A work. But many ECs are in completely
different procedures with non-overlapping live ranges — they can be tested together in one
call to `generateCombinationAsm`.

**Recommended change:**  
Group remaining ECs by scope (already done implicitly — each EC belongs to one scope).
For each scope that has remaining ECs, test them as a group. This is already what
`performUplift()` in `Pass4RegisterUpliftCombinations` does — `Pass4RegisterUpliftRemains`
can simply re-invoke the same grouped machinery for remaining ECs instead of one-at-a-time:

```java
// Group remaining ECs by scope ref
Map<ScopeRef, List<LiveRangeEquivalenceClass>> byScope = new LinkedHashMap<>();
for (ec : remainingECs) {
    byScope.computeIfAbsent(getScopeRef(ec, program), k -> new ArrayList<>()).add(ec);
}
for (entry : byScope.entrySet()) {
    RegisterCombinationIterator it = new RegisterCombinationIterator(entry.getValue(), registerPotentials);
    chooseBestUpliftCombination(it, maxCombinations, unknownFragments, entry.getKey(), program);
}
```

---

### OPT-U9 — `chooseBestUpliftCombination` has no early exit when `bestScore == 0`

**Category:** Early exit  
**File:** `Pass4RegisterUpliftCombinations.java`  
**Complexity to implement:** Trivial  
**Estimated speed gain:** Negligible but free

**Problem:**  
If `bestScore` reaches 0 (perfect score, no executable instructions), the loop continues
testing remaining combinations needlessly.

**Recommended change:**

```java
if (combinationScore < bestScore) {
    bestScore = combinationScore;
    bestCombination = combination;
    if (bestScore == 0) break;  // perfect — can't do better
}
```

---

### OPT-U10 — `getAsmScore` recomputes loop depth from scratch for every chunk

**Category:** Caching  
**File:** `Pass4RegisterUpliftCombinations.java` — `getAsmScore()`  
**Complexity to implement:** Low  
**Estimated speed gain:** 5–15% of scoring time

**Problem:**

```java
Integer statementIdx = asmChunk.getStatementIdx();
int maxLoopDepth = 1;
if (statementIdx != null) {
    Graph.Block block = program.getStatementInfos().getBlock(statementIdx);
    maxLoopDepth = loopSet.getMaxLoopDepth(block.getLabel());  // repeated map lookup
}
```

`getBlock()` and `getMaxLoopDepth()` are called once per chunk per combination. These never
change within a compilation. Pre-compute a `Map<Integer, Integer>` from statement index to
loop depth once before the combination loop:

```java
// Before outer loop in chooseBestUpliftCombination:
Map<Integer, Integer> stmtLoopDepth = new HashMap<>();
for (Graph.Block block : program.getGraph().getAllBlocks()) {
    int depth = loopSet.getMaxLoopDepth(block.getLabel());
    for (Statement stmt : block.getStatements()) {
        stmtLoopDepth.put(stmt.getIndex(), depth);
    }
}

// In getAsmScore (or inline in chooseBestUpliftCombination):
int depth = stmtLoopDepth.getOrDefault(asmChunk.getStatementIdx(), 1);
```

---

## 7. Algorithmic Alternatives — New Approaches

### ALT-1 — Register Interference Graph + Graph Colouring

**What it replaces:** The entire combination search loop (`chooseBestUpliftCombination`)  
**Implementation effort:** High  
**Expected speed gain:** 100–1000× for large programs  
**Quality:** Comparable to combination search for typical programs; may miss some edge cases

**Core idea:**  
Instead of enumerating combinations, frame the problem as **weighted register graph colouring**:

- **Nodes:** every upliftable EC (byte-sized, non-volatile)
- **Edges:** two ECs are connected if their effective live ranges overlap at any statement
  (i.e., they cannot share the same CPU register simultaneously)
- **Node weight:** the EC's register weight (cycles × loop depth saved by uplift)
- **Colours:** the available CPU registers (A, X, Y; 3 colours for 6502)

Find a (partial) 3-colouring that **maximises total weight of coloured nodes** subject to:
- no two adjacent nodes have the same colour (no register conflict)
- fragment availability for the resulting assignment (checked once at the end)

This converts O(P × M × A) uplift to O(E + V log V) graph construction + O(V²) greedy
colouring + O(A) one-shot verification.

**Building the interference graph:**  
Use the pre-computed `LiveRangeVariablesEffectiveCallPaths`: two ECs i and j interfere if
there exists any statement where both `ec_i` and `ec_j` are alive (from `getAliveEffective`).

```java
Map<LiveRangeEquivalenceClass, Set<LiveRangeEquivalenceClass>> interference = new HashMap<>();
for (Statement stmt : program.getGraph().getAllStatements()) {
    List<LiveRangeEquivalenceClass> aliveECs = getAliveUpliftableECs(stmt);  // ECs with ≥2 potentials
    for (int i = 0; i < aliveECs.size(); i++) {
        for (int j = i + 1; j < aliveECs.size(); j++) {
            interference.computeIfAbsent(aliveECs.get(i), k -> new HashSet<>()).add(aliveECs.get(j));
            interference.computeIfAbsent(aliveECs.get(j), k -> new HashSet<>()).add(aliveECs.get(i));
        }
    }
}
```

**Weighted greedy colouring (Welsh-Powell variant):**

```java
// Sort ECs by weight descending (heavier first)
List<LiveRangeEquivalenceClass> sorted = new ArrayList<>(upliftableECs);
sorted.sort((a, b) -> Double.compare(weights.getTotalWeight(b), weights.getTotalWeight(a)));

Map<LiveRangeEquivalenceClass, Registers.Register> assignment = new LinkedHashMap<>();
List<Registers.Register> regs = List.of(A, X, Y);  // + Z for 65CE02

for (LiveRangeEquivalenceClass ec : sorted) {
    Set<Registers.Register> forbidden = new HashSet<>();
    for (LiveRangeEquivalenceClass neighbor : interference.get(ec)) {
        Registers.Register neighborReg = assignment.get(neighbor);
        if (neighborReg != null) forbidden.add(neighborReg);
    }
    for (Registers.Register reg : regs) {
        if (!forbidden.contains(reg) && potentials.get(ec).contains(reg)) {
            assignment.put(ec, reg);
            break;
        }
    }
    // If no colour available, ec stays at ZP (uncoloured)
}
```

**Fragment verification:**  
Apply `assignment` as a combination and run one `generateCombinationAsm` call to verify.
If any fragment is missing, remove that EC from the assignment and retry for that EC only.

**Comparison with current approach:**

| Aspect | Combination Search | Graph Colouring |
|--------|-------------------|-----------------|
| Complexity | O(P × M × A) | O(V² + A) |
| Quality (typical) | Near-optimal within M cap | Near-optimal |
| Quality (edge cases) | Better (exhaustive within cap) | May miss 1–2 cycle gains |
| Fragment awareness | Per combination | One-shot at the end |
| Scope awareness | Per-scope isolation | Global — better cross-scope colouring |
| Implementation effort | (existing) | High |

The biggest advantage of graph colouring over combination search: it considers **all ECs
simultaneously across all scopes** instead of greedily committing scope-by-scope. This can
find better global assignments where, for example, scope A uses X and scope B uses Y in a
way that no combination search would find because A and B are processed independently.

---

### ALT-2 — Simulated Annealing / Local Search After Greedy

**What it replaces:** The `Pass4RegisterUpliftRemains` pass + end of combination search  
**Implementation effort:** Medium  
**Expected speed gain:** No speed gain (same or slower); better quality

**Core idea:**  
After the initial greedy assignment (either from combination search or graph colouring),
run a local search to improve quality:

1. Start with the current best assignment
2. Randomly mutate one EC's register (or swap two ECs' registers)
3. Accept if score improves or with probability `e^(-delta/T)` (annealing)
4. Decrease temperature T over time
5. Each evaluation: only regenerate the affected scope's ASM (not full program, per OPT-U2)

This is most useful for programs where the combination cap M=100 is too small to find the
global optimum.

---

### ALT-3 — Fragment-Indexed Clobber Tables (Eliminate `hasClobberProblem` entirely for uplift)

**What it replaces:** `Pass4AssertNoCpuClobber.hasClobberProblem()` in the combination loop  
**Implementation effort:** Medium  
**Expected speed gain:** 30–50% of per-combination cost (eliminates the clobber walk)

#### Current state of the clobber infrastructure

The plumbing already exists but is incomplete for this use:

| Class | What it provides | What is missing |
|-------|-----------------|-----------------|
| `AsmFragmentClobber` | A/X/Y/Z boolean struct | — |
| `AsmFragmentTemplate.getClobber()` | Returns `AsmFragmentClobber` for that template | **Lazy** — assembled on first use only; not available without triggering `initAsm()` |
| `AsmFragmentTemplateCache` (disk) | `//FRAGMENT <sig>` + raw ASM body | **Clobber is NOT stored** — only the body is persisted; must be recomputed from scratch on every compile run |
| `AsmFragmentTemplateSynthesizer` | `synthesisGraph`: `Map<String, AsmFragmentSynthesis>` | No `getClobber(signature)` shortcut — caller must obtain the `AsmFragmentTemplate` first |

**There is no overall table mapping fragment signature → clobber anywhere in the codebase.**
To use clobber information without running the assembler, three things need to be added:

1. **Pre-computation step** — walk all templates in `fragmentCache` at the start of compilation
   and eagerly call `getClobber()` on each (triggers `initAsm()` once, amortised):

   ```java
   // In AsmFragmentTemplateSynthesizer, add:
   public Map<String, AsmFragmentClobber> buildClobberIndex(CompileLog log) {
       Map<String, AsmFragmentClobber> index = new LinkedHashMap<>();
       for (Map.Entry<String, AsmFragmentTemplate> e : fragmentCache.getAll().entrySet()) {
           if (e.getValue() != AsmFragmentTemplateCache.NO_SYNTHESIS) {
               index.put(e.getKey(), e.getValue().getClobber());  // triggers initAsm() once
           }
       }
       return index;
   }
   ```

2. **Persist clobber in the disk cache** — extend the cache file format with an optional clobber
   annotation on each `//FRAGMENT` header line so that `getClobber()` returns instantly on the
   next compile run without any re-assembly:

   ```
   //FRAGMENT vbuz1=vbuz2_plus_vbuz3 CLOBBER:A
   lda {z2}
   clc
   adc {z3}
   sta {z1}
   ```

   Reading: parse the `CLOBBER:` token in `AsmFragmentTemplateCache.addFragment()` and directly
   set the template's `clobber` field, bypassing `initAsm()`.

3. **Expose a fast lookup** — use the pre-built index in the clobber check inside
   `generateCombinationAsm`:

   ```java
   // Replace: hasClobberProblem() (walks ALL generated ASM chunks)
   // With:    checkClobberFromIndex() (pure data lookup, no ASM required)
   for (Statement stmt : scope.getStatements()) {
       String sig = getFragmentSignature(stmt, combination);  // O(1) — pure register name substitution
       AsmFragmentClobber clobber = clobberIndex.get(sig);    // O(1) map lookup
       if (clobber == null) continue;                         // unknown fragment → handled by gen step
       for (VariableRef alive : getAliveEffective(stmt)) {
           if (assignedVars(stmt).contains(alive)) continue;
           Registers.Register reg = alive.getAllocation();
           if (!reg.isMem() && clobberContains(clobber, reg))
               return false;  // clobber problem
       }
   }
   ```

**Relationship to `Pass4RegisterUpliftPotentialRegisterAnalysis`:**  
That phase already uses `generateStatementAsm` to probe clobbers per-statement. The clobber
index would replace those individual statement assemblies with O(1) lookups, making the
potential-analysis phase faster too (bonus speedup beyond the uplift combination loop).

---

### ALT-4 — Constraint Propagation Over the Interference Graph (Before Combination Search)

**What it replaces:** Part of the combination search  
**Implementation effort:** Medium  
**Expected speed gain:** 50–80% reduction in `generateCombinationAsm` calls

**Core idea:**  
After Phase 2 (potential pruning), many register conflicts can be resolved by pure constraint
propagation without any ASM generation:

1. Build the interference graph (see ALT-1)
2. For each pair (ec_i, ec_j) that interfere and share the same sole remaining potential (e.g.
   both have only `{A}` left): this is an insoluble conflict — one must stay at ZP. Immediately
   pick the lighter EC to stay at ZP and remove A from its potentials.
3. After each removal, re-check constraints transitively (arc consistency, AC-3 algorithm)
4. Continue until no further propagation is possible

The propagation converts many "will definitely fail" combinations to cheap rejection before
the expensive `generateCombinationAsm` loop. Combinations that survive propagation are more
likely to succeed.

```java
// AC-3 style propagation
Deque<Pair<EC, EC>> worklist = new ArrayDeque<>(interferenceEdges);
while (!worklist.isEmpty()) {
    Pair<EC, EC> edge = worklist.poll();
    if (propagate(edge.a, edge.b, potentials)) {
        // potentials(a) was reduced — re-check all edges involving a
        for (EC neighbor : interference.get(edge.a)) {
            worklist.add(new Pair<>(neighbor, edge.a));
        }
    }
}
```

---

### ALT-5 — Persistent ASM Cache with Invalidation (Cross-Scope Memoisation)

**What it replaces:** Repeated full-program ASM regeneration for similar combinations  
**Implementation effort:** High  
**Expected speed gain:** Unpredictable (depends on repetition pattern); potentially 2–5×

**Core idea:**  
Across all combination tests, many procedure ASM chunks are identical (because the register
allocation for those procedures hasn't changed). Cache the generated ASM per procedure, keyed
by the procedure's register allocation fingerprint (a hash of the EC→register mapping for
that procedure). On a combination test, only regenerate procedures whose fingerprint changed:

```java
Map<ScopeRef, Long> asmCacheFingerprint = new HashMap<>();
Map<ScopeRef, List<AsmChunk>> asmCache = new HashMap<>();

boolean needsRegen(ScopeRef scope, RegisterAllocation alloc) {
    long fp = computeFingerprint(scope, alloc);
    return !fp.equals(asmCacheFingerprint.get(scope));
}
```

**Challenge:** The `PhiTransitions` cache (`program.clearPhiTransitions()`) is reset before
every `generate()` call. Phi-transitions depend on global register allocation, so a cached
chunk for procedure P may become stale if any procedure that P calls (or calls into P) changes
allocation. This requires careful invalidation logic.

---

## 8. Bug Found in Uplift

### BUG-U1 — `Pass4RegisterUpliftRemains` may re-uplift ECs that were already successfully uplifted by `Pass4RegisterUpliftCombinations`

**File:** `Pass4RegisterUpliftRemains.java`  
**Severity:** Minor correctness / wasted work  
**Lines:** 26–31

```java
if (register.isMem() && register.getBytes() == 1) {
    getLog().append("Attempting to uplift remaining variables in" + equivalenceClass);
    ...
}
```

`register.isMem()` is true for ZP registers. However, if a previous combination in
`Pass4RegisterUpliftCombinations` already uplifted this EC to a CPU register (A/X/Y) and
then the final `generateCombinationAsm` of that scope left the program in a different state
(the last-tested combination, which may not be the best), the stored EC register is still
the best (via `bestCombination.store()`), but the `variable.getAllocation()` might not match.

After `Pass4RegisterUpliftCombinations` completes, a final `Pass4RegistersFinalize.allocate()`
is NOT called to reconcile Variable allocations with EC registers. `Pass4RegisterUpliftRemains`
uses `equivalenceClass.getRegister()` (which is correct — the EC register is the committed
best), but the check `register.isMem()` on the EC register correctly reflects the committed
allocation. So in practice this bug is dormant.

**Latent risk:** If the order of `performUplift()` calls changes or if a future pass modifies
EC registers between `Pass4RegisterUpliftCombinations` and `Pass4RegisterUpliftRemains`,
this check could produce incorrect behaviour.

**Recommended fix (defensive):** After `Pass4RegisterUpliftCombinations.performUplift()`,
call `Pass4RegistersFinalize.allocate(false, false)` to synchronise Variable allocations
with EC registers before `Pass4RegisterUpliftRemains` runs.

---

## 9. Priority Table

### Optimisations

| # | Category | File | Effort | Speed Gain | Quality | Risk |
|---|----------|------|--------|-----------|---------|------|
| OPT-U1 | Scope ordering | PassNCalcRegisterUpliftProgram | **Low** | 5–10% | Better | Low |
| OPT-U5 | Combination ordering | RegisterCombinationIterator | **Medium** | Same speed, better quality | Better | Low |
| OPT-U1 | Scope ordering | PassNCalcRegisterUpliftProgram | **Low** | 5–10% | Better | Low | ✅ 2026-03-23 |
| OPT-U4 | Scope-limited overlap | Pass4RegisterUpliftCombinations | **Low** | 10–30%/combination | Same | Low | ✅ 2026-03-23 |
| OPT-U9 | Early exit | Pass4RegisterUpliftCombinations | **Trivial** | Negligible | Same | None | ✅ 2026-03-23 |
| OPT-U10 | Loop-depth cache | Pass4RegisterUpliftCombinations | **Low** | 5–15% scoring | Same | Low | ✅ 2026-03-23 |
| OPT-U6 | Dirty-set potential analysis | Pass4RegisterUpliftPotentialRegisterAnalysis | **Low** | 30–60% potential phase | Same | Low | |
| OPT-U3 | Base-score cache | Pass4RegisterUpliftCombinations | **Medium** | 30–60% scoring | Same | Low | |
| OPT-U7 | Fragment pre-probing | Pass4RegisterUpliftCombinations | **Medium** | 10–40% (fragment-heavy) | Same | Medium | |
| OPT-U8 | Batch remains by scope | Pass4RegisterUpliftRemains | **Medium** | 20–50% remains phase | Better | Low | |
| OPT-U2 | Scoped ASM generation | Pass4CodeGeneration | **High** | 2–10× | Same | High | |

### Algorithmic alternatives

| # | Category | Effort | Speed Gain | Quality vs current |
|---|----------|--------|-----------|-------------------|
| ALT-4 | Constraint propagation (AC-3) | Medium | 50–80% fewer ASM gens | Equal or better |
| ALT-3 | Fragment clobber tables | Medium | 30–50%/combination | Same |
| ALT-1 | Register interference graph colouring | High | 100–1000× | Comparable; better cross-scope |
| ALT-2 | Simulated annealing post-pass | Medium | Same speed | Better (especially with cap) |
| ALT-5 | Cross-scope ASM memoisation | High | 2–5× | Same |

---

## 10. Recommended Implementation Order

1. **OPT-U9** — Add `if (bestScore == 0) break`. One line, zero risk.
2. **OPT-U10** — Pre-cache loop depths. 10-line change, 5–15% score speedup.
3. **OPT-U4** — Scope-limit `isAllocationOverlapping`. Low risk, 10–30% per combination.
4. **OPT-U1** — Topological + weight ordering in `PassNCalcRegisterUpliftProgram`. Improves
   both quality and speed; a sort-comparator change.
5. **OPT-U5** — Weight-sort the ECs inside `RegisterUpliftScope.getCombinationIterator()`.
   Dramatically improves results under the `maxCombinations` cap. Low effort, high quality gain.
6. **OPT-U6** — Dirty-set in potential analysis. Medium effort, removes redundant iterations.
7. **OPT-U3** — Base-score caching. Medium effort; 30–60% reduction in `getAsmScore` calls.
8. **OPT-U7** — Fragment pre-probing. Medium effort; eliminates wasted full-ASM-gen on missing fragments.
9. **OPT-U8** — Batch `Pass4RegisterUpliftRemains` by scope.
10. **ALT-4** — AC-3 constraint propagation on the interference graph. Biggest bang/buck for
    the medium-effort tier.
11. **ALT-1** — Register interference graph + greedy colouring. The most structurally
    correct approach; replaces the combination loop entirely and gives the best cross-scope
    results. High effort but transformative.
12. **OPT-U2** — Caller-chain scoped ASM generation. Major refactor of `Pass4CodeGeneration`;
    highest possible speedup for deep programs.

---

## 11. Appendix — Full Call Chain for the Dominant Cost Path

```
Compiler.pass4RegisterUpliftAndCoalesce()
  └─ Pass4RegisterUpliftCombinations.performUplift(maxCombinations)
       └─ for each RegisterUpliftScope (sorted by weight, ideally topological):
            └─ chooseBestUpliftCombination(iterator, maxCombinations, ...)
                 └─ while (iterator.hasNext() && count < maxCombinations):
                      └─ generateCombinationAsm(combination, program, ...)
                           ├─ Pass4RegistersFinalize.allocate(false, false)
                           │    ├─ For each EC: if declared register → set EC register
                           │    └─ storeRegisterAllocation() → copy EC regs to Variable.allocation
                           ├─ combination.allocate(program)
                           │    └─ For each EC in combination: override Variable.allocation   O(N_S)
                           ├─ isAllocationOverlapping(program)                               O(B × V)
                           │    └─ checks ALL blocks/statements — scope-limitable (OPT-U4)
                           ├─ Pass4CodeGeneration.generate(...)                              O(B × I) ← BOTTLENECK
                           │    └─ generates ASM for ALL procedures, including:
                           │         - phi-transitions in callers (required for correctness)
                           │         - callee procedures (NOT required — see OPT-U2)
                           │         - unrelated procedures (NOT required — see OPT-U2)
                           └─ Pass4AssertNoCpuClobber.hasClobberProblem(false)               O(ASM)
                                └─ for each AsmChunk:
                                     └─ for each aliveVar:
                                          if aliveVar.isMem() → continue  ← only CPU-reg vars matter
                                          if clobbered → return true
                      └─ getAsmScore(program)                                                O(ASM)
                           └─ iterates ALL AsmChunks — base-score cacheable (OPT-U3)
```

### Why the clobber check does NOT skip all variables (unlike memory coalesce)

In `Pass4MemoryCoalesceAssignment`, `canCoalesceClobber()` is called for **memory** coalescing,
so ALL alive variables are in memory — the `if (aliveVarRegister.isMem()) continue` short-
circuits everything and the check is a structural no-op (see COALESCE_ANALYSIS.md §3 OPT-6).

In `Pass4RegisterUpliftCombinations`, the situation is the opposite: the combination being
tested **moves** variables from memory into CPU registers (A/X/Y). After `combination.allocate()`,
some alive variables ARE in CPU registers. The clobber check is therefore **genuinely necessary**
and cannot be skipped — it is the core correctness mechanism for uplift.

### Cross-document link to COALESCE_ANALYSIS.md

The `generateCombinationAsm()` function is shared between the uplift and coalesce pipelines.
COALESCE_ANALYSIS §3 OPT-6 describes eliminating the dead clobber check from the **memory
coalesce** use of `generateCombinationAsm`. This document describes complementary improvements
to the **uplift** use, where the clobber check IS needed but the ASM generation scope can be
limited (OPT-U2 / ALT-3).

---

## 12. Appendix — Uplift vs Coalesce: Comparison of Bottlenecks

| Dimension | Register Uplift | Memory Coalesce |
|-----------|----------------|-----------------|
| **Goal** | Move variables from ZP → CPU register | Merge two ZP variables onto same ZP address |
| **Primary cost** | O(P × M × A) — full ASM per combination per scope | O(N² × A) — full ASM per candidate pair |
| **Clobber check relevance** | ✅ Essential | ❌ Always false for ZP (COALESCE OPT-6) |
| **Scoring requirement** | Full program (caller delta visible) | Structural (fragment availability) |
| **Scope isolation possible?** | ✅ Partially (S + callers) | ✅ Partially (S + direct callers) |
| **Fragment issues** | Common (register changes signatures deeply) | Occasional (merge changes overlap sigs) |
| **Already-done optimisations** | OPT-U1,U4,U9,U10 (this document, 2026-03-23) | OPT-1,3,4,7,9,10 (COALESCE_ANALYSIS) |
| **Biggest remaining win** | ALT-1 (graph colouring) | OPT-2 (incremental matrix) + OPT-6B (scoped gen) |

---

## 13. Implemented Optimisations (2026-03-23)

### OPT-U9 — Early exit when `bestScore == 0` ✅

**`Pass4RegisterUpliftCombinations.java` — `chooseBestUpliftCombination()`**

Added one line after updating `bestCombination`:

```java
if(bestScore == 0) break;  // perfect score — cannot do better
```

A score of 0 means the generated ASM has zero weighted cycles — nothing to improve. Continuing
to test combinations is guaranteed to find nothing better.

---

### OPT-U10 — Pre-computed statement → loop-depth cache ✅

**`Pass4RegisterUpliftCombinations.java`**

Added `buildStmtLoopDepthCache(Program)` which iterates all blocks once and builds a
`HashMap<Integer, Integer>` mapping each statement index to `loopSet.getMaxLoopDepth(block)`.

Added `getAsmScore(Program, Map<Integer,Integer>)` overload that uses
`loopDepthCache.getOrDefault(statementIdx, 1)` instead of calling `getBlock()` and
`getMaxLoopDepth()` per chunk.

In `chooseBestUpliftCombination`, the cache is built **once before the combination loop**:

```java
Map<Integer, Integer> loopDepthCache = buildStmtLoopDepthCache(program);
```

Every call to `getAsmScore` inside the loop now uses the cached version. For a scope with
M=100 combinations and K ASM chunks, this replaces 100×K map-chain lookups with K inserts
(once) + 100×K O(1) HashMap lookups.

The original `getAsmScore(Program)` is unchanged and still used for single-shot calls
(compiler score log, `Pass4RegisterUpliftStatic`).

---

### OPT-U4 — Scope-limited `isAllocationOverlapping` ✅

**`Pass4RegisterUpliftCombinations.java`**

Added `isAllocationOverlapping(Program, Set<ScopeRef>)` that only iterates blocks whose
`block.getScope()` is in the provided filter set:

```java
static boolean isAllocationOverlapping(Program program, Set<ScopeRef> scopeFilter) {
    for(Graph.Block block : program.getGraph().getAllBlocks()) {
        if(!scopeFilter.contains(block.getScope())) continue;
        for(Statement statement : block.getStatements()) {
            if(isStatementAllocationOverlapping(program, statement)) return true;
        }
    }
    return false;
}
```

In `generateCombinationAsm`, when `scope` is a known procedure (not `null` and not
`ScopeRef.ROOT`), the filter set is built as `{scope} ∪ callerProcs(scope)`:

```java
if(scope != null && !ScopeRef.ROOT.equals(scope)) {
    Set<ScopeRef> changedScopes = new LinkedHashSet<>();
    changedScopes.add(scope);
    changedScopes.addAll(program.getCallGraph().getCallerProcs(scope));
    overlapping = isAllocationOverlapping(program, changedScopes);
} else {
    overlapping = isAllocationOverlapping(program);  // full check for ROOT / coalesce path
}
```

**Why only scope + direct callers is sufficient:** only ECs in `scope` change their register.
A register overlap at statement P requires at least one of the two conflicting ECs to be in
`scope`. Local variables of `scope` are alive only inside `scope` itself. The one exception
is call-site parameter preparation in callers, which references `scope`'s parameter ECs as
"defined vars" — therefore the direct callers are included in the filter.

Callers of `scope` passed `ScopeRef.ROOT` (the coalesce path from `Pass4MemoryCoalesce`)
still use the full check unchanged.

---

### OPT-U1 — Topological scope ordering (callees before callers) ✅

**`PassNCalcRegisterUpliftProgram.java`**

Replaced the weight-only `Collections.sort` with `topologicalWeightSort(upliftScopes,
callGraph, weights)` — a Kahn's algorithm variant that processes leaf procedures first
(those that call nothing in the uplift list) and propagates upward through the call graph,
using a max-weight `PriorityQueue` to break ties within each topological level.

```
Before: heaviest scope first (regardless of call-graph position)
After:  callees first, then callers; heaviest-first within each topological level
```

Mutual recursion / cycles: any scopes involved in a call-graph cycle are appended at the
end, sorted by weight descending.

**Effect on OPT-U4:** With callees processed first, by the time a caller scope S is tested,
all of its callees have their best allocations committed. The scoped overlap check for S
(`{S} + callerProcs(S)`) therefore sees the correct callee register state rather than ZP
defaults. This makes OPT-U4 more accurate and reduces false negatives in the overlap check.

**Effect on solution quality:** Inner-loop leaf procedures (innermost loops, typically
highest weight per scope) are now processed first and with the most accurate context.
The caller's clobber check correctly sees what the callee has claimed, so caller combinations
that would conflict with a callee register are caught early and rejected correctly.

