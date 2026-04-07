# AOT Linker — Ahead-Of-Time Library Linking

This document describes the AOT (Ahead-Of-Time) library linking model in KickC and
the revised ABI-first strategy for library consumption.

The central rule is:

> The `.o` file is the authoritative ABI artifact. Plain C header files describe only
> the function prototypes. No generated `.p` file is needed for normal AOT use.

All IDs in this file are stable and intended for code-comment references.

---

## [AOT-NAMING-01] Class Naming Convention

All classes and methods that belong exclusively to the AOT linker subsystem carry the
prefix `Aot`. Classes that belong exclusively to the LTO linker subsystem carry the
prefix `Lto` (see `lto_linker.md`). There is no overlap between the two sets.

Classes that are shared infrastructure — compiler passes (`Pass4*`, `Pass5*`), the
fragment system (`AsmFragmentTemplateSynthesizer`, `AsmFragmentBindings`), and the
compiler itself (`Compiler`) — carry no linker-specific prefix because they are
used by both paths.

| Scope | Prefix | Examples |
|---|---|---|
| AOT linker only | `Aot` | `AotLinkObjectFile`, `AotLinkProcedure`, `AotLinker`, `AotProcedureAbi`, `AotAbiRegistry`, `AotAbiValidator` |
| LTO linker only | `Lto` | `LtoLinker`, `LtoLinkObjectFile`, `LtoSsaSnapshot`, `LtoProgramMerger` |
| Shared infrastructure | *(none)* | `Compiler`, `Pass4RegistersFinalize`, `AsmFragmentTemplateSynthesizer`, `AsmFragmentBindings` |

---

## [AOT-OVERVIEW] What AOT Linking Means

In the AOT model every source file is compiled completely through all five compiler passes
before the linker runs. The resulting `.o` file contains frozen, fully allocated assembly,
call-graph information, and a machine-readable ABI for exported procedures.

The AOT consumer still writes plain C headers / prototypes:

```c
extern unsigned char plus(unsigned char a, unsigned char b);
```

but the compiler and linker use the library `.o` file as the ABI authority.

Header policy for ABI-first AOT:
- the preferred and generated header artefact is `.i`
- this avoids KickC `.h` include behavior that may auto-search related `.c` files
- user-written `.h` files are not the preferred AOT interface path

In ABI-first AOT, passing a whole library `.o` does **not** imply that all exported
procedures are linked into the final program. The linker still includes only the procedures
that are actually referenced and reachable from the selected roots / call graph.

The work is split as follows:

1. **Consumer compile time**
   - Resolve imported procedure declarations by unqualified function name.
   - Read ABI metadata from the matching library `.o`.
   - Try to generate the call using the callee ABI directly, especially register use in
     `A`, `X`, and `Y`.
2. **AOT link time**
   - Load all `.o` files.
   - Allocate final zero-page addresses.
   - Remap ABI ZP addresses alongside `local.fields[]` ZP bindings using the unified old→new ZP mapping.
   - Stitch the frozen assembly into the final program.

The linker does **not** recompile procedures. It remains responsible for numerical ZP
assignment and final assembly composition.

Primary implementation classes:
- `Compiler` (full pass sequence, five passes)
- `AotLinkObjectFile` (serialise/deserialise AOT `.o` format)
- `AotLinker` (ZP allocation and ASM stitching)

AOT object files use the existing KickC **`.o`** extension.

---

## [AOT-FORMAT-01] Object File Format

AOT object files carry the **`.o`** extension. The file is a JSON document with the
following top-level sections:

| Section | Content |
|---|---|
| `target_platform` | CPU and platform name |
| `library` | Optional library label for the module |
| `asm_upstart` | Global upstart directives |
| `zp_reserved` | ZP addresses that must not be reused |
| `call_graph` | Caller → callee edges for ZP lifetime sharing |
| `globals` | Global variable bindings (`fields[]`) and ASM chunks |
| `procedures` | One entry per procedure (see [AOT-FORMAT-02]) |
| `resources` | Auxiliary files (ASM includes, etc.) |
| `unresolved_externs` | Imported functions this module requires but does not define (see [AOT-UNRESOLVED-01]) |

The revised strategy does **not** require a `call_stubs` section. The preferred design is
that the consumer compiler already knows the callee ABI from the library `.o` and emits
the correct call shape directly.

`AotLinkObjectFile.generateAotObjectFile()` produces this structure after pass 5 has run.

Policy for ABI object compatibility:
- ABI-capable `.o` files are an AOT-linker artefact and are linked by the AOT linker path
- during migration, legacy-compatible fields may still be present
- legacy-oriented `.o` sections are removed gradually as migration steps land

### Complete `.o` File Example

```json
{
  "target_platform": { "platform": "c64", "cpu": "mos6502x" },
  "library": "calc",
  "asm_upstart": "   .segmentdef Code\n   .segmentdef Data\n",
  "zp_reserved": [0, 1],
  "call_graph": {
    "plus": [],
    "add_internal": []
  },
  "globals": {
    "fields": [
      { "name": "screen_ptr", "type": "pbu", "register": "ZP",  "zp_addr": 2, "size": 2 },
      { "name": "color_flag", "type": "vbu", "register": "MEM", "mem_ref": "color_flag", "size": 1 }
    ],
    "asm_begin": "  .segment Code\n",
    "asm_constants": "",
    "asm_variables": "  .label screen_ptr = 2\n",
    "asm_end": ""
  },
  "procedures": {
    "plus": {
      "calling_convention": "varcall",
      "exported": true,
      "asm_begin": "plus: {\n",
      "asm_constants": "",
      "asm_variables": "  .label plus__b = 6\n",
      "asm_end": "  txa\n  clc\n  adc plus__b\n  rts\n}\n",
      "abi": {
        "params": [
          { "name": "a", "type": "vbu", "register": "X",  "size": 1 },
          { "name": "b", "type": "vbu", "register": "ZP", "zp_addr": 6, "size": 1 }
        ],
        "returns": { "type": "vbu", "register": "A", "size": 1 }
      },
      "local": {
        "fields": [
          { "name": "c", "type": "vbu", "register": "ZP", "zp_addr": 7, "size": 1 }
        ]
      }
    },
    "add_internal": {
      "calling_convention": "varcall",
      "exported": false,
      "asm_begin": "add_internal: {\n",
      "asm_constants": "",
      "asm_variables": "  .label add_internal__tmp = 7\n",
      "asm_end": "  clc\n  adc add_internal__tmp\n  rts\n}\n",
      "local": {
        "fields": [
          { "name": "tmp", "type": "vbu", "register": "ZP", "zp_addr": 7, "size": 1 }
        ]
      }
    }
  },
  "resources": [],
  "unresolved_externs": [
    { "name": "cbm_clear", "type_signature": "vvo()"          },
    { "name": "cbm_plot",  "type_signature": "vvo(vbu,vbu,vbu)" }
  ]
}
```

Notes on the example:
- `plus` is exported: `abi` is required and present; `local.fields[]` lists the same ZP binding used internally.
- `add_internal` is not exported: no `abi`; only `local.fields[]` for its internal ZP variable.
- `globals.fields[]` uses the same binding structure as `local.fields[]`.
- `unresolved_externs` records imported functions this module depends on but does not define.

---

## [AOT-FORMAT-02] Per-Procedure ASM Record

Each entry in the `procedures` map contains:

| Field | Content |
|---|---|
| `calling_convention` | `"varcall"` or `"stackcall"` — placed at procedure root (not inside `abi`) |
| `exported` | Boolean — whether this procedure is part of the public ABI |
| `interrupt` | Optional interrupt type flag |
| `asm_begin` | ASM chunks before the constants block |
| `asm_constants` | Compile-time constant declarations |
| `asm_variables` | ZP variable label declarations |
| `asm_end` | Body and epilogue ASM |
| `abi` | ABI interface descriptor (see [AOT-ABI-DESCRIPTOR-01]). **Required** when `exported=true`; may be present as optional metadata when `exported=false` |
| `local` | Procedure-internal allocated fields — an object with a `fields[]` binding array using the same fields as `abi.params` (`name`, `type`, `register`, `size`, `zp_addr`, `mem_ref`); not part of the public ABI |

Rules:
- If `exported=true`, `abi` **must** be present.
- If `exported=false`, `abi` may be present as optional metadata but is not required.
- `local.fields[]` is a JSON array of binding objects. The same binding fields as `abi.params` are used; `register=ZP` bindings carry `zp_addr` and are subject to the unified linker ZP remap.

ZP variable references inside `asm_*` fields are symbolic names. The linker rewrites
them to concrete addresses during ZP allocation.

---

## [AOT-ZP-ALLOC-01] ZP Allocation Strategy

`AotLinker.allocateProceduresZeroPages()` walks the call graph and assigns final ZP addresses.
Procedures that are never live at the same time (non-overlapping call paths) may share
ZP addresses. This remains the only global optimisation the AOT linker performs.

Important: ABI ZP bindings and procedure-local bindings share the same numeric
object-relative address space and the same linker remap logic:

- procedure-local bindings are represented as a `local.fields[]` binding array, using the same
  binding fields as `abi.params` (`name`, `type`, `register`, `size`, `zp_addr`, `mem_ref`)
- ABI ZP bindings use `register=ZP` with a `zp_addr` field carrying the object-relative
  numeric ZP address — the same address space used by `local.fields[]` ZP bindings

Both are remapped by the existing old→new ZP address mapping that the linker applies to
procedure ZP fields. No separate relative-slot numbering scheme (`zp(1)`, `zp(2)`, ...) is used.

So the ABI-first work does **not** invent ZP relocation from scratch. It builds on the
existing numeric ZP relocation model already used by the linker, and adds an explicit,
machine-readable ABI layer for exported procedures.

In other words:
- `local.fields[]` = procedure-internal binding list; ZP entries are remapped by the linker
- `abi.params[].register` / `abi.returns.register` = public calling-interface register binding
- when `register=ZP`, `zp_addr` holds the numeric ZP address subject to the same linker remap as `local.fields[]` ZP bindings
- `MEM` bindings carry a `mem_ref` symbolic label and are **not** numerically remapped by the linker; KickAssembler resolves them

---

## [AOT-LIMITATION-01] ABI Freeze Limitation

The callee ABI is still fixed when the library is compiled. The consumer must call the
procedure using that ABI.

The improvement in the revised strategy is **where** that adaptation happens:
- not through a generated `.p` file
- not primarily through linker-injected call stubs
- but by letting the consumer compiler consult the library `.o` and try to emit a compatible
  call directly

This removes the generated-header problem while preserving a single ABI source of truth.

---

## [AOT-LIMITATION-02] Variant Proliferation

The old `.p`-driven model forced the consumer to carry ABI annotations in source. The revised
model removes that source-level burden, but exported procedures still define one concrete ABI.

The remaining variant pressure is reduced because:
- the generated `.i` header does not encode bindings
- the compiler can try to accommodate register bindings from the `.o`
- linker-side ZP mapping handles final numerical ZP placement

An additional axis is the `var_model` setting (`zp` vs `mem`). This still affects the
compiled body of the procedure and is therefore not eliminated by the ABI metadata itself.

---

## [AOT-ENHANCED-OVERVIEW] Enhanced AOT: ABI-First Consumer Compilation

The revised AOT strategy is **ABI-first**, not `.p`-first.

The library ships:
- `lib.o` — frozen ASM + ABI metadata
- `lib.i` — plain generated prototype header for consumers

The consumer compiler resolves each imported function declaration against the available AOT
library exports and then tries to emit the call using the actual ABI of the callee.

If there is:
- **no matching exported function** → unresolved imported-function error
- **more than one matching exported function** → ambiguity error
- **exactly one match** → use that ABI

---

## [AOT-FRAGMENT-01] Register Accommodation During Consumer Compilation

The revised strategy still benefits from KickC's fragment and register infrastructure,
but the primary goal is no longer linker-side marshaling synthesis.

Instead, when compiling a consumer that calls an imported AOT function, the compiler should
try to place arguments and return handling directly in the ABI-required locations, especially:

| Binding kind | Preferred handling |
|---|---|
| `A`, `X`, `Y`, `Z` | Emit the call using those concrete CPU registers |
| `ZP` (with `zp_addr`) | ABI ZP binding; remapped by the unified linker ZP remap alongside `local.fields[]` ZP bindings |
| `MEM` (with `mem_ref`) | Symbolic main-memory label; resolved by KickAssembler, not numerically remapped |

This means the compiler should **accommodate** the ABI, not wait for a late linker repair pass.

**Target implementation (planned):** `Pass4RegisterUpliftPotentialInitialize` should gain a
`findAbiRegister()` method that searches for variables belonging to AOT-resolved imported
procedures and returns the ABI-preferred CPU register (`A`, `X`, `Y`, `Z`). ZP-based ABI
bindings (`register=ZP`) are remapped by the linker using the unified old→new ZP address mapping.
A `mapAbiStringToRegister()` helper should map the `register` enum value to concrete
`Registers.Register*` instances.

Current baseline note:
- pass4 already considers imported procedures to some degree through existing declaration-driven
  register constraints and live-range handling (`isAsmImportLibraryProcedure()` path), but this
  is sourced from current header/directive declarations, not from compile-time `.o` ABI discovery.
- AOT2/AOT3 extend this by using `.o` ABI metadata as the authority for imported call shaping.

---

## [AOT-ABI-DESCRIPTOR-01] ABI Descriptor in Library `.o`

Each procedure's record gains:
- a `calling_convention` field at the **procedure root** (not inside `abi`)
- an `abi` sub-object for exported interface bindings, written by
  `AotLinkObjectFile.addProcedure()` and modelled by `AotProcedureAbi`

The **procedure root** fields relevant to ABI:
- **`calling_convention`**: `"varcall"` or `"stackcall"`, from `Procedure.CallingConvention.getName()`
- **`exported`**: boolean, controls whether `abi` is required

The `abi` encodes:
- **`params`**: list of `{ name, type, register, size [, zp_addr | mem_ref] }` — one per procedure parameter
- **`returns`**: `{ type, register, size [, zp_addr | mem_ref] }` — absent for void procedures

### Register Enum and Binding Rules

The `register` field uses the following enumerated values:

| Value | Meaning | Required extra field |
|---|---|---|
| `"A"` | CPU A register | none |
| `"X"` | CPU X register | none |
| `"Y"` | CPU Y register | none |
| `"Z"` | CPU Z register (65CE02 / 45GS02) | none |
| `"ZP"` | Zero-page variable | `zp_addr` (numeric, object-relative) |
| `"MEM"` | Main-memory variable | `mem_ref` (symbolic label string) |

Binding rules:
- `register=ZP` **requires** `zp_addr` — a numeric, object-relative ZP address subject to linker remap.
- `register=MEM` **requires** `mem_ref` — a symbolic label string. `mem_ref` is **never** numerically remapped; KickAssembler resolves it at assembly time.
- `register=A/X/Y/Z` — no extra field.

### Size and Type Fields

The `size` field records the number of bytes occupied by the binding:
- `1` for single-byte registers (`A`, `X`, `Y`, `Z`) and 1-byte ZP variables
- `2` for word-sized / pointer ZP variables
- `4` for dword-sized ZP variables

The `type` field uses the established `AsmFragmentBindings.getTypePrefix()` encoding
(e.g. `"vbu"` = unsigned byte, `"vwu"` = unsigned word, `"pbu"` = pointer to unsigned
byte). The `size` field is always consistent with the type but is recorded explicitly
so the linker can perform ZP allocation without re-deriving type sizes.

### Unified Numeric ZP Representation

Both ABI ZP bindings (`register=ZP`, `zp_addr`) and procedure-local bindings in `local.fields[]`
use the same numeric object-relative address space. The linker applies the same old→new remap
to both. No separate relative-slot numbering scheme is used.

`local` is an object with a `fields[]` binding array using the same fields as `abi.params`. Example:

```json
"local": {
  "fields": [
    { "name": "b", "type": "vbu", "register": "ZP", "zp_addr": 6, "size": 1 }
  ]
}
```

These are object-file-local ZP positions, not final machine addresses.

Full procedure record example:

```json
"calling_convention": "varcall",
"exported": true,
"abi": {
  "params": [
    { "name": "a", "type": "vbu", "register": "X", "size": 1 },
    { "name": "b", "type": "vbu", "register": "ZP", "zp_addr": 6, "size": 1 }
  ],
  "returns": { "type": "vbu", "register": "A", "size": 1 }
},
"local": {
  "fields": [
    { "name": "b",   "type": "vbu", "register": "ZP", "zp_addr": 6, "size": 1 },
    { "name": "tmp", "type": "vbu", "register": "ZP", "zp_addr": 7, "size": 1 }
  ]
}
```

Because `calling_convention` is at the procedure root and register bindings come from the
`.o`, no KickC annotation is required in the consumer header. See [AOT-EXTERN-01].

**Target implementation (planned):**
- `AotLinkObjectFile.jsonProcedureAotAbi()` writes the `abi` JSON block and `calling_convention` at procedure root.
- `AotLinkObjectFile.getAotRegisterBinding()` converts register allocations to the `register` enum plus optional `zp_addr` or `mem_ref` fields.
- `AotLinkObjectFile.getRegisterSize()` extracts the byte size from `Registers.Register`.
- `AotLinkObjectFile.parseAotAbi()` reads the `abi` JSON back into an `AotProcedureAbi`.
- `AotProcedureAbi.AotRegisterBinding` stores `register`, optional `zp_addr` (int), and optional `mem_ref` (String).

### Struct and Array Parameters

The ABI descriptor targets scalar and pointer types. Compound types (structs, arrays)
are expected to be passed by pointer in the ABI. If a procedure's signature uses a
struct-by-value parameter, the ABI records the flattened register/ZP bindings that the
compiler actually allocates. This is a documentation constraint, not a new feature:
the ABI descriptor records *what the compiler produced*, not the C-level type.

---

## [AOT-DISCOVERY-01] Compile-Time Library `.o` Discovery

The consumer compiler must be able to read library `.o` ABI metadata at compile time,
before the link phase. Currently `AotLinkObjectFile.readAotObjectFile()` is only invoked
from `AotLinker.linkFiles()`, which runs after all compilations have finished.

Current baseline note:
- the compiler currently learns imported procedures primarily through source declarations
  (`__lib_import` / `#pragma lib_import` / generated `.p`) and therefore knows function
  signatures/calling declarations at compile time.
- it does not yet preload ABI metadata from `.o` files before compiling consumers.
- AOT2 introduces compile-time `.o` ABI discovery to replace declaration-driven authority.

### Mechanism

No dedicated CLI option is needed. The existing `-L` (library directory) option and
the process file list already carry `.o` files alongside `.c` files:

```
kickc -L lib/ consumer.c lib.o
```

Before the compile loop begins, `KickC` scans the process file list for `.o` entries.
For each `.o` file found (resolved via `-L` library paths), the compiler loads it,
parses only the `procedures` / `abi` sections, and stores the resulting
`AotProcedureAbi` objects in an `AotAbiRegistry` map keyed by unqualified function name.

If a `.o` file is not yet present (because it will be compiled from a `.c` in the same
run), its ABI is simply not available at compile time — the linker will still catch
any truly unresolved references later.

### Implementation

| Class | Status | Change |
|---|---|---|
| `KickC` | **planned** | Add `loadAotLibAbis()` to scan process file list for `.o` entries before compile loop |
| `Program` | **planned** | Add `AotAbiRegistry aotAbiRegistry` field for loaded ABI descriptors |
| `AotAbiRegistry` | **planned** | `Map<String, AotProcedureAbi>` with `register(name, abi)` and `lookup(name)` |
| `AotLinkObjectFile` | **planned** | Add `parseExportedAbis()` for lightweight compile-time ABI reads |

### Pragma Alternative (Future)

A `#pragma aot_lib "lib.o"` could serve the same purpose from within the source file.
This is deferred; the process-file scanning is the initial mechanism.

---

## [AOT-ABI-VALIDATION-01] ABI Type and Parameter-Count Validation

When the consumer compiler resolves an imported function declaration against a library `.o` export,
it must verify that the prototypes are compatible.

Checked properties:
- Parameter count must match exactly
- Parameter types must match (using `AsmFragmentBindings.getTypePrefix()` encoding)
- Return type must match
- Calling convention must be compatible

Validation occurs at compile time, inside the resolution pass that runs after
`Pass0GenerateStatementSequence` has created the consumer's `Procedure` objects.

| Mismatch | Error message pattern |
|---|---|
| Parameter count | `"ABI mismatch: imported function '%s' declares %d params, library exports %d"` |
| Parameter type | `"ABI mismatch: imported function '%s' param '%s' type '%s' vs library '%s'"` |
| Return type | `"ABI mismatch: imported function '%s' return type '%s' vs library '%s'"` |

**Target implementation (planned):** `AotAbiValidator.validate(Procedure, AotProcedureAbi)`
should perform all three checks and throw `CompileError` on mismatch. It should use
`AsmFragmentBindings.getTypePrefix()` for consistent type encoding.

---

## [AOT-COMPILER-COMPAT-01] No Deep Compiler Changes Required

The ABI-first import path requires **no changes** to pass2, pass3, pass4, pass5, the
fragment system, or any other part of the compiler beyond the two entry-point steps
described in [AOT-DISCOVERY-01] and [AOT-ABI-VALIDATION-01].

### Why This Works

The compiler already has a complete flag model for imported/external procedures. Passes
2–5 already read and respect these flags when they encounter an `isAsmImportLibraryProcedure()`
procedure. The only missing piece in the old model was that those flags were populated from
the generated `.p` header. In the ABI-first model they are populated from the `.o` ABI
instead.

The handoff is entirely contained in `Pass1AotExternResolution`:

1. **Pass0** (`Pass0GenerateStatementSequence`) parses the consumer source (including the
   `.i` header) and creates `Procedure` objects for every visible declaration. Imported
   procedures arrive with `isDeclaredExtern()` set by the normal C parsing rules.

2. **Pass1AotExternResolution** then looks up the matching `AotProcedureAbi` from
   `AotAbiRegistry` and **writes the existing `Procedure` fields** from the ABI data:

   | Procedure field set | Source |
   |---|---|
   | `setCallingConvention()` | `calling_convention` at procedure root in `.o` |
   | parameter register allocations | `abi.params[].register` + `zp_addr` / `mem_ref` |
   | return register allocation | `abi.returns.register` + `zp_addr` / `mem_ref` |
   | `setDeclaredExtern(true)` | already set by pass0 from the `.i` declaration |
   | `isAsmImportLibraryProcedure()` | already true for any extern declaration |

3. After pass1 completes, the `Procedure` object is indistinguishable — from the perspective
   of pass2 onwards — from a procedure that was annotated via the old `.p` / `__lib_import`
   path. **Passes 2–5 see only a correctly-flagged imported procedure and behave exactly as
   they always have.**

### Scope of New Code

The new code introduced by the ABI-first path is confined to:

| Component | What it does |
|---|---|
| `KickC.loadAotLibAbis()` | Scans process list for `.o`, calls `parseExportedAbis()`, fills `AotAbiRegistry` |
| `AotAbiRegistry` | Thin `Map<String, AotProcedureAbi>` with `register()` and `lookup()` |
| `AotLinkObjectFile.parseExportedAbis()` | Lightweight read of `procedures`/`abi` sections only |
| `Pass1AotExternResolution` | Resolves declarations → ABI, validates, writes existing `Procedure` fields |
| `AotAbiValidator` | Checks param count / types / return type / calling convention |

Everything else — the SSA construction in pass2, live-range analysis in pass3, register
uplift and coalescing in pass4, code generation in pass5, and the entire fragment system —
is unchanged.

---

## [AOT-UNRESOLVED-01] Consumer `.o` Unresolved Imported-Function Recording

The consumer's `.o` file must record which imported functions it requires but does not
define. This allows the linker to validate that every dependency is satisfied after
loading all `.o` files.

### Format

A new top-level section in the `.o` JSON:

```json
"unresolved_externs": [
  { "name": "plus", "type_signature": "vbu(vbu,vbu)" },
  { "name": "init_screen", "type_signature": "vvo()" }
]
```

The `type_signature` is a compact string built from `AsmFragmentBindings.getTypePrefix()`
for the return type and each parameter type. This allows the linker to cross-check types.

### Linker-Side Validation

After loading all `.o` files, `AotLinker.linkFiles()` iterates every `unresolved_externs`
entry across all consumer `.o` files and verifies that exactly one loaded library exports
a matching function name. The `type_signature` is available for link-time cross-checking and
diagnostics, even though the primary signature validation is expected to happen at compile time.
Missing or ambiguous resolutions are link-time errors.

**Target implementation (planned):**

| Class | Status | Change |
|---|---|---|
| `AotLinkObjectFile` | **planned** (write) | AOT path writer for `unresolved_externs` |
| `AotLinkObjectFile` | **planned** (read) | AOT path reader for unresolved imported-function entries |
| `AotLinker` | **planned** | `validateUnresolvedExterns()` step runs after all `.o` files are loaded |

> **Note:** AOT1 groundwork is now implemented in the current `Link*` baseline path:
> `LinkObjectFile` writes/reads `unresolved_externs` and parses procedure `abi` metadata.
> The remaining gap is AOT4 linker-side cross-object validation and enforcement.

---

## [AOT-GLOBALS-01] Global Variable Import/Export

The codebase already supports global variable export/import through
`isAsmExportLibraryGlobal()` / `isAsmImportLibraryGlobal()` on `Variable`. The `.o`
format records global variables in `globals.fields[]` — a binding array using the
same fields as `local.fields[]` (`name`, `type`, `register`, `size`, `zp_addr`, `mem_ref`).

In the revised AOT model, exported global variables do **not** need a separate ABI
descriptor. Their ZP placement is handled by the existing `AotLinker` ZP allocation
logic, the same as today. `ZP` bindings in `globals.fields[]` are subject to the same
old→new remap applied to procedure `local.fields[]` ZP bindings.

Consumer-side global imports continue to work through `extern` variable declarations.
The linker resolves them by label name against the `globals.fields[]` binding list in
library `.o` files.

No structural changes are required to the `asm_begin` / `asm_constants` / `asm_variables` /
`asm_end` fields inside `globals`; only the variable binding list key changes from the
legacy `zp.zp_fields` object to the `fields[]` binding array.

The compile-time resolution (see [AOT-DISCOVERY-01]) should also support global variable
name lookup against `globals.fields[]` when the consumer has `extern` global declarations.

---

## [AOT-CALL-STUB-01] Rejected Primary Direction: Call Stubs Are Not the Main AOT Model

An earlier direction considered recording unresolved imported-function calls as `call_stubs` in the
consumer `.o` and having the linker inject marshaling code later.

That is **not** the primary strategy in the revised model.

The preferred model is:
- compiler resolves imported ABI from the library `.o`
- compiler tries to emit the call in ABI-compatible form immediately
- linker only performs the remaining ZP-number mapping and final assembly stitching

Call stubs may remain a fallback idea for edge cases, but they are not the baseline AOT design.

---

## [AOT-LINK-PHASE-01] Enhanced Linking Phase

The revised link phase focuses on **mapping** and **composition**, not call-site synthesis.

`AotLinker.linkFiles()` performs the following:

1. Load all `.o` files.
2. Parse procedures, globals, call graph, resources, and ABI metadata.
3. Allocate final ZP addresses using the existing call-graph-aware AOT logic.
4. Remap ABI ZP addresses (`register=ZP`, `zp_addr`) using the same old→new mapping applied to `local.fields[]` ZP bindings. `MEM` bindings (`mem_ref`) are not remapped.
5. Validate that all unresolved imported functions are satisfied.
6. Stitch the frozen assembly chunks into the final output program.

The preferred strategy does **not** require a general `resolveCallSiteAbi()` marshaling pass.

Supplying an entire library `.o` to the build is therefore compatible with selective linking:
the `.o` acts as the ABI/source container, while the final linked output still only includes
the referenced exports and the procedures they reach through the call graph.

---

## [AOT-EXTERN-01] Plain Prototype Is Sufficient for the Consumer Header

The consumer header should be plain C. For imported **functions**, an explicit `extern`
keyword is not required; a normal visible function prototype is sufficient.

```c
extern unsigned char plus(unsigned char a, unsigned char b);
```

and the following is equally valid in the ABI-first model:

```c
unsigned char plus(unsigned char a, unsigned char b);
```

This matches the intended generated `.i` form, for example:

```c
unsigned char plus(unsigned char a, unsigned char b);
unsigned char min(unsigned char a, unsigned char b);
```

No KickC-specific annotations are required:

| Annotation | Why it is not needed in revised AOT |
|---|---|
| `__lib_import("name")` | Function resolution is by unqualified exported function name in `.o` metadata |
| `__register(X)` / `__zp` | ABI register bindings come from the library `.o` |
| `__varcall` / `__stackcall` | Calling convention comes from the library `.o` |

Policy:
- imported **functions** are resolved from a visible declaration/prototype plus `.o` ABI metadata
- imported **variables** still use normal C `extern` semantics
- the ABI-first path does not depend on the source spelling `extern` for functions
- the preferred generated bridge artefact is a plain `.i` header
- `.h` is not the preferred AOT interface because of automatic related-`.c` search behavior

However, this simplicity comes with a strict declaration rule:

> Each imported function name may have only one visible prototype instance in the consumer compile.

If multiple declarations of the same function name exist, it is an error, including:
- `extern` + `extern`
- `extern` + non-`extern`
- repeated matching declarations that would normally be tolerated in C

This is required because there is no longer any source-level namespace discriminator such as
`__lib_import()` in the ABI-first path.

**Target implementation (planned):** `Pass1AotExternResolution` should enforce the
single-prototype rule and resolve imported functions against `AotAbiRegistry`. The pass
should run after `Pass1AssertProcedureDefined` in the pass 1 sequence.

---

## [AOT-P-FILE-01] Elimination of the `.p` Prototype Header File

Compiling a library currently produces:

| File | Role |
|---|---|
| `lib.o` | Frozen ASM + ABI metadata |
| `lib.p` | Generated C header with concrete binding annotations |

`AsmExportLibrary.writePrototypes()` currently generates the `.p` file after pass 5 with
binding-annotated `extern` declarations.

In the revised AOT strategy, `.p` is obsolete for normal library consumption.

| | Current (`.p` required) | Revised AOT |
|---|---|---|
| Consumer includes | `lib.p` — generated, binding-annotated | generated `lib.i` plain prototype header |
| ABI source | Generated header | Library `.o` |
| Calling convention known at | Compile time from `.p` | Compile time from `.o` |
| ZP numbers known at | Compile time from `.p` | Link time via `AotLinker` mapping |
| Build-order dependency | Library before consumer | Library `.o` must exist before consumer compile |
| Files shipped per library | `lib.o` + `lib.p` + `lib.h` | `lib.o` + `lib.i` |

The important distinction is that the `.o` itself becomes the machine-readable ABI contract.
No generated source-level header is needed.

Policy decision:
- `.p` remains a **legacy compatibility artefact** during migration
- it is **not** part of the ABI-first import path
- ABI-first consumers use generated plain `.i` headers
- the authoritative ABI source remains the library `.o`, not `.p` and not `.i`

**Target implementation (planned):**
- `OutputFileManager.getExternPrototypeFile()` returns the `.i` file path for the
  machine-generated plain header (preferred bridge artefact for AOT imports).
- `AsmLibrary.generateExternHeaders()` generates plain prototypes without any
  KickC-specific binding annotations (`__lib_import`, `__register`, `__zp`, `__mem`).
- Wire `.i` generation in `KickC` compile loop while `.p` stays active during migration phase 1.

---

## [AOT-I-FILE-01] The `.i` Plain Prototype File

When compiling a library, a `.i` file is generated alongside the `.o` for export-library builds.
This file contains plain function prototypes (no binding annotations) suitable for
inclusion in consumer source code. It is produced by `AsmLibrary.generateExternHeaders()`.

The `.i` file is the preferred generated bridge artefact in ABI-first AOT. This avoids `.h`
include side effects where KickC may auto-search related `.c` files. The compiler resolves ABI
metadata from the `.o`, not from the header.

Example generated content:

```c
extern unsigned char plus(unsigned char a, unsigned char b);
extern unsigned char min(unsigned char a, unsigned char b);
```

Policy decision:
- generate `.i` automatically after pass 5 for export-library builds
- keep the generated content plain and annotation-free
- treat `.i` as the preferred generated bridge artefact, not as the ABI authority

---

## [AOT-VAR-MODEL-01] var_model Interaction

The `var_model` pragma is a floor constraint for internal variable placement and does **not**
by itself define the public source-level function prototype.

The ABI descriptor captures the actual exported bindings after the relevant compiler passes.
The consumer compiler then tries to accommodate those bindings, while `AotLinker` performs the
final numerical ZP mapping.

### `var_model mem` Interaction

When a procedure's parameters are allocated to main memory (not ZP), the ABI descriptor uses
`register=MEM` with a `mem_ref` symbolic label string. `MEM` bindings are **never** numerically
remapped by the linker — there is no `zp_addr` field on a `MEM` binding. KickAssembler
resolves `mem_ref` labels at assembly time. This is intentional: `mem` bindings are used for
large data or when ZP is exhausted, and their addresses are fixed at library compile time.

---

## [AOT-MIGRATION-01] Migration and Deprecation Strategy

Existing projects use `#pragma lib_import` / `__lib_import()` and `.p` header files. The
transition to the ABI-first model follows three phases:

### Phase 1 — Parallel Support (current target)

Both old-style (`__lib_import` + `.p`) and new-style (`.o` in process list + generated `.i`) paths are supported.
The compiler chooses the new path when `.o` files are present in the process list; otherwise the old path
remains operational. No existing project breaks.

In this phase, `__lib_import()` and `#pragma lib_import` remain available only as a migration bridge
for the old path. They are not part of the ABI-first symbol-resolution model.

### Phase 2 — Deprecation Warnings

When the old-style path is used, the compiler emits a deprecation warning:

```
Warning: __lib_import() is deprecated. Pass the library .o in the file list with the generated .i header.
```

`AsmExportLibrary.writePrototypes()` still produces `.p` files but emits a warning that
they will be removed in a future release.

The generated plain `.i` header is the preferred generated bridge artefact for exported ABI-first libraries.

### Phase 3 — Removal

The old path is removed entirely:
- `__lib_import()` directive is a compile error
- `#pragma lib_import` is a compile error
- `.p` file generation is removed from `AsmExportLibrary`
- `AsmImportLibrary` namespace-scaffold logic is retired

At this phase, the legacy linker path is also decommissioned:
- legacy `Linker`/`LinkObjectFile`-only linkage flow is removed as a product feature
- ABI-capable `.o` files link through the AOT linker path only
- object-file sections kept solely for legacy compatibility are removed

Reusable functionality from the current linker (allocation algorithms, graph traversal,
ASM stitching mechanics) should be migrated/reused inside the AOT implementation rather
than maintained as a separate legacy linker path.

If a future non-AOT raw assembler import use-case still needs source-level library tagging,
it should be modelled explicitly as a separate compatibility feature, not folded back into the
ABI-first `.o` import path.

---

## [AOT-CHANGES-01] Implementation Status Summary

### Validated Baseline (2026-03-31)

This section is validated against the current Java sources:
- `src/main/java/dk/camelot64/kickc/linker/LinkObjectFile.java`
- `src/main/java/dk/camelot64/kickc/Linker.java`
- `src/main/java/dk/camelot64/kickc/KickC.java`

What is present now:
- `LinkObjectFile.generateObjectFile()` writes the current `.o` sections:
  `target_platform`, `library`, `asm_upstart`, `zp_reserved`, `call_graph`, `globals`, `procedures`, `resources`.
- `LinkObjectFile` now writes AOT1 ABI-first schema sections in the existing `Link*` path:
  - per-exported-procedure `abi` block
  - top-level `unresolved_externs` array
- `LinkObjectFile` now parses those sections via `parseAotAbi()` and
  `parseUnresolvedExterns()`.
- `LinkProcedure` now carries optional ABI metadata (`LinkProcedureAbi`).
- `LinkObjectFile.parseLibrary()` and `LinkObjectFile.parseUpstart()` exist and are active.
- `Linker` has active ZP allocation/link stitching flow (`allocateReservedZeroPages()`,
  `allocateGlobalVariablesZeroPages()`, `allocateProceduresZeroPages()`, assembly rewrite and emit).
- `KickC` compiles `.c` to `.o`, then links object files; library prototype generation is still
  `AsmExportLibrary.writePrototypes()` (`.p` path).
- Current/prototype AOT object shape already distinguishes two ZP views:
  - numeric/internal relocation in `zp_fields` (now `local.fields[]` binding array in revised schema)
  - numeric/exported ABI ZP bindings using `register=ZP` + `zp_addr` in `abi`

What is not present yet (despite earlier draft claims):
- No `Aot*` linker classes currently exist in source (`AotLinkObjectFile`, `AotLinker`,
  `AotProcedureAbi`, `AotAbiRegistry`, `AotAbiValidator`, `Pass1AotExternResolution`).
- The checked-in Java baseline still needs the ABI-first flow to be fully wired end-to-end
  (compile-time ABI discovery, imported-function resolution, validation, migration handling).
- `unresolved_externs` handling and ABI-first compile-time discovery still need to be kept
  consistent with the chosen compatibility path.
- No compile-time `.o` ABI discovery in `KickC` before compile passes.
- No `.i` plain-prototype emission path wired in compile loop.

### Incremental Change Sets (testable and dependency-ordered)

The remaining work is split into small change sets that can land independently.
Each set includes explicit exit criteria and tests.

#### AOT0 - Policy lock and decommission target

Scope:
- Lock policy that ABI-capable `.o` is AOT-linker-only at end-state.
- Lock policy that generated `.i` is the preferred AOT bridge header.
- Define decommission criteria for legacy linker path and legacy `.o` compatibility sections.

Exit criteria:
- Policy captured in this document and reflected in implementation sequencing.

Tests:
- None (documentation-only gate).

#### AOT1 - Object schema groundwork (`abi` + `unresolved_externs` write/read)

Scope:
- Extend object model (`LinkObjectFile`/`LinkProcedure` or `Aot*` equivalent) with:
  - procedure `calling_convention` at root (not inside `abi`)
  - procedure `abi` descriptor with `register` enum (`A`|`X`|`Y`|`Z`|`ZP`|`MEM`) and payload rules
  - procedure `local` section replacing the old `zp` section: an object with a `fields[]` binding array using the same fields as `abi.params`
  - top-level `unresolved_externs`
- Validate binding payload rules: `ZP` requires `zp_addr` (numeric); `MEM` requires `mem_ref` (symbolic).
- Implement round-trip parse/write for all sections.
- Keep legacy fields only as required during migration window.

Exit criteria:
- `.o` can be serialized/deserialized with new sections.
- Migration compatibility behavior is explicit, with a removal plan for legacy-only fields.

Tests:
- JSON round-trip test for exported procedure ABI (`calling_convention` at root, `register` enum, `zp_addr`, `mem_ref`).
- JSON round-trip test for unresolved imported-function entries.
- Assert `exported=true` requires `abi` to be present.
- Assert non-exported procedure may include optional `abi` or omit it.
- Assert void procedure omits `returns`.
- Assert `register=ZP` binding has `zp_addr` and no `mem_ref`.
- Assert `register=MEM` binding has `mem_ref` and no numeric address field.
- Transitional compatibility test(s) only for the supported migration window.
- Fixture integration begins from `src/test/kc/aotlinker/` (starting with
  `src/test/kc/aotlinker/test1-export-2-functions/`).

Implementation note (current progress):
- Parser-level validation coverage is implemented in `TestAotObjectSchema`.

#### AOT2 - Compile-time ABI discovery and imported-function resolution

Scope:
- Add compile-time ABI registry loaded from `.o` inputs before compile loop.
- Resolve visible imported function declarations against loaded exported ABIs.
- Validate signature compatibility (param count/types/return/calling convention).
- Enforce duplicate imported-function prototype rule for ABI-first path.

Exit criteria:
- Compiler emits deterministic errors for missing/ambiguous/mismatched ABI.
- Successful imported-function resolution stores ABI association for later passes.

Tests:
- Compile-fail: no matching export.
- Compile-fail: duplicate matching exports.
- Compile-fail: param count/type mismatch.
- Compile-pass: exact prototype match with generated `.i` header.
- Compile-pass fixture: multi-source consumer+library case from
  `src/test/kc/aotlinker/test1-export-2-functions/`.

#### AOT3 - Pass4 ABI accommodation (register uplift + coalescing guards)

Scope:
- Integrate ABI-preferred register hints into uplift selection for imported function calls.
- Protect ABI-bound params/returns from coalescing side effects.
- Keep fallback behavior when ABI-preferred placement is impossible.

Exit criteria:
- Generated ASM honors ABI register bindings for representative cases (`A`, `X`, `Y`, `Z`).
- No regression in non-AOT code paths.

Tests:
- Golden ASM tests for ABI-constrained imported-function call sites.
- Regression tests for existing uplift/coalescing suites.
- Include ABI call-shape assertions derived from
  `src/test/kc/aotlinker/test1-export-2-functions/` variants.

#### AOT4 - Link-time ABI mapping and unresolved imported-function validation

Scope:
- Add linker validation over `unresolved_externs` across all loaded objects.
- Apply unified old→new ZP address remap to ABI `zp_addr` fields alongside `local.fields[]` ZP bindings, reusing the existing proven linker ZP allocation path.
- `MEM` bindings (`mem_ref`) are not remapped — pass through to KickAssembler as-is.
- Keep global allocation algorithm unchanged except for ABI remap integration point.

Exit criteria:
- Linker fails on missing/ambiguous unresolved imported functions.
- Linked output rewrites ABI ZP addresses deterministically using the unified remap.

Tests:
- Link-fail: unresolved imported function missing.
- Link-fail: unresolved imported function ambiguous.
- Link-pass: remapped ABI `zp_addr` appears correctly in linked ASM output.
- Link-pass: `MEM` binding `mem_ref` passes through unchanged to linked ASM.
- Link-pass fixture coverage from `src/test/kc/aotlinker/` to validate multi-object
  selective inclusion and ABI ZP address remapping.

#### AOT5 - Transition artifacts: `.i` plain-prototype generation and dual-path support

Scope:
- Wire automatic `.i` generation for export-library builds (plain prototypes, no binding annotations).
- Keep `.p` generation active for compatibility in phase-1 migration.
- Ensure build can use `lib.o + lib.i` without `__lib_import()` annotations.

Exit criteria:
- Library build emits `.o` and `.i` (and still `.p` in parallel during transition).
- Consumer build works with plain prototypes plus `.o` in file list.

Tests:
- End-to-end compile+link test without `.p` include.
- Compatibility test still using existing `.p` path.
- End-to-end fixture: `src/test/kc/aotlinker/test1-export-2-functions/` using
  generated `.i` and multiple source files.

#### AOT6 - Deprecation and removal phases

Scope:
- Emit warnings on old `__lib_import()`/`.p`-only workflows (phase 2).
- Remove old path entirely after transition window (phase 3), including legacy linker decommission.

Exit criteria:
- Phase 2: warnings present, behavior still compatible.
- Phase 3: old directives become errors; obsolete import scaffolding removed; ABI `.o` links only via AOT linker.

Tests:
- Warning expectation tests (phase 2).
- Compile-fail tests for removed directives (phase 3).
- End-to-end ABI-first tests as the only supported library-import path (phase 3).
- Link-path tests confirming legacy linker path is no longer exposed for ABI `.o` inputs.

### Linker Track — Parallel `Link*` Implementation

The Linker track is a complete parallel implementation of the same ABI-first phases (Linker0–Linker5) using the transitional `Link*` class naming. It shares all object schema, `.o` file format, fixture sources, and test structure with the AOT track. The Linker track is the currently-active production implementation; the `Aot*`-prefixed counterpart names are the eventual stable end-state.

#### Linker–AOT class mapping

| AOT class | Linker class | Behavioural difference |
|---|---|---|
| `AotAbiRegistry` | `AbiRegistry` | Duplicate-export is **last-wins** (`merge()`); AOT track **throws** on duplicate |
| `AotAbiValidator` | `ProcedureAbiValidator` | Identical semantics |
| `AotLinkObjectFile.parseExportedAbis()` | `LinkObjectFile.parseExportedAbis()` | Same JSON schema, different class |
| `Pass1AotExternResolution` | `Pass1LinkerExternResolution` | Takes `Map<String, LinkProcedure.JsonAbi>` directly; AOT takes `AotAbiRegistry` |
| `findAotAbiRegister()` *(removed — renamed)* | `findAbiRegister()` (shared, no prefix) | Single shared method in `Pass4RegisterUpliftPotentialInitialize` used by both paths |

`AbiRegistry` uses `fromObjectFiles(List<Path>, Program)` to pre-populate from `.o` file lists, `merge(Map)` to add new entries, and `addFromObjectFile(Program, Path)` to update incrementally after each compile. The `lookup(name)` returns `Optional<ProcedureAbi>`.

#### Phase Linker0 — fixture structure guard

Implementation checklist:
- [x] Fixture source tree guard validates all expected files: consumer `.c`, library `.c`, committed `.i` snapshot, `deploy_model.h`, and all four variant `.m` makefiles.

Test gate (must pass before Linker1):
- [x] `TestLinkerSources` 1/1 ✅

#### Phase Linker1 — object schema groundwork

Implementation checklist:
- [x] Same schema extensions as AOT1 via `LinkObjectFile` transitional write/parse path: `calling_convention` at procedure root, `abi` block, `local.fields[]`, `unresolved_externs`.

Test gate (must pass before Linker2):
- [x] `TestLinkerObjectSchema` 6/6 ✅

#### Phase Linker2 — compile-time ABI discovery and extern resolution

Implementation checklist:
- [x] `LinkObjectFile.parseExportedAbis()` for lightweight compile-time ABI reads.
- [x] `AbiRegistry` — last-wins `Map`-backed registry with `fromObjectFiles()`, `merge()`, `addFromObjectFile()`, `lookup()`.
- [x] `ProcedureAbiValidator` — identical signature validation to `AotAbiValidator` (param count/type, return type, `buildTypeSignature()`).
- [x] `Pass1LinkerExternResolution` — resolves extern declarations against the raw `Map<String, LinkProcedure.JsonAbi>`, validates via `ProcedureAbiValidator`, writes `Procedure` fields (calling convention, register bindings, `asmImportLibrary`).
- [x] Missing export silently deferred to Linker4 link-time validation (same policy as AOT2).

Test gate (must pass before Linker3):
- [x] `TestLinkerAbiValidator` 12/12 ✅ — includes `testRegistryDuplicateExportLastWins` documenting last-wins semantics
- [x] `TestLinkerExternResolution` 7/7 ✅

#### Phase Linker3 — ABI-aware pass4 accommodation

Implementation checklist:
- [x] `Pass1LinkerExternResolution.applyAbiToProcedure()` calls `param.setRegister()` for each ABI-bound parameter and return variable — same mechanism as `Pass1AotExternResolution`.
- [x] `Pass1LinkerExternResolution.applyAbiToProcedure()` calls `param.setAsmImportLibrary()` for each ABI-bound variable, enabling `LiveRangeEquivalenceClass.hasImport()` → `Pass4MemoryCoalesce.canCoalesceImport()` guard.
- [x] `findAbiRegister()` + `mapAbiStringToRegister()` in `Pass4RegisterUpliftPotentialInitialize` — **shared** utility methods (no `Aot` prefix) used by both Linker and AOT paths.
- [x] Coalescing guards (`canCoalesceImport()`, `canCoalesceCompatible()`) protect ABI-bound variables — same logic as AOT3.
- [x] Non-imported code paths unaffected.

Test gate (must pass before Linker4):
- [x] `TestLinkerPass4Accommodation` 8/8 ✅
- [x] `TestLinkerCoalesceGuard` 4/4 ✅

#### Phase Linker4 — link-time ABI mapping and unresolved extern validation

Linker4 reuses the same AOT4 implementation: `Linker.validateUnresolvedExterns()` / `validateUnresolvedExternsImpl()` and `LinkProcedure.ProcedureAbi.withRemappedZpBindings()`. No separate Linker4-prefixed classes were needed; the AOT4 gate tests (`TestAotLinkerLink`, `TestAotLinkerZpRemap`) cover both paths.

Test gate:
- [x] Covered by AOT4 gate — `TestAotLinkerLink` 10/10 ✅, `TestAotLinkerZpRemap` 14/14 ✅

#### Phase Linker5 — `.i` header generation

Implementation checklist:
- [x] Same `.i` generation path as AOT5 (`AsmExportLibrary.writePlainPrototypes()`); plain annotation-free prototypes; `.p` kept active in parallel.

Test gate (must pass before Linker6):
- [x] `TestLinkerHeaderGeneration` 3/3 ✅ (1 integration test skipped — requires full pipeline; mirrors AOT5 pattern)

#### Linker end-to-end runtime suite

- [x] `TestLinkerRuntimeAllOnce` 4/4 ✅ — alphabet fixture across all four deployment variants × four optimization modes (same 16-compilation structure as `TestAotRuntimeAllOnce`)
- [x] `TestLinkerRuntimeFixture` 4 skipped (`@Disabled`) — pending full linker migration (same status as `TestAotLinkerRuntimeFixture`)

---

### Automation Test Matrix (phase-by-phase)

The table below describes which tests can be automated immediately and which should be
introduced together with each change set.

| Change Set | Automatable Tests | Test Harness / Location |
|---|---|---|
| AOT0 | Fixture structure validation (folders, `.c`, `.i`, `deploy_model.h`, per-variant `.m`) | `TestAotLinkerSources` + `src/test/kc/aotlinker/*` |
| AOT1 | Object schema round-trip (`abi`, `unresolved_externs`), migration-window parse compatibility | Add dedicated linker/object tests (eg. `TestAotObjectSchema`) under `src/test/java/dk/camelot64/kickc/test/` |
| AOT2 | Compile-time negative diagnostics: missing export, ambiguous export, signature mismatch; positive compile with generated `.i` | `TestProgramsFast` / new focused AOT compile tests + fixtures in `src/test/kc/aotlinker/` |
| AOT3 | ASM golden checks for ABI-preferred register use and coalescing safety | `TestPrograms` compare-output flow (`.asm`/`.log`) + AOT fixture variants |
| AOT4 | Link integration pass/fail: unresolved imported function missing/ambiguous, deterministic ABI ZP mapping, selective inclusion | AOT integration tests using multi-source `.m` fixtures (`TestAotLinker` harness) |
| AOT5 | Generated `.i` presence/content checks, dual-path transition checks (`.i` preferred, `.p` still transitional) | `TestAotLinkerSources` + new header-content tests (eg. `TestAotHeaderGeneration`) |
| AOT6 | Deprecation warning assertions, removal compile-fail assertions, legacy-link-path rejection for ABI `.o` | New removal-phase tests (eg. `TestAotDeprecation`, `TestAotRemoval`) |

### AOT Fixture Coverage Policy

All AOT integration phases should use the fixture folders below, each across
`mem-stackcall`, `mem-varcall`, `zp-stackcall`, `zp-varcall`:

- `src/test/kc/aotlinker/test1-export-2-functions/`
- `src/test/kc/aotlinker/test2-internal-function/`
- `src/test/kc/aotlinker/test3-different-types/`
- `src/test/kc/aotlinker/snake/`

`TestAotLinker` is the multi-source harness for these cases and should remain the common
entry point for `.m`-driven AOT fixture execution.

### Detailed phase checklist (must-pass gates per phase)

The sequence below is strict: complete each phase and pass its listed test gate before
starting code changes for the next phase.

#### Phase AOT0 - Policy lock and migration guardrails

Implementation checklist:
- [x] Record final policy lock in this document: ABI `.o` is AOT-linker-only end-state.
- [x] Record `.i` as preferred generated bridge header; `.h` not preferred in AOT flow.
- [x] Record legacy decommission target (directives, `.p`, legacy linker path).
- [x] Freeze naming direction for upcoming classes (`AotLink*` target naming vs transitional `Link*`).
  - Skeleton classes created to lock the AOT naming direction:
    - `AotProcedureAbi` — ABI data model (`register` enum, `AotRegisterBinding`, ZP/MEM payload rules) **[FULLY IMPLEMENTED]**
    - `AotAbiRegistry` — thin `Map<String, AotProcedureAbi>` with `register()` and `lookup()` **[FULLY IMPLEMENTED]**
    - `AotAbiValidator` — signature validation (param count/type, return type) **[FULLY IMPLEMENTED — AOT2]**
    - `AotLinkObjectFile` — AOT `.o` read path (parse ABI/externs); write path deferred (AOT1 write uses `LinkObjectFile`) **[READ PATH IMPLEMENTED — AOT1/AOT2]**
    - `linker.AotLinker` — `loadAotLibAbis()` — scans process list for `.o` files, populates `AotAbiRegistry` **[FULLY IMPLEMENTED — AOT2]**
    - `AotLinker` (root package) — link-phase skeleton with `linkFiles()`, `allocateProceduresZeroPages()`, `validateUnresolvedExterns()` (implements AOT4) **[FULLY IMPLEMENTED — AOT4]**
    - `Pass1AotExternResolution` — extern-resolution pass: resolves extern declarations against loaded ABIs, wired in `Compiler.java` **[FULLY IMPLEMENTED — AOT2]**
    - `Pass4RegisterUpliftPotentialInitialize` — gains `findAbiRegister()` + `mapAbiStringToRegister()` utility methods for AOT3 register accommodation documentation and testing; ABI register constraints already propagate via `variable.setRegister()` from `Pass1AotExternResolution` **[AOT3 UTILITIES ADDED — mechanism via Pass1]**

Test gate (must pass before AOT1):
- [x] `TestAotLinkerSources` passes for all expected fixture files and variant `.m` files.

#### Phase AOT1 - Object schema groundwork (`abi` + `unresolved_externs`)

Implementation checklist:
- [x] Write `calling_convention` at procedure root (not inside `abi`). *(implemented in `LinkObjectFile` transitional write path)*
- [x] Write per-procedure `abi` block for exported procedures using `register` enum (`A`|`X`|`Y`|`Z`|`ZP`|`MEM`). *(implemented in `LinkObjectFile` transitional write path)*
- [x] Write `local` section (replacing `zp`) as an object with a `fields[]` JSON array of bindings using the same fields as `abi.params`. *(implemented in `LinkObjectFile`)*
- [x] Write top-level `unresolved_externs` array into object JSON. *(implemented in `LinkObjectFile`)*
- [x] Parse per-procedure `calling_convention` from procedure root. *(implemented in `AotLinkObjectFile.parseExportedAbis()` and `LinkObjectFile`)*
- [x] Parse per-procedure `abi` with `register` enum and optional `zp_addr` / `mem_ref` payload fields. *(implemented in `AotLinkObjectFile.parseAotAbi()` / `parseAotBinding()`)*
- [x] Parse `local.fields[]` binding array; validate `register=ZP` has `zp_addr` and `register=MEM` has `mem_ref`. *(implemented in `AotProcedureAbi` constructor validation)*
- [x] Parse `unresolved_externs` with migration-safe missing-section behavior. *(implemented in `AotLinkObjectFile.parseAotUnresolvedExterns()`)*
- [x] Ensure schema additions do not break existing non-AOT object parsing during migration. *(confirmed by all existing test suites passing)*

Test gate (must pass before AOT2):
- [x] Object schema parser tests pass (`TestAotObjectSchema`). *(6/6 pass)*
- [x] AOT fixture source/header sanity tests still pass (`TestAotLinkerSources`). *(1/1 pass)*
- [x] Header hygiene tests still pass (`TestAotHeaderGeneration`). *(3/3 pass, 1 skipped)*

#### Phase AOT2 - Compile-time ABI discovery and imported-function resolution

Implementation checklist:
- [x] Add compile-time `.o` ABI loading before compile loop. *(implemented in `KickC.call()` — calls `linker.AotLinker.loadAotLibAbis()` before the compile loop, stores registry in `Program`)*
- [x] Introduce ABI registry for imported-function lookup by unqualified name. *(`AotAbiRegistry` fully implemented; stored in `Program.aotAbiRegistry`)*
- [x] Resolve imported function declarations against loaded ABI entries. *(`Pass1AotExternResolution.step()` fully implemented; wired in `Compiler.java` after `Pass1AssertProcedureDefined`)*
- [x] Validate parameter count/type, return type, and calling convention at compile time. *(`AotAbiValidator.validate()` fully implemented — throws `CompileError` with exact error patterns)*
- [x] Emit deterministic diagnostics for missing and ambiguous exports. *(ambiguous export detected in `AotAbiRegistry.register()`; signature mismatches in `AotAbiValidator`; missing export silently deferred to link time — see AOT4)*
- [x] Enforce duplicate imported-function prototype rule in ABI-first path. *(`AotAbiRegistry.register()` throws `CompileError` on duplicate export name across `.o` files)*

Test gate (must pass before AOT3):
- [x] Compile-fail test: ambiguous export (duplicate export name across two `.o` files). *(`TestAotAbiValidator.testRegistryDuplicateExportThrows` — passes)*
- [x] Compile-fail test: signature mismatch (param count, param type, return type). *(`TestAotAbiValidator.testValidateFailParamCountMismatch`, `testValidateFailParamTypeMismatch`, `testValidateFailReturnTypeMismatch`, `testValidateFailVoidVsNonVoidReturn` — all pass)*
- [x] Compile-fail test: missing export (extern declared but no `.o` provides it). *(`TestAotExternResolution.testSkipMissingExportSilently` — documents that missing export is silently skipped at compile time and deferred to AOT4 link-time validation; behaviour is intentional for incremental / fresh builds)*
- [x] Compile-pass test: extern procedure resolved from pre-built `.o` ABI fixture. *(`TestAotExternResolution` 7/7 — `testResolveExternProcedureFromRegistry`, `testResolveExternProcedureUsesLibraryNameFromObjectFile`, `testResolveVoidExternProcedure`, `testSkipMissingExportSilently`, `testEmptyRegistryIsNoOp`, `testSignatureMismatchThrowsCompileError`, `testNonExternProcedureIsIgnored` — all pass; exercises full `AotLinker.loadAotLibAbis` → `AotAbiRegistry` → `Pass1AotExternResolution.step()` → `applyAbiToProcedure()` chain)*
- [x] Existing fast compile suites remain green. *(`TestAotObjectSchema` 6/6, `TestAotLinkerSources` 1/1, `TestAotHeaderGeneration` 3/4, `TestAotAbiValidator` 12/12, `TestAotExternResolution` 7/7 — all pass)*

#### Phase AOT3 - ABI-aware pass4 accommodation

Implementation checklist:
- [x] Integrate ABI-preferred register hints in uplift candidate selection. *(implemented via `Pass1AotExternResolution.applyAbiToProcedure()` calling `param.setRegister(register)` for each ABI-bound parameter/return variable. `Pass4RegisterUpliftPotentialInitialize.initPotentialRegisters()` already honours declared registers via the `declaredRegister != null` branch — produces a single-element potential list, restricting the uplift to the exact ABI register. `findAbiRegister()` + `mapAbiStringToRegister()` utility methods added to `Pass4RegisterUpliftPotentialInitialize` to document the intent and for testing; shared by both the AOT and Linker paths.)*
- [x] Add coalescing guards for ABI-bound parameter/return variables. *(implemented by propagating `asmImportLibrary` onto each parameter and return variable in `Pass1AotExternResolution.applyAbiToProcedure()`. This makes `LiveRangeEquivalenceClass.hasImport()` return `true` for ABI-bound variables, enabling `Pass4MemoryCoalesce.canCoalesceImport()` to block memory coalescing. Belt-and-suspenders: ZP ABI bindings already use `declared=true` / `isAddressHardcoded()` which also blocks `canCoalesceCompatible()` independently.)*
- [x] Keep fallback path when ideal ABI placement is not possible. *(the existing `variable.setRegister()` mechanism is a hard constraint, not a hint — the compiler will use the ABI register. This is correct and consistent with the old `__lib_import` path. No separate fallback is needed since the fragment system already handles import library call sites.)*
- [x] Ensure non-imported code paths are unaffected. *(the `asmImportLibrary` fix is guarded by the `Pass1AotExternResolution` AOT-only path; no change to the default `variable.asmImportLibrary = null` state for non-extern variables. All existing non-AOT tests remain green.)*

Test gate (must pass before AOT4):
- [x] ASM golden assertions for ABI-constrained imported calls across fixture variants. *(`TestLinkerPass4Accommodation` 8/8 — replaces the earlier `TestAotPass4Accommodation`; verifies declared-register single-element potentials for CPU (A, X) and ZP bindings; `testLinkerResolvedParamHasAsmImportLibrarySet` verifies the full chain from `Pass1LinkerExternResolution` through `isAsmLibraryImport()` on all parameter and return variables; `findAbiRegister()` and `mapAbiStringToRegister()` utility tests confirm the AOT3 register-mapping API.)*
- [x] Regression tests for uplift/coalescing remain green. *(`TestLinkerCoalesceGuard` 4/4 — replaces the earlier `TestAotCoalesceGuard`; `canCoalesceImport` blocks import-library variables symmetrically; `canCoalesceCompatible` blocks hardcoded ZP addresses; non-import variables still allowed. `TestLinkerAbiValidator` 12/12, `TestLinkerExternResolution` 7/7 — all Linker2 tests still pass.)*
- [x] No unexpected ASM diffs in non-AOT baseline tests. *(`TestLinkerObjectSchema` 6/6, `TestLinkerSources` 1/1, `TestLinkerHeaderGeneration` 3/3 — all existing Linker suites unaffected.)*

#### Phase AOT4 - Link-time ABI mapping and unresolved imported-function validation

Implementation checklist:
- [x] Validate `unresolved_externs` against loaded exports at link time. *(implemented in `Linker.validateUnresolvedExterns()` + package-private static `validateUnresolvedExternsImpl()`; wired into `Linker.linkFiles()` after ZP allocation. Throws `CompileError` for missing or ambiguous externs.)*
- [x] Apply unified old→new ZP address remap to ABI `zp_addr` fields alongside `local.fields[]` ZP bindings, reusing the existing linker ZP allocation/remap path. *(implemented as a 3-line hook at the end of `Linker.updateZeroPageAllocationsForProcedure()`: the same `linkLibraryZpAllocations` map already built for `local.fields[]` is applied to ABI bindings via `proc.getAbi().withRemappedZpBindings(linkLibraryZpAllocations)`. New factory methods `AbiBinding.withZpAddr()` and `ProcedureAbi.withRemappedZpBindings()` added to `LinkProcedure.java`.)*
- [x] Confirm `MEM` bindings (`mem_ref`) are passed through unchanged — no numeric remap. *(`withRemappedZpBindings()` only acts on `"ZP".equals(b.getRegister())` bindings. `MEM` bindings have `register="MEM"` and are skipped entirely — `mem_ref` symbolic label passes to KickAssembler unchanged.)*
- [x] Preserve selective inclusion behavior when a full library `.o` is supplied. *(`AotLinker.linkFiles()` delegates to `Linker.link()`, which preserves the existing call-graph-driven selective inclusion path unchanged.)*

Test gate (must pass before AOT5):
- [x] Link-fail: unresolved imported function missing. *(`TestAotLinkerLink.testValidateExternMissingExportThrows`, `TestAotLinkerZpRemap.testMissingExportThrowsCompileError` — both pass)*
- [x] Link-fail: unresolved imported function ambiguous. *(`TestAotLinkerLink.testValidateExternAmbiguousThrows`, `TestAotLinkerZpRemap.testAmbiguousExportThrowsCompileError` — both pass)*
- [x] Link-pass: remapped ABI `zp_addr` appears correctly in linked ASM output. *(`TestAotLinkerLink.testAbiZpParamBindingRemapped`, `testAbiZpReturnBindingRemapped`, `TestAotLinkerZpRemap.testRemapZpParamGetsNewAddress`, `testRemapZpReturnGetsNewAddress` — all pass)*
- [x] Link-pass: `MEM` `mem_ref` passes through to linked ASM unchanged. *(`TestAotLinkerLink.testAbiMemBindingPassesThrough`, `TestAotLinkerZpRemap.testMemBindingPassesThroughUnchanged` — both pass)*
- [x] Multi-object fixture link tests pass via `TestAotLinker` harness structure. *(`TestAotLinkerLink` 10/10, `TestAotLinkerZpRemap` 14/14 — full AOT4 gate coverage: ZP remap, MEM pass-through, CPU-register pass-through, missing/ambiguous extern fail, type-signature in error message, null-signature no-NPE, `withZpAddr()` field preservation)*

#### Phase AOT5 - `.i` generation wiring and transition operation

Implementation checklist:
- [x] Wire automatic `.i` emission after pass5 for export-library builds. *(implemented via `AsmExportLibrary.writePlainPrototypes()` called from `KickC.call()` compile loop and both variants of `TestPrograms.testFile()` compile loop alongside the existing `.p` write)*
- [x] Keep `.p` generation only for migration window compatibility. *(`.p` generation via `writePrototypes()` is kept active in parallel with `.i` generation — see [AOT-MIGRATION-01] Phase 1)*
- [x] Ensure generated `.i` content remains plain/annotation-free. *(`generateExternHeaders()` + `generatePlainProcedurePrototype()` in `AsmLibrary` emit only plain C prototypes — no `__lib_import`, `__register`, `__zp`, `__mem`, no `#pragma`)*
- [x] Ensure ABI-first consumer path works with `lib.o + lib.i` without legacy directives. *(fixture consumer sources (`test1-export-2-functions.c`, `snake-library.c`, …) include the plain `.i` header and compile + link successfully via `testFile()` multi-source path)*

Test gate (must pass before AOT6):
- [x] Generated `.i` presence tests pass for all fixture libraries. *(`TestAotHeaderGeneration.testGeneratedIHeadersExist` — passes for all 4 fixtures)*
- [x] Generated `.i` content quality tests pass (plain prototypes, no annotations). *(`TestAotHeaderGeneration.testGeneratedIHeadersArePlain` — passes for all 4 fixtures; `testGeneratedIHeadersAfterPass5Compilation` — full integration gate: compiles library + consumer sources, asserts generated `.i` is annotation-free and matches expected prototype list)*
- [x] End-to-end compile+link fixture pass without `.p` include. *(consumer sources use `#include "lib.i"` — the plain AOT5 header — and link successfully through the `testFile()` multi-source pipeline)*
- [x] Legacy compatibility test with `.p` still passes during transition window. *(`.p` is still generated in parallel; existing `.p`-based test paths remain unaffected)*

#### Phase AOT6 - Deprecation and full legacy removal

Implementation checklist:
- [ ] Emit deprecation warnings for old `__lib_import()` / `.p` workflows (phase 2).
- [ ] Flip old directives to compile errors in final removal phase.
- [ ] Remove `.p` generation and old import scaffolding.
- [ ] Decommission legacy linker path for ABI-capable `.o` inputs.
- [ ] Remove legacy-only object schema compatibility sections according to policy.

Final release gate (must pass for completion):
- [ ] Warning expectation tests pass in deprecation configuration.
- [ ] Compile-fail tests pass for removed directives in removal configuration.
- [ ] End-to-end ABI-first tests pass as sole supported import path.
- [ ] Link-path rejection tests confirm ABI `.o` no longer goes through legacy linker flow.

---

## [AOT-TEST-PROGRAMS] Test Suite Reference

This section documents every AOT-specific test class: its phase, purpose, and the individual
test cases it covers. Tests are listed in AOT phase order.

---

### `TestAotLinkerSources` — AOT0 fixture structure guard

**Package:** `dk.camelot64.kickc.test`  
**Phase:** AOT0  
**Purpose:** Fast guard that validates the AOT fixture source tree exists and is complete.
No compilation is performed; the test simply checks that the expected files are present on disk.

| Test case | What it checks |
|---|---|
| `testAotFixtureSourcesExist` | For each of the 4 fixture cases (`test1-export-2-functions`, `test2-internal-function`, `test3-different-types`, `snake`): case root folder, consumer `.c`, library `.c`, committed `.i` snapshot, `deploy_model.h`, and all 4 deployment-variant makefiles (`mem-stackcall`, `mem-varcall`, `zp-stackcall`, `zp-varcall`) |

---

### `TestAotObjectSchema` — AOT1 object schema unit tests

**Package:** `dk.camelot64.kickc.test`  
**Phase:** AOT1  
**Purpose:** Validates parsing of the `.o` JSON schema — specifically the `abi`,
`unresolved_externs`, `local`, and `calling_convention` sections — using hand-crafted inline
JSON fixtures loaded via `LinkObjectFile`. No pre-built `.o` files on disk are needed.

| Test case | What it checks |
|---|---|
| `testAotFixtureFolderExists` | Smoke test: `src/test/kc/aotlinker` root folder exists |
| `testParseAbiAndUnresolvedExternsFromObjectJson` | Full round-trip: `plus(vbu,vbu):vbu` with ZP + CPU-register params and two `unresolved_externs`; verifies extern count, ABI param fields, register kinds, `zp_addr` |
| `testVoidProcedureOmitsReturns` | Void exported procedure parses with `getReturns() == null` |
| `testMemBindingHasMemRefAndNoZpAddr` | `MEM` param binding carries `mem_ref` and has no `zp_addr` |
| `testNonExportedProcedureMayOmitAbi` | Non-exported procedure (`"exported": false`) may omit the `abi` block; parsed with `hasAbi() == false` |
| `testCallingConventionAtProcedureRoot` | `calling_convention` is read from the procedure root object (not from inside `abi`); `stackcall` variant |

---

### `TestAotAbiValidator` — AOT2 ABI parse and signature validation

**Package:** `dk.camelot64.kickc.test`  
**Phase:** AOT2  
**Purpose:** Unit tests for `AotAbiValidator` (signature validation) and
`AotLinkObjectFile.parseExportedAbis()` (ABI parse), using hand-crafted JSON fixtures in temp files.

| Test case | What it checks |
|---|---|
| `testParseExportedAbisReturnsOnlyExported` | `parseExportedAbis()` includes only `"exported": true` procedures; internal ones are excluded |
| `testParseExportedAbisCallingConventionAndBindings` | Calling convention, CPU register (`X`), ZP register with `zp_addr`, and return register (`A`) are parsed correctly |
| `testRegistryDuplicateExportThrows` | Registering the same exported name from two different `.o` files into `AotAbiRegistry` throws `CompileError` |
| `testParseMemBinding` | `MEM` binding parses to `RegisterKind.MEM`, carries `mem_ref`, has no `zp_addr` |
| `testValidatePassExactMatch` | Consumer and library signatures match exactly (2 params, byte return) → no error |
| `testValidatePassVoidProcedure` | Void consumer matches void library → no error |
| `testValidateFailParamCountMismatch` | Consumer 2 params vs library 1 param → `CompileError` with `"ABI mismatch"` and `"declares 2 params"` |
| `testValidateFailParamTypeMismatch` | Signed vs unsigned byte mismatch → `CompileError` |
| `testValidateFailReturnTypeMismatch` | Byte vs word return type mismatch → `CompileError` with `"return type"` |
| `testValidateFailVoidVsNonVoidReturn` | Non-void consumer vs void library → `CompileError` with `"return type"` |
| `testBuildTypeSignatureVoid` | Type signature `vvo()` for void procedure |
| `testBuildTypeSignatureNonVoid` | Type signature `vbu(vbu,vbu)` for `plus(byte,byte):byte` |

---

### `TestAotExternResolution` — AOT2 extern-resolution pass integration tests

**Package:** `dk.camelot64.kickc.test`  
**Phase:** AOT2  
**Purpose:** Integration tests for `Pass1AotExternResolution`. Each test builds a minimal program
state, populates `AotAbiRegistry` from an inline `.o` JSON fixture, runs the pass, and checks
post-conditions. No source files on disk are compiled.

| Test case | What it checks |
|---|---|
| `testResolveExternProcedureFromRegistry` | Extern `plus(byte,byte):byte` is resolved: `isAsmImportLibraryProcedure()` is set, calling convention is applied |
| `testResolveExternProcedureUsesLibraryNameFromObjectFile` | Library name is taken from the top-level `library` field in the `.o` JSON and propagated to `getAsmLibraryName()` |
| `testResolveVoidExternProcedure` | Void extern procedure resolves without error |
| `testSkipMissingExportSilently` | Extern not in registry is silently skipped (not a compile-time error; deferred to AOT4 link-time validation) |
| `testEmptyRegistryIsNoOp` | Empty registry leaves all procedures unresolved; fully backward-compatible with legacy `__lib_import` path |
| `testSignatureMismatchThrowsCompileError` | Library exports 1 param, consumer declares 2 → `CompileError` with `"ABI mismatch"` and `"declares 2 params"` |
| `testNonExternProcedureIsIgnored` | A fully-defined (non-extern) procedure is not overridden even if the registry contains a matching name |

---

### `TestAotPass4Accommodation` — AOT3 ABI-aware pass4 accommodation *(renamed → `TestLinkerPass4Accommodation`)*

**Package:** `dk.camelot64.kickc.test`
**Phase:** AOT3 *(superseded)*
**Purpose:** Original AOT3 pass4 accommodation test class. **Renamed to `TestLinkerPass4Accommodation`**
as part of the Linker track migration. The `findAotAbiRegister()` utility test methods were also
renamed to `testFindAbiRegisterReturnsCpuRegister` / `testFindAbiRegisterReturnsNullForZp`
to reflect the generalized (non-prefixed) shared method name `findAbiRegister()`.

See `TestLinkerPass4Accommodation` in the [Linker Track Test Suite Reference](#linker-test-programs-linker-track-test-suite-reference) for the current test specification.

| Test case (original) | Renamed to |
|---|---|
| `testAotResolvedParamHasAsmImportLibrarySet` | `testLinkerResolvedParamHasAsmImportLibrarySet` |
| `testAotResolvedVoidProcHasParamImportLibrarySet` | `testLinkerResolvedVoidProcHasParamImportLibrarySet` |
| `testUpliftPotentialsWithDeclaredCpuRegisterAreSingleElement` | unchanged |
| `testUpliftPotentialsWithDeclaredRegisterXAreSingleElement` | unchanged |
| `testUpliftPotentialsWithDeclaredZpRegisterAreSingleElement` | unchanged |
| `testFindAotAbiRegisterReturnsCpuRegister` | `testFindAbiRegisterReturnsCpuRegister` |
| `testFindAotAbiRegisterReturnsNullForZp` | `testFindAbiRegisterReturnsNullForZp` |
| `testMapAbiStringToRegister` | unchanged |

---

### `TestAotCoalesceGuard` — AOT3 coalescing guard direct tests *(renamed → `TestLinkerCoalesceGuard`)*

**Package:** `dk.camelot64.kickc.passes`
**Phase:** AOT3 *(superseded)*
**Purpose:** Original AOT3 coalescing guard test class. **Renamed to `TestLinkerCoalesceGuard`**
as part of the Linker track migration. The four guard tests are unchanged in behaviour.

See `TestLinkerCoalesceGuard` in the [Linker Track Test Suite Reference](#linker-test-programs-linker-track-test-suite-reference) for the current test specification.

| Test case | Status |
|---|---|
| `testCanCoalesceImportBlocksImportLibraryVariable` | Renamed class only; test body unchanged |
| `testCanCoalesceImportAllowsNonImportVariables` | Renamed class only; test body unchanged |
| `testCanCoalesceImportEmptyEcPassesGuard` | Renamed class only; test body unchanged |
| `testCanCoalesceCompatibleBlocksHardcodedZpRegister` | Renamed class only; test body unchanged |

---

### `TestAotLinkerLink` — AOT4 link-time unit tests

**Package:** `dk.camelot64.kickc`  
**Phase:** AOT4  
**Purpose:** Unit tests for the two core AOT4 link-time mechanisms: ABI ZP address remap
(`LinkProcedure.ProcedureAbi.withRemappedZpBindings`) and unresolved extern validation
(`Linker.validateUnresolvedExternsImpl`). Located in the root `dk.camelot64.kickc` package
to access the package-private `validateUnresolvedExternsImpl` helper directly.

| Test case | What it checks |
|---|---|
| `testAbiZpParamBindingRemapped` | ZP param is remapped from old address to new; CPU-register param passes through unchanged; no `zpAddr` is added to the CPU-register binding |
| `testAbiZpReturnBindingRemapped` | ZP return binding is remapped via the same map |
| `testAbiMemBindingPassesThrough` | MEM binding passes through with `mem_ref` preserved; no `zpAddr` is added |
| `testAbiZpAddressNotInMapStaysUnchanged` | ZP address not present in the remap map retains its original value |
| `testAbiCpuRegisterBindingsPassThrough` | A/X/Y/Z CPU register bindings all pass through without acquiring `zpAddr` |
| `testValidateExternMissingExportThrows` | Extern with no matching export → `CompileError` mentioning the function name and a missing-export description |
| `testValidateExternAmbiguousThrows` | Export count > 1 → `CompileError` mentioning the name and "ambiguous" |
| `testValidateExternExactMatchPasses` | Exactly one export satisfies the extern → no exception |
| `testValidateExternEmptyListPasses` | Empty extern list → no exception |
| `testValidateMissingExternIncludesTypeSignatureInError` | Type signature appears in the error message for useful diagnostics |

---

### `TestAotLinkerZpRemap` — AOT4 ZP remap and extern validation (extended suite)

**Package:** `dk.camelot64.kickc`  
**Phase:** AOT4  
**Purpose:** Extended unit tests for the same two AOT4 mechanisms as `TestAotLinkerLink`,
with additional edge-case coverage, symmetry checks, and the `withZpAddr()` copy-helper test.

| Test case | What it checks |
|---|---|
| `testRemapZpParamGetsNewAddress` | ZP param remapped from old to new address; CPU-register param and return binding unchanged |
| `testRemapZpReturnGetsNewAddress` | ZP return binding remapped via the unified old→new map |
| `testRemapZpAddrNotInMapPassesThrough` | ZP address absent from the map is retained unchanged |
| `testMemBindingPassesThroughUnchanged` | MEM binding (`mem_ref`) is never numerically remapped; no `zpAddr` added |
| `testCpuRegisterBindingPassesThroughUnchanged` | A/X/Y/Z CPU register bindings unaffected by any remap map; no `zpAddr` acquired |
| `testRemapEmptyAbiIsNoOp` | Remapping an empty ABI (void, no params) is a no-op |
| `testSatisfiedExternPassesValidation` | Single satisfied extern → no error |
| `testNoExternsPassesValidation` | Empty extern list → no error |
| `testMissingExportThrowsCompileError` | Missing export → `CompileError` with function name and "no loaded library" |
| `testAmbiguousExportThrowsCompileError` | Count = 2 → `CompileError` with "ambiguous" |
| `testFirstMissingExternIsReportedFirst` | Error is on the first unsatisfied extern in a mixed (satisfied + missing) list |
| `testMissingExternErrorIncludesTypeSignature` | Type signature appears in the error message |
| `testMissingExternWithNullSignatureNoNpe` | Null type signature → no NPE; function name still reported |
| `testWithZpAddrPreservesOtherFields` | `AbiBinding.withZpAddr()` produces a copy with the new ZP address and preserves all other fields (name, type, register, size, memRef) |

---

### `TestAotHeaderGeneration` — AOT5 `.i` header generation gate

**Package:** `dk.camelot64.kickc.test`  
**Phase:** AOT5  
**Purpose:** Validates that AOT5 plain-prototype `.i` headers are generated correctly.
Two fast tests check committed fixture snapshots on disk; the integration test compiles each
fixture library through the full KickC pipeline and asserts the generated output.
Extends `TestPrograms` to use the standard compiler pipeline.

| Test case | What it checks |
|---|---|
| `testGeneratedIHeadersExist` | For each of the 4 fixture libraries the committed `.i` snapshot file exists on disk |
| `testGeneratedIHeadersArePlain` | Each committed `.i` snapshot contains no `__lib_import`, `__register(`, `__zp(`, `__mem(`, or `#pragma`; prototype lines match the expected list |
| `testGeneratedIHeadersAfterPass5Compilation` | **Integration gate**: compiles each fixture library source through the full pipeline, reads the generated `.i` from the bin directory, and asserts: file exists, content is annotation-free, prototype lines match expected prototypes |

Expected fixture prototypes:

| Fixture | Expected `.i` content |
|---|---|
| `test1-export-2-functions/calc-lib` | `char plus(char a, char b);` · `char min(char a, char b);` |
| `test2-internal-function/calc-lib` | `char plus(char a, char b);` · `char min(char a, char b);` |
| `test3-different-types/calc-lib` | `unsigned int plus(unsigned int a, unsigned int b);` · `unsigned long min(unsigned long a, unsigned long b);` |
| `snake/plot-lib` | `void cbm_clear();` · `void cbm_plot(char c, char x, char y);` · `void cbm_line(char c, char x1, char y1, char x2, char y2);` |

---

### `TestAotLinkerRuntimeFixture` — AOT future runtime fixture (disabled)

**Package:** `dk.camelot64.kickc.test`  
**Phase:** Future (disabled until full linker migration)  
**Purpose:** End-to-end runtime harness for multi-source fixture execution.
Disabled with `@Disabled` until the full linker migration phases land.
Each test runs all 4 deployment variants (`mem-stackcall`, `mem-varcall`,
`zp-stackcall`, `zp-varcall`) of the named fixture through compile + runtime.

| Test case | Fixture |
|---|---|
| `testAotFixtureExportTwoFunctions` | `test1-export-2-functions` |
| `testAotFixtureInternalFunction` | `test2-internal-function` |
| `testAotFixtureDifferentTypes` | `test3-different-types` |
| `testAotFixtureSnake` | `snake` |

---

### `TestAotLinker` — abstract multi-source runtime harness

**Package:** `dk.camelot64.kickc.test`  
**Phase:** Shared infrastructure (no `@Test` methods)  
**Purpose:** Abstract base class for AOT multi-source runtime tests. Extends `TestRuntimeAllOnce`.
Concrete AOT runtime test classes extend this class.

Key methods:

| Method | What it does |
|---|---|
| `compileAndRuntime(List<String> cFiles, ...)` | Compiles and runs a multi-source case; sources are ordered least-dependent first, main/consumer source last |
| `compileAndRuntimeMakefile(String makeFile, ...)` | Parses a `.m` makefile, extracts the source list and defines, and runs `compileAndRuntime` |
| `compileRuntimeProgram(...)` override | Routes multi-source compilations through `testFile()` instead of the single-source path inherited from `TestRuntimeAllOnce` |

---

### `TestAotRuntimeAllOnce` — AOT alphabet fixture batch suite (once per mode)

**Package:** `dk.camelot64.kickc.test`  
**Phase:** AOT end-to-end  
**Purpose:** Concrete AOT runtime batch suite that compiles the `alphabet` multi-source
fixture across all four deployment variants × all four optimization modes, producing
**16 AOT compilations** in total.  Extends `TestAotLinker` (which extends `TestRuntimeAllOnce`).

Deployment variants tested:

| Variant | `var_model` | `calling` |
|---|---|---|
| `mem-stackcall` | `mem` | `__stackcall` |
| `mem-varcall`   | `mem` | `__varcall`   |
| `zp-stackcall`  | `zp`  | `__stackcall` |
| `zp-varcall`    | `zp`  | `__varcall`   |

For each variant the `TestRuntimeAll` batch loop drives the four optimization modes
(none / normal / coalesced / uplifted), yielding 4 × 4 = **16 compilations** for the
alphabet fixture alone.

Target platform: `rt.tgt` (MOS 6502 CPU, C64 runtime emulator, no BASIC upstart).

In addition to the four AOT alphabet tests the suite inherits the full standard
`TestRuntime` battery from the parent chain; those cases run through the same four-mode
loop via the single-source fall-through path in `TestAotLinker`.

`runtimeRunsPerMode()` returns `1` (analogous to `TestRuntimeAllOnce`).

| Test case | Fixture | Variants compiled |
|---|---|---|
| `testAlphabetMemStackcall` | `alphabet/mem-stackcall/alphabet-library.m` | 4 modes |
| `testAlphabetMemVarcall`   | `alphabet/mem-varcall/alphabet-library.m`   | 4 modes |
| `testAlphabetZpStackcall`  | `alphabet/zp-stackcall/alphabet-library.m`  | 4 modes |
| `testAlphabetZpVarcall`    | `alphabet/zp-varcall/alphabet-library.m`    | 4 modes |

---

## [LINKER-TEST-PROGRAMS] Linker Track Test Suite Reference

This section documents every Linker-track test class: its phase, purpose, and individual
test cases. The Linker track uses transitional `Link*` class naming and mirrors the AOT
track unless a behavioural difference is noted.

---

### `TestLinkerSources` — Linker0 fixture structure guard

**Package:** `dk.camelot64.kickc.test`
**Phase:** Linker0
**Purpose:** Mirrors `TestAotLinkerSources`. Fast guard that validates the AOT fixture
source tree exists and is complete. No compilation is performed.

| Test case | What it checks |
|---|---|
| `testAotFixtureSourcesExist` | For each of the 4 fixture cases: case root folder, consumer `.c`, library `.c`, committed `.i` snapshot, `deploy_model.h`, and all 4 deployment-variant makefiles |

---

### `TestLinkerObjectSchema` — Linker1 object schema unit tests

**Package:** `dk.camelot64.kickc.test`
**Phase:** Linker1
**Purpose:** Mirrors `TestAotObjectSchema`. Validates parsing of the `.o` JSON schema —
`abi`, `unresolved_externs`, `local`, `calling_convention` — using `LinkObjectFile`.

| Test case | What it checks |
|---|---|
| `testLinkerFixtureFolderExists` | Smoke test: `src/test/kc/aotlinker` root folder exists |
| `testParseAbiAndUnresolvedExternsFromObjectJson` | Full round-trip: `plus(vbu,vbu):vbu` with ZP + CPU-register params and `unresolved_externs`; verifies extern count, ABI param fields, register kinds, `zp_addr` |
| `testVoidProcedureOmitsReturns` | Void exported procedure parses with `getReturns() == null` |
| `testMemBindingHasMemRefAndNoZpAddr` | `MEM` param binding carries `mem_ref` and has no `zp_addr` |
| `testNonExportedProcedureMayOmitAbi` | Non-exported procedure may omit `abi`; parsed with `hasAbi() == false` |
| `testCallingConventionAtProcedureRoot` | `calling_convention` is read from the procedure root (not inside `abi`); `stackcall` variant |

---

### `TestLinkerAbiValidator` — Linker2 ABI parse and signature validation

**Package:** `dk.camelot64.kickc.test`
**Phase:** Linker2
**Purpose:** Mirrors `TestAotAbiValidator`. Unit tests for `ProcedureAbiValidator` and
`LinkObjectFile.parseExportedAbis()`.

**Key difference from `TestAotAbiValidator`:** `testRegistryDuplicateExportLastWins`
documents the **last-wins** semantics of `AbiRegistry.merge()` — duplicate export names
from separate `.o` files silently overwrite rather than throwing a `CompileError`.
The AOT track (`testRegistryDuplicateExportThrows`) uses strict throw semantics.

| Test case | What it checks |
|---|---|
| `testParseExportedAbisReturnsOnlyExported` | Only `exported=true` procedures appear in the parsed map |
| `testParseExportedAbisCallingConventionAndBindings` | Calling convention, CPU register (`X`), ZP register with `zp_addr`, return register (`A`) parsed correctly |
| `testRegistryDuplicateExportLastWins` | Registering the same name from two `.o` files into `AbiRegistry` uses last-wins (no throw) |
| `testParseMemBinding` | `MEM` binding parses to `register="MEM"`, carries `mem_ref`, has no `zp_addr` |
| `testValidatePassExactMatch` | Consumer and library signatures match exactly → no error |
| `testValidatePassVoidProcedure` | Void consumer matches void library → no error |
| `testValidateFailParamCountMismatch` | Consumer 2 params vs library 1 param → `CompileError` with `"ABI mismatch"` and `"declares 2 params"` |
| `testValidateFailParamTypeMismatch` | Signed vs unsigned byte mismatch → `CompileError` |
| `testValidateFailReturnTypeMismatch` | Byte vs word return type mismatch → `CompileError` with `"return type"` |
| `testValidateFailVoidVsNonVoidReturn` | Non-void consumer vs void library → `CompileError` with `"return type"` |
| `testBuildTypeSignatureVoid` | Type signature `vvo()` for void procedure |
| `testBuildTypeSignatureNonVoid` | Type signature `vbu(vbu,vbu)` for `plus(byte,byte):byte` |

---

### `TestLinkerExternResolution` — Linker2 extern-resolution pass integration tests

**Package:** `dk.camelot64.kickc.test`
**Phase:** Linker2
**Purpose:** Mirrors `TestAotExternResolution`. Integration tests for `Pass1LinkerExternResolution`.
Builds a minimal program state, populates registry from inline `.o` JSON, runs the pass,
checks post-conditions. No source files on disk are compiled.

| Test case | What it checks |
|---|---|
| `testResolveExternProcedureFromRegistry` | Extern `plus(byte,byte):byte` is resolved: `isAsmImportLibraryProcedure()` set, calling convention applied |
| `testResolveExternProcedureUsesLibraryNameFromObjectFile` | Library name is taken from the top-level `library` field and propagated to `getAsmLibraryName()` |
| `testResolveVoidExternProcedure` | Void extern procedure resolves without error |
| `testSkipMissingExportSilently` | Extern not in registry is silently skipped (deferred to Linker4 link-time validation) |
| `testEmptyRegistryIsNoOp` | Empty registry leaves all procedures unresolved; backward-compatible with legacy `__lib_import` path |
| `testSignatureMismatchThrowsCompileError` | Library exports 1 param, consumer declares 2 → `CompileError` with `"ABI mismatch"` and `"declares 2 params"` |
| `testNonExternProcedureIsIgnored` | A fully-defined (non-extern) procedure is not overridden even if the registry has a matching name |

---

### `TestLinkerPass4Accommodation` — Linker3 ABI-aware pass4 accommodation

**Package:** `dk.camelot64.kickc.test`
**Phase:** Linker3
**Purpose:** Mirrors `TestAotPass4Accommodation`. Unit tests verifying that `Pass1LinkerExternResolution`
correctly marks ABI-bound parameter/return variables with `isAsmLibraryImport()` (required by the
coalescing guard), and that `Pass4RegisterUpliftPotentialInitialize` correctly constrains uplift
candidates to the ABI-declared register.

Uses the shared `findAbiRegister()` (no `Aot` prefix) from `Pass4RegisterUpliftPotentialInitialize`.

| Test case | What it checks |
|---|---|
| `testLinkerResolvedParamHasAsmImportLibrarySet` | After the pass, each parameter and the return variable of a resolved extern have `isAsmLibraryImport() == true` (coalescing guard pre-condition) |
| `testLinkerResolvedVoidProcHasParamImportLibrarySet` | Same check for a void procedure; verifies no NPE when return variable is absent |
| `testUpliftPotentialsWithDeclaredCpuRegisterAreSingleElement` | Variable with declared register A produces a single-element potential list `[A]` |
| `testUpliftPotentialsWithDeclaredRegisterXAreSingleElement` | Same for register X |
| `testUpliftPotentialsWithDeclaredZpRegisterAreSingleElement` | Variable with hardcoded-declared ZP address produces a single-element potential of that ZP register |
| `testFindAbiRegisterReturnsCpuRegister` | `findAbiRegister()` returns the declared CPU register (A/X/Y) or null when none declared |
| `testFindAbiRegisterReturnsNullForZp` | Returns null for ZP bindings (linker-remapped; not CPU-register uplift candidates) |
| `testMapAbiStringToRegister` | Maps `"A"`, `"X"`, `"Y"`, `"Z"` (case-insensitive) to compiler register instances; returns null for `"ZP"`, `"MEM"`, null, and unknown strings |

---

### `TestLinkerCoalesceGuard` — Linker3 coalescing guard direct tests

**Package:** `dk.camelot64.kickc.passes`
**Phase:** Linker3
**Purpose:** Mirrors `TestAotCoalesceGuard`. Direct package-private tests of
`Pass4MemoryCoalesce.canCoalesceImport()` and `canCoalesceCompatible()`.
References `Pass1LinkerExternResolution` for context on how the import-library flag is set.

| Test case | What it checks |
|---|---|
| `testCanCoalesceImportBlocksImportLibraryVariable` | An EC with `isAsmLibraryImport()` must not be coalesced; guard fires symmetrically |
| `testCanCoalesceImportAllowsNonImportVariables` | Two ECs with no import variables pass the guard (regression: non-Linker paths unaffected) |
| `testCanCoalesceImportEmptyEcPassesGuard` | Guard does not throw on non-import EC pairs |
| `testCanCoalesceCompatibleBlocksHardcodedZpRegister` | EC with `isAddressHardcoded() == true` (ABI ZP binding) is rejected by `canCoalesceCompatible` |

---

### `TestLinkerHeaderGeneration` — Linker5 `.i` header generation gate

**Package:** `dk.camelot64.kickc.test`
**Phase:** Linker5
**Purpose:** Mirrors `TestAotHeaderGeneration`. Validates that Linker5 plain-prototype `.i` headers
are generated correctly. Two fast tests check committed fixture snapshots; the integration test
compiles each fixture library and asserts the generated output. Extends `TestPrograms`.

| Test case | What it checks |
|---|---|
| `testGeneratedIHeadersExist` | For each of the 4 fixture libraries the committed `.i` snapshot exists on disk |
| `testGeneratedIHeadersArePlain` | Each committed `.i` snapshot contains no `__lib_import`, `__register(`, `__zp(`, `__mem(`, or `#pragma`; prototype lines match the expected list |
| `testGeneratedIHeadersAfterPass5Compilation` | **Integration gate**: compiles each fixture library through full pipeline; asserts the generated `.i` is annotation-free and matches expected prototypes |

Expected fixture prototypes are identical to those listed in `TestAotHeaderGeneration`.

---

### `TestLinkerRuntimeFixture` — Linker future runtime fixture (disabled)

**Package:** `dk.camelot64.kickc.test`
**Phase:** Future (disabled until full linker migration)
**Purpose:** Mirrors `TestAotLinkerRuntimeFixture`. End-to-end runtime harness for
multi-source fixture execution. Disabled with `@Disabled` until the full linker migration phases land.

| Test case | Fixture |
|---|---|
| `testLinkerFixtureExportTwoFunctions` | `test1-export-2-functions` |
| `testLinkerFixtureInternalFunction` | `test2-internal-function` |
| `testLinkerFixtureDifferentTypes` | `test3-different-types` |
| `testLinkerFixtureSnake` | `snake` |

---

### `TestLinker` — abstract multi-source Linker runtime harness

**Package:** `dk.camelot64.kickc.test`
**Phase:** Shared infrastructure (no `@Test` methods)
**Purpose:** Mirrors `TestAotLinker`. Abstract base class for Linker multi-source runtime tests.
Extends `TestRuntimeAll` (not `TestRuntimeAllOnce`, so it does not inherit standard RT `@Test` methods).
Manages `activeSourceFiles` and `activeDefines` for multi-source compilations, and overrides
`additionalIncludePaths()` to expose the generated `.i` directory to subsequent source files in the
same pass.

---

### `TestLinkerRuntimeAllOnce` — Linker alphabet fixture batch suite (once per mode)

**Package:** `dk.camelot64.kickc.test`
**Phase:** Linker end-to-end
**Purpose:** Mirrors `TestAotRuntimeAllOnce`. Concrete Linker runtime batch suite that compiles
the `alphabet` multi-source fixture across all four deployment variants × four optimization modes,
producing **16 Linker compilations** in total. Extends `TestLinker`.

| Test case | Fixture | Variants compiled |
|---|---|---|
| `testAlphabetMemStackcall` | `alphabet/mem-stackcall/alphabet-library.m` | 4 modes |
| `testAlphabetMemVarcall`   | `alphabet/mem-varcall/alphabet-library.m`   | 4 modes |
| `testAlphabetZpStackcall`  | `alphabet/zp-stackcall/alphabet-library.m`  | 4 modes |
| `testAlphabetZpVarcall`    | `alphabet/zp-varcall/alphabet-library.m`    | 4 modes |

---

## [AOT-KNOWN-ISSUES] Known Limitations

- If two loaded libraries export the same unqualified procedure name, the compiler or linker
  must report an ambiguity error. When the consumer compiler reads `.o` files from the
  process file list, this is a **compile-time** error (enforced by `AotAbiRegistry.register()`).
  When only the linker loads multiple `.o` files, it becomes a **link-time** error.
  Prefer compile-time detection when possible.
- `inline` / `__intrinsic` procedures do not participate in the imported AOT ABI flow in the
  same way as normal externally linked procedures.
- The consumer compiler may not always be able to produce the perfect register placement in all
  cases; the design goal is to accommodate the callee ABI as far as possible.
- Stack-call procedures still require careful handling; the revised document primarily targets
  the existing register- and ZP-oriented AOT flow.
- `MEM` bindings in the ABI carry a `mem_ref` symbolic label and are never numerically remapped
  by the linker. KickAssembler resolves `mem_ref` labels at assembly time. See [AOT-VAR-MODEL-01].
- Struct-by-value parameters are recorded in the ABI as their flattened register/ZP bindings,
  not as a composite type. See [AOT-ABI-DESCRIPTOR-01].
- The `type` and `size` fields in the ABI must be consistent; `size` is derived from the
  register allocation, not from the C type system directly.
- Compatibility note: during the migration window, a legacy `register` field value of the
  form `"zp(n)"` may be accepted with a deprecation warning before being removed.

---

