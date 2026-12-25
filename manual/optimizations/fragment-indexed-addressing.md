# Indexed arithmetic and pointer independence

The 86 rows here are the original indexed arithmetic subset of the [419-case comparison](fragment-cost-schedules.md). The two runs differ only in which addresses the solver may use. Both execute the same 14,592 sampled inputs and compare against an independent expression evaluator.

| Implementation | Sum of bytes | Executed cycles | Handwritten wins | Ties | Generated wins |
| --- | ---: | ---: | ---: | ---: | ---: |
| Previous generator | 1,841 | 444,898 | 79 | 5 | 1 |
| New generator with unknown locations | 1,809 | 439,508 | 73 | 7 | 6 |
| New generator with the fixed test locations | 1,675 | 393,908 | 0 | 80 | 6 |
| Handwritten | 1,691 | 396,172 | | | |

One previous case traded size for speed. Each win in this table improves at least one of bytes or cycles without losing on the other. The byte total sums the largest assembled body for each signature. Cycles sum actual executions, including branches. These figures describe the sample, with no weighting by real program frequency.

Eight signatures improved without address facts. With the fixed test layouts, 81 improved. Neither mode regressed on either metric against the previous generator. The fixed-layout run supplies the addresses used to assemble the test fixtures. It gives the solver no register values or pointer contents. Actual compilations can fall anywhere between the two coverage figures or require more conservative schedules for overlapping objects.

## When can a result be written?

`FragmentBindingAddresses` reads literal pointer constants and allocated storage locations at instance lookup. A known location for a pointer variable says where its two bytes live. Its runtime target is still unknown. `AsmFragmentTemplateSynthesizer` keys a generated template by the typed expression shape and the immutable address facts. An unbound lookup cannot reuse an earlier proof.

`FragmentAddresses` compares the destination byte of each proposed store with all still-needed input bytes. A lane has a 16-bit base plus a displacement and possibly an unsigned byte index. Distances wrap modulo 65,536. Equal symbolic indices cancel. Different indices range independently from 0 to 255. An index loaded from memory is itself a dependency.

| Condition | Scheduling decision |
| --- | --- |
| Captured register or literal input | No remaining memory dependency |
| Same location and same index expression | Compare byte offsets |
| Different known locations | Compare reachable byte addresses and check index storage |
| Unresolved indexed target or runtime pointer | Defer a potentially destructive store |
| One final write via a zero-page pointer | Use the live pointer if its index can be represented |
| Repeated stores via a mutable pointer | Preserve the effective address across writes |
| Multiple views of one prepared pointer | Reuse the prepared address |

For 16-bit elements the programmer respects [word boundaries](../../design/fragment-generator.html#word-boundaries). In `dst[X] = src[X]` the two words are either identical or disjoint. The low-byte store cannot overwrite the source high byte. A copy can proceed low byte first, and an addition still needs to preserve the carry chain.

`ProducerRegistry.WIDE_ACCESS` selects address preparation by storage and write count. `WideSchedule` identifies the prefix of results to defer. The registered alternatives can hold a result in a free index register or on the stack. `WideIndexRules` offers in-place updates and signed-byte extension as additional A* edges. The same CPU opcode table validates and costs the instructions.

## Selected schedules

| Case | Previous bytes | Unknown locations | Fixed layout | Reusable decision |
| --- | ---: | ---: | ---: | --- |
| 122 | 19 | 17 | 17 | Reuse the effective pointer for the final byte write |
| 361 | 13 | 5 | 5 | Consume A directly and keep the original Y index |
| 470, 471 | 20 | 17 | 17 | Capture the subtrahend before moving the index from A to X |
| 474 | 16 | 14 | 14 | Complement A and add with carry set, then decrement the high byte only on borrow |
| 478 | 29 | 24 | 24 | Read the signed byte before reusing Y for the sign extension |
| 492 | 19 | 16 | 16 | Keep Y for the low byte and transfer it to X only on the borrow path |
| 1466 | 27 | 21 | 21 | Keep the sign extension in X across the low-byte addition |
| 1741 | 20 | 20 | 19 | Write low immediately only after separating the destination and pending array read |

For case 1741, `vwum1=vwum1_plus_pwuc1_derefidx_vbuxx`, the generic version saves the low result with `TAY`, reads both high bytes, and finishes with `STY {m1}`. The fixed-layout version can issue `STA {m1}` immediately, saving one byte and leaving Y unchanged.

Five schedules use a different clobber set that callers must respect. Cases 470 and 471 change from A/Y to A/X. Cases 478, 492 and 1466 now additionally clobber Y, X and X respectively. With fixed locations, 63 cases clobber fewer registers. Size and cycle counts measure individual fragments and exclude register allocation in the surrounding program.

## Address width and verification

A low absolute base exposed a separate correctness issue in 40 signatures. At `$d0` with X equal to `$80`, `LDA $d0,X` may encode as `B5 D0` and wrap to `$0050`. The required absolute instruction `LDA.a $d0,X` encodes as `BD D0 00` and reads `$0150`. The target checks the CPU table for a shorter indexed encoding. The lexer, fragment binder and assembly renderer preserve the explicit width through final output. This can change the spelling of otherwise identical instructions in strict comparisons.

Run `TestFragmentAddresses`, `TestFragmentGenerationCache`, `TestWideAccess`, `TestWideIndexRules`, `TestIndexedScalarArithmetic` and `TestIndexedArithmeticAliasing` for focused regressions. The local full stress run executed 30,894 inputs in each mode with zero failures. It checks memory results, undeclared register changes, control flow and stack balance, including low-page crossings and one-byte shifts of overlapping inputs. That run excluded scratch accesses at `$fc-$ff` and checked the lower hardware stack page through `$01df` for low address cases. The compiler now [binds scratch at each statement](../../design/fragment-generator.html#scratch). Volatile device access and interrupts remain outside this model.

The working directory `target/fragment-verification/indexed-86` contains the local `benchmark.csv`, `names.txt`, per-case assembly in `generic` and `bound`, and the stress and regression logs. A clean build can remove these artifacts.

## Where the 73 unbound wins remain

All 73 of these signatures tie the reference at the fixed test locations. The savings below compare the two generated versions. Each row describes the potentially overlapping operands. A read of the indexed destination itself counts as part of the update.

| Address dependency | Cases | Bytes saved | Cycles saved | Example |
| --- | ---: | ---: | ---: | --- |
| Direct destination and one pointer read | 32 | 40 | 21,504 | 1741 |
| Direct destination and two pointer reads | 16 | 26 | 7,872 | 1431 |
| Indexed destination and a direct input | 15 | 34 | 7,104 | 549 |
| Indexed destination and another indexed input | 8 | 32 | 8,736 | 479 |
| Unindexed constant pointer destination and a direct input | 2 | 2 | 384 | 200 |
| Total | 73 | 134 | 45,600 | |

The [symbolic scheduling follow-up](fragment-symbolic-scheduling.md) uses allocation identity, extent and index bounds to establish independence for relocatable arrays. Different binding names alone cannot prove this.

## Corpus comparison

The strict comparison generated all 1,926 signatures. It reported 871 exact matches, 76 order warnings and 979 assembly mismatches. Compared with the preceding 913 mismatches, three disappeared and 69 appeared. In 68 of those 69 cases the prior output differed only by explicit absolute addressing. In case 493 the generator now uses a conditional decrement on borrow, taking 17 bytes and 2,510 sampled cycles versus 18 bytes and 2,670 cycles for the reference.

The semantic replay covered the original 1,044 mismatches and 69 additional cases. All 979 current mismatches have a result, totaling 337,904 vectors with zero generated failures or rejected inputs. The separate overlap replay covered 275 signatures and 70,752 vectors. Architecture and ABI checks use their own models. They do not execute external firmware. The strict comparison intentionally continues to flag differing assembly.

The local files `semantic-979.csv` and `remaining-73.csv` join the results to the corpus indices. The strict report directory is `src/test/.target/20261221-224203`. The 799 passing fragment synthesis and micro-operation tests are separate from the strict text comparison.
