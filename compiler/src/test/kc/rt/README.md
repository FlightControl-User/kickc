# RT compiler regression cases

## Find a program by category

Each folder groups programs by the behavior being tested. The 23 original programs that share
a filename with a migrated source live in a `variants/` subfolder in the same category.
The files `preprocessor/includes/lib.c` and `preprocessor/includes/string.c` are local libraries
for the include tests and have no independent test entry.

| Folder | What the tests check | Migrated | Original |
|---|---|---:|---:|
| [addresses](addresses/) | Absolute addresses, references and address expressions | 11 | 0 |
| [algorithms](algorithms/) | Drawing, number theory, checksums and search | 8 | 2 |
| [arithmetic](arithmetic/) | Integer arithmetic, shifts and bitwise operations | 13 | 0 |
| [arrays](arrays/) | Indexing, initialization and word arrays | 12 | 0 |
| [byte-word-operations](byte-word-operations/) | Assembling and extracting bytes and words | 15 | 0 |
| [comments](comments/) | Parsing comments around expressions and declarations | 5 | 0 |
| [conditions](conditions/) | Boolean expressions, comparison and integer conditions | 20 | 0 |
| [constants](constants/) | Evaluation, folding and promotion of constants | 22 | 0 |
| [control-flow](control-flow/) | Goto, switch, ternary expressions and early returns | 19 | 0 |
| [declarations](declarations/) | Scope, initialization, static storage and volatile access | 29 | 0 |
| [expressions](expressions/) | Evaluation order, assignment, increment and precedence | 18 | 0 |
| [functions](functions/) | Procedure declarations, parameters, return values and function pointers | 22 | 0 |
| [loops](loops/) | Loop bounds, nesting, side effects, break and continue | 27 | 24 |
| [memory](memory/) | Storage models, memory copies and heap allocation | 18 | 0 |
| [optimization](optimization/) | Inlining, unrolling, expression reuse and fragment selection | 33 | 0 |
| [pointers](pointers/) | Dereferencing, pointer arithmetic and indirection | 28 | 0 |
| [preprocessor](preprocessor/) | Macros, pragmas and local versus system includes | 21 | 0 |
| [register-allocation](register-allocation/) | Live ranges, overlapping storage and coalescing | 15 | 2 |
| [screen](screen/) | Text output, scrolling, screen fills and font data | 8 | 5 |
| [stack-calls](stack-calls/) | Parameter and return slots on the hardware stack | 7 | 0 |
| [strings](strings/) | String operations, escape sequences and character encodings | 21 | 0 |
| [struct-pointers](struct-pointers/) | Pointers to structures, fields and linked lists | 26 | 0 |
| [structs](structs/) | Member layout, aggregate copies and structure initialization | 44 | 0 |
| [types](types/) | Casts, enums, signedness, typedef, sizeof and typeid | 44 | 0 |
| [unions](unions/) | Overlapping members and designated initializers | 13 | 0 |
| [zero-page](zero-page/) | Reservation, exhaustion and spill behavior | 11 | 0 |
| **Total** | | **510** | **33** |

For example, run the 26 migrated structure pointer cases in normal mode with
`mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimePrograms' '-Dkickc.rt.mode=normal' '-Dkickc.rt.filter=^struct-pointers/' test`.

## Phase 5 — the 510 migrated sources

The test's purpose determines its suite. Check the source comment, the assertions in
[TestProgramsFast](../../java/kickc/test/TestProgramsFast.java)
and the expected diagnostics in `compiler/src/test/ref` before migrating a program.

* Programs that must fail to compile or assemble live in [failure](../failure/) and are exercised by
  [TestCompilerFailurePrograms](../../java/kickc/test/TestCompilerFailurePrograms.java).
  They never execute under RT. Run `mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestCompilerFailurePrograms' test` to check the expected diagnostics.
* Programs with intentional warnings can still produce a valid executable.
  [ExpectedCompilerWarnings](../../java/kickc/test/ExpectedCompilerWarnings.java)
  checks the diagnostic text, operands and counts independently of code layout.
  The migrated cases with expected warnings are `pragma-unknown.c`,
  `condition-integer-4.c` and `strncat-0.c`. Other migrated cases must compile without warnings.
* A historical compiler bug described in the comments does not necessarily mean compilation
  should fail. For example, `problem-negative-word-const.c` must produce the correct
  16-bit value for a negative literal. Its high byte is part of the output check.

Run the 510 migrated programs from the category folders under `compiler/src/test/kc/rt`. Each source runs once in each of the four compiler modes, giving 2,040 independent JUnit cases.

```sh
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimePrograms' test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimePrograms' '-Dkickc.rt.mode=normal' test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimePrograms' '-Dkickc.rt.filter=^(word-array|struct-ptr)-' test
```

The mode can be `none`, `normal`, `coalesced`, `uplifted` or `all` (the default). The optional Java regular expression matches either a path relative to this folder or a filename, including the `.c` extension. Invalid modes and empty selections fail the run.

[RuntimeProgramCases](../../java/kickc/test/RuntimeProgramCases.java) registers the inventory in four groups
[A](../../java/kickc/test/RuntimeProgramsA.java),
[B](../../java/kickc/test/RuntimeProgramsB.java),
[C](../../java/kickc/test/RuntimeProgramsC.java) and
[D](../../java/kickc/test/RuntimeProgramsD.java).
The registry rejects duplicates and checks the total. The original source-target tests still compile and assemble these programs. They skip assembly and compiler-log comparisons for registered sources. Run `TestRuntimePrograms` for their execution verdicts.

The fixtures initialize the screen to $A5, guard both sides of the screen page range, and declare the exact writable cells. A test can seed distinct input bytes or compare sparse rows, little-endian words, linked data, buffers, color RAM and Result. Each compiler mode is checked against the same source-derived expectation. Pointer checks use that build's symbol addresses so changes in layout are allowed. The default stack budget is 64 bytes. The deep call chain has a larger explicit budget. Only stack-call fixtures can store directly into live stack data slots. They cannot overwrite return addresses or released slots.

Most programs run unchanged. Conditional `__RT__` sections give infinite loops a stopping point, shorten very large loops, supply deterministic inputs, correct invalid array accesses, or expose otherwise unobservable results. In particular `cast-not-needed-4.c` writes its 2,000 bytes at $4000 so that it cannot overwrite code at $0801. The native variants retain their original behavior.

Look in `compiler/src/test/.target/testruntimeprograms-*/programs.tsv` for one row per attempted program and mode, including compile status, CPU termination, memory status, overall result, peak stack usage and store count. A dash means that stage did not run. Use the JUnit failure and the per-mode JSON for details. The large batch omits PNGs to reduce disk usage.

## Original 33 RT programs

Run all 33 programs once per optimization mode from the repository root.

```sh
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimeAllOnce' test
```

For a single case use `mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimeNormal#testLoopheadProblem' test`. The four modes are none, normal, coalesced and uplifted. The same [JUnit cases](../../java/kickc/test/RuntimeCases.java) define the inputs and expected results for every mode. They run headlessly. The program using undocumented opcodes explicitly selects rtx.

## Adding a case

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
- The monitor permits linked Data, allocated zero-page bytes, hardware stack pushes and declared outputs. It recognizes direct fragment spills from linked code using STA to $FC–$FF and STX/STY to $FE–$FF. Indirect stores into reserved bytes fail. Code and guards take precedence over writable ranges. Data is protected at segment granularity, so an incorrect write within Data still needs a specific guard or value check.
- `limitStack` sets the peak byte budget including the two bytes pushed by the entry JSR. The fixtures allow 16 bytes, or 32 for eight queens. The monitor follows pushes, pops, return addresses and interrupt entry. It rejects overflow, underflow, ordinary stores into the stack page, direct SP changes and mixing return bytes with data. The stack must finish empty.

For a program with no other observable output, reserve an uninitialized array in the Result segment as in [loopmin.c](loops/loopmin.c). Write every output byte before returning. Use `expectResult(40)` to check a single byte. This resolves the range from the assembler memory map for each build. The RT linker excludes Result from the loaded PRG, so keep initialized variables in Data.

## Inspecting a run

Look under `compiler/src/test/.target/` for the latest run. The file names printed by the tests include the mode and source path. Each JSON report records the stop, PC, stack pointer, instruction and cycle counts, payload size and checks. A failed byte comparison identifies the first differing address. Large successful ranges are summarized. Inspect the adjacent .state, .result and .png files for more context.

The JSON `memory` object records completed stores, distinct addresses, guard and required byte counts, missing writes, push/pop counts and peak and final stack depths. These are emulated writes, including repeated writes and stack pushes. A `MEMORY_VIOLATION` stops before the rejected write. Inspect `memory.violation` for the instruction PC, address, previous byte and attempted byte where applicable. A missing output write is reported at completion, even if the CPU returned normally.

Run `mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" '-Dtest=TestRuntimeMemoryMonitor,TestRuntimeProtection' test` to exercise the negative controls, including deliberate overrun, missing output and stack limit failures.

Every case must return via RTS to the instruction following the entry JSR with SP equal to $FF. Executing a BRK or exhausting the instruction budget fails. The four-mode suite also checks output consistency across modes. Historical per-mode screen dumps are no longer the expected answers for these cases.

The standalone `KickC-Runtime-Core.jar` runner accepts `--json` to emit a .runtime.json report with the screen and requested memory regions. It runs the supplied binary without JUnit input fixtures or assertions, so the report has no test verdict.
