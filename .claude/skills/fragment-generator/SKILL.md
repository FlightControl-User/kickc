---
name: fragment-generator
summary: Maintain and migrate KickC fragment generation according to the pure-primitive A* graph architecture in manual/optimizations/fragment.md.
description: Use this skill whenever changing code under dk.camelot64.kickc.fragment.synthesis, fragment graph classes, MicroOp/Addr lowering, fragment template synthesis, fragment generator tests, or hand-coded fragment corpus reproduction. It captures the non-negotiable design rules from manual/optimizations/fragment.md so implementation work stays aligned with the target graph-first architecture.
---

# KickC Fragment Generator Skill

Use this skill for all work touching fragment generation, graph solving, lowering, fragment tests, or migration cleanup.

Authoritative source: `manual/optimizations/fragment.md`.

## Target architecture

Use **pure-primitive A* graph synthesis** for value operations.

**Keep calling conventions and interrupts manual** under rule 5 of `[FRAG-PRINCIPLE]`.
Maintain hand-written assembly for IRQ entry and exit, handlers, RAM and ROM
bank switching and the pre-call and post-call sequences of near, close and
far frames. Machine and ROM details belong in those files. Never infer them
from the CPU or encode their addresses in Java. Reject unsupported frames.
The generator can compute a callee address or transfer a stack object.
The selected assembly owns the call and return protocol. Verify both sides
with `TestCallingConventionRules`.

Generated value operations follow this pipeline.

```text
signature string
  -> AsmFragmentSignatureExpr typed AST
  -> exact FragmentGoal built by visitors/goal builders
  -> FragmentAStarSolver.solve(goal)
  -> AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu)
  -> AsmFragmentTemplate
```

The compiler-facing contract remains the fragment signature string and `AsmFragmentTemplateSynthesizer` facade. Internals behind that facade must move toward exact goals, producer-table graph edges, and one final lowering boundary.

## Non-negotiable rules

1. **No goal, no solve.**
   - If a `FragmentGoal` cannot be built, generation fails.
   - Do not pass `null` into graph search.
   - Do not add fallback generation to cover missing goal-builder or producer support.

2. **No fallback route.**
   - No fallback ASM body.
   - No fallback `MicroOps` path.
   - No regex/template fallback.
   - No parity wrapper that preserves an obsolete implementation while a graph path is being built.
   - If a shape does not solve, add missing goal/producer/macro-edge coverage or intentionally leave it as an unsupported compile failure.

3. **One final lowering boundary.**
   - Only `AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu)` should produce final `AsmFragmentTemplate` objects.
   - Generator/coordinator/helper code must not directly assemble templates or lower prebuilt ASM strings.

4. **Solved, not scripted.**
   - Do not implement fragment behavior as fixed generator-local instruction recipes.
   - A signature is parsed to a typed semantic goal; A* composes the cheapest valid path from primitive or justified macro edges.

5. **Selective, goal-directed enumeration.**
   - Producers emit only edges relevant to currently-unsatisfied `ValueSlot` subterms.
   - Do not globally enumerate all known load/store/ALU/deref/branch tricks for every solve.

6. **One typed machine vocabulary.**
   - Instruction-level work is expressed as typed `MicroOp` values with typed `Addr` operands.
   - No raw string operands in new graph/lowering code.
   - No new `RawAsm` dependencies; graph edges must not carry `RawAsm`.

7. **Macro-edges require justification.**
   - Most `FragmentEdge`s carry one `MicroOp`.
   - A multi-op macro-edge is allowed only when the ops are semantically indivisible: every minimum-cost path containing any one of them also contains all of them.
   - Document the invariance argument near the producer.

8. **Scratch is abstract until lowering.**
   - Graph code uses `ZpScratch(slot)`, `ZpScratchOff(slot,n)`, or `ZpScratchIndIdx(slot,reg)`.
   - Do not hardcode scratch literals like `$ff`, `$fe`, `$fd` in generation logic.
   - Concrete scratch addresses are assigned by `ScratchLayout.fromSolution(...)` during lowering.

## Design vocabulary to preserve

### Semantic goal layer

Use `ValueSlot` / `FragmentGoal` concepts to express required final state:

- `Binding(name)`
- `Const(value)`
- `Result(op, left, right)`
- `Shifted(op, count, value)`
- `IndexedLoad(ptr, idx)` — direct deref is `IndexedLoad(ptr, Const(0))`
- `ByteOf(value, byteIndex)`
- `WordValue(lo, hi)`
- `CompareResult(op, left, right, signed)`
- `BranchTaken(cond)`

A goal is exact about required values, registers, memory slots, flags/control-flow, bindings, addressing class, width, signedness, and nested deref/index structure. It is intentionally silent about instruction order, temporary registers, and scratch allocation.

### Producer layer

The producer table is the only place patterns live. Producers satisfy missing `ValueSlot` subterms by emitting primitive or justified macro `FragmentEdge`s and declaring prerequisites. Prefer adding a producer or macro-edge over adding a generator helper.

Core producer/macro concepts:

- binding loads/stores
- constants and zero stores
- ALU results in A with carry-paired `clc; adc` / `sec; sbc` macro-edges
- repeated shifts/rotates
- indexed loads and pointer staging
- `ByteOf` and multi-byte byte walks
- `CompareResult` plus `BranchTaken`
- compare+branch terminators
- multi-byte equality/order short-circuit macro-edges
- save/restore scratch transfers only when invariance holds

### Machine/lowering layer

Use typed `MicroOp` variants such as:

- `Load`, `Store`, `StoreZero`
- `Adc`, `Sbc`, `And`, `Ora`, `Eor`
- `Asl`, `Lsr`, `Rol`, `Ror`
- `Inc`, `Dec`
- `Cmp`
- `Transfer`, stack ops, flag ops
- `Branch`, `Label`

Use typed `Addr` variants such as:

- register operands
- absolute / zero-page binding addresses and offsets
- typed immediates and integer literals
- parameterized indexed forms
- typed scratch forms before lowering
- post-resolution literal forms only inside lowering

## Migration decisions

When you find an old compatibility type or helper, treat it as deletion/migration debt unless it is still required for a currently-supported graph solve.

Retirement targets include:

- `AsmFragmentSemanticAccess` and semantic-access compatibility layers
- `AsmFragmentSequencePatterns`
- `AsmFragmentGraphDirectGoals`
- `AsmFragmentGeneratorLocation`
- `AsmFragmentGeneratorAluOp`
- legacy static `build*Sequence`, `tryGenerate*`, `solveGoalToAsm`, and direct template helpers
- regex/template synthesis classes once the facade is rewired
- legacy `Addr` variants superseded by parameterized typed forms

If only tests use one of these, delete or rewrite the tests too. Tests must assert the current architecture, not preserve fossils.

## Test expectations

Before finishing fragment-generator work, run the smallest relevant validation first, then broader checks as needed:

```powershell
mvn compile -q
mvn test-compile -q
```

For corpus work, use:

```powershell
mvn test -pl . -Dtest=TestHandCodedCorpusReproduction
```

Generation tests should move toward verbose records containing:

1. signature string
2. resulting ASM
3. Mermaid graph of the winning `FragmentSolution`

No test should assert graceful fallback for missing generation. `solve()` returning no solution is a hard failure until the missing producer/goal coverage is implemented.

## Review checklist for fragment changes

Before committing a change, verify:

- [ ] The signature shape is represented as an exact `FragmentGoal`.
- [ ] Addressing class, binding, width, signedness, and nesting are preserved in the goal.
- [ ] Candidate instructions are emitted by producer rules, not generator-local recipes.
- [ ] Any macro-edge has a written invariance argument.
- [ ] No new fallback ASM, fallback `MicroOps`, regex fallback, or direct template assembly was added.
- [ ] No graph edge uses `RawAsm` or concrete scratch literals.
- [ ] Final `AsmFragmentTemplate` construction goes through the standard solution lowerer.
- [ ] Obsolete helper/test code touched by the change was deleted instead of kept alive.
- [ ] Relevant Maven compile/test commands were run.
