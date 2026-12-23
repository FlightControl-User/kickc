# Symbolic addressing and indexed arithmetic

This continues the [86-case indexed addressing investigation](fragment-indexed-addressing.md). The new baseline freezes the 73 signatures where handwritten code was still smaller or faster under unknown placement. No benchmark names, locations or timings participate in the generator's decisions.

## What the compiler can prove

`FragmentBindingAddresses` resolves literal addresses and follows symbol references, pointer casts and byte displacements. For coalesced variables it uses the owner of the actual allocation. It recovers the extent of ordinary allocated data and initialized arrays. A known address of a runtime pointer variable only describes the storage of the pointer.

`FragmentIndexRanges` follows a short chain of single-definition byte values. An AND mask gives an upper bound and a left shift scales it with byte wrap taken into account. For example, the expression `table[idx & 15]` on a 16-word table reaches byte offsets 0 through 30. The high byte reaches 31 and still fits the 32-byte allocation. Without that index bound the last byte could be at offset 256. Mutable inputs, unsupported expressions and ambiguous definitions retain the full unsigned byte range.

`FragmentAddresses` stores immutable numeric, symbolic and range facts in the template key. Each symbolic address has an allocation identity, signed displacement, extent and eligibility for separation. Distinct ordinary compiler-owned objects in the default data segment can establish independence within their respective bounds. A common symbol still permits relative displacement reasoning in a custom segment. External declarations, opaque assembler data, ambiguous ownership, fixed placements and volatile objects do not receive a general separation guarantee.

## Alias and scheduling rules

The programmer respects [word boundaries](../../design/fragment-generator.html#word-boundaries). Two complete words can coincide or be disjoint, so a low-byte store cannot change a high-byte input. This also applies to a pointer copied as a word. A store can still overwrite a memory index or a pointer needed for a later read. The generator checks those dependencies separately.

`ProducerRegistry.ALIAS_RULES` evaluates the first applicable row when comparing addresses. Captured values need no pending memory read. A shared, pinned pointer uses its original address throughout the operation.

| Evidence | Decision |
| --- | --- |
| Same binding slot | Compare lane offsets and indices |
| Both numeric addresses known | Compare the reachable ranges modulo 65,536 |
| Same symbolic owner | Compare relative displacements without needing an absolute address |
| Distinct proven allocations | Separate only when the entire reachable interval for each byte is in bounds |
| Distinct direct variable slots | Use the allocator's direct-slot contract after checking actual aliases |
| No proof for an indexed access | Defer a potentially destructive store |

Equal index expressions cancel. Independent indices can meet anywhere in their permitted intervals. A store must also preserve any memory slot needed to reload a later index. `WideSchedule` records each threatened result byte separately and restores just those bytes in reverse save order. This also protects composition, copies, increment/decrement and shift schedules.

## Instruction choices

When the first store could change the memory index used to fetch the high input, `wide.alu.high-input` can read that input early into an available index register. Addition increments that register only on carry. Subtraction decrements it only on borrow. It requires a legal native load and store, unsigned byte extension and no required output flags.

In case 1641, X holds the index. The ordinary carry chain stores the low result immediately, even with unknown addresses.

```asm
clc
adc.a {c1},x
sta {m1}
lda #0
adc.a {c1}+1,x
sta {m1}+1
```

`MicroOp.Branch.skipNext` marks a local conditional operation. `MicroOps` prices its execution probability only when the matching local join follows the optional instruction. Code size and clobbers include both paths. The process setting `-Dkickc.fragment.highAdjustRate=0.5` is the assumed fraction of low operations needing a high-byte adjustment. It accepts a fraction from 0 to 1. In the absence of a measured workload it defaults to one half. This estimate ignores final branch page placement. It does not collect a profile at runtime.

`AsmFragmentCodeGenerator` supplies the statement index when selecting a template. If KickC already has effective liveness for an ordinary binary assignment, `FragmentRegisterPressure` identifies X and Y values live through the statement. A conflict triggers a constrained A* lookup for byte or wide ALU operations. The preferred template has a separate cache entry for the live set. `wide.alu.preload-index` can move a memory index to X when Y must survive. If preservation is impossible, the original clobber remains visible to KickC's allocation checks. Phi transitions, calls and manual overrides retain their existing handling.

## Measurements before applying the word boundary rule

The [reproduction instructions and frozen input](../../compiler/src/test/resources/fragment/synthesis/README.md) describe the four fixture modes. `IndexedArithmeticAudit` regenerates each case and checks the handwritten baseline. The symbolic fixture models bounded, separate allocations where their measured layouts permit it. The relative fixture supplies offsets in one relocatable image. Neither provides final base addresses to the solver. Those represent available proofs in controlled tests. Their success rate is not a prediction of how often real programs provide such evidence.

| Mode | Bytes | Executed cycles | Improved vs earlier generator | Ties with handwritten |
| --- | ---: | ---: | ---: | ---: |
| Earlier unknown-address run | 1,615 | 410,220 | | 0 |
| New unknown-address run | 1,615 | 409,196 | 5 | 0 |
| Numeric | 1,481 | 364,620 | 73 | 73 |
| Relative | 1,481 | 364,620 | 73 | 73 |
| Symbolic | 1,481 | 364,620 | 73 | 73 |
| Handwritten | 1,481 | 364,620 | | |

Each mode covers 13,344 ordinary generated inputs and the same number of reference inputs. The following unknown-address improvements all retained their original size.

| ID | Operation | Bytes | Prior cycles | New cycles |
| ---: | --- | ---: | ---: | ---: |
| 420 | Subtract byte constant from an indirectly named word | 18 | 16,128 | 15,820 |
| 457 | Add byte constant to a word indexed by X | 18 | 17,360 | 17,060 |
| 459 | Add byte constant to a word indexed by Y | 18 | 17,346 | 17,022 |
| 1641 | Add A to a word indexed by X | 16 | 2,288 | 2,244 |
| 1654 | Add A to a word indexed by Y | 16 | 2,286 | 2,238 |

Each mode also passed 28,140 additional low-address, overlap and boundary executions. The 219,312 total executions include repeated reference inputs. The machine-code comparison excludes the test harness terminator. All three informed modes reproduced the handwritten bytes in every tested constant profile for 41 signatures. The other 32 had equal measured size and speed with different instructions. The symbolic mode used one fewer clobbered register than the generic mode in 62 cases.

## Regression coverage and limits

* `TestFragmentAddresses` checks circular address ranges, correlated indices, memory-backed indices and allocation boundaries. `TestSymbolicBindings` compiles real C and checks mask and extent inference.
* `TestWideSchedule` exercises individual delayed stores. `TestCompositionAddressDependencies` executes alternative schedules, covering register stores that could overwrite unread inputs, live shift counts, displaced increment and decrement chains and reverse shifts.
* `TestMicroOpResolution`, `TestWideHighInput` and `TestWideIndexRules` check probability endpoints, byte and clobber accounting, flag constraints and actual execution. `TestFragmentRegisterPressure` compiles assignments with X and Y live, then checks the register allocator's other trial placements.
* `TestIndexedArithmeticAliasing` exercises symbolic and absolute layouts, including address wrap, register preservation and stack balance.

The scope is ordinary RAM. The overlap fixtures exclude the compiler's reserved scratch locations. Device timing, interrupt interleaving and arbitrary user assembler aliases are outside these tests. The fragment-level cost comparison excludes surrounding code. Individual byte decisions are combined into legal schedules that compete as A* edges. The search does not enumerate every possible instruction interleaving.

The local audit is under `target/fragment-verification/symbolic-73/verified`. The per-case report links each generated body. These artifacts can be removed by a clean build.
