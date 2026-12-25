intro = """
Pass 2 rewrites the Intermediate Compiler Language (ICL) produced by Pass 1. Its inputs are a symbol table and a graph of typed statements for each procedure. Its output is still ICL in static single assignment (SSA) form. An expression can disappear, become a constant in the symbol table, move into a branch, or expose an indexed memory operation to the backend.

## Follow a loop through the optimizer

The [minimal while loop](../compiler/src/test/kc/compiler/loops/variants/loop-while-min.c) writes the numbers 0 through 99 to successive bytes starting at $0400. These excerpts use the compiler's ICL notation. The first is from the initial SSA graph, with the scope prefix omitted.

```text
main:     i#0 = 0
@1:       i#2 = phi( main/i#0, @2/i#1 )
          $0 = i#2 != $64
          if($0) goto @2
          to:@return
@2:       i#3 = phi( @1/i#2 )
          SCREEN[i#3] = i#3
          i#1 = ++ i#3
          to:@1
```

The alias pass recognizes the single input of `i#3`. The branch simplifier uses the comparison directly. Constant identification recognizes `i#0`, and late inlining puts 0 into the header phi. These are the surviving operations, before considering the extra copies that Pass 3 can introduce.

```text
@1:       i#2 = phi( main/0, @2/i#1 )
          if(i#2!=$64) goto @2
          to:@return
@2:       SCREEN[i#2] = i#2
          i#1 = ++ i#2
          to:@1
```

The two remaining versions express a real dependency. The next iteration reads the incremented value from the back edge. Pass 3 can reason about whether these names may share storage.

## Four phases, in execution order

| Driver in [[Compiler]] | Repetition rule | Why it runs here |
|---|---|---|
| `pass2Optimize` | Repeat the main list to a fixed point | Expose constants, copies, direct tests and dead paths. |
| `pass2UnrollLoops` | Peel one requested iteration at a time | Simplify and verify the peeled code before copying more blocks. |
| `pass2InlineConstants` | Repeat a longer list with arithmetic rewrites and the main list | Use constants once their definitions are known. |
| `pass2FinalizeAllNumbers` | Force remaining number conversions, then run the main list in the same fixed point | Give the backend concrete operand types. |

Use `-vprofile` for the four timings. Optimizations invoked inside unrolling contribute to its duration. Use `-voptimize` for a graph after each successful step, `-vunroll` for the graph around a peel and `-vnonoptimize` for selected reasons a rewrite was skipped. The log heading `FINAL CONTROL FLOW GRAPH` belongs to the end of Pass 3.
"""

chapters = [
    ("driver", "Fixed points and SSA checks", """
## Two nested loops govern a rewrite

In [[Compiler]], `getPass2Optimizations()` constructs the ordered list. A [[PassStep]] returns a Boolean. In the fixed-point driver, a successful step requests another call to that same step **and** another sweep of the list.

```text
repeat
    check the SSA invariants
    changed = false
    for each step in order
        while the step reports a change
            changed = true
            record the successful step and optionally print the graph
until changed is false
```

For example, dropping an unreachable edge can reduce a phi to one input. Alias elimination appears earlier in the list than dead-block removal. The next sweep gives it a chance to remove the redundant phi. A pass that always reports progress can keep the driver running indefinitely. Conversely, silently changing the graph can leave an earlier optimization without a chance to revisit it.

`pass2ExecuteOnce` follows a different rule for loop unrolling. It checks SSA before **each** list entry and executes each entry once. Its caller decides whether to reoptimize and repeat.

**Reading the trace.** [[Pass2ComparisonOptimization]] can change a comparison and still return false. [[Pass2RangeResolving]] also rewrites values while its progress flag stays false. Their own log messages can therefore be more informative than searching for the generic `Successful SSA optimization` line. The driver reaches a fixed point of reported progress. These two steps cannot request another sweep by themselves.

## What the assertions cover

The same `pass2AssertSSA()` routine runs at selected checkpoints in Pass 3. Read the assertions as constraints on the current form of ICL.

| Question | Checks |
|---|---|
| Do the types and operands make sense? | [[Pass2AssertNoValueLists]], [[PassNAssertTypeDeref]], [[PassNAssertTypeMatch]] and [[Pass2AssertRValues]] inspect the values that remain. |
| Are names and blocks consistent? | [[Pass2AssertSymbols]] and [[Pass2AssertBlocks]] check graph and symbol references. |
| Did structural lowering finish? | [[Pass2AssertNoCallParameters]], [[Pass2AssertNoCallLvalues]], [[Pass2AssertNoReturnValues]], [[Pass2AssertNoProcs]] and [[Pass2AssertNoLabels]] detect forms expected to have been lowered. |
| Does a scalar have multiple definitions? | [[Pass2AssertSingleAssignment]] tracks direct variable destinations and phi results. Load/store variables are exempt. A write through a pointer is a memory effect. |
| Does a phi operand name an allowed incoming edge? | [[Pass2AssertPhiPredecessors]] obtains the set from [[Pass1GenerateSingleStaticAssignmentForm]]. The check skips assembler library exports and tests the membership of supplied labels. It does not prove complete, unique coverage of all incoming edges. |

## Derived state has a lifetime

The graph is mutable. A statement index identifies a statement in a particular numbering of that graph. After the early type passes, the driver runs [[PassNStatementIndices]], then clears variable references and the transitive successor information. After alias and duplicate-expression work it clears indices, references, successor closure, statement information and dominators, then numbers the graph again. The loop-related phases also clear loop information.

These maintenance steps can return false despite updating caches. When adding a rewrite, check both the graph data it modifies and which analysis the next consumer reads. A correct-looking printed expression can still have a stale defining statement, successor, dominator or phi label.
"""),
    ("values", "Types, copies and repeated expressions", """
## Work from expression types to concrete storage widths

The opening stages establish conversions before attempting to reuse values. [[PassNAddNumberTypeConversions]] introduces number conversions. [[Pass2InlineCast]] and [[PassNCastSimplification]] expose and simplify casts. [[PassNFinalizeNumberTypeConversions]] runs here with its finalization flag false. [[PassNTypeInference]] and [[PassNAddTypeConversionAssignment]] update inferred types and assignment conversions. [[PassNTypeIdSimplification]] and [[PassNSizeOfSimplification]] can now use type information exposed by earlier rewrites.

An untyped number and a stored byte need different treatment. In `word w = (byte)x`, removing the inner narrowing operation can change the high byte if `x` is wider than a byte. Check the intermediate operation in the graph and the declared types in the symbol table. The printer can display two operands with the same spelling even when their conversion context differs.

## Three ways to remove a definition

| Pattern | Decision |
|---|---|
| `b#1 = a#2` | [[Pass2AliasElimination]] can use one representative for both names after checking how the variables are defined and used. |
| `v#2 = phi(left/7, right/7)` | [[Pass2IdenticalPhiElimination]] replaces the result with 7. A self-input can be ignored if a single distinct value remains. A referenced symbol with a declared register prevents this collapse. |
| Two assignments compute the same expression | [[Pass2DuplicateRValueIdentification]] checks whether an earlier result is available wherever the second expression executes. |

The alias pass also considers phi inputs that all refer to the same variable. It filters candidates for assignment count and scope and checks for conflicts with the ordering of assignments in phi blocks. Sets containing a volatile or load/store variable are excluded when they span different base names. It scores candidate names to choose the survivor, substitutes references and removes obsolete definitions and symbols.

## Availability depends on control flow

```text
entry:   t#0 = a#0 + b#0
         if(flag) goto left
         to:right
left:    t#1 = a#0 + b#0
         to:join
right:   to:join
join:    t#2 = a#0 + b#0
```

For eligible operands in the same scope, the computation in `entry` dominates both later computations. If only `left` computes the sum, a path through `right` reaches `join` without executing it. Reusing `t#1` there would read an undefined value.

The duplicate-expression pass walks a pool of candidate assignments. It uses encounter order inside a block and the dominator relation with a scope check across blocks. Its candidate filters exclude constants, trivial expressions and expressions classified as volatile or load/store. This is a useful place to investigate expensive scans in large functions, since each eligible assignment can be compared with many earlier candidates.

When diagnosing a missed rewrite, inspect the operands' SSA versions first. Then compare the defining scope, dominators and memory attributes. Variable spelling alone cannot establish value identity.
"""),
    ("branches", "Conditions, constants and dead paths", """
## Replace a Boolean temporary with an edge

The early [[Pass2UnaryNotSimplification]] and the later [[Pass2ConditionalJumpSimplification]] expose conditions to branch rewriting. In the while example, the temporary `$0` only feeds a conditional jump. Once the comparison becomes part of that jump, the temporary can disappear.

[[Pass2ConditionalAndOrRewriting]] looks for a branch on a single-use condition variable with a defining assignment. It rewrites logical AND and OR into two tests and handles logical NOT by reversing the successors. The values used by the tests can already have definitions in the incoming graph. Inspect those definitions separately when reasoning about the order of effects.

```text
before          A tests x || y, true to T, false to F
after           A tests x, true to T, false to B
                B tests y, true to T, false to F
incoming to T   A and B now carry the former A input
incoming to F   B replaces A
```

Changing the two destinations alone would leave wrong phi inputs. The OR rewrite redirects the default destination's old predecessor and duplicates the original value at the conditional destination. It also transfers the loop unroll marker to the new exit test.

[[PassNAddBooleanCasts]] and [[PassNArrayElementAddressOfRewriting]] run before [[Pass2ConditionalJumpSequenceImprovement]]. If A branches to B and both A and B fall through to C, negating a supported comparison and exchanging the successors can put B on the fall-through path from A. The planner later orders the actual blocks.

## Discover constants before deleting code

| Stage | What to inspect |
|---|---|
| [[Pass2ConstantRValueConsolidation]] and [[Pass2ConstantIntrinsics]] | Constant expressions and special calls. For example, four constant arguments allow the `MAKELONG4` intrinsic to become a constant assignment. |
| [[Pass2ConstantIdentification]] and [[Pass2ConstantValues]] | Which definitions become constants and which uses can now refer to constant values. A symbolic constant can still depend on an address assigned later. |
| [[Pass2ConstantCallPointerIdentification]] | A call through a known procedure value can expose a direct target. This affects the graph used to discover reachable procedures. |
| [[Pass2ConstantIfs]] | A literal result or an interval argument can decide a test. Keep the taken destination, remove the conditional statement and repair phi inputs on the discarded edge. |
| [[Pass2ConstantStringConsolidation]] | Equal strings can share a definition. The pass looks for an existing root constant, uses a common scope when possible or creates a root definition for strings in different scopes. |

## Eliminate the path before eliminating its variables

Following range, index and zero simplifications, [[PassNEliminateUnusedConstructors]] runs first. [[Pass2EliminateUnusedBlocks]] then removes unreachable blocks and procedures, obsolete definitions and references from successor phi blocks. [[PassNEliminateUnusedVars]] runs in its SSA mode after that, followed by [[PassNEliminateEmptyProcedure]] and [[PassNEliminateEmptyStart]].

Suppose `if(false)` is the only way to reach block B. A later phi reads `B/x#1` or `C/x#2`. Removing B and its phi contribution can leave a one-input phi. The next sweep can then propagate `x#2` and discover further unused variables. Checking usage before dropping the edge would count references from obsolete paths.
"""),
    ("addressing", "Ranges, comparisons and indexed memory", """
## Resolve the end of an inclusive range

[[Pass2RangeResolving]] waits for constant endpoints. It evaluates them as enumerable literals, derives a direction, replaces the range's next-value placeholder with increment or decrement, and constructs the comparison value one step beyond the inclusive endpoint. At the type boundary the sentinel wraps.

| Unsigned byte range | Operation | Sentinel | Last values visited |
|---|---|---|---|
| `0..2` | increment | 3 | 0, 1, 2 |
| `5..3` | decrement | 2 | 5, 4, 3 |
| `253..255` | increment | 0 | 253, 254, 255 |
| `2..0` | decrement | 255 | 2, 1, 0 |

For pointer ranges the implementation uses `SymbolType.WORD` for the bounds, then casts the comparison value back to the pointer type. A future target with wider pointers would need this decision to follow its data layout. A leftover `RangeValue` is caught by [[Pass3AssertRValues]].

## Normalize a comparison when the constant allows it

[[Pass2ComparisonOptimization]] handles conditional jumps with a fixed-width integer operand and an integer constant. For constants strictly between 0 and 255 it rewrites `x > C` to `x >= C+1` and `x <= C` to `x < C+1`. Its guard is a specific numeric interval. It does not derive a separate limit for every signedness and width. When extending the pass, test the comparison at the signed boundary as well as at 0 and 255.

## Decide whether the index belongs in the dereference

[[Pass2InlineDerefIdx]] follows eligible simple pointer definitions. The useful shape is a pointer plus a **one-byte** index. A candidate pointer variable must have a suitable single definition. The pass excludes load/store pointer variables and limits the number of referring statements. [[Pass2DeInlineWordDerefIdx]] takes a wider index out of the dereference and makes the address computation explicit.

```text
byte offset       p = base + offset       v = *p
combined form     v = base[offset]
wide offset       p = base + wideOffset   v = *p
```

Here `offset` denotes a byte displacement in ICL. [[Pass1PointerSizeofFix]] has already scaled source-level element indices. A word array can have an element index that fits in a byte while the displacement requires two bytes. A wider temporary introduced after a wrapped multiplication cannot recover a lost high bit.

The [address calculation study](../manual/optimizations/fragment-program-scheduling.md) walks through the boundary at element 128 in a word array. Check the type **before** scaling, the resulting displacement type and the selected addressing mode separately. The later fragment generator uses index facts for instruction selection. That does not change the arithmetic already expressed in ICL.

The main list then runs [[PassNSimplifyConstantZero]] and [[PassNSimplifyExpressionWithZero]]. If an address collapses to a simpler expression, the next sweep can revisit the dereference and remove redundant temporaries.
"""),
    ("loops", "Loop heads and explicit unrolling", """
## Two transformations share a block copier

[[Unroller]] clones a set of blocks and applies a strategy for redirecting incoming and internal edges. The choice of set and strategy distinguishes an entry test from an explicitly unrolled loop.

| | Constant loop head | Requested loop unrolling |
|---|---|---|
| Trigger | Experimental `-Oloophead`, off by default | A conditional marked for unrolling, for example by `inline for` |
| Copied region | Only the header | The selected natural loop |
| Entry from outside | Goes to the copy | Goes to the original |
| Back edge | Returns to the original header | Leads to the copied remainder |
| Timing | End of the ordinary optimization list | Dedicated phase between normal optimization and late constant inlining |

## Specialize the entry

[[Pass2LoopHeadConstantIdentification]] looks for a loop header with a phi block and a conditional successor. It rejects a condition containing a pointer dereference or volatile variable. For every variable used in the test it looks for a phi input from outside the loop whose constant can be evaluated as a literal. This is a candidate selection rule. Later constant evaluation decides which edges actually disappear.

In [loophead-trivial-1.c](../compiler/src/test/kc/compiler/loops/variants/loophead-trivial-1.c) the first test is `0 < 40`. A separate entry copy lets constant folding decide that test. Later visits to the original header still depend on the increment. Compare the graphs with `-Oloophead` and `-Onoloophead` using `-voptimize`.

## Peel a requested loop one iteration at a time

[[Pass2LoopUnroll]] finds marked jumps whose conditional or default successor leaves a containing natural loop. It chooses the candidate with the fewest blocks, breaking ties by encounter order. The original handles the first iteration. Internal transitions back to the head enter the copied remainder. The original marked tests lose `declaredUnroll` and acquire `wasUnrolled`.

The driver reruns the ordinary optimizer. [[Pass2LoopUnrollAssertComplete]] rejects any surviving conditional marked `wasUnrolled` because that peeled test had to collapse to a constant. [[PassNBlockSequencePlanner]] orders the graph before the next iteration. Each try starts with numbering and invalidation of the reference, closure, statement, dominator and loop analyses.

## Hand trace and regression checks

In [unroll-for-min.c](../compiler/src/test/kc/compiler/optimization/unroll-for-min.c), `inline for(char i : 0..2)` stores `'a'` into `SCREEN[i]`. The range increments toward the sentinel 3. Successive peels expose constant indices 0, 1 and 2. Once the exit test folds, there is no further store. The runtime case in [RuntimeProgramsD](../compiler/src/test/java/kickc/test/RuntimeProgramsD.java) expects `aaa` on screen.

Use the [nested screen fill](../compiler/src/test/kc/compiler/optimization/unroll-screenfill-for-double.c) to exercise more than one candidate. The negative case `testUnrollInfinite` in [TestCompilerFailurePrograms](../compiler/src/test/java/kickc/test/TestCompilerFailurePrograms.java) checks the diagnostic when the test cannot be resolved.
"""),
    ("arithmetic", "Late arithmetic and number finalization", """
## Rewrite operations after constant discovery

`pass2InlineConstants` starts with statement numbering and invalidates references and successor information. It runs the following transformations before the full ordinary list. The **combined** list repeats until stable.

| Step | Purpose |
|---|---|
| [[Pass2NopCastInlining]] | Inline eligible representation-preserving casts, such as a byte reinterpreted with different signedness. Check the type at each subsequent use. |
| [[Pass2MultiplyToShiftRewriting]] | Handle identity multiplication and division, powers of two and shift/add decompositions for constant multipliers. |
| [[Pass2ModuloToAndRewriting]] | For a power-of-two constant divisor, replace modulo by a mask. |
| [[Pass2ConstantInlining]] | Replace eligible constant references throughout statements and the symbol table. It treats intermediate constants, versioned constants with siblings and referenced constants differently. |
| [[Pass2ConstantAdditionElimination]] and [[Pass2ConstantSimplification]] | Combine constant contributions and simplify the resulting expressions. |

## Hand trace for unsigned arithmetic

These are illustrative rewrites. The actual temporaries inherit types from the operands.

```text
x * 1      -> x
x * 8      -> x << 3
x * 10     -> t = x << 2, u = t + x, result = u << 1
x / 4      -> x >> 2
x % 8      -> x & 7
```

For 10, the binary digits are `1010`. Starting with `x`, shift two places to get `4*x`, add the original value to get `5*x`, then shift once. An intermediate may wrap according to its width. Test a boundary input when changing the type inference here. The unsigned examples also avoid assuming that right shift or masking implements every signed division or remainder rule for negative operands.

Constant folding and runtime operator support are separate questions. [const-mult-div.c](../compiler/src/test/kc/compiler/constants/const-mult-div.c) uses `6*(14/3) + 22%3`. Integer arithmetic gives 25 at compile time. [multiply-3.c](../compiler/src/test/kc/compiler/arithmetic/multiply-3.c) instead calls an explicit helper that computes variable products with shifts and addition.

## The last sweep

`pass2FinalizeAllNumbers` prefixes the ordinary list with [[PassNFinalizeNumberTypeConversions]] in its forced mode. A concrete type can enable new simplifications, which explains the final fixed point. Pass 3 checks the remaining assignment, phi and conditional operands and diagnoses unsupported runtime multiplication, division or modulo assignments.

This boundary matters for a future target with hardware multiplication. Today the shared pipeline makes arithmetic choices before machine instruction selection. Retaining those operations for a different backend would require changing both these rewrites and the Pass 3 acceptance rules.
"""),
]
