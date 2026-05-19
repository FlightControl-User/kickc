# Fragment Generator — Pure-Primitive Graph A*

> Last updated: 2026-05-19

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
   patterns live.**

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
- [ ] **Exit criterion:** full build + `mvn test` green; no string keys
      remain in `MachineState` / `FragmentGoal`.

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
- [ ] Add unit tests for each new variant's structural matching.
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
- [ ] **Exit criterion:** indexed-load / deref tests still green; no
      `*Preamble` code or string-encoded bindings remain.
      **Progress (2026-05-16):** not yet complete. Direct-goal helpers now route
      indexed/deref locations through structural `ValueSlot` trees only, the
      special-binding parse/bind seam is removed, and edge emission is handled
      by typed structural indexed/deref load+ALU producers. Remaining Phase 4
      blockers:
      - `MemKey.fromLegacy()` and `MemKey.legacyName()` still carry `@byte-off:*`
        compatibility.
      - `MachineState.getMem(String)` / `MachineState.withMem(String)` still expose
        legacy string access.
      - `ValueProducerTable` still includes string-binding adapters and tests still
        assert through `legacyName()` for `BindingOff` demand.

#### Stage 4 verification snapshot (2026-05-16)

- Legacy seam grep still matches in graph layer:
  - `src/main/java/dk/camelot64/kickc/fragment/synthesis/graph/MemKey.java`
  - `src/main/java/dk/camelot64/kickc/fragment/synthesis/graph/MachineState.java`
  - `src/main/java/dk/camelot64/kickc/fragment/synthesis/graph/ValueProducerTable.java`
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

**Goal:** close the gap between the `[FRAG-SCRATCH]` design and every
class that actually uses or emits scratch ZP slots. The design is
complete on paper (`ScratchSlot`, `ScratchAllocator`, `ScratchLayout`,
`Addr.ZpScratch*`), but the implementation bypasses it in three distinct
ways, described in full below.

---

#### 6.0 Code-level assessment — where the design is violated

The `[FRAG-SCRATCH]` lifecycle has four layers:

> **generation time** → `ScratchAllocator.alloc()` → abstract `ScratchSlot`
> **search time** → `MachineState.Scratch(slot)` / `MemKey.ScratchPtr(slot)` tracking
> **post-solve** → `ScratchLayout.fromSolution()` → slot → concrete address
> **lowering** → `CpuTarget.lower(ops, layout)` → `ZpScratch(slot)` → `$XX` literal

Every violation below breaks one or more of these layers.

---

##### Violation A — `ScratchAllocator` exists but is never invoked (Tier 1, architectural)

`ScratchAllocator` was documented as the mandatory factory: *"One
`ScratchAllocator` instance is passed into each
`FragmentEdgeProvider#outgoing` call."* In reality, `outgoing()` takes
no allocator parameter, and the four slots used throughout
`FragmentEdgeProvider` are **static constants with hardcoded indices**:

```java
// FragmentEdgeProvider — lines 25-32
private static final ScratchSlot SCRATCH_TEMP_0  = new ScratchSlot(0, 1);
private static final ScratchSlot SCRATCH_PTR_0   = new ScratchSlot(1, 2);
private static final ScratchSlot SCRATCH_SAVED_Y = new ScratchSlot(2, 1);
private static final ScratchSlot SCRATCH_PTR_1   = new ScratchSlot(3, 2);
```

The allocator class compiles and ships but is never called. The fixed
indices only happen to produce the correct ZP addresses because
`ScratchLayout.fromSequenceTopAddr(seq, 0xff)` was tuned to map index 0
→ `$ff`, index 1 → `$fe/$ff`, etc. Any future path that needs a
different scratch layout (e.g. a path that uses only `SCRATCH_PTR_0` but
not `SCRATCH_TEMP_0`) will compute an incorrect base address, silently
producing wrong code.

**Manifestation:** the allocator's per-call uniqueness guarantee —
crucial for paths that compose two pointer loads — is absent. The two
pointer slots (`SCRATCH_PTR_0` and `SCRATCH_PTR_1`) have fixed indices;
if a single solve needed two independent 2-byte pointer slots allocated
by different producer calls, they would alias to the same static objects.

---

##### Violation B — `BuildZpPtrFromMem`/`BuildZpPtrAt` sever the `ScratchLayout` lifecycle (Tier 1, architectural)

`MicroOp.BuildZpPtrFromMem` carries no `ScratchSlot`:

```java
// MicroOp.java — line 599
record BuildZpPtrFromMem(String memBinding, RegisterId via) implements MicroOp {}
```

Its Javadoc explicitly acknowledges the problem:
> *"The destination ZP slot is currently fixed at `$fe/$ff` (the
> project's shared scratch). Future cross-pointer support may
> parameterise this."*

`CpuTargetMos6502.lowerBuildZpPtrFromMem()` hardcodes the addresses
in the emitted ASM, bypassing `currentScratchLayout` entirely:

```java
// CpuTargetMos6502.java — lines 337-342
protected AsmLines lowerBuildZpPtrFromMem(String memBinding, RegisterId via) {
    return AsmLines.of(
            load  + " {" + memBinding + "}",
            store + " $fe",                   // ← hardcoded: no ScratchLayout lookup
            load  + " {" + memBinding + "}+1",
            store + " $ff");                  // ← hardcoded: no ScratchLayout lookup
}
```

`MicroOp.BuildZpPtrAt` goes further: it accepts the target ZP addresses
as raw `String` literals (`"$fc"`, `"$fd"`) with no `ScratchSlot`
involved at all:

```java
// MicroOp.java — line 614
record BuildZpPtrAt(String memBinding, RegisterId via,
                    String slotLow, String slotHigh) implements MicroOp {}
```

`ScratchLayout.collectSlots()` does not handle either record (the
dispatch is silent; neither type appears in the `if-instanceof` chain),
so any scratch slots they *would* use — if they carried them — would
be invisible to `fromSequenceTopAddr`, making layout computation wrong.

**Consequence**: every call path that goes through `BuildZpPtrFromMem`
(used in `AsmFragmentTableGenerator` lines 1263, 1277 and
`AsmFragmentSequencePatterns` line 121, 127) and every legacy path that
uses `BuildZpPtrAt` (present only in `…DerefOps.java.bak`) is
completely disconnected from `ScratchLayout`. The `lowerAll` wrapper
restores `previousLayout` in a `finally` block, but that does not help
if the lowering ignores the layout.

---

##### Violation C — `RawAsm` with hardcoded ZP literals in generation code (Tier 2, concrete)

`[FRAG-MICROOP]` states: *"No graph edge may ever carry a `RawAsm`"* and
*"All scratch … goes through `ZpScratch(slot)` — never a hardcoded ZP
literal."* The following call sites violate both rules simultaneously:

**`AsmFragmentSequencePatterns` (lines 57–106):**

```java
static void addCopyXToYScratch(MicroOps.Builder b) {
    b.add(new MicroOp.RawAsm("stx $ff"));  // RawAsm + literal
    b.add(new MicroOp.RawAsm("ldy $ff"));  // RawAsm + literal
}

static boolean addStoreRegisterToScratch(MicroOps.Builder b, …) {
    case REG_X -> { b.add(new MicroOp.RawAsm("stx $ff")); yield true; }
    case REG_Y -> { b.add(new MicroOp.RawAsm("sty $ff")); yield true; }
    case REG_A -> { b.add(new MicroOp.RawAsm("sta $ff")); yield true; }
}

static boolean addCompareAgainstScratch(MicroOps.Builder b, …) {
    case REG_A -> { b.add(new MicroOp.RawAsm("cmp $ff")); yield true; }
    case REG_X -> { b.add(new MicroOp.RawAsm("cpx $ff")); yield true; }
    case REG_Y -> { b.add(new MicroOp.RawAsm("cpy $ff")); yield true; }
}

static MicroOps buildAConflictNonCommutativeSequence(…) {
    MicroOps.Builder b = MicroOps.builder()
        .add(new MicroOp.RawAsm("sta $ff"))    // RawAsm + literal
        …
        .add(new MicroOp.RawAsm(opcode + " $ff")); // RawAsm + literal
}
```

**`AsmFragmentSequencePatterns.buildCompareIndexedRightAddr` (lines 125–129):**

```java
case DEREF_MEM_Y -> {
    b.add(new MicroOp.RawAsm("sty $fd"));     // RawAsm + literal — saves Y
    b.add(new MicroOp.BuildZpPtrFromMem(…));
    b.add(new MicroOp.RawAsm("ldy $fd"));     // RawAsm + literal — restores Y
    yield new Addr.ZpIndYLit("$fe");           // legacy Addr variant + literal
}
```

**`AsmFragmentTableGenerator` (lines 1264, 1276–1280):**

```java
b.add(new MicroOp.BuildZpPtrFromMem(rightOperand.binding, RegisterId.A));
b.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")));   // literal

b.add(new MicroOp.RawAsm("stx $fd"));         // RawAsm + literal
b.add(new MicroOp.BuildZpPtrFromMem(rightOperand.binding, RegisterId.A));
b.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")));   // literal
b.add(new MicroOp.RawAsm("cmp $fd"));         // RawAsm + literal
```

Each of these is a direct double-violation: `RawAsm` is forbidden in
any `MicroOps` sequence destined for a graph edge (and in some cases
the builder would throw if cost-resolution were enabled), and the
baked-in `$fd/fe/ff` addresses are never registered with any
`ScratchLayout`, so the layout machinery is effectively dead for these
paths.

---

##### Violation D — `Addr.ZpIndYLit` — a "post-resolution" form used before resolution (Tier 3, structural)

`[FRAG-ADDR]` classifies `ZpLit` / `ZpLitIndIdx` as
*"post-resolution forms — never appear in `MicroOps` before lowering"*.
`Addr.ZpIndYLit` is the current name for `ZpLitIndIdx`. It is still
present in the sealed `Addr` interface and is actively emitted in
generation code (see Violation C above, line 123 and 129, and
`AsmFragmentByteAssignmentGenerator`). Generating `ZpIndYLit("$fe")`
before solve makes the slot invisible to `ScratchLayout` and unnamed
in any tracker.

---

##### Violation E — `CpuTargetMos6502` carries mutable scratch state on the singleton (Tier 3, structural)

```java
// CpuTargetMos6502 — line 22
public static final CpuTargetMos6502 INSTANCE = new CpuTargetMos6502();

private ScratchLayout currentScratchLayout = ScratchLayout.EMPTY;  // mutable!
```

The `INSTANCE` singleton stores the active `ScratchLayout` as a field,
protected only by a `try/finally` save-and-restore pattern. This is
correct for single-threaded sequential use but is fragile in any
concurrent scenario (e.g. parallel A* explores two solution paths
simultaneously). The design's `AsmFragmentSolutionLowerer` is supposed
to be the stateless coordinator that threads `ScratchLayout` through;
the current approach leaks layout state onto the CPU model abstraction
rather than keeping it with the solution.

---

##### Violation F — `ScratchLayout` has two factory methods with implicit conventions (Tier 2, structural)

`ScratchLayout` exposes two factories:

- `fromSequence(MicroOps, int baseAddr)` — ascending address assignment
  from `baseAddr` (used by `AsmFragmentSequencePlan`).
- `fromSequenceTopAddr(MicroOps, int topAddr)` — descending-index slot
  ordering, ascending addresses from `topAddr - totalBytes + 1` (used
  everywhere else with `topAddr = 0xff`).

The design requires a single `fromSolution(FragmentSolution, int
topAddr)`. The `fromSequenceTopAddr` variant encodes the descending-index
convention because it was tuned to reproduce the static constant index
assignments (`SCRATCH_TEMP_0 = index 0 → $ff`, `SCRATCH_PTR_0 = index 1
→ $fe/$ff`). This convention is a crutch for Violation A; once the
allocator is properly threaded, the convention disappears naturally
because allocation order *is* emission order.

---

##### Violation G — `ScratchLayout.collectSlots()` silent gap on composite ops (Tier 3, completeness)

```java
// ScratchLayout.java — lines 149-166
private static void collectSlots(MicroOp op, Map<Integer, ScratchSlot> byIndex) {
    if      (op instanceof MicroOp.Load    o) collectFromAddr(o.addr(), byIndex);
    // ... 14 more cases ...
    // Branch, Label, Transfer, Push, Pull, flag ops carry no Addr operands
}
```

`BuildZpPtrFromMem`, `BuildZpPtrAt`, and all wide macro-ops
(`IncWide`, `DecWide`, `LoadWide`, `StoreWide`, `AddWide`, `SubWide`,
`ShlWide`, `ShrWide`, `ZeroFillRun`) are silently omitted. For
`BuildZpPtrFromMem` this is "accidental correctness" — the op has no
slot field, so there is nothing to collect. But it means that after
Violations B and C are fixed (when those ops gain `ScratchSlot`
fields), `collectSlots` will silently ignore them unless updated in
lockstep.

---

#### 6.1 Rework plan — ordered by dependency

**Step 6.1a: Thread `ScratchAllocator` into `outgoing()`**

Change the signature of `FragmentEdgeProvider.outgoing` and all its
callers to accept a `ScratchAllocator`:

```java
// Before
public List<FragmentEdge> outgoing(MachineState state, FragmentGoal goal)

// After
public List<FragmentEdge> outgoing(MachineState state, FragmentGoal goal,
                                   ScratchAllocator allocator)
```

Remove the four `private static final ScratchSlot SCRATCH_*` constants.
Replace every usage with allocator calls at the call site:

| Old constant | Replacement |
|---|---|
| `SCRATCH_TEMP_0` | `allocator.alloc1()` — call once, capture in local |
| `SCRATCH_PTR_0` | `allocator.alloc2()` |
| `SCRATCH_SAVED_Y` | `allocator.alloc1()` |
| `SCRATCH_PTR_1` | `allocator.alloc2()` |

Slots for a single `outgoing()` call must be allocated once per *logical
role*, not per usage. Capture them in locals at the top of the method.
The same slot instance must be reused across all producers that share
it (e.g. a `SCRATCH_TEMP_0` used for staging X in an ALU edge and then
read in the same edge uses the same object both times).

Callers of `outgoing()` (in `FragmentAStarSolver` and `ByteAssign*`)
create a fresh `ScratchAllocator` for each call.

**Step 6.1b: Give `BuildZpPtrFromMem` a `ScratchSlot` field**

```java
// Before
record BuildZpPtrFromMem(String memBinding, RegisterId via) implements MicroOp {}

// After
record BuildZpPtrFromMem(String memBinding, RegisterId via,
                          ScratchSlot ptrSlot) implements MicroOp {}
```

Update `CpuTargetMos6502.lowerBuildZpPtrFromMem()` to use the layout:

```java
protected AsmLines lowerBuildZpPtrFromMem(String memBinding, RegisterId via,
                                           ScratchSlot ptrSlot) {
    int lo = currentScratchLayout.addressOf(ptrSlot, 0);
    int hi = currentScratchLayout.addressOf(ptrSlot, 1);
    String l = loadMnemonic(via), s = storeMnemonic(via);
    return AsmLines.of(
            l + " {" + memBinding + "}",
            s + String.format(" $%02x", lo),
            l + " {" + memBinding + "}+1",
            s + String.format(" $%02x", hi));
}
```

Update every call site in `AsmFragmentTableGenerator` and
`AsmFragmentSequencePatterns` to supply the same `ptrSlot` that is used
in the subsequent `Addr.ZpScratchIndIdx(ptrSlot, …)` or
`Addr.ZpIndYLit("$fe")` usage, thereby closing the loop with the layout.

**Step 6.1c: Replace all `RawAsm("$f?")` with typed micro-ops**

For each `RawAsm` with a hardcoded ZP literal, replace with the typed
counterpart using a `ScratchSlot` obtained from the active allocator:

| Pattern | Replacement |
|---|---|
| `RawAsm("stx $ff")` | `MicroOp.Store(X, ZpScratch(slot))` |
| `RawAsm("sty $ff")` | `MicroOp.Store(Y, ZpScratch(slot))` |
| `RawAsm("sta $ff")` | `MicroOp.Store(A, ZpScratch(slot))` |
| `RawAsm("cmp $ff")` | `MicroOp.Cmp(A, ZpScratch(slot))` |
| `RawAsm("cpx $ff")` | `MicroOp.Cmp(X, ZpScratch(slot))` |
| `RawAsm("cpy $ff")` | `MicroOp.Cmp(Y, ZpScratch(slot))` |
| `RawAsm("sty $fd")` then `RawAsm("ldy $fd")` (Y save/restore) | `MicroOp.Store(Y, ZpScratch(savedY))` / `MicroOp.Load(Y, ZpScratch(savedY))` |

All eight `RawAsm` / `ZpIndYLit` usages in
`AsmFragmentSequencePatterns` and `AsmFragmentTableGenerator` must be
converted. After conversion there must be zero files under
`…fragment.synthesis` or `…fragment.microop` that contain a
`RawAsm` string matching `[sdtce][tmxpya][azxy]?\s*\$f[0-9a-f]`.

**Step 6.1d: Replace `Addr.ZpIndYLit` usage with `Addr.ZpScratchIndIdx`**

`Addr.ZpIndYLit("$fe")` at
`AsmFragmentSequencePatterns` line 123 and 129, and
`AsmFragmentTableGenerator` line 1264, must become
`new Addr.ZpScratchIndIdx(ptrSlot, RegisterId.Y)` where `ptrSlot` is
the slot used by the immediately preceding `BuildZpPtrFromMem`. This
means the two micro-ops must share the same `ScratchSlot` object —
guaranteed by capturing the allocator result into a local before
building both ops.

**Step 6.1e: Extend `ScratchLayout.collectSlots()` for composite ops**

After Step 6.1b, `BuildZpPtrFromMem` carries a `ScratchSlot`. Add
the case to `collectSlots`:

```java
else if (op instanceof MicroOp.BuildZpPtrFromMem p)
    byIndex.putIfAbsent(p.ptrSlot().index(), p.ptrSlot());
```

Similarly, if `BuildZpPtrAt` is retained (see Step 6.1f), add its case.
Wide macro-ops (`IncWide`, `LoadWide`, etc.) do not use `ScratchSlot`
today and need no handler, but the comment in `collectSlots` should
be updated to mention them explicitly as non-scratch ops.

**Step 6.1f: Eliminate `MicroOp.BuildZpPtrAt` entirely**

`BuildZpPtrAt` uses raw `String` literals for slot addresses and exists
only in `.bak` files. It has no `ScratchSlot` and cannot participate in
the layout machinery. The correct replacement is: use two separate
`BuildZpPtrFromMem` invocations with two distinct 2-byte `ScratchSlot`s
(one per pointer), allocated by the same `ScratchAllocator` so their
indices are unique. Remove the record from `MicroOp` sealed interface,
the dispatch case from `CpuTargetMos6502.lower()`, and any `.bak`
site that references it.

**Step 6.1g: Unify `ScratchLayout` to one factory — `fromSolution()`**

Replace `fromSequence` and `fromSequenceTopAddr` with a single:

```java
public static ScratchLayout fromSolution(MicroOps sequence, int topAddr)
```

This method collects slots and assigns addresses in **slot-index order
ascending** starting from `topAddr - totalBytes + 1`. Because slots are
now allocated sequentially by `ScratchAllocator` in the order they are
first used in a path, the lowest-index slot always gets the lowest
address. The canonical conventions (`$ff` = 1-byte temp, `$fe/$ff` =
pointer) arise naturally without explicit reversal logic.

Migrate all call sites of `fromSequenceTopAddr` to `fromSolution`.
Remove `fromSequence` (used only in `AsmFragmentSequencePlan.java`,
line 30) — `AsmFragmentSequencePlan` is scheduled for deletion in
Stage 10.

**Step 6.1h: Make `CpuTarget.lower()` layout-stateless (deferred to Stage 7)**

Removing mutable `currentScratchLayout` from `CpuTargetMos6502` is
cleanest when `AsmFragmentSolutionLowerer` exists (Stage 7). For now,
add a note in the class that the `try/finally` save-restore pattern is a
temporary reentrancy workaround, and document that Stage 7 eliminates it
as part of the solution-lowering coordinator work.

---

#### 6.2 Checklists

- [x] **6.1a** — Thread `ScratchAllocator` into `FragmentEdgeProvider.outgoing()`;
      remove all four `SCRATCH_*` static constants; replace with allocator
      calls. All callers supply a fresh allocator.
- [x] **6.1b** — Add `ScratchSlot ptrSlot` to `MicroOp.BuildZpPtrFromMem`;
      update `lowerBuildZpPtrFromMem` to call `currentScratchLayout.addressOf`;
      update all three call sites in `AsmFragmentTableGenerator` and
      `AsmFragmentSequencePatterns`.
- [x] **6.1c** — Replace every `RawAsm("$f?")` in generation code with
      typed `Store/Load/Cmp(…, ZpScratch(slot))` micro-ops.
- [x] **6.1d** — Replace every `Addr.ZpIndYLit("$fe"/"$ff"/"$fd")` in
      generation code with `Addr.ZpScratchIndIdx(slot, reg)`, using the
      same slot as the preceding `BuildZpPtrFromMem`.
- [x] **6.1e** — Extend `ScratchLayout.collectSlots()` to handle
      `BuildZpPtrFromMem.ptrSlot`; update the no-op comment.
- [x] **6.1f** — Delete `MicroOp.BuildZpPtrAt` from the sealed interface
      and from `CpuTargetMos6502.lower()`; remove all references.
- [x] **6.1g** — Replace `fromSequence` + `fromSequenceTopAddr` with
      `ScratchLayout.fromSolution(MicroOps, int topAddr)`; migrate callers.
- [x] **6.1h note** — Add Javadoc to `CpuTargetMos6502.currentScratchLayout`
      marking it as a Stage-7 cleanup target.

#### Stage 6 implementation snapshot (2026-05-19)

Completed in code during this turn:

- `FragmentEdgeProvider.outgoing()` now takes a `ScratchAllocator`, allocates
  scratch roles per call, and no longer owns any static `SCRATCH_*` slots.
- `FragmentAStarSolver` and the graph tests now pass a fresh allocator for
  every `outgoing()` expansion.
- `MicroOp.BuildZpPtrFromMem` now carries `ScratchSlot ptrSlot`; the lowering
  path in `CpuTargetMos6502` resolves both pointer bytes through
  `currentScratchLayout.addressOf(...)`.
- `ScratchLayout` now has a single factory,
  `ScratchLayout.fromSolution(MicroOps, int topAddr)`, and it collects
  scratch slots from `BuildZpPtrFromMem` in addition to `Addr.ZpScratch*`.
- `Addr.ZpIndYLit` has been deleted; all synthesis-side indirect scratch
  operands now use `Addr.ZpScratchIndIdx(slot, reg)`.
- `CpuTarget.lowerAll(MicroOps)` now auto-resolves a canonical scratch layout,
  so legacy callers cannot silently bypass typed scratch lowering.
- Legacy direct generators share one `LegacyScratchSlots` definition instead
  of duplicating private `GRAPH_SCRATCH_*` constants.

Deleted code (not just deprecated):

- `MicroOp.BuildZpPtrAt`
- `Addr.ZpIndYLit`
- `ScratchLayout.fromSequence(...)`
- `ScratchLayout.fromSequenceTopAddr(...)`
- The four static graph scratch constants formerly in `FragmentEdgeProvider`
  (`SCRATCH_TEMP_0`, `SCRATCH_PTR_0`, `SCRATCH_SAVED_Y`, `SCRATCH_PTR_1`)
- Redundant private `GRAPH_SCRATCH_*` constant blocks in:
  - `AsmFragmentByteAssignmentGenerator`
  - `AsmFragmentIndexedDerefAssignmentGenerator`
  - `AsmFragmentIndexedDerefLoadGenerator`

Focused validation executed after the refactor:

- `mvn -q -DskipTests compile`
- `mvn -q "-Dtest=dk.camelot64.kickc.fragment.synthesis.graph.TestFragmentAStarSolver,dk.camelot64.kickc.fragment.synthesis.graph.TestDominancePruning,dk.camelot64.kickc.fragment.synthesis.graph.TestValueProducerTable,dk.camelot64.kickc.fragment.TestFragmentTableGeneratorIndexed,dk.camelot64.kickc.fragment.TestFragmentTableGeneratorByteAssign" test`

Remaining Stage-6 work:

- Add the dedicated `TestScratchSlotCoherence` architectural test described
  below, so slot identity reuse is asserted directly instead of only via the
  current focused regression suite.

#### 6.3 Exit criteria

- `git grep -rn 'RawAsm.*\$f[0-9a-fA-F]' src/main/java` — zero matches.
- `git grep -rn 'ZpIndYLit\|fromSequence\b' src/main/java` — zero matches.
- `git grep -rn 'SCRATCH_TEMP_0\|SCRATCH_PTR_0\|SCRATCH_SAVED_Y\|SCRATCH_PTR_1'
  src/main/java` — zero matches (static constants gone).
- `git grep -rn 'BuildZpPtrAt' src/main/java` — zero matches
  (non-`.bak` files).
- Every `FragmentEdge` whose `ops` list contains a
  `Store(…, ZpScratch)` emits the same slot object in the
  matching `Load(…, ZpScratch)` — asserted by a new unit test
  `TestScratchSlotCoherence` that walks every edge in
  `FragmentEdgeProvider.outgoing()` and checks store/load slot identity.
- New `TestScratchSlotCoherence` green; existing graph-solver suite
  (`TestFragmentAStarSolver`, `TestDominancePruning`,
  `TestValueProducerTable`) still green.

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

**Stage-8 audit note (2026-05-19):** after Stage 7, the stale work is no
longer "remove direct `new AsmFragmentTemplate(...)` construction" or
"remove `AsmFragmentSequencePlan`". That cleanup is already done. Stage 8 is
now specifically about removing the remaining
`AsmFragmentSolutionLowerer.template/lower(...)` escape hatches and deleting
helper methods that return `MicroOps` outside `FragmentEdge` payloads.

- [ ] 8a. `AsmFragmentByteAssignmentGenerator.generateBinary/Unary/Simple/
      ByteUnaryAssignment/ByteShiftAssignment/CompareBoolAssignment` →
      goal builders.
      **Current status (audit 2026-05-19):** the class still exits through
      `AsmFragmentSolutionLowerer.template(...)` at 20 call sites (lines 81,
      221, 224, 236, 248, 254, 259, 270, 274, 281, 329, 575, 591, 594, 632,
      638, 647, 871, 884, 1056). Stage 8a is not complete until those
      string/template escape hatches are replaced by `FragmentGoal` builders.
      **Known `MicroOps`-returning violations inside this class** (audit
      2026-05-19) that must be deleted when the class is migrated:
      - `toHybridTemplate` (line 1045) — returns `AsmFragmentTemplate`;
        assembles a "prep body string + tail `MicroOps`" outside the A*
        path; entire pattern must be replaced by a single `FragmentGoal`.
      - `buildComputedIndexedLoadOps` (line 1075) — returns `MicroOps`
      - `buildOuterIndexValueOps` (line 1090) — returns `MicroOps`
      - `buildNestedQDerefConstPointerOps` (line 1099) — returns `MicroOps`
      - `buildNestedQDerefConstLoadOps` (line 1109) — returns `MicroOps`
      Each is a `build*Sequence`-pattern violation of `[FRAG-PRINCIPLE]`
      rule 1. The correct fix is a `ValueSlot.IndexedLoad` sub-goal for
      the nested-indexed load pattern and a macro-edge producer (with
      invariance argument) for the pointer staging.
- [ ] 8b. `AsmFragmentMultiByteAssignmentGenerator` → goal builder using
      `WordValue`/`ByteOf`.
      **Current status (audit 2026-05-19):** the class no longer has its own
      local `MicroOps` helper family, but it still exits through
      `AsmFragmentSolutionLowerer.template/lower(...)` instead of building
      goals. Current return-site escape hatches are at lines 171, 225, 320,
      359, 401, 458, 522, 542, and 562. Anchored helpers/coordinators still to
      migrate:
      - `generateMultiByteAssignment()` (line 127)
      - `generateMultiByteAluAssignment()` (line 178)
      - `generateMultiByteShiftAssignment()` (line 291)
      - `generateMultiByteIncDecAssignment()` (line 326)
      - `generateMultiByteWidenCast()` (line 365)
      - `buildWideLoadTemplate()` (line 504)
      - `buildWideStoreTemplate()` overloads (lines 525, 545)
      Stage 8b therefore still needs both the string-template paths and the
      `lower(sigName, ops.build(), ...)` wide load/store helpers replaced by
      `WordValue`/`ByteOf`/multi-byte assign goals.
- [ ] 8c. `AsmFragmentConditionalJumpGenerator` → goal builder using
      `CompareResult` + `BranchTaken`.
      **Current status (audit 2026-05-19):** the coordinator still returns via
      `AsmFragmentSolutionLowerer.lower/template(...)` at lines 53, 83, 131,
      170, 211, 258, and 311. The remaining hand-built tails in
      `tryGenerateCrossMemMemYCondJumpViaGraph()`,
      `tryGenerateRegisterLeftByteCompareViaGraph()`,
      `tryGenerateMemoryLeftByteCompareViaGraph()`, and
      `tryGenerateNestedConstIndexedCompareJumpViaGraph()` must be replaced by
      `CompareResult` / `BranchTaken` goals instead of prep-string + tail-body
      composition. The `generateByteVsWordCompare()` string-body route called at
      line 81 is part of the same remaining migration.
- [ ] 8d. `AsmFragmentIndexedDerefAssignmentGenerator` /
      `IndexedDerefCopyGenerator` / `IndexedDerefLoadGenerator` /
      `IndexedDerefOps` → goal builders using nested `IndexedLoad`.
      **Current status (audit 2026-05-19):** Stage 7 removed
      `AsmFragmentSequencePlan`, but these classes still exit through the
      lowering seam instead of constructing goals directly.
      Current lower/template escape hatches:
      - `AsmFragmentIndexedDerefAssignmentGenerator` at lines 43, 48, 58, 68,
        73, 78, 83, 101, 114, 178, 193, 196, 210, 217, 223, 267, 291, 318,
        343, and 385
      - `AsmFragmentIndexedDerefLoadGenerator` at lines 45, 54, 62, 78, 109,
        144, and 216
      - `AsmFragmentIndexedDerefCopyGenerator` at line 68
      **Known `MicroOps`-returning violations in `AsmFragmentIndexedDerefOps`**
      (audit 2026-05-19) that must be deleted as part of this migration:
      - `buildNestedQPointerPrep(NestedQPointer)` (line 52) — private;
        still returns `MicroOps` to its callers inside the file
      - `tryBuildNestedQByteStorePlan(...)` (line 62)
      - `tryBuildNestedQByteLoadPlan(...)` (line 78)
      - `tryBuildMixedNestedQByteStorePlan(...)` (line 88)
      - `tryBuildNestedQDerefIdxByteStorePlan(...)` (line 125)
      - `tryBuildNestedQDerefIdxWideStorePlan(...)` (line 148)
      - `tryBuildNestedQDerefIdxByteRmwPlan(...)` (line 182)
      - `tryBuildNestedIndexedPointerByteStorePlan(...)` (line 240)
      - `tryBuildNestedIndexedPointerWideStorePlan(...)` (line 264)
      - `buildLoadToAOps(AsmFragmentGeneratorLocation, String)` (line 290)
      - `buildLoadToAOps(AsmFragmentSemanticAccess)` (line 302)
      - `buildStoreFromAOps(AsmFragmentGeneratorLocation, String)` (line 315)
      - `buildStoreFromAOps(AsmFragmentSemanticAccess)` (line 328)
      - `buildStoreFromAOpsWithByteOffset(AsmFragmentSemanticAccess, int)` (line 340)
      - `buildStoreFromAOpsWithByteOffset(AsmFragmentGeneratorLocation, String, int)` (line 363)
      - `tryBuildCrossMemMemYPlan(...)` (line 408)
      - `tryBuildComputedIdxStorePlan(...)` (line 442)
      - `buildIndexedDerefInPlaceIncDecPlan(...)` (line 474)
      - `buildIndexedDerefUnaryPlan(...)` (line 494)
      - `buildIndexedDerefRmwPlan(...)` (line 520)
      - `buildIndexedDerefBinaryNonRmwPlan(...)` (line 577)
      - `tryBuildByteExtractFromIndexedDerefPlan(...)` (line 621)
      - `tryBuildCrossMemMemYCondJumpPlan(...)` (line 642)
      - `buildLoadToAOpsWithByteOffset(AsmFragmentSemanticAccess, int)` (line 736)
      - `buildLoadToAOpsWithByteOffset(AsmFragmentGeneratorLocation, String, int)` (line 759)
      - `buildQConstPointerToScratchWithX(String)` (line 784)
      - `buildQConstPointerToScratchWithA(String)` (line 792)
      - `buildQConstIdxXPointerToScratch(String)` (line 800)
      - `buildQConstIdxYPointerToScratch(String)` (line 808)
      - `buildQZpPointerToScratch(String)` (line 816) — wraps `RawAsm`
      - `buildQZpIdxYPointerToScratch(String)` (line 826) — wraps `RawAsm`
      - `buildIndexedPointerToScratch(AsmFragmentSignatureExpr.DerefIdx)` (line 835)
      - `buildLoadYExprOps(AsmFragmentSignatureExpr, int)` (line 855)
      The `buildQ*PointerToScratch*` family also violates the
      `RawAsm` prohibition for graph edges (see `[FRAG-MICROOP]`);
      the pointer staging must be expressed as typed
      `Load`/`Store` edges against `Addr.ZpScratch(slot)` emitted
      by a 2-byte pointer-stage macro-edge producer.
- [ ] 8e. `AsmFragmentTableGenerator` — delete every `build*Sequence`
      helper (~16 current `MicroOps` helpers) including
      `scratchTransferSequence`, `buildLoadToAOps`,
      `buildLoadSemanticExprToAOps`. Their callers build `FragmentGoal`s
      instead.
      **Additional missing actions (audit 2026-05-19):** after the helper
      family is removed, the string-lowering wrappers
      `generateByteAluBodyViaOps(...)`, `generateByteCompareBodyViaOps(...)`,
      and `generateByteAssignBodyViaOps(...)` must also disappear, and the
      class-level `AsmFragmentSolutionLowerer.template/lower(...)` returns at
      lines 552, 578, 609, 614, 619, 633, 660, 696, 1016, 2150, 2165, 2178,
      and 2189 must be replaced by direct goal construction.
      **Full enumeration of `MicroOps`-returning helpers in
      `AsmFragmentTableGenerator`** (audit 2026-05-19):
      - `buildByteAluSequence(AsmFragmentGeneratorAluOp, AsmFragmentGeneratorLocation, String, String)` (line 823)
      - `buildByteAluSequence(AsmFragmentGeneratorAluOp, AsmFragmentSemanticAccess)` (line 892)
      - `buildMultiByteCompareSequence(…)` (line 1047)
      - `buildMultiByteEqNeqSeq(…)` (line 1065)
      - `buildMultiByteOrderedSeq(…)` (line 1110)
      - `buildByteCompareSequence(…)` (line 1210)
      - `buildUnsignedCompareSequence(…)` (line 1241)
      - `addUnsignedBranches(…)` (line 1356)
      - `buildSignedCompareSequence(…)` (line 1381)
      - `buildSignedRegZeroSequence(…)` (line 1434)
      - `buildSignedAZeroSequence(…)` (line 1456)
      - `buildSignedANonZeroSequence(…)` (line 1490)
      - `buildLoadSemanticExprToAOps(AsmFragmentSemanticExpr)` (line 1556)
      - `buildByteAssignSequence(…)` (line 1792)
      - `scratchTransferSequence(…)` (line 1911)
      - `buildLoadToAOps(…)` (line 2063)
      The remaining string wrappers currently live at lines 763/773
      (`generateByteAluBodyViaOps(...)` overloads), 1144/1176
      (`generateByteCompareBodyViaOps(...)` overloads), and 1774
      (`generateByteAssignBodyViaOps(...)`). Those are Stage-8 work too, not
      acceptable permanent coordinator paths.
      The `buildMultiByte*` and `buildSignedCompare*` families map
      directly onto macro-edge inventory entries in `[FRAG-PRODUCERS]`
      (`CompareResult` / `BranchTaken` producers and the multi-byte
      equality short-circuit macro-edge). No new `ValueSlot` variants
      are needed; the producers already exist or are listed in the
      macro-edge inventory.
- [ ] 8f. `AsmFragmentSequencePatterns.buildAConflictNonCommutativeSequence`,
      `AsmFragmentIndexedDerefOps.buildNestedQPointerPrep` — delete;
      composition through nested `IndexedLoad` + the 2-byte pointer
      stage macro-edge replaces them.
      **Additional `MicroOps`-returning violations in
      `AsmFragmentSequencePatterns`** (audit 2026-05-19):
      - `buildAConflictNonCommutativeSequence(MicroOps, AsmFragmentGeneratorAluOp)` (line 97)
        — returns `MicroOps` to `AsmFragmentTableGenerator`; must be
        replaced by an A-conflict non-commutative producer rule that
        emits the `sta $ff; <load-left>; <carry-setup>; <op> $ff`
        sequence as a macro-edge (or as consecutive primitive edges if
        A* can prove optimality without fusing them).
      **`FragmentEdgeProvider.buildAluSequence`** (line 1212, private) —
      also a `MicroOps`-returning helper, though narrow in scope: its
      3-line body is called at 4 call sites (lines 1131, 1147, 1168,
      1188) each of which immediately wraps the result in a single
      `FragmentEdge`. Inline `buildAluSequence` at its call sites and
      delete the helper to eliminate the return of `MicroOps` outside
      a `FragmentEdge`.
- [ ] 8g. `AsmFragmentAssignmentGenerator.visit*` — keep as the
      goal-builder visitor; remove all `AsmFragmentTemplate` returns.
      **Current status (audit 2026-05-19):** the visitor still has one direct
      lowering escape hatch at line 91
      (`tryBuildByteExtractFromIndexedDerefPlan(...)` →
      `AsmFragmentSolutionLowerer.lower(...)`), and the class still uses
      `AsmFragmentTemplate` as its visitor result type. Stage 8g is only done
      once the visitor dispatch returns goal objects / solved goals instead of
      templates.
- [ ] **Per-sub-stage exit criterion:** the affected `TestFragments`
      shapes pass; no `build*Sequence` for that shape remains.

### Stage 9 — Retire the legacy regex synthesis stack

**Goal:** delete the parallel template-synthesis codepath entirely.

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

- [ ] Delete `MicroOpSequence` (folded into `MicroOps`),
      `AsmFragmentSequencePatterns`, `AsmFragmentSequencePlan`,
      `AsmFragmentGraphDirectGoals`, `AsmFragmentGeneratorLocation`,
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

- [ ] Implement `TestHandCodedCorpusReproduction`: for each `.asm`
      fragment file, parse its signature, run the generator, diff
      against the file (modulo register/scratch renaming).
- [ ] Initial run will fail on a known set of signatures; mark each as
      `@MissingProducer` with a pointer to the missing producer rule
      or macro-edge.
- [ ] Iterate: each turn picks one `@MissingProducer` failure, adds the
      producer or macro-edge that fixes it (with an invariance
      argument if it is a new macro-edge), and removes the annotation.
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

