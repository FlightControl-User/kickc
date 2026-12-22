# Whole-program measurements of symbolic addressing and scheduling

This follows the [73-signature study](fragment-symbolic-scheduling.md). The question here is whether the compiler reaches the same decisions when it compiles C, chooses registers and optimizes the surrounding code.

**The measurable benefit came from keeping live registers available across statements.** The current compiler produced 16 fewer code bytes and used 111 fewer emulated cycles across 140 completed program pairs. Two programs ran faster, two ran slower and one changed registers at equal size and cost. The other 135 binaries were byte-identical. All five changed programs passed independent output checks. This sample gives little evidence of a general speedup.

## Workload and comparison

I used 145 unmodified C sources from `src/test/kc`. They include all 33 `rt` programs, targeted array, pointer, indexing and arithmetic tests, and larger examples such as `examples/memfast/memfast`, `screen-center-angle` and `screen-center-distance`. The selection deliberately favors relevant operations. It includes negative compiler tests and is not a random sample of applications. The three artificial controls are reported separately.

I compared the prior indexed-arithmetic build with the symbolic-address and register-pressure build. Both use the A* generator. Neither result measures the difference from a handwritten-fragment compiler. The earlier compiler already had numeric address reasoning. The later build also changed the collection of numeric facts, so the overall change cannot all be attributed to symbolic addresses.

| Population | Programs | Linked Code bytes | PRG payload bytes | Executed instructions | Emulated cycles |
| --- | ---: | ---: | ---: | ---: | ---: |
| Completed before | 140 | 14,079 | 20,943 | 236,403,547 | 715,898,906 |
| Completed after | 140 | 14,063 | 20,927 | 236,403,508 | 715,898,795 |
| Independently checked and passing before | 123 | 13,316 | 18,474 | 236,395,812 | 715,868,517 |
| Independently checked and passing after | 123 | 13,300 | 18,458 | 236,395,773 | 715,868,406 |

These are sums of one execution per program. The 16-byte reduction is 0.114% of code. The speed difference is about 0.000016% of total cycles. `test-multiply-16bit` accounts for 686,742,697 cycles by itself. Without it, the totals are 29,156,209 and 29,156,098 cycles, still a difference of just 111 cycles. The median change is zero.

## Every changed program

| Source | Code before → after | Payload before → after | Cycles before → after | Explanation |
| --- | ---: | ---: | ---: | --- |
| `inner-index-problem` | 55 → 49 | 79 → 73 | 379 → 353 | The low byte waits on the stack, freeing Y for the five-iteration loop. |
| `old-keywords` | 87 → 83 | 91 → 87 | 2,258 → 2,137 | Adding two via A avoids using X for the increment. X keeps the screen index for all 20 iterations. |
| `signed-indexed-subtract` | 257 → 249 | 295 → 287 | 33,665 → 33,699 | The caller keeps X across 27 calls, while the callee uses Y and always updates the high byte. |
| `word-array-0` | 39 → 41 | 43 → 45 | 66 → 68 | With numeric facts the copy stores each low byte immediately. The next consumer reloads it from zero page instead of using TXA. |
| `rt/eightqueens` | 1,776 → 1,776 | 1,960 → 1,960 | 6,125,844 → 6,125,844 | Allocation exchanges X and Y in a search loop. It still finds 92 solutions. |

### Why the smaller subtraction took longer

The caller saves 138 cycles. In the callee, 27 high-byte updates at 11 cycles cost 297 cycles. The original conditional decrement cost 135 cycles, with 18 no-borrow paths at three cycles and nine borrow paths at nine cycles. This adds 162 cycles. Moving the hexadecimal print table from `$0906` to `$08fe` adds ten indexed-read page crossings. The net change is −138 + 162 + 10 = **34 extra cycles**.

### Why the word copy regressed

The generator correctly proved that the two source words at `$0402` and `$0404` are separate from the zero-page destinations. A locally cheaper order lost the low byte in a register that the next statement could have reused. Removing symbolic facts alone kept the regression. Removing all address facts restored 43 payload bytes and 66 cycles. The ordinary run reads zeroes, so the comparison also seeded the two words with bytes `12 34 AB CD` and verified all four bytes at `$04f0` on both builds.

## Where the rules applied

The trace recorded 245,275 fragment lookup attempts across the 140 completed programs. A live X or Y conflicted with the initial selection on 643 requests. A preserving template was available on 204 requests, including repeated trials and cache hits. Only **three** protected sites reached final code. They executed 52 times. Counting attempts as delivered improvements would substantially overstate the effect.

There were 2,150 generated sites in final assembly chunks across 498 distinct signatures. Of those, 2,148 retained at least one original instruction after optimization. The first retained instructions were reached 43,113,988 times. The next table counts sites and visits to those instructions. A single site may have both a symbolic base and an index bound.

| Evidence or selected rule | Sites | Programs | Visits |
| --- | ---: | ---: | ---: |
| Numeric base available | 193 | 62 | 105,094 |
| Symbolic base available | 44 | 20 | 21,763 |
| Index range available | 33 | 19 | 4,548 |
| Symbolic base and wide arithmetic | 10 | 7 | 163 |
| Alias table consulted while generating the selected template | 124 | 34 | 12,521,973 |
| Numeric address row | 37 | 18 | 13,419 |
| Direct-slot row | 70 | 15 | 12,504,403 |
| Unknown overlap fallback | 17 | 11 | 4,151 |
| Same-slot, relative-symbol or separate-allocation row | 0 | 0 | 0 |
| Selection changed by dropping symbols and ranges in local replay | 0 | 0 | 0 |
| Selection changed by dropping register protection in local replay | 3 | 3 | 52 |

At the 44 symbolic sites, 26 template searches never consulted the alias table. Four took the numeric row and 14 had insufficient evidence to prove independence. A template can compare several byte pairs while exploring schedules. The table counts a matching site once, including uses of a cached template. The CPU never executes the compiler's alias predicates.

| Selected wide arithmetic rule | Sites | Programs | Visits |
| --- | ---: | ---: | ---: |
| `wide.alu` | 93 | 26 | 4,247,232 |
| `wide.alu.carry` | 40 | 18 | 8,267,582 |
| `wide.alu.stream` | 3 | 3 | 31 |
| `wide.alu.signed-byte` | 1 | 1 | 11 |
| `wide.alu.index-x`, `wide.alu.preload-index`, `wide.alu.high-input` | 0 | 0 | 0 |

No selected real-program signature matched the frozen 73 by exact spelling. Only `signed-indexed-subtract` matched one of the larger group of 86. Allocation changes a signature when it changes the index register, so an exact match is narrower than a match by expression family. A count of handwritten variants is a poor estimate of workload frequency.

## Controls and targeted experiments

* **Bounded index.** A 16-word table with `idx & 15` produced offsets 0 through 30. The final high byte fits the 32-byte allocation. Both the symbol and the range were required. The payload went from 106 to 105 bytes and execution from 108 to 106 cycles.
* **Large independent objects.** A 256-word table gave a separation proof even without an index bound. The payload went from 584 to 583 bytes and execution from 106 to 104 cycles.
* **Live register.** The previous build rejected the control because the addition destroyed a live Y. The current build preserved Y and completed in 157 cycles with a 105-byte payload. Removing register protection reproduced the failure.
* **A missing loop proof.** In `inner-index-problem`, the source bounds the loop index to 0 through 4. The inferred byte range was 0 through 254. A diagnostic copy supplied the independently justified 0 through 8 range for this program only. The existing separate-allocation rule fired and removed the low-byte stack save and restore. The payload went from 73 to 71 bytes and execution from 353 to 318 cycles. All five words of both arrays still equalled five. No such bound was assumed for other programs.
* **Conditional high-byte update.** In a separate assembly copy of `signed-indexed-subtract`, a BCS skipped the three high-byte instructions when subtraction required no borrow. The payload rose from 287 to 289 bytes and the print table moved to `$0900`. The program took 33,563 cycles, saving 136 compared with the current compiler and 102 compared with the previous build. All nine signed values and printed lines matched. A reusable rule would need ordinary memory, dead output flags and an appropriate cost for the branch.

The controls and modified experiments are excluded from all real-program totals. My first control setup seeded RAM before entry. The generated startup code then cleared both inputs. I reran with explicit C initializers and checked the nonzero sum and preserved byte. The first scratch branch edit also matched an unrelated load and failed assembly. The successful experiment changes only the high-byte update in `sub`.

## Whole-program isolation runs

In diagnostic builds I also disabled each input independently and recompiled all 145 sources. I compared the linked binaries byte for byte, allowing the allocator and optimizer to run normally.

* Keeping only numeric addresses reproduced the current binaries for every executable case after one retry. `word-array-1` initially reported a missing `vwuz1=pwuc1_derefidx_vbuaa`. Both a default-budget retry and an extended-budget retry produced the current binary.
* Disabling live-register protection restored the previous binaries for `inner-index-problem`, `old-keywords`, `signed-indexed-subtract` and `rt/eightqueens`. All 137 other compiled programs kept their current binaries. The first three have surviving protected sites. In `rt/eightqueens` protection affected allocation trials even though no protected site remained.
* A narrower run with all address facts removed restored the old `word-array-0` binary. Isolating the numeric information showed why the change persisted when the other inputs were removed.

The three programs with protected sites together save 18 code bytes and 113 cycles. The word-copy regression costs two bytes and two cycles. The five changed programs account for the entire net difference.

## Errors and limits

Both builds compiled 141 of 145 sources. Three of the four compiler errors are expected diagnostics in `TestProgramsFast`. `array-uninitialized` lacks a size, `arrays-nonstandard-syntax` is invalid syntax, and `function-as-array` indexes a function. The following issues deserve separate attention.

* **Missing widening rule.** The positive test `array-16bit-lookup` fails during register uplift on `vwuz1=vbuxx`. Passing an unsigned byte in X to a word parameter needs a low-byte store and a zero high byte. The implicit conversion path reaches a multi-byte assignment limited to the accumulator, while the explicit conversion can use the wide-copy composition path. A shared widening rule should cover both.
* **Incorrect swap.** In `pointer-swap`, both binaries print `$36` at `$0452` instead of `$03`. Before the second call, the generated code copies `newbuffer` to `tempbuffer`, then copies the overwritten temporary back. Both pointers refer to buffer 2. This suggests checking the handling of simultaneous copies across calls before changing individual arithmetic fragments.
* **Initializer missing from the load image.** In `rt/loophead-problem`, the initial character 'a' should encode to `$01`. Both runs write `$00` to `$0428`. The linker places the initializer at `$0828` in Result. The PRG ends at `$0827`. The fixture therefore disagrees with its C initializer on a fresh machine.
* **Missing hardware environment.** `pointer-const` scans for the character '0' in BASIC ROM at `$a004`. The flat-memory CPU does not supply that ROM. Both builds hit the 100-million-instruction cap. I excluded this pair from completed-run performance.
* **No independent output oracle.** Fifteen completed pairs had byte-identical binaries but no useful independent check in this environment. Some have no escaping result. Others read blank RAM or contain invalid or uninitialized accesses. The CSV identifies each one. The two output discrepancies above are excluded from the passing subset too.

## How to interpret the measurements

I used the repository's `rt` MOS6502 target, standard register allocation and long-branch handling, KickAssembler and a fresh `InProcess6502Runtime` per run. Code is the inclusive Code range in the assembler map. Payload excludes the PRG's two-byte address header and includes the four-byte entry stub and linked data. Execution starts at `$0801`. I required the emulator's RTS-unwind marker, PC `$0804` and SP `$ff`. The count includes the initial JSR and final RTS. A BRK encountered inside the program is an error. Cycles are simulated CPU cycles, with no C64 device or ROM timing. The screen-center checks recompute all 1,000 output values for each program and ignore the CIA timing display.

The primary runs used separate Temurin 25.0.4 JVMs with identical flags and dependencies. I compiled the Java harness with `--release 17` and used `-XX:TieredStopAtLevel=1 -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Xmx900m` for the primary JVMs. The earlier `indexed-86/current` snapshot contains 1,469 classes. The newer `symbolic-73/combined` snapshot contains 1,485. The 67 changed, added or removed class files all fall under the fragment package.

A separate observer used scratch copies of compiler classes. It joined selected templates and emitted instructions by identity, discarded allocation-trial chunks, and placed zero-byte labels at each site's first surviving instruction. Program-counter counters then measured dynamic visits. I checked the observed PRGs against the uninstrumented ones before using the counts. Instructions reached via an internal branch can bypass a site's first instruction. Visits are a frequency indicator, not a division of every cycle among fragments.

The observer initially tried to extract a string body from inline assembler represented by a parse tree. The corrected trace counts templates from the generator cache and excludes such bypasses. On each selected site I replayed generation with just numeric facts, without index ranges and without register protection, varying one input set at a time. The separate whole-program runs also let allocation decisions change.

`test-multiply-16bit` exceeded the normal execution budget. Its original before, after and corrected trace binaries were identical, with matching PC, stack and 310,178,572 cycles at 100 million instructions. I executed the shared binary to a balanced return at 226,081,529 instructions and checked its multiplication self-test. A local copy of the emulator skipped human-readable operand formatting with tracing off to accelerate the extended run. The instruction and cycle logic stayed unchanged. This check is included once per build.

Two source files, `ProducerRegistry.java` and `ValueProducerTable.java`, were newer than the measured build when I checked again. I recompiled the entire fragment package against the newer class tree and rebuilt all 145 programs with and without observation. The same four sources failed and all 141 assembled binaries matched. For the 140 completed pairs I also compared the selected rules, address evidence and site locations against the original traces. All matched.

The primary figures use the original paired binaries. In a separate standalone run the older compiler moved a multiplication helper's index to zero page and produced 1,536 additional cycles at unchanged payload size. A separate cold trace compilation also reported missing `_deref_pbuc1=_deref_pbuc2` even though the same source compiled on other runs. These are repeatability concerns. No specific timeout cause was established. Comparing different compile orders or JVM settings would be unreliable for effects this small.

## What I would change first

1. Fix and test the pointer-copy hazard and implicit byte-to-word widening. Add a runtime check for the second swap and a nonzero sentinel at the end of the array lookup's destination. Keep the missing Result initializer as a separate fixture issue.
2. Teach `FragmentIndexRanges` to derive a bound for a single-entry counted loop when the induction variable, exit comparison, unsigned wrap and scaling are all proven. Reuse the existing `FragmentAddresses` containment test. The loop experiment demonstrates a benefit without an additional arithmetic pattern.
3. Offer the no-borrow branch as a candidate in the wide arithmetic table. Consider both carry probability and the cost of the high-byte operation. Never skip observable memory operations. The isolated change is evidence from one program, not a general legality proof.
4. Score short producer/consumer sequences when the next statement immediately reads a copied byte. The `word-array-0` result shows why a standalone fragment-cost minimum can lose after register reuse.
5. Record a distinct search-timeout diagnostic, separate from a genuinely missing rule, and compare repeated compilations under the same JVM settings before accepting a small speed gain.

## Evidence

* [Per-program comparison](../../target/fragment-verification/programs/comparison.csv) includes initial and isolated builds, output checks and binary hashes.
* [Final site records](../../target/fragment-verification/programs/sites.csv) include signatures, address facts, alias rows, selected schedules, replay results and PC visits. Filter `suite` to `real`.
* [Refreshed source comparison](../../target/fragment-verification/programs/refreshed.csv) checks newly compiled binaries and diagnostic traces.
* [Archived measurement package](../../target/fragment-verification/programs/program-audit.zip) includes the raw results, working scripts and instructions for rechecking the data. Keep a copy outside `target` before cleaning the build.
