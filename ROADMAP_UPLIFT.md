# KickC Uplift Performance Roadmap

## Purpose

This roadmap describes how to make register uplift in KickC significantly faster while preserving correctness.

The current uplift logic is structurally sound, but expensive because it repeatedly evaluates many register combinations by rebuilding internal ASM and re-checking clobber safety. The goal is to reduce that cost in stages, starting with low-risk improvements and moving toward larger algorithmic upgrades only after the behavior is well measured and protected by tests.

---

## Executive Summary

### Main bottleneck

The dominant uplift cost is **not** KickAssembler.

The real hot path is the repeated loop in `Pass4RegisterUpliftCombinations`:

1. reset register allocation
2. apply one candidate uplift combination
3. check for overlapping allocations
4. regenerate ASM internally
5. run clobber validation
6. score the generated ASM

This happens for each tested combination.

### Most effective low-risk improvements first

1. **Add uplift profiling and counters**
2. **Improve combination ordering and cutoff strategy**
3. **Prune obviously bad combinations before full ASM generation**
4. **Avoid full allocation reset on every attempt**
5. **Cache statement-local clobber/fragment results**

### Highest long-term gains

1. **Scope-local / delta ASM regeneration**
2. **Branch-and-bound or best-first uplift search**
3. **A constraint-based uplift allocator with final full verification**

---

## What the current code does

### Where uplift runs

In `src/main/java/dk/camelot64/kickc/Compiler.java` pass 4 does roughly this:

- finalize live range equivalence classes
- finalize initial registers
- generate initial ASM
- run initial clobber assertion
- initialize uplift register potentials
- repeatedly refine potential registers
- calculate uplift scopes
- test uplift combinations
- test remaining one-at-a-time uplifts
- continue to coalesce and final allocation

Relevant code is around the pass 4 block in `Compiler.java`.

### The hot path today

In `src/main/java/dk/camelot64/kickc/passes/Pass4RegisterUpliftCombinations.java`, `generateCombinationAsm()` does this for each tested combination:

- `new Pass4RegistersFinalize(program).allocate(false, false)`
- apply the candidate combination
- run overlap checks
- `new Pass4CodeGeneration(...).generate(...)`
- `new Pass4AssertNoCpuClobber(program).hasClobberProblem(false)`

That means the cost is dominated by repeated internal code generation and validation.

### Potential register analysis is already more local

`Pass4RegisterUpliftPotentialRegisterAnalysis` is much more local: it generates ASM for a single statement using `generateStatementAsm()` and derives always-clobbered registers from that.

That is a strong sign that uplift can move toward more local reasoning over time.

---

## Direct answers to the design questions

### Is KickAssembler called during uplift?

**No.**

KickAssembler is not called during the uplift passes.

The actual KickAssembler invocation happens later:

- in `src/main/java/dk/camelot64/kickc/KickC.java` when assembling the final output
- in `src/main/java/dk/camelot64/kickc/passes/Pass5FixLongBranches.java` when checking/fixing long branches

During uplift, KickC builds and evaluates an in-memory `AsmProgram`, but it does not invoke KickAssembler.

### Do we really need to generate assembler source code for each uplift run?

**Not textual assembler source code.**

Today, uplift does **not** write `.asm` text to disk for each test. It generates an in-memory `AsmProgram` via `Pass4CodeGeneration`.

So the expensive work is not text output. It is:

- fragment selection / fragment synthesis
- chunk creation
- clobber computation
- scoring

### Do we really need to generate the whole program every time?

**Today, yes. Conceptually, no.**

The current implementation uses whole-program internal ASM generation for each tested combination because:

- clobber checking is currently done against the generated program ASM
- scoring is currently computed over the generated program ASM

But this is an implementation choice, not a fundamental requirement.

The codebase already shows some infrastructure that can support more local reasoning:

- `Pass4CodeGeneration` has a `scopeFilter`
- uplift overlap checks already have a scope-limited form
- memory coalescing already uses scope-limited code generation in some paths

So whole-program regeneration is **currently required by the implementation**, but it is **not inherently required by the problem**.

### Are there risks with reworking the algorithm?

**Yes. The main risk is silent wrong code generation.**

Important risk areas:

1. **Clobber soundness**
   - calls
   - phi transitions
   - multi-part statements
   - call prepare/finalize
   - returns
   - interrupts
   - inline asm / exported asm interfaces

2. **Score correctness**
   - partial generation must still give scores equivalent to the full-program scoring model

3. **Cache invalidation**
   - statement-local caches can become stale if keyed too weakly

4. **ROOT/global interactions**
   - scope-limited reasoning is easier for procedure-local variables than for globals

5. **Recursive call graphs**
   - caller/callee summary logic becomes trickier around recursion and cycles

So the roadmap should keep full verification available while introducing faster paths.

### How can clobbering issues be avoided in another way?

Even with only a few CPU registers, there are better options than brute-force whole-program regeneration.

Promising alternatives:

1. **Stronger local constraints before search**
   - precompute which registers cannot survive certain statements
   - precompute which live ECs cannot occupy certain CPU registers

2. **Statement-local memoization**
   - cache fragment availability, clobber mask, and local cycle count for a statement under a specific small register assignment pattern

3. **Smarter search**
   - use branch-and-bound or best-first search instead of flat cartesian iteration

4. **Constraint-based allocation**
   - model each EC as a small-domain variable: memory / A / X / Y / Z
   - solve constraints first, then verify finalists with full code generation

So yes: the tiny register set is a strong reason to use better constraint/search logic, not repeated whole-program brute-force evaluation.

---

## Performance observations worth acting on

### 1. Full internal ASM generation per combination is the main cost

This is the single most important improvement area.

### 2. Combination order matters a lot

`RegisterCombinationIterator` enumerates combinations mechanically. Because the compiler normally limits the number of tested combinations, the search order has a large effect on both speed and quality.

### 3. Every combination resets allocation from scratch

The repeated `Pass4RegistersFinalize.allocate(false, false)` call is expensive and should eventually be replaced by a lighter apply/revert or snapshot/restore model.

### 4. Potential-register refinement likely redoes too much work

The fixed-point loop over statements is safe but potentially repetitive. It is a good candidate for later worklist/incremental improvement.

### 5. Uplift has not yet exploited delta scoring or partial regeneration

The codebase already contains useful scope-filtering infrastructure, but uplift still evaluates whole-program ASM because the score model and clobber model are still whole-program oriented.

---

## Roadmap principles

1. **Low-risk improvements first**
2. **Keep full verification until the faster path is proven**
3. **Exploit locality**
4. **Exploit the tiny register domain**
5. **Measure first, then optimize**

---

## Phase 0 - Baseline and instrumentation

### Goal
Measure where uplift time is actually spent.

### Actions

- Add counters for:
  - uplift scopes processed
  - total combinations per scope
  - combinations actually tested
  - overlap rejections
  - missing-fragment rejections
  - clobber rejections
  - accepted and scored combinations
- Add timings for:
  - potential-register initialization
  - potential-register refinement iterations
  - allocation reset
  - overlap checking
  - code generation
  - clobber checking
  - score calculation
- Log the slowest uplift scopes
- Log per-scope potential-register cardinality

### Why first
This is the safest change and it makes every later optimization measurable.

### Risk
Very low.

### Expected impact
No direct speedup, but essential for making good decisions.

---

## Phase 1 - Better search ordering and safer operational wins

### Goal
Find better uplift candidates sooner and waste fewer evaluations.

### Actions

1. **Improve combination ordering**
   - keep higher-weight ECs early
   - try likely-useful CPU register placements first
   - consider local clobber pressure when ordering register choices

2. **Make combination cutoff adaptive**
   - small scopes can afford deeper search
   - large scopes should use tighter caps or staged search

3. **Add uplift modes**
   - `fast`: fewer combinations, maybe skip remains pass
   - `balanced`: current default behavior
   - `max`: deeper search for release builds

4. **Add per-scope early-stop heuristics**
   - stop after too many consecutive failures
   - stop if a very strong score or no realistic improvement remains

### Why this is good early work
The current algorithm remains intact, but it should reach useful candidates faster.

### Risk
Low.

### Expected impact
Medium to high.

---

## Phase 2 - Cheap pruning before full ASM generation

### Goal
Reject obviously bad combinations before paying full evaluation cost.

### Actions

1. Extend local forbidden-register analysis
   - build on `Pass4RegisterUpliftPotentialRegisterAnalysis`
   - derive stronger per-statement forbidden register sets

2. Precompute local conflict summaries
   - referenced ECs per statement
   - assigned ECs per statement
   - alive ECs per statement
   - definitely-clobbered registers per statement pattern

3. Add a fast local precheck before full code generation
   - if local constraints already prove the candidate invalid, skip full generation

4. Add a cheap optimistic bound
   - if a candidate cannot beat the current best score, skip it

### Why this matters
This directly reduces the number of full codegen attempts.

### Risk
Low to medium.

### Expected impact
High on larger programs.

---

## Phase 3 - Avoid full allocation reset on every attempt

### Goal
Reduce the cost of trying one uplift combination.

### Actions

1. Replace repeated full finalize/reset with one of:
   - snapshot + restore
   - apply + revert of only affected ECs/variables

2. Precompute which ECs and variables each scope-level combination actually changes

3. Reuse immutable metadata between attempts
   - sorted ECs
   - loop-depth score weights
   - block-to-scope mappings
   - statement lookup structures

### Why this matters
Resetting full allocation on every attempt adds a lot of overhead that does not directly improve decision quality.

### Risk
Medium.

### Expected impact
Medium.

---

## Phase 4 - Statement-local memoization

### Goal
Stop repeating equivalent local work across combinations.

### Actions

1. Add a cache keyed by something like:
   - statement index
   - relevant referenced ECs
   - local register assignment pattern

2. Cache the result of local evaluation:
   - fragment availability
   - clobber mask
   - local cycles
   - maybe local chunk metadata

3. Reuse the cache in:
   - potential-register analysis
   - uplift combination evaluation

### Why this matters
Most statements only depend on a small subset of the overall allocation. That makes local memoization attractive.

### Risk
Medium.

### Expected impact
High.

### Notes
Careful cache key design is critical.

---

## Phase 5 - Scope-local / delta ASM regeneration

### Goal
Stop regenerating the whole program for every tested uplift combination.

### Actions

1. Define a baseline ASM and baseline score
2. Regenerate only changed scopes and any necessary callers/call sites
3. Compute score as a delta from the baseline
4. Limit clobber checks to affected regions where safe
5. Keep optional full-program verification behind a debug or safety mode

### Why this matters
This is the biggest likely medium-term runtime reduction.

### Risk
Medium to high.

### Expected impact
Very high.

### Main correctness concerns
- globals in `ROOT`
- phi transitions
- call prepare/finalize
- recursion
- inline asm/library edges
- interrupts

---

## Phase 6 - Replace flat cartesian iteration with smarter search

### Goal
Explore far fewer combinations while finding equal or better results.

### Actions

1. Replace naive iteration with branch-and-bound or best-first search
2. Order decisions by:
   - weight
   - expected local benefit
   - conflict pressure
3. Prune branches using:
   - local forbidden-register summaries
   - optimistic score bounds
   - register-capacity constraints

### Why this matters
The search space grows multiplicatively, so smarter pruning matters a lot.

### Risk
Medium to high.

### Expected impact
Very high.

---

## Phase 7 - Constraint-based uplift allocator

### Goal
Move from brute-force generate-and-test toward a solve-and-verify approach.

### Actions

1. Model each EC as a small-domain variable:
   - memory
   - A
   - X
   - Y
   - Z where available

2. Encode constraints:
   - live-range overlap
   - statement-local clobber survival
   - required input/output register patterns
   - calling-convention constraints
   - volatile/fixed-register restrictions

3. Add an optimization objective:
   - weighted cycle improvement
   - or another good local cost model approximating final score

4. Solve per scope
5. Run full code generation and full clobber verification only for finalists

### Why this matters
This is the most promising long-term architectural direction.

### Risk
High.

### Expected impact
Potentially the highest.

---

## Verification strategy for every phase

Every uplift optimization must be validated with both correctness and performance checks.

### Correctness checks

- Existing regression suite
- Existing runtime suite
- Existing uplift-specific runtime suite
- Programs involving:
  - nested calls
  - globals
  - recursion
  - interrupts
  - inline asm
  - heavy loops
  - phi-heavy control flow

Useful existing tests include:

- `src/test/java/dk/camelot64/kickc/test/TestRuntimeAll.java`
- `src/test/java/dk/camelot64/kickc/test/TestRuntimeUplifted.java`
- `src/test/java/dk/camelot64/kickc/test/TestPrograms.java`
- `src/test/java/dk/camelot64/kickc/test/TestProgramsFast.java`

### Performance checks

Measure before/after:

- uplift wall-clock time
- number of combinations tested
- combinations rejected before codegen
- total codegen time inside uplift
- total clobber-check time inside uplift
- final ASM score
- final binary size

### Safety rule

For multiple phases, keep a full verification mode that:

1. uses the new fast uplift path
2. then runs full code generation and full clobber verification again in validation mode

That makes it possible to adopt optimizations incrementally without losing confidence.

---

## Recommended implementation order

1. **Phase 0** - instrumentation and baseline
2. **Phase 1** - better ordering, adaptive cutoffs, uplift modes
3. **Phase 2** - cheap pruning before full code generation
4. **Phase 3** - avoid full allocation reset
5. **Phase 4** - statement-local memoization
6. **Phase 5** - scope-local / delta ASM regeneration
7. **Phase 6** - smarter search
8. **Phase 7** - constraint-based allocator

---

## Best next three actions

If only a few changes are done first, the highest-value low-risk sequence is:

1. **Add uplift instrumentation**
2. **Improve combination ordering and introduce a faster uplift mode**
3. **Add stronger local pruning and statement-local caching**

This should produce the best immediate return with the least risk of semantic regressions.

---

## Non-goals for the first iterations

Do not do these first:

- remove full clobber verification entirely
- replace the whole allocator in one step
- rely on partial scoring before validating it against whole-program scoring

---

## Success criteria

The uplift upgrade effort is successful if:

- uplift time drops substantially on large programs
- clobber regressions do not increase
- final code quality remains similar or improves
- developers get a much faster edit/compile mode
- the design steadily moves away from repeated whole-program brute-force evaluation

