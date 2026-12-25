intro = """
[[Program]] calls its internal representation the **Intermediate Compiler Language** (ICL). A compilation starts with a sequence per procedure, then moves to control-flow graphs with SSA values. The same program also owns settings, cached analyses and generated assembly. Each consumer needs a different part of that state.

## Where the information lives

| Question | Starting point | Distinction |
| --- | --- | --- |
| What does a name denote? | [[ProgramScope]], [[Scope]], [[Variable]], [[Procedure]] | Definitions own type, linkage, storage and other declaration properties. |
| Which definition is used here? | [[VariableRef]], [[LabelRef]], [[ProcedureRef]] | References connect values, symbols and graph nodes through scoped identities. |
| What is the shape of the computation? | [[ProcedureCompilation]], [[StatementSequence]], [[ControlFlowGraph]] | A sequence precedes the block graph. The program can also expose a graph across procedures. |
| Where can execution go? | [[ControlFlowBlock]], [[Graph]] | Default, conditional and call successors are distinct. Predecessors determine phi inputs. |
| Which expressions are legal? | [[LValue]], [[RValue]], [[Operator]], [[SymbolTypeInference]] | Address expressions, constants and indirect accesses need more information than their printed names. |
| What must survive? | [[LiveRangeVariables]], [[LiveRangeVariablesEffective]] | Effective liveness adds context for calls and aliases. The selected physical location comes later. |
| Which instructions implement it? | [[AsmChunk]], [[AsmProgram]] | Chunks can refer back to ICL statements. Startup, data and labels need no one-to-one mapping. |

## Three ways to observe a statement

1. Read the typed statement and look up its symbols in the program scope. This is the optimizer's input.
2. Follow the [compiler trace](trace.html). The printer includes statement indices when present. Its details depend on the compilation phase and log switches.
3. Inspect the intermediate assembler with `-Si`. The compiler can interleave the ICL text and selected fragment names with instructions. Linking later combines sections from objects.

The fragment generator also has [[MicroOp]] sequences. These describe local machine effects inside an instruction choice. See the [interactive fragment search](fragment-generator.html#walkthrough) for the distinction between an ICL assignment and one candidate sequence.
"""

chapters = [
("values", "Values, memory and graph invariants", """
A scalar SSA definition gives a value a unique identity. A store through a pointer changes memory. Both can occur in an assignment, so the destination determines what a transformation must preserve.

## Read the operands

[[StatementAssignment]] stores a destination, an optional first operand, an optional operator and a second operand. A plain copy uses the second operand. A unary operation has an operator and the second operand. Binary operations use both operands. A transformation that checks only the first operand silently misses copies and unary operations.

| Printed form | Meaning for an analysis |
| --- | --- |
| `x#2 = y#1` | An explicit value transfer. Sharing storage depends on overlapping lives and other constraints. |
| `x#3 = ++ x#2` | The increment defines a new value. The source and result can share a register when their uses permit it. |
| `SCREEN[x#2] = x#2` | The expression uses the base, index and byte. It changes memory even if there is no later scalar use. |
| `v#3 = phi(left/v#1, right/v#2)` | Select one value according to the incoming edge. The two inputs are used on different edges. |

The examples abbreviate scope names. [[VariableBuilder]] decides which declarations use the SSA model and which require explicit storage. [[Pass2AssertSingleAssignment]] treats load/store variables separately. Volatile accesses, address-taken storage, externally bound locations, calls and assembly all affect what can safely be eliminated or reordered.

## The edge is part of the operation

A [[StatementPhiBlock]] groups multiple definitions at block entry. Each definition pairs predecessor labels with incoming values. For a swap, both assignments must see the old incoming values. Emitting them in list order can overwrite the second source. [Pass 3](pass3.html) prepares copies and [Pass 4](pass4.html) emits transitions after locations are known.

A block edit therefore has several parts. Change the successor edges, update the matching phi labels and values, then refresh affected indices and analyses. [[Pass2AssertPhiPredecessors]] checks incoming labels against predecessors. Its scope is narrower than a proof that every definition dominates every use. The [Pass 2](pass2.html) assertions also check symbols, types, assignments and permitted statement forms.

## State that can go stale

[[ProgramValueIterator]] exposes values to rewrites. A replacement can change references even when the number of statements stays constant. A branch rewrite can change dominance, reachability and phi inputs. A moved or inserted statement can invalidate index-based lookups. The clear and rebuild calls in [[Compiler]] show which derived data later passes request. When investigating a miscompile, compare the earliest graph with a broken value or edge before investigating register choices.
"""),
("boundary", "What a linkable ICL object would need", """
The existing compiler writes assembly-bearing JSON objects. The [LTO design](../manual/optimizations/lto_linker.md) describes a future SSA snapshot. The comparison here separates that proposal from observable compiler behavior.

## Why the trace loses information

[[Program]] iterates over procedure graphs in `prettyControlFlowGraph()`. [[ControlFlowBlock]] prints a scope, predecessor labels, the statements and a default destination. [[StatementPhiBlock]] prints grouped values as lines with predecessor/value pairs. Some source and liveness details depend on logging settings.

For example, [[StatementAssignment]] compares `initialAssignment` in `equals` but leaves it out of the expression returned by `toString`. The initial symbol table and final graph can also refer to different optimization stages. Concatenating these dumps would leave a reader guessing which symbols survived. The compiler currently has no reader that reconstructs a full module from the log.

## Two possible boundaries

| Goal | Boundary to investigate | Implications |
| --- | --- | --- |
| Resume allocation on a compatible target | End of Pass 3, as proposed in the LTO document | Phi lifting, storage decisions and call lowering have already occurred. After merging, rebuild indices, call edges and affected liveness before assigning registers. |
| Optimize calls across module boundaries | Retain typed calls and declaration semantics before target-specific lowering | The current Pass 1 already inlines procedures, lowers calls, scales pointers and unwinds structures. Choosing this earlier boundary would require splitting existing transformations. |

## What survives a merge

A future writer would need versioned module and symbol identities, exports and imports, types, data layout and calling conventions, global initializers, complete control flow, edge-specific phi values, operands, side effects, address constraints, resources and diagnostic origins. Locally scoped names from different modules must remain distinct. Identically named externs need compatible declarations. Recheck call, interrupt and recursion assumptions once definitions are visible.

The existing [linker](link.html) and its ABI records provide a concrete compatibility boundary for precompiled libraries. A portable optimizer would also need to preserve the distinction between a required storage address and an allocator preference. Code that has already evaluated `sizeof`, selected platform defines, embedded assembler or assumed a pointer width cannot be freely retargeted.

## What a new CPU would change

The current [fragment implementation](../manual/optimizations/fragment-retention.md) models 65xx registers, flags, zero-page scratch, stack operations and byte order. [[CpuTarget]] lowers a selected sequence. Swapping the printer alone would leave the instruction legality rules and allocator assumptions unchanged. A future Z80 or 68000 backend would need its own register classes, instruction effects, data layout, ABI and validation. Those compiler backends and the proposed SSA object reader are outside the current pipeline.
""")]
