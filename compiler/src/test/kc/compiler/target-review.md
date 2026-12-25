# Selecting a target for compiler tests

Place the machine directive at the start of each standalone C source. Pick a name from
the compiler's [target files](../../../main/kc/target/). Folder names describe the
compiler feature being exercised. They do not select a machine.

```c
#pragma target(rt)

void main() {
    char* const screen = (char*)0x0400;
    screen[0] = 'a';
}
```

[CompilerTestSources](../../java/kickc/test/CompilerTestSources.java) reads the directive
using the compiler lexer. Comments, strings and included sources do not determine the
entry target. A bare directive is also valid, as in [pragma-noparenthesis.c](preprocessor/pragma-noparenthesis.c).
The IDE follows the entry directive until the programmer chooses an explicit project
override. [TestCbmTargets](../../java/kickc/test/TestCbmTargets.java) uses the same
override behavior to exercise one file across multiple CBM machines.

## Choosing RT or a native machine

* A program qualifies when the test result can be observed through ordinary memory, text
  at `$0400`, color cells, border or background bytes at `$D020` and `$D021`, or supported
  console calls. A write to color RAM checks the stored byte. It does not test VIC-II rendering.
* Inline assembly, KickAssembler, structure access, indirect calls and stack parameters are
  eligible. Stack fixtures allow direct writes to live parameter and result slots only.
  `printf`, `stdio.h`, `conio.h` and generic print helpers are allowed. A direct or indirect
  dependency on `c64-print.h` keeps a program on C64.
* Check the actual reads, writes and called routines. An unused raster address in
  `function-pointer-return-3.c` does not require the VIC-II. The raster read in
  `function-pointer-return-2.c` does. The member access in `struct-pointer-to-member.c`
  only changes the two display bytes. The one in `weeip-bbslist.c` changes the VIC-II
  memory configuration.
* Hardware timing, interrupts, ROM routines outside the RT interface, bank switching,
  sprite controls and character set changes still require the appropriate machine.
  A project with generated headers or a custom linker layout is reviewed as a unit.
* RT supports every KickC CPU. Use `#pragma target(rt)` followed by
  `#pragma cpu(...)` for a specific instruction set. The test runner uses the
  compiled CPU. The `rtx` preset selects the MOS 6502 with undocumented opcodes.
  [TestRuntimeCpu](../../java/kickc/test/TestRuntimeCpu.java) checks the 45GS02
  arithmetic and 65CE02 eight queens programs on RT. When running a PRG directly,
  [choose its CPU](../../../../../runtime/README.md#choose-the-rt-cpu) with `--cpu` or the **CPU** menu.

## Programs outside the automatic compilation run

[CompilerCategorySuite](../../java/kickc/test/CompilerCategorySuite.java) excludes these
disabled tests and manual reproducers while preserving their machine directives.

* [addresses/address-7.c](addresses/address-7.c)
* [arithmetic/multiply-3.c](arithmetic/multiply-3.c)
* [conditions/bool-not-operator-3.c](conditions/bool-not-operator-3.c)
* [constants/problem-const-addition.c](constants/problem-const-addition.c)
* [declarations/shadow-variable-error-1.c](declarations/shadow-variable-error-1.c)
* [functions/function-infinite-loop.c](functions/function-infinite-loop.c), [functions/kickasm-uses-0.c](functions/kickasm-uses-0.c), [functions/kickasm-uses-1.c](functions/kickasm-uses-1.c), [functions/library-constructor-0.c](functions/library-constructor-0.c)
* [loops/unroll-call.c](loops/unroll-call.c)
* [pointers/unknown-var-problem.c](pointers/unknown-var-problem.c)
* [stack-calls/procedure-callingconvention-stack-6.c](stack-calls/procedure-callingconvention-stack-6.c)
* [structs/problem-inline-struct-return.c](structs/problem-inline-struct-return.c), [structs/struct-optimize-problem.c](structs/struct-optimize-problem.c), [structs/struct-unwinding-3.c](structs/struct-unwinding-3.c)
* [types/nocast.c](types/nocast.c), [types/type-promotion-bool-param.c](types/type-promotion-bool-param.c), [types/type-promotion-schar-param.c](types/type-promotion-schar-param.c)

The [legacy](legacy/) folder holds twelve historical fragments without `main`.
These seven local includes inherit their parent's machine.

* [algorithms/font-hex.c](algorithms/font-hex.c)
* [algorithms/sineb.c](algorithms/sineb.c)
* [preprocessor/bgblacklib.c](preprocessor/bgblacklib.c)
* [preprocessor/imported.c](preprocessor/imported.c)
* [preprocessor/includes/lib.c](preprocessor/includes/lib.c)
* [preprocessor/includes/string.c](preprocessor/includes/string.c)
* [preprocessor/preprocessor-3b.c](preprocessor/preprocessor-3b.c)

## Registered output checks

The [runtime registry](../../java/kickc/test/RuntimeProgramCases.java) combines the
510 original migration fixtures in `RuntimeProgramsA` through `RuntimeProgramsD` with
the following groups. These checks cover RT or RTX execution separately from compilation.

| Fixture group | Additional programs |
|---|---:|
| [RuntimeDisplayCases.java](../../java/kickc/test/RuntimeDisplayCases.java) | 36 |
| [RuntimeColorCases.java](../../java/kickc/test/RuntimeColorCases.java) | 17 |
| [RuntimeConsoleCases.java](../../java/kickc/test/RuntimeConsoleCases.java) | 4 |
| [RuntimeScreenCases.java](../../java/kickc/test/RuntimeScreenCases.java) | 46 |
| [RuntimeAssemblyCases.java](../../java/kickc/test/RuntimeAssemblyCases.java) | 20 |
| [RuntimeStructureCases.java](../../java/kickc/test/RuntimeStructureCases.java) | 28 |
| [RuntimeTextCases.java](../../java/kickc/test/RuntimeTextCases.java) | 19 |
| [RuntimeIndexCases.java](../../java/kickc/test/RuntimeIndexCases.java) | 21 |
| [RuntimeOutputCases.java](../../java/kickc/test/RuntimeOutputCases.java) | 5 |
| [RuntimeMemoryCases.java](../../java/kickc/test/RuntimeMemoryCases.java) | 16 |
| **Total** | **212** |

Of the 212 programs, 35 contain an RT-specific branch. Examples include bounding
a display loop, initializing pointer inputs, supplying local subroutines in
`inline-asm-uses-1.c`, and keeping the offset in `struct-47.c` at 256 while moving the
base above the CPU stack. The array tests `fibmem.c` and `array-length-symbolic-min.c`
reserve room for the last iteration on RT. The five 200-byte blocks in
`double-indexing-arrays.c` use indices 0 through 199 on both targets.
The coalescing example `test1-cross-procedure.c` had a stray `n` before its opening
comment. It was removed to make the source valid C.

The [warning matcher](../../java/kickc/test/ExpectedCompilerWarnings.java) tracks
diagnostics and their counts separately from the runtime outputs. Each execution fixture
must declare the expected writes, inputs and any permissions for parameter slots. See
the [test guide](README.md#runtime-execution-checks) for run commands and checks.
