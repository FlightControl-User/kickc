# Fragment synthesis semantic corpus

The two original manifests preserve the 391 ASM_MISMATCH rows of `TestHandCodedCorpusReproduction` run 20261221-172616. Ten files in that full scan had the manual `_temp` marker. The scanners now skip those provisional entries and list them in `temporary.txt` in the relevant output directory. Original case IDs stay stable. The common manifest contains 324 production cases and one temporary name. The extended manifest has 66 production cases.

## Running the checks

From the repository root in PowerShell, run the focused regression tests and build a test classpath. Run the Java tools below from `compiler/` so they can find the compiler resources and test fixtures.

```powershell
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestWideAccess,TestWideOperandSemantics,TestWideIndexedMemoryFragments,TestWideExtendedOperands,TestCompositionRules,TestStackRules,TestCallingConventionRules,TestMos6502CorpusSemantics,TestExtendedFragmentSemantics,TestMixedOrder" test
mvn -pl :KickC-Compiler -am -DskipTests package dependency:build-classpath "-DincludeScope=test" "-Dmdep.outputFile=target/test.classpath.txt"
Set-Location compiler
$cp = 'target/test-classes;target/classes;' + (Get-Content target/test.classpath.txt -Raw).Trim()
java -Xmx1g -cp $cp kickc.fragment.synthesis.Mos6502CorpusVerifier
```

The last command checks the common manifest and writes `target/fragment-verification/common/results.csv`. The extended test writes `target/fragment-verification/extended/results.csv`. A generated failure fails verification. Several reference files contain malformed assembly. The common verifier splits rejected batches to isolate them, so assembler diagnostics can occur even when all generated cases pass. Review the rejection columns separately.

To verify a list of new MOS6502 signatures, put one per line in a text file and pass it to the same verifier. The supplied wide manifest contains 397 wide arithmetic, branch and shift signatures and 18 related bitwise operations. This mode needs no handwritten files. It accepts repeated underscore separators as the grammar does and rejects other mismatches between an input name and the parsed expression.

```powershell
java -Xmx1g -cp $cp kickc.fragment.synthesis.Mos6502CorpusVerifier --generated-only src/test/resources/fragment/synthesis/wide-mos6502.txt target/fragment-verification/wide-check
```

To compare both versions of a MOS6502 signature list, give the output directory followed by the manifest path. The default common cases are checked first. The additional results go under `added/results.csv`. Use a manifest containing only names with a corresponding assembly file in `mos6502-common`.

```powershell
java -Xmx1g -cp $cp kickc.fragment.synthesis.Mos6502CorpusVerifier target/fragment-verification/paired src/test/resources/fragment/synthesis/wide-mos6502.txt
```

For a new coverage breakdown, run the reproduction suite and pass its printed summary path to the analyzer. The reproduction suite reports differing text and missing solutions as failures. Keep the summary with its per-case traces.

```powershell
Push-Location ..
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestHandCodedCorpusReproduction" test
Pop-Location
$summary = Get-ChildItem src/test/.target -Recurse -Filter summary.md |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
java -cp $cp kickc.fragment.synthesis.MissingFragmentAnalysis $summary.FullName target/fragment-verification/missing
```

## Interpretation

- `SignatureInputs` and `SignatureArithmetic` evaluate typed operands. Compare the destination, control flow, stack balance and relevant memory. Standalone fixtures explicitly assign test scratch at the top of zero page and exclude that test area, stack and program memory. Compiled programs bind scratch separately at each statement. The inputs include both carries, page crossings and signed boundaries.
- The wide tests extend each source using its own signedness before arithmetic and apply shifts at destination width. They test aliasing, independent indices, register and memory counts, negative values, nested reads, and stores following counted shifts.
- `ExtendedFragmentCpu` implements a test-only subset of the additional CPU instructions. Its cycles are static CPU-table estimates. Common cycle totals come from the in-process emulator over successful cases, excluding the terminating BRK. Only compare successful pairs with identical input sets. Check clobbers separately before using a shorter instruction sequence.
- A comparison win requires an improvement in bytes or cycles with no regression on the other measure. A difference in instruction text alone does not establish a defect. The sample vectors do not establish exhaustive equivalence.
- `MissingFragmentAnalysis` groups the reference instructions by addressing mode and the expressions by operation. Check the parse audit first, then whether a goal was built, then whether any edges were offered. A missing solution alone gives no evidence that the A* budget is too small.

## Platform and schedule checks

- `TestWideAccess` compares legal schedules by assembled bytes then CPU cycles. `TestWideOperandSemantics` executes indirect destinations, projections, counted shifts and branch and Boolean results. Keep nonzero field offsets in the test matrix even when the extracted value is only one byte.
- `TestCompositionRules` exercises field placement, aliasing and rejection of replacements outside the destination width.
- `TestStackRules` checks the page-one stack at five initial positions. The grammar accepts decimal and hexadecimal padding sizes and Boolean stack operands.
- `TestCallingConventionRules` checks interrupt frames and banked library calls. The CX16 far-call fixture verifies the inline payload without running the ROM. Keep the target-specific entry, return and bank contracts under [manual review](../../../../../../manual/optimizations/fragment-retention.md).

## Repeated generation

After building the test classpath above, run the local benchmark from `compiler/`.

```powershell
java -Xmx1g -cp $cp kickc.fragment.synthesis.FragmentGenerationBenchmark
```

It parses the two MOS6502 manifests once and checks that fresh generation and
warm template lookups produce equal templates. It alternates their order for
three warmups and nine timed passes, then reports median elapsed time and,
where supported, thread allocations. Parsing, operand binding, assembly and
emulation are outside the timed section. Use a quiet machine for timing runs.
These measurements describe repeated lookups for the selected corpus. Actual
compiler savings depend on how often signatures recur.

## Indexed arithmetic and symbolic addresses

Use the test classpath above and run from `compiler/`.

```powershell
java -Xmx512m -cp $cp kickc.fragment.synthesis.IndexedArithmeticAudit
```

The default run reads [indexed-arithmetic-baseline.csv](indexed-arithmetic-baseline.csv)
and writes to `target/fragment-verification/symbolic-73`. Give an output directory
as the only argument to change it. To compare a different baseline, pass its
CSV path followed by the output directory.

The case IDs come from the 20261221-205539 corpus run. Of the 86 indexed
arithmetic cases in the 419-case cost comparison, 73 still favored handwritten
assembly with unknown addresses before symbolic scheduling. The checked-in
CSV preserves those rows from `indexed-86/remaining-73.csv`, keeping only case
IDs, signatures, test counts and measured costs. The driver assembles and
executes both bodies again. It checks the reference measurements and sample
counts against the frozen values before comparing the generated code.

| Mode | Facts supplied to the solver |
| --- | --- |
| Generic | No addresses |
| Numeric | Addresses of fixed storage and literal pointer bases |
| Relative | Signed offsets in a single relocatable image with unknown base and size |
| Symbolic | Allocation identities, offsets and bounded storage where proven |

The fixtures give each direct slot four bytes and reserve 259 bytes for each
absolute pointer target to allow a four-byte access at index 255. Overlapping
spans share one identity. The solver receives no register values, runtime
pointer contents, index limits or previous benchmark results. Per-mode
`meta.tsv` files show the assembler bindings and solver facts side by side.

`benchmark.csv` compares each body with both baselines. `totals.csv` sums
maximum assembled bytes per case and emulator cycles over the ordinary
samples. `stress.csv` counts additional executions at shifted, overlapping
and low addresses, including page crossings. These executions check the
generated code against the expression evaluator and declared register
clobbers. They skip possible accesses to the fixture's scratch bytes and do
not contribute to the cost totals.
