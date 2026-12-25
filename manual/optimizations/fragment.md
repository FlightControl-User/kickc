# Fragment Generator — Pure-Primitive Graph A*

For a walkthrough of the current implementation, open the [fragment generator design guide](../../design/fragment-generator.html).
It traces a signature through search and lowering, shows how the generator handles overlapping operands, and links each decision to code and tests.
The [fragment principles](#frag-principle-five-rules) separate generated value operations from hand-maintained calling conventions and interrupts.

> Last updated 2026-12-23

---

## What changed in this revision

The pure-primitive A* graph synthesizes value operations. The target supplies its calling conventions and interrupt frames in assembly.
Historical progress notes and per-turn status logs belong in git history, not in
this spec. The staged section below records only closed architectural milestones
and remaining work.

**Removed sections** (and the concepts they described, retired unless noted):

| Removed | Reason |
|---|---|
| `[FRAG-SEMANTIC-ACCESS]` / `[FRAG-SEMANTIC-EXPR]` | Operand decoding is not a separate layer; it is part of the goal-builder visitor. |
| `[FRAG-MIGRATION]` (MicroOp/Addr/MicroOps unification table) | Legacy types are deleted, not migrated. |
| `[FRAG-PHASES]` (Phase 1–10 status grid) | Status tracked in git history, not in the spec. |
| "Current implementation note" / "Indexed/deref migration note" / "Compatibility seams" | The dual reality those described no longer exists. |
| "Ops-layer return contract" | Replaced by the stricter **no-templates rule** in `[FRAG-PRODUCERS]`. |
| `EncodedBindingSpec` / `@idx-*` / `@deref-*` / `@byte-off:` string-encoded bindings | Replaced by typed `MemKey`; any remaining adapters are migration debt to delete. |
| String-encoded `*Preamble` fused edges (parallel codepath, bypassed the producer table) | Replaced by **typed macro-edges** that live inside the producer table and carry typed `MicroOp` lists — see `[FRAG-PRINCIPLE]` rule 1. |
| Legacy regex synthesis | Retired. Exact overrides and typed generation select templates. |
| `MicroOpSequence`, `AsmFragmentSequencePatterns`, `AsmFragmentSequencePlan`, `AsmFragmentGraphDirectGoals`, `AsmFragmentGeneratorLocation`, `AsmFragmentGeneratorAluOp` | Folded into `MicroOps` / typed `Addr` / `FragmentGoal`. |
| All `build*Sequence` helpers (~18 in `AsmFragmentTableGenerator`) | Each pre-baked sequence is now a `ValueSlot` sub-term resolved by A*. |
| Hardcoded scratch ZP literals in generation code | The solver tracks `MemKey.Scratch(slot)`. Each fragment instance binds its slots to relocatable zero-page symbols. |
| Legacy `Addr` variants `Acc`, `AbsIdxX`, `AbsIdxY`, `ZpIndY`, `ZpIndYLit`, `ImmStr` | Superseded by parameterized `Reg`, `AbsIdx`, `ZpIndIdx`, `Imm`; remaining callsites are deleted in Stage 10. |

### Stage 1–7 summary

| Stage | Summary | Important removals / milestones |
|---|---|---|
| 1 | Typed `MemKey` replaced string-keyed memory access. | `SCRATCH_*` string constants, `@byte-off:` decoding, legacy `Map<String, ValueSlot>` access |
| 2 | `ValueSlot` became expressive enough for constants, word composition, compare, and branch goals. | `DerefLoad` folded into `IndexedLoad(ptr, Const(0))` |
| 3 | `ValueProducerTable` became the single dispatch point for goal-driven production. | ad hoc pattern branching moved behind producer kinds and requests |
| 4 | Macro-edges replaced string-templated preambles and parallel codepaths. | `*Preamble`, `EncodedBindingSpec`, many `build*Sequence` helpers |
| 5 | A* got an admissible heuristic and dominance pruning. | `goalProgress`, `GoalAnalysis` flags, and other per-pattern search hacks |
| 6 | Scratch allocation, layout, and lowering were repaired end-to-end. | `BuildZpPtrAt`, `ZpIndYLit`, `fromSequence*`, hardcoded `$ff/$fe/$fd`, static graph scratch constants |
| 7 | Final template construction and synthesizer entry-point routing were reduced to one standard lowerer API. | `AsmFragmentSequencePlan`, `.toTemplate()` call sites, scattered synthesis-package `new AsmFragmentTemplate(...)` construction, non-standard lowerer overloads |

---

## [FRAG-SCOPE] Scope

This document covers fragment **generation** end-to-end:

```
signature string + cpu + policy  →  optimal ASM body (AsmFragmentTemplate)
```

It does **not** cover the upstream KickC IR analysis that *chooses* which
signature to use (SSA, register allocation, signature selection). Those
callers continue to invoke the same external entry point
(`AsmFragmentTemplateSynthesizer.synthesize(signature, cpu)`) and are not
affected by anything described here.

The **fragment signature string remains the compiler-facing contract**. It is
not being replaced. Parsing the string into a typed fragment-signature AST also
remains an integral compiler operation. `AsmFragmentTemplateSynthesizer` stays
as the public façade that accepts the string, performs parsing, applies cache
policy, and returns the final `AsmFragmentTemplate`; what changes over
time is the implementation *behind* that façade, not the façade itself.

| Concern | Owner |
|---|---|
| Which signature to use | KickC IR passes (out of scope) |
| Calling convention, bank transitions and interrupt entry and exit | Hand-maintained target and CPU assembly fragments |
| Value operations and addressing, including stack object transfers | Fragment generator (this document) |

### Contract

```
generate(signature: String, cpu: CpuTarget, policy: FragmentGraphPolicy) -> AsmFragmentTemplate
```

### Solve standard for generated fragments

Every fragment synthesis solve in this subsystem must follow exactly this chain:

```
FragmentGoal (required) -> FragmentAStarSolver.solve(goal) ->
AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu)
```

Hard requirements:

1. **No goal, no solve.** If a `FragmentGoal` cannot be built for the shape, edge
   search must fail immediately. Passing `null` into edge search is forbidden.
2. **No fallback route.** There is no fallback ASM body, no fallback `MicroOps`,
   and no alternate template-emission path when goal construction fails.
3. **One final lowering boundary.** Final `AsmFragmentTemplate` construction is
   done only by `AsmFragmentSolutionLowerer` from solved graph output.

No fallback logic is part of the current architecture. If the A* solver cannot
find a path, it is a hard compile error. Any compatibility route that keeps a
fallback ASM body, fallback `MicroOps`, parity wrapper, or alternate template
path alive is an architectural defect and must be removed rather than
preserved.

### [FRAG-COMPLETENESS] Completeness goal

Reproduce the semantics of every value-operation fragment in the checked-in
corpus and cover legal storage combinations beyond the corpus. Keep the
reference files for regression testing. A failed solve remains a compilation
error. Never substitute reference assembly for a missing value producer.

Calling conventions and IRQ handlers are permanent compiler inputs, excluded
from this migration. Validate the selected assembly and its observable effects
with `TestCallingConventionRules`. See rule 5 in `[FRAG-PRINCIPLE]`.

This goal drives the test strategy in `[FRAG-VALIDATION]` and the
incremental work tracked in `[FRAG-ACTIONLIST]`.

---

## [FRAG-PURPOSE] Purpose and operating promises

The target end state fragment generator is **not** a library of handwritten
instruction recipes. Its job is to take one fragment signature and, for that
specific signature, derive exactly the goal, ingredients, and solved path needed
to produce the final ASM.

The architecture therefore makes the following operating promises:

1. **Solved, not scripted.** Fragment implementations are not defined as fixed
   hard-coded sequences. A signature is parsed into typed goal structure; the
   producer layer emits the `FragmentEdge` ingredients that can satisfy the
   currently-unsatisfied goal terms; A* composes the cheapest valid path.

2. **Selective, not exhaustive.** For a given signature, the generator emits
   only the producer kinds and candidate edges demanded by the goal's current
   unsatisfied sub-terms. It does **not** globally enumerate every load/store/
   ALU/deref/branch trick it knows. The solve is signature-specific and
   demand-driven.

3. **One central machine vocabulary.** All instruction-level building blocks
   live in one central typed `MicroOp` hierarchy. That vocabulary is the sole
   machine-language substrate for graph edges and lowering. The names in the
   semantic layer (`ValueSlot` / fragment-syntax shapes such as `Result`,
   `IndexedLoad`, `CompareResult`, `BranchTaken`) are intentionally aligned
   with the central machine vocabulary (`Load`, `Store`, `Adc`, `Cmp`,
   `Branch`, …): the former says *what* must become true, the latter says *how*
   a CPU instruction makes it true.

4. **Explainable per signature.** For any solved fragment, the generator should
   be able to describe: the target `FragmentGoal`; the unsatisfied sub-terms
   that drove emission; the producer families that were relevant; the candidate
   `FragmentEdge`s and `MicroOp`s actually emitted; the winning A* path; and the
   final lowered ASM.

5. **Policy-sensitive outcomes.** The same semantic goal may yield different
   valid fragments under different `FragmentGraphPolicy` settings. Policy does
   not change the meaning of the goal; it changes which candidate path is
   optimal.

These are not secondary documentation goals. They are part of the architectural
definition: a fragment solve must be **goal-derived, selective, typed,
explainable, and policy-aware**.

---

## [FRAG-PRINCIPLE] Five rules

These rules operate within KickC's C indexing contract. Use lean native addressing.
For each byte-indexed access the caller guarantees that the byte offset plus
the full extent is at most 256. A three-byte struct has a maximum byte-indexed
element number of 84. Use a word index before scaling for element 85 and above.
An effective address may cross a hardware page. Avoid runtime bounds checks
and address widening solely to handle an out-of-range byte offset. Keep required
carry propagation for word operations and respect aliasing and register constraints.
An indexed C object's symbolic byte size is positive. Literal zero transfers need
no code and a runtime count of zero still skips the transfer.
See the [indexed copy example](../../design/fragment-generator.html#byte-index-contract).

**Word boundaries.** The programmer keeps source and destination accesses on
word boundaries. Two words may be the same word or occupy disjoint storage.
They never share just one byte. A word copy can therefore load and store the
low byte, then load and store the high byte, even through a pointer. No stack
save is needed for this case. See the [word copy example](../../design/fragment-generator.html#word-boundaries).

Rules 1–4 govern synthesized operations. Rule 5 defines which operations the target supplies.

1. **Atomic by default, fused only when semantically indivisible.** A
   `FragmentEdge` carries one MicroOp instruction by default. It must carry a
   **macro-edge** — a fixed typed `MicroOp` list — only when the producer
   that emits it can prove that *every* minimum-cost A* path containing
   any one of its instructions also contains all of them. Keep instruction
   sequences typed and preserve the expression tree. See
   `[FRAG-PRODUCERS]` for the macro-edge inventory.

   Macro-edges exist because pure atomic-only enumeration explodes the
   state space on complex fragments (multi-byte ALU, pointer-deref copies,
   nested derefs). When fusing instructions cannot change which path A*
   picks, splitting them only pays CPU cost for zero solution-quality
   gain. Macro-edges shrink the search frontier by orders of magnitude
   and tighten the heuristic at the same time.

2. **Backward-chained, goal-directed enumeration.** Edges are not enumerated
   "outward from the current state". They are enumerated **backward from the
   unsatisfied sub-terms in the goal** via a single `ValueProducerTable`
   keyed on `ValueSlot` variant. Each producer rule emits the primitive
   *or macro* edges that can produce one sub-term, and declares the
   prerequisite sub-terms it needs. Prerequisites become new sub-goals;
   composition handles itself. **The producer table is the only place
   patterns live.** For a given signature, this means the generator emits only
   the ingredients needed by the current unsatisfied goal terms — not the full
   universe of fragment patterns it happens to know.

3. **Search bounded by admissible heuristic + value-superset dominance.**
   The frontier is kept small by an admissible heuristic
   (`h = Σ minCostToProduce(unsatisfied subterm)` — computed over both
   primitive and macro edges, so the heuristic stays tight) and by
   **dominance pruning**: a candidate state `Y` is discarded whenever some
   already-known state `X` has `X.registers ⊇ Y.registers`,
   `X.memSlots ⊇ Y.memSlots`, `X.carry == Y.carry`, and
   `cost(X) ≤ cost(Y)`. Dominance is what makes the graph scale to *any*
   signature; macro-edges are what keep the constant factor reasonable.

4. **Solver-result lowering is centralized, generic, and final.** The A*
   solver returns a `FragmentSolution` path structure, not a template.
   Exactly one coordinator may turn that solved path into an
   `AsmFragmentTemplate`: `AsmFragmentSolutionLowerer`. The **standard public
   lowering API** for solved paths is therefore:

   ```
   AsmFragmentTemplate lower(String signature, FragmentSolution solution, CpuTarget targetCpu)
   ```

   The solve-side standard is equally strict:

   ```
   FragmentSolution solve(FragmentGoal goal)
   ```

   `goal == null` is invalid input and must fail immediately (no edge-search
   fallback, no alternate synthesis path).

   All other lowerer entry points (`MicroOps`, `prefixBody + MicroOps`, direct
   `template(...)` construction, or pre-lowered ASM strings) are forbidden and
   must be deleted. The lowerer must be
   generic over the solver result structure (`FragmentSolution`,
   `ScratchLayout`, `CpuTarget`) and must not reintroduce generator-specific
   template building, ad hoc `build*Sequence` helpers, or alternate lowering
   paths. If a shape needs special handling, that belongs in the producer table
   or the macro-edge inventory; the coordinator only assembles the final
   template from the solved graph result.

5. **Keep calling conventions and interrupt frames in hand-maintained assembly.**
   The machine, ROM revision and memory map determine the RAM and ROM bank
   registers, IRQ vector and handler addresses. A CPU type alone cannot
   determine those choices. Keep entry and exit code, register saves and
   restores, and all code before and after the call together with the
   corresponding ABI. Maintain separate near, close and far frames for each
   supported convention and bank area in `compiler/src/main/fragment/`. Target and CPU
   overrides take precedence. An unknown handler or unsupported call must
   fail compilation. Never guess a ROM address or substitute a near call.

   Select the assembly by the requested ABI before attempting value synthesis.
   Keep the machine addresses and frame instructions out of Java and the
   producer table. Reusable value rules may compute an indirect callee address
   or transfer a sized object on the stack. The selected assembly owns the
   control transfer, bank changes, IRQ dispatch and return protocol. Verify
   both sides of each frame, including register preservation and stack balance.

   Maven packages the default frames from the CPU feature directories in the
   compiler JAR. Run `mvn -pl :KickC-Compiler -am process-resources` after editing assembly when using
   an existing classes directory. A release can select a local frame without
   rebuilding by listing it in `overrides.txt` under the fragment root. Each
   row names the platform, CPU and either `feature/signature.asm` or
   `platform/feature/signature.asm`. Two platforms can supply the same
   signature on the same CPU.

   ```text
   c64 mos6502 c64/mos6502-common/call_phi_near.asm
   vic20 mos6502 vic20/mos6502-common/call_phi_near.asm
   ```

A direct corollary of rules 1–4 for generated value operations follows.

> **No function in the generation pipeline returns `AsmFragmentTemplate`,
> `MicroOps`, or any `Sequence` type — except the single solution-lowering
> coordinator `AsmFragmentSolutionLowerer`, and its standard API accepts only a
> solved `FragmentSolution`. The template builder is a pure lowering boundary
> from solved A* output to final ASM, not a second search engine or a
> per-generator formatter.**

Macro-edges are not an exception to this corollary. A macro-edge is a typed
`List<MicroOp>` carried *inside* a single `FragmentEdge` value emitted by a
producer; it is not a return type of any helper. If you find yourself
wanting to write a `build*Sequence` helper that returns instructions to a
caller, you are violating rule 1. The correct response is either to add a
new `ValueSlot` variant + producer rule, or to add a macro-edge entry to an
existing producer with a written invariance argument.

---

## [FRAG-PIPELINE] Pipeline

```
Signature string
    │
    ▼
AsmFragmentSignatureExpr            parse signature text → typed AST
    │
    ▼
Goal-builder visitor                 AST → exact FragmentGoal
                                     (start MachineState + goal MachineState
                                      + bindings + cpu; signature addressing
                                      requirements preserved in ValueSlot form)
    │
    ▼
FragmentEdgeProvider.outgoing        backward-chained enumeration:
                                     for each unsatisfied goal subterm,
                                     dispatch through ValueProducerTable
                                     to obtain primitive edges
    │
    ▼
FragmentAStarSolver                  A* search:
                                       nodes  = MachineState
                                       edges  = FragmentEdge
                                                (1 primitive MicroOp,
                                                 or 1 typed macro-edge —
                                                 see [FRAG-PRINCIPLE] rule 1)
                                       h(s)   = Σ minCostToProduce(subterm)
                                       prune  = value-superset dominance
    │
    ▼
FragmentSolution                     optimal path: List<FragmentEdge>
                                     (each edge carries 1 typed MicroOp
                                      or 1 typed macro-edge;
                                      ZpScratch(slot) addresses unresolved)
    │
    ▼
ScratchLayout.symbolic()             collect the winning path's slots by index
                                     and give them dense names {s1}, {s2}, …
    │
    ▼
AsmFragmentSolutionLowerer           lower MicroOps via CpuTarget.lowerAll()
                                     and retain symbolic scratch operands
    │
    ▼
AsmFragmentTemplate                  cacheable body and slot widths
    │
    ▼
FragmentScratchAllocation.bind()     choose relocatable zero-page storage
                                     at the statement for this instance
```

---

## [FRAG-GOAL] How a `FragmentGoal` is described

A `FragmentGoal` is a **typed partial end-state specification**, not an
instruction sequence. Conceptually it contains:

```
FragmentGoal {
    startState : MachineState       // typically MachineState.empty()
    goalState  : MachineState       // only the required final constraints set
    bindings   : signature bindings // m1, z1, c1, ...
    cpu        : CpuTarget
}
```

The goal is exact about the **result** and intentionally silent about the
**implementation**.

- It is exact about **which registers, memory slots, carry/flags, and branch
  outcomes matter**.
- It is exact about the **semantic value** each constrained location must hold.
- It is exact about the **signature-implied addressing requirements** encoded by
  bindings and syntax (`m1` vs `z1` vs `c1`, direct vs deref vs deref-index,
  X vs Y index, nested pointer structure, width, and signedness).
- It leaves all unconstrained locations as `Unknown`.
- It does **not** prescribe instruction order, temporary registers, scratch
  layout, or staging strategy. Those are solver decisions.

The AST visitor is therefore the place where a signature's required semantic
shape is fixed. The visitor must preserve the exact addressing class encoded by
the signature; the solver may optimize the legal realization of that shape, but
it must not reinterpret or weaken the signature's meaning.

Examples of goal constraints:

- `A = Result(PLUS, Binding("x"), Binding("y"))`
- `MemKey.Binding("m1") = Binding("x")`
- `MemKey.BindingOff("m1", 1) = ByteOf(v, 1)`
- `flags = CompareResult(op, l, r, signed)`
- `control-flow = BranchTaken(cond)`

This is why the goal is both the **target** and the **search agenda**. The
generator compares `state` to `goal`, extracts the unsatisfied sub-terms, and
asks the `ValueProducerTable` only for producers relevant to those sub-terms.
Those producers emit the candidate `FragmentEdge` ingredients that A* may use.

For any given signature, the generator should therefore be able to explain:

1. the target `FragmentGoal`
2. the currently-unsatisfied sub-terms
3. the producer categories that became relevant
4. the candidate `FragmentEdge`s and typed `MicroOp`s emitted from them
5. the winning `FragmentSolution` path
6. the symbolic assembly template and, for a bound instance, its scratch placement

That explainability requirement is architectural, not just diagnostic: if a
shape can only be described as "we ran some hard-coded sequence helper", then it
has not yet reached the target end state described in this document.

---

## [FRAG-GRAPH] Graph model

The fragment-generation problem is a directed weighted graph.

- **Node** = `MachineState` — immutable CPU state snapshot
- **Edge** = `FragmentEdge` — one *or more* CPU instructions, but always
  semantically indivisible (see `[FRAG-PRINCIPLE]` rule 1). Most edges are
  one `MicroOp`; macro-edges carry a typed `List<MicroOp>` whose contents
  are provably co-occurring on every minimum-cost path.

A* finds the minimum-cost path from the start node to any node that
satisfies the goal node.

### MachineState

```
MachineState {
    registers : Map<ResourceNode, ValueSlot>     // A, X, Y, Z, B
    memSlots  : Map<MemKey, ValueSlot>           // typed memory keys
    carry     : CarryState                       // SET | CLEAR | UNKNOWN
}
```

- **Start node** = `MachineState.empty()` — all UNKNOWN.
- **Goal node** = only constrained slots set; everything else UNKNOWN.
- **`satisfies(goal)`** = true when every non-UNKNOWN goal constraint is met.

### MemKey (sealed)

```
sealed MemKey =
    Binding(String name)              // named operand binding (m1, z1, c1, …)
  | BindingOff(String name, int n)    // byte n of a multi-byte binding
  | Scratch(ScratchSlot slot)         // abstract ZP scratch handle
  | ScratchOff(ScratchSlot slot, int n)
```

`MemKey` replaces the previous `Map<String, ValueSlot>` with its in-band
string-encoded prefixes (`@byte-off:`, `@idx-zp-x:`, `@deref-mem:`, …).
There is no string encoding anywhere in `MachineState` or `FragmentGoal`.

### FragmentEdge

```
FragmentEdge {
    precondition : Predicate<MachineState>           // guard
    transition   : Function<MachineState, MachineState>
    ops          : List<MicroOp>                     // 1 op (primitive edge)
                                                     // OR a typed macro-edge
                                                     // (provably indivisible)
    bytes        : int                               // primary cost
    cycles       : double                            // secondary cost
    clobber      : CpuClobber
    zpAccesses   : int                               // policy weighting
    absAccesses  : int                               // policy weighting
}
```

`zpAccesses` and `absAccesses` are computed at edge construction by
inspecting the `MicroOp`'s `Addr`. Register-only ops (`Transfer`, `Clc`,
`Sec`, `Inc(Reg(X))`, …) contribute 0 to both.

### FragmentAStarSolver

- **Priority order:** `f = bytes + h(state)` ASC, tiebreak `cycles` ASC,
  final tiebreak FIFO insertion order (preserves canonical A-first output
  when costs are equal).
- **Closed set:** keyed on `MachineState`; entry stores best `(bytes, cycles)`.
- **Dominance pruning:** beyond the closed-set check, prune a candidate `Y`
  whenever some known `X ⊇ Y` at `cost(X) ≤ cost(Y)`. Implemented with a
  coarse register-signature index over `bestCosts`.
- **No solution = hard compile error.** No fallback path exists.

---

## [FRAG-VALUESLOT] Sub-term grammar

`ValueSlot` is the value held by a register or `MemKey`. Its variants are
the **vocabulary of goals**; everything the generator can express, it
expresses through these.

```
sealed ValueSlot =
    Unknown                               // wildcard (matches anything in goal)
  | Binding(String name)                  // value of a named operand
  | Const(int value)                      // known integer constant
  | Result(AluOp op, ValueSlot l, ValueSlot r)   // ALU result
  | Shifted(ShiftOp op, int count, ValueSlot v)  // count applications of shift
  | ShiftedBy(ShiftOp op, ValueSlot count, ValueSlot v)  // runtime-counted shift
  | IndexedLoad(ValueSlot ptr, ValueSlot idx)    // *(ptr + idx)
  | ByteOf(ValueSlot v, int byteIndex)           // byte n of a wider value
  | WordValue(ValueSlot lo, ValueSlot hi)        // composed multi-byte value
  | SignExtend(ValueSlot operand)                // 0x00/0xff fill from sign bit
  | CompareResult(CmpOp op, ValueSlot l, ValueSlot r, boolean signed)
  | BranchTaken(BranchCond cond)                 // first-class jump goal
  | StoredIndexed(ValueSlot ptr, ValueSlot idx, ValueSlot value)
  | StoredIndexedWide(ValueSlot ptr, ValueSlot idx, List<ValueSlot> values)
  | CopiedMemory(ValueSlot dstPtr, ValueSlot dstIdx,
                  ValueSlot srcPtr, ValueSlot srcIdx, ValueSlot count)
```

Notes:

- **`DerefLoad` is folded into `IndexedLoad(ptr, Const(0))`** — there is no
  separate variant; the producer for `IndexedLoad` already handles the case.
- `WordValue` lets multi-byte assignment, byte-extraction, and pointer
  composition all share one composable shape.
- `CompareResult` + `BranchTaken` make conditional jumps and signed/unsigned
  comparisons first-class A* goals — the previous `build*CompareSequence`
  helpers (~10 of them) collapse into producers for these two variants.
- `SignExtend` models the 0x00/0xff fill byte derived from a source byte's
  sign bit, used for signed widening assignments (e.g. byte → word).
- `ShiftedBy` models runtime-counted shifts where the count is a `ValueSlot`
  rather than a compile-time literal (e.g. `vbuaa=vbuaa_rol_vbuyy`).
- `StoredIndexed` records that a byte value was written to `*(ptr + idx)`;
  used as a goal effect for indexed-deref store fragments.
- `StoredIndexedWide` records that consecutive bytes were written starting
  at `*(ptr + idx)`; used for wide indexed-deref store fragments.
- `CopiedMemory` records that `count` bytes were copied between two
  indexed addresses; used for `memcpy`-style fragment goals.

`ValueSlot.matches(goal)` is structural: an `Unknown` goal matches anything;
all other variants match by recursive equality of components.

`ValueSlot` and `MicroOp` are complementary, not equivalent:

- `ValueSlot` = semantic goal/state vocabulary (`what` must be true)
- `MicroOp`   = machine-instruction vocabulary (`how` the CPU makes it true)

This distinction is architectural. Visitors and goal builders work in
`ValueSlot`/`FragmentGoal`; producers emit `MicroOp` payloads only after the
goal frontier has been derived.

---

## [FRAG-PRODUCERS] ValueProducerTable — the only place patterns live

`ValueProducerTable` is a `switch` keyed on the **target sub-term** the
producer is asked to satisfy. For each variant it returns a list of
**primitive-edge factories**, each of which:

1. Emits a single `FragmentEdge` (one `MicroOp` or one carry pair).
2. Declares the **prerequisite sub-terms** it depends on.

When `FragmentEdgeProvider.outgoing(state, goal)` runs:

```
unsatisfied = goal.subTerms() \ state.subTerms()
for each subterm in unsatisfied:
    for each producer in ValueProducerTable.for(subterm.kind()):
        if producer.applicable(state, subterm):
            emit producer.edge(state, subterm)
        else:
            // producer's prerequisites become new sub-goals;
            // the goal frontier grows by one step,
            // not by an explosion of pre-baked variants.
```

This is **selective emission**, not global enumeration. The producer table is a
catalog of what the system *can* do, but a solve only emits the subset demanded
by the goal terms currently missing from the active `MachineState`.

### Producer entries (one per variant)

| Variant | Primitive edges emitted | Prerequisites |
|---|---|---|
| `Binding(b)` in register | `lda b` / `ldx b` / `ldy b` / `lda #b` (constant) / `lda b+n` (BindingOff) | none |
| `Binding(b)` in `MemKey.Binding(b)` | `sta b` / `stx b` / `sty b` / `stz b` | `Binding(b)` in some register, *or* the value already at the destination |
| `Const(0)` in `MemKey.*` | `stz` (if available), else `lda #0; sta` | `Const(0)` in A when `stz` is unavailable |
| `Result(op, l, r)` in A | `adc/sbc/and/ora/eor` (carry-paired for ADC/SBC); self-op `asl A` for `Result(PLUS,a,a)` | `l` in A, `r` in some addressable form (Imm, Abs, Zp, Scratch) |
| `Shifted(op, k, v)` in A | `asl A` / `lsr A` / `rol A` / `ror A` (k times — A* discovers k via repeated edges; `Shifted.count` accumulates) | `Shifted(op, k-1, v)` in A, *or* `v` in A for `k=1` |
| `Shifted(op, k, v)` in memory | `asl mem` / `lsr mem` / `rol mem` / `ror mem` | `Shifted(op, k-1, v)` at the same `MemKey`, *or* `v` at it for `k=1` |
| `IndexedLoad(ptr, idx)` in A | `lda b,X` / `lda b,Y` / `lda (zp),Y` | `ptr` available in the matching `MemKey` (`Binding` for absolute-indexed, `Scratch`/`ZpBinding` for `(zp),Y`); `idx` in X or Y |
| `ByteOf(v, n)` in register | `lda b+n` / `lda scratch+n` | `v` materialized at the source `MemKey` so that byte `n` is addressable |
| `WordValue(lo, hi)` at `MemKey.Binding(b)` | composes `Binding(b)` ← `lo` and `BindingOff(b,1)` ← `hi` as two sub-goals | `lo` and `hi` producible |
| `SignExtend(v)` in A | `ora #0; bpl !+; lda #$ff; !:` (sign-test + fill) | `v` in A (sign bit tested via `ora #0`) |
| `ShiftedBy(op, count, v)` in A | loop: `asl/lsr/rol/ror A; dex/dey; bne loop` | `v` in A, `count` in X or Y |
| `CompareResult(op, l, r, signed)` in flags | `cmp r` (unsigned) / `sec; sbc r` (signed) plus per-op `eor #$80` for signed ordering | `l` in A (or X/Y for `cmp`), `r` in some addressable form |
| `BranchTaken(cond)` (control-flow goal) | `bne` / `beq` / `bcc` / `bcs` / `bpl` / `bmi` / `bvc` / `bvs` | the corresponding `CompareResult` or `Result` was the most recent flag-setting op |
| `StoredIndexed(ptr, idx, v)` at `MemKey` | `sta (zp),y` / `sta abs,x` / `sta abs,y` | `v` in A, `ptr` staged in scratch or ZP binding, `idx` in X or Y |
| `StoredIndexedWide(ptr, idx, vs)` at `MemKey` | per-byte `lda v[n]; sta (zp),y; iny` chain | `ptr` staged, `idx` in Y, each `vs[n]` producible |
| `CopiedMemory(dp, di, sp, si, cnt)` at `MemKey` | `lda (src),y; sta (dst),y; iny; dex; bne loop` | both pointers staged in scratch, index in Y, count in X |

### Macro-edge inventory

A **macro-edge** is a `FragmentEdge` whose `ops` list contains more than
one `MicroOp`. Each entry below earns its place by the
**provable-invariance criterion**: every minimum-cost A* path that contains
*any* one of the listed instructions also contains *all* of them, so
splitting the macro into atomic edges only inflates the search frontier
without ever changing the chosen path.

This includes fixed 6502-family realization sequences that are required by a
precisely-specified semantic shape. If a signature-implied `ValueSlot` such as a
memory-resident word pointer indexed by Y must be realized via pointer staging
into ZP scratch before `lda (zp),y`, that fixed sequence still belongs in the
A* inventory as a producer macro-edge. Fixed coding sequences are solver-level
building blocks, not generator-level scripted bypasses.

| Macro-edge | Ops | Atomic w.r.t. | Replaces (old name) |
|---|---|---|---|
| Carry-paired ALU | `clc; adc` / `sec; sbc` | carry-flag preconditioning of the consuming op | inline carry setup in the old `addAluMem` / `addAluImm` |
| 2-byte pointer stage | `lda b; sta zps; lda b+1; sta zps+1` (or `Y`-via variants) | "pointer used or not used" — both stores dead unless both run, both loads dead unless both stores run | `derefMemPreamble`, `derefMemYPreamble`, `BuildZpPtrFromMem` |
| `(zp),y` deref load with constant index | `ldy #k; lda (zp),y` | constant index always co-loaded with the deref it parameterises | `derefZpPreamble` |
| Save-restore via ZP scratch | `stx zps; …; ldx zps` (X↔Y, or A spill) | the matching reload is dead code without the matching save | `scratchTransferSequence` |
| Multi-byte carry-chain ALU step | `lda b+n; adc r+n; sta d+n` | once byte 0 is committed, byte n is forced by carry-chain integrity (one macro per byte beyond the first) | per-byte expansion inside `buildByteAluSequence` |
| Compare + branch terminator | `cmp r; b{cc,cs,eq,ne}` (signed: `sec; sbc r; bvc/bvs; b{pl,mi}`) | flag-set must immediately precede the branch consuming it | `addUnsignedBranches`, `buildSignedCompareSequence` |
| Indirect indexed compare (all ops) | `ldy #0; cmp (zp),y; b{cc,cs,eq,ne}` (signed: `ldy #0; sec; sbc (zp),y; bvc !+; eor #$80; !:; bmi/bpl`) | index load + compare + branch are one semantic unit; all four ops (EQ/NEQ/LT/GE) for unsigned and signed | `emitIndirectIndexedCompareBranch` |
| Nested deref compare via scratch | `ldy ptr; sty scratch; ldy ptr+1; sty scratch+1; ldy #0; cmp (scratch),y; b{cc,cs,eq,ne}` (signed variant uses `sec;sbc;bvc;eor#$80`) | pointer staging preserves A (uses Y for staging); compare uses `(scratch),y` addressing | `emitNestedDerefCompareBranch` |
| Signed memory-zero compare | `lda m; bmi/bpl/beq/bne` | load sets N+Z flags consumed by the immediately following branch | `emitSignedMemoryZeroCompare` (EQ/NEQ/LT/GE) |
| Signed memory-vs-memory compare | `lda m1; sec; sbc m2; bvc !+; eor #$80; !:; bmi/bpl` (LT/GE) or `lda m1; cmp m2; beq/bne` (EQ/NEQ) | load+compare flags consumed by the immediately following branch | `emitSignedDirectMemoryCompare` |
| Memcpy loop | `lda s; sta d; lda s+1; sta d+1; lda p; sta p2; lda p+1; sta p2+1; ldx n; ldy #0; !: lda (p2),y; sta (d),y; iny; dex; bne !-` | pointer staging + copy loop are one semantic unit; individual ops are dead without the complete sequence | `addCopiedMemoryMacroEdge` |
| Multi-byte equality short-circuit | `lda b; cmp r; bne done; lda b+1; cmp r+1; bne done; …` | every byte-compare past the first is dead unless its predecessor matched | `buildMultiByteEqNeqSeq` → `buildMultiByteEqNeqOps` |
| Multi-byte unsigned LT/GE | `lda b+n; cmp r+n; bcc/bcs taken; bne done; …` (MSB-first) | high-to-low byte comparison; once any byte differs the carry decides ordering; equal bytes must fall through | `buildMultiByteUnsignedLtGeOps` |
| Multi-byte signed LT/GE | `lda b+msb; sec; sbc r+msb; bvc !+; eor #$80; !:; bmi/bpl taken; bne done; lda b+n; cmp r+n; …` | MSB sign-aware subtract + unsigned lower bytes; the `bvc;eor` pair is provably co-occurring with the `sbc` | `buildMultiByteSignedLtGeOps` |
| Index-via-A staging | `txa` / `tya` followed by the consuming load (when no direct path exists) | the transfer is dead unless its consumer runs in the same edge | scratch-XY transfer pattern |

Macro-edges are emitted by producers like primitive edges — they sit in
the same `ValueProducerTable` switch and declare prerequisites the same
way. They differ only in that their `ops` list has length > 1 and they
carry an **invariance comment** in the producer source explaining the
provable-co-occurrence argument. New macro-edges require an invariance
argument in code review; speculative fusion is rejected.

### Why this collapses the old template stack

Every deleted helper maps onto either a producer entry or a macro-edge
(both above), composed by A* — never as a string-templated bypass:

- **`derefMemPreamble`** → 2-byte pointer stage macro-edge above; the
  `IndexedLoad(ptr=Binding("m"), idx)` producer emits it as a single edge
  whose ops are typed `Load`/`Store` against `ZpScratch(slot)`. No string
  template, no `RawAsm`.
- **`scratchTransferSequence`** (X→Y via a one-byte slot) → save-restore macro-edge
  above; the X↔Y transfer producer emits typed `Store(Reg(X),
  ZpScratch(s))` + `Load(Reg(Y), ZpScratch(s))` as one edge.
- **`buildSignedCompareSequence`** (~30 lines) → compare+branch
  terminator macro-edge above; the `CompareResult(op, l, r, signed=true)`
  producer emits the canonical signed-compare ops; `BranchTaken(cond)`
  producer chains the branch.
- **Nested `q`-pointer dereferences** → `IndexedLoad(IndexedLoad(...),
  ...)`; each level's prerequisite (inner pointer staged in scratch) is
  satisfied by the same 2-byte pointer-stage macro-edge used everywhere
  else. Composition is automatic; no nested template needed.

---

## [FRAG-MICROOP] Instructions, cost and effects

A `ValueSlot` describes the desired result. A producer offers one or more
`FragmentEdge` candidates carrying typed `MicroOps`. The solver ranks legal
candidates by bytes, then estimated cycles, with stable insertion order
breaking ties. A multi-instruction producer pays for every instruction.

### Native instructions and expansions

`MicroOp.opcode(cpu)` selects a native opcode from the target CPU table.
`MicroOp.info(cpu)` and the renderer use this same selection. If no native
opcode exists, the shared expansion describes the two instructions needed
for a register push, pull or store of zero. For example, 6502 `Push(X)`
expands to `TXA` followed by `PHA`. Its cost includes both instructions
and its effects include A, N, Z and the stack pointer. On the 65C02 the
same request uses `PHX`. On CPUs with a Z register, `STZ` stores Z.

`MicroOps.tryOf(cpu, ...)` rejects an unsupported candidate and returns
null. `MicroOps.of(cpu, ...)` throws for an unsupported instruction.
`FragmentEdge` accepts only sequences with cost metadata. Labels cost
nothing, inline data contributes one byte, and tags preserve the underlying
instruction effects. Scratch operands remain symbolic in the cached template.
The compiler binds them when it emits each instance. Immediate expressions
and labels can still contain assembler text.

### CPU-dependent producers

| Candidate | Required behavior |
|---|---|
| `AXS #0` | X receives A AND X. A and scratch remain unchanged. Carry is set. |
| `SAX addr` | Store A AND X without changing either register or the flags. The HuC6280 register swap is a different instruction. |
| `LAX addr` | Load both A and X. The unstable immediate form is excluded. |
| `TSB` and `TRB` | Update the selected memory bits. A complemented AND mask uses `EOR #$ff` before `TRB`. Flag effects depend on the target. |
| `INW` and `DEW` | Update a zero-page word on the 65CE02 and 45GS02. |

`FragmentGraphPolicy.preserving(CpuClobber)` rejects a candidate if any
written register or flag intersects the protected mask. Ordinary byte
producers can replay their instructions through `FragmentTransitions`.
Control-flow producers explicitly describe the result at the join and
invalidate tracked values using the sequence clobbers. The graph tracks
carry across edges. For other flags, keep the producing instruction and
consumer together in one edge.

### Comparison and shift alternatives

Unsigned byte comparisons can materialize carry with `LDA #0` and
`ROL`, followed by `EOR #1` for less-than. Direct equality to zero can
OR the bytes together. A signed test against zero only needs the sign byte.
These direct operands assume ordinary RAM. The signature has no volatility
metadata. Indirect reads keep the original schedule.

For constant shifts by 5 to 7, the solver can displace the value by a byte
and propagate carry back in the opposite direction. The producer preserves
the discarded bits needed by later steps. It can reuse a high destination
byte for unsigned widening. The conventional sequence remains available
when the alternate path would clobber a protected register.

---

## [FRAG-ADDR] Addr — instruction operand encoding

`Addr` is a sealed interface describing how one operand is encoded in a
single CPU instruction. It is **not** a storage location; it tells
`CpuTarget.lower()` how to format the operand field.

| Variant | Emits | Notes |
|---|---|---|
| `Reg(RegisterId reg)` | *(register)* | `Reg(A)`, `Reg(X)`, `Reg(Y)` |
| `Abs(Binding b)` | `{m1}` | absolute memory |
| `AbsOff(Binding b, int n)` | `{m1}+2` | absolute + byte offset |
| `Zp(Binding b)` | `{z1}` | zero-page |
| `ZpOff(Binding b, int n)` | `{z1}+2` | ZP + byte offset |
| `Imm(Binding b, ImmByteSelector sel)` | `#<{c1}` | typed constant byte: `LO`, `HI`, `BYTE2`, `BYTE3` |
| `ImmLit(int value)` | `#$01` | integer literal immediate |
| `AbsIdx(Binding b, RegisterId reg)` | `{m1},x` / `{m1},y` | absolute indexed |
| `AbsIdxOff(Binding b, int n, RegisterId reg)` | `{m1}+2,x` | absolute + offset indexed |
| `ZpIndIdx(Binding b, RegisterId reg)` | `({z1}),y` | ZP indirect post-indexed |
| `ZpInd(Binding b)` | `({z1})` | ZP indirect — 65C02+ only |
| `ZpScratch(ScratchSlot slot)` | `{s1}` | start of a zero-page scratch slot |
| `ZpScratchOff(ScratchSlot slot, int n)` | `{s1}+1` | byte at offset 1 in the same slot |
| `ZpScratchIndIdx(ScratchSlot slot, RegisterId reg)` | `({s1}),y` | indirect indexed access through a scratch pointer |

**Target replacement for legacy variants:** `Acc`, `AbsIdxX`, `AbsIdxY`,
`ZpIndY`, `ZpIndYLit`, `ImmStr` are replaced by the parameterized forms above;
any remaining live callsite is Stage-10 deletion work.

---

## [FRAG-SCRATCH] Scratch slot lifecycle

Scratch ZP slots are needed when a sub-goal must temporarily stage a value
in zero page (e.g. copy a pointer from absolute memory into ZP before
`(zp),y` deref). Different A* paths through the graph need different
numbers of scratch slots, so concrete ZP addresses **must not** be fixed at
edge-generation time.

### Lifecycle

```
1. Edge generation
   ScratchAllocator.alloc(byteSize) → ScratchSlot(index, byteSize)
   Producers emit edges whose Addr is ZpScratch(slot) /
   ZpScratchOff(slot, n) / ZpScratchIndIdx(slot, reg).
   No concrete ZP address yet.

2. A* search
   MachineState tracks values per MemKey.Scratch(slot).
   Stores into a scratch slot are ordinary Store(reg, ZpScratch(slot))
   edges; loads from it are ordinary Load(reg, ZpScratch(slot)) edges.
   The cost model accounts for these stores/loads via the bytes/cycles
   counts on each edge.

3. Lowering
   ScratchLayout.symbolic(sequence) keeps the referenced slots by index.
   CpuTarget.lowerAll renders the winning path using {s1}, {s2}, …
   The template retains each slot's width across cache hits.

4. Final code generation
   FragmentScratchAvailability identifies reusable locals at this statement.
   FragmentScratchAllocation.bind assigns one symbol and offset per slot.
   The instance substitutes those operands while emitting assembly.
```

### Which bytes are available?

Register uplift and coalescing score trial allocations with symbolic scratch
slots. Only final code generation binds them to storage. At each statement
a private, relocatable temporary in the same procedure can
supply scratch when all variables sharing its bytes are dead. The compiler
protects the full width of every live-out value, statement operand and fragment
binding. This includes last-use inputs, destinations and every pending phi copy.
Fixed addresses, reserved bytes, volatile variables and exposed storage are
ineligible. Calls, mismatched scopes and missing liveness information disable
borrowing. Interrupt handlers and the procedures they reach also avoid borrowing.

The allocator places wider slots first and uses the smallest region that fits.
A slot must fit inside one relocatable object. Two adjacent byte variables can
move apart during linking, so they cannot jointly hold a pointer. Separate slots
can occupy different regions or disjoint portions of one region.

### When a slot needs more storage

The compiler creates relocatable zero-page symbols on demand and records their
sizes in the object file. Successive fragments can reuse this storage within one
execution context. Each interrupt entry point has its own pool, separate from
foreground code. The compiler rejects a helper that needs scratch when it can
run in multiple such contexts. A value that must survive a call belongs on the
stack or in storage with the required lifetime.

After borrowing dead locals, `FragmentScratchAllocation.tryResolve` tries to
place all remaining regions in unused zero page. If they do not fit,
`Pass4RegistersFinalize.makeRoomForScratch` temporarily sets aside ranges
matching the observed demand. The normal allocator places variables again
and spills them to main memory as needed.

A spill can change the fragment selected for an operand and its scratch
requirements. The compiler repeats final code generation and binds the slots
again against the new allocation. Each retry holds at least one additional
byte. If the demand cannot fit in allocatable zero page, compilation reports
an error. The compiler reserves no fixed scratch range.

Handwritten ABI frames and platform overrides can declare the same requirements
on their first line. For example, `// @scratch 2 1` declares a two-byte `{s1}`
and a one-byte `{s2}`. `FragmentAssembly` checks slot references, offsets and
indirect accesses against these widths.

See the [worked example in the design guide](../../design/fragment-generator.html#scratch).

---

## [FRAG-POLICY] Optimization policies

`FragmentGraphPolicy` controls which atomic edges the solver may use and how
they are weighted. The cost function per edge is:

```
cost(edge) = w_bytes   * edge.bytes
           + w_cycles  * edge.cycles
           + w_clobber * edge.clobbers.size()
           + w_zp      * edge.zpAccesses
           + w_abs     * edge.absAccesses
```

| Policy | w_bytes | w_cycles | w_clobber | w_zp | w_abs | Intent |
|---|---|---|---|---|---|---|
| `MIN_BYTES` (default) | high | low | low | high | high | Smallest binary. |
| `MIN_CYCLES` | low | high | low | high | high | Hot loop bodies. |
| `PROTECT_REGISTER(reg)` | — | — | **blocks** | — | — | Hard-blocks edges that clobber the named register. No solution ⇒ compile error. |
| `MAX_ZEROPAGE` | low | low | low | 0 | very high | ZP-rich targets; ABS expensive. |
| `MAX_MEMORY` | low | low | very high | 0 | 0 | Soft `PROTECT_REGISTER` over all registers; prefer staging through memory. |
| `MAX_REGISTER` | low | low | 0 | very high | very high | Keep values in registers; e.g. inside an interrupt where ZP scratch is unsafe. |

Weights apply uniformly to every `FragmentEdge`. For a macro-edge, the
`bytes` / `cycles` / `zpAccesses` / `absAccesses` fields are the sum over
its constituent `MicroOp`s — the cost model treats a macro-edge as the
single semantically-indivisible unit it is, not as a discount.

`PROTECT_REGISTER` is a **hard constraint** — the solver returns `null`
(compile error) if no register-preserving path exists. `MAX_MEMORY` /
`MAX_REGISTER` are **soft penalties** — the solver still finds a path, just
prefers cheaper ones.

---

## [FRAG-CACHE] Caching

`AsmFragmentTemplateSynthesizer` owns the in-memory cache for one CPU and
platform. Exact overrides take precedence. The generated-template key includes
the signature, expression shape, proven address facts, consumer preference
and registers to preserve. A rendered name can omit binary grouping.
Constant variation retries preserve the typed tree. Bindings, programs
and scopes belong to individual instances. Failed searches remain eligible
for retry.

Signature-only queries cache a single successful result per name, including
whether the template came from an override. Bound requests use the full key.
The compiler does not persist templates or retain global usage counters.

Each A* search can expand up to 20,000 states by default. Checking a queued
goal and discarding stale entries do not consume expansions. JVM startup,
system load and tracing affect recorded duration only. If another expansion
is needed, `SolveStats.budgetExhausted()` marks the search as incomplete.
The compiler tries remaining signature variations and reports the expansion
limit if none succeeds. Register allocation cannot cache this as a missing
fragment. An optional register-preserving search can still fall back to the
ordinary template.

The facade uses the default search policy and a symbolic scratch layout. Explicit
policy solves bypass the template cache. Verbose A* tracing and edge-origin
capture force a fresh solve with detailed diagnostics. Ordinary solves keep
summary counters and skip construction of diagnostic edge keys. A cache
hit clears previous search diagnostics.

---

## [FRAG-LOCATIONS] Operand locations

| Location | Sig suffix | ResourceNode | Addr derived |
|---|---|---|---|
| A register | `aa` | `A` | `Reg(A)` |
| X register | `xx` | `X` | `Reg(X)` |
| Y register | `yy` | `Y` | `Reg(Y)` |
| Zero-page | `z1`–`z6` | `M` | `Zp(b)` / `ZpOff(b,n)` |
| Memory | `m1`–`m6` | `M` | `Abs(b)` / `AbsOff(b,n)` |
| Constant | `c1`–`c6` | `C` | `Imm(b, sel)` / `ImmLit(v)` |

---

## [FRAG-6502] The 6502 A-register bottleneck

The 6502 ALU operates exclusively through A:

- All arithmetic (`adc`, `sbc`) and bitwise (`and`, `ora`, `eor`) flow
  through A.
- X and Y can only: load, store, compare, increment, decrement, transfer
  to/from A.
- Shifts operate on `Reg(A)` or directly on memory/ZP — never on X or Y.

The A* solver resolves this automatically by enumerating every valid
ordering of primitive edges and selecting the minimum-cost path. There is
no "A-conflict resolver" pattern to maintain; the bottleneck is just one
more constraint in the producer rules.

---

## [FRAG-VALIDATION] Test strategy

### Corpus diagnostics

The [fragment coverage audit](fragment-coverage.md) describes the storage
combinations, the strict C regressions and the limits of generation checks.

`TestHandCodedCorpusReproduction` writes a summary and individual case
reports under `compiler/src/test/.target`. The text reports include the signature,
generated assembly, search statistics and the edges considered and chosen
when available.

### Test classes

- **`TestFragments`** — end-to-end integration test, all known signatures
  vs reference output. Each signature contributes one verbose record.
  Check generated value operations for semantic equivalence and validate
  manually maintained ABI fragments separately.
- **`TestFragmentAStarSolver`** — graph-layer unit tests; all assertions on
  typed `MicroOp` sequences (e.g. `Store(Reg(Y), ZpScratch(slot))`), never
  on raw asm strings. Verbose record per test.
- **`TestValueProducerTable`** — per-variant producer coverage; for each
  `ValueSlot` variant, assert that the table emits at least one applicable
  primitive or macro edge for every CPU target.
- **`TestMacroEdges`** — for each macro-edge in `[FRAG-PRODUCERS]`, assert
  the **provable-invariance argument** holds: every minimum-cost path that
  contains any one of its `MicroOp`s also contains all of them. Without
  this test, fusion can silently lose optimality.
- **`TestDominancePruning`** — assert that `X ⊇ Y` at equal-or-better cost
  prunes `Y` from the open set.
- **`TestAnySignatureProperty`** — randomly compose `ValueSlot` goal trees
  (bounded depth), assert `solve()` returns within budget for every CPU
  target. This is the "any signature" guarantee.
- **`TestHandCodedCorpusReproduction`** — for every `.asm` fragment file
  remaining in the legacy corpus, parse its signature, run the generator,
  diff the output against the file. This is the bookkeeping test that
  drives `[FRAG-COMPLETENESS]` to closure.
- **No fallback scenarios.** `FragmentAStarSolver.solve()` returning
  `null` is a hard compile error — tests must assert success, not
  graceful fallback.

---

## [FRAG-ACTIONLIST] Staged migration plan

The work to evolve the existing codebase to the architecture described
above is staged into the following turns. Each stage is the smallest
slice that keeps the build and the test suite green; no stage may be
merged until `mvn test` passes. Stages are ordered by dependency, not by
size — earlier stages unblock later ones.

### Action-list maintenance rules

Every open item below should be read through the operating promises in
`[FRAG-PURPOSE]`:

- Open work must be phrased in terms of **removing scripted sequences** and
  replacing them with goal-derived solves.
- Open work must identify the remaining places where the code still emits more
  than the **necessary ingredients** for a given signature or still stitches
  together prep/tail bodies outside the A* path.
- Open work must call out any remaining violation of the **single central
  `MicroOp` vocabulary** or of the rule that only solved graph output may be
  lowered into final ASM.
- Open work must treat every fallback or parity-preserving compatibility path as
  deletion work. If a shape does not solve yet, the fix is missing goal/
  producer coverage — not retaining a fallback implementation.
- Closed items should remain documented, but stale blockers must be removed as
  soon as the codebase no longer contains them.

### Stage 1 — Foundation: typed `MemKey`

**Goal:** eliminate string-encoded memory keys throughout the graph layer.

**Status:** Closed.

**Now:** `MemKey` is the graph-layer memory identity. `MachineState` and
`FragmentGoal` use typed `MemKey` values instead of string-encoded memory keys.

**Exit criterion:** no string keys remain in `MachineState` / `FragmentGoal`.

### Stage 2 — Sub-term grammar extension

**Goal:** add the `ValueSlot` variants needed to express compare/branch
and multi-byte goals as A* sub-terms.

**Status:** Closed.

**Now:** `ValueSlot` can express constants, word composition, compare results,
and first-class branch goals. `DerefLoad` is folded into
`IndexedLoad(ptr, Const(0))`.

**Exit criterion:** all `ValueSlot` switching/matching code handles the extended
sub-term grammar.

### Stage 3 — `ValueProducerTable` skeleton + primitive producers

**Goal:** introduce the producer-table dispatch and migrate the easy half
of the producers from `FragmentEdgeProvider`.

**Status:** Closed.

**Now:** `ValueProducerTable` is the single dispatch point for migrated,
goal-driven production.

**Next:** delete any residual direct enumeration as later stages migrate the
remaining shapes.

**Exit criterion:** migrated shapes have no parallel enumeration path outside
the producer-table dispatch layer.

### Stage 4 — Atomic-edge purge + macro-edge inventory

**Goal:** delete the multi-instruction fused edges that bypass the
producer table; reintroduce them as typed macro-edges per the inventory
in `[FRAG-PRODUCERS]`.

**Status:** Closed.

**Now:** macro-edges live in the producer inventory; string-templated preambles
and encoded-binding bypasses are gone from the active graph path.

**Exit criterion:** no `*Preamble` code or string-encoded bindings remain in the
active generation path.

### Stage 5 — Solver upgrades

**Goal:** scale the A* search to complex fragments without per-pattern
hacks.

**Status:** Closed.

**Now:** the solver uses an admissible heuristic and value-superset dominance
pruning; `GoalAnalysis`-style per-pattern gating is gone.

**Exit criterion:** graph-solver coverage is green without the old per-pattern
search hacks.

### Stage 6 — Scratch lifecycle repair (code-level rework)

**Goal:** repair scratch-slot allocation, tracking, layout, and lowering so the
implementation fully matches `[FRAG-SCRATCH]`.

**Status:** Closed.

The solver uses typed scratch slots. `ScratchLayout.symbolic(...)` preserves
them through lowering and the compiler binds each instance at its statement.

**Boundary:** broader generator migration continues in later stages; scratch is
no longer on the critical path.

**Exit criterion:** no hardcoded scratch-literal path or `fromSequence*`
scratch-layout factory remains in live synthesis code.

### Stage 7 — Central solution-lowering coordinator

**Goal:** consolidate the generic `FragmentSolution → AsmFragmentTemplate`
lowering into one central builder; enforce the no-templates corollary in code.
The only allowed lowering entry point is
`AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu)`.

**Status:** Open.

**Rule:** if code is not the central lowering coordinator, it must not assemble
`AsmFragmentTemplate` at all. The solver returns `FragmentSolution`, and the
coordinator performs the only final lowering step.

**Next:**

- delete any remaining generator-side template assembly in
  `AsmFragmentByteAssignmentGenerator`, `AsmFragmentTableGenerator`, and
  `AsmFragmentMultiByteAssignmentGenerator`
- delete any non-standard lowerer overload or helper path that lowers from
  `MicroOps`, prefix bodies, or already-built ASM strings
- ensure no active path reaches final template construction through the regex
  synthesis backend or other non-standard route

**Exit criterion:** only
`AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu)` produces the
final template, and no other code assembles or returns it.


### Stage 8 — Consolidated generator migration

**Goal:** finish the move from scripted generator interiors to **AST-built
`FragmentGoal` + producer-table / A* realization + one standard lowering API**.
Stage 8 is not about deleting individual helper names in isolation; it is about
removing whole categories of compatibility behavior from the active backend.

**Stage-8 architectural rules:**

1. **Goals are set during AST visitation.** The fragment-signature visitor must
   construct the exact `FragmentGoal` / `ValueSlot` structure for the signature
   shape being visited.
2. **The signature fixes the addressing requirements.** `m1`, `z1`, `c1`,
   register names, deref/index syntax, nesting, width, and signedness are all
   semantic facts that must be preserved in the goal. The solver optimizes legal
   realization of those facts; it does not reinterpret them.
3. **Fixed 6502 realization sequences still go through A*.** If a signature
   shape requires a fixed 6502-family sequence (for example staging a memory
   pointer into ZP scratch before `lda (zp),y`), that sequence belongs in the
   producer inventory as a macro-edge, not in a generator-local helper.
4. **Only one lowering API is standard.** The target backend crosses into final
   template construction only via
   `AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu)`.
5. **Static helper bags are migration debt.** Utility classes full of static
   `build*Sequence()` / `tryGenerate*()` / `solveGoalToAsm()` helpers are not
   the target architecture; Stage 8 retires them in favor of direct goal
   builders, producer rules, and a smaller set of operator/coordinator objects.

**Core building blocks to preserve and centralize:**

| Layer | Common building block | Notes |
|---|---|---|
| Semantic (`ValueSlot`) | `Binding`, `Const`, `ByteOf`, `WordValue` | Core typed data-flow vocabulary. |
| Semantic (`ValueSlot`) | `IndexedLoad` | Covers direct deref via `Const(0)` and nested deref/index compositions. |
| Semantic (`ValueSlot`) | `CompareResult`, `BranchTaken` | Makes conditional jumps first-class goals instead of helper sequences. |
| Producer / macro-edge | 2-byte pointer stage | Fixed 6502 realization for memory-resident pointers; must stay in A*. |
| Producer / macro-edge | `Cmp + Branch` terminator | Flag-setting + consuming branch are one semantic building block. |
| Producer / macro-edge | save/restore scratch transfer | Canonical register-preserve motif, not a per-generator helper. |
| Producer / macro-edge | multi-byte byte walk / short-circuit | Equality and ordered-compare byte chains belong in macro-edge inventory. |
| Producer / macro-edge | multi-byte unsigned LT/GE | High-to-low byte `cmp` chain with carry-based ordering; `MULTI_BYTE_COMPARE_BRANCH` goal kind. |
| Producer / macro-edge | multi-byte signed LT/GE | MSB sign-aware `sec;sbc;bvc;eor#$80` + unsigned lower bytes; `MULTI_BYTE_COMPARE_BRANCH` goal kind. |
| Producer / macro-edge | signed memory-zero compare | `lda m; bmi/bpl/beq/bne` — all four ops (EQ/NEQ/LT/GE) for signed byte vs zero. |
| Producer / macro-edge | signed memory-vs-memory compare | `lda m1; sec; sbc m2; bvc !+; eor #$80; bmi/bpl` (LT/GE) or `lda m1; cmp m2; beq/bne` (EQ/NEQ). |
| Producer / macro-edge | memcpy loop | Stage both pointers into scratch, `ldx n; ldy #0; !: lda(src),y; sta(dst),y; iny; dex; bne !-`. |
| Producer / macro-edge | indirect indexed compare (all ops) | `ldy #0; cmp (zp),y` (unsigned) or `sec;sbc (zp),y;bvc;eor#$80` (signed LT/GE) — all four ops for `(zp),y` right operand. |
| Producer / macro-edge | nested deref compare via scratch | Y-based pointer staging preserves A; `cmp (scratch),y` or signed variant; covers `CompareResult(op, aval, IndexedLoad(WordValue(...), Const(0)))`. |
| Demand-gating (`ProducerKind`) | `WORD_VALUE`, `BYTE_OF`, `STORED_INDEXED`, `STORED_INDEXED_WIDE`, `COPIED_MEMORY` | Demand-analysis entries in `collectRequests` for conditional edge emission. |
| Machine (`MicroOp`) | `Load/Store(A, ...)`, `LoadImm(Y,k)`, `IncReg(Y)`, `BuildZpPtrFromMem` | Canonical 6502 instruction motifs reused across many shapes. |

**Planned operator/coordinator replacements for static helper clusters:**

- `FragmentGoalBuilder` — AST → exact `FragmentGoal`
- `OperandShapeBuilder` — reusable construction of typed pointer / byte / word
  `ValueSlot` structures
- `CompareBranchGoalBuilder` — compare/jump goal normalization using
  `CompareResult` + `BranchTaken`
- `IndexedDerefGoalBuilder` — nested pointer / indexed-deref goal formation
- `FragmentSolveCoordinator` — solve exact goals through A* and return
  `FragmentSolution`
- `FragmentLoweringCoordinator` — the existing `AsmFragmentSolutionLowerer`
  standard API only

These are problem-class seams, not new mini-emitters. Their role is to reduce
the number of static helper methods while preserving exact goal construction.

**Status:** Open.

**Now:** migration moves scripted generator interiors to
AST-built `FragmentGoal` + producer-table / A* realization + one standard
lowering API.

**Next:**

- **8a / AST-first goal building.** Replace remaining visitor / generator route
  objects that still end in scripted template or `MicroOps` emission.
- **8b / byte + multi-byte assignment migration.** Move
  `AsmFragmentByteAssignmentGenerator` and
  `AsmFragmentMultiByteAssignmentGenerator` to direct `FragmentGoal` solves
  using `Binding` / `ByteOf` / `WordValue`; do not retain fallback/helper routes
  for uncovered cases.
- **8c / compare + branch migration.** Move
  `AsmFragmentConditionalJumpGenerator` to `CompareResult` + `BranchTaken`
  goals only. **Multi-byte compare/branch is implemented:** `MULTI_BYTE_COMPARE_BRANCH`
  goal kind with `MultiByteCompareBranchSpec` covers unsigned EQ/NEQ/LT/GE and
  signed EQ/NEQ/LT/GE for word/3-byte/dword widths. GT/LE are normalized to
  LT/GE by operand swap. Edge builders: `buildMultiByteEqNeqOps`,
  `buildMultiByteUnsignedLtGeOps`, `buildMultiByteSignedLtGeOps` in
  `FragmentEdgeProvider`. Wired via `AsmFragmentConditionalJumpGenerator` which
  detects wide operands and delegates to `FragmentGoalBuilder.buildMultiByteCompareJumpGoal`.
  **Signed byte-level compare gaps closed:** `emitSignedMemoryZeroCompare` now
  handles all four ops (EQ/NEQ/LT/GE). New `emitSignedDirectMemoryCompare`
  handles signed memory-vs-nonzero-memory comparisons using the
  `sec;sbc;bvc;eor#$80` pattern for LT/GE and simple `cmp` for EQ/NEQ.
  **CopiedMemory macro-edge implemented:** `addCopiedMemoryMacroEdge` in
  `FragmentEdgeProvider` emits the complete memcpy loop (stage both pointers
  into scratch, load count into X, `ldy #0; !: lda(src),y; sta(dst),y; iny;
  dex; bne !-`). `MemcpySpec` GoalSpec record carries scratch pointer
  allocation. `FragmentGoal.memcpyIndirectIndexedViaScratch` now takes two
  scratch pointer slots (dst + src).
  **ProducerKind demand-gating entries added:** `WORD_VALUE`, `BYTE_OF`,
  `STORED_INDEXED`, `STORED_INDEXED_WIDE`, `COPIED_MEMORY` in
  `ValueProducerTable.ProducerKind` with classification in `collectRequests`.
  **Indirect indexed compare extended to all ops:** `emitIndirectIndexedCompareBranch`
  now handles EQ/NEQ/LT/GE for both unsigned and signed comparisons against
  `(zp),y`. Unsigned uses `cmp (zp),y + branch`; signed LT/GE uses
  `sec; sbc (zp),y; bvc !+; eor #$80; !:; bmi/bpl`.
  **Nested deref compare implemented:** `emitNestedDerefCompareBranch` stages
  a nested pointer (q-pointer or z-pointer `WordValue`) into scratch using
  Y-based staging (preserving A), then compares via `cmp (scratch),y` or the
  signed `sec;sbc;bvc;eor#$80` pattern. Covers `CompareResult(op, aval,
  IndexedLoad(WordValue(...), Const(0)))` — the "compare on nested deref" gap.
  **Remaining P3 nesting notes:** ALU on wide indexed load byte extraction
  (`Result(op, ByteOf(IndexedLoad(...), n), ...)`) is rare in practice and
  covered by legacy fallback. At this stage the tested indirect stores used
  at most two scratch slots. Current placement depends on the available
  zero-page storage and the width of each slot.
- **8d / indexed-deref migration.** Move
  `AsmFragmentIndexedDerefAssignmentGenerator`,
  `AsmFragmentIndexedDerefCopyGenerator`,
  `AsmFragmentIndexedDerefLoadGenerator`, and `AsmFragmentIndexedDerefOps` to
  nested `IndexedLoad` / store goals.
- **8f / static-helper retirement.** Reduce
  `AsmFragmentIndexedDerefOps`, `AsmFragmentSequencePatterns`,
  `AsmFragmentGraphDirectGoals`, and large helper clusters in
  `AsmFragmentTableGenerator` by moving problem-class logic into goal builders,
  producers, and a small set of operator objects.
- **8g / compatibility-layer retirement.** Delete compatibility types once
  callers are migrated: `AsmFragmentGraphDirectGoals`,
  `AsmFragmentSequencePatterns`, `AsmFragmentGeneratorLocation`,
  `AsmFragmentGeneratorAluOp`, `AsmFragmentSemanticAccess`,
  `AsmFragmentSemanticExpr`, `AsmFragmentSemanticExprResolver`, and
  `LegacyScratchSlots`.

**Exit criterion:** the affected `TestFragments` / fragment regression shapes
pass; the shape is described as one exact `FragmentGoal`; no generator-local
scripted helper remains for that shape; the considered and chosen
`FragmentEdge`s are explainable; and the only final lowering step is the
standard `FragmentSolution` → `AsmFragmentTemplate` API.

### Stage 9 — Retire the legacy regex synthesis stack

**Status** — Implemented. The typed generator and exact overrides supply
templates. Signature queries expose the selected result directly. The old
synthesis graph, usage counters and disk cache have been removed.

### Stage 10 — Obsolete-type sweep

**Goal:** delete the fossils that the new architecture has displaced.

**Status:** Open.

**Now:** the remaining fossil layer is compatibility debt, not architecture.

**Next:**

- delete `AsmFragmentSequencePatterns`, `AsmFragmentGraphDirectGoals`,
  `AsmFragmentGeneratorLocation`, and `AsmFragmentGeneratorAluOp`
- delete the `String binding` seam in `AsmFragmentSemanticAccess` and replace it
  with typed `Binding`
- delete legacy `Addr` variants `Acc`, `AbsIdxX`, `AbsIdxY`, `ZpIndY`,
  `ZpIndYLit`, `ImmStr`, migrating any remaining callsite to the parameterized
  forms
- remove `.bak` / `.corrupted.bak` files under `synthesis/`

**Exit criterion:** `git grep` for each deleted symbol returns zero matches;
build green.

### Stage 11 — Corpus diagnostics

Text reports retain the assembly and A* diagnostics described in
`[FRAG-VALIDATION]`. The diagram exporter has been retired.

### Stage 12 — Hand-coded corpus subsumption (drives `[FRAG-COMPLETENESS]`)

**Goal** — cover all hand-written value operations in the repository.

**Status:** Open.

**Now:** `TestHandCodedCorpusReproduction` exists; the remaining work is to turn
corpus mismatches into explicit missing capabilities and close them one by one.

**Next:**

- turn remaining corpus failures into an explicit missing-capability inventory
  pointing to the missing producer, macro-edge, or lingering non-goal-driven
  helper that still needs deletion
- iterate until each missing-capability entry is fixed and removed
- retain value-operation files as regression oracles and preserve the
  hand-maintained calling conventions and IRQ fragments as compiler inputs

**Exit criterion** — all value operations can be synthesized independently
of reference files. Target ABI fragments remain selectable and tested.

### Stage 13 — Documentation and CI gates

**Goal:** lock the architecture in.

**Status:** Open.

**Now:** the architecture needs final documentation and CI enforcement so it
cannot silently drift back.

**Next:**

- update `[FRAG-ACTIONLIST]` to a final done record and remove the staged
  checklist form when the migration closes
- add a CI gate that fails if this action list drifts out of sync
- add a CI gate that runs `TestNoTemplateLeaks` and
  `TestHandCodedCorpusReproduction` on every PR

**Exit criterion:** the architecture is documented, tested, and cannot drift
back without explicit, reviewed override.

---
