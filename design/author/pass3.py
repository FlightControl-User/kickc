intro = """
Pass 3 prepares the optimized ICL graph for physical allocation. It checks which operations survived Pass 2, rewrites references at control-flow joins, removes safe copies and computes which values must survive each statement. It still leaves phi nodes in the graph. Their incoming edges express transfers that Pass 4 must implement for the chosen locations.

## What changes at a join

Imagine two paths bringing different values to a common block. A phi picks the input belonging to the edge that was actually taken.

```text
left    produces a#1      right   produces b#1
           |                         |
           +-----------+-------------+
                       v
join    x#2 = phi(left/a#1, right/b#1)
```

If `a#1` is also needed after the join, forcing it to share storage with `x#2` could destroy a live value on a later write. Phi lifting introduces a separate edge copy. Coalescing removes the copy if the source and destination can safely share a location. The temporary is the mechanism that gives the allocator that choice.

## Order of work

| Point in [[Compiler]] | Effect on the program |
|---|---|
| Entry | Finish structure unwinding and check operand kinds, constants, arrays and arithmetic. |
| First graph rewrite | Lift phi inputs, plan the sequence, check SSA and give empty or call-first blocks a statement. |
| First numbering | Index statements, build the call graph, discard stale statement and reference information and check SSA again. |
| Coalescing | Form temporary phi equivalence classes and remove eligible copies. |
| Graph cleanup | Cull empty blocks, renumber labels, plan the sequence again, restore required empty phi blocks and number statements. |
| Final analysis | Clear stale graph and live-range data, number the final graph, check SSA and compute effective live ranges. |

Use `-voptimize` to see the graph after coalescing, culling and relabeling. Use `-vsequence` for the block order and `-vliverange` to inspect propagation. The `FINAL CONTROL FLOW GRAPH` heading marks the output of this phase. [[Pass3LoopDepthAnalysis]] runs in the **Pass 4 driver** after this point, despite its class name.
"""

chapters = [
    ("validation", "Preconditions for code generation", """
## A last check on forms produced by the optimizer

[[Pass1UnwindStructValues]] and [[PassNStructUnwoundPlaceholderRemoval]] run again before the assertions. Check this last structure cleanup if an aggregate value survives into the final graph. Six checks then run in order.

| Check | What the implementation inspects |
|---|---|
| [[Pass3AssertNoTypeId]] | A constant unary `TYPEID` operation should already have been simplified. |
| [[Pass3AssertRValues]] | An unresolved `RangeValue` still needs the range transformation in Pass 2. |
| [[Pass3AssertNoNumbers]] | Assignment destinations and operands, phi inputs and conditional operands must no longer infer the temporary type `SymbolType.NUMBER`. |
| [[Pass3AssertConstants]] | KickAssembler byte and cycle expressions must be constants when present. Referenced inline assembly symbols must be procedures, constants or load/store variables. |
| [[Pass3AssertArrayLengths]] | Sized array constants outside struct definitions must have a valid length and initializer. The checks depend on the initializer form. |
| [[Pass3AssertNoMulDivMod]] | Assignments still containing multiply, divide or modulo operators trigger a source diagnostic. |

## Why distinct failures matter

An unresolved range, type ID or number signals a compiler invariant failure. Check the first point in the Pass 2 trace where both endpoints or the concrete type should have been available. By contrast, a remaining runtime operator such as `x = a * b` can reflect an unsupported input to the current backend. An explicit helper that implements multiplication can still be compiled.

The [failure suite](../compiler/src/test/java/kickc/test/TestCompilerFailurePrograms.java) includes `failure/no-mul-runtime.c`, `failure/no-div-runtime.c` and an array length mismatch. Verify the diagnostic and source location when changing the earlier arithmetic or array rewrites. A failure shifted to fragment selection is much harder to connect to the original expression.

## Array lengths depend on representation

For a filled array, the count carried by the initializer must equal the declared count. A list can be shorter than the declaration, while a longer list triggers an error. Strings have their own length test. KickAssembler-generated data and pointer initializers take different branches, so a successful check here does not establish a general proof of the size of externally assembled data.

## Consequences for an additional backend

The current check forbidding runtime multiply, divide and modulo is in the shared pipeline. A backend with native multiply would never see that operation unchanged. Any implementation that preserves it must also revisit the earlier constant arithmetic rewrites and specify each legal width and signedness. The assertion table describes the current accepted ICL, without assuming that every target must accept the same subset.
"""),
    ("phi", "Phi lifting and parallel copies", """
## An assignment belongs to an incoming edge

[[Pass3PhiLifting]] visits each procedure graph and walks each [[StatementPhiBlock]]. It leaves constants in place. For a nonconstant input it creates a fresh version of the destination's phi master when the destination is versioned. Otherwise it builds a new intermediate of the destination type. It assigns the old input to that fresh name on the incoming edge, then makes the phi read the fresh name.

```text
before    join: x#2 = phi(entry/0, body/y#1)

after     body: x#3 = y#1
                to:join
          join: x#2 = phi(entry/0, body/x#3)
```

An input can come from a different procedure during call preparation. The implementation searches the current block list first, then the whole program's graph.

## Choose the insertion point

| Incoming block | Where the copy runs |
|---|---|
| A simple predecessor | At the end of that predecessor. |
| A predecessor ending with a conditional jump | In a new block on the selected edge. Inputs using that edge share the new block. |
| A block calling the phi block's procedure | Before the call, using `addStatementBeforeCall`. |

When splitting an edge, the pass redirects the branch destination and conditional successor or the default successor as required. It then fixes predecessor references throughout the target phi block. Even a constant argument needs its label changed when a different argument caused the edge to split.

```text
before   P --true--> J     J: x = phi(P/a, Q/b)
         P --false-> F        y = phi(P/0, Q/1)

after    P --true--> E     E: x_in = a
         P --false-> F        to:J
                           J: x = phi(E/x_in, Q/...)
                              y = phi(E/0, Q/1)
```

Only the edge from P is expanded here. Placing the copy before the branch would also run it on the path to F.

## Preserve the old values in a cycle

All inputs on one edge describe a parallel transfer. If the eventual storage for `a` and `b` must be exchanged, a sequence of two naive assignments would read one overwritten source.

| Step | a | b | temporary |
|---|---|---|---|
| Before | 17 | 42 | unused |
| Save the old a | 17 | 42 | 17 |
| Copy b to a | 42 | 42 | 17 |
| Copy the saved a to b | 42 | 17 | 17 |

`preserveSources` records earlier destination writes by incoming edge and variable. When a later operand reads an earlier destination, the pass schedules a save before the earlier write and redirects the later read to the temporary. It keys the save by the identity of the mutable phi input. Two copies can have equal input values but require different placement.

The [pointer swap fixture](../compiler/src/test/kc/compiler/pointers/pointer-swap.c) performs three swaps across calls. [TestParallelPhiCopies](../compiler/src/test/java/kickc/fragment/synthesis/TestParallelPhiCopies.java) checks the alternating pointer digits in screen memory without assuming fixed addresses. Its second case rotates three words and reads both bytes of every result. These checks cover ordering failures that a count of copies would miss.
"""),
    ("coalescing", "Equivalence classes and copy removal", """
## Build a provisional partition

[[Pass3PhiMemCoalesce]] uses two visitors over the graph. Its `EquivalenceClassPhiInitializer` builds a [[LiveRangeEquivalenceClassSet]] for phi-related variables. For each phi result, it considers each nonconstant input and combines their classes when the widths in bytes and memory areas match. Repeated unions can connect several names through different phi functions. Constants do not receive live ranges in this partition.

Names in one class can use a common storage location. A class can represent different values at different times. This is separate from the Pass 2 proof that two expressions denote the same value.

## Check each copy against the entire class

The second visitor, `PhiMemCoalescer`, examines a direct assignment `d = s` with a variable on each side, no operator and no first operand. The destination must already be in the partition. The visitor finds or creates a class for the source.

| Relationship | Result |
|---|---|
| Already in one class | Record the destination for removal and replace its uses with the source. |
| Distinct classes with disjoint live ranges | Consolidate classes and record the same substitution. |
| Overlap at any statement | Keep the copy. A live value would otherwise be at risk. |

Suppose `x#3 = y#1` is the edge copy introduced for the previous loop header, and the phi links `x#3` to `x#2`. Even if `x#3` is short-lived, the overlap test uses the range of its class, including `x#2`. If `y#1` must remain available while `x#2` is live, the copy can be necessary.

The pass batches deletions and substitutions. It removes recorded assignments, replaces references and deletes obsolete symbols. In this driver `step()` is called once and returns false even when copies were removed. The following cleanup and the new live-range calculation are explicit steps in [[Compiler]].

## Read a real coalescing log

For the [minimal while loop](../compiler/src/test/kc/compiler/loops/variants/loop-while-min.c), the compiler log contains these events.

```text
Created 1 initial phi equivalence classes
Coalesced [6] main::i#4 = main::i#1
Coalesced down to 1 phi equivalence classes
```

The class count stayed at one, yet a copy disappeared. The surviving header takes `main::i#1` directly from the loop body. The temporary index `[6]` belonged to the graph before final renumbering.

[[Pass4LiveRangeEquivalenceClassesFinalize]] runs the initializer again against the final graph, brings versions of volatile variables together when applicable and handles additional variables and library constraints. The temporary partition used during Pass 3 is local to the rewrite. CPU selection and zero-page placement still lie ahead.
"""),
    ("layout", "Block order, labels and statement indices", """
## Plan a sequence without changing the branch semantics

[[PassNBlockSequencePlanner]] starts with the entry blocks supplied by [[Program]]. The roots include procedures recognized as entry points and procedures with stack or variable calling conventions. The planner tracks pending scopes and blocks, follows call successors separately, and visits each block label once.

For a block with two successors, the planner normally puts the default path first. When the conditional destination itself falls through to the same default destination, it prefers the conditional block first. A block with a single successor simply queues that successor. The planner then orders the procedure compilations by first appearance and filters the sequence into an ordered block list for each procedure.

The sequence must cover every block globally and within each procedure. A missing block leads to a compile error. Inspect `-vsequence` and the entry roots, call edges and predecessor changes when a recently introduced block is missing.

## Why an empty block sometimes matters

[[Pass3AddNopBeforeCallOns]] adds an empty [[StatementPhiBlock]] at the start of an empty block or one whose first statement implements [[StatementCalling]]. The printed `phi()` supplies a statement position for propagation across a call. It consumes no source operand and does not request a CPU NOP.

After coalescing, a block that used to contain a copy may become empty. [[PassNCullEmptyBlocks]] considers empty intermediate blocks with a default successor. In a simple chain P → E → J it can redirect P to J and replace E in each affected phi. Multiple incoming edges to E require a value for each new predecessor.

```text
P -----> E -----> J
 \\_______________^
```

In this second shape P already has a direct edge to J. Eliminating E could give J two distinct incoming values with the same predecessor label P. The pass retains E when a predecessor already has the candidate's successor as a conditional or default successor. Use `-vnonoptimize` to see the reason.

## Why order and numbering run twice

Phi lifting changes the set of blocks. The driver plans their order, creates the statement anchors and numbers statements before building an initial call graph for subsequent analysis. Copy removal and culling can change that graph again. [[PassNRenumberLabels]] updates intermediate labels. The planner, empty phi insertion and numbering run again.

Finally the driver clears the cached call graph, statement indices, statement information, variable references, successor closure and both live-range representations. [[PassNStatementIndices]] assigns consecutive indices starting at zero in graph order, then SSA checks and effective liveness run. A statement's number can change even if its printed operation survives intact. Use the scope, predecessor and SSA names to compare two dumps.
"""),
    ("liveness", "Liveness within and across procedures", """
## What survives a statement

[[PassNCalcLiveRangeVariables]] records the variables needed **after** each statement. It collects which variables each procedure and its subcalls reference, using the successor closure and reference information. The propagation loop adds live variables until a full traversal adds none.

For an ordinary transition from S to T, add to the set after S every use in T and every value live after T except values defined by T. Take the union for multiple successors. A phi reads only the inputs belonging to the incoming edge from S.

```text
[0] a#1 = input
[1] b#1 = a#1 + 1
[2] SCREEN[0] = b#1
```

For the two scalar names, assuming no later uses, `b#1` is live after [1]. Its definition prevents it from propagating to [0]. Instead, [1] uses `a#1`, which is live after [0]. They do not overlap at those boundaries. If [2] also needs the old `a#1`, then both values must survive [1]. A fragment that writes its result over that old input would be unsafe.

## Calls have more than one predecessor relation

[[PassNCalcCallGraph]] records calls by scope from [[StatementCalling]] and its procedure reference. For liveness the compiler also needs to distinguish values used inside the callee from values that only the caller needs afterwards.

| Relation in the backward walk | Information propagated |
|---|---|
| `NORMAL` | Ordinary uses and surviving live values. On entry to a phi block, select the input for the previous block label. |
| `LAST_IN_METHOD` | At a call, move live values referenced by the callee or its descendants to the callee's exit. |
| `SKIP_METHOD` | Carry suitable caller values that the callee never references directly back across the call. |
| `BEFORE_METHOD` | At procedure entry propagate referenced, surviving values and edge-specific uses back toward the caller. |

Library boundaries need explicit handling. An exported procedure can lack a visible caller. The analysis marks its parameters live at entry, even unused parameters, so they cannot all be assigned overlapping argument storage. An imported body may expose no reads. The analysis propagates its parameters to the caller explicitly.

## Why the allocator needs effective liveness

Imagine that P keeps a loop index across a call to F. F never reads the index. The ordinary backward analysis can propagate the value around F via `SKIP_METHOD`. The allocator still needs to know that F must preserve the location containing that index.

[[Program]] builds the effective live ranges lazily. It selects one of two implementations when the driver asks for them at the end of Pass 3.

| Mode | Treatment of outside values and aliases |
|---|---|
| [[PassNCalcLiveRangesEffectiveSimple]] | Collects outside values across callers, removes variables referenced inside the procedure and adds the combined set to the ordinary live values of its statements. Tracks block-local aliases from eligible variable copies, including representation-preserving casts. |
| [[PassNCalcLiveRangesEffectiveCallPaths]] | Builds separate contexts from caller paths. Tracks parameter aliases in entry phi inputs and assignments before calls. More contexts can distinguish values that are never simultaneously live, at a cost in analysis work. |

The [[KickC]] command line selects the simple calculation by default and enables the path-sensitive one with `-Oliverangecallpath`. A freshly constructed [[Program]] initializes its flag to true. The CLI explicitly sets that flag from its option, so a direct API caller should check its setup before comparing timings.

## What must be rebuilt after changing the graph

In `-vliverange` output, start at a use and follow its predecessors back to the definition. For a phi, inspect the label on each value before following the path. For a call, inspect both the callee and the caller's surviving values. A value absent from the ordinary range inside F can still be present in the effective range.

The [proposed LTO linker](../manual/optimizations/lto_linker.md) would merge procedures from separate compilation units. Resolving a previously external call changes the set of possible callers and referenced variables. A merged graph needs validated or rebuilt call edges, numbering, reference information and effective liveness before allocation. The `FINAL CONTROL FLOW GRAPH` text is a view of one compilation and does not convey those analyses by itself.
"""),
]
