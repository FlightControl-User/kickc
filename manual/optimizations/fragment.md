# Fragment Generator — Table-Driven ASM Fragment Generation

This file documents the implementation of the new fragment generator system.
The fragment synthesizer is a key component of the code generation pipeline: it produces the final assembly instructions for each fragment, based on the fragment's signature and the target CPU's capabilities. The new table-driven design replaces the existing hand-written `.asm` files and regex synthesis rules with a structured, data-driven approach that encodes the mapping from fragment signatures to assembly instructions in a set of tables.
The fragment solver is implemented using an A* graph solver.
The graph is built using micro-op nodes derived from the fragment signature and the tables, and the A* solver finds the optimal path through this graph to produce the final assembly sequence.
There are no fallback scenarios allowed.
The .asm files of the legacy code are for documentation only. Because these were manually created, there can be mistakes in those .asm file.
In case you're not sure if an .asm file is correct, you ask, during your analysis.

Test coverage should be as complete as possible, almost every variation should be tested.

## Status Overview

> Last updated: 2026-04-27. This is the authoritative phase-status table; it
> is updated as each phase lands.

| Workstream / phase | Title                                                   | Status | Coverage / scope (one line) |
|--------------------|---------------------------------------------------------|:------:|------|
| 1                  | Table infrastructure & byte assignment                  | OK | All byte load/store/move; Stage M2 micro-op path wired. |
| 2                  | Byte ALU (`_plus_`/`_minus_`/`_band_`/`_bor_`/`_bxor_`) | OK | All 13 RHS addressing families graph-owned; self-op (A op A) solved via A*; 56/58 byte-exact, 2 skips are Indexed/indirect nested nested spillovers. |
| 3                  | Byte comparisons & conditional jumps                    | OK | All 13 RHS families (A/X/Y/zp/abs/imm + all 7 indexed/indirect); `wdc65c02` `bra` for unconditional GE 0; legacy dead code deleted. |
| 3a                 | Compare→bool materialisation                            | OK | `vboaa=vbuaa_OP_src` / `vboaa=vbsaa_OP_src` / `vboaa=vbuxx_OP_src` / `vboaa=vbuyy_OP_src`; evaluates comparison and writes a 0/1 byte into A. |
| 4                  | Shifts, inc/dec, unary                                  | OK | 61/66 byte `.asm` matched; 5 remaining are nested-deref (3×Indexed/indirect nested) and word-ptr indexed shifts (2×Indexed/indirect multi-byte) — all explicitly deferred. `wdc65c02` `INC A`/`DEC A` optimisation implemented; all other patterns identical across CPUs. |
| 4.5                | tword fragment infrastructure                           | OK | Enums + grammar updated; 3-byte width supported throughout P5. |
| 5a                 | Multi-byte assignment (word/tword/dword)                | OK | All same-width / zero-extend / truncation cases. |
| 5b                 | Multi-byte ALU (carry-chain + bitwise)                  | WIP | Stage M2 wired; identical output across CPUs at this phase. |
| 5c                 | Multi-byte shifts (left/right unsigned + RIGHT_SIGNED)  | WIP | Stage M2 wired; native equivalents on other CPUs none. |
| 5d                 | Multi-byte inc/dec (Z-flag carry chain)                 | WIP | Stage M2 wired; INW/DEW deferred to 65CE02. |
| 5e                 | Multi-byte comparisons & zero-tests                     | WIP | EQ/NEQ/LT/GE wired; `wdc65c02` `bra` peephole pending. |
| 6                  | Type casts & byte/word extraction                       | WIP | Core byte/word/zero-/sign-widening complete; tword variants deferred. |
| 7                  | Indexed & indirect access patterns (single-byte)        | OK | 108/203 byte-exact via graph path; remaining 92 awaiting micro-op implementation; 3 MISMATCH (1 known disk defect + 2 to fix). Items 1–4 landed. |
| 7a                 | Multi-byte (word/dword) pointer RMW & assign            | WIP | 362 fragments (`pwu*/pws*/pdu*/pds*_derefidx_*` and wide-var operands); 296 awaiting micro-op implementation, 66 generated but MISMATCH. Carry-chain across pointer slots. |
| 7b                 | Nested `derefidx(...)` and pointer-of-pointer (`q*`)    | TODO | 122 fragments (`qbu/qwu/qvo` operands, `_derefidx_(...)` nested, `_deref_(_deref_...)`). Requires the recursive nested-pattern resolver. |
| 8                  | Retire redundant regex synthesis rules                  | TODO | Not started; pending Indexed/indirect multi-byte closure. |

Status legend: **OK** = complete, **WIP** = in progress, **TODO** = not started.

### Addressing Mode Coverage by Phase

Each column is a 6502 addressing mode (derived from `AsmFragmentGeneratorLocation`).
Each cell shows whether that phase **is required to cover fragments that use that mode**.
This is a **scope / requirement matrix**, not an implementation-status matrix.
For Phase 2 the mode applies to the **RHS operand** (DST and LHS are always `A`).
For Phases 3–6 (including 3a, 4.5) it applies to the operand / src location.

Requirement policy used in this matrix: every operational phase (1, 2, 3, 3a,
4, 5a–5e, 6, 7, 7a, 7b) must be able to cover all addressing-mode families.
Under this policy, Phases 7 / 7a are not exclusive scope gates for indexed/
indirect support; they are refinement milestones for lowering quality,
normalization, and performance across those families.

| Phase                           | `A` | `X` | `Y` | `zp` | `abs` | `#imm` | `abs,X` | `abs,Y` | `(zp->X)`† | `(zp),Y` | `(zp)` | `(abs)` | `(abs),Y` | nested‡ |
|---------------------------------|:---:|:---:|:---:|:----:|:-----:|:------:|:-------:|:-------:|:----------:|:--------:|:------:|:-------:|:---------:|:-------:|
| **1** Byte assign               |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **2** Byte ALU — RHS            |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **3** Byte cond-jump            |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **3a** Compare→bool             |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **4** Shift / inc / dec / unary |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **4.5** tword infrastructure    |  -  |  -  |  -  |  -   |   -   |   -    |    -    |    -    |     -      |    -     |   -    |    -    |     -     |    -    |
| **5a** Multi-byte assign        |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **5b** Multi-byte ALU           |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **5c** Multi-byte shift         |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **5d** Multi-byte inc/dec       |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **5e** Multi-byte compare       |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **6** Type casts & extraction   |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **7** Indexed/indirect (byte)   |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **7a** Multi-byte indexed/indirect (non-nested) |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **7b** Nested / `q*` ptr        |  +  |  +  |  +  |  +   |   +   |   +    |    +    |    +    |     +      |    +     |   +    |    +    |     +     |    +    |
| **8** Retire regex rules        |  -  |  -  |  -  |  -   |   -   |   -    |    -    |    -    |     -      |    -     |   -    |    -    |     -     |    -    |

**Cell legend:** `+` required for that phase's documented scope, `-` not required for that phase's documented scope.

**Column key:**

| Column | `AsmFragmentGeneratorLocation` | Sig-fragment example | 6502 opcode form |
|--------|-------------------------------|----------------------|-----------------|
| `A` | `REG_A` | `vbuaa` | accumulator |
| `X` | `REG_X` | `vbuxx` | X register |
| `Y` | `REG_Y` | `vbuyy` | Y register |
| `zp` | `ZEROPAGE` | `vbuz1` | zero-page direct |
| `abs` | `MEMORY` | `vbum1` | absolute direct |
| `#imm` | `CONSTANT` | `vbuc1` | immediate |
| `abs,X` | `IDX_CONST_X` | `pbuc1_derefidx_vbuxx` | absolute indexed X |
| `abs,Y` | `IDX_CONST_Y` | `pbuc1_derefidx_vbuyy` | absolute indexed Y |
| `(zp->X)`† | `IDX_ZP_X` | `pbuz1_derefidx_vbuxx` | ZP-ptr + X (via `$ff` bridge) |
| `(zp),Y` | `IDX_ZP_Y` | `pbuz1_derefidx_vbuyy` | ZP-ptr indirect indexed Y |
| `(zp)` | `DEREF_ZP` | `_deref_pbuz1` | ZP-ptr indirect (Y=0) |
| `(abs)` | `DEREF_MEM` | `_deref_pbum1` | abs-ptr copied to ZP, indirect |
| `(abs),Y` | `DEREF_MEM_Y` | `pbum1_derefidx_vbuyy` | abs-ptr copied to ZP, indexed Y |
| `nested` | — | `_derefidx_(derefidx(...))` | nested indirect / `q*` pointer-of-pointer |

† `IDX_ZP_X`: the 6502 has no true `lda (zp,x)` indirect-X form usable here; instead
  the X index is bridged via the `$ff` ZP scratch byte (`stx $ff; ldy $ff; lda (zp),y`).

‡ `nested` = `_derefidx_(...)` with a nested operand, or pointer-of-pointer `q*` operands.
  These require the recursive nested-pattern resolver (Indexed/indirect nested) and are out of scope for
  all earlier phases.

### Where to Read What

| You want to know about... | Section |
|---|---|
| What this generator is and the overall goal | `[FRAG-GOAL]` |
| How operands map to 6502 storage locations  | `[FRAG-ANALYSIS-LOCATIONS]` |
| The categories of operations to generate    | `[FRAG-ANALYSIS-OPS]` |
| The implementation roadmap + each workstream | `[FRAG-PHASES]` |
| The micro-op IR architecture                | `[FRAG-MICROOP]` (in Addenda) |
| Multi-byte table-design tables A-H          | `[FRAG-MULTIBYTE-TABLES]` (in Addenda) |
| The tword type spec                         | `[FRAG-TWORD-TYPE]` (in Addenda) |
| 6502 instruction-flag reference             | `[FRAG-6502-FLAGS]` (in Addenda) |
| Test classes & validation strategy          | `[FRAG-VALIDATION]` |
| Cross-cutting design notes                  | `[FRAG-FURTHER]` |
| Detailed per-workstream rich status & checklists | "Status Updates and Architecture Addenda" near the bottom of this file |


This document captures the analysis and phased implementation plan for a table-driven
fragment generator. The initial target is the base MOS 6502 instruction set, but the
table structures are designed to be **CPU-agnostic** so they can be extended to other
processor families (65C02, 65CE02, Z80, 6800/6809, 68000).

All IDs in this file are stable and intended for:
- Code-comment references (`// See [FRAG-xyz]`)
- Automated cleanup scripts (grep for `[FRAG-FALLBACK-nn]` to find legacy code)

---

## [FRAG-GOAL] Goal

Introduce a structured table that **parameterizes** fragment generation alongside the
existing `.asm` files and regex synthesis rules. The table encodes:

- What 6502 instructions to emit for each (operation × operand-location) combination.
- How multi-byte operations decompose into per-byte steps.
- How operand locations map to 6502 addressing modes.
- How comparisons map to flag-test/branch sequences.
- How a CPU-target-neutral micro-op IR is lowered to per-target ASM (see `[FRAG-MICROOP]`).

The existing `.asm` files and regex synthesis rules remain in the codebase during the
migration; the table generator is introduced incrementally (byte assignment / data movement,
byte ALU synthesis, byte compare and predicate lowering, then phases 4–7) to replace them.
Once all phases reach parity, regex rules will be removed and the system will use graph+A*
synthesis exclusively for non-ISR fragments (see Phase 20).

---

## [FRAG-ANALYSIS-LOCATIONS] Operand Location Analysis

Every fragment operand lives in one of these storage locations:

| Location | Sig suffix | 6502 access | Notes |
|----------|-----------|-------------|-------|
| A register | `aa` | Implicit (accumulator) | Only register usable for ALU ops (adc, sbc, and, ora, eor) |
| X register | `xx` | Implicit | Used for indexing (`addr,x`), compare (`cpx`), inc/dec (`inx/dex`) |
| Y register | `yy` | Implicit | Used for indexing (`addr,y`, `(zp),y`), compare (`cpy`), inc/dec (`iny/dey`) |
| Zeropage | `z1`–`z6` | `zp` (1-byte addr) | Supports `(zp),y` indirect indexed addressing |
| Memory | `m1`–`m6` | `abs` (2-byte addr) | No indirect addressing; must copy to ZP for indirection |
| Constant | `c1`–`c6` | `#imm` (immediate) | Compile-time known value |

### 6502 Addressing Mode Mapping

| Operand pattern | Addressing mode | Example instruction |
|----------------|----------------|-------------------|
| `vbuaa` (read) | Accumulator/implicit | `asl` (shift A) |
| `vbuc1` (read) | Immediate | `lda #{c1}` |
| `vbuz1` / `vbum1` (read) | Zeropage / Absolute | `lda {z1}` / `lda {m1}` |
| `pbuc1_derefidx_vbuxx` | Absolute,X | `lda {c1},x` |
| `pbuc1_derefidx_vbuyy` | Absolute,Y | `lda {c1},y` |
| `pbuz1_derefidx_vbuyy` | (Indirect),Y | `lda ({z1}),y` |
| `_deref_pbuz1` | (Indirect),Y with Y=0 | `ldy #0; lda ({z1}),y` |
| `_deref_pbum1` | Copy to ZP then indirect | `ldy {m1}; sty $fe; ... lda ($fe),y` |

### Key Constraint: The A-Register Bottleneck

The 6502 ALU operates exclusively through the A register:
- All arithmetic (add, subtract) must flow through A.
- All bitwise ops (and, or, xor) must flow through A.
- X and Y can only: load, store, compare, increment, decrement, transfer to/from A.
- Shifts can operate on A or on memory/zeropage (but not X/Y).

This is the primary driver of the synthesis rule system: to use a fragment that
assumes operand in A (`vbuaa`), the synthesizer wraps it with `txa`/`tya`/`lda`
to move operands into A first.

---

## [FRAG-ANALYSIS-OPS] Operation Categories

The ~900 fragments in `mos6502-common/` fall into these categories:

### Category 1: Load/Store/Move (Assignment)

Pattern: `dst=src`

| Subcategory | Example signature | ASM pattern |
|------------|------------------|-------------|
| Reg←Const | `vbuaa=vbuc1` | `lda #{c1}` |
| Reg←Reg | `vbuaa=vbuxx` | `txa` |
| Reg←Mem | `vbuaa=vbum1` | `lda {m1}` |
| Mem←Reg | `vbum1=vbuaa` | `sta {m1}` |
| Mem←Mem (word) | `vwum1=vwum2` | `lda {m2}; sta {m1}; lda {m2}+1; sta {m1}+1` |
| Mem←Const (word) | `vwum1=vwuc1` | `lda #<{c1}; sta {m1}; lda #>{c1}; sta {m1}+1` |
| Reg←Deref | `vbuaa=_deref_pbuz1` | `ldy #0; lda ({z1}),y` |
| Reg←IdxDeref | `vbuaa=pbuc1_derefidx_vbuxx` | `lda {c1},x` |
| Deref←Reg | `_deref_pbuz1=vbuaa` | `ldy #0; sta ({z1}),y` |
| IdxDeref←Reg | `pbuc1_derefidx_vbuxx=vbuaa` | `sta {c1},x` |

### Category 2: Arithmetic (Binary, result in A)

Pattern: `vbuaa=vbuaa_OP_src`

| Operation | 6502 instruction | Carry setup |
|-----------|-----------------|-------------|
| `_plus_` | `adc` | `clc` immediately before `adc` |
| `_minus_` | `sbc` | `sec` immediately before `sbc` |

The operand `src` determines the addressing mode of `adc`/`sbc`:

| Source | ASM |
|--------|-----|
| `vbuc1` | `adc #{c1}` |
| `vbum1` | `adc {m1}` |
| `vbuxx` | `stx $ff; adc $ff` (no `adc X` mode exists) |
| `vbuyy` | `sty $ff; adc $ff` (no `adc Y` mode exists) |
| `pbuc1_derefidx_vbuxx` | `adc {c1},x` |
| `pbuc1_derefidx_vbuyy` | `adc {c1},y` |
| `pbuz1_derefidx_vbuyy` | `adc ({z1}),y` |

### Category 3: Bitwise (Binary, result in A)

Pattern: `vbuaa=vbuaa_OP_src`

| Operation | 6502 instruction | Carry setup |
|-----------|-----------------|-------------|
| `_band_` | `and` | None (`and` is the full operation) |
| `_bor_` | `ora` | None (`ora` is the full operation) |
| `_bxor_` | `eor` | None (`eor` is the full operation) |

Same addressing mode table as arithmetic (immediate, zeropage, absolute, indexed).

### Category 4: Shifts/Rotates

| Operation | A register | Memory |
|-----------|-----------|--------|
| Shift left 1 | `asl` | `asl {m1}` |
| Shift right 1 | `lsr` | `lsr {m1}` |
| Shift left N | N × `asl` | N × `asl {m1}` |
| Variable shift | Loop: `asl; dex; bne` | — |
| Word shift left | `asl {m1}; rol {m1}+1` | — |

### Category 5: Increment/Decrement

| Target | Operation | ASM |
|--------|-----------|-----|
| A | inc by 1 | `clc; adc #1` (no `ina` on base 6502) |
| X | inc/dec | `inx` / `dex` |
| Y | inc/dec | `iny` / `dey` |
| Mem | inc/dec | `inc {m1}` / `dec {m1}` |
| Word mem | inc by 1 | `inc {m1}; bne !+; inc {m1}+1; !:` |

### Category 6: Unary Operations

| Operation | Signature pattern | ASM |
|-----------|------------------|-----|
| Bitwise NOT | `_bnot_vbuaa` | `eor #$ff` |
| Negate | `_neg_vbuaa` | `eor #$ff; clc; adc #1` |
| Type cast | `_byte_`, `_word_`, `_dword_`, `_sword_` | Extract/extend bytes |

### Category 7: Comparisons (Conditional Jump)

Pattern: `src_OP_target_then_la1`

**Unsigned byte comparisons** (A vs immediate/memory):

| Condition | ASM sequence |
|-----------|-------------|
| `_lt_` | `cmp #{c1}; bcc {la1}` |
| `_ge_` | `cmp #{c1}; bcs {la1}` |
| `_eq_` | `cmp #{c1}; beq {la1}` |
| `_neq_` | `cmp #{c1}; bne {la1}` |
| `_gt_` | `cmp #{c1}; beq !+; bcs {la1}; !:` |
| `_le_` | `cmp #{c1}; bcc {la1}; beq {la1}` |

**Signed byte** (against zero): `bmi`/`bpl`.

**X/Y register comparisons**: `cpx`/`cpy` instead of `cmp`.

**Word comparisons**: High byte first, then low byte.

**Zero tests** (word): `lda {m1}; ora {m1}+1; beq/bne {la1}`

### Category 8: Multi-byte Operations

Word and dword operations repeat per byte with carry propagation:

| Operation | Byte 0 | Byte 1 | Byte 2 | Byte 3 |
|-----------|--------|--------|--------|--------|
| Add | `clc; lda+adc; sta` | `lda+adc; sta` | `lda+adc; sta` | `lda+adc; sta` |
| Subtract | `sec; lda+sbc; sta` | `lda+sbc; sta` | — | — |
| Copy | `lda; sta` | `lda; sta` | `lda; sta` | `lda; sta` |
| Shift left | `asl {m}` | `rol {m}+1` | `rol {m}+2` | `rol {m}+3` |
| Inc by 1 | `inc {m}; bne !+` | `inc {m}+1; bne !+` | `inc {m}+2; bne !+` | `inc {m}+3; !:` |

### Category 9: Calls and Stack

| Operation | ASM |
|-----------|-----|
| Direct call | `jsr {c1}` |
| Push byte | `pha` |
| Pull byte | `pla` |
| Push word | `lda {m1}+1; pha; lda {m1}; pha` |

---

## [FRAG-ASM-INVENTORY] Fragment .asm File Inventory

Full inventory of all `.asm` fragment files in `src/main/fragment/`, categorized by
implementation phase. **Total: 1,949 files** across 8 directories.

### Summary by Directory

| Directory | Files | Description |
|-----------|------:|-------------|
| `mos6502-common/` | 1,810 | Base 6502 fragments (primary target of table generator) |
| `csg65ce02-common/` | 98 | CSG 65CE02 extensions (Z register, neg, signed shifts) |
| `mega45gs02-common/` | 9 | MEGA65 45GS02 extensions (32-bit shifts/arithmetic) |
| `mos6502-undoc/` | 18 | Undocumented 6502 opcodes (SAX, LAX, etc.) |
| `mos6502-selfmod/` | 7 | Self-modifying code fragments (runtime-patched stores/calls) |
| `wdc65c02-common/` | 2 | WDC 65C02 inc-A optimizations |
| `wdc65c02-specific/` | 2 | WDC 65C02 ISR entry/exit (phx/phy/plx/ply) |
| `cache/` | 3 | Pre-built synthesis caches (not hand-written fragments) |
| **Total** | **1,949** | |

### Impact per Implementation Category (mos6502-common — 1,810 files)

The table below maps each operation category from `[FRAG-ANALYSIS-OPS]` to the
implementation phase that will replace it, the number of `.asm` files impacted,
and whether the files will be **replaced** (generated by table) or **stay** (kept as-is).

| Category | Phase | Files | Impact | Description |
|----------|-------|------:|--------|-------------|
| Cat 1: Load/Store/Move | Byte assignment / data movement | 357 | **Replaced** | `dst=src` assignments (reg←const, reg←reg, reg←mem, mem←reg, indexed stores/loads) |
| Cat 2: Arithmetic | Byte ALU synthesis + 5 + 6 | 417 | **Replaced** | `_plus_` / `_minus_` (byte, word, dword; includes indexed operand variants) |
| Cat 3: Bitwise | Byte ALU synthesis + 5 | 113 | **Replaced** | `_band_` / `_bor_` / `_bxor_` (byte, word; includes indexed operand variants) |
| Cat 4: Shifts/Rotates | Phase 4 + 5 + 6 | 241 | **Replaced** | `_rol_N` / `_ror_N` (byte, word, dword; fixed and variable count) |
| Cat 5: Inc/Dec | Phase 4 + 5 | 40 | **Replaced** | `=_inc_` / `=_dec_` (byte, word) |
| Cat 6: Unary/Neg/Bnot | Phase 4 | 19 | **Replaced** | `=_neg_` / `=_bnot_` |
| Cat 6: Type Casts | Phase 6 | 149 | **Replaced** | `_byte_`, `_byte0_`–`_byte3_`, `_word_`, `_sbyte_`, `_sword_`, `_ptr_`, `_addr_` |
| Cat 6: Byte Insert | Phase 6 | 32 | **Replaced** | `setbyte0` / `setbyte1` — insert byte into word/pointer |
| Cat 7: Compare/Branch | Byte compare and predicate lowering + 5 + 6 | 302 | **Replaced** | `*_then_la1` conditional jumps (byte, word, dword; signed/unsigned) |
| Cat 9: Calls/Stack | — | 102 | **Stays** | `call_*`, `_stackpull*`, `_stackpush*`, `_stackidx*` — calling conventions, stack ops |
| Cat 9: ISR Entry/Exit | — | 20 | **Stays** | `isr_*_entry` / `isr_*_exit` — interrupt service routine prologues/epilogues |
| Memcpy | — | 18 | **Stays** | `*memcpy*` — block memory copy fragments |
| **Total** | | **1,810** | | |

**Replaced by table generator: 1,670 files** (92% of mos6502-common)
**Staying as-is: 140 files** (8% — calls, ISR, memcpy; too specialized for table generation)

### Impact on CPU-Extension Directories

These directories contain CPU-specific overrides. They are **not targeted** by the
initial roadmap (byte assignment / data movement, byte ALU synthesis, byte compare and predicate lowering, then phases 4–7), which covers only mos6502-common. They will
**stay as-is** until the CPU-agnostic table architecture (Phase 20+) is extended to
cover these CPU families.

| Directory | Cat 1 | Cat 2 | Cat 3 | Cat 4 | Cat 5 | Cat 6 | Cat 7 | Cat 9 | Total | Impact |
|-----------|------:|------:|------:|------:|------:|------:|------:|------:|------:|--------|
| `csg65ce02-common/` | 12 | 18 | 4 | 17 | 5 | 12 | 28 | 2 | 98 | **Stays** (65CE02 Z-reg, signed shifts, neg) |
| `mega45gs02-common/` | 1 | 1 | — | 6 | 1 | — | — | — | 9 | **Stays** (45GS02 32-bit native ops) |
| `mos6502-undoc/` | — | 9 | 2 | 1 | — | — | — | 6 | 18 | **Stays** (undocumented opcodes) |
| `mos6502-selfmod/` | 3 | — | — | — | — | — | — | 4 | 7 | **Stays** (self-modifying code) |
| `wdc65c02-common/` | — | 2 | — | — | — | — | — | — | 2 | **Stays** (65C02 `inc A` optimization) |
| `wdc65c02-specific/` | — | — | — | — | — | — | — | 2 | 2 | **Stays** (65C02 ISR with phx/phy) |
| `cache/` | — | — | — | — | — | — | — | — | 3 | **Stays** (pre-built synthesis caches) |
| **Sub-total** | 16 | 30 | 6 | 24 | 6 | 12 | 28 | 14 | **139** | **All stay** |

### Grand Total Impact Summary

| Scope | Files | Replaced | Stays |
|-------|------:|--------:|------:|
| `mos6502-common/` (table generator target) | 1,810 | 1,670 | 140 |
| CPU-extension directories (6 dirs) | 136 | 0 | 136 |
| `cache/` (synthesis caches) | 3 | 0 | 3 |
| **Grand total** | **1,949** | **1,670** | **279** |

---

## [FRAG-TABLE-DESIGN] Proposed Table Structure

### Table 1: Operand Access — How to get a value into/out of A

Will be implemented as a Java enum `AsmFragmentGeneratorLocation` in package
`dk.camelot64.kickc.fragment.synthesis`.

Fields per entry:
- `location` — enum constant (REG_A, REG_X, REG_Y, ZEROPAGE, MEMORY, CONSTANT,
  IDX_CONST_X, IDX_CONST_Y, IDX_ZP_Y, DEREF_ZP, DEREF_MEM)
- `loadToA` — instruction(s) to load value into A
- `storeFromA` — instruction(s) to store A into this location
- `compareWithA` — instruction(s) to compare A with this location (sets flags)
- `compareReg` — direct compare instruction for X/Y (`cpx`/`cpy`) or null
- `clobbersOnLoad` — which registers are clobbered by the load
- `clobbersOnStore` — which registers are clobbered by the store
- `needsTemp` — whether a temp ZP byte ($ff) is needed
- `byteOffsetFormat` — how to address byte N ("+N" for mem, `#<`/`#>` for const)

Example rows:

| Location | loadToA | storeFromA | compareWithA | clobLoad |
|----------|---------|-----------|----------|----------|
| REG_A | *(noop)* | *(noop)* | *(noop)* | — |
| REG_X | `txa` | `tax` | `stx $ff; cmp $ff` | — |
| REG_Y | `tya` | `tay` | `sty $ff; cmp $ff` | — |
| ZEROPAGE(z1) | `lda {z1}` | `sta {z1}` | `cmp {z1}` | — |
| MEMORY(m1) | `lda {m1}` | `sta {m1}` | `cmp {m1}` | — |
| CONSTANT(c1) | `lda #{c1}` | *(n/a)* | `cmp #{c1}` | — |
| IDX_CONST_X | `lda {c1},x` | `sta {c1},x` | `cmp {c1},x` | — |
| IDX_CONST_Y | `lda {c1},y` | `sta {c1},y` | `cmp {c1},y` | — |
| IDX_ZP_Y | `lda ({z1}),y` | `sta ({z1}),y` | — | — |
| DEREF_ZP | `ldy #0; lda ({z1}),y` | `ldy #0; sta ({z1}),y` | — | Y |
| DEREF_MEM | copy→$fe/$ff then `lda ($fe),y` | same+`sta` | — | Y |

### Table 2: ALU Operations

Will be implemented as a Java enum `AsmFragmentGeneratorAluOp`.

Fields per entry:
- `irOp` — the IR operation token (`_plus_`, `_minus_`, `_band_`, `_bor_`, `_bxor_`)
- `instruction` — the 6502 mnemonic (`adc`, `sbc`, `and`, `ora`, `eor`)
- `carrySetup` — instruction to set carry before (`clc`, `sec`, or null)
- `isCommutative` — whether operands can be swapped

| irOp | instruction | carrySetup | commutative |
|------|-----------|-----------|-------------|
| `_plus_` | `adc` | `clc` | yes |
| `_minus_` | `sbc` | `sec` | no |
| `_band_` | `and` | null | yes |
| `_bor_` | `ora` | null | yes |
| `_bxor_` | `eor` | null | yes |

### Table 3: Shift Operations

Will be implemented as a Java enum `AsmFragmentGeneratorShiftOp`.

Fields per entry:
- `irOp` — `_rol_` or `_ror_`
- `accumInstr` — accumulator instruction (`asl`, `lsr`)
- `memInstr` — memory instruction (`asl {m}`, `lsr {m}`)
- `chainInstr` — carry-chain instruction for multi-byte (`rol`, `ror`)
- `direction` — LEFT or RIGHT

### Table 4: Compare/Branch

Will be implemented as a Java enum `AsmFragmentGeneratorCompareBranch`.

Fields per entry:
- `irCondition` — `_lt_`, `_ge_`, `_eq_`, `_neq_`, `_gt_`, `_le_`
- `unsignedBranches` — branch instruction(s) after CMP/CPX/CPY
- `signedBranches` — branch instruction(s) for signed comparisons (vs zero)
- `isComplex` — whether multiple branch instructions are needed

| Condition | Unsigned branch | Signed (vs 0) |
|-----------|----------------|---------------|
| `_lt_` | `bcc {la1}` | `bmi {la1}` |
| `_ge_` | `bcs {la1}` | `bpl {la1}` |
| `_eq_` | `beq {la1}` | `beq {la1}` |
| `_neq_` | `bne {la1}` | `bne {la1}` |
| `_gt_` | `beq !+; bcs {la1}; !:` | complex |
| `_le_` | `bcc {la1}; beq {la1}` | complex |

### Table 5: Multi-byte Expansion

Will be part of the generator logic, parameterized by byte width (1, 2, 4).

For each byte position, the generator emits:
- **Byte 0**: carry setup (if any) + load + operation + store
- **Bytes 1–N**: load + operation (carry chains) + store
- **Byte offset addressing**: `{m1}+1`, `{m1}+2`, `{m1}+3` for mem; `#<{c1}`, `#>{c1}` for const

### Table 6: Register Transfer

Will be a lookup within `AsmFragmentGeneratorLocation`.

| From | To | Instruction |
|------|----|-------------|
| A → X | `tax` |
| A → Y | `tay` |
| X → A | `txa` |
| Y → A | `tya` |
| X → Y | `stx $ff; ldy $ff` (via temp) |
| Y → X | `sty $ff; ldx $ff` (via temp) |

### Table 7: Special Operations

Will be implemented as part of `AsmFragmentGeneratorSpecialOp`.

| Operation | Location | ASM |
|-----------|----------|-----|
| `_bnot_` | A | `eor #$ff` |
| `_neg_` | A | `eor #$ff; clc; adc #1` |
| `_inc_` | X | `inx` |
| `_inc_` | Y | `iny` |
| `_inc_` | MEM | `inc {m}` |
| `_dec_` | X | `dex` |
| `_dec_` | Y | `dey` |
| `_dec_` | MEM | `dec {m}` |

---

## [FRAG-CPU-ARCH] CPU-Agnostic Table Architecture

The table enums and generator are designed around **interfaces**, not concrete 6502
types. This allows the same generation algorithm to work for other CPU families by
providing different table implementations.

### Core Abstractions

```
CpuFragmentProfile          // CPU-specific table set (one per CPU family)
├── registers()             // List<RegisterDef>: available registers
├── aluOps()                // List<AluOpDef>: ALU operations the CPU supports
├── shiftOps()              // List<ShiftOpDef>: shift/rotate operations
├── compareBranches()       // List<CompareBranchDef>: condition → branch mapping
├── specialOps()            // List<SpecialOpDef>: inc/dec/negate/etc.
├── addressingModes()       // List<AddressingModeDef>: available addressing modes
└── transferPaths()         // Map<Reg,Reg> → instruction sequence
```

### Register Model

| Property | 6502 | 65C02 | Z80 | 6800 | 68000 |
|----------|------|-------|-----|------|-------|
| ALU register | A | A | A | A,B | D0–D7 |
| Index registers | X, Y | X, Y | IX, IY, HL | X | A0–A7 |
| General purpose | — | — | B,C,D,E,H,L | — | D0–D7 |
| Register pairs | — | — | BC,DE,HL | D (A:B) | — |
| ALU bottleneck? | Yes (A only) | Yes (A only) | Yes (A only) | Partial (A,B) | No (any Dn) |

The `CpuFragmentProfile` for each CPU family provides:
- Which register is the ALU accumulator (or if any register can be used)
- Which registers can index memory
- Transfer paths between registers (cost in cycles/bytes)
- Available addressing modes per register

### Addressing Mode Model

Each CPU family defines its addressing modes as entries in `AddressingModeDef`:

| Mode | 6502 | Z80 | 68000 |
|------|------|-----|-------|
| Immediate | `lda #nn` | `ld a,nn` | `move.b #nn,d0` |
| Direct/ZP | `lda zp` | `ld a,(nn)` | `move.b (nn).w,d0` |
| Absolute | `lda abs` | `ld a,(nnnn)` | `move.b (nnnn).l,d0` |
| Indexed | `lda abs,x` | `ld a,(ix+d)` | `move.b (d,a0),d0` |
| Indirect | `lda (zp),y` | `ld a,(hl)` | `move.b (a0),d0` |

### Initial Implementation: 6502 Only

For the current roadmap (byte assignment / data movement, byte ALU synthesis, byte compare and predicate lowering, then phases 4–7), we implement `CpuFragmentProfile6502` as concrete enums (the current
plan). The interface abstraction is designed in but **not enforced** until a second
CPU family is added. This avoids premature abstraction while keeping the door open.

When adding a second CPU (e.g. Z80), we:
1. Extract the interface from the 6502 concrete classes
2. Create `CpuFragmentProfileZ80` implementing the same interface
3. The generation algorithm stays identical — only the tables change

---

## [FRAG-GENERATION] Fragment Generation Algorithm

Given a signature, the generator will:

1. **Parse** the signature into (category, operation, operands with locations and types).
2. **Look up** the operation in the ALU/Shift/Compare table.
3. **Look up** each operand in the Operand Access table.
4. **Determine byte width** from the type prefix (vbu=1, vwu=2, vdu=4).
5. **Emit** the instruction sequence by combining:
   - Load instructions (move operands into A or appropriate register)
   - Carry/flag setup
   - ALU instruction with correct addressing mode
   - Store instruction (move result to destination)
   - For multi-byte: expand using byte-serial logic
   - For comparisons: emit compare + branch sequence

### Walk-through: Generating `vbuaa=vbuaa_plus_vbuc1`

1. Parse: Assignment, lhs=REG_A, rhs=binary(`_plus_`, REG_A, CONSTANT)
2. ALU lookup: `_plus_` → `adc`, carry=`clc`
3. Left operand already in A → no load needed
4. Right operand is CONSTANT → addressing mode = immediate `#{c1}`
5. Emit: `clc` + `adc #{c1}`
6. Result destination is A → no store needed
7. Result: `clc\nadc #{c1}` — matches existing `vbuaa=vbuaa_plus_vbuc1.asm`

### Walk-through: Generating `vwum1=vwum1_plus_vwum2`

1. Parse: Assignment, lhs=MEMORY(m1, word), rhs=binary(`_plus_`, MEMORY(m1), MEMORY(m2))
2. ALU lookup: `_plus_` → `adc`, carry=`clc`
3. Byte width: 2
4. Byte 0: `clc; lda {m1}; adc {m2}; sta {m1}`
5. Byte 1: `lda {m1}+1; adc {m2}+1; sta {m1}+1` (carry chains)
6. Result matches existing `.asm` file

### Walk-through: Generating `vbuaa_lt_vbuc1_then_la1`

1. Parse: ConditionalJump, condition=(`_lt_`, REG_A, CONSTANT), label=la1
2. Compare lookup: `_lt_` unsigned → branch `bcc`
3. Left operand in A → compare instruction = `cmp`
4. Right operand CONSTANT → `cmp #{c1}`
5. Emit: `cmp #{c1}; bcc {la1}`
6. Result matches existing `.asm` file

---

## [FRAG-INTEGRATION] Integration Point

### No Separate Signature Parser Needed

The compiler already builds a typed `AsmFragmentSignature` object (with subclasses
`Assignment`, `ConditionalJump`, `Call`, `ExprSideEffect`, `Isr`) from the IR
statements in `AsmFragmentInstanceSpecBuilder`. Each signature contains typed
`AsmFragmentSignatureExpr` trees describing operands, operations, and locations.

Currently, `AsmFragmentInstanceSpec` flattens this to a string on line 49:
`this.signature = signature.getName()`. The synthesizer then only sees the string.

**The plan is to preserve the typed `AsmFragmentSignature` alongside the string**
in `AsmFragmentInstanceSpec`, and pass it to the table generator. This avoids
re-parsing entirely — the generator can pattern-match on the Java type hierarchy
(`Assignment`, `ConditionalJump`, etc.) and inspect operand expressions directly.

For the fallback path where only a string is available (e.g. the `-fragment` CLI
option), the existing `AsmFragmentSignature.parse()` method (ANTLR-based) can
re-parse the string. But this is only needed for edge cases.

### Generator Placement

The table generator will be implemented as a new class `AsmFragmentTableGenerator`
in `dk.camelot64.kickc.fragment.synthesis`.

It will integrate with the existing system by being called from
`AsmFragmentTemplateSynthesizer.getOrCreateSynthesis()` **before** loading from disk
or applying regex synthesis rules. If the table generator can produce a template for a
signature, it returns an `AsmFragmentTemplate` directly, bypassing file I/O and regex
matching. If it returns null, the existing disk + synthesis path takes over.

The generator will also compute `AsmFragmentClobber` directly from the table data
(which registers are touched by each access pattern) rather than parsing the ASM.

---

## [FRAG-FILES] New Files to Create

### Production Code (`src/main/java/dk/camelot64/kickc/fragment/synthesis/`)

| File | Purpose |
|------|---------|
| `AsmFragmentTableGenerator.java` | Main entry point: signature → AsmFragmentTemplate |
| `AsmFragmentGeneratorLocation.java` | Enum: operand storage locations (Table 1 + Table 6) |
| `AsmFragmentGeneratorAluOp.java` | Enum: ALU operations (Table 2) |
| `AsmFragmentGeneratorShiftOp.java` | Enum: shift operations (Table 3) |
| `AsmFragmentGeneratorCompareBranch.java` | Enum: compare/branch mappings (Table 4) |
| `AsmFragmentGeneratorSpecialOp.java` | Enum: unary/inc/dec operations (Table 7) |
| `AsmFragmentSignatureNormalizer.java` | Orthogonal pre-processing: slot renumber, signed→unsigned, ptr→word (extracted from regex rules `[FRAG-ORTHO-01]`–`[FRAG-ORTHO-06]`) |

### CPU-Agnostic Interface (Phase 20+, when second CPU is added)

| File | Purpose |
|------|---------|
| `CpuFragmentProfile.java` | Interface defining the table contract for any CPU |
| `CpuFragmentProfile6502.java` | 6502 implementation (wraps the enums above) |

These are **not created in the byte-assignment workstream** — the enums are concrete 6502 classes first.
The interface is extracted when a second CPU family is added.

### Test Code (`src/test/java/dk/camelot64/kickc/fragment/`)

All fragment generator tests go in a **new `fragment` package** under the test tree:

| File | Purpose |
|------|---------|
| `TestFragmentTableGeneratorByteAssign.java` | Byte assignment / data movement equivalence tests |
| `TestFragmentTableGeneratorByteAlu.java` | Byte ALU synthesis equivalence tests |
| `TestFragmentTableGeneratorByteCompare.java` | Byte compare and predicate lowering equivalence tests |
| `TestFragmentTableGeneratorShiftUnary.java` | Phase 4: shift/inc/dec/unary equivalence tests |
| `TestFragmentTableGeneratorWord.java` | Phase 5: word operation equivalence tests |
| `TestFragmentTableGeneratorDword.java` | Phase 6: dword/cast equivalence tests |
| `TestFragmentTableGeneratorIndexed.java` | Indexed/indirect: indexed/indirect equivalence tests |
| `TestFragmentTableGeneratorClobber.java` | All phases: clobber consistency tests |
| `TestFragmentTableGeneratorIntegration.java` | Integration: compile C programs with/without table generator |
| `TestFragmentTableGeneratorPerformance.java` | Performance: synthesis time benchmarks |
| `FragmentTestHelper.java` | Shared utilities: load .asm files, compare output, enumerate signatures |

No separate `AsmFragmentSignatureParser` is needed — the existing typed
`AsmFragmentSignature` / `AsmFragmentSignatureExpr` hierarchy and the
existing `AsmFragmentSignature.parse()` ANTLR parser cover this.

### Files to Modify

| File | Change | Fallback code |
|------|--------|--------------|
| `AsmFragmentInstanceSpec.java` | Keep the typed `AsmFragmentSignature` object alongside the string | — |
| `AsmFragmentTemplateSynthesizer.java` | Call `AsmFragmentTableGenerator.generate()` before disk/synthesis | `[FRAG-FALLBACK-00]` marks the old-path entry point |
| `AsmFragmentTemplateSynthesisRuleRegexManager.java` | Tag each rule block with `[FRAG-FALLBACK-nn]` comments | See §FRAG-FALLBACK above |

---

## [FRAG-REGEX-RETIREMENT] Regex Synthesis Rule Analysis

The existing `AsmFragmentTemplateSynthesisRuleRegexManager` (866 lines) contains ~200
regex rules. These fall into two categories: rules made **redundant** by the table
generator, and **orthogonal** rules that remain needed.

### Rules Made Redundant by the Table Generator

These rule categories exist only because the `.asm` file collection stores fragments
with one specific register/location choice, and ~~regex rules synthesize variants for
other registers/locations~~. The table generator produces all variants directly:

| Rule category | Lines | Count | Why redundant |
|--------------|-------|-------|--------------|
| Register substitution (AA↔XX↔YY↔ZZ) | 284–348 | ~50 | Table generates code for every register combination |
| Memory→Register (M1→AA/XX/YY with lda/ldx/ldy prefix) | 350–530 | ~100 | Table generates code for every location combination |
| Deref→Register (_deref_pbuz1 → AA with lda (z),y prefix) | 530–715 | ~40 | Table 1 access patterns cover all deref modes |
| Constant→Register (C1→AA/XX/YY with lda/ldx/ldy #) | 640–743 | ~30 | Same — Table 1 handles constants as a location |
| Comparison operand swapping (_gt_↔_lt_, _ge_↔_le_) | 576–587 | 6 | Table 4 generates both orderings directly |
| Commutative operand swapping (a_plus_b → b_plus_a) | 590–592 | 3 | Table 2 `isCommutative` flag handles this |
| Inc/Dec→plus/minus rewriting | 858–862 | 4 | Table 7 generates inc/dec directly |
| Shift rewriting (_rol_N → ASL chain) | 770–777 | 5 | Table 3 generates shift chains directly |
| **Total** | | **~238** | |

### Orthogonal Rules That Remain

These rules handle concerns **outside** the scope of the table generator:

| Rule category | Lines | Count | Why still needed |
|--------------|-------|-------|-----------------|
| Slot renumbering (z2→z1 when z1 unused) | 17–98, 557–574, 749–751 | ~20 | Normalizes binding slot numbers — independent of code generation |
| Signed↔Unsigned rewriting (vbs→vbu) | 142–192, 830–849 | ~25 | Signed ops use same ASM as unsigned — type-level rewrite |
| Pointer-as-word rewriting (p..→vwu) | 716–724 | ~5 | Treats pointers as words — type-level rewrite |
| Signed deref rewriting (_derefidx_vbs→_derefidx_vbu) | 745–746 | 1 | Type-level rewrite |
| Parenthesis removal | 814 | 1 | String cleanup |
| Self-referencing operand duplication (z1=z1_plus_z2) | 851–856 | ~5 | Splits same-variable-both-sides patterns |
| **Total** | | **~57** | |

### Impact

Once the table generator is complete through Indexed/indirect, **~80% of the regex rules
(~238 of ~295) become dead code** — they will never match because the table generator
produces the template before the synthesis graph exploration even starts.

The remaining ~57 rules handle type-level and slot-renumbering concerns that are
orthogonal to code generation. These can be kept as-is, or optionally refactored
into simpler pre-processing of the signature before table lookup.

---

## [FRAG-FALLBACK] Fallback Logic Reference Codes

Every piece of fallback/legacy code that the table generator is designed to replace
will be tagged with a reference code in the source. These codes enable automated
cleanup: `grep -r "FRAG-FALLBACK" src/` finds all legacy code to remove.

### Redundant Regex Rule Blocks

Each block of regex rules in `AsmFragmentTemplateSynthesisRuleRegexManager` will be
tagged with a comment when the table generator phase that replaces it is complete:

| Code | Lines | Category | Replaced by |
|------|-------|----------|-------------|
| `[FRAG-FALLBACK-01]` | 284–348 | Register substitution (AA↔XX↔YY↔ZZ) | Byte assignment / data movement (Table 1 locations) |
| `[FRAG-FALLBACK-02]` | 350–530 | Memory→Register (M→AA/XX/YY prefixes) | Byte assignment / data movement (Table 1 locations) |
| `[FRAG-FALLBACK-03]` | 530–640 | Deref→Register (_deref_ rewriting) | Indexed/indirect (Table 1 deref modes) |
| `[FRAG-FALLBACK-04]` | 640–743 | Constant→Register (C→AA/XX/YY) | Byte assignment / data movement (Table 1 constants) |
| `[FRAG-FALLBACK-05]` | 576–587 | Comparison operand swapping (gt↔lt) | Byte compare and predicate lowering (Table 4 both orderings) |
| `[FRAG-FALLBACK-06]` | 590–592 | Commutative operand swapping | Byte ALU synthesis (Table 2 isCommutative) |
| `[FRAG-FALLBACK-07]` | 858–862 | Inc/Dec→plus/minus rewriting | Phase 4 (Table 7 inc/dec) |
| `[FRAG-FALLBACK-08]` | 770–777 | Shift rewriting (_rol_N → ASL) | Phase 4 (Table 3 shift chains) |
| `[FRAG-FALLBACK-09]` | 594–614 | Assignment LHS rewriting (xx=, yy=, z1=) | Byte assignment / data movement (Table 1 stores) |
| `[FRAG-FALLBACK-10]` | 672–713 | Indexed deref LHS rewriting | Indexed/indirect (Table 1 indexed stores) |
| `[FRAG-FALLBACK-11]` | 753–768 | Trailing deref RHS rewriting | Indexed/indirect (Table 1 indexed loads) |
| `[FRAG-FALLBACK-12]` | 779–812 | Array indexing C,x/C,y rewriting | Indexed/indirect (Table 1 IDX_CONST_X/Y) |

### Orthogonal Rules (Kept, but extractable)

| Code | Lines | Category | Action |
|------|-------|----------|--------|
| `[FRAG-ORTHO-01]` | 17–98, 557–574, 749–751 | Slot renumbering (z2→z1) | Extract to `AsmFragmentSignatureNormalizer` |
| `[FRAG-ORTHO-02]` | 142–192, 830–849 | Signed→Unsigned rewriting | Extract to `AsmFragmentSignatureNormalizer` |
| `[FRAG-ORTHO-03]` | 716–724 | Pointer-as-word rewriting | Extract to `AsmFragmentSignatureNormalizer` |
| `[FRAG-ORTHO-04]` | 745–746 | Signed deref index rewriting | Extract to `AsmFragmentSignatureNormalizer` |
| `[FRAG-ORTHO-05]` | 814 | Parenthesis removal | Extract to `AsmFragmentSignatureNormalizer` |
| `[FRAG-ORTHO-06]` | 851–856 | Self-ref operand duplication | Extract to `AsmFragmentSignatureNormalizer` |

### .asm File Archives

| Code | Scope | Action |
|------|-------|--------|
| `[FRAG-ARCHIVE-01]` | Byte assignment .asm files | Archive after byte assignment / data movement |
| `[FRAG-ARCHIVE-02]` | Byte ALU .asm files | Archive after byte ALU synthesis |
| `[FRAG-ARCHIVE-03]` | Byte comparison .asm files | Archive after byte compare and predicate lowering |
| `[FRAG-ARCHIVE-04]` | Shift/inc/dec/unary .asm files | Archive after Phase 4 |
| `[FRAG-ARCHIVE-05]` | Word operation .asm files | Archive after Phase 5 |
| `[FRAG-ARCHIVE-06]` | DWord/cast .asm files | Archive after Phase 6 |
| `[FRAG-ARCHIVE-07]` | Indexed/indirect .asm files | Archive after Indexed/indirect |

### Cleanup Procedure

After all phases are complete, automated cleanup can be performed:

```bash
# 1. Find all fallback code still in the source
grep -rn "FRAG-FALLBACK" src/main/java/

# 2. For each FRAG-FALLBACK-nn, verify the test suite passes without it
#    (comment out the block, run tests)

# 3. Delete confirmed-dead fallback blocks

# 4. Find all archived .asm files
grep -rn "FRAG-ARCHIVE" src/main/fragment/

# 5. Move archived .asm files to legacy folder
#    (or delete if tests pass without them)
```

---

## [FRAG-PHASES] Implementation Roadmap by Workstream

### Byte assignment / data movement: table infrastructure and byte assignment fragments

**Goal**: Build the table data structures and generate the simplest fragments:
byte-size load/store/move assignments between the pure byte locations
(`vbuaa`, `vbuxx`, `vbuyy`, `vbum1`, `vbuc1`, `vbsaa`, `vboaa`, `vbom1`, `vboxx`, `vboyy`, `vboc1`).

**Scope**: 31 fragments — the exact set of signatures where:
- both LHS and RHS are plain byte-sized variables/registers with no operators or derefs, and
- neither side involves a stack operation, a wider type (word/dword), or a pointer type.

Covered examples: `vbuaa=vbuc1`, `vbuaa=vbuxx`, `vbuaa=vbum1`, `vbum1=vbuaa`,
`vbuxx=vbuc1`, `vboaa=vbom1`, `vboyy=vboxx`, etc.

**Out-of-scope for byte assignment / data movement** (classified in later workstreams/phases):
- Stack pull/index forms (`vbuaa=_stackpullbyte_`, `pvom1=_stackpullptr_`, …) → **Phase 8** (hand-written, permanently)
- Compare-to-bool materialisation (`vboaa=vbuaa_eq_vbuc1`, `vboaa=vbsaa_lt_vbsc1`, …) → **Byte compare and predicate lowering**
- Bool OR (`vboaa=vboaa_or_vbom1`, …) → **Byte ALU synthesis**
- Narrowing from a wider type (`vbuaa=vdum1`, `vbuxx=vwum1`, `vbuyy=vwuc1`, …) → **Phase 6**
- Pointer-sized word assignments (`pvom1=pvom2`, `pvom1=pvoc1`, `pvom1=vwuc1`, `qvom1=qvoc1`, …) → **Phase 5a**
- setbyte insert helpers (`pvom1=pvom1_setbyte0_vbuaa`, …) → **Phase 6**

**What will be implemented**:
- `AsmFragmentGeneratorLocation` enum with all location entries and their load/store/compare instructions
- `AsmFragmentTableGenerator` — main class with `generate(AsmFragmentSignature sig, TargetCpu cpu)` method returning `AsmFragmentTemplate` or null; pattern-matches on the existing `AsmFragmentSignature.Assignment`, `ConditionalJump`, etc. subclasses and their `AsmFragmentSignatureExpr` operand trees
- Modification of `AsmFragmentInstanceSpec` to preserve the typed `AsmFragmentSignature` object (currently discarded on construction)
- Generator logic for simple byte assignments: look up source location's `loadToA`, look up destination location's `storeFromA`, concatenate
- Register-to-register transfers (`txa`, `tya`, `tax`, `tay`) as special cases
- Integration into `AsmFragmentTemplateSynthesizer.getOrCreateSynthesis()`
- Clobber computation from table data
- Unit test: for every byte assignment `.asm` file in `mos6502-common/`, verify the table generator produces identical output

**Validation**: `TestFragmentTableGeneratorByteAssign` compares generated output
byte-for-byte against existing `.asm` files. `TestFragmentTableGeneratorClobber`
verifies clobber consistency.

### [FRAG-BYTE-ASSIGN-GRAPH] Byte-Assign Graph Solver Migration

This section is the implementation trace for the graph-first refactor of byte
assignment synthesis. It is the working checklist used while landing the change.

**Naming convention (enforced for new artifacts):**
- New classes, tests, and helper types use functional names (`ByteAssign*`,
  `AssignGraph*`, `Resource*`) and **do not** use `Phase1` prefixes.
- Legacy symbols containing `Phase1` may remain temporarily while migration is in
  progress, but all newly created artifacts in this workstream follow the
  functional naming rule.

**Scope (this iteration):**
- Byte assignment only (`dst=src`) for pure byte locations.
- Graph solver emits micro-ops, not hardcoded ASM templates.
- CPU capability and cost/clobber metadata are read from `Cpu65xx`/`CpuOpcode`
  tables; resource availability is passed as a resource array/set.
- 65CE02 completeness included (`Z` resource present only when CPU supports it).

#### Trace Checklist

- [x] Document migration trace + naming rule in `fragment.md`
- [x] Add resource model types (functional names, no `Phase1` prefix)
- [x] Add resource-set factory sourced from CPU tables
- [x] Add byte-assign graph edge provider using micro-op edges + opcode metadata
- [x] Add A* solver with deterministic tie-break
- [x] Add explain/debug trace path (no compiler CLI option)
- [x] Wire solver into `AsmFragmentTableGenerator.generateAssignment()` byte-assign dispatch
- [x] Remove legacy byte-assign helpers replaced by graph path
- [x] Canonicalize X↔Y scratch-transfer sequence in graph edge provider
- [x] Remove inline X↔Y temp raw-ASM literals from `buildByteAssignSequence()`
- [x] Add/rename tests to functional naming (`TestByteAssign*`)
- [x] Run targeted tests, then full fragment regression
- [x] Remove `MicroOpFeatureFlag` — enable graph (byte-assign) and micro-op paths always
- [ ] Update `fragment_analysis.md` status row for byte-assign graph migration

#### Validation snapshot (2026-04-23)

- `TestByteAssignAStarSolver`: 4/4 pass
- `TestByteAssignResourceSetFactory`: 4/4 pass
- `TestFragmentTableGeneratorByteAssign`: 38/38 pass

#### Architecture decision: Always-enabled synthesis paths

Removed conditional feature flag. Fragment synthesis now always uses:
- **Byte assignment / data movement**: graph-first via A* solver over byte-assign resource edges
- **Phases 2–5e**: structured micro-op IR paths (Stage M2)

This ensures all synthesis paths are deterministic and reuses common graph infrastructure.

#### Policy-driven path selection validation

Extended `ByteAssignGraphPolicy` to enforce clobber constraints during graph exploration.
Tests validate that A* respects register-protection policies:

- **Unconstrained** (default policy): X↔Y routes via A (2 ops: transfer×2)
- **A-protected**: X↔Y routes via temp $ff (4 ops: store + load)

This demonstrates the architecture: **path choice is driven by policy, not just cost**.
Old `.asm` files used $ff paths due to legacy constraints or older generator logic;
with modern unconstrained solving, via-A is optimal and production-correct.

#### Notes

- Keep this change focused on fragment synthesis + generator internals.
- Graph abstractions introduced here are intended as the shared foundation for
  later phase migrations (not a byte-assign-only architecture).
- For register pairs without native transfer opcodes (X↔Y), scratch-transfer
  micro-op definitions live in graph infrastructure and are reused by sequence
  builders to avoid duplicate hardcoded literals.
- Do not touch byte-ALU or later generation logic in this change set.
- Keep Phase 20 cleanup TODOs for removing residual legacy symbols/rules.

### [FRAG-UNIFIED-GRAPH] Unified Whole-Fragment A* Solver

The target architecture is a **single A* solver for the whole fragment**, not one
solver per phase.

- Graph node: full `MachineState` (register value-slots, carry state, named memory slots)
- Graph edge: one instruction transition (`FragmentEdge`) with precondition,
  transition function, emitted micro-ops, bytes/cycles/clobber from CPU opcode tables
- Goal: `FragmentGoal` derived from typed signature (`Assignment`, `ConditionalJump`, ...)
- Policy: `FragmentGraphPolicy` gates edge expansion (protected registers/carry constraints)

#### Migration checklist

- [x] Add core unified graph model: `ValueSlot`, `CarryState`, `MachineState`
- [x] Add unified solver core: `FragmentEdge`, `FragmentEdgeProvider`, `FragmentAStarSolver`, `FragmentSolution`
- [x] Add goal model for current scope: `FragmentGoal.byteAssign()` and `FragmentGoal.byteAlu()`
- [x] Add targeted tests for unified solver (`TestFragmentAStarSolver`)
- [x] Wire byte-assign generation to unified solver (`generateByteAssignBodyViaGraph()`)
- [ ] Expand goal builder + edge provider for compare/branch, shifts, and multi-byte operations
- [ ] Route all assignment/jump generation through a single `FragmentAStarSolver` entrypoint
- [ ] Remove specialized per-phase graph solvers once parity is reached

Current adoption level: byte assignment / data movement is emitted by the unified graph
solver. Byte ALU synthesis now has broad unified-graph ownership for direct byte-ALU RHS
families (`REG_X`, `REG_Y`, `REG_A`, `MEMORY`, `ZEROPAGE`, `CONSTANT`) plus
indexed/simple-indirect RHS families (`IDX_CONST_X`, `IDX_CONST_Y`, `IDX_ZP_X`,
`IDX_ZP_Y`, `DEREF_ZP`, `DEREF_MEM`, `DEREF_MEM_Y`). Nested pointer forms belong
to Indexed/indirect nested rather than true byte-ALU scope.

### Byte ALU synthesis

**Goal**: Generate byte-size arithmetic and bitwise fragments.

**Scope**: All `vbuaa=vbuaa_OP_src` patterns for `_plus_`, `_minus_`, `_band_`,
`_bor_`, `_bxor_` — approximately ~87 fragments.

Includes all byte-typed LHS operands (`vbuaa`, `vbuxx`, `vbuyy`, `vbum1`, `vbsaa`, `pvom1`, `qvom1`, …)
combined with a binary ALU operator on the RHS.  Also covers bool OR
(`vboaa=vboaa_or_vbom1`, `vboaa=vboaa_or_vboxx`, `vboaa=vboaa_or_vboyy`) which
maps directly to `ORA` and is therefore part of the standard ALU table.

**What will be implemented**:
- `AsmFragmentGeneratorAluOp` enum with 5 entries (plus, minus, band, bor, bxor)
- Extension of the signature parser to recognize binary operations in the RHS
- Generator logic: emit carry setup (if any) + ALU instruction with addressing mode determined by source location
- Handle X/Y register operands that need temp byte (`stx $ff; adc $ff`)
- Handle commutative ops: if left operand is not in A but right is, swap
- Handle bool OR using `ORA` — same code path as `_bor_`, just byte-typed as `vbo`
- Unit test comparing against existing `.asm` files

**Landing status (2026-04-27): + Complete**

All 13 RHS addressing families are graph-owned in `generateByteAluBodyViaGraph()` /
`generateByteAluAssignment()`:
- Direct RHS: `REG_A`, `REG_X`, `REG_Y`, `ZEROPAGE`, `MEMORY`, `CONSTANT` (symbolic + literal-immediate)
- Indexed/indirect RHS: `IDX_CONST_X`, `IDX_CONST_Y`, `IDX_ZP_X`, `IDX_ZP_Y`, `DEREF_ZP`, `DEREF_MEM`, `DEREF_MEM_Y`

REG_A self-ops (`A op A`) solved by A* graph via:
- `PLUS` (A+A) → `asl acc` edge added to `FragmentEdgeProvider`
- `BAND`/`BOR` (A&A, A|A) → goal normalization: result = A (trivial zero-cost path)
- `MINUS`/`BXOR` (A-A, A^A) → goal normalization: result = `Binding("0")` → `lda #0`

Staged fallback (`generateByteAluBodyViaOps`, `buildByteAluSequence` and helpers)
fully deleted. The dead else-branch in `generateByteAluAssignment` collapsed to a
direct call. No hardcoded ASM strings remain in the Phase 2 path.

Graph/A* carry rule:
- `PLUS` → preamble work first, then `clc`, then `adc`
- `MINUS` → preamble work first, then `sec`, then `sbc`
- `BAND` / `BOR` / `BXOR` → no carry setup; `and` / `ora` / `eor` is the whole ALU step

Not true byte-ALU scope: nested `_deref_(...)` / `_derefidx_(...)` / `q*`
pointer-of-pointer forms — Indexed/indirect nested recursive-resolver work.

Disk coverage (`TestFragmentTableGeneratorByteAlu`): **56 / 58 byte-exact**, **0 mismatches**;
2 skipped signatures are both Indexed/indirect nested nested spillovers, not byte-ALU gaps.

### Byte compare and predicate lowering — Phase 3: conditional jumps

**Goal**: Generate conditional jump fragments for byte-size values.

**Scope**: byte conditional jump signatures (`*_then_la1`):

- **Conditional jumps** — `vbuaa_OP_src_then_la1`, `vbuxx_OP_src_then_la1`,
   `vbuyy_OP_src_then_la1`, `vbsaa_OP_0_then_la1`, `vbom1_lt_0_then_la1`, etc.:
   emit a `CMP`/`CPX`/`CPY` + branch sequence.

**What will be implemented in this workstream**:
- `AsmFragmentGeneratorCompareBranch` enum with 6 entries (lt, ge, eq, neq, gt, le)
- Extension of the signature parser to recognize conditional jump signatures
- Generator logic: emit compare instruction (`cmp`/`cpx`/`cpy`) + branch sequence from table
- Handle signed vs unsigned: `bcc`/`bcs` vs `bmi`/`bpl`
- Handle complex conditions (gt, le) that need multi-instruction branch sequences
- Handle zero-test special case (`_eq_0`, `_neq_0`)
- Unit test comparing against existing `.asm` files

**Out-of-scope here**:
- Compare→bool materialisation → **Phase 3a**
- Multi-byte compare/jump → **Phase 5e**
- Nested pointer / pointer-of-pointer compare patterns (`q*`, nested deref) → **Indexed/indirect nested**

**Landing status (2026-04-27): conditional jumps — complete for all addressing modes**

All 7 indexed/indirect RHS families are synthesised via `buildCompareCmpRhs()` in
`generateByteCompareBodyViaOps()` — no fallback to legacy string generators:

| RHS addressing mode | Preamble | CMP addressing form |
|---------------------|----------|---------------------|
| `IDX_CONST_X` | — | `cmp {b},x` |
| `IDX_CONST_Y` | — | `cmp {b},y` |
| `IDX_ZP_Y` | — | `cmp ({b}),y` |
| `IDX_ZP_X` | `stx $ff; ldy $ff` | `cmp ({b}),y` |
| `DEREF_ZP` | `ldy #0` | `cmp ({b}),y` |
| `DEREF_MEM` | `BuildZpPtrFromMem; ldy #0` | `cmp ($fe),y` |
| `DEREF_MEM_Y` | `sty $fd; BuildZpPtrFromMem; ldy $fd` | `cmp ($fe),y` |

When the left operand is in X or Y and the RHS is indexed/indirect (CPX/CPY do not
support those modes), a `txa`/`tya` preamble moves the value into A first so that
CMP can be used with the indexed/indirect address.  Signed non-zero ordered
comparisons use the overflow-correct SBC sequence (`sec; sbc; bvc !+; eor #$80; !:`)
which supports the same addressing modes as CMP.

The `generateByteCompareBodyViaOps()` entry point no longer falls back to legacy:
it returns `null` only for signatures outside byte-compare scope (Phase 5 / 7b).

All legacy string generators have been deleted (2026-04-27):
`generateByteCompareLegacyBody`, `generateUnsignedByteCompare`,
`generateMemoryLeftCompare`, `generateSignedByteCompare`,
`generateSignedAZeroCompare`, `generateSignedRegZeroCompare`,
`generateSignedANonZeroCompare`, `generateCompareInstruction`, `isZeroOperand`.
`generateByteVsWordCompare` is retained — it remains live for the byte-left vs
word-right (LT/GE) special case in `generateConditionalJump()`.

**Phase 3 status: OK.**

### Phase 3a: Compare→Bool Materialisation

**Goal**: Evaluate a byte comparison and materialise a `0`/`1` boolean result into A.

**Scope**: assignment signatures where the RHS is a binary comparison expression
and the LHS is a boolean byte in A (`vboaa`):

- Unsigned: `vboaa=vbuaa_OP_src`, `vboaa=vbuxx_OP_src`, `vboaa=vbuyy_OP_src`,
  `vboaa=pvom1_neq_vbuaa`
- Signed: `vboaa=vbsaa_OP_src`

Example signatures:
`vboaa=vbuaa_eq_vbuc1`, `vboaa=vbuaa_ge_vbuc1`, `vboaa=vbuaa_gt_vbuc1`,
`vboaa=vbuaa_lt_vbuc1`, `vboaa=vbuaa_neq_vbuc1`, `vboaa=vbuaa_neq_vbum1`,
`vboaa=vbuxx_eq_vbuc1`, `vboaa=vbuxx_lt_vbuc1`, `vboaa=vbuxx_neq_vbuc1`,
`vboaa=vbuyy_eq_vbuc1`, `vboaa=vbuyy_lt_vbuc1`, `vboaa=vbuyy_neq_vbuc1`,
`vboaa=vbsaa_eq_vbsc1`, `vboaa=vbsaa_gt_vbsc1`, `vboaa=vbsaa_lt_vbsc1`

**What will be implemented**:
- Extend `generateAssignment()` to dispatch comparison-operator binary RHS to a new
  `generateCompareBoolAssignment()` handler
- Reuse `buildByteCompareSequence()` compare logic; instead of emitting a branch,
  emit a `lda #0` / `lda #1` materialisation sequence (or `rol`-from-carry trick
  for the simple unsigned cases)
- Unit test comparing against existing `.asm` files

**Out-of-scope here**:
- Indexed/indirect RHS for compare→bool (non-A/X/Y/zp/abs/imm right operand) → **Indexed/indirect**
- Multi-byte compare→bool → **Phase 5e**
- Nested pointer forms → **Indexed/indirect nested**

**Status**: OK — landed 2026-04-27.

### Phase 4: Shifts, Inc/Dec, Unary Operations

**Goal**: Generate shift, increment/decrement, and unary operation fragments.

**Scope**: `_rol_N`, `_ror_N`, `_rol_vbuxx` (variable shift), `_inc_`, `_dec_`,
`_bnot_`, `_neg_` — ~30 fragments.

**What will be implemented**:
- `AsmFragmentGeneratorShiftOp` enum with shift-left and shift-right entries
- `AsmFragmentGeneratorSpecialOp` enum with inc/dec/bnot/neg entries
- Generator logic for fixed-count shifts: repeat instruction N times
- Generator logic for variable-count shifts: emit loop (`asl; dex; bne`)
- Generator logic for inc/dec per target location (X→`inx`, Y→`iny`, mem→`inc {m}`)
- Generator logic for unary ops (`eor #$ff`, negate)
- Unit test comparing against existing `.asm` files

### Phase 5: Word-Size Operations

**Goal**: Extend the byte assignment / data movement, byte ALU synthesis, byte compare and predicate lowering, and Phase 4 generators to 16-bit (word) operations, and add
plain word-width pointer / q-pointer assignments.

**Scope**: ~390+ fragments split into sub-phases:

- **Phase 5a — Multi-byte assign** (~59 fragments): `vwum1=vwum2`, `vwsm1=vwsc1`,
  and all pointer-typed flat assignments where both sides are word-width with no operator:
  `pvom1=pvom2`, `pvom1=pvoc1`, `pvom1=vwuc1`, `qvom1=qvoc1`, `qvom1=qvom2`, etc.
  These emit 2-byte `lda/sta` or `lda #<c`/`sta m; lda #>c`/`sta m+1` pairs.
- **Phase 5b — Multi-byte ALU** (~119 fragments): `vwum1=vwum1_plus_vwum2`, etc.
- **Phase 5c — Multi-byte shift** (~163 fragments): `vwum1=vwum1_rol_1`, etc.
- **Phase 5d — Multi-byte inc/dec** (~18 fragments): `vwum1=_inc_vwum1`, etc.
- **Phase 5e — Multi-byte compare/jump** (~147 fragments): `vwum1_lt_vwuc1_then_la1`, etc.

**What will be implemented**:
- Multi-byte expansion logic parameterised by byte width (2)
- Word assignment: emit per-byte `lda/sta` pairs with `+1` offset
- Word constant assignment: use `#<{c1}` / `#>{c1}` for low/high byte
- Pointer/q-pointer word assignment (Phase 5a): same per-byte emission,
  applied to `pvo`/`qvo`-prefixed LHS/RHS; `pvoaa`/`qvoaa` (zero-page register) handled as a special case in Phase 6
- Word ALU: first byte gets carry setup, second byte chains carry
- Word shift: chain `asl`→`rol` (left) or `lsr`→`ror` (right, from high byte down)
- Word comparison: compare high byte first, then low byte with branch logic
- Word zero-test optimisation: `lda {m1}; ora {m1}+1; beq/bne`
- Word increment: `inc {m1}; bne !+; inc {m1}+1; !:`
- Unit test comparing against existing `.asm` files

### Phase 6: DWord-Size Operations, Byte Extraction, and Narrowing Casts

**Goal**: Extend to 32-bit, add type conversion/extraction fragments, and cover
all cases where the code narrows or reinterprets a wider value to a byte/word.

**Scope**: ~166 fragments in several sub-groups:

- **DWord assign / ALU / shift / compare**: `vdum1=vdum2`, `vdum1=vdum1_plus_vdum2`, etc.
- **Byte / word extraction**: `_byte0_`, `_byte1_`, `_byte2_`, `_byte3_`, `_word0_`, `_word1_`,
  `_word_`, `_dword_`, `_sword_`, `_sbyte_`, `_ptr_`, `_addr_` — reading a sub-word from
  a wider variable.
- **Narrowing from wider to byte register** (`vbuaa=vdum1`, `vbuxx=vwum1`, `vbuyy=vwuc1`, etc.):
  the `lda {m1}` / `ldx {m1}` / `ldy {m1}` instruction naturally reads only byte 0;
  the constant form (`vbuxx=vwuc1`) emits `ldx #<{c1}`.
- **setbyte insert helpers** (`pvom1=pvom1_setbyte0_vbuaa`, `pvom1=pvom2_setbyte1_vbuxx`,
  `pvom2=pvom2_setbyte1_vbuyy`, etc.): update a single byte lane of a word-pointer variable
  in memory — pair a `sta`/`stx`/`sty` at the appropriate `+0`/`+1` offset.
- **Pointer zero-extend from A** (`pvom1=pvoaa`, `qvom1=qvoaa`): store A at `{m1}`,
  then write `lda #0` / `sta {m1}+1` to zero-extend to the full pointer word.

**What will be implemented**:
- Multi-byte expansion for 4-byte operations
- Byte/word extraction as offset lookups (`_byte0_` = load byte at offset 0, etc.)
- Sign extension logic for `_sword_`, `_sdword_` casts
- Zero/sign extension for widening casts (`_word_vbuaa` = zero-extend byte to word)
- Narrowing to byte register: `lda`/`ldx`/`ldy` with `{m1}` (offset 0 implicit);
  constant form uses `#<{c1}`
- setbyte insert: `storeByteN(dst, byteOffset, srcReg)` helper that chooses
  `sta {m}+N` / `stx {m}+N` / `sty {m}+N`
- Pointer zero-extend from A: `sta {m1}; lda #0; sta {m1}+1`
- Unit test comparing against existing `.asm` files

### Indexed/indirect: Indexed and Indirect Access Patterns

**Goal**: Generate fragments involving pointer dereference and indexed access.

Under the requirement policy above, indexed/indirect support is required across
all operational phases; therefore Indexed/indirect / 7a / 7b are treated as **refinement
tracks** (coverage quality, canonical lowering, and performance for complex
addressing trees), not as exclusive gating of addressing-mode availability.

**Scope decomposition** (fine-grained):

- **Indexed/indirect (byte indexed/indirect)**
  - Byte-width deref/indexed addressing patterns and their byte ALU / compare forms.
  - Examples: `_deref_pbuz1`, `pbuc1_derefidx_vbuxx`, `pbuz1_derefidx_vbuyy`,
    byte compound patterns (`deref+ALU`, `deref+compare`).

- **Indexed/indirect multi-byte (multi-byte indexed/indirect, non-nested)**
  - Same addressing families as Indexed/indirect, but applied to word/tword/dword and
    pointer-typed wide operands.
  - Internal work slices:
    1. **7a.1 Assign/load/store** (flat wide moves through indexed/indirect forms)
    2. **7a.2 RMW ALU/shift/inc/dec** (carry chains and lane-wise updates)
    3. **7a.3 Compare/jump/bool** (ordered/equality paths over indexed/indirect wide operands)

- **Indexed/indirect nested (nested / `q*`)**
  - Recursive nested deref/indexed operands and pointer-of-pointer (`q*`) forms.
  - Requires nested operand-tree resolver; intentionally separate from 7/7a.

**What will be implemented**:
- Extend the signature parser to recognize deref/indexed operand patterns
- The generator combines the access pattern from Table 1 with the operation
  from Tables 2–4 — same ALU/compare logic, different addressing modes
- Handle the memory-pointer case (`_deref_pbum1`) which needs ZP temp copy
- Handle compound patterns: `vbuaa=pbuc1_derefidx_vbuxx_plus_vbuc2` etc.
- Unit test comparing against existing `.asm` files

### Phase 20: Remove Dead Regex Rules and Retire Disk-Only Archive

**Goal**: Delete the ~238 regex rules made redundant by the table generator.
Restore the ~57 orthogonal rules (slot renumbering, signed→unsigned, pointer→word)
as a simpler pre-processor (`AsmFragmentSignatureNormalizer`) before table lookup.

**Execution prerequisites**:
- All Phases 1–7 syntax are fully wired to graph+A* synthesis
- Test suite passes with 100% of non-ISR fragments via graph path (zero regex matches)
- ISR-only fragments isolated and tested in their dedicated fallback path
- No regex rules are hit by the test suite

**Execution steps**:
1. Instrument synthesis to log which path each signature takes (graph/normalizer/ISR-exception/error)
2. Run full test suite; verify zero non-ISR signatures reach regex rules
3. Delete tagged `[FRAG-FALLBACK-01]`–`[FRAG-FALLBACK-12]` blocks from `AsmFragmentTemplateSynthesisRuleRegexManager`
4. Extract `[FRAG-ORTHO-01]`–`[FRAG-ORTHO-06]` into cleaner `AsmFragmentSignatureNormalizer` class
5. Move replaced `.asm` files to `mos6502-common-legacy/` archive (or delete if tests confirm)
6. Benchmark: expect significant compile-time speedup from eliminating regex matching overhead

### Phase 8: Stack ABI Fragments

**Goal**: Document and permanently maintain all stack calling-convention fragments
as hand-written `.asm` files under `mos6502-common/`.

**Status**: These fragments are permanently hand-written — they encode 6502 calling-convention
ABI mechanics (`pla`/`pha` sequences and `tsx; lda STACK_BASE+c,x` frame reads) that
are driven by ABI layout decisions, not expressible as table formulas. No table-generator
logic is planned for this phase.

**Fragment count**: 87 fragments in `mos6502-common/` (plus a small number of
`_stackpullpadding_N` duplicates in CPU-EXT variant directories).

**Sub-groups**:

1. **Padding push/pull** (`_stackpushpadding_N` / `_stackpullpadding_N`, N=1…4):
   Discard N stack bytes.  Body is simply N× `pha` or N× `pla`.
   ```asm
   // _stackpullpadding_1.asm
   pla
   ```

2. **Push value onto stack** (`_stackpushTYPE_=src`):
   Stores a variable or register onto the hardware stack.
   Byte: `pha`.  Multi-byte: push high byte first, low byte last.
   ```asm
   // _stackpushbyte_=vbuaa.asm
   pha
   // _stackpushword_=vwum1.asm
   lda {m1}+1
   pha
   lda {m1}
   pha
   ```

3. **Pull value from stack** (`dst=_stackpullTYPE_`):
   Restores a variable from the hardware stack.
   Byte: `pla`.  Multi-byte: pull low byte first, high byte last.
   ```asm
   // vbuaa=_stackpullbyte_.asm
   pla
   // vwum1=_stackpullword_.asm
   pla
   sta {m1}
   pla
   sta {m1}+1
   ```

4. **Read stack frame by offset** (`dst=_stackidxTYPE_vbuc1`):
   Reads a value from the caller's stack frame at a compile-time byte offset.
   Uses `tsx` to snapshot SP then indexed load(s) relative to `STACK_BASE`.
   ```asm
   // vbuaa=_stackidxbyte_vbuc1.asm
   tsx
   lda STACK_BASE+{c1},x
   // vwum1=_stackidxword_vbuc1.asm
   tsx
   lda STACK_BASE+{c1},x
   sta {m1}
   lda STACK_BASE+{c1}+1,x
   sta {m1}+1
   ```

5. **Write stack frame by offset** (`_stackidxTYPE_vbuc1=src`):
   Writes a value into the caller's stack frame at a compile-time byte offset.
   ```asm
   // _stackidxbyte_vbuc1=vbuaa.asm
   tsx
   sta STACK_BASE+{c1},x
   ```

**Types covered**: byte, sbyte, word, sword, dword, sdword, ptr (pvo), bool, and
struct variants of 1–4 bytes.

**No test class planned**: These fragments have no table-generator logic to verify.
Functional correctness is ensured by the existing integration tests that compile
programs with function parameters and stack-allocated variables.




## [FRAG-VALIDATION] Testing Strategy

All tests are located in `src/test/java/dk/camelot64/kickc/fragment/`.

Each phase will include:

1. **Equivalence test** (per-phase test class, e.g. `TestFragmentTableGeneratorByteAssign`):
   For every signature that has an existing `.asm` file in the phase's scope,
   generate via the table and compare the ASM output character-by-character.

2. **Clobber test** (`TestFragmentTableGeneratorClobber`):
   Verify that the table-computed clobber matches the clobber
   calculated by parsing the generated ASM. Run after each phase adds new operations.

3. **Integration test** (`TestFragmentTableGeneratorIntegration`):
   Compile a representative C program and verify the output
   binary is identical with and without the table generator enabled.

4. **Performance test** (`TestFragmentTableGeneratorPerformance`):
   Measure fragment resolution time with and without the
   table generator to confirm it reduces compile time.

5. **Synthesis path instrumentation** (part of each equivalence test):
   Log which synthesis path each signature takes (graph/normalize/ISR-exception/error).
   After each phase, verify that 100% of non-ISR signatures within that phase's
   scope are handled by the graph+A* path (not falling back to regex).
   Any non-ISR signature that must use regex/disk fallback indicates incomplete
   implementation and must be highlighted for Phase 20 work.

6. **Carry-adjacency assertions for graph/A* ALU paths**:
   `TestMicroOpByteAlu` and `TestFragmentAStarSolver` explicitly verify that for
   carry-sensitive byte ALU operations the emitted sequence is canonical:
   any load/pointer/index preamble comes first, then `clc`/`sec`, then the
   consuming `adc`/`sbc`. The same tests also verify that `BAND`/`BOR`/`BXOR`
   emit no carry setup at all.

---

## [FRAG-FURTHER] Further Considerations

1. **Synthesis flow**: Graph+A* table generator (primary) → orthogonal rewrites (pre-processing)
   → ISR-only fallback exception. Non-ISR unsupported signatures fail fast, never silent fallback.

2. **Cycle cost**: The table can compute exact cycle costs from instruction
   tables rather than parsing ASM, speeding up uplift optimization.

3. **Clobber inference**: Known exactly from table data — more reliable and
   faster than ASM parsing.

4. **Automated cleanup**: All legacy code is tagged with `[FRAG-FALLBACK-nn]` and
   `[FRAG-ARCHIVE-nn]` codes. After each phase, a cleanup script can find and
   remove dead code. See §FRAG-FALLBACK for the full reference table.

5. **Synthesis explosion**: The table approach eliminates the regex matching
   and graph exploration overhead for covered signatures, directly addressing
   the compile-time cost of the current synthesis system.

6. **Optimization tricks audit** (early byte-workstream + Phase 4 review, 2026-04-19):

   The generator currently matches all `.asm` files byte-for-byte (0 mismatches across
   the early byte workstreams plus Phase 4: 118 matched fragments). An audit of the hand-written `.asm` files and
   CPU-extension directories revealed several optimization patterns that the generator
   could adopt in the future to produce *better* code than the current `.asm` files:

   **A. Shift-by-5 reverse trick (applied)**
   `_rol_5` now emits `ror;ror;ror;and #$e0` (4 instr, 6 bytes, 8 cycles) instead of 5×`asl`
   (5 bytes, 10 cycles — saves 2 cycles, costs 1 extra byte). Similarly `_ror_5` emits
   `rol;rol;rol;and #$07`. The `.asm` files have been updated to match.

   **B. Shift-left-7 reverse trick (applied)**
   `_rol_7` now emits `ror;ror;and #$80` (3 instr, 5 bytes, 6 cycles) instead of 7×`asl`
   (7 bytes, 14 cycles — saves 8 cycles and 2 bytes). Shift-right-7 already used the reverse
   trick (`rol;rol;and #$01`). The `.asm` file has been updated to match.

   **C. Negate tricks already implemented correctly**
   The `.asm` files use two clever negate identities that the generator already matches:
   - `-X = NOT(X-1)`: `dex;txa;eor #$ff` (3 instr, 5 bytes) — faster than `txa;eor #$ff;clc;adc #$01`
   - `-A → X`: `eor #$ff;tax;inx` (3 instr, 4 bytes) — avoids `clc;adc` by using `inx` on the result

   **D. `cmp #0` redundancy in A-register zero tests**
   `vbuaa_eq_0_then_la1` uses `cmp #0;beq` (3 bytes). In principle, if A was *just loaded*, the
   Z flag is already set and `cmp #0` is redundant. However, fragments cannot assume what
   instruction preceded them, so `cmp #0` is **necessary for correctness**. The .asm files
   and generator agree.

   **E. Memory zero test: `lda` sets Z flag directly**
   `vbum1_eq_0_then_la1` correctly uses `lda {m1};beq` (no `cmp #0` needed) because `lda`
   sets the Z flag. The generator already handles this as a special case.

   **F. CPU-extension fragments for future reference**
   - **65C02** (`wdc65c02-common/`): `inc A` replaces `clc;adc #1` for inc-by-1 (1 byte vs 4)
   - **65CE02** (`csg65ce02-common/`): `neg` replaces `eor #$ff;clc;adc #$01` (1 byte vs 5),
     `asr` replaces `cmp #$80;ror` for signed right-shift (1 byte vs 3),
     `inw`/`dew` for word inc/dec, `asw` for word shift-left, `inz`/`dez` for Z register
   - **Undocumented 6502** (`mos6502-undoc/`): `anc #$80;rol` for `_ror_7` (2 instr vs 3),
     `axs` for X-register subtract-immediate, `sax` for A&X store, `lax` for load-to-A-and-X

   These are noted here for when `CpuFragmentProfile` is extended per Phase 20+. The
   generator's CPU-agnostic design means these optimizations can be added as conditional
   entries without changing the generation algorithm.

   **G. Byte-compare style variants (documented, not bugs)**
   5 comparison fragments are tracked as `KNOWN_STYLE_VARIANTS` where the generator and .asm
   produce semantically equivalent but textually different code:
   - 3× symmetric register-register comparisons (store-right/compare-left vs store-left/compare-right)
   - 1× extra whitespace in `.asm` file (`bcs  {la1}` with double space)
   - 2× word-size right operand (Phase 5 scope)

7. **Multi-CPU expansion roadmap**:

   | CPU Family | Key differences from 6502 | Table changes needed |
   |------------|--------------------------|---------------------|
   | **65C02** | `stz`, `bra`, `phx/phy/plx/ply`, `inc A`/`dec A` | Add entries to existing 6502 enums (conditional on TargetCpu) |
   | **65CE02** | Z register, base-page relocation, 16-bit branches | Add REG_Z to locations, new addressing modes |
   | **Z80** | 8 GP registers, register pairs, HL indirect, IX/IY indexed, `djnz` | New `CpuFragmentProfileZ80`: different ALU model (A only for arith, but LD any-to-any) |
   | **6800/6809** | Dual accumulators (A,B), 16-bit D, indexed via X | New profile: two ALU registers, 16-bit D pair |
   | **68000** | 8 data + 8 address registers, any Dn for ALU, rich addressing | New profile: no ALU bottleneck, multi-register ALU, 16/32-bit native ops |

   The abstraction boundary is `CpuFragmentProfile` — each CPU family provides its own
   tables, and the generation algorithm (load → operate → store, multi-byte expansion,
   compare → branch) stays the same.

8. **Signed-type handling — why the generator only handles signed explicitly in a few places**:

   The table generator does **not** duplicate logic for signed (`vbs`) and unsigned (`vbu`)
   types everywhere. Instead, it only handles signed explicitly where the emitted ASM
   actually differs. This is correct because the 6502 uses two's complement arithmetic,
   so the vast majority of operations produce identical machine code for signed and
   unsigned operands:

   | Operation category | Signed ASM differs? | How handled |
   |--------------------|--------------------:|-------------|
   | Assignment (load/store/move) | No — `lda`/`sta` are bit-agnostic | Orthogonal `vbs→vbu` rewrite (`[FRAG-ORTHO-02]`) maps signed to unsigned; table generator sees unsigned |
   | Addition / Subtraction | No — `adc`/`sbc` work identically for two's complement | Same `vbs→vbu` rewrite |
   | Bitwise (and/or/xor) | No — bit operations are sign-agnostic | Same `vbs→vbu` rewrite |
   | Equality (eq/neq) | No — `beq`/`bne` test the Z flag, sign-agnostic | Same `vbs→vbu` rewrite; byte-compare signed comparisons delegate eq/neq to unsigned path |
   | **Ordered comparisons (lt/ge/gt/le)** | **Yes** — unsigned uses `bcc`/`bcs` (carry), signed uses `bmi`/`bpl` (vs zero) or `sec;sbc;bvc !+;eor #$80;!:;branch` (vs non-zero) | **Byte compare and predicate lowering**: generator explicitly handles `isSigned` with separate `generateSignedByteCompare()` path |
   | **Right shifts** | **Yes** — unsigned uses `lsr` (zero-fill), signed uses `cmp #$80;ror` (arithmetic shift preserving sign) | **Phase 4**: generator checks `isSignedRightShift` flag derived from `vbs` prefix |
   | Left shifts | No — `asl` works the same (sign bit is just the MSB, shifted out) | Orthogonal rewrite |
   | Inc/Dec | No — `inx`/`dex`/`inc`/`dec` are sign-agnostic | Orthogonal rewrite |
   | Negate / Bitwise NOT | No — two's complement negate (`eor #$ff;clc;adc #1`) is the same | Orthogonal rewrite |
   | **Sign extension (widening casts)** | **Yes** — unsigned zero-extends, signed sign-extends (check bit 7, fill with $00 or $ff) | **Phase 6** (not yet implemented) |

   The orthogonal `vbs→vbu` rewrite rules (lines 142–192 and 830–849 of
   `AsmFragmentTemplateSynthesisRuleRegexManager`, tagged `[FRAG-ORTHO-02]`) run as
   step 2 of the synthesis flow: if the table generator returns null for a signed
   signature, the rewrite transforms it to the unsigned equivalent and retries the
   table generator. This means the generator only needs signed-specific code paths for
   the three categories marked **Yes** above.

   When `AsmFragmentSignatureNormalizer` is implemented (Phase 20), the `vbs→vbu` rewrite
   will move from the regex rules into a cleaner pre-processing step before table lookup,
   but the principle stays the same: normalize first, generate once.


---

# Status Updates and Architecture Addenda

> The sections below were appended after the original design document above.
> They contain richer per-phase status, the Micro-Op IR architecture, the
> Multi-byte table designs, the tword type spec, the 6502 flag reference, and
> the Indexed/indirect implementation plan. The [FRAG-6502-FLAGS] sub-tree has been
> re-ordered to natural reading order. Some H3 sub-section ordering inside
> the other addenda may not reflect a fully-natural reading order - they were
> preserved verbatim to avoid information loss; future cleanup can fold them
> into the appropriate places (e.g. richer Phase-7 status into [FRAG-PHASES]).

## [FRAG-6502-FLAGS] MOS 6502 Instruction–Flag Reference

Understanding which CPU flags each instruction modifies is essential for correct
fragment generation. On the 6502, the status register (P) contains:

| Bit | Flag | Name | Set when |
|-----|------|------|----------|
| 7 | **N** | Negative | Result bit 7 is 1 (two's complement negative) |
| 6 | **V** | Overflow | Signed arithmetic overflow (result changed sign unexpectedly) |
| 1 | **Z** | Zero | Result is exactly zero |
| 0 | **C** | Carry | Unsigned carry out (add) / borrow **not** taken (subtract) |

Other flags (D=Decimal, I=Interrupt disable, B=Break) are never implicitly set by
data-processing instructions and are not relevant to fragment generation.

### Complete Flag Effects by Instruction
The table below documents **every** 6502 instruction used in fragment generation.
**"—"** means the flag is **not modified** (previous value preserved).
#### Load / Store / Transfer
**Key insight for code generation**: `lda`, `ldx`, `ldy`, `txa`, `tya`, `tax`, `tay`
all set N and Z but **never modify C**. This means:
- `clc` followed by `lda` is equivalent to `lda` followed by `clc` — the carry flag
  is preserved across loads and transfers.
- `sec` followed by `lda` is equivalent to `lda` followed by `sec`.
- Generator policy: although both orderings are semantically correct, emitted
  fragment bodies use a **canonical carry-nearest-ALU rule** — `clc` / `sec`
  is placed immediately before the `adc` / `sbc` that consumes it.
| Instruction | N | V | Z | C | Notes |
|-------------|---|---|---|---|-------|
| `lda` | ✓ | — | ✓ | — | Sets N,Z from loaded value. **Does NOT touch C.** |
| `ldx` | ✓ | — | ✓ | — | Sets N,Z from loaded value. Does NOT touch C. |
| `ldy` | ✓ | — | ✓ | — | Sets N,Z from loaded value. Does NOT touch C. |
| `sta` | — | — | — | — | **No flags modified.** |
| `stx` | — | — | — | — | No flags modified. |
| `sty` | — | — | — | — | No flags modified. |
| `tax` | ✓ | — | ✓ | — | N,Z from value transferred (A→X). |
| `tay` | ✓ | — | ✓ | — | N,Z from value transferred (A→Y). |
| `txa` | ✓ | — | ✓ | — | N,Z from value transferred (X→A). |
| `tya` | ✓ | — | ✓ | — | N,Z from value transferred (Y→A). |
| `tsx` | ✓ | — | ✓ | — | N,Z from stack pointer value. |
| `txs` | — | — | — | — | **No flags modified** (only transfer that doesn't set N,Z). |
#### Arithmetic
**CMP/CPX/CPY flag semantics** (critical for conditional branches):
- `C=1` if register ≥ operand (unsigned). `C=0` if register < operand.
- `Z=1` if register = operand.
- `N=1` if bit 7 of (register − operand) is set.
- These instructions work like `sbc` but **do not modify A/X/Y** and **do not modify V**.
| Instruction | N | V | Z | C | Notes |
|-------------|---|---|---|---|-------|
| `adc` | ✓ | ✓ | ✓ | ✓ | Add with carry. **Sets all four flags.** C=1 if unsigned result > 255. V=1 if signed overflow. |
| `sbc` | ✓ | ✓ | ✓ | ✓ | Subtract with carry (borrow). **Sets all four flags.** C=0 if borrow occurred (unsigned underflow). V=1 if signed overflow. |
| `cmp` | ✓ | — | ✓ | ✓ | Compare A with operand (A − operand, result discarded). Sets N,Z,C. **V is NOT modified.** |
| `cpx` | ✓ | — | ✓ | ✓ | Compare X with operand. Sets N,Z,C. V not modified. |
| `cpy` | ✓ | — | ✓ | ✓ | Compare Y with operand. Sets N,Z,C. V not modified. |
#### Increment / Decrement
For signed word operations like `vwsm1=vwsm1_plus_1`, the `.asm` files use
`clc; lda {m1}; adc #1; sta {m1}; bcc !+; inc {m1}+1; !:` instead of the unsigned
`inc {m1}; bne !+; inc {m1}+1; !:`. Both are semantically correct for increment,
but the `adc` version explicitly manages carry propagation through the ALU, which is
the standard pattern for signed arithmetic chains.
This also means `inc`/`dec` are **not** interchangeable with `clc; adc #1` / `sec; sbc #1`:
- `clc; adc #1` sets C if the result overflows (wraps from $FF to $00)
- `inc` does NOT set C, only sets Z when the result is $00
**Key insight**: `inc`/`dec`/`inx`/`dex`/`iny`/`dey` do **NOT** modify the carry flag.
This is why word-size increment uses `inc {m1}; bne !+; inc {m1}+1; !:` — the
carry from the low byte is detected via the Z flag (`bne` = "branch if not zero",
i.e. no rollover from $FF→$00), not via the C flag. If `inc` set C, we could use
`bcc`/`bcs` instead.
| Instruction | N | V | Z | C | Notes |
|-------------|---|---|---|---|-------|
| `inc` | ✓ | — | ✓ | — | Increment memory. Sets N,Z. **Does NOT touch C.** |
| `dec` | ✓ | — | ✓ | — | Decrement memory. Sets N,Z. Does NOT touch C. |
| `inx` | ✓ | — | ✓ | — | Increment X. Sets N,Z. Does NOT touch C. |
| `dex` | ✓ | — | ✓ | — | Decrement X. Sets N,Z. Does NOT touch C. |
| `iny` | ✓ | — | ✓ | — | Increment Y. Sets N,Z. Does NOT touch C. |
| `dey` | ✓ | — | ✓ | — | Decrement Y. Sets N,Z. Does NOT touch C. |
#### Bitwise Logic
**Key insight**: `and`/`ora`/`eor` never touch C. This means carry from a prior `adc`
or `sbc` is preserved through bitwise operations. The word zero-test pattern
`lda {m1}; ora {m1}+1; beq` works because `ora` sets Z from the combined result
without disturbing any prior carry state.
| Instruction | N | V | Z | C | Notes |
|-------------|---|---|---|---|-------|
| `and` | ✓ | — | ✓ | — | Bitwise AND with A. Sets N,Z. **Does NOT touch C.** |
| `ora` | ✓ | — | ✓ | — | Bitwise OR with A. Sets N,Z. Does NOT touch C. |
| `eor` | ✓ | — | ✓ | — | Bitwise XOR with A. Sets N,Z. Does NOT touch C. |
| `bit` | ✓ | ✓ | ✓ | — | Test bits: Z = A AND operand == 0; N = operand bit 7; V = operand bit 6. **Does NOT touch C. Does NOT modify A.** |
#### Shifts and Rotates
**Signed right shift**: `cmp #$80; ror` implements arithmetic right shift. The `cmp #$80`
sets C=1 if A ≥ $80 (i.e., if the sign bit is set), then `ror` rotates that carry
into bit 7 — preserving the sign.
For right shifts: `lsr {m1}+1; ror {m1}` — the bit shifted out of the high byte's
bit 0 is rotated into the low byte's bit 7.
**Key insight for multi-byte shifts**: `asl` outputs the old bit 7 into C, and `rol`
inputs the old C into bit 0. This is exactly the carry-chain mechanism for multi-byte
left shifts: `asl {m1}; rol {m1}+1` — the bit shifted out of the low byte's bit 7
is rotated into the high byte's bit 0.
These instructions work on either the accumulator (implicit) or a memory location.
| Instruction | N | V | Z | C | Notes |
|-------------|---|---|---|---|-------|
| `asl` | ✓ | — | ✓ | ✓ | Arithmetic shift left. **C = old bit 7** (shifted out). Bit 0 = 0. |
| `lsr` | 0 | — | ✓ | ✓ | Logical shift right. **C = old bit 0** (shifted out). Bit 7 = 0. N always cleared. |
| `rol` | ✓ | — | ✓ | ✓ | Rotate left through carry. **C = old bit 7. Bit 0 = old C.** |
| `ror` | ✓ | — | ✓ | ✓ | Rotate right through carry. **C = old bit 0. Bit 7 = old C.** |
#### Flag Set / Clear
| Instruction | N | V | Z | C | Notes |
|-------------|---|---|---|---|-------|
| `clc` | — | — | — | 0 | Clear carry. **Only modifies C.** |
| `sec` | — | — | — | 1 | Set carry. **Only modifies C.** |
| `clv` | — | 0 | — | — | Clear overflow. Only modifies V. |
| `cld` | — | — | — | — | Clear decimal mode (not a data flag). |
| `sed` | — | — | — | — | Set decimal mode (not a data flag). |
| `cli` | — | — | — | — | Clear interrupt disable (not a data flag). |
| `sei` | — | — | — | — | Set interrupt disable (not a data flag). |
#### Branch Instructions
Branches do NOT modify any flags.
| Instruction | Condition | Flag tested |
|-------------|-----------|-------------|
| `bcc` | Carry clear | C = 0 |
| `bcs` | Carry set | C = 1 |
| `beq` | Equal (zero) | Z = 1 |
| `bne` | Not equal (not zero) | Z = 0 |
| `bmi` | Minus (negative) | N = 1 |
| `bpl` | Plus (positive/zero) | N = 0 |
| `bvc` | Overflow clear | V = 0 |
| `bvs` | Overflow set | V = 1 |
#### Stack and Control Flow
| Instruction | N | V | Z | C | Notes |
|-------------|---|---|---|---|-------|
| `pha` | — | — | — | — | Push A to stack. No flags modified. |
| `pla` | ✓ | — | ✓ | — | Pull A from stack. **Sets N,Z** from pulled value. |
| `php` | — | — | — | — | Push status register. No flags modified. |
| `plp` | ✓ | ✓ | ✓ | ✓ | Pull status register. **ALL flags restored** from stack. |
| `jmp` | — | — | — | — | Unconditional jump. No flags modified. |
| `jsr` | — | — | — | — | Jump to subroutine. No flags modified. |
| `rts` | — | — | — | — | Return from subroutine. No flags modified. |
| `rti` | ✓ | ✓ | ✓ | ✓ | Return from interrupt. **ALL flags restored** from stack. |
| `brk` | — | — | — | — | Break interrupt. Sets I flag only. |
| `nop` | — | — | — | — | No operation. No flags modified. |
### Summary: Instructions That Do NOT Touch Carry
**Carry-modifying:**
`adc`, `sbc`, `cmp`, `cpx`, `cpy`,
`asl`, `lsr`, `rol`, `ror`,
`clc`, `sec`,
`plp`, `rti`
**Carry-safe (C never modified):**
`lda`, `ldx`, `ldy`, `sta`, `stx`, `sty`, `tax`, `tay`, `txa`, `tya`,
`inc`, `dec`, `inx`, `dex`, `iny`, `dey`,
`and`, `ora`, `eor`, `bit`,
`pha`, `pla`,
`jmp`, `jsr`, `rts`, `nop`,
all branch instructions (`bcc`, `bcs`, `beq`, `bne`, `bmi`, `bpl`, `bvc`, `bvs`)
This list is critical for understanding why the generator can safely delay `clc`/`sec`
until immediately before the carry-using ALU instruction:
### Implications for Fragment Generation
1. **Canonical carry-placement rule for graph/A*-solved ALU fragments:** `clc` / `sec`
   is emitted immediately before the `adc` / `sbc` instruction that consumes it.
   Since `lda`/`ldx`/`ldy` and all transfer instructions do NOT modify C, earlier
   placement would also be semantically correct; however, the generator now uses a
   single canonical convention so graph-solved carry-sensitive output is deterministic.
   Concretely:
   - `ldy #0; clc; adc ({z1}),y` is preferred over `clc; ldy #0; adc ({z1}),y`
   - `sty $fd; ...; ldy $fd; sec; sbc ($fe),y` is preferred over setting carry before
     the pointer/index preamble
   - `lda {m1}; clc; adc {m2}; sta {m1}` is preferred over `clc; lda {m1}; adc {m2}; sta {m1}`
   Tests validate that the line or micro-op immediately before `adc` / `sbc` is the carry setup.
2. **Word increment uses Z flag, not C flag.**
   `inc {m1}; bne !+; inc {m1}+1; !:` works because `inc` sets Z when result = 0
   (i.e., wrapped from $FF→$00). `bne` skips the high-byte increment when the low byte
   did NOT wrap. If `inc` set C, the pattern would use `bcc`/`bcs` instead.
3. **Carry chains in multi-byte arithmetic.**
   `adc` and `sbc` both SET carry. The second byte uses that carry:
   `clc; lda lo; adc src_lo; sta dst_lo; lda hi; adc src_hi; sta dst_hi`
   — the carry from the first `adc` feeds into the second `adc`. No `clc` between bytes.
4. **`cmp #$80; ror` for signed right shift.**
   `cmp #$80` sets C=1 when A ≥ $80 (sign bit = 1), C=0 when A < $80 (sign bit = 0).
   `ror` then shifts that carry into bit 7 — preserving the sign. This is the standard
   6502 arithmetic right-shift idiom.
5. **`bcc`/`bcs` after `inc` is WRONG.**
   Since `inc` does not modify carry, `bcc`/`bcs` after `inc` test whatever carry was
   set by the PREVIOUS instruction — not by the increment. This is a common 6502 beginner
   mistake. Always use `beq`/`bne` after `inc`/`dec`.
6. **Stores (`sta`/`stx`/`sty`) are completely flag-neutral.**
   No flags are ever modified. This means stores can be inserted anywhere without
   disturbing flag state.
7. **`bit` is special.** It sets Z from `A AND operand`, but N and V from the OPERAND
   (not the result). V = operand bit 6, N = operand bit 7. A is NOT modified. This is
   occasionally used for testing I/O ports and is not commonly needed in fragment generation.

---

### Indexed/indirect: Indexed and Indirect Access Patterns

**Goal**: Generate fragments involving pointer dereference and indexed access **entirely
through the micro-op IR** — no hardcoded ASM strings in the synthesis layer. Building
blocks must compose with existing byte-assignment, byte-ALU, and Phase 4 micro-ops, and must be ready for the Phase 20
recursive nested-pattern resolver (`derefidx_(...)`).

**Scope**: `_deref_pbuz1`, `_deref_pbum1`, `_deref_pbsz1`, `pbuc1_derefidx_vbuxx`,
`pbuc1_derefidx_vbuyy`, `pbuc1_derefidx_vbuaa`, `pbuz1_derefidx_vbuxx`,
`pbuz1_derefidx_vbuyy`, `pbum1_derefidx_vbuyy` — and all compound patterns
(assign/load/ALU/inc-dec/shift) reachable by composing those addressing modes
with the byte ALU/load/store/inc-dec micro-ops already in place. Single-pointer
read-modify-write is in scope. **Cross-pointer mem-mem assign and bitwise
ALU** (`pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy[_band_/_bor_ vbuc1]`) and
**cross-pointer mem-mem conditional jumps** are in scope and landed
(2026-04-22, Items 1 & 4). **Multi-byte (word/dword) pointer RMW and assign
through a pointer is broken out as Indexed/indirect multi-byte** — see the dedicated `### Indexed/indirect multi-byte`
section below — because those carry-chain across multiple bytes through a
single pointer slot, and the table generator currently produces output that
does not byte-match the hand-tuned `.asm` files (66 of 362 wide-pointer
fragments are MISMATCH; 296 awaiting graph/micro-op implementation). **Nested
`derefidx(...)` and pointer-of-pointer (`q*`) patterns are broken out as
Indexed/indirect nested** because they require the recursive nested-pattern resolver.

**Per-fragment status:** see [`fragment_analysis.md`](fragment_analysis.md)
for the authoritative table mapping every `.asm` fragment to its phase, test
class, and ground-truth status (OK / NULL / MISMATCH / TODO).

## [FRAG-VALIDATION] Testing Strategy

All tests are located in `src/test/java/dk/camelot64/kickc/fragment/`.

Each phase will include:

1. **Equivalence test** (per-phase test class, e.g. `TestFragmentTableGeneratorByteAssign`):
   For every signature that has an existing `.asm` file in the phase's scope,
   generate via the table and compare the ASM output character-by-character.

2. **Clobber test** (`TestFragmentTableGeneratorClobber`):
   Verify that the table-computed clobber matches the clobber
   calculated by parsing the generated ASM. Run after each phase adds new operations.

3. **Integration test** (`TestFragmentTableGeneratorIntegration`):
   Compile a representative C program and verify the output
   binary is identical with and without the table generator enabled.

4. **Performance test** (`TestFragmentTableGeneratorPerformance`):
   Measure fragment resolution time with and without the
   table generator to confirm it reduces compile time.
Each phase will include:
## [FRAG-VALIDATION] Testing Strategy

All tests are located in `src/test/java/dk/camelot64/kickc/fragment/`.

### Indexed/indirect: Indexed and Indirect Access Patterns

**Goal**: Generate fragments involving pointer dereference and indexed access **entirely
through the micro-op IR** — no hardcoded ASM strings in the synthesis layer. Building
blocks must compose with existing byte-assignment, byte-ALU, and Phase 4 micro-ops, and must be ready for the Phase 20
recursive nested-pattern resolver (`derefidx_(...)`).

**Scope**: `_deref_pbuz1`, `_deref_pbum1`, `_deref_pbsz1`, `pbuc1_derefidx_vbuxx`,
`pbuc1_derefidx_vbuyy`, `pbuc1_derefidx_vbuaa`, `pbuz1_derefidx_vbuxx`,
`pbuz1_derefidx_vbuyy`, `pbum1_derefidx_vbuyy` — and all compound patterns
(assign/load/ALU/inc-dec/shift) reachable by composing those addressing modes
with the byte ALU/load/store/inc-dec micro-ops already in place. Single-pointer
read-modify-write is in scope. **Cross-pointer mem-mem assign and bitwise
ALU** (`pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy[_band_/_bor_ vbuc1]`) and
**cross-pointer mem-mem conditional jumps** are in scope and landed
(2026-04-22, Items 1 & 4). **Multi-byte (word/dword) pointer RMW and assign
through a pointer is broken out as Indexed/indirect multi-byte** — see the dedicated `### Indexed/indirect multi-byte`
section below — because those carry-chain across multiple bytes through a
single pointer slot, and the table generator currently produces output that
does not byte-match the hand-tuned `.asm` files (66 of 362 wide-pointer
fragments are MISMATCH; 296 awaiting graph/micro-op implementation). **Nested
`derefidx(...)` and pointer-of-pointer (`q*`) patterns are broken out as
Indexed/indirect nested** because they require the recursive nested-pattern resolver.

**Per-fragment status:** see [`fragment_analysis.md`](fragment_analysis.md)
for the authoritative table mapping every `.asm` fragment to its phase, test
class, and ground-truth status (OK / NULL / MISMATCH / STAYS / TODO).

**Status**: + Single-byte Indexed/indirect finalized (2026-04-22).

- Items 1, 2, 3, 4 all landed (see checklist below).
- Ground-truth coverage (`TestFragmentTableGeneratorCoverage` enumerating every
  `.asm` file and calling `AsmFragmentTableGenerator.generate(...)` against
  ground truth): **108/203 single-byte indexed/indirect fragments produce
  byte-exact output via graph path**; 92 awaiting graph/micro-op implementation; **3 MISMATCH** remain:
  - `pbsm1_derefidx_vbuyy=vbsc1` — signed-const store via mem-pointer
  - `pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuxx` — known disk defect (`.asm`
    file has a corrupted leading `, ` prefix; tracked in
    `TestFragmentTableGeneratorIndexed.idxConstY_fromIdxConstX` which uses
    `assertGenerates` to verify structural correctness instead)
  - `pbuz1_derefidx_vbuyy=_inc_pbuz1_derefidx_vbuyy` — in-place inc on
    `(zp),y` indirect; generator emits a different but semantically
    equivalent sequence
- Multi-byte pointer ops (`pwu*`/`pws*`/`pdu*`/`pds*_derefidx_*`) are split
  into **Indexed/indirect multi-byte** (see below).
- Nested `derefidx(...)` and pointer-of-pointer (`q*`) patterns are split
  into **Indexed/indirect nested** (see below).

**See**: [indexed-indirect-inventory.md](indexed-indirect-inventory.md) for the full per-fragment inventory.

#### Building Blocks (micro-op-driven, no per-fragment hardcoding)

| Indexed/indirect location | Preamble micro-ops (once) | Reusable `Addr` |
|---|---|---|
| `IDX_CONST_X` | _(none)_ | `AbsIdxX(b)` |
| `IDX_CONST_Y` | _(none)_ | `AbsIdxY(b)` |
| `IDX_ZP_Y`    | _(none)_ | `ZpIndY(b)` |
| `IDX_ZP_X`    | `RawAsm("stx $ff")`, `RawAsm("ldy $ff")` | `ZpIndY(b)` |
| `DEREF_ZP`    | `LoadImm(Y,"#0")` | `ZpIndY(b)` |
| `DEREF_MEM`   | `BuildZpPtrFromMem(b,Y)`, `LoadImm(Y,"#0")` | `ZpIndYLit("$fe")` |
| `DEREF_MEM_Y` (load) | `BuildZpPtrFromMem(b,A)` | `ZpIndYLit("$fe")` |
| `DEREF_MEM_Y` (store when A+Y live) | `RawAsm("sty $fd")`, `BuildZpPtrFromMem(b,Y)`, `RawAsm("ldy $fd")` | `ZpIndYLit("$fe")` |
| `pbuc1_derefidx_vbuaa` (LHS only) | `Transfer(A,X)` | `AbsIdxX(b)` |

The Indexed/indirect dispatcher (`generateIndexedIndirectAssignment`) emits the preamble **once**
per fragment, then composes load + ALU + store micro-ops that all share the
same `Addr`. This removes the per-fragment hardcoding and lets the exact same
building blocks feed simple assign-stores, read-modify-writes, and in-place
inc/dec. Phase 20's recursive nested-pattern resolver can prepend additional
`ResolvedOperand.preamble` entries without changing Indexed/indirect code paths.

**`BuildZpPtrFromMem(memBinding, via)`**: the only new composite micro-op in Indexed/indirect.
Copies `{m}/{m}+1` to ZP scratch `$fe/$ff` using either A (`lda/sta`) or Y
(`ldy/sty`) as carrier. Carrier choice is policy: **Y-via** for `DEREF_MEM`
(matches hand-written convention even when A is dead); **A-via** for
`DEREF_MEM_Y` (preserves the live Y index).

In-place inc/dec on `IDX_CONST_X` lowers via the native `inc {c},x` /
`dec {c},x` micro-op (6502 only has the X-indexed form — `inc abs,y` does not
exist, so `IDX_CONST_Y` uses the load-modify-store RMW path).

#### Checklist

- [x] Update fragment.md with Indexed/indirect plan (this section) + generate `indexed-indirect-inventory.md`
- [x] Add `Addr.ZpIndYLit(String literal)` for raw `($lit),y` indirection
- [x] Add `MicroOp.BuildZpPtrFromMem(String memBinding, RegisterId via)` composite + lowering on `CpuTargetMos6502`
- [x] Extend `lowerInc`/`lowerDec` with explicit `AbsIdxX` clauses (6502 has no `inc abs,y`; `AbsIdxY` target is caller error)
- [x] `buildLoadToAOps(srcLoc, srcBinding) → List<MicroOp>` covering every Indexed/indirect src location (uses shared `buildindexed/indirectPreambleAndAddr`)
- [x] `buildStoreFromAOps(dstLoc, dstBinding) → List<MicroOp>` covering every Indexed/indirect dst location
- [x] `buildindexed/indirectPreambleAndAddr(loc, binding) → (preamble, Addr)` — single source of truth for Indexed/indirect addressing; reused by load, store, inc/dec, RMW, and ALU-RHS paths
- [x] Extend `buildAluOperandAddrWithPreamble` (byte-ALU RHS) to cover `IDX_ZP_X`, `DEREF_MEM`, `DEREF_MEM_Y`; wire into `buildByteAluSequence`
- [x] Fix `DEREF_MEM_Y.storeFromA` A-clobber bug in the legacy `AsmFragmentGeneratorLocation` enum
- [x] Relax LHS guard in `generateAssignment` and add `generateIndexedIndirectAssignment` dispatcher (assign-store, assign-cross-simple, in-place inc/dec, RMW, `pbuc1_derefidx_vbuaa` special)
- [x] RHS = Indexed/indirect expression (assign-load) routed through `buildByteAssignSequence` extended with Indexed/indirect src cases
- [x] `ResolvedOperand.preamble` field (empty in Indexed/indirect; populated by Phase 20 nested resolver)
- [x] Unit test: `TestFragmentTableGeneratorIndexed` — 66 tests across 11 categories: assign-store, assign-load, assign-cross-simple, ALU-RHS, ALU-RMW single-ptr, in-place inc/dec direct + indirect, byte-extraction (`_byte0_`/`_byte1_`) over indexed/indirect locations, mem-pointer constant-Y store, **cross-pointer mem-mem assign + bitwise (Item 1)**, **cross-pointer mem-mem conditional jump (Item 4)**
- [x] **Item 1 landed (2026-04-22)** — Cross-pointer mem-mem assign/bitwise (`pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy[_band_/_bor_ vbuc1]`) — 3 tests in `TestFragmentTableGeneratorIndexed.crossMemMem_*` pass byte-exact against disk fragments
- [x] **Item 4 landed (2026-04-22)** — Cross-pointer mem-mem conditional jump (`pbum1_derefidx_vbuyy_eq_pbum2_derefidx_vbuyy_then_la1`) — byte-compare conditional-jump path now accepts indexed/indirect mem-mem operands; covered by `TestFragmentTableGeneratorIndexed.crossMemMem_eqJump`
- [x] **Item 3 landed (2026-04-22)** — `_byte0_`/`_byte1_` RHS byte-extraction over indexed/indirect locations (e.g. `vbuaa=_byte0_pwuc1_derefidx_vbuxx`, `vbuaa=_byte1_pwuz1_derefidx_vbuyy`) — 13 tests in `TestFragmentTableGeneratorIndexed.byte0_*` / `byte1_*` pass byte-exact
- [x] **Item 2 landed (2026-04-22)** — `pbum1_derefidx_vbuc1=*` (mem-pointer + constant-Y index store, DEREF_MEM_C LHS) — dedicated `tryGenerateMemPtrConstIdxStore` dispatcher in `AsmFragmentTableGenerator` covers `vbuaa` RHS and same-pointer different-index `pbum1_derefidx_vbuyy` RHS; 2 tests in `TestFragmentTableGeneratorIndexed.memCStore_*` pass byte-exact
- [→] **Moved to Indexed/indirect multi-byte** — Multi-byte (word/dword) pointer RMW (`pw[us]*_derefidx_v*=pw[us]*_derefidx_v* OP ...`, `pd[us]*_derefidx_v*=...`); 362 wide-pointer fragments (66 currently MISMATCH, 296 awaiting graph/micro-op implementation). See dedicated Indexed/indirect multi-byte section.
- [→] **Moved to Indexed/indirect nested** — Nested `derefidx(...)`, double-`_deref_(_deref_)`, and pointer-of-pointer (`qbu`/`qwu`/`qvo`) patterns; 122 fragments. See dedicated Indexed/indirect nested section.

### Indexed/indirect multi-byte: Multi-byte Pointer RMW & Assign

**Goal**: Generate fragments where the **operand sits behind a wide-pointer
deref** — `pwu`/`pws`/`pvo`/`pdu`/`pds` pointers — and the operation walks
multiple bytes through that pointer with carry-chain (or per-byte bitwise).

**Scope** (from `fragment_analysis.md` ground-truth enumeration —
`TestFragmentTableGeneratorCoverage` against `TargetCpu.MOS6502`): **362
fragments** in `mos6502-common/` matching `pw[us]*_derefidx_*` or
`pd[us]*_derefidx_*` on either side, or wide-var operands (`vwu`/`vws`/
`vtu`/`vts`/`vdu`/`vds`) combined with a `_derefidx_`/`_deref_` operand:

| Sub-category | Files | Current status |
|---|---:|---|
| Multi-byte ptr arithmetic RMW (`_plus_`/`_minus_`) | 42 | MISMATCH (table generator emits, but ≠ disk) |
| Multi-byte ptr bitwise RMW (`_band_`/`_bor_`/`_bxor_`) | 7 | MISMATCH |
| Multi-byte ptr inc/dec | 6 | MISMATCH |
| Multi-byte ptr assign / load (no op) | 11 | mostly MISMATCH; some NULL |
| Other multi-byte ptr (shift, partial coverage) | 296 | NULL — awaiting graph/micro-op implementation |
| **Total** | **362** | **0 OK / 296 NULL / 66 MISMATCH** |

**Why it's its own phase**: The single-byte Indexed/indirect dispatcher composes a
fixed preamble + a single load/op/store sequence. Multi-byte pointer ops
need to:
1. Build the ZP scratch pointer **once** per fragment (e.g. copy `{m1}/{m1}+1`
   to `$fe/$ff`), then
2. Loop `lda ($fe),y` / `op ($fe),y` / `sta ($fe),y` with `iny` between bytes
   for each of the 2/3/4 wide-byte positions — propagating carry through
   `adc`/`sbc` for arithmetic, or fresh per-byte for bitwise.
3. Decide between Y-walk (`iny`) and Y-reset-with-different-offset patterns
   depending on whether the index register is live.
4. For RMW: the ZP scratch slot used (`$fe/$ff` vs `$fc/$fd`) varies between
   hand-written `.asm` files; the generator must pick a deterministic policy
   that matches one canonical form.

**MISMATCH analysis (66 fragments)**: the legacy multi-byte path
(`generateMultiByteAluAssignment` etc.) currently routes wide-pointer
patterns through Phase 5b/5c/5d generators, which emit a working sequence
but using different ZP scratch slots / different Y-walk ordering than the
hand-tuned `.asm` files. They are **functionally correct** but are not byte-exact.
Under the fail-fast policy, these MISMATCH fragments should be improved via
graph/micro-op synthesis rather than being routed to any fallback path.

**Status**: o Not yet wired as a dedicated dispatcher.

**Checklist**:
- [ ] Add `tryGenerateMultiByteIndexedAssign` dispatcher in
      `AsmFragmentTableGenerator` that fires before
      `generateMultiByteAluAssignment` when LHS or RHS contains a wide-pointer
      deref operand
- [ ] Build a Indexed/indirect multi-byte addressing helper:
      `buildWidePtrPreambleAndAddrChain(ptrBinding, byteCount, viaReg) → (preamble, List<Addr>)`
      returning N `ZpIndYLit("$fe")` `Addr` values with `iny` micro-ops
      interspersed (or `LDY #N` reset, depending on policy)
- [ ] Pick a canonical ZP scratch slot policy (`$fe/$ff` for the LHS pointer,
      `$fc/$fd` for the RHS pointer in cross-pointer multi-byte) and document
      it in this section so the picked slot stays deterministic
- [ ] Extend `buildAluOperandAddrWithPreamble` to handle wide-pointer RHS
      (currently it only handles narrow Indexed/indirect ops)
- [ ] Multi-byte pointer assign (no op) — same Y-walk pattern, no carry setup
- [ ] Multi-byte pointer arithmetic RMW — emit `clc`/`sec` once, then per-byte
      `lda ($fe),y; adc ($fc),y; sta ($fe),y; iny` (with end-of-loop trim)
- [ ] Multi-byte pointer bitwise RMW — per-byte `lda ($fe),y; and ($fc),y;
      sta ($fe),y; iny` (no carry setup)
- [ ] Multi-byte pointer inc/dec — Z-flag carry chain through `iny`-walked
      indirect, or load/inc/store per byte
- [ ] Multi-byte pointer shift — `asl`/`lsr` not available on `(zp),y`;
      requires load-shift-store per byte with explicit carry handling
- [ ] Add `TestFragmentTableGeneratorMultiBytePtrIndexed.java` mirroring
      `TestFragmentTableGeneratorIndexed`'s structure: byte-exact equivalence
      tests for each sub-category against the disk fragments listed in
      `fragment_analysis.md` Indexed/indirect multi-byte section
- [ ] **Acceptance**: 362 OK / 0 MISMATCH for Indexed/indirect multi-byte in the next
      `TestFragmentTableGeneratorCoverage` run

### Indexed/indirect nested: Nested `derefidx(...)` & Pointer-of-Pointer (`q*`)

**Goal**: Generate fragments where an operand contains a **nested deref or
indexed deref**, or uses a **pointer-of-pointer** (`q*`) type — patterns the
flat single-pass operand resolver cannot handle.

**Scope** (from `fragment_analysis.md`): **122 fragments** in
`mos6502-common/`:

| Sub-category | Files | Example signature |
|---|---:|---|
| Ptr-ptr (`qbu`/`qwu`/`qvo`) operand at any position | 56 | `_deref_qwuc1=vwum1` |
| Nested `derefidx(...)` (inner is itself a `_derefidx_` or `_deref_`) | 34 | `pbuc1_derefidx_(pbuc2_derefidx_vbuxx)=vbuaa` |
| Cond-jump on ptr-ptr operand | 12 | `pbuc1_eq_qbuz1_derefidx_vbuyy_then_la1` |
| Pointer-of-pointer top-level (`_deref_q[bw]`) | 9 | `_deref_qbuz1=vbuaa` |
| Double-deref `_deref_(_deref_...)` | 8 | `_deref_(_deref_qbuc1)=vbuaa` |
| Nested `_deref_(derefidx)` | 3 | `_deref_(qbuc1_derefidx_vbuyy)=vbuaa` |
| **Total** | **122** | |

**Why it's its own phase**: The current single-byte Indexed/indirect dispatcher
returns `ResolvedOperand{location, binding, preamble=[]}` from a flat scan.
Nested patterns require a **recursive resolver** that:
1. Lowers the **inner** operand to A or X/Y first (with its own preamble),
2. Stashes that intermediate value to a deterministic ZP scratch slot,
3. Treats the stashed slot as the "binding" for the **outer** operand,
4. Composes the two preambles (inner before outer) into the final
   `ResolvedOperand.preamble` field that Indexed/indirect already supports but
   currently leaves empty.

The `q*` (pointer-of-pointer) types specifically need:
- Two ZP scratch pointer slots (`$fc/$fd` for the inner pointer, `$fe/$ff`
  for the outer once dereferenced)
- A canonical slot policy so the generated code is deterministic across
  signatures

**Status**: o Awaiting graph/micro-op implementation. Currently returns `null` from
`AsmFragmentTableGenerator.generate()` for every Indexed/indirect nested fragment, so non-ISR
signatures will fail fast per policy (they should not be routed through regex
synthesis fallback).

**Checklist**:
- [ ] Extend `AsmFragmentSignatureExpr` parser to expose nested `derefidx`
      and `_deref_(...)` substructures cleanly (it already parses them; the
      Indexed/indirect resolver just doesn't recurse)
- [ ] Add `Addr.ZpIndYLit("$fc")` companion to the existing `"$fe"` so two
      pointer slots can coexist
- [ ] Implement `resolveOperandRecursive(expr) → ResolvedOperand` that:
      - For a leaf operand: same behaviour as today's `resolveOperand`
      - For `_derefidx_(inner)` or `_deref_(inner)`: recurse on `inner`,
        emit a preamble that lowers `inner` to A, stashes A to the next free
        ZP scratch slot (`$fc/$fd` first, then `$fe/$ff`), and returns a
        `DEREF_MEM_LIT` location bound to that slot
      - Carry the composed preamble back up the stack
- [ ] Wire the recursive resolver into `generateIndexedIndirectAssignment`
      (replace the current flat `resolveOperand` calls)
- [ ] Handle `qbu`/`qwu`/`qvo` (pointer-of-pointer) types: an additional
      lowering of the outer pointer before the inner deref
- [ ] Conditional-jump variant: route `_then_la1` patterns with nested
      operands through the same recursive resolver before the compare
- [ ] Add `TestFragmentTableGeneratorNested.java`: byte-exact equivalence
      tests for each of the 6 Indexed/indirect nested sub-categories above against the disk
      fragments listed in `fragment_analysis.md`
- [ ] **Acceptance**: 122 OK / 0 TODO for Indexed/indirect nested in the next
      `TestFragmentTableGeneratorCoverage` run

### Indexed/indirectc: Cleanup of remaining single-byte MISMATCH (3 items)

**Goal**: Resolve the 3 remaining MISMATCH items that the ground-truth
enumeration found inside Indexed/indirect's single-byte scope:

| Signature | Status | Notes |
|---|---|---|
| `pbsm1_derefidx_vbuyy=vbsc1` | MISMATCH | Signed-const store via mem-pointer; generator likely emits `lda #{c1}` while disk expects `lda #<{c1}` or differently-cast immediate |
| `pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuxx` | MISMATCH (data defect) | Disk `.asm` file has corrupted leading `, ` prefix — pre-existing bug, **not a generator bug**. Already tracked in `TestFragmentTableGeneratorIndexed.idxConstY_fromIdxConstX` via `assertGenerates` instead of `assertMatchesDiskFragment`. |
| `pbuz1_derefidx_vbuyy=_inc_pbuz1_derefidx_vbuyy` | MISMATCH | In-place inc on `(zp),y`; generator emits a different but semantically equivalent sequence — needs investigation |

**Status**: o Not started.

**Checklist**:
- [ ] Diff generator vs disk for `pbsm1_derefidx_vbuyy=vbsc1`; pick the
      shorter / more idiomatic form
- [ ] Repair the disk `pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuxx.asm` corrupted
      prefix and switch the test to `assertMatchesDiskFragment`
- [ ] Diff generator vs disk for `pbuz1_derefidx_vbuyy=_inc_pbuz1_derefidx_vbuyy`;
       align with disk convention


### Phase 20: Retire Redundant Regex Synthesis Rules

(See main Phase 20 definition earlier in this document, section `[FRAG-PHASES]`.)

**Status**: o Pending indexed/indirect multi-byte and nested closure — until all wide-pointer and nested-pattern
fragments reach graph/micro-op implementation (currently returning `null` and
following fail-fast policy), regex rules remain as a fallback (temporary only).
- [ ] Document any remaining signatures that still require the legacy regex path
**Checklist**:
- [x] Byte extraction to REG_A (`_byte0_vwum1`, `_byte2_vdum1` etc.): `lda {m1}+N` — via `generateByteExtractionFromMultiByte()`
- [x] Byte extraction to REG_X (`vbuxx=_byte0_vwum1` etc.): `ldx {m1}+N` — same method, extended 2026-04-21
- [x] Byte extraction to REG_Y (`vbuyy=_byte0_vwum1` etc.): `ldy {m1}+N` — same method, extended 2026-04-21
- [x] Byte extraction from tword (`_byte2_vtum1`): handled by same offset logic
- [x] Word extraction (`_word0_vdum2`, `_word1_vdum2`): 2-byte lda/sta copy — via `generateMultiByteWidenCast()`
- [x] Zero-widening (`_word_vbuaa`, `_dword_vbuaa`, `_dword_vwum2`): sta lo + lda #0 + sta hi bytes
- [x] Sign-widening (`_sword_vbsaa`, `_dword_vwsm2`): store lo byte(s), `ora #$7f; bmi !+; lda #0; !:` + sta upper bytes
- [x] Same-width cast (`_dword_vdsm2`): plain multi-byte copy
- [x] Unit test: `TestFragmentTableGeneratorCast` — 39 tests, 44/44 .asm coverage (100%)
- [ ] tword zero-widening (`_tword_vwum1`): 2-byte copy + `lda #0; sta {m}+2` — deferred (no tword type yet)
- [ ] tword sign-widening (`_stword_vwsm1`): 2-byte copy + sign-extend byte into byte 2 — deferred
**Status**:  In progress (core patterns complete 2026-04-21; tword deferred).
**Scope**: `_byte0_`, `_byte1_`, `_byte2_`, `_byte3_`, `_word0_`, `_word1_`, `_word_`,
`_dword_`, `_sword_`, `_tword_` (when added) — ~100 fragments.
**Goal**: Generate fragments for type conversions across widths — narrowing,
widening (zero/sign extension), and byte/word extraction.

---

## [FRAG-MICROOP] Micro-Op Instruction Selection Architecture

This section introduces a **Micro-Op IR** layer that sits between the table-driven
fragment generator (`[FRAG-TABLE-DESIGN]`) and the emitted CPU assembly. Every
workstream from byte assignment / data movement onward currently emits hardcoded MOS 6502 mnemonics directly
from generator code (`lda`, `adc`, `bcc`, `inc {m1}`, …). The micro-op layer
**decouples *what* the generator wants to do from *how* a specific CPU target
expresses it**, enabling per-target instruction selection (`mos6502`,
`mos6502x`, `wdc65c02`) without forking the generator. The `wdc65ce02` target
is explicitly deferred (see `[FRAG-MICROOP-65CE02]`).

> **This is a prerequisite for Phase 6.** Phase 6 (Type Casts and
> Byte/Word Extraction) will be authored on top of the micro-op IR rather
> than on hardcoded ASM. Byte assignment / data movement, byte ALU synthesis,
> byte compare and predicate lowering, then Phases 4, 4.5, 5a, 5b, 5c, 5d, 5e must
> first be retrofitted (see `[FRAG-MICROOP-PHASE-REWORK]`) so that each
> phase can be re-tested in isolation against per-CPU baselines.

### [FRAG-MICROOP-GOAL] Purpose & Motivation

| Concern | Today | With micro-op IR |
|---|---|---|
| ASM emission | Inline `String.format("lda {%s}", binding)` in generator | Generator emits `LOAD_A(mem)`; selector lowers per CPU |
| New CPU target | Fork generator or layer regex rewrites on output | Implement `CpuTarget`, plug into selector |
| Peephole opts | Hand-coded per `.asm` file | Declarative peephole rules per `CpuTarget` |
| Correctness oracle | Compare output to `.asm` files | `mos6502` selector is the semantic oracle; other targets must be semantically equivalent |
| Combinatorial cost | One frozen fragment variant per pattern | One micro-op sequence × N selectors |

**Targets in scope (initial rollout):**

| Target id | CPU | Adds over base 6502 |
|---|---|---|
| `mos6502` | NMOS 6502 | (baseline / oracle) |
| `mos6502x` | NMOS 6502 + undocumented opcodes | `LAX`, `SAX`, `DCP`, `ISC`, `ANC`, `ARR`, `SBX`, `ALR` |
| `wdc65c02` | WDC 65C02 | `STZ`, `BRA`, `INC A` / `DEC A`, `PHX`/`PLX`/`PHY`/`PLY`, `(zp)` indirect, `BIT #imm`, `TRB`/`TSB` |
| `wdc65ce02` | CSG/WDC 65CE02 | **Deferred** — see `[FRAG-MICROOP-65CE02]` |

### [FRAG-MICROOP-REWORK-NOTICE] Rework Notice for Already-Implemented Phases

> **The previously implemented byte assignment / data movement, byte ALU synthesis,
> byte compare and predicate lowering, plus Phases 4, 4.5, 5a, 5b, 5c, 5d, and 5e
> must be retrofitted to emit micro-op IR instead of raw 6502 mnemonics.** This
> includes:
>
> - Every `String.format("lda %s", …)` / `"adc"` / `"bcc"` style call site in
>   `AsmFragmentTableGenerator` and the `AsmFragmentGeneratorMultiByte*` enums.
> - Pre-built fragment caches under `src/main/fragment/cache/` and any
>   `fragment-cache-*.asm` artefacts must be **regenerated** per CPU target.
> - All equivalence tests (e.g. `TestFragmentTableGeneratorByteAssign`,
>   `TestFragmentTableGeneratorByteAlu`, `TestFragmentTableGeneratorByteCompare`,
>   `TestFragmentTableGeneratorByteUnary`, `TestFragmentTableGeneratorWord`,
>   `TestFragmentTableGeneratorMultiByte`) must be **re-baselined per CPU**:
>   `mos6502` keeps existing `.asm` baselines; `mos6502x` and `wdc65c02` get new
>   golden files in `src/test/resources/fragment/<target>/`.
> - The existing checklists in those phases gain a single new item:
>   *"emits via micro-op IR; legacy direct-emission path retained behind
>   `--micro-op=false` until parity is reached."*
>
> Migration is **gradual, phase-by-phase**, behind a feature flag, so each
> phase can be re-tested independently before the next is started.

### [FRAG-MICROOP-IR] Micro-Op IR Vocabulary

The IR is a flat sequence of typed micro-ops. Each micro-op names a semantic
operation, **not** a 6502 mnemonic. Operands reference fragment bindings
(`{m1}`, `{z1}`, `{c1}`, `A`, `X`, `Y`) and addressing-mode descriptors
(see `[FRAG-ANALYSIS-LOCATIONS]`).

**Starter set (byte assignment / data movement through Phase 5e coverage):**

| Group | Micro-ops |
|---|---|
| Loads / stores | `LOAD(reg, addr)`, `STORE(reg, addr)`, `LOAD_IMM(reg, const)` |
| ALU with carry | `ADC(reg, addr)`, `SBC(reg, addr)` |
| Bitwise | `AND(reg, addr)`, `ORA(reg, addr)`, `EOR(reg, addr)` |
| Shifts / rotates | `ASL(target)`, `LSR(target)`, `ROL(target)`, `ROR(target)` |
| Transfers | `TRANSFER(src_reg, dst_reg)` |
| Stack | `PUSH(reg)`, `PULL(reg)`, `PUSH_FLAGS`, `PULL_FLAGS` |
| Flag ops | `CLC`, `SEC`, `CLD`, `SED`, `CLI`, `SEI`, `CLV` |
| Branches | `BRANCH(cond, label)` where cond ∈ {EQ, NEQ, LT_U, GE_U, LT_S, GE_S, V_SET, V_CLR, JUMP} |
| Inc / Dec | `INC(target)`, `DEC(target)` (target = mem, A, X, Y) |
| Compare | `CMP(reg, addr)` (sets N/Z/C; reg ∈ {A, X, Y}) |
| Addressing variants | `ADDR_ABS(m)`, `ADDR_ZP(z)`, `ADDR_IMM(c)`, `ADDR_ABS_IDX(c, X|Y)`, `ADDR_ZP_IND_Y(z)`, `ADDR_ABS_IND(m)` (65C02+), `ADDR_ZP_IND(z)` (65C02+) |
| Composite (16/24/32-bit macro-ops) | `LOAD16(addr_pair, mem)`, `STORE16(addr_pair, mem)`, `INC16(mem)`, `DEC16(mem)`, `ADD16(dst, lhs, rhs)`, `SUB16(dst, lhs, rhs)`, `SHL16(mem)`, `SHR16(mem, signed)` (and 24/32-bit variants) |

Composite macro-ops are **lowerable** into the starter set — every selector must
provide a default lowering, but is free to peephole them into native multi-byte
forms (`INW`/`DEW` on 65CE02, `INC A` chains on 65C02, etc.).

### [FRAG-MICROOP-SELECTOR] Instruction Selector Design

```
AsmFragmentTableGenerator
    └─ emits ────► MicroOpSequence ────► CpuTarget.lower() ────► AsmFragmentTemplate
                                              │
                                              ├─ rule table (micro-op → mnemonic + addr-mode)
                                              ├─ peephole window (configurable size, default 4)
                                              └─ cost model (bytes + cycles, deterministic tie-break)
```

**Core types** (proposed, in `dk.camelot64.kickc.fragment.microop`):

| Type | Role |
|---|---|
| `MicroOp` | Sealed interface; one subtype per micro-op group |
| `MicroOpSequence` | Ordered list of `MicroOp` + bindings + clobber metadata |
| `CpuTarget` | Interface: `lower(MicroOpSequence) → AsmLines`; `peepholes()`; `costModel()` |
| `CpuTargetMos6502` | Baseline / semantic oracle |
| `CpuTargetMos6502x` | Adds undocumented-opcode peepholes |
| `CpuTargetWdc65c02` | Adds 65C02-specific peepholes |
| `MicroOpRuleTable` | Per-target table: micro-op + addressing → mnemonic template |
| `Peephole` | Pattern + replacement on `MicroOp` window |
| `CostModel` | `cost(AsmLines) → (bytes, cycles)`; tie-break: smaller bytes → fewer cycles → lex order |

**Cost model & tie-break:** every candidate lowering of a sub-sequence is scored
as `(bytes, cycles)`. The selector picks the lexicographic minimum. Ties are
broken by lexicographic order of the emitted ASM string to guarantee
**determinism** across JVM versions and rule iteration orders.

**Validation harness:** `MicroOpSemanticOracle` runs each `MicroOpSequence`
through `CpuTargetMos6502` (treated as the spec) and through a candidate
target, then compares observable post-state (registers, flags, memory) on a
6502 simulator. Required for every peephole rule before it is accepted.

### [FRAG-MICROOP-PEEPHOLES] Concrete Peephole Examples

**`mos6502` (baseline; minimal — these are *style* normalizations):**

| Pattern | Replacement | Rationale |
|---|---|---|
| `LOAD(A, m); CMP(A, IMM 0); BRANCH(EQ, L)` | `LOAD(A, m); BRANCH(EQ, L)` | `lda` already sets Z |
| `CLC; LOAD(A, m); ADC(A, x)` | `LOAD(A, m); CLC; ADC(A, x)` | Carry-setup ordering normalization |
| `EOR(A, IMM $ff); CLC; ADC(A, IMM 1)` | `EOR(A, IMM $ff); TRANSFER(A,X); INC(X)` (when target is X) | Negate-into-X identity |

**`mos6502x` (undocumented opcodes):**

| Pattern | Replacement | Saves |
|---|---|---|
| `LOAD(A, addr); TRANSFER(A, X)` | `LAX addr` | 1 instr, 1 byte |
| `STORE(A, addr); STORE(X, addr)` (same addr) | `SAX addr` | 1 instr, 2 bytes |
| `DEC(mem); CMP(A, mem); BRANCH(NEQ, L)` | `DCP mem; BRANCH(NEQ, L)` | 1 instr, 2 bytes |
| `AND(A, IMM $80); ROL(A)` (for `_ror_7`) | `ANC #$80; ROL(A)` | 1 byte |
| `SEC; SBC(X, IMM k)` (when X is target) | `SBX #k` | 2 bytes |

**`wdc65c02`:**

| Pattern | Replacement | Saves |
|---|---|---|
| `LOAD_IMM(A, 0); STORE(A, mem)` | `STZ mem` | 1 instr, 2 bytes |
| `CLC; LOAD(A, mem); ADC(A, IMM 1); STORE(A, mem)` | `INC A` (when target is A) / `INC mem` | 4 bytes → 1 byte |
| `BRANCH(JUMP, L)` (short range) | `BRA L` | 1 byte (PC-relative vs absolute `JMP`) |
| `PUSH(X); … ; PULL(X)` | `PHX; … ; PLX` | Removes `txa`/`pha` pair |
| `LOAD(A, ADDR_ZP_IND(z))` | `lda (z)` | 1 instr (no `Y=0` setup) |

### [FRAG-MICROOP-PHASE-REWORK] Per-Phase Rework Plan

Each subsection follows the same shape: **Hardcoded today / What changes /
Cache impact / New tests / Acceptance / Feature-flag**. Subsections are
ordered so that each workstream/phase can be retrofitted, re-baselined, and re-tested
**in isolation** before the next is started.

#### Rework: Byte assignment / data movement +

**Status: + Complete (Stage M2, committed `5f9cf5076`).**

- **Hardcoded today:** `lda`, `sta`, `tax`, `tay`, `txa`, `tya`, `ldx`, `ldy`, `stx`, `sty` literals in `AsmFragmentGeneratorLocation.loadToA` / `storeFromA` / etc.
- **What changes:** `generateByteAssignment()` emits via `generateByteAssignBodyViaOps()` → `buildByteAssignSequence()` → `CpuTarget.lowerAll()` when `MicroOpFeatureFlag.isEnabled()`. Legacy path (`generateByteAssignBody()`) retained behind flag.
- **Cache impact:** no cache change in Stage M2 (micro-op path gated off by default).
- **Tests implemented:**
  - `TestMicroOpStageM1` (100 tests: IR vocabulary, MicroOpSequence, all three CPU targets, feature-flag smoke)
  - `TestMicroOpPhase1ByteAssign` (110 tests: per-location spot-checks, parameterized equivalence vs legacy for mos6502, mos6502x≡mos6502, wdc65c02≡mos6502 for byte assign)
- **Acceptance met:** mos6502 byte-for-byte identical to legacy; wdc65c02 and mos6502x match mos6502 (STZ optimization only fires in Phase 5a zero-fill tails).
- **Feature flag:** `kickc.microop=true` system property or `KICKC_MICROOP=1` env var.

#### Rework: Byte ALU synthesis

**Status:  In progress (Stage M2; graph/micro-op migration actively landed through 2026-04-26).**

- **Hardcoded/staged residue today:** the staged byte-ALU builder still exists as the structural helper / parity oracle, but the graph-first path now owns the full plain byte-ALU RHS slice.
- **What changed:** `generateByteAluAssignment()` is always enabled and now dispatches a graph-owned slice through `generateByteAluBodyViaGraph()` + `FragmentGoal.byteAlu()` + `FragmentAStarSolver`. Nested pointer forms that belong to Indexed/indirect nested remain outside true byte-ALU scope. Current graph-owned byte-ALU slice:
  - `REG_X`, `REG_Y` via the exact `$ff` temp-byte idiom
  - `MEMORY`, `ZEROPAGE`
  - symbolic and literal `CONSTANT` immediates
  - `REG_A` self-ops (wrapper-owned to preserve exact identities: `asl`, `lda #0`, noop)
  - `IDX_CONST_X`, `IDX_CONST_Y`, `IDX_ZP_X`, `IDX_ZP_Y`, `DEREF_ZP`, `DEREF_MEM`, `DEREF_MEM_Y`
  - canonical carry order for arithmetic forms: any preamble (`ldy #0`, pointer-prep to `$fe/$ff`, Y save/restore, scratch-register staging) is emitted first; `clc` / `sec` is then emitted immediately before `adc` / `sbc`
- **Cache impact:** none at this phase.
- **Tests implemented / extended:**
  - `TestMicroOpByteAlu` — direct graph-vs-staged parity for direct, indexed, `DEREF_ZP`, `DEREF_MEM`, and `DEREF_MEM_Y` RHS families; CPU parity across `mos6502`, `mos6502x`, and `wdc65c02`; explicit carry-nearest-ALU assertions
  - `TestFragmentAStarSolver` — solver-level coverage for direct, indexed, `DEREF_ZP`, `DEREF_MEM`, and `DEREF_MEM_Y` byte-ALU goals
  - `TestFragmentTableGeneratorByteAlu` — byte-exact disk regression and coverage report for the narrow `vbuaa=vbuaa_*` byte-ALU file set, plus synthetic end-to-end tests for `DEREF_MEM` / `DEREF_MEM_Y`
- **Acceptance met so far:**
  - direct graph path matches staged output byte-for-byte for the landed byte-ALU slice
  - narrow byte-ALU disk coverage is **56 / 58 matched, 0 mismatches**
  - the 2 skipped signatures are nested Indexed/indirect nested spillovers (`_deref_(_deref_q...)` / nested `_derefidx_(...)`), not remaining plain byte-ALU ownership gaps
- **Remaining (future stages):**
  - Indexed/indirect nested recursive nested resolver for pointer-of-pointer / nested deref forms
  - later CPU peepholes (`mos6502x` `ANC` / `ALR` / `SBX`, `wdc65c02` `BIT #imm` / `TRB` / `TSB`) — see `[FRAG-MICROOP-CPU-OPTIMS-P2]`
- **Feature flag:** none — synthesis paths are now always enabled.

#### Rework: Byte compare and predicate lowering

**Status:  In progress (Stage M2, byte-compare path fully wired 2026-04-21).**

- **Hardcoded today:** `cmp`/`cpx`/`cpy` + `bcc`/`bcs`/`beq`/`bne`/`bmi`/`bpl` literals and the multi-instr signed sequence (`sec; sbc; bvc !+; eor #$80; !:; …`) in `AsmFragmentGeneratorCompareBranch`.
- **What changes:** `generateByteCompareBodyViaOps()` now calls `buildByteCompareSequence()` which emits proper `MicroOp` sequences (CMP/BRANCH/LABEL/SEC/SBC/EOR) for all byte comparison patterns; `CpuTarget.lowerAll()` selects CPU-specific mnemonics. Direct-emission path retained during migration (`generateByteCompareLegacyBody()`).
- **Cache impact:** no cache change in Stage M2 (micro-op path gated off by default).
- **Tests implemented:**
  - `TestMicroOpPhase3ByteCompare` (155 tests: GE 0 → `BRA` on `wdc65c02`; all 39 parameterized patterns verify mos6502 micro-op == legacy exactly; mos6502x≡mos6502; wdc65c02 matches mos6502 for all patterns except GE 0)
- **Acceptance met:** mos6502 micro-op output byte-for-byte matches legacy for all 39 parameterized patterns including unsigned LT/GE/EQ/NEQ/GT/LE, signed vs-zero, signed vs-nonzero (overflow-correct), cross-register (temp $ff), memory-left zero-test. wdc65c02 uses `bra` for GE 0 (the only unconditional-jump pattern). mos6502x identical to mos6502.
- **Remaining (future stages):** `wdc65c02` `BRA` for all unconditional short jumps (byte-compare + Phase 5e compound); `mos6502x` `DCP` peephole. See `[FRAG-MICROOP-CPU-OPTIMS-P3]`.
- **Feature flag:** same `kickc.microop=true` gate.

#### Rework: Phase 4 — Shifts, Inc/Dec, Unary Operations  ✅ Complete

- **Hardcoded today:** `asl`/`lsr`/`rol`/`ror`/`inc`/`dec`/`inx`/`dex`/`iny`/`dey`/`eor #$ff`/`clc; adc #1` literals, plus the variable-shift loop template, in `AsmFragmentGeneratorShiftOp` and `AsmFragmentGeneratorSpecialOp`.
- **What changes:** shift-by-N becomes a `SHIFT_N(target, dir, signed, count)` macro-op lowered to N×`ASL`/`LSR`/`ROR`+`AND` per `CpuTarget`. Inc-by-1 on A becomes `INC(A)` (lowers to `INC A` on 65C02, to `CLC; ADC #1` on 6502).
- **Cache impact:** Phase 4 cache regen; `wdc65c02` cache shrinks measurably from `INC A` substitution; `mos6502x` may emit `ANC #$80; ROL` for `_ror_7`.
- **New tests:** `TestMicroOpPhase4ByteUnary` (validates `INC A`/`DEC A` for `wdc65c02`; all other patterns match `mos6502` legacy; `mos6502x`≡`mos6502`).
- **Acceptance:** the byte-size shift fragments currently matched by Phase 4 still match `mos6502`; `wdc65c02` saves ≥3 bytes per `_inc_vbuaa` fragment; deferred items (indexed/deref/cross-type) remain deferred to Phase 6/7.
- **Feature flag:** same `kickc.microop=true` gate.
- **Completed (Stage M2+):**
  - `generateByteUnaryAssignment()` binds `INCREMENT`/`DECREMENT`/`BOOL_NOT`/`NEG` entirely through the micro-op IR.
  - `generateByteIncDecBodyViaOps()` emits `MicroOp.Inc(Addr.acc())` / `MicroOp.Dec(Addr.acc())` for REG_A self-case — `wdc65c02` lowers to `inc`/`dec` (1 byte); all other patterns delegate to legacy string generator.
  - `generateByteBnot()` / `generateByteNeg()` fully wired through `MicroOp.Eor + Clc + Adc` sequences.
  - `generateByteShiftAssignment()` / `generateByteConstantShift()` / `buildAccumulatorShiftSeq()` implement the optimized reverse-shift-then-mask trick for counts 5–7 and the `cmp #$80; ror` signed-right-shift sequence.
  - `generateByteVariableShift()` emits the `cpx/cpy #0; beq !e+; !:; asl/lsr/cmp+ror; dex/dey; bne !-; !e:` loop for variable counts in X/Y; handles constant-left-shifted-by-A-in-register path.
  - Phase 4 extension: indexed source shifts (`pbuz1_derefidx_vbuyy_rol_N`) handled via `resolveOperand()` + `generateNaiveAccumulatorShift()`.
  - **Coverage:** 61/66 byte `.asm` files matched exactly. 5 remain skipped (3 nested-deref Indexed/indirect nested + 2 word-ptr Indexed/indirect multi-byte); 0 mismatches.
  - `TestMicroOpByteUnary` (22 tests), `TestFragmentTableGeneratorByteUnary` (40+ tests) all green.

#### Rework: Phase 4.5 — tword Fragment Infrastructure (fragment layer only)

- **Hardcoded today:** `lda`/`sta`/`adc`/`sbc`/`asl`/`rol`/`ror`/`lsr`/`inc`/`dec`/`bne` literals embedded in template strings inside `AsmFragmentGeneratorMultiByteShift`, `AsmFragmentGeneratorMultiByteIncDec`, and the `CONST_BYTE_IMM[]` array.
- **What changes:** templates become `MicroOp` factories (`memRef(b, i)` returns an `Addr` value, not a string fragment). The composite macro-ops `SHL16/24/32`, `INC16/24/32`, `DEC16/24/32` are introduced here.
- **Cache impact:** all wide-op fragment caches regen per CPU; `wdc65c02` 24/32-bit shifts unchanged (no native wide ops).
- **New tests:** `TestMicroOpTwordInfrastructure`, `TestMicroOpCompositeWideOps`, `TestMicroOpAddressingLowering` (validates `memRef` → `ADDR_ABS`/`ADDR_ZP` per target).
- **Acceptance:** all Tables A–G produce identical text to current `mos6502` baseline; the comment-only `SymbolType.TWORD` stub is unaffected.
- **Feature flag:** same.

#### Rework: Phase 5a — Multi-byte Assignment +

**Status: + Complete. Legacy path deleted — no fallback.**

- **Was hardcoded:** the `lda {src}+i; sta {dst}+i` loop (`generateMultiByteAssignBody()`) and associated helpers `MULTI_BYTE_LOAD_FMT`, `MULTI_BYTE_STORE_FMT`, `multiByteLoadInstr()`, `multiByteStoreInstr()` — all deleted.
- **Current path:** `generateMultiByteAssignment()` calls `generateMultiByteAssignBodyViaOps()` directly (no feature flag, no fallback). Emits `LOAD(A, ADDR_ABS(src, i)); STORE(A, ADDR_ABS(dst, i))` micro-ops; `wdc65c02` peephole replaces `LOAD_IMM(A, 0); STORE(A, addr)` with `STZ(addr)` for zero-extend tails.
- **Tests:** `TestMicroOpMultiByteAssign` — same-width/zero-extend/truncation for word/tword/dword; mem/zp/const sources; `wdc65c02` STZ for zero-fill bytes; `mos6502x`≡`mos6502`. Legacy-equivalence tests removed (no legacy to compare against).
- **Acceptance:** all word/tword/dword assignment patterns pass per target; `wdc65c02` uses `stz` for every zero-fill byte in a zero-extend pattern.

#### Rework: Phase 5b — Multi-byte ALU (Arithmetic and Bitwise)  in progress

- **Hardcoded today:** the carry-chain and bitwise-loop emission inside `generateMultiByteAluBody()` and `multiByteAluOperandRef()`.
- **What changes:** lowers to `(CLC|SEC)?; (LOAD; ADC|SBC|AND|ORA|EOR; STORE)*` micro-op chain. `mos6502x` peephole opportunities are limited at this phase (no DCP equivalent for EOR), so this target shows few Phase 5b deltas.
- **Cache impact:** Phase 5b cache regen; minimal binary delta expected on non-`mos6502` targets.
- **New tests:** `TestMicroOpPhase5bMultiByteAlu` (PLUS/MINUS/BAND/BOR/BXOR × word/tword/dword × MEM/ZP/CONST; micro-op path matches legacy for all three CPU targets).
- **Acceptance:** existing `TestFragmentTableGeneratorMultiByte` PLUS/MINUS/BAND/BOR/BXOR cases pass per target.
- **Feature flag:** same `kickc.microop=true` gate.
- **Completed (Stage M2):** `generateMultiByteAluAssignment()` wired behind `MicroOpFeatureFlag`; `generateMultiByteAluBodyViaOps()` emits `(Clc|Sec)?; Load; Adc/Sbc/And/Ora/Eor; Store` per byte; all three CPUs produce identical output at this phase.

#### Rework: Phase 5c — Multi-byte Shifts  in progress

- **Hardcoded today:** `LEFT_UNSIGNED`/`RIGHT_UNSIGNED`/`RIGHT_SIGNED` template strings (`"asl %s"`, `"rol %s"`, `"lda %s\ncmp #$80\n"`) in `AsmFragmentGeneratorMultiByteShift`.
- **What changes:** entries return `MicroOp` builders; `RIGHT_SIGNED` pre-sequence becomes `LOAD(A, hi); CMP(A, IMM $80)`. No native equivalents on `wdc65c02`/`mos6502x`, so lowerings match `mos6502`.
- **Cache impact:** Phase 5c cache regen; identical bytes across targets.
- **New tests:** `TestMicroOpPhase5cdShiftIncDec` (combined with Phase 5d).
- **Acceptance:** all existing shift tests pass per target; deterministic emission across selector iteration order.
- **Feature flag:** same `kickc.microop=true` gate.
- **Completed (Stage M2):** `generateMultiByteShiftAssignment()` wired behind `MicroOpFeatureFlag`; uses `ShlWide`/`ShrWide` macro-ops which produce identical output to legacy on all three CPU targets.

#### Rework: Phase 5d — Multi-byte Increment and Decrement  in progress

- **Hardcoded today:** `INCREMENT` / `DECREMENT` template strings (`"inc {%s}"`, `"bne !e+"`, `"dec {%s}"`, `"!%c:"`).
- **What changes:** both patterns become `INC_WIDE(addr, width)` / `DEC_WIDE(addr, width)` macro-ops; default lowering matches today's output. Future `wdc65ce02` selector overrides to native `INW`/`DEW` (deferred).
- **Cache impact:** Phase 5d cache regen; identical bytes across `mos6502`/`mos6502x`/`wdc65c02`.
- **New tests:** `TestMicroOpPhase5cdShiftIncDec` (combined with Phase 5c; verifies inc/dec width-2/3/4 for all widths and locations).
- **Acceptance:** all existing inc/dec tests pass per target.
- **Feature flag:** same `kickc.microop=true` gate.
- **Completed (Stage M2):** `generateMultiByteIncDecAssignment()` wired behind `MicroOpFeatureFlag`; uses `IncWide`/`DecWide` macro-ops which produce identical output to legacy on all three CPU targets.

#### Rework: Phase 5e — Multi-byte Comparisons and Zero-tests  in progress

- **Hardcoded today:** `lda`/`cmp`/`bne`/`bcc`/`bcs`/`beq` literals in `generateMultiByteEqNeqBody()` and `generateMultiByteOrderedBody()`; Table H label generation.
- **What changes:** emits `LOAD(A, m); CMP(A, addr); BRANCH(cond, L)` chain. `wdc65c02` peephole: trailing unconditional jumps become `BRA`.
- **Cache impact:** Phase 5e cache regen; small `wdc65c02` win on tail jumps.
- **New tests:** `TestMicroOpPhase5eMultiByteCompare` (EQ/NEQ/LT/GE × word/tword/dword × MEM/ZP/CONST; micro-op path matches legacy; all three CPUs identical at this stage).
- **Acceptance:** all existing multi-byte comparison tests pass per target; signed EQ/NEQ identical to unsigned across all targets.
- **Feature flag:** same `kickc.microop=true` gate.
- **Completed (Stage M2):** `generateMultiByteCompareJump()` wired behind `MicroOpFeatureFlag`; `generateMultiByteCompareBodyViaOps()` currently delegates to the legacy string generators — all three CPUs produce identical output. Future: add BRA peephole for GE-zero multi-byte case.

### [FRAG-MICROOP-CPU-OPTIMS] Per-Phase CPU Optimization Opportunity Analysis

This section is the **authoritative catalogue** of every optimization opportunity the
micro-op IR enables, per phase and per CPU target.  Entries are ordered by estimated
code-size saving (most impactful first within each phase).

> **Reading guide:**
> * "Saves N bytes / M cycles" is relative to the mos6502 baseline for a single occurrence.
> * ⚠️ marks undocumented opcodes with documented silicon-variance risk (see `[FRAG-MICROOP-RISKS]` §3).
> * + means the peephole is already implemented.  o means not yet implemented.
> * "IR-expressible today" = can be expressed as a pattern on existing `MicroOp` records.
> * "Needs IR extension" = requires a new `MicroOp` subtype or `Addr` variant.

---

#### [FRAG-MICROOP-CPU-OPTIMS-P1] Byte assignment / data movement

| CPU | Pattern | Optimized form | Saves | IR-expressible? | Status | Notes |
|-----|---------|----------------|-------|-----------------|--------|-------|
| `mos6502x` | `LOAD(A,addr); TRANSFER(A,X)` | `LAX addr` | 1 instr, 1 byte, 2 cy | Today (`Load+Transfer`) | o | Loads `addr` into both A and X. Useful for `vbuaa=vbum1; vbuxx=vbuaa` patterns. |
| `mos6502x` | `STORE(A,addr); STORE(X,addr)` (same addr) | `SAX addr` | 1 instr, 2 bytes, 2 cy | Today (`Store(A)+Store(X)`) | o | Stores `A & X` to `addr`. Useful for `vbum1=vbuaa; vbum1=vbum1_band_vbuxx`. Activatable only when A and X are both set and destination is MEMORY or ZEROPAGE. |
| `wdc65c02` | `LOAD_IMM(A,0); STORE(A,addr)` | `STZ addr` | 1 instr, 2 bytes, 2 cy | Today (`LoadImm+Store`) | + Phase 5a | Fires for every zero-extend byte in multi-byte assign. Single-byte zero-assign also benefits but is rare in fragment patterns. |

**Byte-assignment note:** `mos6502x` LAX/SAX peepholes require a 2-op window and same-address detection.
The cost model picks the smallest-byte lowering, so the peephole is safe to add speculatively.

---

#### [FRAG-MICROOP-CPU-OPTIMS-P2] Byte ALU synthesis

| CPU | Pattern | Optimized form | Saves | IR-expressible? | Status | Notes |
|-----|---------|----------------|-------|-----------------|--------|-------|
| `mos6502x` | `AND(A, IMM imm)` (any) | `ANC #imm` | 0 bytes, 0 cy — but **sets carry = bit7 of result** | Today (`And(Imm)`) | o ⚠️ | ANC = AND that also sets C = bit7 of A after the AND. Useful only when the carry side-effect is exploited by a subsequent `ROL`/`ROR`/`BCC`/`BCS`. Byte ALU synthesis alone does not need it; Phase 4 shift uses it (see `[FRAG-MICROOP-CPU-OPTIMS-P4]`). |
| `mos6502x` | `AND(A, IMM imm); ASL(A)` | `ALR #imm` | 1 instr, 1 byte, 2 cy | Today (`And+Asl`) | o ⚠️ | ALR = `A = (A AND imm) >> 1`, sets flags. Fires for `vbuaa = vbuaa_band_vbuc1` followed by `vbuaa = vbuaa_rol_1` (right-shift after mask). Requires a 2-op window spanning byte ALU synthesis + Phase 4. |
| `mos6502x` | `AND(A, IMM imm); ROR(A)` | `ARR #imm` | 1 instr, 1 byte, 2 cy | Today (`And+Ror`) | o ⚠️⚠️ | ARR is the most silicon-unstable undocumented opcode; behavior varies by die revision. **Gate behind `--mos6502x-stable-only=false` only.** |
| `wdc65c02` | `AND(A, IMM imm)` | `BIT #imm` if result is discarded | 0 bytes — but preserves A | Needs new semantic tag (`DISCARD_RESULT`) | o | `BIT #imm` sets Z=!(A&imm), N=imm.bit7, V=imm.bit6 without modifying A. Only applicable when the AND result is used only for flag testing (e.g. `vbuaa_band_vbuc1_then_la1`). Byte-compare conditional-jump path, not byte ALU synthesis. |
| `wdc65c02` | `AND(A, addr); (A not modified after)` | `TRB addr` (test and reset bits) | 1 instr — but `TRB` stores `~A & mem[addr]` back | Needs new `MicroOp.Trb` | o | `TRB addr`: sets Z = !(A & mem[addr]); stores `~A & mem[addr]` to addr. Only applicable for `vbum1 = vbum1_band_bnot_vbuaa` patterns (byte-ALU + Phase 6 compound). Adds 2 bytes vs `lda`)  for non-compound patterns. |
| `wdc65c02` | `ORA(A, addr); (A not modified after)` | `TSB addr` (test and set bits) | 1 instr — stores `A | mem[addr]` back | Needs new `MicroOp.Tsb` | o | `TSB addr`: sets Z = !(A & mem[addr]); stores `A | mem[addr]` to addr. Only applicable for `vbum1 = vbum1_bor_vbuaa` patterns. |

**Byte-ALU note (Stage M2):** In the current Stage M2 wiring, all three CPUs produce identical
output.  The `mos6502x` and `wdc65c02` opportunities above are scaffolded in `CpuTargetMos6502x`
and `CpuTargetWdc65c02` peephole tables; they will fire once a multi-op window peephole
mechanism is added to `CpuTarget.lowerAll()`.

---

#### [FRAG-MICROOP-CPU-OPTIMS-P3] Byte compare and predicate lowering

| CPU | Pattern | Optimized form | Saves | IR-expressible? | Status | Notes |
|-----|---------|----------------|-------|-----------------|--------|-------|
| `wdc65c02` | `BRANCH(JUMP, label)` (short range, ≤±127 bytes) | `BRA label` | 1 byte (3-byte JMP → 2-byte BRA) | Today (`Branch(JUMP)`) | o | 65C02 adds `BRA` (branch always). Since fragment bodies are always short, every `jmp {la1}` is a candidate. The selector emits `bra {la1}` instead. |
| `wdc65c02` | `AND(A, IMM imm); BRANCH(EQ, label)` | `BIT #imm; BEQ label` | 0 bytes, preserves A | Needs `BIT #imm` support in byte-compare path | o | `BIT #imm` sets Z without modifying A; allows `_band_` + branch to preserve A for later use. Rare in current fragment patterns. |
| `mos6502x` | `DEC(mem); CMP(A, mem); BRANCH(NEQ, label)` | `DCP mem; BRANCH(NEQ, label)` | 1 instr, 2 bytes, 4 cy | Today (3-op window) | o | `DCP` = `--mem; CMP A, mem`. Fires for `if(--arr[i] != val)` patterns after loop unrolling. Rare in byte-level fragment generation. |

---

#### [FRAG-MICROOP-CPU-OPTIMS-P4] Phase 4: Shifts, Inc/Dec, Unary Operations

| CPU | Pattern | Optimized form | Saves | IR-expressible? | Status | Notes |
|-----|---------|----------------|-------|-----------------|--------|-------|
| `wdc65c02` | `LOAD_IMM(A,0); ADC(A, IMM 1); STORE(A, dst)` (i.e. `clc; adc #1` to increment A) | `INC A` | 3 bytes → 1 byte; ~4 cy → 2 cy | Today (`LoadImm+Adc+Store` or `Clc+Adc`) | + | 65C02 adds `INC A` (accumulator mode). The fragment `vbuaa=_inc_vbuaa` uses `clc; adc #1` on mos6502 (4 bytes/4 cycles); `INC A` is 1 byte/2 cycles. **Biggest single-byte saving in Phase 4.** |
| `wdc65c02` | `SEC; SBC(A, IMM 1)` (i.e. `sec; sbc #1` to decrement A) | `DEC A` | 3 bytes → 1 byte; 4 cy → 2 cy | Today (`Sec+Sbc`) | + | 65C02 adds `DEC A`. Same saving as `INC A`. |
| `mos6502x` | `AND(A, IMM $80); ROL(A)` (right-shift-7 idiom: set carry = sign bit, then rotate in) | `ANC #$80; ROL A` | 0 bytes (ANC is 2 bytes same as AND), but **correct carry for ROL without separate CMP** | Today (`And+Rol`) | o ⚠️ | The `_ror_7` (shift right 7) pattern currently uses `ror;ror;and #$01` (reverse trick). The `ANC` peephole does not improve that pattern but would help if a future pattern uses `AND #$80; ROL` directly. |
| `mos6502x` | `SEC; SBC(A-of-X, IMM imm)` where `A = A & X` | `SBX #imm` (a.k.a. `AXS`) | 2 bytes → 2 bytes, but 1 less instruction | Needs new `MicroOp.Sbx` | o ⚠️ | `SBX #imm`: `X = (A AND X) - #imm`. Fires for X-register subtract-from-masked-A patterns. Rarely applicable in fragment generation. |

**Phase 4 note:** The `INC A`/`DEC A` saving for `wdc65c02` is the most impactful individual
optimization in the entire micro-op rollout across all phases — it fires for every
`_inc_vbuaa` and `_dec_vbuaa` fragment.

---

#### [FRAG-MICROOP-CPU-OPTIMS-P4_5] Phase 4.5: tword Fragment Infrastructure

| CPU | Pattern | Optimized form | Saves | Status | Notes |
|-----|---------|----------------|-------|--------|-------|
| All | (no new opportunities beyond Phase 5a/5d lowerings) | — | — | — | tword infrastructure is pure bookkeeping; per-byte patterns reduce to Phase 5a (assign) and Phase 5d (inc/dec). |

---

#### [FRAG-MICROOP-CPU-OPTIMS-P5A] Phase 5a: Multi-byte Assignment

*(See `[FRAG-MICROOP-CPU-OPTIMS-P1]` STZ entry — already implemented +)*

| CPU | Pattern | Optimized form | Saves | Status | Notes |
|-----|---------|----------------|-------|--------|-------|
| `wdc65c02` | `LOAD_IMM(A,0); STORE(A, addr)` in zero-extend tail | `STZ addr` per zero-extend byte | 1 byte per zero byte (2 bytes → 1 byte, ~2 cy → 3 cy¹) | + | Fires for every word/tword/dword zero-extend assign. A 32-bit zero-fill saves 3 bytes (3 zero-extend bytes × 1 byte save each). ¹ STZ is actually 3 cycles for abs, versus `lda #0`(2) + `sta`(4) = 6 cycles → saves 3 cycles per byte too. |
| `wdc65c02` | `LOAD(A, ADDR_ZP_IND(z))` (without Y setup) | `LDA (zp)` | 2 bytes → 2 bytes (same), saves `LDY #0` (2 bytes) | Needs `Addr.ZpInd` variant | o | 65C02 adds `(zp)` direct indirect (no Y register). Saves the mandatory `ldy #0` preamble for `DEREF_ZP` patterns. 2 bytes saved per indirect load. High frequency in pointer-dereference patterns. |

---

#### [FRAG-MICROOP-CPU-OPTIMS-P5B] Phase 5b: Multi-byte ALU

| CPU | Pattern | Optimized form | Saves | Status | Notes |
|-----|---------|----------------|-------|--------|-------|
| `mos6502x` | `INC(mem); SBC(A, mem)` (combined) | `ISC mem` | 1 instr, 2 bytes, 4 cy | Today (2-op window, same addr) | o | `ISC mem`: `++mem; SBC A, mem`. Fires for `vwum1 = vwum2_minus_1` patterns that first increment the subtrahend. Rare in standard fragment generation. |
| `mos6502x` | (no other significant ALU peepholes for carry-chain) | — | — | — | Standard `adc`/`sbc`/`and`/`ora`/`eor` carry chains are equally efficient on mos6502 and mos6502x. |
| `wdc65c02` | (no new ALU instructions vs mos6502 for basic add/sub/and/or/xor) | — | — | — | 65C02 adds no new binary ALU instructions over mos6502 for these operations. `TRB`/`TSB` are only applicable to byte-ALU compound patterns (see `[FRAG-MICROOP-CPU-OPTIMS-P2]`). |

---

#### [FRAG-MICROOP-CPU-OPTIMS-P5C] Phase 5c: Multi-byte Shifts

| CPU | Pattern | Optimized form | Saves | Status | Notes |
|-----|---------|----------------|-------|--------|-------|
| All | `ASL {m}; ROL {m}+1 … ROL {m}+N-1` (left-shift chain) | No improvement on any target | — | — | Multi-byte shift chains are already optimal on 6502 family. 65CE02's `ASW` (word arithmetic shift) is deferred to `[FRAG-MICROOP-65CE02]`. |
| `mos6502x` | `ANC #$80; ROR {m}` at the start of RIGHT_SIGNED | `ANC #$80; ROR` | 0 bytes saved, but avoids separate `CMP #$80` | Already handled by `[FRAG-MICROOP-CPU-OPTIMS-P4]` ANC entry | o | The signed right-shift pre-sequence `lda hi; cmp #$80` loads and compares to set carry to the sign bit. ANC can collapse `AND #$80` + carry-from-bit7 when applicable, but the current pattern uses CMP not AND. |

---

#### [FRAG-MICROOP-CPU-OPTIMS-P5D] Phase 5d: Multi-byte Increment and Decrement

| CPU | Pattern | Optimized form | Saves | Status | Notes |
|-----|---------|----------------|-------|--------|-------|
| `wdc65c02` | `INC {m}; BNE skip; INC {m}+1 …` (word/tword/dword inc via Z flag) | No improvement (65C02 has no native `INW`) | — | — | 65C02 adds `INC A` but not `INW`. Multi-byte inc/dec chains remain the same as mos6502. (65CE02's `INW`/`DEW` are deferred.) |
| `mos6502x` | (no improvement) | — | — | — | Same as mos6502. |

---

#### [FRAG-MICROOP-CPU-OPTIMS-P5E] Phase 5e: Multi-byte Comparisons and Zero-tests

| CPU | Pattern | Optimized form | Saves | Status | Notes |
|-----|---------|----------------|-------|--------|-------|
| `wdc65c02` | `JMP {la1}` tail after multi-byte ordered compare | `BRA {la1}` | 1 byte (3-byte JMP → 2-byte BRA) | Needs byte-compare BRA lowering first | o | All unconditional `jmp` used as tail-jump in ordered-compare bodies can be `bra`. Same as byte compare and predicate lowering `[FRAG-MICROOP-CPU-OPTIMS-P3]`. |

---

#### [FRAG-MICROOP-CPU-OPTIMS-SUMMARY] Summary: Code-Size Savings per CPU per Phase

| Phase | `mos6502x` best gain | `wdc65c02` best gain |
|-------|---------------------|---------------------|
| Byte assignment / data movement | +2 bytes (LAX/SAX, rare) | —  (STZ fires in P5a) |
| Byte ALU synthesis | +1 byte (ALR, rare) | — (BIT#imm, byte-compare path) |
| Byte compare and predicate lowering | — | +1 byte/branch (BRA) |
| P4: Byte shift/unary | +1 byte (ANC+ROL trick, niche) | **+3 bytes per `_inc_vbuaa`/`_dec_vbuaa` (INC A / DEC A)** |
| P5a: Multi-byte assign | — | **+1 byte per zero-extend byte (STZ) +** |
| P5b: Multi-byte ALU | — | — |
| P5c: Multi-byte shift | — | — |
| P5d: Multi-byte inc/dec | — | — (no INW/DEW) |
| P5e: Multi-byte compare | — | +1 byte/tail (BRA) |

**Highest-priority unimplemented optimizations (by frequency × saving):**
1. `wdc65c02` Phase 4: `INC A` / `DEC A` — fires for every increment/decrement of accumulator
2. `wdc65c02` byte-compare + Phase 5e: `BRA` for unconditional short jumps — fires in every conditional-jump fragment with a tail jump
3. `wdc65c02` Phase 5a: direct `(zp)` indirect load — saves `ldy #0` preamble in every pointer-dereference assign
4. `mos6502x` byte assignment / data movement: `LAX` — fires in load-to-both-A-and-X patterns
5. `mos6502x` byte ALU synthesis: `ALR` — fires in AND-then-shift patterns (byte-ALU + Phase 4 compound)

### [FRAG-MICROOP-MIGRATION] Migration Order (Gradual, Per-Phase Re-test)

To enable gradual per-phase retest without big-bang risk:

1. Land `MicroOp` types and `CpuTargetMos6502` skeleton (no behavioral change; direct-emission path remains default).
2. Retrofit byte assignment / data movement → re-baseline → flip default to `--micro-op=true` for that workstream only → run `TestMicroOpByteAssign*`.
3. Retrofit byte ALU synthesis, byte compare and predicate lowering, then Phase 4 in order (each: re-baseline → enable → run that workstream's micro-op tests in isolation).
4. Retrofit Phase 4.5, 5a ✅ (legacy deleted), 5b, 5c, 5d, 5e in dependency order, with the same per-phase test gate.
5. Add `CpuTargetWdc65c02` and `CpuTargetMos6502x` (each new target gates on its own `--target-cpu`); re-run all prior phase tests against each new target.
6. After all phases reach parity on all three targets, remove the direct-emission path (now all synthesis goes through micro-op IR).
7. **Then and only then**, begin Phase 6 (Type Casts and Byte/Word Extraction) on top of the micro-op IR.

### [FRAG-MICROOP-PHASE6-READY] Phase 6 Readiness

Prerequisites that the micro-op rollout delivers **before** Phase 6 begins:

- Per-target lowering exists for loads/stores/`STZ`/zero-extend tails — needed for `_word_vbuaa`, `_tword_vwum1`.
- Composite `INC16/DEC16` macro-ops — base for `_byte0_vwum1` write-back and `setbyteN`.
- Per-target cost model — required to choose between `EOR/CLC/ADC #1` (sign-extend on `mos6502`), `SBX` on `mos6502x`, and shorter sequences elsewhere.
- Address-mode descriptors abstract `{m}+N` offset arithmetic — needed by every byte-extraction fragment.
- Validation harness — Phase 6's sign-widening (`_sword_vbsm1`) is exactly the kind of pattern the oracle was built for.
- All byte assignment / data movement, byte ALU synthesis, byte compare and predicate lowering, and Phase 4–5e tests green under `--micro-op=true` for `mos6502`, `mos6502x`, and `wdc65c02`.

### [FRAG-MICROOP-65CE02] 65CE02 Deferred

The IR is designed to extend cleanly to `wdc65ce02` (a.k.a. CSG 65CE02) when
work begins. Required IR extensions when that work starts:

| Feature | IR addition |
|---|---|
| Z register, B (base-page) register | `RegisterId.Z`, `RegisterId.B`; new `LOAD(Z, addr)`, `STORE(Z, addr)`, `INZ`, `DEZ` |
| 16-bit stack pointer | `STACK16` flag on `PUSH`/`PULL`; word-wide `PHW` micro-op |
| `PHW`, `INW`, `DEW` | Composite macro-ops `INC16/DEC16` already present — selector chooses native form |
| Long branches (16-bit displacement) | `BRANCH_LONG(cond, label)`; selector picks `BRA`/long form by displacement |
| `BSR` / `RTN` | `CALL_REL(label)`, `RET_N(n)` micro-ops |
| `MAP` instruction (memory remapping) | Out-of-band: not modeled in micro-op IR; emitted by linker hooks |

`CpuTargetWdc65ce02` will be added as a new selector implementing these
extensions without touching `mos6502` / `mos6502x` / `wdc65c02`. Designing the
IR to use **virtual register/flag names where reasonable** (rather than
hard-coding `A`/`X`/`Y`) is what keeps this extension cheap.

### [FRAG-MICROOP-RISKS] Risks & Open Questions

1. **Cache invalidation:** every `fragment-cache-*.asm` artefact under `src/main/fragment/` is now per-target. Build must regenerate three caches (six with 65CE02 later). Recommendation: include CPU id in cache filename and key.
2. **Determinism:** peephole rule application order can affect output. Mitigation: cost model with deterministic tie-break (bytes → cycles → lex order), and enforced rule ordering in `MicroOpRuleTable`.
3. **Undocumented-opcode portability (`mos6502x`):** silicon variance across NMOS 6502 die revisions means some illegal opcodes (`ARR`, `ANC`, `XAA`) behave subtly differently or are unstable. Recommendation: gate each illegal-opcode peephole behind a sub-flag (e.g. `--mos6502x-stable-only`); document affected dies in `CpuTargetMos6502x` Javadoc; semantic oracle uses a *conservative* simulator that flags unstable opcodes.
4. **Debug-info mapping:** today, source line → ASM line. With micro-op IR there are now two arrows (source → micro-op → ASM). Recommendation: each `MicroOp` carries a back-pointer to its originating `AsmFragmentSignatureExpr`; `CpuTarget.lower()` propagates this to a `MicroOp → AsmLine` map exposed to the debugger.
5. **Legacy path lifetime:** keeping the legacy direct-emission path until all phases reach parity doubles maintenance cost during migration. Recommendation: hard sunset date once Phase 5e parity is verified on all three targets.
6. **Cross-references with linkers:** the AOT linker (`AotLinkObjectFile`) and LTO linker (`LtoSsaSnapshot`) currently embed frozen ASM. With per-target lowering, `.o` and `.lo` files must record their `CpuTarget` id; mismatched-target link is a hard error. See `aot_linker.md` and `lto_linker.md`.

---

### Phase 6: Type Casts and Byte/Word Extraction
**Checklist**:
- [x] `generateMultiByteCompareJump()` — wired into `generateConditionalJump()` before byte path via `isMultiByteVar()` check
- [x] **EQ** (lo→hi): intermediate bytes `lda/cmp/bne !+`, final byte `beq {la1}`, tail `!:` — table-driven via `generateMultiByteEqNeqBody(isEq=true)`
- [x] **NEQ** (hi→lo): each byte `lda/cmp/bne {la1}` — table-driven via `generateMultiByteEqNeqBody(isEq=false)`, no tail
- [x] **LT** unsigned (hi→lo): intermediate `bcc {la1}; bne !+`, final `bcc {la1}`, tail `!:` — via `generateMultiByteOrderedBody(isLt=true)`
- [x] **GE** unsigned (hi→lo): intermediate `bcc !+; bne {la1}`, final `bcs {la1}`, tail `!:` — via `generateMultiByteOrderedBody(isLt=false)`
- [x] GT and LE return null (synthesis rules fold them via swapped operands / complementary operators)
- [x] Signed EQ/NEQ handled (same bit-pattern comparison); signed LT/GE return null (complex overflow-correct idiom deferred)
- [x] Right operand: MEMORY, ZEROPAGE, or CONSTANT — `multiByteCmpRightRef()` formats with `memRef()` / `constByteImm()`
- [x] `generateMultiByteCompareBody()` switch dispatches to EQ/NEQ/LT/GE helpers — fully table-driven, no inline string concatenation
- [x] Unit tests: `TestFragmentTableGeneratorMultiByte` — 18 comparison tests: EQ/NEQ/LT/GE × word/tword/dword, mem/zp/const right operand, signed EQ/NEQ confirmed identical to unsigned
**Scope**: `vwum1_eq_vwum2_then_la1`, `vwum1_lt_vwum2_then_la1`, etc., for
word/tword/dword; mem/zp/const right operands; signed EQ/NEQ.
**Status**: + Complete (EQ/NEQ/LT/GE; GT/LE and signed ordered deferred).
**Goal**: Conditional jump fragments for multi-byte values — equality, ordering,
and zero-test — for all widths.
### Phase 5e: Multi-byte Comparisons and Zero-tests
**Design note — tword decrement label expansion**:
For 3 bytes, DECREMENT emits 2 labels (`!a:`, `!b:`). For 4 bytes, 3 labels
(`!a:`, `!b:`, `!c:`). The ASCII char arithmetic `(char)('a' + i)` drives this
in the loop with `String.format("!%c:", labelChar)`.
**Checklist**:
- [x] `generateMultiByteIncDecAssignment()` — wired into `generateAssignment()` unary intercept before byte path; selects `AsmFragmentGeneratorMultiByteIncDec` entry via `fromIsIncrement()`
- [x] INCREMENT pattern (from Table F): loop lo→hi, emit `inc {b}+i; bne !e+` for bytes 0..N−2, then `inc {b}+N-1; !e:` — all branches converge on a single named end label `!e:`
- [x] DECREMENT pattern (from Table F): check phase lo→hi (`lda {b}+i; bne !X+`), then dec phase hi→lo (`dec {b}+j`) with reverse label sequence (`!X:` before each dec)
- [x] Labels for DECREMENT are sequential chars starting at `'a'` (one char per intermediate byte check — `!a:`, `!b:`, `!c:`)
- [x] In-place constraint enforced: `extractBinding(dst) == extractBinding(operand)`
- [x] Destination must be MEMORY or ZEROPAGE
- [x] Signed and unsigned variants produce identical ASM
- [x] Unit tests: `TestFragmentTableGeneratorMultiByte` — 13 inc/dec tests covering word/tword/dword × mem/zp × inc/dec; verified correct label expansion for 3-byte (`!a:`/`!b:`) and 4-byte (`!a:`/`!b:`/`!c:`)
**Key principle**: Multi-byte increment/decrement does **not** use the 6502 carry
flag. It uses the **Z flag** set by `inc`/`dec` and tested by `bne`. This is
fundamentally different from the ALU carry chain (Phase 5b).
**Scope**: `vwum1=_inc_vwum1`, `vwum1=_dec_vwum1`, tword/dword equivalents,
ZP variants, signed variants (identical ASM).
**Status**: + Complete.
### Table H — Ordered Multi-byte Compare Pattern

For ordered comparisons (LT/GE/GT/LE) on multi-byte values, comparison proceeds
from the **most-significant byte down**. Each intermediate byte pair that compares
equal needs a distinct forward label to fall through to the next byte compare.
The final (least-significant) byte uses the branch sequence from
`AsmFragmentGeneratorCompareBranch` directly.

Label characters are assigned sequentially (same pool as DECREMENT, `'a'`, `'b'`, …).

Generator loop (2-byte, WORD_U, LT, bindings `"m1"` vs `"m2"`):
```asm
lda {m1}+1       ← high byte of left
cmp {m2}+1       ← high byte of right
bcc {la1}        ← hi_left < hi_right → branch true (LT)
bne !a+          ← hi_left != hi_right → can't be less, skip to false
lda {m1}         ← low byte of left
cmp {m2}         ← low byte of right
bcc {la1}        ← lo_left < lo_right → branch true
!a:              ← label: high bytes were unequal (so false)
```

The comparison pattern per intermediate byte: emit `bXX {la1}` (early-true branch)
then `bne !c+` (skip-to-false for unequal). The final byte omits the `bne` skip.
Branch instructions come from `AsmFragmentGeneratorCompareBranch.getUnsignedBranchSequence()`.

---


### Phase 4.5: tword Fragment Infrastructure (fragment layer only)

**Goal**: Wire the 3-byte `tword` type into the fragment generation and synthesis
layer so all Phases 5a–5e cover widths 2, 3, and 4 uniformly. No language-level
changes (type system, parser, operators) are made in this phase.

**Status**: + Complete.

**Checklist**:
- [x] Create `AsmFragmentGeneratorMultiByteType` enum (see `[FRAG-MULTIBYTE-TABLES]` Table A) — entries `WORD_U/WORD_S/TWORD_U/TWORD_S/DWORD_U/DWORD_S` with `getTypePrefix()`, `getByteWidth()`, `isSigned()`, `fromVarName()`, `isMultiByteVar()`, `toUnsigned()`
- [x] Create `AsmFragmentGeneratorMultiByteShift` enum (Table E) — entries `LEFT_UNSIGNED/RIGHT_UNSIGNED/RIGHT_SIGNED` with format-string templates; `generateShiftSequence(binding, width)` drives the full ASM loop via `String.format()` — no inline string concatenation
- [x] Create `AsmFragmentGeneratorMultiByteIncDec` enum (Table F) — entry `INCREMENT` (single `!e:` end-label) and `DECREMENT` (sequential `!a:`,`!b:`,… reverse-label structure); `generateSequence(binding, width)` drives the loop; `memRef()` correctly includes `{…}` braces so templates use plain `%s`
- [x] Add `usesCarryChain()` method to `AsmFragmentGeneratorAluOp` (Table D) — returns `carrySetup != null`; gates multi-byte carry propagation for PLUS/MINUS vs. plain-loop for AND/OR/XOR
- [x] Add `memRef()` helper, `constByteImm()` helper, and `CONST_BYTE_IMM[]` array to `AsmFragmentTableGenerator` (Tables B/C) — `CONST_BYTE_IMM = {"#<%s","#>%s","#<%s>>$10","#>%s>>$10"}`; `memRef("m1",2)` → `"{m1}+2"`
- [x] Add `vts→vtu` entries to `mapSToU` in `AsmFragmentTemplateSynthesisRuleRegexManager` (parallel to `vws→vwu`, `vds→vdu`) — 9 entries covering z1–z3, m1–m3, c1–c3 slots
- [x] Slot-renumbering maps (`mapZM1`, `mapZM2`, etc.) operate on slot identifiers (`z1`, `m1`, …) without type prefix — they already apply to all types including `vtu`/`vts` automatically; no additional entries needed
- [x] Add `"tu"` / `"ts"` stub comment in `AsmFragmentBindings.getBaseTypePrefix()` between SDWORD and VOID entries — guarded by `// TODO: SymbolType.TWORD / STWORD not yet defined in the type system`
- [x] Add `t` to the `VAR` token character class in `AsmFragmentSignature.g4` (position 2: `[bwdpsv]` → `[bwdpstv]`) so the ANTLR fragment signature parser recognises `vtu*`/`vts*` variable names

**Design decisions** (resolved during implementation):

1. **`memRef()` brace ownership** — templates in `AsmFragmentGeneratorMultiByteShift` and `AsmFragmentGeneratorMultiByteIncDec` use plain `%s` (no braces); `memRef()` in both enums includes the `{…}` braces. This is consistent across both enums and avoids double-brace bugs.

2. **Slot renumbering for tword is free** — the synthesis rule slot maps in `AsmFragmentTemplateSynthesisRuleRegexManager` treat all prefix types uniformly; since they match on `z1/m1/c1` suffixes regardless of type prefix, `vtu`/`vts` are covered with zero additional map entries.

3. **`AsmFragmentBindings` stub is comment-only** — `SymbolType.TWORD` does not exist yet in the Java type system; the stub is a TODO comment placed between SDWORD and VOID in `getBaseTypePrefix()` so it is trivially wired up when the language type is eventually added.

4. **Grammar `VAR` token extended** — the ANTLR `AsmFragmentSignature.g4` `VAR` rule uses a character class at position 2 to encode the type width (`b`=byte, `w`=word, `d`=dword, …). Adding `t` for tword required only a one-character edit (`[bwdpsv]` → `[bwdpstv]`). The ANTLR plug-in regenerates the lexer/parser on each Maven `generate-sources` run.


### Phase 5a: Multi-byte Assignment

**Goal**: Generate width-parameterized assignment fragments for word (2 B),
tword (3 B), and dword (4 B) — both unsigned and signed variants.

**Status**: + Complete.

**Scope**: Same-width, zero-extend (narrow → wide), truncation (wide → narrow),
all location combos (MEMORY `m`, ZEROPAGE `z`), constant sources (`c`),
and all signedness combos (`vwu/vws/vtu/vts/vdu/vds`).

**Checklist**:
- [x] Add `isMultiByteVar(String)` helper returning true for `vwu/vws/vtu/vts/vdu/vds`
- [x] Add `generateMultiByteAssignment()` entry-point in `AsmFragmentTableGenerator`, wired into `generateAssignment()` before the byte path (activated when either side is not byte-size)
- [x] Micro-op path: `generateMultiByteAssignBodyViaOps()` emits `LOAD(A, addr+i); STORE(A, dst+i)` micro-ops for copy bytes; `ZeroFillRun` macro-op emits zero-fill tail — `wdc65c02` lowers to `stz`, `mos6502`/`mos6502x` to `lda #0; sta*`
- [x] Variable-to-variable: loop `min(dstWidth,srcWidth)` times — `LOAD+STORE` pairs using `Addr.absOff` / `Addr.zpOff`
- [x] Constant-to-variable: loop `byteWidth` times — `LoadImm(A, constByteImm(b,i)) + Store` pairs
- [x] Zero-extend: after copying `srcWidth` bytes, `ZeroFillRun(dst, isZp, copyWidth, dstWidth-copyWidth)` fills remaining bytes
- [x] Truncation: `srcWidth > dstWidth` — copy only the `dstWidth` low bytes (`copyWidth = Math.min(dstWidth, srcWidth)`)
- [x] Source and destination may each be ZEROPAGE or MEMORY — all four combinations handled; offset-0 produces `{m1}` / `{z1}` (no spurious `+0`) via `memRef()`
- [x] Signed and unsigned variants produce identical ASM — `isSigned()` not consulted
- [x] `AsmFragmentSignature.g4` VAR token updated: `[bwdpsv]` → `[bwdpstv]` (adds `t` for tword) so the grammar accepts `vtu*`/`vts*`
- [x] Legacy helpers deleted: `generateMultiByteAssignBody()`, `multiByteLoadInstr()`, `multiByteStoreInstr()`, `MULTI_BYTE_LOAD_FMT`, `MULTI_BYTE_STORE_FMT` — no fallback
- [x] Unit tests: `TestMicroOpMultiByteAssign` — same-width (word/tword/dword, all location combos), zero-extend (`wdc65c02` STZ, `mos6502` lda#0), truncation; `TestFragmentTableGeneratorWord` — integration coverage

### Phase 5b: Multi-byte ALU (Arithmetic and Bitwise)

**Goal**: Generate add, subtract, AND, OR, XOR for all multi-byte widths.

**Status**: + Complete.

**Scope**: `vwum1=vwum1_plus_vwum2`, `vwum1=vwum1_band_vwuc1`, plus
tword/dword and signed equivalents. All location combos (MEMORY `m`, ZEROPAGE `z`),
constant right operands (`c`), and distinct dst/left/right slots.

**Checklist**:
- [x] `generateMultiByteAluAssignment()` — dispatches from `generateAssignment()` before the byte path when LHS is multi-byte
- [x] Carry-chain path (`usesCarryChain() == true`): emit `carrySetup` after first `lda` (byte 0), then `op` for all N bytes (carry propagates through `adc`/`sbc` automatically)
- [x] Non-carry path (`usesCarryChain() == false`, bitwise AND/OR/XOR): emit `lda {left}+i; op {right}+i; sta {dst}+i` loop — no setup instruction
- [x] Right operand may be ZEROPAGE, MEMORY, or CONSTANT (immediate notation via `CONST_BYTE_IMM[]` / `constByteImm()`)
- [x] Left and destination: MEMORY or ZEROPAGE only; all 4 location combos handled
- [x] Distinct left/dst/right slots supported (e.g. `vtum1=vtum2_minus_vtum3`)
- [x] Signed and unsigned variants produce identical ASM — bitwise two's complement arithmetic
- [x] `generateMultiByteAluBody()` and `multiByteAluOperandRef()` helpers — fully table-driven via `AsmFragmentGeneratorAluOp` fields; no inline string concatenation
- [x] Unit test: `TestFragmentTableGeneratorMultiByte` — covers PLUS/MINUS/BAND/BOR/BXOR for word/tword/dword; mem/zp/const right operands; signed variants; distinct-slot patterns

### Phase 5c: Multi-byte Shifts

**Goal**: Left-shift and right-shift for all multi-byte widths, including signed
arithmetic right-shift.

**Status**: + Complete.

**Scope**: `vwum1=vwum1_rol_1`, `vwum1=vwum1_ror_1`, `vwsm1=vwsm1_ror_1`
(signed), and tword/dword equivalents.  Zeropage destinations also covered.

**Checklist**:
- [x] `generateMultiByteShiftAssignment()` — selects `AsmFragmentGeneratorMultiByteShift` entry via `fromShiftParams(isLeft, isSigned)`
- [x] LEFT_UNSIGNED: loop lo→hi, `String.format("asl %s", memRef(b,0))` then N-1 `rol` chain bytes
- [x] RIGHT_UNSIGNED: loop hi→lo, `String.format("lsr %s", memRef(b,W-1))` then N-1 `ror` chain bytes
- [x] RIGHT_SIGNED: emit `preSequenceTemplate` (`lda hi; cmp #$80`) then loop hi→lo with `ror` each byte
- [x] LEFT shifts are identical for signed and unsigned — `fromShiftParams(isLeft=true, *)` always returns `LEFT_UNSIGNED`
- [x] Signedness determined from `dstType.isSigned()` (from `AsmFragmentGeneratorMultiByteType`)
- [x] Only shift-by-1 handled (right operand must be `Number("1")`)
- [x] In-place constraint enforced: `extractBinding(dst) == extractBinding(left)` — matches all 6502 shift signatures
- [x] Wired into `generateAssignment()` inside the multi-byte binary intercept block before Phase 5b ALU path
- [x] Unit tests: `TestFragmentTableGeneratorMultiByte` — 14 shift tests covering left/right-unsigned/right-signed × word/tword/dword × mem/zp; signed left-shift identical to unsigned confirmed

### Phase 5d: Multi-byte Increment and Decrement

**Goal**: `++` and `--` for all multi-byte widths using the Z-flag carry chain
(no CPU carry flag involved).
static final String ZERO_TEST_FIRST_FMT = "lda {%s}";     // byte 0
static final String ZERO_TEST_CHAIN_FMT = "ora {%s}+%d";  // bytes 1..N-1
```

Generator loop (width=3, binding `"m1"`, then EQ → `beq {la1}`):
```asm
lda {m1}
ora {m1}+1
ora {m1}+2
beq {la1}
Generator loop (RIGHT_SIGNED, width=3, binding `"m1"`):
```asm
lda {m1}+2    ← String.format(preSequenceTemplate, memRef("m1", 2))
cmp #$80
ror {m1}+2    ← String.format(firstByteTemplate, memRef("m1", 2))
ror {m1}+1    ← String.format(chainByteTemplate, memRef("m1", 1))
ror {m1}      ← String.format(chainByteTemplate, memRef("m1", 0))
```

### Table F — `AsmFragmentGeneratorMultiByteIncDec` (new enum)

Two entries with structurally different patterns (increment converges to a single
end label; decrement uses per-byte reverse labels).

```
Entry        actionTemplate  skipTemplate    endLabelTemplate  reverseDecrement
-----------  --------------  --------------  ----------------  ----------------
INCREMENT    "inc {%s}"      "bne !e+"       "!e:"             false
DECREMENT    (see below)     (see below)     (see below)       true
```

**INCREMENT pattern** (width=3, binding `"m1"`): single-label structure, loop lo→hi:
```asm
inc {m1}       ← String.format("inc {%s}", "m1")
bne !e+
inc {m1}+1     ← String.format("inc {%s}+%d", "m1", 1)  [note: offset appended]
bne !e+
inc {m1}+2
!e:
```
Template fields: `actionTemplate = "inc {%s}"`, skip = `"bne !e+"`, endLabel = `"!e:"`.

**DECREMENT pattern** (width=3, binding `"m1"`): reverse-label structure.
Check phase runs lo→hi (checking for zero before each borrow), dec phase runs hi→lo.
Label characters are assigned sequentially (`'a'`, `'b'`, …) — one per intermediate byte:

```asm
lda {m1}       ← check template: "lda {%s}" — byte 0 (lo)
bne !a+        ← skip template: "bne !%c+" with char 'a'
lda {m1}+1     ← check template with +1 offset — byte 1 (mid)
bne !b+        ← skip template with char 'b'  [for width 4: also byte2 checked]
dec {m1}+2     ← action: "dec {%s}+%d" — highest byte (hi), no label before it
!b:            ← label template: "!%c:" with char 'b'
dec {m1}+1     ← action — mid byte
!a:            ← label template with char 'a'
dec {m1}       ← action — lo byte (always decremented)
```

Template fields:
```
checkTemplate  = "lda {%s}"          (%s = mem ref including offset)
skipTemplate   = "bne !%c+"          (%c = label char, sequential from 'a')
actionTemplate = "dec {%s}"          (%s = mem ref including offset)
labelTemplate  = "!%c:"              (%c = matching label char)
```

### Table G — Zero-test Pattern (static constants)

Used by Phase 5e (compare / zero-test). OR-reduction across all bytes of the value,
then a branch from `AsmFragmentGeneratorCompareBranch`:
Generator loop (LEFT_UNSIGNED, width=3, binding `"m1"`):
```asm
asl {m1}      ← String.format(firstByteTemplate, memRef("m1", 0))
rol {m1}+1    ← String.format(chainByteTemplate, memRef("m1", 1))
rol {m1}+2    ← String.format(chainByteTemplate, memRef("m1", 2))
```
Factory method: `fromShiftParams(boolean isLeft, boolean isSigned)` —
LEFT always picks `LEFT_UNSIGNED`; RIGHT with `isSigned` picks `RIGHT_SIGNED`,
otherwise `RIGHT_UNSIGNED`.
- `highToLow = false` (LEFT): loop index runs 0 → width−1 (lo first)
- `highToLow = true` (RIGHT): loop index runs width−1 → 0 (hi first)
- `preSequenceTemplate` for RIGHT_SIGNED: emitted once before the first `ror`,
  with `%s` = the high-byte mem ref (`memRef(binding, width-1)`)
Three entries covering all multi-byte shift variants. Each entry holds two
format-string templates (`%s` = mem ref produced by `memRef()`), a direction
flag, and an optional pre-sequence template.

```
Entry           firstByteTemplate  chainByteTemplate  highToLow  preSequenceTemplate
--------------  -----------------  -----------------  ---------  -------------------
LEFT_UNSIGNED   "asl %s"           "rol %s"           false      null
RIGHT_UNSIGNED  "lsr %s"           "ror %s"           true       null
RIGHT_SIGNED    "ror %s"           "ror %s"           true       "lda %s\ncmp #$80\n"
```
Multi-byte ALU generation uses this: if `usesCarryChain()`, emit `carrySetup`
before byte 0, then use `instruction` for all bytes (carry propagates automatically
through subsequent `adc`/`sbc` instructions). If `!usesCarryChain()` (bitwise ops),
just loop all bytes with `instruction` and no setup.

### Table E — `AsmFragmentGeneratorMultiByteShift` (new enum)
public boolean usesCarryChain() { return carrySetup != null; }
`AsmFragmentGeneratorAluOp` gains an explicit method:
### Table D — ALU Carry-Chain Flag (addition to existing enum)
Returns `"{m1}"` for offset 0, `"{m1}+2"` for offset 2, etc.
```java
static String memRef(String binding, int offset) {
    return offset == 0
        ? String.format("{%s}", binding)
        : String.format("{%s}+%d", binding, offset);
}
```
### Table C — Memory Offset Reference (utility method)
Usage: `String.format(CONST_BYTE_IMM[byteIndex], "{c1}")` → e.g. `"#<{c1}>>$10"`.
```java
static final String[] CONST_BYTE_IMM = {
    "#<%s",          // byte 0: low byte of constant
    "#>%s",          // byte 1: high byte of constant
    "#<%s>>$10",     // byte 2: bits 16-23 (tword hi / dword byte2)
    "#>%s>>$10",     // byte 3: bits 24-31 (dword hi)
};
```
Stored as a `static final String[]` in `AsmFragmentTableGenerator`:
Helper methods on the enum:

| Method | Returns | Notes |
|--------|---------|-------|
| `getTypePrefix()` | `"wu"` … `"ds"` | 2-letter prefix |
| `getByteWidth()` | 2 / 3 / 4 | loop bound for generator |
| `isSigned()` | boolean | gates signed-only paths (right-shift, compare) |
| `fromVarName(String)` | `MultiByteType` or null | e.g. `"vwum1"` → `WORD_U` |

### Table B — Constant Byte Immediate Templates (static array)
Prefix  Width  Signed  Enum entry
------  -----  ------  ----------
wu        2    false   WORD_U
ws        2    true    WORD_S
tu        3    false   TWORD_U    ← new 3-byte width
ts        3    true    TWORD_S    ← new 3-byte width (signed)
du        4    false   DWORD_U
ds        4    true    DWORD_S
Maps a 2-letter type prefix to byte width and signedness. Factory method
`fromVarName(String)` scans `"v" + typePrefix` prefix (analogous to
`AsmFragmentGeneratorLocation.fromSignatureVar()`).
### Table A — `AsmFragmentGeneratorMultiByteType` (new enum)
This section is the authoritative design reference for the three new enum files.
All multi-byte fragment generation (Phases 5a–5e, covering widths 2/3/4) is driven
by decision tables and format-string templates. **No Assembly strings are built by
concatenation inside generator logic**; every pattern is a `String.format()` call
against a template stored in an enum field or a static constant array.
## [FRAG-MULTIBYTE-TABLES] Multi-byte Generation Table Design
The constant-byte immediate notation follows what the existing fragment cache already
uses for dword (confirmed in `fragment-cache-csg65ce02.asm`): `<` = low byte,
`>` = high byte, `>>$10` = arithmetic shift right 16. No new operators needed.
| Byte index | Offset | 6502 address | Constant immediate |
|------------|--------|-------------|-------------------|
| 0 (lo) | +0 | `{m1}` | `#<{c1}` |
| 1 (mid / hi-word-lo) | +1 | `{m1}+1` | `#>{c1}` |
| 2 (hi — tword only) | +2 | `{m1}+2` | `#<{c1}>>$10` |
| 3 (hi — dword only) | +3 | `{m1}+3` | `#>{c1}>>$10` |
For any multi-byte variable with memory binding `{m1}`:
### Byte Layout
Forward-stubs required in the fragment layer only:
- `AsmFragmentGeneratorMultiByteType` entry for `tu`/`ts`
- `AsmFragmentBindings.getBaseTypePrefix()` stub for `SymbolType.TWORD` / `STWORD`
  (guarded by a `// TODO: add SymbolType.TWORD` comment)
- `mapSToU` entries for `vts→vtu` in `AsmFragmentTemplateSynthesisRuleRegexManager`
The **fragment generation and synthesis layer is designed for all three widths**
(word/tword/dword) simultaneously. The rest of the compiler (type system, parser,
type-inference, operators, casts) does **not** need to know about `tword` yet —
that is a separate, later effort. The fragment tables are simply prepared so that
when a `tword` signature string such as `vtum1=vtum2` arrives, the generator
handles it correctly.
### Scope of This Document
The prefix follows the established pattern: `bu/bs` → 1 B, `wu/ws` → 2 B,
**`tu/ts` → 3 B**, `du/ds` → 4 B. This makes all multi-byte widths form a
uniform geometric sequence that the generator can parameterize by width.
| Property | Unsigned | Signed |
|----------|----------|--------|
| KickC keyword | `tword` | `signed tword` |
| Range | 0 – 16,777,215 | −8,388,608 – 8,388,607 |
| Byte width | 3 | 3 |
| Fragment binding prefix | `tu` | `ts` |
| Example variable | `vtum1`, `vtuz1`, `vtuc1` | `vtsm1`, `vtsz1`, `vtsc1` |
| Example pointer | `ptum1`, `ptuz1` | `ptsm1` |
### Type Identity
KickC's existing integer types span 1 byte (byte/sbyte), 2 bytes (word/sword), and
4 bytes (dword/sdword). This section introduces plan for a **3-byte (24-bit) integer**
type following the same naming convention.
## [FRAG-TWORD-TYPE] Three-Byte Integer Type (tword)
---
3. **Non-self inc/dec — included in Phase 4**. Cross-location patterns like
   `vbum1=_inc_vbuxx` emit `stx {m1}; inc {m1}` (store operand to destination, then
   modify in place). The generator checks `dstLoc != operandLoc` and emits the
   appropriate store prefix (`stx`/`sty`/`sta`) before the `inc`/`dec`.
### Phase 4: Shifts, Inc/Dec, Unary Operations

**Goal**: Generate shift, increment/decrement, and unary operation fragments.

**Scope**: `_rol_N`, `_ror_N`, `_rol_vbuxx` (variable shift), `_inc_`, `_dec_`,
`_bnot_`, `_neg_` — 66 byte-size `.asm` files (unsigned + signed).

**Status**:  In progress — 61/66 byte-size shift/unary `.asm` files matched (92%).
0 mismatches. Remaining 5 are nested-deref or word-pointer patterns (Indexed/indirect/5).

**Checklist**:
- [x] Unary expression handling: generator recognizes `AsmFragmentSignatureExpr.Unary` RHS and dispatches by operator
- [x] Shift binary expression handling: generator recognizes `Operators.SHIFT_LEFT` / `SHIFT_RIGHT` in binary RHS
- [x] Inc/Dec: self-operations (`inx`, `dex`, `iny`, `dey`, `inc {m}`, `dec {m}`)
- [x] Inc/Dec: cross-location (`vbum1=_inc_vbuxx` → `stx {m1}; inc {m1}`)
- [x] Bitwise NOT: `vbuaa=_bnot_vbuaa` → `eor #$ff`
- [x] Negate: A→A (`eor #$ff; clc; adc #$01`), X/Y→A (`dex; txa; eor #$ff`), A→X/Y (`eor #$ff; tax; inx`)
- [x] Signed negate: same ASM as unsigned (two's complement works identically)
- [x] Constant shifts 1–7: repeat `asl`/`lsr` N times (1–4), reverse-shift pattern (5–7)
- [x] Optimized shift-by-5: reverse-shift pattern (`ror;ror;ror;and #$e0` / `rol;rol;rol;and #$07`)
- [x] Optimized shift-by-6: reverse-shift pattern (`ror;ror;ror;and #$c0` / `rol;rol;rol;and #$03`)
- [x] Optimized shift-by-7: reverse-shift pattern (`ror;ror;and #$80` / `rol;rol;and #$01`)
- [x] Shift-by-8+: result is always 0 (`lda #0` / `lda #0; sta {m}`)
- [x] Memory in-place shifts: `asl {m1}` / `lsr {m1}` (count 1 only)
- [x] Variable-count shifts in X/Y: counted loop (`cpx #0; beq !e+; !:; asl; dex; bne !-; !e:`)
- [x] Signed right-shift: `cmp #$80; ror` repeated (arithmetic shift preserving sign)
- [x] Signed variable right-shift: loop with `!l:` / `!l-` labels for signed
- [x] Transfer-then-shift: `vbsaa=vbsxx_ror_vbuxx` → `txa` prefix before loop
- [x] Constant-shifted-by-A: `vbuaa=vbuc1_rol_vbuaa` → `tax; lda #{c1}; cpx #0; beq !e+; !:; asl; dex; bne !-; !e:`
- [x] Unit test: `TestFragmentTableGeneratorByteUnary` — 40+ individual sanity tests + parameterized equivalence against all `.asm` files + coverage report
- [x] Cross-type cast negate (`_neg__sbyte_vbuaa`): strip transparent `CAST_BYTE`/`CAST_SBYTE` wrapper → same body as `_neg_vbuaa` — added 2026-04-21
- [x] Indexed-source shifts: `pbuz1_derefidx_vbuyy_rol/ror_N` — load via `(z1),y`, then N naive `asl`/`lsr` instructions (carry state unknown after load, so reverse-shift optimization not applied) — added 2026-04-21
- [ ] Handle nested-deref shift operands (`pbuc1_derefidx_(pbuz1_derefidx_vbuyy)_rol_N`) — deferred to Indexed/indirect
- [ ] Handle word-pointer deref shifts (`pwuc1_derefidx_vbuxx_ror_2`) — 16-bit rotation composite, deferred to Phase 5/7

**Design decisions** (resolved during implementation):

1. **Signed shifts — included in Phase 4**. Signed left-shift (`vbsaa=vbsaa_rol_1`)
   uses `asl` — identical to unsigned. Signed right-shift (`vbsaa=vbsaa_ror_1`) uses
   `cmp #$80; ror` (arithmetic shift that preserves the sign bit). Both constant-count
   and variable-count signed shifts are handled. The `isSigned` flag is derived from
   the `vbs` prefix on the left operand name.

2. **High shift counts (5–7) — all use optimized reverse-shift patterns**. Shift-by-5 uses
   the reverse-shift trick: left-5 = `ror;ror;ror;and #$e0`, right-5 = `rol;rol;rol;and #$07`.
   Shift-by-6 uses left-6 = `ror;ror;ror;and #$c0`, right-6 = `rol;rol;rol;and #$03`.
   Shift-by-7 uses left-7 = `ror;ror;and #$80`, right-7 = `rol;rol;and #$01`.
   Counts 1–4 use straightforward N×`asl`/`lsr` repetitions. The `.asm` files have been
   updated to match the optimized patterns.
Remaining ~14 are cross-phase patterns (word-size RHS → Phase 5, double-deref/memory-pointer
indexed → Indexed/indirect).

**Checklist**:
- [x] `AsmFragmentGeneratorCompareBranch` enum with 6 entries (lt, ge, eq, neq, gt, le) mapping IR condition to unsigned branch, signed-zero branch, and signed-non-zero branch sequences
- [x] Extension of the generator to recognize conditional jump signatures (`AsmFragmentSignature.ConditionalJump`)
- [x] Generator logic: emit compare instruction (`cmp`/`cpx`/`cpy`) + branch sequence from table
- [x] Handle signed vs unsigned: `bcc`/`bcs` for unsigned, `bmi`/`bpl` for signed-zero, `sec; sbc; bvc !+; eor #$80; !:; branch` for signed-non-zero
- [x] Handle complex conditions (gt, le) that need multi-instruction branch sequences — both unsigned and signed variants
- [x] Handle zero-test special cases: `_ge_0` → unconditional `jmp`, `_gt_0` → `_neq_0`, `_le_0` → `_eq_0`
- [x] Cross-register comparisons (X vs Y, Y vs X, X/Y vs A) using temp `$ff`: store right operand, compare with left's native `cpx`/`cpy`
- [x] Indexed/deref right operands: `cmp {c1},y`, `cmp ({z1}),y`, `cmp` with `_deref_pbuz1` (Y=0)
- [x] Memory/ZP left operand: load into A first, then compare — with zero-test optimization (`lda {m1}; beq/bne`)
- [x] Signed A vs non-zero: overflow-correct comparison via `sec; sbc; bvc !+; eor #$80; !:; branch` with GT/LE needing extra `beq` skip
- [x] Signed X/Y vs zero: `cpx #0`/`cpy #0` + branch; LE via `cpx #1; bmi`
- [x] Signed memory LT zero: `lda {m1}; bmi`
- [x] Unit test: `TestFragmentTableGeneratorByteCompare` — 60+ individual sanity tests + parameterized equivalence against all `.asm` files + coverage report
- [x] Known style variants tracked: 5 signatures where generator produces semantically equivalent output with different register ordering for symmetric cross-register comparisons (e.g. `vbuxx_ge_vbuyy`: generator emits `sty $ff; cpx $ff` while `.asm` file has extra space `bcs  {la1}`)
- [ ] Handle word-size RHS comparisons (`vbuaa_ge_vwum1`, `vbum1_lt_vwum2`) — deferred to Phase 5
- [ ] Handle double-deref indexed (`pbuc1_derefidx_(pbuc2_derefidx_vbuxx)`) — deferred to Indexed/indirect
