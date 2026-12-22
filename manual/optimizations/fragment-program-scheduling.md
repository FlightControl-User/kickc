# Fragment scheduling in compiled KickC programs

This comparison starts with the [previous symbolic-address build](fragment-program-measurements.md). Both builds use the fragment generator. The default objective favors size. The cycle counts come from emulated execution of the linked program, including the entry stub. Payload sizes omit the two-byte PRG load address.

## Address calculation

The compiler retains its original pointer scaling. There is no new runtime bounds check, automatic index promotion or warning. The range proofs in `FragmentIndexRanges` are compile-time inputs to scheduling. An unknown range leaves the conservative schedules available.

`array-16bit-lookup.c` exposes the difference between an array bound and a byte offset. The source lookup masks its index with `0x7f`. The destination is a separate word pointer at `$0400`. Its 129th word starts at `$0500`. The byte-sized index passes through `TYA, ASL, TAX`, so 128 times two wraps to zero. This writes the first word again. The loop's `CPY #$81` implements the loop termination in the C source.

Seeding the destination with `$55` exposed the missed write. The original source now compiles but leaves `$5555` at `$0500`. In an isolated copy, `SCREEN[(word)idx]` wrote all 129 words and preserved the two following guard bytes. The explicit cast cost 348 bytes and 17,606 cycles for the complete program versus 309 bytes and 9,586 cycles for the incorrect version. The incorrect version is excluded from optimization comparisons.

An experimental change to widen offsets in `Pass1PointerSizeofFix` cost 161,834 extra cycles in the two screen demos. It was removed. Both demos now have the same binaries and cycle counts as the baseline. An optional compile-time diagnostic could point out a provable offset wrap and suggest casting the index before scaling.

## Selection rules

| Class | Decision | Evidence or restriction |
| --- | --- | --- |
| `FragmentGoalBuilder`, `CompositionRules` | Route implicit and explicit register widening through the same byte composition rules | Preserve the source signedness and explicit intermediate conversions. This is separate from index scaling. |
| `Pass3PhiLifting` | Save an old input on its incoming edge before an earlier copy overwrites it | The old `pointer-swap` output lost a pointer during call preparation. |
| `FragmentIndexRanges` | Use a tested edge, a seeded unit increment or a complete set of incoming values to bound an SSA byte | Missing predecessors, possible wraparound and unstable inputs limit the proof. |
| `FragmentBindingAddresses`, `FragmentAddresses` | Retain numeric addresses alongside ownership and size for compiler-allocated zero-page storage | Numeric aliasing takes priority. Separate objects require contained accesses. Fixed or volatile storage cannot acquire this ownership proof. |
| `ProducerRegistry`, `WideRules`, `WideIndexRules` | Compete with a carry-dependent high-byte update | Restrict the indexed alternative to ordinary in-place memory with no required output flags. The speed estimate assumes a 50% adjustment rate by default. |
| `FragmentRegisterPressure`, `FragmentGoal`, `FragmentAStarSolver` | Price an immediate byte projection before merging terminal candidates | Charge only the predicted use for ranking. Report the actual instructions of the selected fragment. Include the hint in the cache key. |
| `Pass5UnnecesaryLoadElimination` | Share load removal and native transfer selection through a four-register table | Retain the final assembly pass for register facts spanning fragments. |

The existing deterministic expansion limit and search exhaustion diagnostic were retained. The test run includes cold and warm compilation, budget exhaustion and retry.

## Whole-program results

The run used 144 unmodified C sources with the `rt` platform. The earlier `pointer-const` ROM-dependent case was excluded. The whole-program run skipped formatting instruction text while tracing was off. The focused speed run and seeded probes used the normal emulator. These measurements cover selected programs and inputs.

| Matched population | Programs | Payload before | Payload after | Cycles before | Cycles after |
| --- | ---: | ---: | ---: | ---: | ---: |
| Completed in both builds | 140 | 20,927 | 20,924 | 715,898,795 | 715,898,667 |
| Passed independent checks in both original measurement tables | 123 | 18,458 | 18,441 | 715,868,406 | 715,868,256 |

The second row excludes formerly incorrect programs. The unchanged and very long multiplication test dominates the cycle total. Among matched programs, 130 binaries were byte-identical.

| Program | Payload change | Cycle change | Result |
| --- | ---: | ---: | --- |
| `inner-index-problem` | −2 | −35 | Proved byte offsets 0 through 8. |
| `rt/loophead-problem-2` | −3 | −58 | Passed screen and guard checks. |
| `rt/loophead-problem-3` | −1 | −1 | Passed both register checks. |
| `word-array-0` | −2 | −2 | Retained the low byte in X for a transfer to A. |
| `word-array-1` | −5 | −29 | Removed a stack save, restore and high-byte reload. |
| `word-pointer-math` | −4 | −25 | Passed the source-defined screen checks. |
| `word-pointer-math-0` | −2 | −2 | Verified separately with seeded inputs. |
| `inline-word`, `test-division` | 0 | 0 | Different binaries with matching measured costs and correct results. |
| `pointer-swap` | +16 | +24 | Corrected the destructive copy. The baseline fails the output check. |

With `-Dkickc.fragment.cost=speed`, `signed-indexed-subtract` used 289 bytes and 33,563 cycles versus 287 bytes and 33,699 cycles under the default policy. The conditional branch skips the upper byte when the low-byte subtraction has no borrow. All nine signed words and the screen output matched.

## Verification and limitations

The main measurement table records 124 passing checks, 15 programs without a dedicated check, two failed checks and three compiler rejections. A follow-up ran both versions of `word-pointer-math-0` and `word-array-0` on 128 seeded inputs each, including guard bytes. All 512 executions passed. The other 14 programs without checks had byte-identical binaries.

* `array-16bit-lookup` fails at word 128 as described above.
* `rt/loophead-problem` fails in both builds. The initialized `opcode` byte at `$0828` is in the unloaded `Result` segment. The PRG ends at `$0827`. Moving that byte into `Data` in an isolated copy restored the expected output for one additional byte and the same 109 cycles. The fixture is unchanged.
* `array-uninitialized`, `arrays-nonstandard-syntax` and `function-as-array` were rejected in both builds.

All 855 fragment synthesis and micro-operation tests passed in the Java 17 compilation and JUnit run. The runner retained temporary files under the build directory because Windows locked assembler output during JUnit cleanup. The repository-wide reference suite was not run and legacy assembly references were not regenerated.

Local run artifacts are under `target/fragment-verification/program-next`. The default and speed tables are `checked.csv` and `checked-speed.csv`. The full test log is `verified-suite.log`. Earlier experimental runs in that directory include the discarded index promotion.
