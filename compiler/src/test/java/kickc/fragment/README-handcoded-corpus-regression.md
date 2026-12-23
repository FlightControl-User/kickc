# Hand-Coded Corpus Regression Test

This directory contains `TestHandCodedCorpusReproduction`, a Stage-12 style
corpus regression driver.

The test is generated procedurally using JUnit dynamic tests, so each discovered
fragment signature is logged as its own test case in the IDE test tree.

## What it does

- Scans all `.asm` files under `compiler/src/main/fragment/`.
- Derives signature from filename.
- Runs table/A* generation.
- Compares generated ASM to on-disk ASM.
- Writes ASCII-only timestamped reports under `compiler/src/test/.target/`.
- Groups dynamic tests by fragment directory / CPU subtree.

## Pass/fail policy

- `PASS`: generated ASM matches the `.asm` file exactly.
- `ORDER_WARNING`: the reference ASM and generated ASM both parse as valid ASM,
  contain the same normalized instruction lines, but in different order. This is
  logged as a warning and does not fail the individual JUnit test case.
- `MISSING_SOLVER_OR_EDGE`: generation returned `null`. This is always fatal.
- Any other mismatch or exception is fatal for the individual test case.

## Expanded per-case procedure

Each detailed case log records this explicit procedure:

1. Discover fragment file and derive signature.
2. Map fragment directory to `TargetCpu`.
3. Parse signature into `AsmFragmentSignature`.
4. Run `AsmFragmentTableGenerator.generate(...)` with A* verbose trace enabled.
5. Capture `FragmentAStarSolver.lastStats()` and `FragmentAStarSolver.lastSolution()`.
6. Compare generated ASM with reference ASM.
7. Emit structured case output sections.

## Output layout

`compiler/src/test/.target/<yyyyMMdd-HHmmss>/`

- `summary.md` - compact totals and one-line status per signature.
- `cases/*.md` - detailed per-signature record, including:
  - procedure block
  - numbered fragment edges considered by A*
  - chosen edges in execution order
  - edge relevance
  - solver stats
  - ASM reference/generated blocks
  - raw solver trace block

## Run

Run from the repository root.

```powershell
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=kickc.fragment.TestHandCodedCorpusReproduction" test
```


## Notes

- Report content is normalized to ASCII for parser/CI compatibility.
- CPU is inferred from fragment directory name.
- Status `MISSING_SOLVER_OR_EDGE` means generation returned null for a parseable signature.


