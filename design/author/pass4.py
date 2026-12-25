"""Pass 4 chapters for the compiler design guide."""

intro = """
**Pass 4 decides where values live and generates the assembly used to judge those decisions.** The input is the analyzed ICL graph from Pass 3, including effective liveness. The output is an [[AsmProgram]] with concrete allocations and resolved scratch locations. A tentative allocation may change both a statement's instruction sequence and the CPU registers that sequence destroys.

## Read the driver in order

[[Compiler]] runs `pass4RegisterAllocation()` once per compilation unit. Several operations inside it repeat. The initial and final assembly generations bracket the search.

| Stage | What changes | When |
|---|---|---|
| Prepare | Rebuild loop information, compute weights, complete live-range classes and place memory | Always |
| Establish the baseline | Generate assembly with actual addressing modes and check live CPU registers | Always |
| Narrow the choices | Refine the set of possible registers until no more choices are removed | Unless `-Onouplift` |
| Try allocations | Search per scope, then revisit the remaining one-byte memory classes individually | Unless `-Onouplift` |
| Share storage | Try assignment-based and call-graph merges, then optional pairwise merging | Unless `-Onocoalesce` |
| Finalize | Reallocate memory, check zero page, rebuild phi transitions, emit assembly and resolve scratch | Repeat if scratch needs additional room |
| Validate | Check CPU clobbers, prune interrupt saves and restores, call `endPass4()` | After placement succeeds |

## Four meanings of a register

- A declared register on a variable is a placement constraint. It may also describe an explicit memory address.
- A live-range equivalence class has one selected location shared by its member variables. The register model includes zero-page and main-memory storage.
- A variable's current allocation is what the fragment binder sees during a particular trial. A rejected trial must not become the persistent class assignment.
- A CPU register may also hold a useful copy of a memory value for a few instructions. Pass 5 can exploit such a copy even when the class stays in memory.

## A loop through the backend

In [loop-while-min.c](../compiler/src/test/kc/compiler/loops/variants/loop-while-min.c) the incoming value of `i` is zero on entry and the incremented value on the back edge. Pass 4 can place the phi result and the back-edge version together. If both use X, the back-edge copy has no machine work. The initial edge must still establish zero. A store of `i` at `SCREEN[i]` may require moving X to another register to perform the indexed store. Counting saved copies alone cannot choose between X and Y. The compiler tests concrete fragments and their clobbers.

Follow one statement with `-Si` in the generated assembly or use `-vuplift` for the register trials. The [fragment design guide](fragment-generator.html) follows an individual instruction search. The chapters here explain which trials ask for that search and how emitted chunks fit together.
"""

chapters = [
    ("placement", "Weights, live ranges and initial placement", """
## A value, a class and an address

Consider two SSA versions `i#1` and `i#2` joined by a loop phi. They can be different SSA names for the same storage. A [[LiveRangeEquivalenceClass]] groups values whose allocations must move together. [[Pass4LiveRangeEquivalenceClassesFinalize]] constructs the initial grouping using the phi initializer from [[Pass3PhiMemCoalesce]] on the current graph.

It consolidates versions of the same volatile phi master unless the variable is an unwound structure. A graph visitor covers assignment destinations, call results and call finalization results, descending through value lists. Additional scans cover exported procedure parameters, assembly-library imports' parameters and returns, initialized load/store variables and classic structures. A value that needs a location can exist without a normal assignment statement.

The helper for adding a variable can consider preferred classes of the same type with disjoint live ranges. The ordinary visitor passes an empty preference list. A value absent from the phi classes normally starts in its own class here. Later memory coalescing has its own candidate rules.

## Why some variables are tried first

The driver clears cached dominators and loops and calls [[Pass3LoopDepthAnalysis]] here, even though its class name begins with Pass 3. [[PassNCalcVariableRegisterWeight]] walks assignment operands, conditional operands and phi definitions and uses. It descends through pointer bases and indices. A phi operand contributes on its predecessor edge. A variable with uses inside a frequently repeated callee can gain weight from its callers too.

```text
contribution = (1 + 10 ^ loopCallDepth) / liveRangeSize
class weight = sum of member variable weights
```

In this formula the caret means exponentiation. The calculation combines the block's loop depth with the caller-chain contribution and handles recursive calls separately. An absent or nearly empty live range uses 0.1 in the denominator. At depth 1 a reference with a two-statement live range contributes 5.5. At depth 0 the same live range contributes 1. These priorities favor repeated uses and short occupation of scarce resources. They differ from the score of an actual assembly candidate.

## Initial memory layout

[[Pass4RegistersFinalize]] collects program reservations, procedure reservations and all bytes covered by explicitly declared zero-page variables. It applies declared CPU and memory locations to the classes. The normal call `allocate(true, true)` then sorts classes by descending total weight, retains hardware and fixed locations, and places movable values.

- A class whose representative specifies main memory gets a main-memory location.
- For zero page the cursor starts at 2. A request requires a consecutive run with no reserved byte. Each accepted run advances the cursor.
- Bytes and booleans take one byte. Words and pointers take two, double words take four, and structures use their calculated sizes. This code fixes a pointer to a word on the current backend.
- With overflow enabled, a run ending beyond the exclusive upper bound `$100` becomes a main-memory allocation. A value beginning at `$ff` fits only if its size is one byte.

For example, reserve `$03` and allocate a two-byte pointer followed by a byte. A run starting at `$02` overlaps the reservation, so the pointer takes `$04..$05`. The next byte takes `$06`. This forward scan leaves the hole at `$02`.

The class set stores the chosen locations back on variables. The full allocation also shortens assembly names within each scope, stripping SSA suffixes where possible and adding numeric disambiguators for conflicting locations. During trials, `allocate(false, false)` reapplies class allocations without rescanning the zero-page layout or shortening names.

## Establish a real baseline

The first full [[Pass4CodeGeneration]] and [[Pass4AssertNoCpuClobber]] run **before** any uplift. A spill from zero page can change addressing, fragment availability and which registers a sequence overwrites. These effects would be missed if all memory were provisionally priced as zero page.

Follow [the reservation cases](../compiler/src/test/kc/compiler/zero-page/reserve-zp-global-range.c) and [zero-page overflow](../compiler/src/test/kc/compiler/zero-page/zeropage-overflow.c) to observe placement constraints.
"""),
    ("constraints", "Eligibility, overlap and CPU clobbers", """
## Three questions for an allocation

Two different values may need X simultaneously. A single live value in X can also be destroyed by an instruction using X as a temporary. Finally, a proposed set of locations may have no legal fragment at all. The backend treats overlap, clobber and missing implementation as separate failure modes.

## Narrow the set before the scope search

[[Pass4RegisterUpliftPotentialInitialize]] reads the declarations of all members of each class. A declared location yields one choice and incompatible declarations are diagnosed. An unconstrained class keeps its current allocation. It also gets A, X, Y and, on CPUs that have it, Z if that allocation is a single byte in memory and no member is volatile or of load/store kind. A word in memory does not automatically become two independently assignable registers.

[[Pass4RegisterUpliftPotentialRegisterAnalysis]] visits the graph repeatedly. For each statement it gathers the referenced, assigned and effectively live classes. It enumerates combinations for the **referenced** classes and intersects the registers clobbered across successfully generated statement variants. The intersection starts with all available CPU registers. Missing fragments are recorded and skipped. Once the intersection is empty the statement cannot rule out any more registers on this basis.

Suppose two successful variants clobber `{A, X}` and `{A, Y}`. Only A is unavoidable. A live index that this statement does not define loses A as an option. It retains X and Y provisionally. The next sweep may discover that a variant responsible for saving X is no longer possible after another statement narrowed the index's choices.

The analysis saves a [[RegisterUpliftLocalConflictSummary]] for the later precheck. [[RegisterUpliftStatementMemoization]] uses the statement index and allocations of referenced, assigned and live classes. It caches the missing signature or CPU clobber set. Each trial currently restores the baseline allocation and applies the combination **before** consulting that cache. Even a high hit rate can leave substantial work in this phase.

## Check actual overlap

In [[Pass4RegisterUpliftCombinations]], `isStatementAllocationOverlapping` iterates effective alive combinations. For each combination, definitions join the live set. The scan records an owner class for each allocation. A second owner is a conflict unless the values are from the same class or the effective alias information relates them. This preserves distinctions between separate call paths when the selected liveness implementation provides them.

The local precheck then compares live, unassigned classes with unavoidable clobbers or the memoized clobbers for the actual locations. Surviving trials still require generation. An assignment to a new result in A is legal even though that fragment overwrites A. Another live value in A would have to survive it.

## Validate generated chunks

[[Pass4AssertNoCpuClobber]] maps a chunk's CPU effects to A, X, Y and Z and checks effective live variables at its ICL statement. It ignores unallocated and memory-resident variables, outputs assigned by that operation, and assembly-library procedure parameters. Chunks without a statement index are outside this check. The checker focuses on register contents. Memory alias proofs and status-flag dependencies have separate machinery.

| Multi-part operation | Additional rule |
|---|---|
| Phi transition | Only the current assignment gets the output exemption. Sources of later copies are live. |
| Call preparation | Include the sources of later parameters. |
| Call finalization | Exempt only the current result member. |
| Multi-value return | Include values still to be returned. |

These rules use the substatement metadata when present. A scoped validation includes incoming phi chunks from changed scopes. A successor with a phi block outside the checked region can trigger a full scan. During exploration, a violation rejects the candidate. A failing final check diagnoses the live variable, its location and the statement that would destroy it.

Trace the [parallel-copy tests](../compiler/src/test/java/kickc/fragment/synthesis/TestParallelPhiCopies.java) and the [inline call clobber case](../compiler/src/test/kc/compiler/kernal/inline-asm-jsr-clobber.c) when changing these exemptions.
"""),
    ("uplift", "The register uplift search", """
## Search order determines what gets tested

[[PassNCalcRegisterUpliftProgram]] puts a class in the scope of its first member and sorts classes by descending total register weight. It orders scopes using the call graph. A callee normally precedes its callers, heavier available scopes go first and any cyclic remainder is sorted by weight. An earlier winner changes what a later scope can safely use.

[[RegisterCombinationIterator]] treats each class's option list as a digit. The first class varies fastest. Suppose the first has `memory, A, X` and the second has `memory, Y`. The trials begin as follows, before any rejection checks.

| Index | First class | Second class |
|---|---|---|
| 0 | memory | memory |
| 1 | A | memory |
| 2 | X | memory |
| 3 | memory | Y |
| 4 | A | Y |
| 5 | X | Y |

With a main-scope limit of three, this stage never tests Y for the second class. That is one reason the later single-class search exists. The main search uses `min(configured limit, combinations)`. The default limit is 100 **per scope**. This count includes rejected trials. The iterator computes the product in a Java `int`, so very large option products can overflow before the cap is applied.

## What happens to a trial

[[Pass4RegisterUpliftCombinations]] captures the baseline assembly, its score and a statement-to-loop-depth map in [[RegisterUpliftBaselineSnapshot]]. It also prepares a bound for each scope from the local conflict summaries and a baseline generation. Once there is a winner, the bound can reject an alternative with no relevant change from baseline when that baseline cannot improve the score.

1. Restore the relevant variables using [[AllocationSnapshot]] where available, then apply the candidate. A full allocation reset is the fallback.
2. Reject incompatible simultaneous locations and local conflicts before requesting code.
3. Clear cached phi transitions, since their equality depends on allocated operands. Generate trial assembly with symbolic scratch. Record a missing signature as a rejected combination.
4. Check live CPU values against the emitted clobbers. Only surviving candidates are scored.
5. Keep a strict improvement. A tie leaves the earlier choice in place.

## Scope-local and full generation

For a non-root scope the default delta path regenerates the scope and its direct callers. A parameter or return location can change instructions at the caller. `mergeBaselineWithDelta` groups replacement chunks by scope and walks the baseline to splice them in. The score uses the change in those scopes.

```text
candidate = baseline + new affected cost - old affected cost
chunk cost = estimated cycles × 10 ^ maximum block loop depth
```

The score accumulates positive cycle costs into an integer. Chunks missing a statement depth use a fallback depth of 1 in the cached calculation. A three-cycle saving at depth two reduces the estimate by 300. A five-cycle increase at depth zero adds 5. This heuristic has no dynamic trip counts, byte term or simulation of Pass 5 cleanup. Choosing size as the fragment objective still leaves the uplift comparison cycle-based.

The root search uses full generation. For a selected non-root improvement in default mode, the compiler runs a full confirmation **before** storing the class assignment. Failure discards that choice and restores the existing class allocations. The confirmation validates legality and obtains a full score. It does not rank every candidate again. With `Program.setUpliftDeltaMode(false)` full validation also runs for each scoped improvement.

## Remaining classes and compile time

[[Pass4RegisterUpliftRemains]] visits remaining single-byte memory classes by weight. Each gets its own iterator, allocation reset and snapshot. This stage uses `computeEffectiveCombinationLimit` and passes no baseline snapshot or optimistic bound. Even a memory-only class can be revisited. A successful scoped trial can therefore trigger a whole-program confirmation for an unchanged location. The static uplift implementation in [[Pass4RegisterUpliftStatic]] is not invoked by the driver.

| Control | Effect |
|---|---|
| `-Onouplift` | Skip potential analysis and both searches. Baseline, coalescing and final allocation still run. |
| `-Ouplift 10` | Bound the main scope iterator to ten trials. Preparation, statement analysis, remaining classes and confirmations still take work. |
| `-Ouplift 0` | Suppress the main combination loop. The remaining-class limit can still allow one trial for a nonempty option list. |
| `-vprofile` | Print major phase timings. Inspect `pass4RegisterAllocation` separately from the other passes. |
| `-vuplift` | Expose allocation choices, rejection reasons and the uplift profile through the compile log. |

[[RegisterUpliftInstrumentation]] records analysis iterations, memo hits, rejected trials, code generation, clobber checks, scoring and slow scopes. Search time includes work broken down into subcategories. Adding all printed timings would double count. Compare the same program and target with and without uplift, keeping coalescing fixed. A useful stress input is [coalesce-speed-long-phase.c](../compiler/src/test/kc/compiler/register-allocation/coalesce-speed-long-phase.c). Check output, payload, cycles and memory use alongside repeated compiler timings.
"""),
    ("coalescing", "Sharing memory across live ranges", """
## Three sources of candidate pairs

Uplift explores CPU residence. Coalescing asks whether two classes can share the **same memory**. An accepted merge can make an assignment free, reduce pressure on zero page or both. [[Compiler]] invokes these passes in order unless `-Onocoalesce` disables the group.

| Source | How candidates are found | Stopping rule |
|---|---|---|
| [[Pass4MemoryCoalesceAssignment]] | Count pairs of defined and used variables for each statement in both directions. Aggregate by class, favoring values that appear together. | Rebuild class scores and retry until a sweep makes no merge. |
| [[Pass4MemoryCoalesceCallGraph]] | Skip main-memory classes. Try previously handled classes whose scopes avoid the current class's recursive callers. Cache caller sets across sweeps. | Repeat until no classes combine. |
| [[Pass4MemoryCoalesceExhaustive]] | With `-Ocoalesce`, try class pairs directly. | Restart after the first successful merge. Finish when no pair succeeds. |

The exhaustive option explores pairs greedily. It does not enumerate every possible partition of the program's values.

## An example with two callees

Suppose `main` calls `draw` and later `score`. Both procedures have a one-byte local allocated on zero page. Neither procedure calls the other. The call-graph pass can propose that pair. Now suppose an interrupt can call `draw` while `score` is active. The absence of a caller relationship no longer establishes exclusivity. The entry-point and live-value checks below matter even when the ordinary call graph looks favorable.

## What admits a merge

[[Pass4MemoryCoalesce]] first checks that both classes still exist. An earlier success may have invalidated a queued pair. `canCoalesce` then runs a sequence of checks.

1. The classes must differ and occupy memory of the same location kind and byte width. Reserved starting addresses and hardcoded zero-page locations are excluded.
2. The representative variables must share a data segment. A class containing an import is excluded. For main-memory exports, both must belong to the same exported procedure or both must be unexported.
3. Volatile storage requires both classes to have the same single base variable.
4. With multiple entry points, the pass compares the sets of entry points that can reach the classes. Empty sets fail this check. There is a special case for assembly-library exports.
5. The trial binds the second class to the first location and checks for overlap. It clears phi transitions and asks for assembly to verify fragment availability. It restricts work to owning non-root scopes and their callers when possible, using the whole program if that set is empty.

The last helper is named `canCoalesceClobber`. Its current trial checks overlap and missing fragments. It omits the per-trial CPU-clobber scan for these memory candidates. The driver validates CPU effects on the eventual fully regenerated program.

## Commit and reallocate

On success the class set consolidates the pair and stores the allocation. If `dst = src` now reads and writes the same location, emission can omit the copy. A later placement can assign that combined class a new zero-page address. Any bytes held by a previously generated fragment are therefore provisional.

Review [TestLinkerCoalesceGuard](../compiler/src/test/java/kickc/passes/TestLinkerCoalesceGuard.java) for the import guard, [coalesce-assignment.c](../compiler/src/test/kc/compiler/register-allocation/coalesce-assignment.c) for assignment opportunities and [coalesce-zp-near-limit.c](../compiler/src/test/kc/compiler/register-allocation/coalesce-zp-near-limit.c) for placement pressure. Check both the memory table and execution results, since a smaller table alone cannot establish that the merged values are independent.
"""),
    ("emission", "Assembly chunks, data and phi edges", """
## A generation is a fresh assembly program

[[Pass4CodeGeneration]] creates a new [[AsmProgram]] for the selected CPU. A trial can filter the procedures it emits. A normal generation skips declared extern bodies. The generator visits the planned block order, opens and closes scopes as procedures change, emits segment changes and eventually installs the generated program on the compiler's [[Program]].

| Part | Purpose |
|---|---|
| Namespace and upstart | Open the library namespace when exporting. Set the CPU if it differs from the default. Substitute output filename, entry point and optional program address in the selected platform script. A library using the default script gets Code and Data segment definitions. |
| Constants and placement | Emit global and local constants, labels and zero-page declarations. Attach comments and signature information as the procedure scope opens. |
| Executable blocks | Materialize incoming edges, interrupt entry where applicable, block labels, statements and jumps to successors. |
| Data | Emit scoped and global data including absolute-address objects. Honor library export selection. |
| Tail | Finish the namespace and emit assembly library imports. |

The placeholders `%O`, `%_O` and `%^O` select the output filename in original, lower and upper case. `%E` selects the entry procedure. `%P` uses the formatted start address when available.

## Chunk identity

An [[AsmChunk]] stores the scope, readable source description and optional statement index. Code for an ordinary statement starts a chunk with that ICL index. The index lets uplift recover the block depth and lets the clobber checker find the live set. Structural chunks such as global declarations can lack an ICL index. Transition chunks additionally identify the incoming path and individual copy.

A simple copy whose source and destination resolve to the same allocation can produce no instructions. The comparison follows variable references and casts. A phi copy that vanishes this way gets the marker `register_copy`. Ordinary assignments, conditional jumps and side-effect expressions request fragments. An ordinary procedure return emits `rts` and an interrupt return uses its dedicated exit sequence.

## A phi executes on an edge

Consider an incoming value `v = phi(left/a, right/b)`. The assignment for `left` must only happen when control arrives from `left`. A single unconditional load in the body of the join would choose the wrong value on one of the paths.

[[PhiTransitions]] sorts predecessors by name and collects the appropriate incoming values while traversing the phi variables in reverse list order. It compares assignments using allocated locations for variable operands and value equality for other sources. Equal non-call transitions can share code and have multiple labels. Call transitions require their own preparation. Cached transitions must be cleared whenever changed allocations can alter these comparisons.

| Edge kind | Where the moves run |
|---|---|
| Conditional | `genBlockEntryPoints` emits transition code before the destination body and jumps to the body label. |
| Default | The predecessor emits the transition and jumps to the destination or jumps to an already generated edge label. |
| Phi call | The caller emits argument transfers before the call. A previously emitted call transition is an internal error. |

For a hand trace, place `v` and `a` in X and `b` in A. The left transition can omit its copy. The right transfer can use `tax` when legal. Moving `tax` into the join would destroy the correct X value on the left path. For a swap or rotation, Pass 3's handling of endangered inputs and Pass 4's per-copy live checks both matter. The [rotation regression](../compiler/src/test/java/kickc/fragment/synthesis/TestParallelPhiCopies.java) reads back all three words over several iterations.

## Emitting initialized data

The `addChunkData` dispatcher recursively builds [[AsmDataChunk]] contents. Scalar values use byte, word or double-word directives. Pointer data uses a word on this backend. Structures can include member data and padding or a zero-filled representation. Array cases include constant lists, filled arrays, strings and data generated by KickAsm. String encoding and termination are handled explicitly. A declared array length must resolve to an integer, and a short initializer can require padding.

A data directive and an executable store can initialize the same logical variable at different times. When diagnosing an unexpected initial value, check the selected data segment, the loaded address interval and startup code before looking for a register error.
"""),
    ("fragments", "From a typed operation to a bound fragment", """
## The interface to instruction selection

[[Pass4CodeGeneration]] knows the ICL statement and current storage decisions. [[AsmFragmentInstanceSpecBuilder]] turns the operation into an [[AsmFragmentInstanceSpec]] containing a typed signature, bindings, the program and a code scope. [[AsmFragmentBindings]] names operand slots by type and location. A local name in the C source becomes a binding. The same template can serve different variable names when the relevant constraints match.

For example, the [interactive solver](fragment-generator.html#walkthrough) accepts `vbuaa=vbuz1_plus_vbuc1`. Here `vbu` denotes an unsigned byte value. `aa` is the accumulator, `z1` is the first zero-page binding and `c1` the first constant binding. An ordinary implementation on a 6502 with a byte at `counter` and constant 5 could use the following instructions.

```asm
    lda counter
    clc
    adc #5
```

If `counter` is already in A, the signature changes. A load can become unnecessary. Conversely, another value live in A can invalidate a proposed sequence. The actual choice depends on the bound locations, live registers, CPU and enabled overrides.

## Select and reuse

1. [[AsmFragmentCodeGenerator]] ensures the required encoding and asks the selected CPU's synthesizer for an instance. It supplies the current chunk's ICL index.
2. [[AsmFragmentTemplateSynthesizer]] checks configured overrides. Otherwise the generator uses the typed signature, resolving concrete address facts for eligible assignments and refining index ranges.
3. [[FragmentRegisterPressure]] can describe a useful byte and register for the very next assignment in the same block. It excludes volatile and fixed memory outputs. The hint affects cost ranking. It never authorizes skipping a required operation.
4. Generated templates are cached with the relevant signature, address facts and next-use preference. Where supported, a conflict with live resources can trigger a second request preserving those resources. Its key distinguishes the preservation set. If no such alternative works, the original clobber remains visible to the allocator.
5. The selected [[AsmFragmentInstance]] binds actual operands, including scratch slots. It emits structured assembly lines, preserving address-mode information and available memory-ownership facts. The chunk records the chosen fragment name.

Inside this interface, typed producers and lowering rules can solve a goal directly or invoke the A* search. The [fragment design guide](fragment-generator.html) documents search state, costs, CPU coverage, micro-operations and lowering. A signature entered there has fewer facts than a bound statement inside the compiler.

## Diagnosing an unsuccessful request

A constant can sometimes be represented using another fixed integer type. The instance specification can try another legal variation while preserving the literal value. If all attempts fail, the generator distinguishes an exhausted search budget from an unknown fragment. A later successful variation can still rescue either case.

- A missing fragment during an allocation trial can reject that candidate without rejecting the source program.
- For ordinary emission a missing statement fragment normally produces a source-located error. `-Wfragment` logs a warning and inserts a failing assembler assertion, so a missing operation cannot silently become an empty successful implementation.
- Use `-vfragment` for fragment diagnostics and `-vastar` for detailed A* events. Detailed tracing takes a different cache path. Disable tracing for timing comparisons.

The [register-pressure tests](../compiler/src/test/java/kickc/fragment/synthesis/TestFragmentRegisterPressure.java) exercise how preserved registers and consumer hints influence selection.
"""),
    ("calls", "Calls, inline assembly and interrupts", """
## The call boundary

By Pass 4 the calling convention has affected ICL. The generator distinguishes a direct [[StatementCall]] from the execution step of a lowered call, [[StatementCallExecute]]. The target procedure, bank distance and library status determine which sequence can be emitted.

| Case | Emission in [[Pass4CodeGeneration]] |
|---|---|
| Supported intrinsic | A dedicated fragment implements the remaining four-byte construction intrinsic. Other unresolved intrinsic procedures reach an error. |
| Direct phi call | When generating the full call, emit any incoming phi transition first. A near call uses absolute `jsr`. Other distances request a banked call fragment. |
| Direct stack call | A near call uses `jsr`. An assembly-library destination uses its qualified name and an all-register clobber. The direct stack call path rejects non-near distances. |
| Lowered call execution | Known destinations use the procedure and bank information. A far stack call is rejected here. Procedure-value calls can select an indirect call fragment. The generator applies conservative clobber overrides where required. |
| Raw pointer-call statement | A surviving [[StatementCallPointer]] at this point triggers an internal error. Earlier call lowering should have rewritten it. |

The generator compares the caller's and callee's banks for each relevant call. A scope-local allocation trial includes callers because their argument and result transfers can change when a callee's locations change. Compare the [Commander X16 banking example](../compiler/src/test/kc/examples/cx16/banking/cx16-banking.c) with the [stack-call fixtures](../compiler/src/test/kc/compiler/stack-calls/).

## Two paths for embedded assembly

[[StatementAsm]] supplies parsed assembly lines. The compiler lowers them through the inline template path. It can rewrite references in the first operand using the symbols recorded when a procedure was inlined. An explicit clobber declaration overrides inferred chunk effects. If no such declaration is present and an embedded instruction calls a subroutine using `jsr`, the generator marks all registers clobbered.

[[StatementKickAsm]] supplies assembler text. Optional byte and cycle expressions are evaluated as constants. The inline object carries that information and declared effects through the assembly model. Arbitrary embedded text does not expose the same instruction structure to Pass 5 as parsed `asm` lines.

## Interrupt entry and exit

Interrupt procedures use target-specific entry and exit fragments. Once scratch is placed and final CPU clobbers have been checked, [[Pass4InterruptClobberFix]] visits interrupt types whose names contain `clobber`. It combines the clobbers of the body and known callees recursively, excluding the interrupt wrapper chunks themselves.

The fixer locates the matching entry and exit chunks in that scope. It removes tagged instructions for registers outside the resulting clobber set, using `clob_a`, `clob_x`, `clob_y` and `clob_z`. The `clob_none` lines are removed when the register set is empty. A missing entry or exit is an error.

Suppose an interrupt handler itself writes only A, but it calls a routine that uses X. Looking at the handler's own instructions would suggest dropping X preservation. The recursive union includes X, so the wrapper must retain the X-tagged work. Compare [irq-hardware-clobber.c](../compiler/src/test/kc/compiler/interrupts/irq-hardware-clobber.c) and [the call variant](../compiler/src/test/kc/compiler/interrupts/irq-hardware-clobber-jsr.c).
"""),
    ("scratch", "Final placement and fragment scratch", """
## Why one more allocation is necessary

A fragment may need a temporary byte or a pair for indirect addressing. Two bytes next to each other in the compiler's tentative layout can move apart during linking. A pointer-sized scratch slot must fit **inside one relocatable object**. [[FragmentScratchAllocation]] belongs to one generation of the assembly program. Trial mode binds symbolic slot names so candidates can be compared before addresses are settled. A trial cannot be resolved as final output.

## Borrowing a local byte

[[FragmentScratchAvailability]] considers dead local allocations in the same code scope as the ICL statement. Calls and banked calls are excluded. A phi transition executing in a caller with a callee's statement index cannot borrow by simply consulting the callee's live set.

The busy mask includes effective live values, all referenced variables and variables bound by the fragment. This protects last-use inputs that can be absent from live-out, as well as definitions and the remaining work of a multi-copy phi. The mask operates on allocated bytes so sharing a location under another SSA name offers no escape.

For each [[ScratchLayout]], binding tries wider slots first and takes the smallest local space that fits. A leftover part of one object can support another slot. Imagine two independent one-byte locals and a two-byte pointer requirement. Neither local is wide enough, even when their addresses are consecutive. With one two-byte local and one byte available, binding the pointer first preserves a complete solution.

## Reserving compiler-owned storage

An unsatisfied slot requests a named region such as `__kickc_scratch_0`. Regions can be reused by fragments with disjoint temporary lifetimes in the same execution context. They grow to the maximum width needed at each position. The context index follows calls from normal and interrupt entry points. Foreground code and an interrupt need independent pools. A procedure reachable from multiple contexts can be rejected when it needs shared scratch.

For fresh space the allocator excludes addresses 0 and 1, occupied bytes, declared and reserved ranges and overlapping absolute storage. Region placement starts with the widest and chooses a smallest fitting hole. It plans the full set before publishing zero-page label declarations.

## The retry path in the driver

1. [[Pass4RegistersFinalize]] reapplies declarations, repacks memory and permits overflow to main memory. [[Pass4AssertZeropageAllocation]] verifies that each remaining zero-page allocation ends at or below the exclusive boundary `$100`.
2. Clear phi transitions and generate the entire assembly program with the actual locations.
3. If `tryResolve` succeeds, finish. Otherwise create a new allocator. `makeRoomForScratch` asks the scratch planner for a layout in space that can be reserved, excluding fixed restrictions.
4. Add newly requested bytes to the cumulative held set and repeat placement. The next allocation can displace an ordinary variable to main memory, changing a fragment's addressing mode, temporary needs and clobbers.
5. If a required contiguous run cannot be found, or a retry would add no new reservation, fail with a compile error. Each retry that proceeds holds at least one additional byte.

Finally the driver checks live CPU registers, adjusts interrupt wrappers and releases temporary state through `Program.endPass4()`. This clears analysis caches, phi transitions, register potentials, trial memoization and instrumentation. The generated assembly survives for Pass 5.

See [scratch availability](../compiler/src/test/java/kickc/fragment/synthesis/TestFragmentScratchAvailability.java) and [scratch allocation](../compiler/src/test/java/kickc/fragment/synthesis/TestFragmentScratchAllocation.java) for fragmented space, relocatable pointers, reserved bytes and separate interrupt storage through object linking.
"""),
]
