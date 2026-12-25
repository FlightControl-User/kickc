intro = """
Start with [[Compiler]] for ordering, then open a stage to find its input, transformations and checks. The inventory below is generated from the current Java tree. Line numbers identify construction sites in the checkout used to build the guide. Local file viewers may open the source at the top.

## Find the owner of a change

| Observation | First place to look |
| --- | --- |
| Missing token, wrong macro or unexpected declaration | [Build](driver.html), then [Pass 0](pass0.html) and the [grammar](../compiler/src/main/antlr4/kickc/parser/) |
| Wrong procedure edge, pointer scaling or phi input | [Pass 1](pass1.html) and [ICL](icl.html) |
| Value first disappears after a rewrite | [Pass 2](pass2.html) and the immediately preceding graph |
| Copy lost at a join or variable unexpectedly live across a call | [Pass 3](pass3.html) and the phi transitions in [Pass 4](pass4.html) |
| Unavailable instruction, clobber or placement failure | [Pass 4](pass4.html), then [fragment synthesis](fragment-generator.html) |
| Missing load, incorrect jump or branch distance | Compare input and output of [Pass 5](pass5.html) |
| Correct per-file code but wrong addresses or missing procedure | [Linker](link.html), selected object files and the startup script |
| Mismatch appears only during execution | [Trace the loop](trace.html), inspect the loaded address range and check writes and stack balance |
"""
chapters = [
("diagnostics", "Reading logs and measuring work", """
[[KickC]] maps CLI switches to [[CompileLog]] and compiler options. Select the narrowest trace that can explain the observed behavior. Keep the target, includes, library order and options fixed when comparing two builds.

## Inspect progressively

| Switch | What to inspect |
| --- | --- |
| `-E` | The first source after preprocessing. This path exits before compilation. |
| `-vinclude` and `-vparse` | Include sequence and parsing diagnostics. |
| `-vcreate` | Graph construction and intermediate lowering around Pass 1. |
| `-voptimize` | SSA transformations and the graphs printed as steps succeed. |
| `-vsequence`, `-vliverange` and `-vloop` | Block order, live variables and loop/depth analysis. |
| `-vunroll` | Loop unrolling decisions. |
| `-vuplift` | Register allocation trials. Compare with the register uplift profile. |
| `-vfragment` and `-vastar` | Fragment synthesis and the solver's individual search events. Detailed A* tracing can change cache behavior. |
| `-vlink` | Object selection and zero-page relocation. |
| `-Si`, `-Sc` and `-Sl` | ICL and fragment names, original C and source locations in assembly comments respectively. |
| `-vprofile` | Compiler step wall and CPU time when available. |

## Separate speed of compilation from speed of the result

`Compiler.compile` invokes the parser before starting its compilation timer. It includes Pass 0 in `compile.total` and times later stages separately. Parsing, writing the object, linking, assembling and running the result need their own measurement. The outer wall time therefore answers a different question from the sum of the pass rows.

[[RegisterUpliftInstrumentation]] records potential analysis iterations, statement cache hits and misses, scope invocations, combination counts, rejections, scoped and full generation attempts, time spent in the principal checks and the slowest scopes. Several totals include their component times. Adding all rows double-counts work. A cap on combinations is per search. Use `-Onouplift` for a comparison without that phase.

Measure repeated fresh compilations and repeated warm compilations separately. Report per-program compilation time, payload bytes, emulated cycles and peak stack use. The loop-weighted allocation score and a fragment's estimated cycles predict costs. Only the execution trace tells which branches ran for a particular input.

## Distinguish the traces

[[CompileLog]] stores compiler diagnostics and the [ICL graph](icl.html). The [A* walkthrough](fragment-generator.html#walkthrough) records the solver's search for one operation. An emulator trace records executed instructions and machine state. The assembler log comes from Kick Assembler. These artifacts answer different questions even when they refer to the same statement.
"""),
("tests", "How the pipeline is tested", """
Start with a small source case and a check that distinguishes a correct result from a plausible one. For example, initialize the last destination byte and a guard to a sentinel before running an indexed store. A missing write to an initially zero byte could otherwise pass.

## Choose a test layer

| Layer | Entry point | What it establishes |
| --- | --- | --- |
| Language and target selection | [[CompilerCategorySuite]] | Automatic entries compile and assemble for their declared target. See the [category register](../compiler/src/test/kc/compiler/README.md). |
| Invalid input | [[TestCompilerFailurePrograms]] | Expected compilation failures remain failures. |
| Instruction selection | [Fragment synthesis tests](../compiler/src/test/java/kickc/fragment/synthesis/) | Isolated signatures, scheduling, register and memory effects. The [coverage report](../manual/optimizations/fragment-coverage.md) describes the scope of its matrix. |
| AOT | [[TestLinkerObjectSchema]], [[TestLinkerExternResolution]], [[TestLinkerHeaderGeneration]], [[TestLinkerAbiValidator]] | Object fields, external declarations, generated headers and ABI rules. |
| Linking and execution | [[TestLinkerRuntimeAllOnce]] | Exercises the linked result across build configurations. |
| Target execution | [[TestRuntimePrograms]], [[TestRuntimeAllOnce]] | Fixtures supply initial state and checks beyond compilation. Inspect the selected modes before comparing results. |

## Run a focused check

From the repository root, the following commands select the compiler module and its dependencies. The first targets a compiler category. The second isolates the object schema. The third runs the curated runtime comparison.

```sh
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=CompilerCategorySuite#addresses" test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestLinkerObjectSchema" test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestRuntimeAllOnce" test
```

## What counts as evidence

Compare a failing case at each boundary. A graph may already contain the wrong destination. A correct graph can acquire an illegal location. Correct per-object instructions can still use an incorrect linked address. Separate the first divergence from the final symptom.

The [fixture guide](../compiler/src/test/kc/compiler/README.md) explains the mode selection and result files. Inspect termination, stack pointer, required writes, guarded addresses and expected output before comparing costs. An RT result covers its selected CPU, memory setup and inputs. It cannot establish the behavior of every target's peripherals or timing.
""")]
