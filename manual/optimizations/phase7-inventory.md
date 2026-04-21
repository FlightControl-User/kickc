# Phase 7 Fragment Inventory

Generated 2026-04-21 by scanning `src/main/fragment/mos6502-common/` for any
fragment whose LHS or RHS uses an indexed/deref byte addressing mode (no nested
parens — those go to Phase 8).

Total: **104 fragments** matched. Categorized below.

## Legend

- **Category**:
  - `assign-store` — LHS is Phase 7 location; RHS is byte register/const.
  - `assign-load` — RHS is Phase 7 location; LHS is byte register/var.
  - `assign-cross` — LHS and RHS are Phase 7 locations (mem-mem copy).
  - `alu-rhs` — `A = A op P7` (RHS is Phase 7 location).
  - `alu-rmw` — `P7 = P7 op X` (read-modify-write on Phase 7 location).
  - `inc-dec-direct` — `P7 = _inc_/_dec_ P7` on indexed mem (lowers to `inc {c},x`).
  - `inc-dec-rmw` — `P7 = _inc_/_dec_ P7` on indirect (load+adc#1+store).
  - `shift-load` — `vbuaa = P7 _rol_/_ror_ N` (load + repeat shift).
  - `cmp-then` — Phase 3 conditional jump using P7 operand.
  - `widen` — Phase 6 byte→word with P7 byte source.
- **In Phase 7 byte-exact tests?**: ✅ in scope, ⬜ deferred to Phase 8/Phase 3 (compares).

## Inventory

| # | Signature | Category | Test? | Notes |
|---|---|---|---|---|
| 1 | `_deref_pbsz1=vbsaa` | assign-store | ✅ | DEREF_ZP store |
| 2 | `_deref_pbum1=_deref_pbum1_bor_vbuaa` | alu-rmw | ✅ | DEREF_MEM RMW; A-via prep, ldy#0 |
| 3 | `_deref_pbum1=_inc__deref_pbum1` | inc-dec-rmw | ✅ | DEREF_MEM in-place +1 |
| 4 | `_deref_pbum1=vbuaa` | assign-store | ✅ | DEREF_MEM store (Y-via prep) |
| 5 | `_deref_pbuz1=_deref_pbuz1_bor_vbuaa` | alu-rmw | ✅ | DEREF_ZP RMW |
| 6 | `_deref_pbuz1=vbuaa` | assign-store | ✅ | DEREF_ZP store |
| 7 | `pbuc1_derefidx_vbuaa=vbuaa` | assign-store | ✅ | `tax; sta {c1},x` |
| 8 | `pbuc1_derefidx_vbuxx=_dec_pbuc1_derefidx_vbuxx` | inc-dec-direct | ✅ | `dec {c1},x` |
| 9 | `pbuc1_derefidx_vbuxx=_inc_pbuc1_derefidx_vbuxx` | inc-dec-direct | ✅ | `inc {c1},x` |
| 10 | `pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuyy` | assign-cross | ✅ | `lda {c1},y; sta {c1},x` |
| 11 | `pbuc1_derefidx_vbuxx=vbuaa` | assign-store | ✅ | `sta {c1},x` |
| 12 | `pbuc1_derefidx_vbuyy=_inc_pbuc1_derefidx_vbuyy` | inc-dec-rmw | ✅ | indirect-Y via load/adc#1/store |
| 13 | `pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuxx` | assign-cross | ✅ | `lda {c1},x; sta {c1},y` |
| 14 | `pbuc1_derefidx_vbuyy=vbuaa` | assign-store | ✅ | `sta {c1},y` |
| 15 | `pbum1_derefidx_vbuc1=pbum1_derefidx_vbuyy` | assign-cross | ⬜ | Y-prep variant; per-file order |
| 16 | `pbum1_derefidx_vbuc1=vbuaa` | assign-store | ✅ | DEREF_MEM store with `ldy #{c1}` |
| 17 | `pbum1_derefidx_vbuyy_eq_pbum2_derefidx_vbuyy_then_la1` | cmp-then | ⬜ | Phase 3 |
| 18 | `pbum1_derefidx_vbuyy_neq_0_then_la1` | cmp-then | ⬜ | Phase 3 |
| 19 | `pbum1_derefidx_vbuyy=_dec_pbum1_derefidx_vbuyy` | inc-dec-rmw | ✅ | DEREF_MEM_Y RMW |
| 20 | `pbum1_derefidx_vbuyy=pbum1_derefidx_vbuyy_plus_1` | inc-dec-rmw | ✅ | same |
| 21 | `pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy` | assign-cross | ⬜ | cross-mem |
| 22 | `pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_band_vbuc1` | alu-rmw cross | ⬜ | dual ZP slot, per-file order |
| 23 | `pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_bor_vbuc1` | alu-rmw cross | ⬜ | dual ZP slot |
| 24 | `pbum1_derefidx_vbuyy=vbuaa` | assign-store | ✅ | DEREF_MEM_Y store (Y-save+Y-via prep) |
| 25 | `pbuz1_derefidx_vbuyy=_byte_vwum2` | assign-cross | ⬜ | byte-extract RHS |
| 26 | `pbuz1_derefidx_vbuyy=_dec_pbuz1_derefidx_vbuyy` | inc-dec-rmw | ✅ | IDX_ZP_Y RMW |
| 27 | `pbuz1_derefidx_vbuyy=_inc_pbuz1_derefidx_vbuyy` | inc-dec-rmw | ✅ | special carry-first ordering in file |
| 28 | `pbuz1_derefidx_vbuyy=pbuz1_derefidx_vbuyy_minus_1` | inc-dec-rmw | ✅ | sec/sbc#1 form |
| 29 | `pbuz1_derefidx_vbuyy=pbuz1_derefidx_vbuyy_plus_vbuaa` | alu-rmw | ⬜ | A-on-both-sides; carry-first ordering |
| 30 | `pbuz1_derefidx_vbuyy=pbuz2_derefidx_vbuyy` | assign-cross | ⬜ | dual zp ptr |
| 31 | `pbuz1_derefidx_vbuyy=vbuaa` | assign-store | ✅ | `sta ({z1}),y` |
| 32 | `pbuz2_derefidx_vbuyy_lt_pbuz1_derefidx_vbuyy_then_la1` | cmp-then | ⬜ | Phase 3 |
| 33–37 | `vboaa=*_eq/_neq_*` | cmp-then (Phase 3) | ⬜ | Phase 3 |
| 38–45 | `vbuaa_eq/ge/gt/le/lt/neq_*_then_la1` | cmp-then (Phase 3) | ⬜ | Phase 3 |
| 46 | `vbuaa=_byte_pbuc1_derefidx_vbuxx` | assign-load | ⬜ | byte-extract op |
| 47 | `vbuaa=_byte_pbuc1_derefidx_vbuyy` | assign-load | ⬜ | byte-extract op |
| 48 | `vbuaa=_deref_pbuz1` | assign-load | ✅ | DEREF_ZP load |
| 49 | `vbuaa=pbuc1_derefidx_vbuxx` | assign-load | ✅ | `lda {c1},x` |
| 50 | `vbuaa=pbuc1_derefidx_vbuyy` | assign-load | ✅ | `lda {c1},y` |
| 51 | `vbuaa=pbum1_derefidx_vbuyy` | assign-load | ✅ | DEREF_MEM_Y load |
| 52 | `vbuaa=pbum1_derefidx_vbuyy_band_vbuc1` | alu-rhs | ⬜ | needs DEREF_MEM_Y in ALU RHS |
| 53 | `vbuaa=pbum1_derefidx_vbuyy_plus_vbuc1` | alu-rhs | ⬜ | same |
| 54 | `vbuaa=pbuz1_derefidx_vbuyy` | assign-load | ✅ | `lda ({z1}),y` |
| 55–60 | `vbuaa=pbuz1_derefidx_vbuyy_minus_*` | alu-rhs | ✅ for vbuc1/vbuaa form via existing path | already partially supported |
| 61 | `vbuaa=pbuz1_derefidx_vbuyy_plus_pbuz1_derefidx_vbuc1` | alu-rhs nested | ⬜ | Phase 8 |
| 62–73 | `vbuaa=pbuz1_derefidx_vbuyy_rol_N` / `_ror_N` | shift-load | ✅ already covered by Phase 4 |
| 74–88 | `vbuaa=vbuaa_band/bor/bxor/minus/plus_*P7*` | alu-rhs | ✅ extend existing path |
| 89 | `vbuaa=vbuaa_bor_pbuz1_derefidx_vbuxx` | alu-rhs | ✅ via IDX_ZP_X |
| 90 | `vbuxx_neq_pbum1_derefidx_vbuyy_then_la1` | cmp-then | ⬜ | Phase 3 |
| 91 | `vbuxx=pbuc1_derefidx_vbuyy` | assign-load | ✅ | `ldx {c1},y` |
| 92 | `vbuyy=pbuc1_derefidx_vbuxx` | assign-load | ✅ | `ldy {c1},x` |
| 93–104 | `vw*=*_word_/_sword_*` | widen | ⬜ | Phase 6 multi-byte territory |

## Test categories (for `TestFragmentTableGeneratorIndexed`)

1. **AssignStore** — items 1, 4, 6, 7, 11, 14, 16, 24, 31. (9 fragments)
2. **AssignLoad** — items 48, 49, 50, 51, 54, 91, 92. (7 fragments)
3. **AssignCrossSimple** — items 10, 13. (2 fragments — same indexed-const base, swap X/Y)
4. **AluRhs** — items 74–89 minus deferred (~14 fragments).
5. **AluRmwSinglePtr** — items 2, 5. (2 fragments)
6. **IncDecDirect** — items 8, 9. (2 fragments)
7. **IncDecRmwSinglePtr** — items 3, 12, 19, 20, 26, 28. (6 fragments — note item 27 has carry-first ordering, special-cased)

Total in-scope byte-exact tests: ≈ 42 fragments.

