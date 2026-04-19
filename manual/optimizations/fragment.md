# Fragment Generator — Table-Driven ASM Fragment Generation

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

The existing `.asm` files and synthesis rules remain as a fallback; the table generator
is introduced incrementally alongside them.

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
| `_plus_` | `adc` | `clc` before |
| `_minus_` | `sbc` | `sec` before |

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
| `_band_` | `and` | None |
| `_bor_` | `ora` | None |
| `_bxor_` | `eor` | None |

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
| Cat 1: Load/Store/Move | Phase 1 | 357 | **Replaced** | `dst=src` assignments (reg←const, reg←reg, reg←mem, mem←reg, indexed stores/loads) |
| Cat 2: Arithmetic | Phase 2 + 5 + 6 | 417 | **Replaced** | `_plus_` / `_minus_` (byte, word, dword; includes indexed operand variants) |
| Cat 3: Bitwise | Phase 2 + 5 | 113 | **Replaced** | `_band_` / `_bor_` / `_bxor_` (byte, word; includes indexed operand variants) |
| Cat 4: Shifts/Rotates | Phase 4 + 5 + 6 | 241 | **Replaced** | `_rol_N` / `_ror_N` (byte, word, dword; fixed and variable count) |
| Cat 5: Inc/Dec | Phase 4 + 5 | 40 | **Replaced** | `=_inc_` / `=_dec_` (byte, word) |
| Cat 6: Unary/Neg/Bnot | Phase 4 | 19 | **Replaced** | `=_neg_` / `=_bnot_` |
| Cat 6: Type Casts | Phase 6 | 149 | **Replaced** | `_byte_`, `_byte0_`–`_byte3_`, `_word_`, `_sbyte_`, `_sword_`, `_ptr_`, `_addr_` |
| Cat 6: Byte Insert | Phase 6 | 32 | **Replaced** | `setbyte0` / `setbyte1` — insert byte into word/pointer |
| Cat 7: Compare/Branch | Phase 3 + 5 + 6 | 302 | **Replaced** | `*_then_la1` conditional jumps (byte, word, dword; signed/unsigned) |
| Cat 9: Calls/Stack | — | 102 | **Stays** | `call_*`, `_stackpull*`, `_stackpush*`, `_stackidx*` — calling conventions, stack ops |
| Cat 9: ISR Entry/Exit | — | 20 | **Stays** | `isr_*_entry` / `isr_*_exit` — interrupt service routine prologues/epilogues |
| Memcpy | — | 18 | **Stays** | `*memcpy*` — block memory copy fragments |
| **Total** | | **1,810** | | |

**Replaced by table generator: 1,670 files** (92% of mos6502-common)
**Staying as-is: 140 files** (8% — calls, ISR, memcpy; too specialized for table generation)

### Impact on CPU-Extension Directories

These directories contain CPU-specific overrides. They are **not targeted** by the
initial (Phase 1–7) table generator, which covers only mos6502-common. They will
**stay as-is** until the CPU-agnostic table architecture (Phase 8+) is extended to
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

For Phase 1–7, we implement `CpuFragmentProfile6502` as concrete enums (the current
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

### CPU-Agnostic Interface (Phase 8+, when second CPU is added)

| File | Purpose |
|------|---------|
| `CpuFragmentProfile.java` | Interface defining the table contract for any CPU |
| `CpuFragmentProfile6502.java` | 6502 implementation (wraps the enums above) |

These are **not created in Phase 1** — the enums are concrete 6502 classes first.
The interface is extracted when a second CPU family is added.

### Test Code (`src/test/java/dk/camelot64/kickc/fragment/`)

All fragment generator tests go in a **new `fragment` package** under the test tree:

| File | Purpose |
|------|---------|
| `TestFragmentTableGeneratorByteAssign.java` | Phase 1: byte assignment equivalence tests |
| `TestFragmentTableGeneratorByteAlu.java` | Phase 2: byte ALU equivalence tests |
| `TestFragmentTableGeneratorByteCompare.java` | Phase 3: byte comparison equivalence tests |
| `TestFragmentTableGeneratorShiftUnary.java` | Phase 4: shift/inc/dec/unary equivalence tests |
| `TestFragmentTableGeneratorWord.java` | Phase 5: word operation equivalence tests |
| `TestFragmentTableGeneratorDword.java` | Phase 6: dword/cast equivalence tests |
| `TestFragmentTableGeneratorIndexed.java` | Phase 7: indexed/indirect equivalence tests |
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

Once the table generator is complete through Phase 7, **~80% of the regex rules
(~238 of ~295) become dead code** — they will never match because the table generator
produces the template before the synthesis graph exploration even starts.

The remaining ~57 rules handle type-level and slot-renumbering concerns that are
orthogonal to code generation. These can be kept as-is, or optionally refactored
into simpler pre-processing of the signature before table lookup.

### New Synthesis Flow

```
Signature requested
    │
    ├─ 1. Table Generator: signature → AsmFragmentTemplate?
    │     (covers ~80% of all signatures directly)
    │
    ├─ 2. If null: Orthogonal rewrites (slot renumber, signed→unsigned, ptr→word)
    │     transform signature → simpler signature
    │     → retry Table Generator on rewritten signature
    │
    ├─ 3. If still null: Load from .asm file on disk
    │
    └─ 4. If still null: Full regex synthesis graph (legacy fallback)
```

This means the expensive regex matching + graph exploration path is only used
for edge cases the table generator doesn't cover yet. As phases are completed,
the regex path handles fewer and fewer signatures.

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
| `[FRAG-FALLBACK-01]` | 284–348 | Register substitution (AA↔XX↔YY↔ZZ) | Phase 1 (Table 1 locations) |
| `[FRAG-FALLBACK-02]` | 350–530 | Memory→Register (M→AA/XX/YY prefixes) | Phase 1 (Table 1 locations) |
| `[FRAG-FALLBACK-03]` | 530–640 | Deref→Register (_deref_ rewriting) | Phase 7 (Table 1 deref modes) |
| `[FRAG-FALLBACK-04]` | 640–743 | Constant→Register (C→AA/XX/YY) | Phase 1 (Table 1 constants) |
| `[FRAG-FALLBACK-05]` | 576–587 | Comparison operand swapping (gt↔lt) | Phase 3 (Table 4 both orderings) |
| `[FRAG-FALLBACK-06]` | 590–592 | Commutative operand swapping | Phase 2 (Table 2 isCommutative) |
| `[FRAG-FALLBACK-07]` | 858–862 | Inc/Dec→plus/minus rewriting | Phase 4 (Table 7 inc/dec) |
| `[FRAG-FALLBACK-08]` | 770–777 | Shift rewriting (_rol_N → ASL) | Phase 4 (Table 3 shift chains) |
| `[FRAG-FALLBACK-09]` | 594–614 | Assignment LHS rewriting (xx=, yy=, z1=) | Phase 1 (Table 1 stores) |
| `[FRAG-FALLBACK-10]` | 672–713 | Indexed deref LHS rewriting | Phase 7 (Table 1 indexed stores) |
| `[FRAG-FALLBACK-11]` | 753–768 | Trailing deref RHS rewriting | Phase 7 (Table 1 indexed loads) |
| `[FRAG-FALLBACK-12]` | 779–812 | Array indexing C,x/C,y rewriting | Phase 7 (Table 1 IDX_CONST_X/Y) |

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
| `[FRAG-ARCHIVE-01]` | Byte assignment .asm files | Archive after Phase 1 |
| `[FRAG-ARCHIVE-02]` | Byte ALU .asm files | Archive after Phase 2 |
| `[FRAG-ARCHIVE-03]` | Byte comparison .asm files | Archive after Phase 3 |
| `[FRAG-ARCHIVE-04]` | Shift/inc/dec/unary .asm files | Archive after Phase 4 |
| `[FRAG-ARCHIVE-05]` | Word operation .asm files | Archive after Phase 5 |
| `[FRAG-ARCHIVE-06]` | DWord/cast .asm files | Archive after Phase 6 |
| `[FRAG-ARCHIVE-07]` | Indexed/indirect .asm files | Archive after Phase 7 |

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

## [FRAG-PHASES] Phased Implementation Plan

### Phase 1: Table Infrastructure & Byte Assignment Fragments

**Goal**: Build the table data structures and generate the simplest fragments:
byte-size load/store/move assignments.

**Scope**: ~50 fragments covering `vbuaa=vbuc1`, `vbuaa=vbuxx`, `vbuaa=vbum1`,
`vbum1=vbuaa`, `vbuxx=vbuc1`, etc.

**What will be implemented**:
- `AsmFragmentGeneratorLocation` enum with all location entries and their load/store/compare instructions
- `AsmFragmentTableGenerator` — main class with `generate(AsmFragmentSignature sig, TargetCpu cpu)` method returning `AsmFragmentTemplate` or null; pattern-matches on the existing `AsmFragmentSignature.Assignment`, `ConditionalJump`, etc. subclasses and their `AsmFragmentSignatureExpr` operand trees
- Modification of `AsmFragmentInstanceSpec` to preserve the typed `AsmFragmentSignature` object (currently discarded on construction)
- Generator logic for simple byte assignments: look up source location's `loadToA`, look up destination location's `storeFromA`, concatenate
- Register-to-register transfers (txa, tya, tax, tay) as special cases
- Integration into `AsmFragmentTemplateSynthesizer.getOrCreateSynthesis()`
- Clobber computation from table data
- Unit test: for every byte assignment `.asm` file in `mos6502-common/`, verify the table generator produces identical output

**Validation**: `TestFragmentTableGeneratorByteAssign` compares generated output
byte-for-byte against existing `.asm` files. `TestFragmentTableGeneratorClobber`
verifies clobber consistency.

### Phase 2: Byte ALU Operations

**Goal**: Generate byte-size arithmetic and bitwise fragments.

**Scope**: All `vbuaa=vbuaa_OP_src` patterns for `_plus_`, `_minus_`, `_band_`,
`_bor_`, `_bxor_` — approximately ~40 fragments.

**What will be implemented**:
- `AsmFragmentGeneratorAluOp` enum with 5 entries (plus, minus, band, bor, bxor)
- Extension of the signature parser to recognize binary operations in the RHS
- Generator logic: emit carry setup (if any) + ALU instruction with addressing mode determined by source location
- Handle X/Y register operands that need temp byte (`stx $ff; adc $ff`)
- Handle commutative ops: if left operand is not in A but right is, swap
- Unit test comparing against existing `.asm` files

### Phase 3: Byte Comparisons and Conditional Jumps

**Goal**: Generate conditional jump fragments for byte-size values.

**Scope**: All `vbuaa_OP_src_then_la1`, `vbuxx_OP_src_then_la1`,
`vbuyy_OP_src_then_la1`, `vbsaa_OP_0_then_la1` patterns — ~60 fragments.

**What will be implemented**:
- `AsmFragmentGeneratorCompareBranch` enum with 6 entries (lt, ge, eq, neq, gt, le)
- Extension of the signature parser to recognize conditional jump signatures
- Generator logic: emit compare instruction (`cmp`/`cpx`/`cpy`) + branch sequence from table
- Handle signed vs unsigned: `bcc`/`bcs` vs `bmi`/`bpl`
- Handle complex conditions (gt, le) that need multi-instruction branch sequences
- Handle zero-test special case (`_eq_0`, `_neq_0`)
- Unit test comparing against existing `.asm` files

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

**Goal**: Extend all Phase 1–4 generators to 16-bit (word) operations.

**Scope**: All `vwum1=...` patterns — assignments, arithmetic, shifts,
comparisons — ~200 fragments.

**What will be implemented**:
- Multi-byte expansion logic parameterized by byte width (2)
- Word assignment: emit per-byte `lda/sta` pairs with `+1` offset
- Word constant assignment: use `#<{c1}` / `#>{c1}` for low/high byte
- Word ALU: first byte gets carry setup, second byte chains carry
- Word shift: chain `asl`→`rol` (left) or `lsr`→`ror` (right, from high byte down)
- Word comparison: compare high byte first, then low byte with branch logic
- Word zero-test optimization: `lda {m1}; ora {m1}+1; beq/bne`
- Word increment: `inc {m1}; bne !+; inc {m1}+1; !:`
- Unit test comparing against existing `.asm` files

### Phase 6: DWord-Size Operations and Byte Extraction

**Goal**: Extend to 32-bit and add type conversion/extraction fragments.

**Scope**: `vdum1=...` patterns, `_byte0_`, `_byte1_`, `_word0_`, `_word1_`,
`_word_`, `_dword_`, `_sword_` — ~100 fragments.

**What will be implemented**:
- Multi-byte expansion for 4-byte operations
- Byte/word extraction as offset lookups (`_byte0_` = load byte at offset 0, etc.)
- Sign extension logic for `_sword_`, `_sdword_` casts
- Zero/sign extension for widening casts (`_word_vbuaa` = zero-extend byte to word)
- Unit test comparing against existing `.asm` files

### Phase 7: Indexed and Indirect Access Patterns

**Goal**: Generate fragments involving pointer dereference and indexed access.

**Scope**: `_deref_pbuz1`, `pbuc1_derefidx_vbuxx`, `pbuz1_derefidx_vbuyy`,
and compound patterns (deref+ALU, deref+compare) — ~150 fragments.

**What will be implemented**:
- Extend the signature parser to recognize deref/indexed operand patterns
- The generator combines the access pattern from Table 1 with the operation
  from Tables 2–4 — same ALU/compare logic, different addressing modes
- Handle the memory-pointer case (`_deref_pbum1`) which needs ZP temp copy
- Handle compound patterns: `vbuaa=pbuc1_derefidx_vbuxx_plus_vbuc2` etc.
- Unit test comparing against existing `.asm` files

### Phase 8: Retire Redundant Regex Synthesis Rules

**Goal**: Remove the ~238 regex rules made redundant by the table generator.
Keep the ~57 orthogonal rules (slot renumbering, signed→unsigned, pointer→word).

**What will be implemented**:
- Implement the new synthesis flow: Table → Orthogonal rewrites → Disk → Legacy regex
- Add instrumentation to log which path each signature takes (table/rewrite/disk/regex)
- Run the full test suite, verify zero signatures fall through to legacy regex for covered categories
- Delete redundant regex rule blocks from `AsmFragmentTemplateSynthesisRuleRegexManager`
- Extract the ~57 orthogonal rules into a separate, simpler pre-processing step
  (`AsmFragmentSignatureNormalizer`) that runs before table lookup
- Archive replaced `.asm` files to `mos6502-common-legacy/`
- Benchmark compile times: expect significant speedup from eliminating regex matching
- Document any remaining signatures that still require the legacy regex path

---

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

5. **Fallback coverage test** (part of each equivalence test):
   Log every signature that falls through to the legacy regex path.
   After each phase, verify the fallback count decreases.
   Tag unresolved signatures with `[FRAG-FALLBACK-nn]` references
   so they can be tracked for cleanup.

---

## [FRAG-FURTHER] Further Considerations

1. **Fallback ordering**: Table generator → orthogonal rewrites → disk files → regex synthesis.
   This allows incremental adoption without breaking anything.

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

6. **Multi-CPU expansion roadmap**:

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













