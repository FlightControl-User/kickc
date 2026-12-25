"""Pass 1 of the KickC design guide."""

intro = """
[[Compiler]] runs `pass1GenerateSSA()` on the statement sequences created by Pass 0. The output is KickC's **Intermediate Compiler Language (ICL)** in graph form. A procedure has labelled basic blocks, explicit successor references and statements over scoped symbols. Eligible scalars now have versions, and a phi function selects a version on entry to a block. Memory still has observable reads and writes.

## Why this order matters

| Point in the pass | Representation available | What can go wrong if moved |
| --- | --- | --- |
| Graph construction | Named calls, labels, scopes and expressions from source | A jump can refer to a label further down the sequence. Resolve targets by identity before simplifying blocks. |
| Type and storage analysis | Referenced declarations, parameter types, address use and assembly use | Replacing an addressable object with unrelated SSA values can break pointer or assembly references. |
| Layout and inlining | Byte offsets, expanded structures, early constants and inline bodies | Calls and variable writes can change. Refresh the graph and modification information. |
| Calling conventions | Parameter transfers, stack operations and call edges | A phi input belongs to a particular incoming edge. Splitting a call block must preserve those edges. |
| SSA construction | Unique versions and grouped phi definitions | The caller can only refer to the callee's final result version after numbering. |

## Observe the boundary

Enable `-vcreate` to see the intermediate graphs during construction. Locate `CONTROL FLOW GRAPH SSA` and `SYMBOL TABLE SSA` at the end of Pass 1. [[Program]] prints each procedure graph in turn. [[ControlFlowBlock]] prints scope, predecessors, statements and the default successor. In a conditional block the taken destination appears in the jump itself.

Pass 2 checks SSA invariants before optimizing. The later `FINAL CONTROL FLOW GRAPH` belongs to Pass 3. It can contain different labels, fewer temporaries and additional phi copies. Comparing those two snapshots measures several transformations at once.

## What this means for IR objects

A graph at this point carries details of pointer layout, structure handling and calling conventions. It has already lost some unused procedures. A future linkable format based on this graph would have to preserve that target contract, symbol definitions, visibility, entry points and effects. A format that delays these choices would need an earlier representation of calls and typed addresses. The current trace is useful for inspection. For example, [[StatementAssignment]] stores an initial-assignment flag that its text printer omits.
"""

chapters = [
    ("graph", "From labels to basic blocks", """
[[Pass1AssertJumpLabels]] checks the input labels before [[Pass1GenerateControlFlowGraph]] scans each procedure sequence. The builder skips declared intrinsics and empty non-extern sequences. Extern procedures can still get an entry block. The [[ProcedureCompilation]] holds the new [[ControlFlowGraph]].

## Where the edges come from

| Input | Builder action |
| --- | --- |
| Procedure begin | Start at the procedure label. Consume the marker. |
| Label | Find or create the labelled block, copy comments, set the current block's default successor and continue at the destination. |
| Unconditional jump | Set the default successor to the jump target. Resume building in a new intermediate block, even if the next statement proves unreachable. |
| Conditional jump | Keep the jump as a statement. Set the conditional successor to its target and create a fresh default successor for the fall-through path. |
| Return | Retain the return statement. Pass 0 has already gathered source returns at the procedure exit. |
| Procedure end | Set the default successor to the procedure-exit sentinel. |

The builder's `getOrCreateBlock` can create a destination before the defining label appears. When the label arrives, the builder reuses the same block. Source order and the list order of blocks are therefore insufficient to reconstruct execution order. Consumers must read the edges.

## Follow one branch

This small example uses local names for clarity. Imagine that the statement sequence contains a conditional jump to `body`, then an unconditional jump to `done`.

```text
test:
    if (i != limit) goto body
    goto done
body:
    i = i + 1
    goto test
done:
    return
```

The test block has a conditional edge to `body`. Its default edge goes to a fresh fall-through block whose default edge goes to `done`. The body ends with an edge to `test`. The unconditional transfers do not survive as executable jump statements in those blocks. [[PassNCullEmptyBlocks]] can later shorten the paths. When checking phi inputs, use the actual predecessor after that rewrite.

## Resolve names before inference

[[Pass1ResolveForwardReferences]] and [[Pass1ByteXIntrinsicRewrite]] run on the initial graph. [[Pass1AssertProcedureDefined]], [[Pass1AssertVariableDefined]] and [[PassNAssertStructMembers]] guard uses before [[Pass1UnwindBlockScopes]] simplifies the scope hierarchy. [[Pass1Procedures]] connects named calls to procedures. That gives the type pass access to their result types.

Inspect the `FIRST CONTROL FLOW GRAPH` trace when a source label or conditional edge looks wrong. By the time the SSA trace appears, inline expansion, empty block removal and label renumbering can obscure the original split. [Control-flow cases](../compiler/src/test/kc/compiler/control-flow/) exercise this boundary.
"""),
    ("types", "Types, assignments and addressable objects", """
## Establish types before changing storage

After name resolution [[PassNTypeInference]] infers types, [[PassNFixIntermediateMemoryArea]] revisits intermediate storage and [[Pass1FixProcedureParamSegment]] adjusts parameter placement. [[PassNTypeIdSimplification]] and [[Pass1StructTypeSizeFix]] handle type identity and structure size. [[Pass1PrintfIntrinsicRewrite]] uses the format and the values supplied to printf-family intrinsics to select helper calls. This can add edges to runtime routines before the reachability analysis.

[[Pass1AssertReturn]] follows the graph for procedures that require a result, with special treatment of external stubs. [[Pass1AssertUsedVars]] and [[Pass1AssertNoModifyVars]] check variable use and writes. [[Pass1AssertNoLocalAddressArray]] rejects a non-root array with a hard-coded address. The `SYMBOLS` trace at this point can explain why a source object is a particular width before the next transformations.

## Writing part of a value

A read expression selecting a byte can appear on the left of an assignment. A write to the temporary containing the selected byte would leave the original object unchanged. [[Pass1FixLValuesLoHi]] traces the intermediate back to its defining read, looks up the field with [[AssignmentField]] and checks that the field fits the **original** object.

Suppose a word `w` initially holds `$1234` and the program assigns `$ab` to byte 1. The following is a hand trace of the data dependence.

```text
t = $ab
w = replace byte 1 of w with t
resulting word = $ab34
```

The previous value of `w` is an input because byte 0 must survive. The assignment produces a fresh field-sized temporary and an update to the original destination. The read intermediate and its assignment are removed. A known one-byte object cannot accept this field. [[Pass1AssertNoLValueIntermediate]] catches any unresolved intermediate destination. [[PassNAddTypeConversionAssignment]] then makes necessary assignment conversions explicit.

## Address-taking and assembly visibility

Two analyses guard later SSA and structure transformations.

| Evidence | Rule and consequence |
| --- | --- |
| Address expression or constant pointer to a symbol | [[Pass1AddressOfHandling]] examines both forms. An eligible mutable, nonvolatile scalar becomes load/store with inferred volatility. Arrays have separate handling. Affected structures also lose their unwind permission. |
| Address of a procedure | A procedure with parameters or a non-void result switches to stack calling. The zero-parameter void case does not trigger this rule. |
| Symbol referenced by inline assembly, KickAssembler or KickAssembler array data | [[Pass1AsmUsesHandling]] protects nonconstant, nonvolatile variables in these uses as load/store, also disabling structure unwinding where applicable. |

A value reference and a pointer to its storage have different requirements. If an assembly block writes to a symbol, substituting a previous scalar value across that block can change the result. Inspect the inferred volatility messages in the trace and compare [address tests](../compiler/src/test/kc/compiler/addresses/) with the [inline assembly tests](../compiler/src/test/kc/compiler/assembly/).
"""),
    ("layout", "Pointer scaling and structure lowering", """
Before layout rewriting, [[Pass1AssertProcedureCallParameters]] checks the arguments, [[Pass1ModifiedVarsAnalysis]] collects nonlocal writes and [[Pass1CallStackVarPrepare]] prepares the storage needed by the selected calling conventions. The `CONTROL FLOW GRAPH BEFORE SIZEOF FIX` trace captures this state.

## From element counts to byte offsets

[[Pass1PointerSizeofFix]] processes unary and binary pointer operations in assignments. A value traversal also handles constant pointer expressions and indexed dereferences nested inside statements. The size of the **element** determines the scale. Byte elements already have unit stride.

| Original operation | Meaning after scaling |
| --- | --- |
| Advance a byte pointer by 3 | Add 3 to the byte address. |
| Advance a word pointer by 3 | Add 6 for two-byte words. |
| Index a word pointer with `i` | Calculate the byte offset corresponding to `i * sizeof(word)` before indexing. |

This conversion fixes the unit of address arithmetic. It does not generally widen every index. A byte-sized offset wraps at 256, so index 128 into a two-byte table deserves a width check. The [whole-program study](../manual/optimizations/fragment-program-scheduling.md) traces a missed write at exactly this boundary and compares a wider source index. When reviewing an optimization, check the last destination and its guard bytes as well as instruction cost.

[[PassNSizeOfSimplification]] resolves the size operations introduced by scaling. [[PassNAssertTypeMatch]] checks the resulting assignments before structure expansion. A later transform that introduces another indexed expression must preserve the byte-offset convention or risk applying the stride twice.

## Three operations on structures

1. [[Pass1UnwindStructPrepare]] normalizes relevant structure values and supplies the declared structure type for argument value lists.
2. [[Pass1UnwindStructVariables]] creates member variables for eligible structures and records the mapping in [[StructVariableMemberUnwinding]]. Structures requiring a shared memory layout cannot be treated as independent scalar members.
3. [[Pass1UnwindStructValues]] rewrites uses and transfers through that mapping. A source aggregate copy can therefore become a family of member transfers. Later cleanup handles remaining placeholders and lists.

For a pair of bytes `p.x` and `p.y`, member variables allow the optimizer to eliminate a dead write to one field independently. If the program takes the address of `p`, a consumer may read both bytes through a pointer. The earlier address analysis protects this case.

## Normalize conversions

After the `CONTROL FLOW GRAPH AFTER UNWIND` snapshot, [[PassNDeInlineCastValues]], [[PassNAddBooleanCasts]] and [[PassNAddTypeConversionAssignment]] make conversions visible to the following transformations. The repeated assignment conversion step is necessary because the preceding transformations create new values and assignments.

Follow [structure unwinding](../compiler/src/test/kc/compiler/structs/struct-unwinding-1.c) and [structure parameters and results](../compiler/src/test/kc/compiler/structs/struct-function.c) from their original declaration to the post-unwind graph. These are useful places to distinguish a source aggregate from its constituent SSA values.
"""),
    ("inlining", "Inline expansion and reachability", """
## Constants that can be recognized early

[[Pass1EarlyConstantIdentification]] looks for a variable with a single constant assignment or suitable initializer before full SSA optimization. Its filters exclude volatile values, intermediates, parameters, structure members, declared memory bindings and exported library globals. When it converts an eligible symbol, it removes superseded statements and replaces references through an alias map. [[PassNAssertConstantModification]] and [[PassNAssertTypeDeref]] guard the resulting program before inlining.

## Copying a body into its caller

The `CONTROL FLOW GRAPH BEFORE INLINING` trace shows the call sites considered by [[Pass1ProcedureInline]]. This is driven by the inline declaration. The pass adopts the phi calling convention for an inline procedure and rejects an interrupt handler. For one call site it performs the following graph rewrite.

1. Remove the call and choose a call-site serial number. Two calls in one caller need different local symbols.
2. Copy the callee's symbols into the calling scope and generate parameter transfers.
3. Allocate a label for the remainder of the caller block. Copy the callee blocks, retarget references and redirect their exits to the continuation.
4. Retain the original statement's source with its inlining site. Replace the procedure graph and restart the search.

The restart is significant. [[Pass1Base]] can execute a step repeatedly while it reports a change. The inliner returns after changing a site so its next iteration traverses the updated graph.

## Validate calls and prune the graph

[[PassNStatementIndices]] assigns statement numbers and the driver clears its call graph after inlining. [[Pass1AssertNoRecursion]] rejects a procedure whose recursive call closure contains itself unless it uses the stack convention. [[Pass1AssertInterrupts]] excludes ordinary calls to interrupts and rejects inline handlers, handlers with parameters and handlers returning a value.

After the `INITIAL CONTROL FLOW GRAPH` snapshot, [[Pass1EliminateUncalledProcedures]] scans direct call references. It preserves entry points and assembly exports even if no local caller is visible. [[PassNEliminateUnusedVars]], [[Pass1ExtractInlineStrings]], [[PassNCullEmptyBlocks]] and [[PassNRenumberLabels]] then simplify the surviving graph and its symbols. A future module optimizer must root external entry points before applying such elimination.

## Prepare unrolled conditions

[[Pass1UnrollConditionVariableSsa]] runs as a single step on jumps marked for unrolling. It follows references in condition operands, recurses into definitions of intermediates and promotes referenced load/store variables to phi masters. This exposes changing loop values to later SSA simplification. Pass 2 performs loop expansion. The distinction matters when comparing the control flow before and after the Pass 1 unrolling preparation.

Inspect the [optimization](../compiler/src/test/kc/compiler/optimization/), [functions](../compiler/src/test/kc/compiler/functions/) and [interrupt](../compiler/src/test/kc/compiler/interrupts/) cases. Use the paired before-inlining and initial-graph traces to distinguish a removed call from a missing definition.
"""),
    ("calls", "Calling conventions and result transfer", """
[[Pass1ModifiedVarsAnalysis]] computes which variables declared outside a procedure it can change, including effects of procedures it calls. It uses a visited set during traversal. The driver invokes the analysis before storage preparation and again after inlining and graph cleanup. These results determine which values must be refreshed across a call.

## Preparing the boundary

[[Pass1CallStackVarPrepare]] converts nonlocal phi masters modified by stack or variable calls to load/store variables. It also makes variable-call parameters and results load/store objects. For stack procedures it inserts entry assignments from parameter placeholders. Each of these changes affects how the later SSA builder treats a name.

After the second modification analysis, [[Pass1CallVoidReturns]] removes unnecessary void-result destinations. [[Pass1CallStackVarConvert]] separates stack and variable transfers into [[StatementCallPrepare]], [[StatementCallExecute]] and [[StatementCallFinalize]]. This isolates the actual transfer of control from argument setup and result recovery. The `PROCEDURE CALLS` snapshot captures this intermediate stage.

| Convention | Transfer mechanism | What to inspect |
| --- | --- | --- |
| `STACK_CALL` | [[Pass1CallStack]] creates offset constants, converts formal parameter access to stack-indexed reads and emits caller pushes, padding and pulls or cleanup. | Check argument width, offset and return size together. |
| `VAR_CALL` | [[Pass1CallVar]] assigns actual arguments to the procedure's parameter variables and retrieves the result from its return object. | Check fixed bindings on imported parameters and results. |
| `PHI_CALL` | [[Pass1CallPhiParameters]] exposes parameter assignments, a call edge and a continuation. [[Pass1CallPhiReturn]] connects result versions after SSA construction. | Check phi predecessors and versions of externally modified variables. |

## Follow a stack call

The [stack-call example](../compiler/src/test/kc/compiler/stack-calls/procedure-callingconvention-stack-0.c) calls a two-parameter byte addition routine whose result is one byte.

```c
SCREEN[0] = plus('0', 7);
```

Preparation places two byte arguments on the stack. The callee reads its parameters by offset and writes the one-byte result through its result offset. Finalization retrieves the result and releases surplus argument space. The screen store consumes the recovered value. In a call whose result is wider than its parameters, the caller also reserves space before pushing the parameters. The resulting stack operations still need instruction selection in Pass 4.

## Follow a phi call

For a named phi call, parameter assignments precede the call. A new continuation block inherits the original outgoing paths and the statements after the call. The old block points to the callee through its call successor and to the continuation through its default successor. If a later join referred to the unsplit block, its phi input label must follow the split.

Consider a callee that returns a byte and also updates a global counter. A result assignment alone cannot tell the caller which counter version to use. The preparation step inserts self-assignments for modified variables. Those assignments create definition sites when SSA construction runs. After numbering, the return step patches the incoming values to use the versions at the callee's exit and connects the result to the original destination. Inspect `PROCEDURE PARAMETERS` before numbering and `CONTROL FLOW GRAPH SSA` after completion.

The stack and variable paths have committed to specific storage and the phi path depends on graph edges across procedures. For a future linker, changing a target procedure can therefore require rebuilding call transfers, modification summaries and SSA relationships.
"""),
    ("ssa", "SSA construction and phi completion", """
## The versioning algorithm

[[Pass1GenerateSingleStaticAssignmentForm]] builds phi nodes **on demand**. The first use of a variable in a block can require a value from a predecessor even when the block has only one predecessor. This explains the single-input phi functions that appear in early traces.

1. `versionAllAssignments()` visits destinations of [[StatementLValue]], including variables in value lists. A phi master gets a new version for each assignment. A volatile phi master triggers an internal error. Ordinary load/store objects do not take this path.
2. `versionAllUses()` traverses each block through [[ProgramValueIterator]]. It maintains a map of current versions and a separate map of newly required phi definitions. A use with no local definition reuses or creates a pending phi version. A versioned assignment updates the local map. Parameter placeholders are excluded.
3. `completePhiFunctions()` builds a map of the last definition of each master per block. For every empty phi it looks up the final version in each predecessor. If that predecessor has no local definition, the routine requests a phi there too. It adds these pending phis after the traversal and repeats until no new ones are needed.

Keeping newly requested phis separate from the traversal lets two successors request the same missing definition in their common predecessor. The routine can reuse the pending version for both edges. A phi already populated by a source ternary is distinct from an empty phi waiting for values.

## Work through a loop

The following excerpt follows the Pass 1 ICL trace of [loop-while-min.c](../compiler/src/test/kc/compiler/loops/variants/loop-while-min.c). It preserves the predecessor labels used by the compiler.

```text
main: scope:[main]  from __start::@1
  main::i#0 = 0
  to:main::@1
main::@1: scope:[main]  from main main::@2
  main::i#2 = phi( main/main::i#0, main::@2/main::i#1 )
  main::$0 = main::i#2 != $64
  if(main::$0) goto main::@2
  to:main::@return
main::@2: scope:[main]  from main::@1
  main::i#3 = phi( main::@1/main::i#2 )
  SCREEN[main::i#3] = main::i#3
  main::i#1 = ++ main::i#3
  to:main::@1
```

The two assignments to `i` are numbered first. The initial assignment defines `i#0`, and the increment defines `i#1`. The test needs an incoming value, so it requests `i#2`. Its first entry reads `i#0` from `main`. On the back edge it reads `i#1` from the body. The body itself requests `i#3`, which has a single possible input. Pass 2 can propagate that alias and fold the initial zero into the loop-header phi. The store through `SCREEN` remains a memory operation.

## Exit checks and special edges

The driver unwinds lvalue lists before versioning. It then completes phi returns, unwinds lvalue lists again, removes structure placeholders and adds required assignment conversions. [[Program]] prints the graph and symbol table before `endPass1()`. The next pass checks types, symbols, single assignments and phi predecessors before optimization.

For ordinary blocks, `getPhiPredecessors()` starts from the graph predecessors. For an interrupt or address-taken procedure it also examines predecessors of `main`. In the current implementation a root-scoped predecessor encountered on this special path triggers `RuntimeException("W")` immediately after being added. This is a limitation of that branch. The ordinary loop above does not exercise it.

When checking a reconstructed graph, verify each use against its reaching definition and each phi input against its labelled edge. The printed order of versions is insufficient. [[StatementPhiBlock]] even reverses its list of phi variables for display. A future reader should preserve the typed variable identities and predecessor mappings directly.
"""),
]
