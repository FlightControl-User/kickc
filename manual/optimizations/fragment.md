# Fragment Generator — Pure-Primitive Graph A*

> Last updated: 2026-05-21

---

## What changed in this revision

This document was rewritten from scratch. The previous revision described two
parallel realities — a "target" graph design and a "current" template-based
implementation — held together by a long migration table. That dual framing
is gone. There is now **one** model: a pure-primitive A* graph.

**Removed sections** (and the concepts they described, retired unless noted):

| Removed | Reason |
|---|---|
| `[FRAG-SEMANTIC-ACCESS]` / `[FRAG-SEMANTIC-EXPR]` | Operand decoding is not a separate layer; it is part of the goal-builder visitor. |
| `[FRAG-MIGRATION]` (MicroOp/Addr/MicroOps unification table) | Legacy types are deleted, not migrated. |
| `[FRAG-PHASES]` (Phase 1–10 status grid) | Status tracked in git history, not in the spec. |
| "Current implementation note" / "Indexed/deref migration note" / "Compatibility seams" | The dual reality those described no longer exists. |
| "Ops-layer return contract" | Replaced by the stricter **no-templates rule** in `[FRAG-PRODUCERS]`. |
| `EncodedBindingSpec` / `@idx-*` / `@deref-*` / `@byte-off:` string-encoded bindings | Mostly replaced by typed `MemKey`; legacy adapters still parse/emit `@byte-off:*` during Stage 4 closure. |
| String-encoded `*Preamble` fused edges (parallel codepath, bypassed the producer table) | Replaced by **typed macro-edges** that live inside the producer table and carry typed `MicroOp` lists — see `[FRAG-PRINCIPLE]` rule 1. |
| `AsmFragmentTemplateSynthesisRule*` regex synthesis stack | Compositional template synthesis is gone; A* composes via sub-goals. |
| `MicroOpSequence`, `AsmFragmentSequencePatterns`, `AsmFragmentSequencePlan`, `AsmFragmentGraphDirectGoals`, `AsmFragmentGeneratorLocation`, `AsmFragmentGeneratorAluOp` | Folded into `MicroOps` / typed `Addr` / `FragmentGoal`. |
| All `build*Sequence` helpers (~18 in `AsmFragmentTableGenerator`) | Each pre-baked sequence is now a `ValueSlot` sub-term resolved by A*. |
| Hardcoded scratch ZP literals (`$ff`, `$fe`, `$fd`) in generation code | Replaced by `MemKey.Scratch(slot)` allocated lazily; addresses materialized post-solve. |
| Legacy `Addr` variants `Acc`, `AbsIdxX`, `AbsIdxY`, `ZpIndY`, `ZpIndYLit`, `ImmStr` | Replaced by parameterized `Reg`, `AbsIdx`, `ZpIndIdx`, `Imm`. |

### Stage 1–7 summary

| Stage | Summary | Important removals / milestones |
|---|---|---|
| 1 | Typed `MemKey` replaced string-keyed memory access. | `SCRATCH_*` string constants, `@byte-off:` decoding, legacy `Map<String, ValueSlot>` access |
| 2 | `ValueSlot` became expressive enough for constants, word composition, compare, and branch goals. | `DerefLoad` folded into `IndexedLoad(ptr, Const(0))` |
| 3 | `ValueProducerTable` became the single dispatch point for goal-driven production. | ad hoc pattern branching moved behind producer kinds and requests |
| 4 | Macro-edges replaced string-templated preambles and parallel codepaths. | `*Preamble`, `EncodedBindingSpec`, `AsmFragmentTemplateSynthesisRule*`, many `build*Sequence` helpers |
| 5 | A* got an admissible heuristic and dominance pruning. | `goalProgress`, `GoalAnalysis` flags, and other per-pattern search hacks |
| 6 | Scratch allocation, layout, and lowering were repaired end-to-end. | `BuildZpPtrAt`, `ZpIndYLit`, `fromSequence*`, hardcoded `$ff/$fe/$fd`, static graph scratch constants |
| 7 | Final template construction and synthesizer entry-point routing were centralized behind coordinator seams. | `AsmFragmentSequencePlan`, `.toTemplate()` call sites, scattered synthesis-package `new AsmFragmentTemplate(...)` construction, direct parse/generate wiring inside `AsmFragmentTemplateSynthesizer` |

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
| Optimal ASM body for a given signature | Fragment generator (this document) |

### Contract

```
generate(signature: String, cpu: CpuTarget, policy: FragmentGraphPolicy) -> AsmFragmentTemplate
```

No fallback logic is part of the current architecture. If the A* solver cannot
find a path, it is a hard compile error.

### [FRAG-COMPLETENESS] Completeness goal

> **Every fragment that exists today as a hand-written `.asm` file under
> `src/main/fragment/` (and the per-CPU subtrees) must ultimately be
> generated by the fragment generator from its signature alone — with
> output byte-for-byte equivalent (modulo register/scratch renaming) to
> the hand-coded reference.**

Hand-coded `.asm` files are not the architecture; they are the corpus the
generator must subsume. The migration is complete only when every
`.asm` fragment in the repository has been demoted to **reference/oracle**
status rather than active architecture. In the current working arrangement,
the checked-in fragment files remain in the repository for fragment-generator
testing, consistency checks, and regression validation (`TestFragments` and
related corpus-diff suites). They are therefore **not** files that need to be
deleted as part of these implementation turns. There is no current fallback
architecture in which missing generated fragments are satisfied by loading
hand-written files during compilation. Any signature for which the built-in
generator cannot produce the reference output is a missing producer rule or a
missing macro-edge and currently remains a hard compile failure.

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

## [FRAG-PRINCIPLE] Four rules — no exceptions

The entire generator follows four rules. Every architectural choice below is
a direct consequence of one of them.

1. **Atomic by default, fused only when semantically indivisible.** A
   `FragmentEdge` carries one MicroOp instruction by default. It must carry a
   **macro-edge** — a fixed typed `MicroOp` list — only when the producer
   that emits it can prove that *every* minimum-cost A* path containing
   any one of its instructions also contains all of them. The forbidden
   thing is not multi-instruction edges; the forbidden thing is
   **string-encoded, parallel-codepath, AST-bypassing templates** of the
   old `AsmFragmentTemplateSynthesisRule` / `derefMemPreamble` kind. See
   `[FRAG-PRODUCERS]` for the macro-edge inventory; each entry earns its
   place by the provable-invariance criterion, not by historical accident.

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
   `AsmFragmentTemplate`: `AsmFragmentSolutionLowerer`. That lowerer must be
   generic over the solver result structure (`FragmentSolution`,
   `ScratchLayout`, `CpuTarget`) and must not reintroduce generator-specific
   template building, ad hoc `build*Sequence` helpers, or alternate lowering
   paths. If a shape needs special handling, that belongs in the producer
   table or the macro-edge inventory; the coordinator only assembles the final
   template from the solved graph result.

A direct corollary of rules 1–4:

> **No function in the generation pipeline returns `AsmFragmentTemplate`,
> `MicroOps`, or any `Sequence` type — except the single solution-lowering
> coordinator `AsmFragmentSolutionLowerer`. The template builder is a pure
> lowering boundary from solved A* output to final ASM, not a second search
> engine or a per-generator formatter.**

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
Goal-builder visitor                 AST → FragmentGoal
                                     (start MachineState + goal MachineState
                                      + bindings + cpu)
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
ScratchLayout.fromSolution()         collect ScratchSlots used by winning path;
                                     assign consecutive ZP addresses from the
                                     cpu's scratch base
    │
    ▼
AsmFragmentSolutionLowerer           SOLE function in the generator that
                                     produces an AsmFragmentTemplate.
                                     Lowers MicroOps → ASM via CpuTarget.lower,
                                     resolving ZpScratch → ZpLit through
                                     ScratchLayout.
    │
    ▼
AsmFragmentTemplate                  final result — cacheable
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
- It leaves all unconstrained locations as `Unknown`.
- It does **not** prescribe instruction order, temporary registers, scratch
  layout, or staging strategy. Those are solver decisions.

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
6. the final ASM after scratch resolution and lowering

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
  | IndexedLoad(ValueSlot ptr, ValueSlot idx)    // *(ptr + idx)
  | ByteOf(ValueSlot v, int byteIndex)           // byte n of a wider value
  | WordValue(ValueSlot lo, ValueSlot hi)        // composed multi-byte value
  | CompareResult(CmpOp op, ValueSlot l, ValueSlot r, boolean signed)
  | BranchTaken(BranchCond cond)                 // first-class jump goal
```

Notes:

- **`DerefLoad` is folded into `IndexedLoad(ptr, Const(0))`** — there is no
  separate variant; the producer for `IndexedLoad` already handles the case.
- `WordValue` lets multi-byte assignment, byte-extraction, and pointer
  composition all share one composable shape.
- `CompareResult` + `BranchTaken` make conditional jumps and signed/unsigned
  comparisons first-class A* goals — the previous `build*CompareSequence`
  helpers (~10 of them) collapse into producers for these two variants.

`ValueSlot.matches(goal)` is structural: an `Unknown` goal matches anything;
all other variants match by recursive equality of components.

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
| `Const(0)` in `MemKey.*` | `stz` (if available), else `lda #0; sta` | `Const(0)` in A (for the fallback) |
| `Result(op, l, r)` in A | `adc/sbc/and/ora/eor` (carry-paired for ADC/SBC); self-op `asl A` for `Result(PLUS,a,a)` | `l` in A, `r` in some addressable form (Imm, Abs, Zp, Scratch) |
| `Shifted(op, k, v)` in A | `asl A` / `lsr A` / `rol A` / `ror A` (k times — A* discovers k via repeated edges; `Shifted.count` accumulates) | `Shifted(op, k-1, v)` in A, *or* `v` in A for `k=1` |
| `Shifted(op, k, v)` in memory | `asl mem` / `lsr mem` / `rol mem` / `ror mem` | `Shifted(op, k-1, v)` at the same `MemKey`, *or* `v` at it for `k=1` |
| `IndexedLoad(ptr, idx)` in A | `lda b,X` / `lda b,Y` / `lda (zp),Y` | `ptr` available in the matching `MemKey` (`Binding` for absolute-indexed, `Scratch`/`ZpBinding` for `(zp),Y`); `idx` in X or Y |
| `ByteOf(v, n)` in register | `lda b+n` / `lda scratch+n` | `v` materialized at the source `MemKey` so that byte `n` is addressable |
| `WordValue(lo, hi)` at `MemKey.Binding(b)` | composes `Binding(b)` ← `lo` and `BindingOff(b,1)` ← `hi` as two sub-goals | `lo` and `hi` producible |
| `CompareResult(op, l, r, signed)` in flags | `cmp r` (unsigned) / `sec; sbc r` (signed) plus per-op `eor #$80` for signed ordering | `l` in A (or X/Y for `cmp`), `r` in some addressable form |
| `BranchTaken(cond)` (control-flow goal) | `bne` / `beq` / `bcc` / `bcs` / `bpl` / `bmi` / `bvc` / `bvs` | the corresponding `CompareResult` or `Result` was the most recent flag-setting op |

### Macro-edge inventory

A **macro-edge** is a `FragmentEdge` whose `ops` list contains more than
one `MicroOp`. Each entry below earns its place by the
**provable-invariance criterion**: every minimum-cost A* path that contains
*any* one of the listed instructions also contains *all* of them, so
splitting the macro into atomic edges only inflates the search frontier
without ever changing the chosen path.

| Macro-edge | Ops | Atomic w.r.t. | Replaces (old name) |
|---|---|---|---|
| Carry-paired ALU | `clc; adc` / `sec; sbc` | carry-flag preconditioning of the consuming op | inline carry setup in the old `addAluMem` / `addAluImm` |
| 2-byte pointer stage | `lda b; sta zps; lda b+1; sta zps+1` (or `Y`-via variants) | "pointer used or not used" — both stores dead unless both run, both loads dead unless both stores run | `derefMemPreamble`, `derefMemYPreamble`, `BuildZpPtrFromMem` |
| `(zp),y` deref load with constant index | `ldy #k; lda (zp),y` | constant index always co-loaded with the deref it parameterises | `derefZpPreamble` |
| Save-restore via ZP scratch | `stx zps; …; ldx zps` (X↔Y, or A spill) | the matching reload is dead code without the matching save | `scratchTransferSequence` |
| Multi-byte carry-chain ALU step | `lda b+n; adc r+n; sta d+n` | once byte 0 is committed, byte n is forced by carry-chain integrity (one macro per byte beyond the first) | per-byte expansion inside `buildByteAluSequence` |
| Compare + branch terminator | `cmp r; b{cc,cs,eq,ne}` (signed: `sec; sbc r; bvc/bvs; b{pl,mi}`) | flag-set must immediately precede the branch consuming it | `addUnsignedBranches`, `buildSignedCompareSequence` |
| Multi-byte equality short-circuit | `lda b; cmp r; bne done; lda b+1; cmp r+1; bne done; …` | every byte-compare past the first is dead unless its predecessor matched | `buildMultiByteEqNeqSeq` |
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
- **`scratchTransferSequence`** (X→Y via `$ff`) → save-restore macro-edge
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

## [FRAG-MICROOP] MicroOp — one atomic CPU instruction

`MicroOp` is a sealed interface. Each variant represents exactly one CPU
instruction after `CpuTarget.lower()`. **No raw `String` operands. No
register names hardcoded into type names. No "primitive vs wide" split.**

### Load / Store

```
Load(RegisterId reg, Addr src, int byteWidth)
Store(RegisterId reg, Addr dst, int byteWidth)
StoreZero(Addr dst, int byteWidth)
```

### ALU (A ← A op src)

```
Adc(Addr src, int byteWidth)
Sbc(Addr src, int byteWidth)
And(Addr src, int byteWidth)
Ora(Addr src, int byteWidth)
Eor(Addr src, int byteWidth)
```

### Shift / Rotate

```
Asl(Addr target, int byteWidth)
Lsr(Addr target, int byteWidth)
Rol(Addr target, int byteWidth)
Ror(Addr target, int byteWidth)
```

`target = Reg(A)` ⇒ accumulator form.

### Inc / Dec

```
Inc(Addr target, int byteWidth)
Dec(Addr target, int byteWidth)
```

`target = Reg(X)` ⇒ `inx/dex`; `Reg(Y)` ⇒ `iny/dey`; `Reg(A)` ⇒
`clc; adc #1` carry pair.

### Compare

```
Cmp(RegisterId reg, Addr src, int byteWidth)
```

### Transfer / Stack / Flags

```
Transfer(RegisterId src, RegisterId dst)
Push(RegisterId reg)   Pull(RegisterId reg)   PushFlags()   PullFlags()
Clc()  Sec()  Cld()  Sed()  Cli()  Sei()  Clv()
```

### Control flow

```
Branch(BranchCond cond, LabelRef label)
Label(LabelRef label)
```

### Escape hatch

```
RawAsm(String asm)
```

`RawAsm` is the **last resort** for non-graph emission paths only (e.g. the
legacy direct-ASM fragment generators in `AsmFragmentTableGenerator`,
`AsmFragmentSequencePatterns`, `AsmFragmentIndexedDerefOps`). **No graph
edge may ever carry a `RawAsm`.** Both `FragmentEdge` and
`ByteAssignGraphEdge` enforce this structurally:

- The only ways to build a `FragmentEdge` are
  `new FragmentEdge(pre, trans, MicroOps)` and
  `new FragmentEdge(pre, trans, MicroOp, Cpu65xx)` — both require a
  cost-bearing `MicroOps`, and cost is derived from each op's
  `MicroOp.info(cpu)`. `RawAsm.info(cpu)` returns `null`, so a `RawAsm`
  cannot be added to a `MicroOps.builder(cpu)` / `MicroOps.of(cpu, …)` —
  the builder throws `IllegalArgumentException`.
- The legacy `FragmentEdge(pre, trans, List<MicroOp>, bytes, cycles, clobber)`
  constructor and the `MicroOps.ofExplicit(…)` escape hatch have been
  **removed**. To flatten a solver path of cost-bearing edge payloads,
  use `MicroOps.concat(Iterable<MicroOps>)` — it sums already-known costs
  without per-op CPU lookup.
- All scratch in the graph layer goes through `ZpScratch(slot)` — never a
  hardcoded ZP literal (`$ff`, `$fe`, `$fd`).

Z/B register paths (extended MEGA65 / CSG 4510 registers) use typed
`MicroOp.Load(Z, …)`, `MicroOp.Store(Z, …)`, `MicroOp.Transfer(A, Z)`,
etc., resolved on the active CPU just like A/X/Y.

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
| `ZpScratch(ScratchSlot slot)` | `$fe` (resolved at lowering) | abstract ZP scratch slot |
| `ZpScratchOff(ScratchSlot slot, int n)` | `$ff` | scratch slot + offset (e.g. hi byte) |
| `ZpScratchIndIdx(ScratchSlot slot, RegisterId reg)` | `($fe),y` | scratch indirect indexed |
| `ZpLit(int addr)` | `$fe` | post-resolution form — never appears in MicroOps before lowering |
| `ZpLitIndIdx(int addr, RegisterId reg)` | `($fe),y` | post-resolution form |

**Removed legacy variants:** `Acc`, `AbsIdxX`, `AbsIdxY`, `ZpIndY`,
`ZpIndYLit`, `ImmStr`. The parameterized forms above replace all of them.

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

3. Solution found
   ScratchLayout.fromSolution(solution, cpu.scratchBase()) collects all
   ScratchSlots in emission order and assigns consecutive ZP addresses
   from the cpu's scratch base (e.g. $fc upwards).

4. Lowering
   AsmFragmentSolutionLowerer + CpuTarget.lower(MicroOps, ScratchLayout)
   resolve ZpScratch(slot)         → ZpLit(layout.addressOf(slot))
            ZpScratchOff(slot, n)  → ZpLit(layout.addressOf(slot) + n)
            ZpScratchIndIdx(s, r)  → ZpLitIndIdx(layout.addressOf(s), r)
   then emit ASM as normal.
```

### Classes

```
record ScratchSlot(int index, int byteSize) {}

class ScratchAllocator {
    ScratchSlot alloc(int byteSize);
    ScratchSlot alloc1();
    ScratchSlot alloc2();   // pointer-sized convenience
}

class ScratchLayout {
    static ScratchLayout EMPTY;
    static ScratchLayout fromSolution(FragmentSolution sol, int baseAddr);
    int addressOf(ScratchSlot slot);
    int addressOf(ScratchSlot slot, int offset);
}
```

### Rules

- `ZpScratch` / `ZpScratchOff` / `ZpScratchIndIdx` are the **only** `Addr`
  variants that carry a `ScratchSlot`.
- `ZpLit` / `ZpLitIndIdx` are post-resolution forms. They never appear in
  any `MicroOp` produced by the graph layer; they appear only inside
  `CpuTarget.lower()` after `ScratchLayout` has resolved the slot.
- Two fragments cannot share scratch slots; each `FragmentSolution` gets
  its own `ScratchLayout`.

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

```
Result cache:  (signature, cpu, policy)  →  AsmFragmentTemplate
```

```java
record CacheKey(String signature, CpuTarget cpu, FragmentGraphPolicy policy) {}
```

There is no separate "graph cache" stage; the producer table is purely
functional and rebuilt per solve. Caching one solved template per
`(signature, cpu, policy)` covers the vast majority of repeated work.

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

### Per-test verbose output (mandatory)

**Every test case in the generation test suite emits, on success,
a three-part verbose record to the test log:**

1. **Signature string** — the exact input the generator was asked to
   produce, e.g. `vbuaa=vbuxx_plus_vbuyy`.
2. **Resulting assembler** — the lowered `AsmFragmentTemplate` body, exactly
   as it would appear in the compiled output, with `ZpScratch(slot)`
   already resolved to concrete ZP addresses.
3. **Mermaid graph** — a `mermaid` code block visualising the winning
   `FragmentSolution`. Nodes are `MachineState` snapshots along the path;
   edges are `FragmentEdge`s labelled with their `MicroOp` (primitive) or
   bracketed `MicroOp` list (macro-edge), plus their `bytes`/`cycles`
   cost. The graph is the full path from start state to goal-satisfying
   state, not the entire explored frontier — that keeps it readable while
   still showing exactly which macro-edges and which primitives composed
   the solution.

Example skeleton (one test record):

```
=== TEST: vbuaa=vbuxx_plus_vbuyy ===
signature: vbuaa=vbuxx_plus_vbuyy
asm:
    txa
    sty $fc
    clc
    adc $fc
mermaid:
```mermaid
flowchart LR
    S0["A=?, X=xval, Y=yval, C=?"] --"Transfer(X→A) [1B/2cy]"--> S1
    S1["A=xval, X=xval, Y=yval"]   --"Store(Y, ZpScratch(s0)) [2B/3cy]"--> S2
    S2["A=xval, …, mem[s0]=yval"]  --"⟨Clc; Adc(ZpScratch(s0))⟩ [3B/5cy] (macro: carry-paired ALU)"--> S3
    S3["A=Result(PLUS,xval,yval)"]
```
=== END ===
```

The Mermaid output makes design regressions visible at a glance: a
suddenly longer path, a macro-edge that no longer fires, or a producer
that picked an unexpected route all show up in diff against the
checked-in test-record snapshot.

**Implementation:** `SynthesisGraphMermaidExporter` (existing class)
emits the graph; tests that use the generator pass through a small helper
(`AsmFragmentTestRecord.write(signature, solution, layout, lowered)`) so
that the three-part record format is consistent across every test
class.

### Test classes

- **`TestFragments`** — end-to-end integration test, all known signatures
  vs reference output. **Final gate.** Each signature in the corpus
  contributes one verbose record; the suite fails if any signature in the
  legacy hand-coded `.asm` corpus cannot be reproduced by the generator
  (see `[FRAG-COMPLETENESS]`).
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
- Completed items should stay documented, but stale blockers must be removed as
  soon as a current codebase scan proves they are gone.

### Stage 1 — Foundation: typed `MemKey`

**Goal:** eliminate string-encoded memory keys throughout the graph layer.

- [x] Create sealed interface `MemKey` with variants `Binding`,
      `BindingOff`, `Scratch(ScratchSlot)`, `ScratchOff(ScratchSlot, n)`
      in `…fragment.synthesis.graph`.
- [x] Convert `MachineState.memSlots` from `Map<String,ValueSlot>` to
      `Map<MemKey,ValueSlot>`. Remove the `SCRATCH_0/1/2` string
      constants and the `@byte-off:` decoder.
- [x] Update `getMem`, `withMem`, `memSlotKeys`, `satisfies`,
      `goalProgress`, `containsSubterm`, `containsMatchingShifted` to
      use `MemKey`.
- [x] Provide a `MemKey.Binding(name)` adapter at every callsite that
      currently passes a `String` (one-liner; synthesis internals
      untouched). Implemented via compatibility adapters on
      `MachineState.getMem(String)` / `MachineState.withMem(String)` and
      `MemKey.fromLegacy(...)`.
- [x] Update `FragmentEdgeProvider`, `FragmentGoal`, `FragmentSolution`,
      `TestFragmentAStarSolver` to compile against the new type.
- [x] **Exit criterion:** full build + `mvn test` green; no string keys
      remain in `MachineState` / `FragmentGoal`.
      **Current scan (2026-05-21):** the former compatibility seams
      `MemKey.fromLegacy(...)`, `MachineState.getMem(String)`, and
      `MachineState.withMem(String)` are no longer present in
      `src/main/java`.

### Stage 2 — Sub-term grammar extension

**Goal:** add the `ValueSlot` variants needed to express compare/branch
and multi-byte goals as A* sub-terms.

- [x] Add `Const(int)`, `WordValue(lo, hi)`, `CompareResult(op, l, r,
      signed)`, `BranchTaken(BranchCond cond)` to `ValueSlot`.
- [x] Fold `DerefLoad(ptr)` into `IndexedLoad(ptr, Const(0))`; remove
      the `DerefLoad` variant.
- [x] Update every `instanceof` / `switch` over `ValueSlot` (in
      `MachineState`, `FragmentEdgeProvider`, `ValueSlot.matches`,
      `ValueSlot.collectBindings`, etc.) to handle the new variants.
- [x] Add unit tests for each new variant's structural matching.
      **Completed (2026-05-21):** `TestValueSlotMatching` now covers
      structural `matches()` behavior for `Const`, `WordValue`,
      `CompareResult`, and `BranchTaken`.
- [ ] **Exit criterion:** full build + `mvn test` green; the new variants
      exist but are not yet produced by any edge.

### Stage 3 — `ValueProducerTable` skeleton + primitive producers

**Goal:** introduce the producer-table dispatch and migrate the easy half
of the producers from `FragmentEdgeProvider`.

- [x] Create `ValueProducerTable` skeleton keyed on `ValueSlot` demand
      categories (`Binding`, `Const`, `Result`, `Shifted`) and unsatisfied
      goal-subterm analysis.
- [x] Implement primitive producers for `Binding` (loads/stores/imm),
      `Const`, `Result(op, l, r)` (carry-paired ALU as the first
      macro-edge), `Shifted(op, k, v)`.
      **Stage-3 completion note:** producer dispatch is now centralized in
      `ValueProducerTable` (`ProducerRequest` + `ProducerKind` +
      `shouldEmit*Producer()`); concrete edge construction still uses the
      existing helper methods in `FragmentEdgeProvider` as an intentional
      compatibility seam until Stage 4 extraction.
- [x] Wire `FragmentEdgeProvider.outgoing(state, goal)` to walk the goal
      tree, collect unsatisfied sub-terms, and dispatch through the
      table skeleton for demand-gated emission (now driven by
      `ProducerRequest` kind checks). Keep the old enumeration path alive
      for variants not yet migrated (parallel run).
- [x] Add initial producer-table unit tests (`TestValueProducerTable`) for
      request extraction and demand flags (`Binding`/`Const`/`Result`/
      `Shifted`).
- [x] **Exit criterion:** byte-assign / byte-ALU tests still green; A*
      now reaches their solutions via the producer-table dispatch layer
      (with legacy edge builders as the temporary Stage-3 compatibility
      backend).

### Stage 4 — Atomic-edge purge + macro-edge inventory

**Goal:** delete the multi-instruction fused edges that bypass the
producer table; reintroduce them as typed macro-edges per the inventory
in `[FRAG-PRODUCERS]`.

- [x] In `FragmentEdgeProvider`, delete `addScratchTransfer`,
      `addAluScratchRegister`, `addPreambledLoadEdge`,
      `addPreambledAluEdge`, the `EncodedBindingSpec`/`PreambleOp`/
      `AddrType`/`LoadClassSpec`/`AluClassSpec` records, all `BIND_*`
      constants, and `decodeBinding`.
      **Completed (2026-05-16):** all named legacy emitters, helper records,
      `BIND_*` constants and `decodeBinding` are gone from `FragmentEdgeProvider`.
      Scratch-transfer/scratch-ALU and indexed/deref paths emit typed `MicroOp`
      edges using `Addr.ZpScratch*()`; the old encoded-binding/preamble dispatch
      path and its support records are removed. Indexed/deref load+ALU emitters
      are owned by `ValueProducerTable` and invoked from `FragmentEdgeProvider`
      as producer-table calls. Every edge is built via the cost-aware
      `MicroOps.builder(cpu)` / `MicroOps.of(cpu, …)` factories — no `RawAsm`,
      no `ofExplicit`, no legacy 6-arg `FragmentEdge` constructor (all removed,
      see `[FRAG-MICROOP]` *Escape hatch*). The only remaining seam is binding
      iteration, which still accepts legacy string keys and normalizes via
      `MemKey.fromLegacy(...)`; this is now scoped to that single call site
      and does not affect edge construction.
- [x] Implement the macro-edges from `[FRAG-PRODUCERS]` (2-byte pointer
      stage, `(zp),y` with constant index, save-restore via scratch,
      multi-byte carry-chain step, compare+branch terminator, multi-byte
      equality short-circuit, index-via-A staging) as producer entries
      that emit `FragmentEdge` values whose `ops` list has length > 1.
      **Progress (2026-05-15):** implemented in the
      `ValueProducerTable` compatibility seam and dispatched from
      `FragmentEdgeProvider`: pointer-stage + consume,
      save/restore-Y pointer deref, `(zp),y` constant-index preamble,
      index-via-transfer staging macro-edges, and a compare+branch
      terminator macro-edge emitter. Emission is demand-gated by
      goal binding references to reduce irrelevant special-binding expansion.
      Completed inventory now also includes multi-byte carry-chain step and
      multi-byte equality short-circuit emitters in
      `ValueProducerTable`.
- [x] Each macro-edge producer carries a Javadoc **invariance argument**
      explaining why splitting it cannot improve any solution.
      **Progress (2026-05-15):** completed for all currently implemented
      Stage-4 macro-edge producers in `FragmentEdgeProvider` and
      `ValueProducerTable` (scratch transfer/ALU, index-via-transfer,
      deref pointer-stage load/ALU families).
- [x] **Exit criterion:** indexed-load / deref tests still green; no
      `*Preamble` code or string-encoded bindings remain.
      **Current scan (2026-05-21):** `git grep` for `*Preamble`,
      `EncodedBindingSpec`, `decodeBinding`, `MemKey.fromLegacy`, legacy
      `MachineState.getMem(String)` / `withMem(String)`, and related binding
      adapters now returns zero matches in `src/main/java`.

#### Stage 4 verification snapshot (updated 2026-05-21)

- Legacy seam grep no longer matches for the removed string-binding / preamble
  layer in `src/main/java`.
- Stage-3 helper cleanup status:
  - Removed unused `ValueProducerTable.ProducerDemand` / `analyze()` API.
  - Kept `ProducerRequest` + `shouldEmit*Producer()` as the active demand gate.
  - `shouldEmitBindingProducer()` now uses MemKey-first dispatch only; legacy
    string overload removed after callsites/tests migrated to typed
    `MemKey` (`Binding`/`BindingOff`).
  - `MicroOp` now exposes CPU-opcode resolution for primitive ops; indexed/branch
    producer paths in `ValueProducerTable` use `microOp.opcode(cpu)` instead of
    local mnemonic lookup helpers.
  - Indexed ALU producers now use dedicated opcode lookup helper
    `aluOpcode(cpu, aluOp, mode)` to centralize mnemonic mapping.
  - Fixed indexed ALU applicability checks to validate `canApplyAlu()` against
    the actual computed right operand (not `A`), and added a deref-mem
    macro-edge regression test in `TestFragmentAStarSolver`.
- Focused graph tests were executed:
  - `mvn "-Dtest=dk.camelot64.kickc.fragment.synthesis.graph.TestValueProducerTable,dk.camelot64.kickc.fragment.synthesis.graph.TestFragmentAStarSolver" test`
  - Current result: **BUILD SUCCESS** (focused suite green).

### Stage 5 — Solver upgrades

**Goal:** scale the A* search to complex fragments without per-pattern
hacks.

- [x] Replace `goalProgress` with admissible
      `h(state) = Σ minCostToProduce(unsatisfied subterm)`,
      precomputed per goal from the producer table (primitive + macro).
      **Completed (2026-05-17):** new `SubtermCostEstimator` class computes h
      per goal at solver startup; `FragmentAStarSolver.Entry` now carries `h`
      (admissible heuristic) instead of `progress`; priority order is
      `f = bytes + h` ASC. `MachineState.goalProgress()` removed.
- [x] Add **value-superset dominance pruning** with a coarse
      register-signature index over `bestCosts`.
      **Completed (2026-05-17):** `FragmentAStarSolver` maintains a
      `dominanceIndex: Map<Integer, List<DomEntry>>` keyed on register-occupancy
      bit-signature (7 bits, 128 buckets). `isDominated()` enumerates superset
      signatures via complement-subset iteration. `SolveStats` gained a
      `dominancePruned` counter. `TestDominancePruning` test class created and
      green.
- [x] Drop `GoalAnalysis` flags (`needsShifts`, `needsIndexedLoads`,
      `needsComputedIndex`, `writableMemBindings`,
      `firstUnsatisfiedGoalMemBinding`, `isActiveMultiByteBinding`).
      The sub-goal frontier is now the universal relevance gate.
      **Completed (2026-05-17):** `GoalAnalysis` inner class deleted from
      `FragmentEdgeProvider`; `outgoing()` now derives all dispatch flags from
      `producerRequests` + direct `goalState` queries. `ValueProducerTable`
      gained `INDEXED_LOAD` and `COMPUTED_INDEX` `ProducerKind` enum values with
      corresponding `shouldEmitIndexedLoadProducer()` /
      `shouldEmitComputedIndexProducers()` helpers.
- [x] **Exit criterion:** all existing graph-solver tests green; new
      `TestDominancePruning` test green; per-test runtime ≤ previous
      baseline.
      **Completed (2026-05-17):** Full focused suite green —
      `TestFragmentAStarSolver` 38/38, `TestDominancePruning` 14/14,
      `TestValueProducerTable` 9/9. No regressions.

### Stage 6 — Scratch lifecycle repair (code-level rework)

**Goal:** repair scratch-slot allocation, tracking, layout, and lowering so the
implementation fully matches `[FRAG-SCRATCH]`.

#### Stage 6 summary

Stage 6 is complete.

The stage closed the remaining implementation gap between the typed scratch
design and the live generator/solver path. Scratch slots are now allocator
driven, pointer-building micro-ops carry their slot identity through lowering,
layout resolution is unified behind `ScratchLayout.fromSolution(...)`, and the
old literal / legacy scratch forms are gone from live synthesis code.

#### Completed in code

- `FragmentEdgeProvider.outgoing()` now uses `ScratchAllocator`, and the old
  static graph scratch constants are removed.
- `MicroOp.BuildZpPtrFromMem` now carries a `ScratchSlot`, and
  `CpuTargetMos6502` lowers it through the active `ScratchLayout`.
- `ScratchLayout.fromSolution(...)` is the single active scratch-layout factory.
- `ScratchLayout.collectSlots()` includes composite scratch-carrying ops.
- Hardcoded scratch-literal generation paths were replaced with typed scratch
  operands and micro-ops.
- `BuildZpPtrAt` has been removed.
- `Addr.ZpIndYLit` has been removed.
- The old `fromSequence*` scratch-layout paths have been removed.
- `TestScratchSlotCoherence` was added to assert that repeated references to
  the same logical scratch role reuse the same `ScratchSlot` object.

#### Focused validation

The following focused tests were run green for this stage:

- `TestScratchSlotCoherence`
- `TestFragmentAStarSolver`
- `TestDominancePruning`
- `TestValueProducerTable`

#### Exit criteria status

- [x] Allocator-driven scratch slot creation is in place.
- [x] Pointer-building ops participate in scratch-layout resolution.
- [x] Live synthesis code no longer relies on `BuildZpPtrAt`.
- [x] Live synthesis code no longer relies on `Addr.ZpIndYLit`.
- [x] Legacy `fromSequence*` scratch-layout factories are gone.
- [x] Scratch-slot identity reuse is covered by a dedicated architectural test.
- [x] Focused graph regression coverage is green.

#### Deferred beyond Stage 6

Broader generator migration and remaining lowering centralization belong to the
later stages below; they are no longer blockers for Stage 6 itself.

### Stage 7 — Central solution-lowering coordinator

**Goal:** consolidate the generic `FragmentSolution → AsmFragmentTemplate`
lowering into one central builder; enforce the no-templates corollary in code.

**Stage 7 summary:** this stage removed the old “mini-coordinator per generator”
pattern. Final `AsmFragmentTemplate` construction is now centralized in
`AsmFragmentSolutionLowerer`; the legacy `AsmFragmentSequencePlan` boundary is
gone; synthesis-package template construction and `.toTemplate()` lowering calls
have been removed. What remains for later stages is not lowering centralization,
but generator migration: expressing every shape as `FragmentGoal` and retiring
the residual regex/template-generation stack.

**Stage 7 mismatch audit:** the solver pipeline already returns a solved
`FragmentSolution`, but the codebase still has multiple places where template
construction leaks out of the lowering boundary. Stage 7 closes those leaks by
moving every `AsmFragmentTemplate` construction behind one coordinator and by
deleting the last non-coordinator template-returning APIs.

| Where the mismatch is | What is wrong | What must be fixed |
|---|---|---|
| `AsmFragmentSequencePlan.toTemplate()` | A non-coordinator class returns `AsmFragmentTemplate` directly, so lowering is split across the pipeline. | **Fixed:** `AsmFragmentSequencePlan` deleted; all former callers now invoke `AsmFragmentSolutionLowerer.lower(...)`. |
| `AsmFragmentByteAssignmentGenerator` (`≥ 20` `new AsmFragmentTemplate(...)` sites) | Template assembly still happens inside a generator class instead of from the solved graph result. | **Partially fixed:** direct constructor calls are centralized through `AsmFragmentSolutionLowerer.template(...)`; full goal-builder migration stays in Stage 8. |
| `AsmFragmentTableGenerator` (`lines 552, 578, 609, 614, 619, 633, 660, 696, 1016, 2178, 2189`) | This class still mixes generator logic with final template construction. | **Partially fixed:** all direct constructor sites now route through `AsmFragmentSolutionLowerer`; the class still returns templates and will be structurally simplified in Stage 8. |
| `AsmFragmentMultiByteAssignmentGenerator` (`lines 171, 225, 320, 359, 401, 458`) | Multi-byte shapes still emit templates from within the generator instead of expressing the shape as `FragmentGoal`. | **Partially fixed:** direct constructor and sequence-plan lowering removed; remaining generator-side template return signatures move in Stage 8. |
| `AsmFragmentIndexedDerefLoadGenerator` (`line 58`) | A direct template return bypasses the shared solver-result lowering path. | **Fixed for lowering:** all direct construction now routes through `AsmFragmentSolutionLowerer.template(...)` / `.lower(...)`. |
| `AsmFragmentTemplateSynthesisRuleRegex` (`line 151`) | The regex synthesis stack is still a parallel template-assembly path. | **Partially fixed:** constructor leakage is centralized through `AsmFragmentSolutionLowerer.template(...)`; full stack deletion remains Stage 9. |

The key rule for this stage is: **if the code is not the central lowering
coordinator, it must not assemble `AsmFragmentTemplate` at all.** Generators
must only describe the problem in terms of `FragmentGoal`; the A* solver then
returns the `FragmentSolution`, and the coordinator turns that result into the
final template.

#### Stage 7 implementation snapshot (2026-05-19)

Completed in code during this turn:

- Added `AsmFragmentSolutionLowerer` as the single synthesis-package class that
  constructs `AsmFragmentTemplate`.
- Deleted `AsmFragmentSequencePlan` and removed every synthesis-package
  `toTemplate()` call site.
- Converted the legacy indexed/deref plan producers in
  `AsmFragmentIndexedDerefOps` from `AsmFragmentSequencePlan` returns to plain
  `MicroOps`, so there is no longer a fake coordinator type sitting between the
  producers and final lowering.
- Rewired all former sequence-plan consumers (`AsmFragmentAssignmentGenerator`,
  `AsmFragmentConditionalJumpGenerator`, `AsmFragmentIndexedDerefAssignmentGenerator`,
  `AsmFragmentIndexedDerefCopyGenerator`, `AsmFragmentIndexedDerefLoadGenerator`,
  `AsmFragmentMultiByteAssignmentGenerator`, `AsmFragmentTableGenerator`) to call
  `AsmFragmentSolutionLowerer.lower(...)` directly.
- Centralized every remaining synthesis-package `new AsmFragmentTemplate(...)`
  site behind `AsmFragmentSolutionLowerer.template(...)`, including the legacy
  `AsmFragmentTemplateSynthesisRuleRegex` path.
- Updated `AsmFragmentGraphDirectGoals.solveGoalToAsm()` to lower solved graph
  output through the central lowerer instead of duplicating scratch-layout + CPU
  lowering logic inline.
- Added architectural test `TestNoTemplateLeaks` to lock in the removal of
  `AsmFragmentSequencePlan`, `toTemplate()`, and direct template construction
  outside `AsmFragmentSolutionLowerer`.

Removed code (deleted, not merely deprecated):

- `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSequencePlan.java`
- the `AsmFragmentSequencePlan.toTemplate()` lowering path
- the dead `AsmFragmentSequencePlan.withScratch(...)` helper

Removed legacy patterns from live synthesis code:

- every synthesis-package `new AsmFragmentTemplate(...)` outside
  `AsmFragmentSolutionLowerer`
- every synthesis-package `.toTemplate(...)` call
- every synthesis-package reference to `AsmFragmentSequencePlan`

This is an intentional simplification step: Stage 7 does **not** yet convert all
generators into goal builders — that is Stage 8 — but it does remove the old
"mini-coordinator per generator" pattern. The remaining generators may still
return `AsmFragmentTemplate`, but they now do so only by delegating final
construction to the central lowerer instead of assembling templates directly.

**Stage 7 executed action plan:**

- [x] **Create `AsmFragmentSolutionLowerer` as the central coordinator.**
      Signature family implemented for `FragmentSolution`, `MicroOps`, and
      already-built ASM body strings, with `ScratchLayout` + CPU lowering
      centralized in one place.

- [x] **Delete the legacy `AsmFragmentSequencePlan` boundary.**
      `AsmFragmentSequencePlan.java`, its `toTemplate()` path, and the dead
      `withScratch(...)` helper were removed.

- [x] **Rewire former sequence-plan consumers to the central lowerer.**
      `AsmFragmentAssignmentGenerator`, `AsmFragmentConditionalJumpGenerator`,
      `AsmFragmentIndexedDerefAssignmentGenerator`,
      `AsmFragmentIndexedDerefCopyGenerator`,
      `AsmFragmentIndexedDerefLoadGenerator`,
      `AsmFragmentMultiByteAssignmentGenerator`, and
      `AsmFragmentTableGenerator` now call
      `AsmFragmentSolutionLowerer.lower(...)` directly.

- [x] **Convert indexed/deref plan producers from `AsmFragmentSequencePlan` to `MicroOps`.**
      `AsmFragmentIndexedDerefOps` no longer returns a fake coordinator type; it
      now returns `MicroOps` directly for the legacy non-graph paths that still
      exist.

- [x] **Centralize synthesis-package template construction.**
      All synthesis-package `new AsmFragmentTemplate(...)` sites now route through
      `AsmFragmentSolutionLowerer.template(...)`, including
      `AsmFragmentTemplateSynthesisRuleRegex`.

- [x] **Remove duplicated graph-result lowering logic.**
      `AsmFragmentGraphDirectGoals.solveGoalToAsm()` now lowers through the
      central coordinator instead of duplicating scratch-layout + CPU-lowering
      mechanics inline.

- [x] **Add `TestNoTemplateLeaks`.**
      The architectural guard asserts there are no synthesis-package
      `AsmFragmentSequencePlan` references, `.toTemplate()` calls, or direct
      `new AsmFragmentTemplate(...)` sites outside `AsmFragmentSolutionLowerer`.

- [x] **Validate the refactor.**
      The Stage 7 refactor was compiled and the focused graph / fragment
      regression suite was run green.

- [x] **Rewire `AsmFragmentTemplateSynthesizer` behind a single coordinator seam.**
      `AsmFragmentTemplateSynthesizer` is now only the public façade. Its entry
      points all delegate through `AsmFragmentGenerationCoordinator`, which owns
      the canonical `parse → generate` hand-off and keeps that wiring out of the
      façade. The remaining generator-by-generator `goal → solve → lower`
      migration still lives below that seam and continues in Stage 8.


### Stage 8 — Generator visitor migration (one shape per turn)

**Goal:** convert every `AsmFragment*Generator` from
template-emitting to `FragmentGoal`-building. Each sub-stage is one
generator class to keep diffs reviewable.

**Stage-8 principle:** a generator is not done when it merely routes its final
body through `AsmFragmentSolutionLowerer`. It is done only when each signature
shape is expressed as a `FragmentGoal`, the solve emits only the necessary edge
ingredients for that goal, and the resulting path remains explainable in terms
of `FragmentGoal` → emitted `FragmentEdge`s → chosen `FragmentSolution`.

**Current scan note (2026-05-21):** after Stage 7, the stale work is no longer
"remove direct `new AsmFragmentTemplate(...)` construction" or remove
`AsmFragmentSequencePlan`; that cleanup is already done. Stage 8 is now about
eliminating the remaining `AsmFragmentSolutionLowerer.template/lower(...)`
escape hatches, prep-body/tail-body stitching, and `MicroOps` helper families
that still bypass the selective goal-driven solve.

- [ ] 8a. `AsmFragmentByteAssignmentGenerator.generateBinary/Unary/Simple/
      ByteUnaryAssignment/ByteShiftAssignment/CompareBoolAssignment` →
      goal builders.
      **Current status (scan 2026-05-21):**
      `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentByteAssignmentGenerator.java`
      no longer contains the earlier helper fossils `toHybridTemplate()`,
      `buildComputedIndexedLoadOps()`, `buildOuterIndexValueOps()`,
      `buildNestedQDerefConstPointerOps()`, or
      `buildNestedQDerefConstLoadOps()`. However, it still assembles hybrid
      prep-body/tail-body results through `solveTrivialRegisterPrep(...)`,
      `lowerHybridTailBody(...)`, `combineHybridBody(...)`, and multiple
      `AsmFragmentSolutionLowerer.template(...)` exits. Stage 8a is only done
      when those routes become single `FragmentGoal` solves whose candidate
      edges are emitted selectively from the goal.
      **Progress (2026-05-21):** the former unsigned nested-indexed `PLUS`
      helper slice no longer lives in the byte-assignment generator; the two
      `pbuz*_derefidx_*_plus_pbuz*_derefidx_(...)` shapes now solve through
      typed graph macro-edges instead of the old hybrid fallback block.
      The same is now true for the previously scripted nested `BAND` / `BXOR`
      shapes backed by computed-index and nested-`q` deref helpers. The
      remaining computed-index `BOR` helper slice was also removed; its
      accumulator/zeropage/double-computed forms now solve through graph-side
      macro-edges instead of a byte-generator fallback.
- [ ] 8b. `AsmFragmentMultiByteAssignmentGenerator` → goal builder using
      `WordValue`/`ByteOf`.
      **Current status (scan 2026-05-21):**
      `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java`
      no longer has its own local `MicroOps` helper family, but it still exits
      through `AsmFragmentSolutionLowerer.template/lower(...)` instead of
      building goals. Anchored coordinators/helpers still to migrate:
      - source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java`,
        function `generateMultiByteAssignment()`
      - source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java`,
        function `generateMultiByteAluAssignment()`
      - source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java`,
        function `generateMultiByteShiftAssignment()`
      - source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java`,
        function `generateMultiByteIncDecAssignment()`
      - source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java`,
        function `generateMultiByteWidenCast()`
      - source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java`,
        function `buildWideLoadTemplate()`
      - source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java`,
        functions `buildWideStoreTemplate(AsmFragmentSemanticAccess, int, AsmFragmentGeneratorLocation, String, int, String, TargetCpu)`
        and `buildWideStoreTemplate(AsmFragmentSemanticAccess, int, AsmFragmentSemanticAccess, int, String, TargetCpu)`
      Stage 8b therefore still needs both the string-template paths and the
      `lower(sigName, ops.build(), ...)` wide load/store helpers replaced by
      `WordValue`/`ByteOf`/multi-byte assign goals.
- [ ] 8c. `AsmFragmentConditionalJumpGenerator` → goal builder using
      `CompareResult` + `BranchTaken`.
      **Current status (scan 2026-05-21):** the conditional-jump coordinator
      still returns via `AsmFragmentSolutionLowerer.lower/template(...)`, and
      the compare helper fossil layer now lives directly in
      `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentConditionalJumpGenerator.java`,
      including `generateByteCompareBodyViaOps()`,
      `buildByteCompareSequence()`, `buildUnsignedCompareSequence()`,
      `buildSignedCompareSequence()`, and `generateByteVsWordCompare()`. The
      remaining work is to replace those scripted compare/branch bodies with
      pure `CompareResult` / `BranchTaken` goal solves so the emitted edges stay
      selective and explainable.
- [ ] 8d. `AsmFragmentIndexedDerefAssignmentGenerator` /
      `IndexedDerefCopyGenerator` / `IndexedDerefLoadGenerator` /
      `IndexedDerefOps` → goal builders using nested `IndexedLoad`.
      **Current status (scan 2026-05-21):** several obsolete nested-`q` helper
      plans were deleted in earlier Stage-8d slices, but the migration is **not
      complete**. Current scan still finds a parallel indexed/deref seam made of:
      - direct `AsmFragmentSolutionLowerer.template/lower(...)` exits in
        `AsmFragmentIndexedDerefAssignmentGenerator`,
        `AsmFragmentIndexedDerefLoadGenerator`, and
        `AsmFragmentIndexedDerefCopyGenerator`
      - prep-goal solving through `AsmFragmentGraphDirectGoals.solveGoalToAsm(...)`
        followed by hand-built tail bodies
      - a remaining `MicroOps` helper family in
        `AsmFragmentIndexedDerefOps` (`buildLoadToAOps*`, `buildStoreFromAOps*`,
        `buildIndexedDerefInPlaceIncDecPlan()`, `buildIndexedDerefUnaryPlan()`,
        `buildIndexedDerefRmwPlan()`, `buildIndexedDerefBinaryNonRmwPlan()`,
        `buildLoadToAOpsWithByteOffset(...)`, etc.)
      Stage 8d is only done when indexed/deref shapes are described entirely as
      nested `IndexedLoad` / store goals and the emitted edges are those
      demanded by those goals alone.
      **Historical note:** earlier Stage-8d slices removed several nested-`q`
      compatibility helpers, repaired structural pointer-goal modelling, and
      kept the indexed regression slices green. The open seams listed above are
      the remaining work that still blocks Stage 8d from closure.
- [ ] 8e. `AsmFragmentTableGenerator` — delete every `build*Sequence`
      helper (~16 current `MicroOps` helpers) including
      `scratchTransferSequence`, `buildLoadToAOps`,
      `buildLoadSemanticExprToAOps`. Their callers build `FragmentGoal`s
      instead.
      **Current status (scan 2026-05-21):** earlier Stage-8e work removed the
      byte-assign helper fossil layer, but the table generator still contains a
      scripted helper inventory. Current grep still finds:
      - `buildByteAluSequence(AsmFragmentGeneratorAluOp, AsmFragmentGeneratorLocation, String, String)`
        and `buildByteAluSequence(AsmFragmentGeneratorAluOp, AsmFragmentSemanticAccess)`
      - `buildMultiByteCompareSequence()`, `buildMultiByteEqNeqSeq()`, and
        `buildMultiByteOrderedSeq()`
      - `buildLoadSemanticExprToAOps(AsmFragmentSemanticExpr)`
      - callsites that still depend on `AsmFragmentIndexedDerefOps.buildLoadToAOps*`
      Current scan also still finds class-level
      `AsmFragmentSolutionLowerer.template/lower(...)` exits in
      `generateByteAluAssignment()`, `generateMultiByteCompareJump()`, and other
      graph-body / string-body branches. Those paths must become direct goal
      construction so the solve emits only the needed ingredients.
      The `buildMultiByte*` families map
      directly onto macro-edge inventory entries in `[FRAG-PRODUCERS]`
      (`CompareResult` / `BranchTaken` producers and the multi-byte
      equality short-circuit macro-edge). No new `ValueSlot` variants
      are needed; the producers already exist or are listed in the
      macro-edge inventory.
- [x] 8f. `AsmFragmentSequencePatterns.buildAConflictNonCommutativeSequence`,
      `AsmFragmentIndexedDerefOps.buildNestedQPointerPrep` — delete;
      composition through nested `IndexedLoad` + the 2-byte pointer
      stage macro-edge replaces them.
      **Executed in the first Stage-8f turn (2026-05-19):**
      - Source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSequencePatterns.java`,
        function `buildAConflictNonCommutativeSequence()`, was deleted after
        its two call sites in
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentTableGenerator.java`,
        function `generateByteAluAssignment()`, were inlined.
      - Source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/graph/FragmentEdgeProvider.java`,
        function `buildAluSequence()`, was inlined at its four `FragmentEdge`
        construction sites and deleted.
      **Executed in the second Stage-8f turn (2026-05-19):**
      - The nested-`q` byte load/store shapes now rely on their existing
        graph-goal routes in source files
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefAssignmentGenerator.java`
        (`tryGenerateNestedQByteStoreViaGraph()`) and
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefLoadGenerator.java`
        (`tryGenerateNestedQByteLoadViaGraph()`).
      - The legacy fallback helpers were deleted from
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefOps.java`:
        `buildNestedQPointerPrep()`, `tryBuildNestedQByteStorePlan()`, and
        `tryBuildNestedQByteLoadPlan()`.
      - Source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefAssignmentGenerator.java`,
        function `tryGenerateNestedQByteStoreViaGraph()`, no longer rejects
        `rValue == A`, so the canonical graph solve now handles the old
        stack-preserve-A store case directly instead of bouncing through a
        legacy `MicroOps` plan path.
      - Source file
        `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGraphDirectGoals.java`,
        constant `SOLVER_SCRATCH_PTR_0`, is now the pointer-slot target used by
        `AsmFragmentIndexedDerefAssignmentGenerator.tryGenerateNestedQByteStoreViaGraph()`,
        removing the hidden dependency on `LegacyScratchSlots.PTR_0`.
      **Status:** complete for the original Stage-8f helper list. Any remaining
      `AsmFragmentSequencePatterns` / indexed-deref fossil cleanup is tracked in
      Stages 8d and 10.
- [x] 8g. `AsmFragmentAssignmentGenerator.visit*` — keep as the
      goal-builder visitor; remove all `AsmFragmentTemplate` returns.
      **Completed in the structural Stage-8g slice (2026-05-20):**
      `AsmFragmentAssignmentGenerator` now returns `AssignmentRoute` rather than
      `AsmFragmentTemplate`, and `AsmFragmentTableGenerator.generateAssignment()`
      executes that structural route instead of relying on a
      template-returning visitor contract.
- [ ] **Per-sub-stage exit criterion:** the affected `TestFragments`
      shapes pass; the shape is described as a `FragmentGoal`; no scripted
      helper remains for that shape; and the solve can explain the emitted edge
      ingredients that were actually considered.

#### Stage 8 cross-file source compliance audit (2026-05-21)

The following audit records how the currently-live source files align with the
architecture described in `[FRAG-PURPOSE]`, `[FRAG-PRINCIPLE]`, and the
"removed / folded away" inventory at the top of this document.

**Validation scope note:** this audit is based on direct source inspection of the
listed files plus focused diagnostics. An editor-side bulk diagnostics request
over the full list hit an internal range/offset failure once the two `.bak`
files under `synthesis/` were included, so the table below is a **source-scan
compliance record**, not a claim that every listed file was batch-compiled in
one editor request. The `.java` files scanned were structurally intact; the
presence of backup files under `src/main/java/` remains an explicit Stage 10
cleanup item.

**Overall result:** the codebase is still in a **mid-migration** state. The
public façade and central lowerer now match Stage 7 well, but the generator
interior still contains multiple scripted / compatibility seams that conflict
with the pure goal-driven A* model:

- **Best-aligned current seams:** `AsmFragmentGenerationCoordinator`,
  `AsmFragmentSolutionLowerer`, `AsmFragmentTemplateSynthesizer`.
- **Primary Stage-8 debt:** `AsmFragmentTableGenerator`,
  `AsmFragmentByteAssignmentGenerator`,
  `AsmFragmentConditionalJumpGenerator`,
  `AsmFragmentMultiByteAssignmentGenerator`, and the indexed/deref generator
  family still return through `AsmFragmentSolutionLowerer.template/lower(...)`
  after local scripted prep/tail logic instead of expressing the whole shape as
  one explainable `FragmentGoal` solve.
- **Explicit Stage-9 / Stage-10 fossils still present in code:**
  `AsmFragmentTemplateSynthesisRule*`, `AsmFragmentGraphDirectGoals`,
  `AsmFragmentSequencePatterns`, `AsmFragmentGeneratorLocation`,
  `AsmFragmentGeneratorAluOp`, `AsmFragmentSemanticAccess`,
  `AsmFragmentSemanticExpr`, `AsmFragmentSemanticExprResolver`,
  `LegacyScratchSlots`, and `.bak` files under `synthesis/`.

**Executed cleanup slice (2026-05-21):** the temporary computed-index `BOR`
graph support no longer has its own separate edge-provider entry point. The
former `emitNestedIndexedBorMacroProducers(...)` call site in
`FragmentEdgeProvider` was folded into the shared
`emitNestedIndexedAluMacroProducers(...)` dispatch, the redundant
`saveAccumulatorFirst` helper parameter in `ValueProducerTable` was removed,
and a focused producer-table regression test now locks in the accumulator+
computed-index `BOR` shape through the shared nested-ALU producer seam. Solver
stability for the nested-`q` logical shapes was then revalidated with the
existing specialized heuristic split plus a slightly tighter still-admissible
lower bound for those nested-`q` logical forms.

**Executed cleanup slice (2026-05-21, indexed/deref loads):**
`AsmFragmentIndexedDerefLoadGenerator` no longer keeps a separate
`tryGenerateNestedQByteLoadViaGraph(...)` branch for the plain
`A = _deref_(_deref_q*)` load shape. That shape now falls through the shared
structural `tryGenerateNestedPointerByteLoadViaGraph(...)` goal builder, which
already models nested pointer loads as a `WordValue` + `IndexedLoad` solve.
The remaining bespoke nested-`q` load helpers stay only for the still-unsolved
indexed variants (`(_deref_q*)[y]` and `(q*[y])[idx]`), making the active
hardcoding boundary narrower and better aligned with the Stage-8 cleanup goal.

**Executed cleanup slice (2026-05-21, indexed/deref stores):**
`AsmFragmentIndexedDerefAssignmentGenerator` no longer keeps a separate
`tryGenerateNestedPointerByteStoreViaGraph(...)` branch in front of the shared
structural indirect-store path. Nested indirect stores now fall through the
existing `tryGenerateStructuralIndirectStoreViaGraph(...)` goal builder, which
already models the pointer as typed `pointerWordValue(...)` plus indexed store
goal structure. The still-specialized nested-`q` / computed-index store shapes
remain, but one duplicate helper seam is gone and the store path owns fewer
generator-local distinctions.

**Executed cleanup slice (2026-05-21, unary goal mapping):** the indexed/deref
helper `AsmFragmentIndexedGoalExprs.byteValueSlot(...)` no longer owns its own
copy of unary byte-expression decoding for `pos`, `inc`, `dec`, `bnot`, `neg`,
and byte-cast shapes. That AST → `ValueSlot` logic now lives centrally in
`FragmentGoal.valueSlotFromExpr(...)`, and `AsmFragmentIndexedGoalExprs`
delegates to the shared structural goal mapper instead of keeping a parallel
operator table. This reduces one more Stage-8 compatibility seam between the
indexed/deref helpers and the main graph goal vocabulary.

##### Principle-level findings

| Principle | What the current scan found | Action |
|---|---|---|
| **Solved, not scripted** | Graph-first solving is active, but many generators still assemble local prep/tail bodies or direct `MicroOps` plans before lowering. | Continue Stage 8 by moving pattern ownership into `FragmentGoal` builders + producer-table / macro-edge rules. |
| **Selective, not exhaustive** | Several `tryGenerate*...()` ladders still act as manual pattern enumerators, especially for byte ALU, conditional jumps, and indexed/deref shapes. | Replace top-level special-case towers with typed goal normalization and producer-driven emission. |
| **One central machine vocabulary** | `MicroOp` / `Addr` / `ValueSlot` are live, but a parallel vocabulary still exists through `AsmFragmentGeneratorLocation`, `AsmFragmentGeneratorAluOp`, and the semantic-access compatibility layer. | Retire those compatibility types once callers migrate to direct goal/value modelling. |
| **Centralized final lowering** | Stage 7 succeeded structurally: direct template construction is centralized in `AsmFragmentSolutionLowerer`. However, many generators still return templates instead of solved goals/solutions. | Treat remaining `AsmFragmentSolutionLowerer.template/lower(...)` exits in generators as Stage-8 migration debt, not finished architecture. |

##### Source-by-source compliance table

Status legend: **Complies** = matches current architecture; **Partial** = useful
seam but still transitional; **Conflicts** = active architecture debt;
**Remove** = explicit fossil / cleanup target.

| Source file(s) | Status | Compliance finding | Action / stage |
|---|---|---|---|
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGenerationCoordinator.java` | **Partial** | Good Stage-7 seam: centralizes `parse → generate`, but still delegates into legacy-heavy `AsmFragmentTableGenerator`. | Keep seam; later retarget coordinator to pure goal-builder / solver pipeline. Stage 8/13. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSolutionLowerer.java` | **Complies** | Matches `[FRAG-PRINCIPLE]` rule 4 best: the only synthesis-package class that constructs `AsmFragmentTemplate`. | Keep as the canonical lowering boundary; do not add new non-coordinator lowering paths. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentTemplateSynthesizer.java` | **Partial** | Public façade now matches `[FRAG-SCOPE]`, but still carries compatibility graph/usage APIs around the migrated core. | Keep façade; continue decoupling from legacy synthesis-graph semantics. Stages 9/13. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentAssignmentGenerator.java` | **Partial** | Structural Stage-8g progress is real (`AssignmentRoute`), but downstream routes still end in template-returning generator code. | Keep visitor seam; finish migrating its routes to goal builders. Stage 8a/8b/8d. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentByteAssignmentGenerator.java` | **Conflicts** | Still mixes graph solves, direct compare bodies, hybrid prep/tail stitching, and multiple template exits. | Continue Stage 8a until each byte shape is one direct `FragmentGoal` solve. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentConditionalJumpGenerator.java` | **Conflicts** | Still contains scripted compare/branch helper families and graph-direct special cases instead of pure `CompareResult` / `BranchTaken` goals. | Finish Stage 8c by deleting compare sequence helpers and expressing all jumps as goals. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java` | **Conflicts** | Still returns templates from generator functions and contains staged multi-byte helper logic rather than pure `WordValue` / `ByteOf` goals. | Finish Stage 8b. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefAssignmentGenerator.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefCopyGenerator.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefLoadGenerator.java` | **Conflicts** | Migration slices removed some fossils, but the family still relies on direct lowerer exits, prep-goal solving through `AsmFragmentGraphDirectGoals`, and scripted indexed/deref plan assembly. | Finish Stage 8d by expressing indexed/deref shapes entirely as nested `IndexedLoad` / store goals. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefOps.java` | **Conflicts** | Large legacy `MicroOps` helper family still active. This is explicitly a compatibility seam, not the target architecture. | Shrink aggressively during Stage 8d; delete in Stage 10 once remaining callsites are migrated. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedGoalExprs.java` | **Partial** | By role, this is aligned with AST → typed-goal conversion; it is one of the more target-shaped helpers in the indexed/deref area. | Keep if it stays pure goal/value modelling; do not let it grow template or sequence responsibilities. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentTableGenerator.java` | **Conflicts** | Still the main scripted helper hub and transition dispatcher; contains remaining `build*Sequence`-style families and many class-level template/lower exits. | Highest-priority Stage-8e shrink target; long-term reduce to a temporary dispatch shell or delete. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGeneratorCompareBranch.java` | **Partial** | Transitional enum/helper mapping compare operators to branch families; still part of the pre-goal compatibility layer. | Replace gradually with direct `CompareResult` / `BranchTaken` modelling. Stage 8c/10. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGeneratorMultiByteType.java` | **Partial** | Pure width/type classification remains useful and does not itself violate the architecture. | Keep while purely classificatory; prevent it from accumulating generation logic. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGeneratorMultiByteIncDec.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGeneratorMultiByteShift.java` | **Conflicts** | By role these are staged helper families for patterns that `[FRAG-PRODUCERS]` expects A* / macro-edge composition to own. | Migrate their surviving logic into producers / macro-edge inventory, then delete. Stage 8b/10. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGraphDirectGoals.java` | **Remove** | Explicitly listed near the top of this document as folded away into `FragmentGoal`; the remaining class is a compatibility bridge. | Delete after callers switch to direct goal construction. Stage 10. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGeneratorLocation.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentGeneratorAluOp.java` | **Remove** | Both are explicitly listed as folded into typed `Addr` / `MicroOps` / `FragmentGoal`; their continued use keeps a parallel vocabulary alive. | Retire after Stage-8 caller migration. Stage 10. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentOperandResolver.java` | **Partial** | Better than raw `instanceof` chains, but still routes through the retired semantic-access compatibility layer. | Replace with direct AST → `ValueSlot` / `FragmentGoal` builders as Stage 8 closes. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSemanticAccess.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSemanticExpr.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSemanticExprResolver.java` | **Remove** | The document explicitly says operand decoding is not a separate layer anymore; these survive only as migration scaffolding. | Delete once remaining callsites move to direct goal-building visitors. Stage 10. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSequencePatterns.java` | **Remove** | Explicitly named in the removed/folded-away inventory; still carries shared scripted motifs and scratch-preserve patterns. | Continue Stage-8 fossil deletion; remove completely in Stage 10. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSynthesis.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSynthesisOption.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentSynthesisResult.java` | **Partial** | Compatibility wrappers around the façade and usage tooling; not core architecture, but still part of the public integration seam. | Keep temporarily; avoid letting them dictate backend structure. Review during Stage 13. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentTemplateMasterSynthesizer.java` | **Partial** | Transitional manager around the synthesizer façade; likely still carries legacy naming / orchestration. | Audit remaining responsibilities once Stage 9 removes the regex stack. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentTemplateSynthesisRule.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentTemplateSynthesisRuleManager.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentTemplateSynthesisRuleRegex.java`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentTemplateSynthesisRuleRegexManager.java` | **Remove** | The regex/template-synthesis stack is explicitly retired by the architecture but still exists as a parallel codepath and metadata dependency. | Delete in Stage 9 and remove all downstream references (`AsmFragmentSystemHash`, `AsmFragmentTemplateUsages`, etc.). |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/LegacyScratchSlots.java` | **Remove** | Transitional typed replacement for hardcoded scratch literals, but still preserves a legacy fixed-role scratch seam outside allocator-driven graph ownership. | Delete after remaining non-graph direct paths disappear. Stage 10. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/SynthesisGraphMermaidExporter.java` | **Partial** | Diagnostic tooling is desirable, but current export target still reflects the legacy synthesis-rule graph instead of solved `FragmentSolution` paths. | Retarget during Stage 11. |
| `src/main/java/dk/camelot64/kickc/fragment/AsmEncodingHelper.java`, `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentClobber.java`, `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentInstance.java`, `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentInstanceSpec.java`, `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentInstanceSpecBuilder.java`, `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentTemplate.java` | **Complies / Partial** | These outer fragment types are API/value-layer infrastructure rather than the core synthesis architecture; no direct conflict was found in the scan. | Keep; audit only if they begin to encode backend assumptions. |
| `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentCodeGenerator.java` | **Partial** | The variation loop belongs to caller-side signature selection rather than fragment-generator fallback, but this distinction should remain documented to avoid reintroducing fallback semantics. | Keep; document that variation search is upstream choice, not generator fallback. |
| `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentSystemHash.java`, `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentTemplateCache.java`, `src/main/java/dk/camelot64/kickc/fragment/AsmFragmentTemplateUsages.java` | **Partial** | These files are mostly cache/usage infrastructure, but some remaining references still point into the legacy regex synthesis stack. | Revisit during Stage 9 and align caching with `[FRAG-CACHE]` once the backend is fully graph-only. |
| `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefOps.corrupted.bak`, `src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentIndexedDerefOps.java.bak` | **Remove** | Backup files under `src/main/java/` are explicit source-tree fossils and also interfere with bulk diagnostics / validation clarity. | Remove in Stage 10. |

##### Ordered action summary from this audit

1. **P0 / immediate architectural debt**
   - Finish Stage 8a/8c/8d/8e migration on the active generator interior:
     `AsmFragmentByteAssignmentGenerator`,
     `AsmFragmentConditionalJumpGenerator`,
     `AsmFragmentIndexedDeref*`,
     `AsmFragmentIndexedDerefOps`, and
     `AsmFragmentTableGenerator`.
   - Delete the regex/template synthesis stack in Stage 9.
   - Remove `.bak` files from `src/main/java/` in Stage 10.

2. **P1 / compatibility-layer retirement**
   - Delete `AsmFragmentGraphDirectGoals`, `AsmFragmentSequencePatterns`,
     `AsmFragmentGeneratorLocation`, `AsmFragmentGeneratorAluOp`,
     `AsmFragmentSemanticAccess`, `AsmFragmentSemanticExpr`,
     `AsmFragmentSemanticExprResolver`, and `LegacyScratchSlots` once remaining
     callsites are gone.

3. **P2 / final architecture lock-in**
   - Retarget `SynthesisGraphMermaidExporter` to solved A* paths.
   - Reconcile cache / usage helpers with the final graph-only backend.
   - Keep `AsmFragmentTemplateSynthesizer` and the outer `fragment/*` API as the
     stable public façade while removing backend fossils beneath it.

### Stage 9 — Retire the legacy regex synthesis stack

**Goal:** delete the parallel template-synthesis codepath entirely.

**Current scan (2026-05-21):** `AsmFragmentTemplateSynthesisRule*` and their
manager classes still exist, and `AsmFragmentTemplateSynthesisRuleManager` is
still referenced outside the synthesizer backend by
`AsmFragmentSystemHash` and `AsmFragmentTemplateUsages`. Retiring the regex
stack therefore means deleting both the backend and those remaining metadata /
hashing dependencies.

- [ ] Delete `AsmFragmentTemplateSynthesisRule`,
      `AsmFragmentTemplateSynthesisRuleRegex`,
      `AsmFragmentTemplateSynthesisRuleManager`,
      `AsmFragmentTemplateSynthesisRuleRegexManager`.
- [ ] Remove only their wiring from `AsmFragmentTemplateSynthesizer`.
      The synthesizer façade itself stays: the string signature contract,
      parsing step, cache boundary, and public lookup API remain integral to the
      compiler; only the legacy regex/template-synthesis backend is retired.
- [ ] **Exit criterion:** zero references to those classes; full build
      + `mvn test` green.

### Stage 10 — Obsolete-type sweep

**Goal:** delete the fossils that the new architecture has displaced.

**Current scan (2026-05-21):** `MicroOpSequence` and
`AsmFragmentSequencePlan` are already gone, but the remaining fossil layer is
still substantial: `AsmFragmentSequencePatterns`, `AsmFragmentGraphDirectGoals`,
`AsmFragmentGeneratorLocation`, `AsmFragmentGeneratorAluOp`, the `String`
binding seam in `AsmFragmentSemanticAccess`, old `.bak` files under
`synthesis/`, and legacy `Addr` variants such as `AbsIdxX`, `AbsIdxY`, and
`ZpIndY` that still appear in `ValueProducerTable`, `FragmentEdgeProvider`,
`AsmFragmentSequencePatterns`, and `AsmFragmentTableGenerator`.

- [ ] Delete the remaining obsolete synthesis helper types:
      `AsmFragmentSequencePatterns`, `AsmFragmentGraphDirectGoals`,
      `AsmFragmentGeneratorLocation`,
      `AsmFragmentGeneratorAluOp`.
- [ ] Delete the `String binding` seam in `AsmFragmentSemanticAccess`;
      replace by typed `Binding`.
- [ ] Delete legacy `Addr` variants `Acc`, `AbsIdxX`, `AbsIdxY`,
      `ZpIndY`, `ZpIndYLit`, `ImmStr`. Migrate any remaining callsite
      to the parameterized forms.
- [ ] Remove `.bak` / `.corrupted.bak` files under `synthesis/`.
- [ ] **Exit criterion:** `git grep` for each deleted symbol returns
      zero matches; build green.

### Stage 11 — Per-test verbose Mermaid output

**Goal:** make every generation test emit the three-part
`signature + asm + mermaid` record described in `[FRAG-VALIDATION]`.

**Current scan (2026-05-21):** `SynthesisGraphMermaidExporter` currently
renders the legacy synthesis-rule dependency graph, not the winning
`FragmentSolution` path described in `[FRAG-VALIDATION]`. Separately,
`TestHandCodedCorpusReproduction` already writes rich per-case reports under
`src/test/.target/` that include considered/chosen fragment edges and Mermaid.
Stage 11 is therefore now about extracting a shared per-test record writer and
retargeting Mermaid export to solved A* paths, not starting reporting from zero.

- [ ] Implement `AsmFragmentTestRecord.write(signature, solution,
      layout, lowered)` writing to the test logger and to a snapshot
      file under `target/test-records/<TestClass>/<testName>.md`.
- [ ] Implement / extend `SynthesisGraphMermaidExporter` to render a
      `FragmentSolution` (winning path only) as a `flowchart LR` with
      one node per `MachineState` and one edge per `FragmentEdge`,
      labelling each edge with its `MicroOp`(s) and cost.
- [ ] Wire `TestFragments`, `TestFragmentAStarSolver`,
      `TestValueProducerTable`, `TestMacroEdges`,
      `TestDominancePruning`, `TestAnySignatureProperty` to invoke the
      record writer on every successful solve.
- [ ] **Exit criterion:** every passing test produces a record; CI
      collects them as build artefacts.

### Stage 12 — Hand-coded corpus subsumption (drives `[FRAG-COMPLETENESS]`)

**Goal:** prove the generator subsumes every hand-written `.asm`
fragment in the repository.

**Current scan (2026-05-21):** `TestHandCodedCorpusReproduction` already
exists and scans the fragment corpus, writes timestamped reports, records
considered/chosen fragment edges, and includes Mermaid output. Stage 12 is no
longer about creating the test harness; it is about using that harness to drive
the remaining migration work to closure.

- [x] Implement `TestHandCodedCorpusReproduction`: for each `.asm`
      fragment file, parse its signature, run the generator, diff
      against the file, and emit a case report with solver trace / edge detail.
- [ ] Turn the remaining corpus failures into an explicit missing-capability
      inventory (annotation, manifest, or equivalent) that points to the
      missing producer rule, missing macro-edge, or remaining legacy path.
- [ ] Iterate: each turn picks one missing-capability entry, adds the producer
      or macro-edge that fixes it (with an invariance argument if it is a new
      macro-edge), and removes the entry from the open inventory.
- [ ] When every fragment in the corpus is reproduced, the checked-in
      hand-coded files may be manually retired from their active compiler role
      by deleting them or relocating them into a read-only oracle/corpus area
      used solely by `TestHandCodedCorpusReproduction`. That repository-maintenance
      step is intentionally separate from the implementation turns tracked here.
- [ ] **Exit criterion:** every checked-in fragment file is treated as
      oracle/test material rather than active architecture, and the runtime
      compiler path no longer depends on the hand-coded corpus.

### Stage 13 — Documentation and CI gates

**Goal:** lock the architecture in.

- [ ] Update `[FRAG-ACTIONLIST]` to a "Done" record listing the PRs that
      closed each stage; remove checkboxes.
- [ ] Add a CI gate that fails if `[FRAG-ACTIONLIST]` retains unchecked
      items but `git diff` does not touch this file (forces the
      checklist to stay current).
- [ ] Add a CI gate that runs `TestNoTemplateLeaks` and
      `TestHandCodedCorpusReproduction` on every PR.
- [ ] **Exit criterion:** the architecture is documented, tested, and
      cannot drift back without explicit, reviewed override.

---

