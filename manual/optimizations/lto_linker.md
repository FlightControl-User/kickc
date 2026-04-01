# LTO Linker — Link-Time Optimisation

This document describes the LTO (Link-Time Optimisation) linking model for KickC —
an alternative to the current AOT model in which compilation units are serialised
after pass 3 (SSA-complete, not yet register-allocated) and the linker performs
register allocation and code generation globally across all modules.
All IDs in this file are stable and intended for code-comment references.

---

## [LTO-NAMING-01] Class Naming Convention

All classes and methods that belong exclusively to the LTO linker subsystem carry the
prefix `Lto`. Classes that belong exclusively to the AOT linker subsystem carry the
prefix `Aot` (see `aot_linker.md`). There is no overlap between the two sets.

Classes that are shared infrastructure — compiler passes (`Pass4*`, `Pass5*`), the
fragment system (`AsmFragmentTemplateSynthesizer`, `AsmFragmentBindings`), and the
compiler itself (`Compiler`) — carry no linker-specific prefix because they are
used by both paths.

| Scope | Prefix | Examples |
|---|---|---|
| LTO linker only | `Lto` | `LtoLinker`, `LtoLinkObjectFile`, `LtoSsaSnapshot`, `LtoProgramMerger` |
| AOT linker only | `Aot` | `AotLinker`, `AotLinkObjectFile`, `AotLinkProcedure`, `AotProcedureAbi`, `AotCallStub` |
| Shared infrastructure | *(none)* | `Compiler`, `Pass4RegistersFinalize`, `AsmFragmentTemplateSynthesizer` |

---

## [LTO-OVERVIEW] What LTO Linking Means

In the LTO model each source file is compiled only through the first three compiler
passes. The result — a fully optimised, architecture-independent SSA program — is
written to a `.o` file. No register assignment, ZP placement, or code generation
has occurred yet.

The linker merges the SSA programs from all `.o` files into a single combined
program and then runs passes 4 and 5 on the combined program. Because register
allocation and code generation see the entire program at once, they can make
globally optimal decisions: variables that could live in a CPU register in one
module but had to spill in another can now be allocated consistently, and ZP space
can be shared across any pair of non-simultaneously-live variables regardless of
which source file they came from.

Primary implementation classes (planned):
- `Compiler` (split at pass 3 / pass 4 boundary)
- `LtoSsaSnapshot` (new: serialise/deserialise post-pass-3 SSA)
- `LtoProgramMerger` (new: merge N SSA programs into one)
- `LtoLinker` (new: invoke pass 4+5 on merged program)

LTO object files use the **`.lo`** extension ("link-time object"), distinguishing
them from AOT `.o` files at the filesystem level without reading their contents.
This mirrors the convention used by the GNU toolchain for LTO IR-carrying objects.

---

## [LTO-PASS-BOUNDARY-01] The Pass 3 / Pass 4 Boundary

KickC's pass structure divides naturally into two halves:

**Passes 1–3 — analysis (binding-agnostic)**

| Pass | Role |
|---|---|
| Pass 1 | Parse, type inference, SSA generation |
| Pass 2 | SSA optimisation (constant folding, dead-code elimination, …) |
| Pass 3 | Liveness analysis, call-graph analysis, equivalence-class construction |

After pass 3 the program is fully defined at the SSA level: all variables have types
and live ranges, calling conventions are baked into the SSA structure, and no
architecture-dependent decisions have been made.

**Passes 4–5 — allocation and generation (binding-specific)**

| Pass | Role |
|---|---|
| Pass 4 | Register/ZP allocation, uplift optimisation |
| Pass 5 | ASM generation, peephole optimisation |

Pass 4 is where all binary-shape decisions are made. It reads the `var_model` floor
constraint and the equivalence classes produced by pass 3, then assigns every
variable to a concrete CPU register or memory address.

The LTO serialisation point is therefore: **save after pass 3, load before pass 4**.

```plantuml
@startuml LTO-DIAG-01
hide stereotype
skinparam defaultFontName Arial
skinparam shadowing false
skinparam ArrowColor #555555
skinparam rectangle {
    BackgroundColor<<proc>> #FFD966
    BorderColor<<proc>>     #C8A000
    FontColor<<proc>>       #333333
    RoundCorner<<proc>>     8
    BackgroundColor<<data>> #C5E0B3
    BorderColor<<data>>     #548235
    FontColor<<data>>       #333333
    RoundCorner<<data>>     2
}

rectangle "Pass 1 — SSA generation"                    <<proc>> as p1
rectangle "Pass 2 — SSA optimisation"                  <<proc>> as p2
rectangle "Pass 3 — Liveness +\nequivalence classes"   <<proc>> as p3
rectangle ".lo file (SSA snapshot)"                     <<data>> as p4
rectangle "Pass 4 — Register /\nZP allocation"         <<proc>> as p5
rectangle "Pass 5 — ASM generation"                    <<proc>> as p6
rectangle "Linked output program"                      <<data>> as p7

p1 --> p2
p2 --> p3
p3 ..> p4 : write
p4 ..> p5 : read (merged)
p5 --> p6
p6 ..> p7 : produce
@enduml
```

---

## [LTO-FORMAT-01] Object File Format

LTO object files carry the **`.lo`** extension. The file is a JSON document handled
by `LtoLinkObjectFile`. It shares the `target_platform`, `library`, `call_graph`,
and `resources` sections with the AOT format (`AotLinkObjectFile`, see
[AOT-FORMAT-01]) but replaces the `globals` / `procedures` (frozen ASM) sections
with a single `ssa_snapshot` section:

| Section | Content |
|---|---|
| `target_platform` | CPU and platform name |
| `library` | Optional library label for the module |
| `format` | `"lto"` — redundant safety check (extension already implies LTO) |
| `call_graph` | Caller → callee edges (used for ZP lifetime sharing at merge time) |
| `ssa_snapshot` | Serialised post-pass-3 SSA program (see [LTO-FORMAT-02]) |
| `resources` | Auxiliary files |

The linker entry point routes files by extension: `.o` files go to `AotLinker`,
`.lo` files go to `LtoLinker`. The `format` field inside the JSON acts as a
secondary sanity check only. Both linkers can coexist in the same link invocation;
pre-compiled AOT `.o` libraries that do not ship source are accepted alongside LTO
`.lo` modules.

---

## [LTO-FORMAT-02] SSA Snapshot Contents

The `ssa_snapshot` section encodes everything produced by passes 1–3 that is
needed by pass 4:

- **Symbol table**: all scopes, procedures, variables, types, and their
  `var_model` floor constraints.
- **SSA statements**: the complete control-flow graph in SSA form for every
  procedure, including phi statements, assignments, and call statements.
- **Equivalence classes**: the variable live-range groups produced by pass 3,
  including their computed weights.
- **Call graph**: procedure call edges with call-site statement references.
- **Liveness sets**: live-in / live-out sets per basic block.

The serialised form must be sufficient for `Pass4RegistersFinalize` and
`Pass4RegisterUpliftCombinations` to run without re-running any earlier pass.

`LtoSsaSnapshot` (new class) handles serialisation and deserialisation of this
structure. It does not depend on `AsmProgram` or any code-generation state.

---

## [LTO-MERGE-01] Program Merging

`LtoProgramMerger` (new class) takes the SSA snapshots from all loaded `.o` files and
produces a single combined `Program` object ready for pass 4:

1. **Namespace isolation**: each module's symbol table is imported under a
   namespace derived from its library label, preventing name collisions.
2. **Duplicate resolution**: if two modules declare the same extern symbol and
   one provides a definition, the definition is kept and the extern reference
   is rebound.
3. **Call-graph union**: the combined call graph is the union of all module
   call graphs.
4. **Equivalence-class merge**: equivalence classes are per-procedure and do not
   need cross-module merging; they are imported as-is.
5. **Liveness recomputation**: liveness sets may optionally be recomputed on the
   combined program to reflect inter-module call edges, or they can be reused
   from the snapshots if call boundaries are treated conservatively.

```plantuml
@startuml LTO-DIAG-02
hide stereotype
skinparam defaultFontName Arial
skinparam shadowing false
skinparam ArrowColor #555555
skinparam rectangle {
    BackgroundColor<<data>> #C5E0B3
    BorderColor<<data>>     #548235
    FontColor<<data>>       #333333
    RoundCorner<<data>>     2
    BackgroundColor<<proc>> #B3D9FF
    BorderColor<<proc>>     #5B9BD5
    FontColor<<proc>>       #333333
    RoundCorner<<proc>>     8
}

rectangle "SSA snapshot A"                 <<data>> as m1
rectangle "SSA snapshot B"                 <<data>> as m2
rectangle "SSA snapshot N..."              <<data>> as m3
rectangle "LtoProgramMerger"               <<proc>> as m4
rectangle "Namespace isolation"            <<proc>> as m5
rectangle "Extern / definition resolution" <<proc>> as m6
rectangle "Call-graph union"               <<proc>> as m7
rectangle "Equivalence-class import"       <<proc>> as m8
rectangle "Combined Program (pre-pass-4)"  <<data>> as m9

m1 --> m4 : input
m2 --> m4 : input
m3 --> m4 : input
m4 --> m5
m5 --> m6
m6 --> m7
m7 --> m8
m8 ..> m9 : produce
@enduml
```

---

## [LTO-ALLOC-01] Global Register Allocation

Once the combined program is assembled, pass 4 runs exactly as it does in the
single-file AOT case:

1. `Pass4RegistersFinalize` assigns each equivalence class to a CPU register or
   ZP/main-memory address, respecting `var_model` floor constraints.
2. `Pass4RegisterUpliftCombinations` searches the uplift space globally, treating
   the combined program as a single scope tree. Variables from different modules
   compete for and share the same register set on equal terms.
3. ZP address allocation takes place across the entire combined symbol table;
   non-simultaneously-live variables from different modules can share a ZP byte.

This is the key advantage over AOT: a variable that is the inner-loop bottleneck
in one module but is only touched rarely in another will be allocated to a CPU
register based on its global weight, not on the local weight computed inside
its own module.

---

## [LTO-VAR-MODEL-01] var_model Interaction

The `var_model` pragma sets a floor constraint on individual variables in the
symbol table (`variable.memoryArea`). This constraint is preserved in the SSA
snapshot and honoured by `Pass4RegistersFinalize.reallocateMemRegisters()` in
exactly the same way as in the single-file path.

Because the floor constraint is per-variable rather than per-module, a library
compiled with `var_model(mem)` can coexist in the same merged program with a
consumer compiled with `var_model(zp)`. Pass 4 honours each variable's own
constraint independently.

Importantly, `var_model` is an internal variable placement constraint and does
**not** influence the calling convention. Two modules that differ only in their
`var_model` choice produce structurally identical SSA and can be merged without
any special handling. LTO therefore requires only one build per calling convention,
not one per `(calling_convention, var_model)` pair.

---

## [LTO-CALLING-CONV-01] Calling Convention Constraint

The calling convention (`__varcall` vs `__stackcall`) determines how parameters
and return values are passed between procedures. This decision is baked into the
SSA structure during pass 1 (procedure signature lowering) and is therefore already
frozen in the `.o` file.

LTO does not change the calling convention semantics: if a library procedure is
compiled with `__varcall`, its callers must use the same convention. The convention
is recorded in the procedure's symbol-table entry and is part of the SSA snapshot.

Where LTO helps is that, within a fixed calling convention, the actual register or
ZP address used for each parameter is determined globally by pass 4 rather than
independently per module. Both caller and callee see the same allocation outcome,
so no call-site marshaling is ever needed.

LTO still requires separate builds for `__varcall` vs `__stackcall` — one variant
per calling convention. It does not require separate builds for `var_model`
choices.

---

## [LTO-AOT-COMPAT-01] Coexistence with AOT Libraries

A linker invocation may mix LTO and AOT object files. The linker entry point routes
by file extension:

- **`.lo` files**: SSA snapshot is loaded and handed to `LtoProgramMerger`.
- **`.o` files**: treated exactly as today — frozen ASM is loaded and processed by `AotLinker`.

The interface between the two worlds is the call boundary: an LTO module that calls
an AOT library procedure must emit call-site marshaling code. This is handled via the
AOT caller-side ABI adaptation mechanism described in [AOT-LINK-PHASE-01]:
the AOT library's `AotProcedureAbi` descriptor is read and marshaling ASM is synthesised
using the fragment system by `AotLinker.resolveCallSiteAbi()`.

```plantuml
@startuml LTO-DIAG-03
hide stereotype
skinparam defaultFontName Arial
skinparam shadowing false
skinparam ArrowColor #555555
skinparam rectangle {
    BackgroundColor<<data>> #C5E0B3
    BorderColor<<data>>     #548235
    FontColor<<data>>       #333333
    RoundCorner<<data>>     2
    BackgroundColor<<proc>> #B3D9FF
    BorderColor<<proc>>     #5B9BD5
    FontColor<<proc>>       #333333
    RoundCorner<<proc>>     8
}

rectangle "LTO .lo files"                                  <<data>> as c1
rectangle "AOT .o files"                                   <<data>> as c2
rectangle "LtoProgramMerger\n→ Pass 4+5 → merged LTO ASM" <<proc>> as c3
rectangle "AotLinker\n→ ZP alloc → frozen ASM"            <<proc>> as c4
rectangle "resolveCallSiteAbi()\n(AOT-LINK-PHASE-01)"      <<proc>> as c5
rectangle "Linked output program"                          <<data>> as c6

c1 --> c3 : input
c2 --> c4 : input
c3 --> c5 : LTO side call stubs
c4 --> c5 : ABI descriptors
c5 ..> c6 : stitch
@enduml
```

---

## [LTO-CHANGES-01] Required Changes in KickC

| Class | Status | Change |
|---|---|---|
| `Compiler` | extend (existing) | Add compile-to-pass-3 mode; add save-SSA-snapshot mode |
| `LtoSsaSnapshot` | new | Serialise/deserialise post-pass-3 `Program` state |
| `LtoProgramMerger` | new | Merge N `LtoSsaSnapshot` instances into one combined `Program` |
| `LtoLinkObjectFile` | new | Read/write `format: "lto"` `.o` files; delegates to `LtoSsaSnapshot` |
| `LtoLinker` | new | Detect LTO `.o` files; invoke `LtoProgramMerger`; run pass 4+5 on combined program |
| `Pass4RegistersFinalize` | unchanged | Runs unchanged on merged program |
| `Pass4RegisterUpliftCombinations` | unchanged | Runs unchanged on merged program |
| `Pass5GenerateAndOptimizeAsm` | unchanged | Runs unchanged on merged program |

---

## [LTO-KNOWN-ISSUES] Known Limitations

- The SSA snapshot format must be versioned; any change to the SSA IR representation
  invalidates existing `.o` files.
- Recomputing liveness across module boundaries after merging can be expensive for
  large programs; conservative reuse of per-module liveness sets is a safe
  approximation but may reduce uplift quality slightly.
- AOT libraries that do not ship an `abi` descriptor ([AOT-ABI-DESCRIPTOR-01])
  cannot participate in the mixed LTO+AOT link; they must be recompiled or
  manually annotated.
- Programs that rely on `__address()` or explicit ZP-address pragmas inside
  library modules must have those constraints included in the SSA snapshot to
  be honoured by the global allocator.

---

## [LTO-TODO] Pending Work

- Design the `LtoSsaSnapshot` serialisation format (JSON schema or binary).
- Implement `LtoSsaSnapshot.write(Program, Path)` and `LtoSsaSnapshot.read(Path): Program`.
- Implement `LtoProgramMerger.merge(List<Program>): Program`.
- Implement `LtoLinkObjectFile` read/write with `format: "lto"`.
- Implement `LtoLinker` with format detection, `LtoProgramMerger` invocation, and global pass 4+5.
- Add mixed-mode tests: LTO modules calling AOT libraries and vice versa.
- Benchmark pass-4 performance on large merged programs to validate scalability.
- Define strategy for incremental re-linking when only one module changes
  (partial SSA merge).

---

## [LTO-TRACEABILITY] Code Mapping

- `Compiler` (pass boundary) → [LTO-PASS-BOUNDARY-01]
- `LtoLinkObjectFile` → [LTO-FORMAT-01]
- `LtoSsaSnapshot` → [LTO-FORMAT-02]
- `LtoProgramMerger.merge()` → [LTO-MERGE-01]
- `LtoLinker` → [LTO-AOT-COMPAT-01]
- `Pass4RegistersFinalize.reallocateMemRegisters()` → [LTO-ALLOC-01], [LTO-VAR-MODEL-01]
- `Pass4RegisterUpliftCombinations` → [LTO-ALLOC-01]
- `AotLinker.resolveCallSiteAbi()` (AOT enhanced) → [LTO-AOT-COMPAT-01]






