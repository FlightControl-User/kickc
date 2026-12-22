# Fragment scheduling and cost policies

The generator searches legal implementations of a typed goal. ProducerRegistry selects the applicable producer rows. Each producer emits instructions, the CPU supplies sizes and timing metadata, and FragmentGraphPolicy rejects disallowed effects. This separation lets a new CPU supply another implementation without adding signature-specific cases to the solver.

## Choosing an objective

The default is **size first**. Start the compiler JVM with `-Dkickc.fragment.cost=speed` to minimize estimated cycles first. Use `-Dkickc.fragment.cost=size` for the default. The JVM reads this setting once when the policy class loads. This keeps the compiler's generated-template cache consistent for its lifetime. Manual platform overrides retain precedence.

A caller with a typed goal can make a local choice and preserve a register at the same time.

```java
var policy = FragmentGraphPolicy.withProtected(ResourceNode.X)
        .optimizing(FragmentGraphPolicy.Objective.SPEED);
var solution = FragmentAStarSolver.solveGoal(goal, policy);
```

| Objective | First comparison | Second comparison | Estimate of remaining cost |
| --- | --- | --- | --- |
| SIZE | Bytes | Estimated cycles | Lower bound in bytes |
| SPEED | Estimated cycles | Bytes | Zero, giving uniform-cost search |

Both orders keep FIFO ties. The frontier, repeated-state checks and eviction from the bounded dominance index share the comparator. A state can dominate another only if it preserves its known values and status facts and costs no more in either dimension. Stack padding uses the same comparator outside graph search.

Static cycle costs add the metadata of the emitted instructions once. Loop trip counts, branch frequency and page crossings affect real execution. A smaller straight-line estimate can lose on a workload that usually skips a conditional tail. Speed mode also explores more states on some goals. The normal search time limit still applies.

## Decisions worth reusing

| Situation | Alternative offered | Required evidence |
| --- | --- | --- |
| Both byte addresses use Y | Stage only memory pointer bases and reuse Y | No competing preparation changes the index. A wrapped or projected access still needs full address arithmetic. |
| A contains one compared byte | CMP or EOR the other byte in place | The addressing sequence preserves A. Nested absolute indexing can use the complementary X or Y. Keep the scratch alternative for protected registers. |
| A comparison produces a Boolean | Use a preloaded answer with CPX or CPY, normalize an XOR difference, rotate carry into A, or branch | Only a final byte comparison can use the XOR or preload rules. Joined word comparisons keep their mismatch handling. |
| A zero-extended byte meets a word | Test the high byte first when it can settle the sign, or load it after comparing low bytes without changing carry | Order, sign and equality determine which high-byte outcomes settle the comparison. |
| An in-place operation has a shorter unsigned source | Run the low carry chain and conditionally increment or decrement the remaining bytes | No sign extension in the skipped bytes, and writes cannot destroy unread inputs. |
| A constant shift also copies a value | Shift on the first load, then rotate subsequent lanes in carry order | The overlap schedule permits the traversal or defers stores. |
| A partial result needs saving | Use X or Y in place of a push and pull | The register is free across the whole interval and permitted by the caller. |
| A CPU provides a native operation | Offer NEG, ASR, ANC with ROL, AXS, LAX, Z operations or a Q-register schedule | Validate the actual CPU opcode and addressing mode, including all clobbers. |
| Size or index of a block transfer is known | Specialize literal sizes and reuse a loop counter or shared address index | Distinguish literal sizes from bindings. Preserve a mutable base and count when stores may overlap them. |

Zero-page destination pointers can point to their own storage. A multi-byte write may change the next address. Distinct names alone do not rule this out. The conservative path snapshots the pointer. The signatures also lack volatility and alignment guarantees. Indexed zero tests retain the original reads and short circuits. Direct memory reductions assume ordinary RAM. No page-aligned fast path is selected from a placeholder alone.

## Measurement on the 419 original handwritten wins

The cohort is pinned by case index, CPU, directory and signature from the [alias audit](fragment-alias-audit.md). The starting build already tied 18 entries. The other 401 started as manual wins. No manual fragment was changed to obtain these results. The table compares assembled maximum sizes across each binding profile. A win requires an improvement in at least one metric with no loss in the other.

| Group | Cases | Bytes before | Bytes after | Cycles before | Cycles after |
| --- | ---: | ---: | ---: | ---: | ---: |
| Ordinary MOS6502 | 354 | 7,954 | 6,964 | 3,711,790 | 3,319,110 |
| MOS6502 special cases | 3 | 52 | 52 | 7,470 | 7,470 |
| Extended CPUs | 62 | 445 | 340 | 800.5 | 626 |

The MOS6502 columns sum measured execution cycles over sampled inputs. The extended CPU columns sum instruction metadata per body. Keep those units separate. Summing bytes gives 8,451 before and 7,356 after, a 13.0% reduction. This is a corpus total. Real program sizes depend on usage and register allocation.

* **263** generated bodies improved and 156 retained their costs. In the fixed group none grew or took more measured or estimated cycles.
* **12** generated bodies beat the reference, 185 tied, 10 traded size against cycles and 212 still favored manual code. All 62 extended CPU entries tied. Of the 185 ties, 167 are new.
* The remaining manual wins include 115 arithmetic, 38 comparisons, 33 indirect transfers, 18 shifts, 5 bitwise operations, 2 calls and 1 direct transfer or cast.
* 49 schedules introduced a register clobber relative to the starting build. Of these, 44 added Y, four added X and one added A. 36 dropped at least one earlier register clobber. These counts can overlap. Use protected-register policies when a register must survive.

### Examples

| Case | Reason for the change | Bytes before and after |
| --- | --- | --- |
| 347 | Keep the same Y across two memory pointers | 36 to 26 |
| 691 | Use the overflow flag and the reversed signed difference to form a Boolean | 19 to 13 |
| 699 and 702 | Load the probable inequality result before CPX or CPY | 10 to 8 |
| 1027 | Load the inner index directly into X while A holds the compared byte | 16 to 8 |
| 1217 | Combine the copy with the first arithmetic shift pass | 58 to 47 |
| 1320 | Subtract one using an initial clear carry and a chain of SBC #0 | 51 to 33 |
| 1552 | Test the high byte before reading and comparing the low byte | 18 to 15 |
| 1726 | Leave the upper byte of an in-place OR with a zero-extended byte alone | 18 to 6 |

### Checks beyond the fixed group

The 1,044 original differences passed 390,412 generated execution checks and 70,464 additional overlap checks. Across the 1,044 cases, 316 improved against the starting generator and 726 kept the same costs. Two equality cases, 690 and 693, saved two bytes each and used 534 more cycles each across the sampled inputs. Both now match their handwritten counterparts. The 348 references that failed earlier semantic checks remain excluded from cost rankings.

Seven of those 1,044 cases changed assembly in speed mode. Three had the same costs. The two Q shifts and two stack adjustments traded more bytes and register effects for lower estimated cycles. For example, on MOS6502X three PLA instructions use three bytes and twelve cycles. The stack pointer adjustment using AXS uses five bytes and eight cycles.

The strict reproduction run covered 1,926 active files. There were 927 exact matches, 86 order warnings and 913 text mismatches. There were no missing solutions, exceptions, parse errors or unsupported CPUs. The strict test reports textual differences as failures. Nine cases outside the original 1,044 newly differed from the original strict run. Six generated implementations improved and three tied the reference in execution. For case 1283 the smaller conditional borrow sequence took 3,384 cycles over 96 executions, compared with 4,416 for the straight-line sequence favored by the static speed estimate.

## Reproduction and limits

Use the test classpath built for the local checkout. Run the tests in the fragment micro-op and synthesis packages. Useful focused classes include TestFragmentCostSchedules, TestWideValueSchedules, TestWideCarryScheduling, TestNativeScalarInstructions, TestBlockMemorySemantics and TestSubtermCostEstimator.

The local audit files are under `target/fragment-verification/optimization-419`. The interactive `index.html` opens offline. The `benchmark-419.csv` table preserves the original rows. The `all.csv` table includes outcomes, producer names, sizes, costs and register effects for each case. The `manual-wins.csv` table selects the remaining wins. The original strict input is `src/test/.target/20261221-205539` and the later strict run is `src/test/.target/20261221-221608`. These local test artifacts can be removed by a clean build.

Given a matching strict report in `$run`, a test classpath in `$cp` and a fresh output directory in `$out`, these PowerShell commands regenerate semantic results for its mismatches.

```powershell
$package = 'dk.camelot64.kickc.fragment.synthesis'
java -cp $cp "$package.Mos6502MismatchAudit" current $run "$out/ordinary"
java -cp $cp "$package.Mos6502MismatchAudit" current-alias $run "$out/overlap"
java -cp $cp "$package.Mos6502AbiAudit" "$run/summary.md" "$out/special.csv" current
java -cp $cp "$package.ExtendedFragmentAudit" $run $out
```

These tests sample ordinary RAM and register states. Distinct direct bindings represent separate storage in the original benchmark. Partially overlapping memcpy ranges, volatile device reads and writes, interrupt nesting, and actual CX16 firmware execution are outside this evidence.

The [indexed arithmetic follow-up](fragment-indexed-addressing.md) revisits all 86 cases in this category, including the 79 previous handwritten wins. It compares unknown addresses and fixed test layouts separately and checks overlapping placements.
