# Fragment coverage audit

The strict program scan found 14 distinct missing signatures across eight C
programs. A failing allocation can stop compilation before it reaches other
missing signatures. The audit therefore checks both the original programs
and families of related signatures constructed independently of the compiler.

## Results

All eight previously blocked programs compiled and linked with missing
fragments fatal. Both stack programs also passed their RT output checks.
The storage matrix resolved 137,554 CPU and signature combinations across
the eight targets. Each case checks parsing and template availability.

| Target group | Cases per target | Unresolved |
|---|---:|---:|
| MOS6502, MOS6502X, ROM6502, ROM6502X, WDC65C02, HUC6280 | 15,819 | 0 |
| CSG65CE02, MEGA45GS02, including Z | 21,320 | 0 |
| Archived parser signatures on CSG65CE02, checked separately | 4,399 | 0 |

These are focused retests of the missing signatures. Other errors and
programs without a main function in the original scan remain outside this
audit.

## What changed

| Missing family | Count | Programs under `compiler/src/test/kc` | Rule or frame |
|---|---:|---|---|
| Struct push, pull, frame load and frame store at sizes 2 and 4 | 8 | `procedure-callingconvention-stack-10.c`, `procedure-callingconvention-stack-11.c` | `StackRules` builds a typed stack transfer. `StackAccess` offers a counted walk and, for short direct objects, an unrolled alternative. |
| Signed variable right shift | 1 | `cordic-atan2.c` | A counted arithmetic shift seeds carry from the sign before each step. A zero count leaves the value intact. |
| Indirect procedure table | 1 | `function-pointer-return-3.c` | Indexed word reads compute the callee pointer. The hand-maintained indirect call frame invokes it. |
| Nested indexed comparison | 2 | `simple-multiplexer.c`, `simple-multiplexer-irq.c`, `new_30_years_low_resolution.c` | Preserve the left operand while fetching the inner index for the outer lookup. |
| Projected indexed assignment | 1 | Both multiplexer programs | Fetch the selected byte of the word and preserve the destination index. |
| Z as both byte and index | 1 | `cpu-65ce02-b.c` | Use the target's register set when constructing the indexed store. |

The cross-products also exposed gaps in whole-value truth tests,
comparisons that produce a boolean, competing indirect addresses and shift
counts read through a pointer. A wide truth test must inspect every byte
before reducing the result to zero or one. Two indexed operands may need
the same register at different times. Their original indices and any signed
extension must survive the address calculations.

## What the checks cover

1. **Strict compilation.** Compile and link the eight programs with missing
   fragments fatal. The stack tests also assemble for C64, run the RT build
   and check all five returned objects. `32bit-rols.c` is a separate regression
   for wide variable shifts.
2. **Generation.** `FragmentFrameAudit` parses each signature, checks its
   round trip and requests a template. It reports parse failures, missing
   goals, search limits, unsolved goals and exceptions separately. The
   archived parser corpus is a separate input to the same check.
3. **Execution.** `TestStackRules`, `TestComputedIndexedFrames`,
   `TestAssignmentByteShiftRegisterFragments`, `TestWideValueSchedules`
   and `TestWideBooleanResults` assemble representative fragments and check
   results, including aliasing, page crossings and register reuse.
   `TestCallingConventionRules` exercises call and interrupt frames.
   `TestFragmentOverrides` checks platform selection on a shared CPU.

| Dimension | Enumerated values |
|---|---|
| Scalar types | Boolean, signed and unsigned 8, 16 and 32 bits |
| Direct locations | Zero page and main memory, constants as inputs, A, X and Y for bytes, Z on supporting CPUs |
| Pointer copies and stack fields | One and two pointer levels to integer, boolean, struct, procedure and void types |
| Struct transfers | All four directions for each literal size from 1 through 255 in zero page and memory. Bound lengths also cover indexed objects and register counts. |
| Expressions | Copies, add, subtract, bitwise operations, left and right shifts, truth tests, six comparisons as branches and as booleans |
| Addressing | Constant, zero-page and memory bases with byte indices, including projected stores, nested byte lookups, procedure tables and selected pairs of indexed wide operands |

## Reproduce the checks

Run each command from the repository root. The audit writes `summary.tsv`
and `gaps.tsv` to `compiler/target/fragment-verification/frames` on each invocation.
The default pair is MOS6502 and CSG65CE02. The archive contains Z-register
signatures, so select a CPU with Z for that run.

```powershell
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=FragmentFrameAudit' '-Dkickc.fragment.cpus=all' test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=FragmentFrameAudit' '-Dkickc.fragment.cpus=CSG65CE02' '-Dkickc.fragment.corpus=src/test/java/kickc/parsing/fragments/fragment_signatures.txt' test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestStackRules,TestComputedIndexedFrames,TestAssignmentByteShiftRegisterFragments,TestAssignmentWideShiftFragments,TestWideValueSchedules,TestWideBooleanResults,TestCallingConventionRules,TestFragmentOverrides' test
```

## Limits

The hardware stack has 256 bytes. A representable transfer length still
requires enough space for the live stack, return addresses and frame.
Offsets are compile-time byte displacements. The first field starts at
`SP + 3 + offset`, wrapping within page one. A runtime length of zero skips
the transfer. Register allocation must respect value width and CPU features.

The matrix is a finite set of expression shapes. It cannot prove arbitrary
nesting, aliasing or every allocation under register and scratch pressure.
Execution tests sample those conditions independently. Unsupported target
ABIs must fail explicitly under [principle 5](fragment.md#frag-principle-five-rules).
The machine's ROM layout and IRQ handler contract determine the appropriate
hand-maintained assembly.
