# Compiler regression programs

Each category groups sources by what they test. The entry file chooses the machine with
`#pragma target(...)` before any platform-dependent includes. For instance, an RT pointer
test and a C64 pointer test live together under [pointers](pointers/). Use the existing
[compiler targets](../../../main/kc/target/) and see the [target guide](target-review.md)
for hardware dependencies, included sources and manual reproducers.

## Run compiler tests

In IntelliJ IDEA, select **KickC Compiler** in the run configurations, then choose
**KickC-Compiler-All** or a category such as **KickC-Compiler-Struct-Pointers**.
These shared [JUnit configurations](../../../../../.run/) run from the compiler
module directory. To show them in **Services**, enable the JUnit configuration type
in that tool window if it is hidden.

From the repository root, run the full compilation suite, a single category or one program.

```sh
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=CompilerCategorySuite" test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=CompilerCategorySuite#structPointers" test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=CompilerCategorySuite#addresses" "-Dkickc.compiler.filter=address-6\.c$" test
```

[CompilerCategorySuite](../../java/kickc/test/CompilerCategorySuite.java) discovers C files
recursively within each category. It compiles and assembles each automatic entry and checks
the resulting target against the directive. It also checks for missing category methods.
Add a program to an existing category and declare its machine to include it automatically.
A new category needs a matching test factory and shared configuration. The optional Java
regular expression `kickc.compiler.filter` matches paths relative to this directory.

## Find a program

The last column counts entry points declaring `rt` or `rtx`, including manual reproducers.
The automatic column counts active compilation tests on all machines. Runtime execution
requires an additional fixture and is described below.

| Category | Test purpose | Entries | Automatic | RT or RTX entries |
|---|---|---:|---:|---:|
| [addresses](addresses/) | Absolute addresses, references and address expressions | 15 | 14 | 15 |
| [algorithms](algorithms/) | Drawing, number theory, checksums and search | 37 | 37 | 15 |
| [arithmetic](arithmetic/) | Integer arithmetic, shifts and bitwise operations | 26 | 25 | 16 |
| [arrays](arrays/) | Indexing, initialization and word arrays | 35 | 35 | 32 |
| [assembly](assembly/) | Inline code, resources, clobbers and assembler placement | 7 | 7 | 0 |
| [banking](banking/) | Banked calls and linker layouts | 14 | 14 | 0 |
| [byte-word-operations](byte-word-operations/) | Assembling and extracting bytes and words | 17 | 17 | 16 |
| [comments](comments/) | Parsing comments around expressions and declarations | 5 | 5 | 5 |
| [conditions](conditions/) | Boolean expressions, comparison and integer conditions | 27 | 26 | 23 |
| [constants](constants/) | Evaluation, folding and promotion of constants | 28 | 27 | 27 |
| [control-flow](control-flow/) | Goto, switch, ternary expressions and early returns | 25 | 25 | 25 |
| [cpu](cpu/) | CPU instructions and addressing modes | 13 | 13 | 2 |
| [declarations](declarations/) | Scope, initialization, static storage and volatile access | 33 | 32 | 33 |
| [expressions](expressions/) | Evaluation order, assignment, increment and precedence | 38 | 38 | 38 |
| [functions](functions/) | Procedure declarations, parameters, return values and function pointers | 67 | 63 | 63 |
| [graphics](graphics/) | Bitmaps, sprites, graphics modes and fonts | 30 | 30 | 0 |
| [hardware](hardware/) | Input devices, clocks and processor ports | 13 | 13 | 0 |
| [interrupts](interrupts/) | Handlers, vectors, interrupt conventions and live ranges | 25 | 25 | 0 |
| [kernal](kernal/) | KERNAL calls, virtual devices and native jump tables | 6 | 6 | 3 |
| [legacy](legacy/) | Historical top-level snippets without an entry point | 0 | 0 | 0 |
| [loops](loops/) | Loop bounds, nesting, side effects, break and continue | 61 | 60 | 61 |
| [memory](memory/) | Storage models, memory copies and heap allocation | 25 | 25 | 24 |
| [optimization](optimization/) | Inlining, unrolling, expression reuse and fragment selection | 38 | 38 | 36 |
| [platforms](platforms/) | Platform definitions and machine-specific programs | 12 | 12 | 0 |
| [pointers](pointers/) | Dereferencing, pointer arithmetic and indirection | 41 | 40 | 39 |
| [preprocessor](preprocessor/) | Macros, pragmas and local versus system includes | 27 | 27 | 26 |
| [register-allocation](register-allocation/) | Live ranges, overlapping storage and coalescing | 27 | 27 | 27 |
| [screen](screen/) | Text output, scrolling, screen fills and font data | 20 | 20 | 20 |
| [stack-calls](stack-calls/) | Parameter and return slots on the hardware stack | 16 | 15 | 15 |
| [strings](strings/) | String operations, escape sequences and character encodings | 55 | 55 | 49 |
| [struct-pointers](struct-pointers/) | Pointers to structures, fields and linked lists | 41 | 41 | 39 |
| [structs](structs/) | Member layout, aggregate copies and structure initialization | 67 | 64 | 64 |
| [types](types/) | Casts, enums, signedness, typedef, sizeof and typeid | 56 | 53 | 53 |
| [unions](unions/) | Overlapping members and designated initializers | 14 | 14 | 14 |
| [zero-page](zero-page/) | Reservation, exhaustion and spill behavior | 17 | 17 | 16 |
| **Total** | | **978** | **960** | **796** |

Included C files inherit the entry target. The `variants/` directories preserve programs
with the same filename. Multi-file projects, packaged examples and negative tests retain
their own layouts next to this directory. The historical assembly and log references for
formerly flat programs keep their original names in `compiler/src/test/ref`.

## Runtime execution checks

The test's purpose determines its suite. Check the source comment, the assertions in
[TestProgramsFast](../../java/kickc/test/TestProgramsFast.java)
and the expected diagnostics in `compiler/src/test/ref` before migrating a program.

* Programs that must fail to compile or assemble live in [failure](../failure/) and are exercised by
  [TestCompilerFailurePrograms](../../java/kickc/test/TestCompilerFailurePrograms.java).
  They never execute under RT. Run `mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestCompilerFailurePrograms' test` to check the expected diagnostics.
* Programs with intentional warnings can still produce a valid executable.
  [ExpectedCompilerWarnings](../../java/kickc/test/ExpectedCompilerWarnings.java)
  checks the diagnostic text, operands and counts independently of code layout.
  It covers intentional pragma, integer-condition and string warnings, including
  casts in the formatting library. Other registered cases must compile without warnings.
* A historical compiler bug described in the comments does not necessarily mean compilation
  should fail. For example, `problem-negative-word-const.c` must produce the correct
  16-bit value for a negative literal. Its high byte is part of the output check.

Run the 722 registered programs from `compiler/src/test/kc/compiler`. Each source runs once in each of the four compiler modes, giving 2,888 independent JUnit cases.

```sh
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimePrograms' test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimePrograms' '-Dkickc.rt.mode=normal' test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimePrograms' '-Dkickc.rt.filter=^(word-array|struct-ptr)-' test
```

The mode can be `none`, `normal`, `coalesced`, `uplifted` or `all` (the default). The optional Java regular expression matches either a path relative to this folder or a filename, including the `.c` extension. Invalid modes and empty selections fail the run.

[RuntimeProgramCases](../../java/kickc/test/RuntimeProgramCases.java) registers the original migration in four groups
[A](../../java/kickc/test/RuntimeProgramsA.java),
[B](../../java/kickc/test/RuntimeProgramsB.java),
[C](../../java/kickc/test/RuntimeProgramsC.java) and
[D](../../java/kickc/test/RuntimeProgramsD.java).
The [target guide](target-review.md#registered-output-checks) links the additional fixture groups.
The registry rejects duplicates and checks the total. The source-target tests skip historical assembly and compiler-log comparisons for these registered sources. Run `TestRuntimePrograms` for their execution verdicts.

The fixtures initialize the screen to $A5, guard both sides of the screen page range, and declare the exact writable cells. A test can seed distinct input bytes or compare sparse rows, little-endian words, linked data, buffers, color RAM and Result. Each compiler mode is checked against the same source-derived expectation. Pointer checks use that build's symbol addresses so changes in layout are allowed. The default stack budget is 64 bytes. The deep call chain has a larger explicit budget. Only stack-call fixtures can store directly into live stack data slots. They cannot overwrite return addresses or released slots.

Most programs run unchanged. Conditional `__RT__` sections give infinite loops a stopping point, shorten very large loops, supply deterministic inputs, correct invalid array accesses, or expose otherwise unobservable results. In particular `cast-not-needed-4.c` writes its 2,000 bytes at $4000 so that it cannot overwrite code at $0801. For programs that have both paths, an explicit target override selects the native branch.

Look in `compiler/src/test/.target/testruntimeprograms-*/programs.tsv` for one row per attempted program and mode, including compile status, CPU termination, memory status, overall result, peak stack usage and store count. A dash means that stage did not run. Use the JUnit failure and the per-mode JSON for details. The large batch omits PNGs to reduce disk usage.

## Original 33 RT programs

Run all 33 programs once per optimization mode from the repository root.

```sh
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimeAllOnce' test
```

For a single case use `mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimeNormal#testLoopheadProblem' test`. The four modes are none, normal, coalesced and uplifted. The same [JUnit cases](../../java/kickc/test/RuntimeCases.java) define the inputs and expected results for every mode. They run headlessly. The program using undocumented opcodes explicitly selects rtx.

## Adding a runtime check

Keep a C program's existing observable output when possible. Add a test method to RuntimeCases, give it deterministic inputs and compute expected values from the source behavior. For example, a program copying two words can be exercised with the following fixture.

```java
run("word-copy", new RuntimeExpectations()
        .limitStack(16)
        .initialize(0x0402, 0x12, 0x34, 0xab, 0xcd)
        .fillMemory(0x04f0, 5, 0xa5)
        .expectBytes(0x04f0, 0x12, 0x34, 0xab, 0xcd)
        .expectUnchanged(0x04f4, 1));
```

The runner applies initial values after loading the PRG and writing the boot screen. It checks that initialization preserved Entry and Code, then attaches a new [memory monitor](../../../../../runtime/core/src/main/java/kickc/runtime/RuntimeMemoryMonitor.java) for each execution. Loading and setup do not count as CPU writes.

## Write and stack checks

- `expectBytes`, `expectFill` and `expectResult` require a store to every expected byte and verify its final value. A correct initial value cannot hide a missing store.
- `guard(address, count)` forbids any write to the range. `expectUnchanged` adds a final comparison with the initialized bytes. Even a store of the original value or a write that would later be undone fails immediately.
- For sparse output, use `requireWrites` on the individual cells and `expectSnapshot` on the complete buffer. For algorithmic checks, combine `requireWrites` with `check` as in [RuntimeCases](../../java/kickc/test/RuntimeCases.java). Use `checkResult` for assertions on the complete linked Result range.
- The monitor permits linked Data, allocated zero-page bytes, hardware stack pushes and declared outputs. Fragment scratch uses the same linked zero-page permissions as other allocations. Both direct and indirect writes to unallocated bytes fail unless the fixture declares them writable. Code and guards take precedence over writable ranges. Data is protected at segment granularity, so an incorrect write within Data still needs a specific guard or value check.
- `limitStack` sets the peak byte budget including the two bytes pushed by the entry JSR. The fixtures allow 16 bytes, or 32 for eight queens. The monitor follows pushes, pops, return addresses and interrupt entry. It rejects overflow, underflow, ordinary stores into the stack page, direct SP changes and mixing return bytes with data. The stack must finish empty.

For a program with no other observable output, reserve an uninitialized array in the Result segment as in [loopmin.c](loops/loopmin.c). Write every output byte before returning. Use `expectResult(40)` to check a single byte. This resolves the range from the assembler memory map for each build. The RT linker excludes Result from the loaded PRG, so keep initialized variables in Data.

## Inspecting a run

Look under `compiler/src/test/.target/` for the latest run. The file names printed by the tests include the mode and source path. Each JSON report records the stop, PC, stack pointer, instruction and cycle counts, payload size and checks. A failed byte comparison identifies the first differing address. Large successful ranges are summarized. Inspect the adjacent .state, .result and .png files for more context.

The JSON `memory` object records completed stores, distinct addresses, guard and required byte counts, missing writes, push/pop counts and peak and final stack depths. These are emulated writes, including repeated writes and stack pushes. A `MEMORY_VIOLATION` stops before the rejected write. Inspect `memory.violation` for the instruction PC, address, previous byte and attempted byte where applicable. A missing output write is reported at completion, even if the CPU returned normally.

Run `mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimeMemoryMonitor,TestRuntimeProtection' test` to exercise the negative controls, including deliberate overrun, missing output and stack limit failures.

Every case must return via RTS to the instruction following the entry JSR with SP equal to $FF. Executing a BRK or exhausting the instruction budget fails. The four-mode suite also checks output consistency across modes. Historical per-mode screen dumps are no longer the expected answers for these cases.

The standalone `KickC-Runtime-Core.jar` runner accepts `--json` to emit a .runtime.json report with the screen and requested memory regions. It runs the supplied binary without JUnit input fixtures or assertions, so the report has no test verdict.
