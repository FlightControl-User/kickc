intro = """
[[KickC]] translates command-line options into a configured [[Program]] and [[Compiler]]. [[Build]] coordinates dependency order and file boundaries. The compiler transforms one C file at a time. [[Linker]] then reads assemblies and binding records from the selected objects.

## Follow one invocation

| Step | Owner | Result |
| --- | --- | --- |
| Read options | `KickC.call` | Include, library and platform search paths, logging, target, definitions and output policy. |
| Prepare dependencies | `Build.run` | A reversed compilation list and an [[AbiRegistry]] populated from existing object inputs. |
| Compile | `Build.compileOne` and `Compiler.compile` | Per-source statement sequences, ICL graphs, allocation, then optimized assembly. |
| Write | [[LinkObjectFile]], [[AsmExportLibrary]], CLI callback | JSON object, optional library declarations and separate intermediate assembly. |
| Reset | `Program.clean` | Per-unit compiler state is cleared before the next unit. The object is already on disk. |
| Link | `Build.link` and `Linker.link` | Entry-first list of compiled objects, relocated labels and a combined [[AsmProgram]]. |
| Finish | `KickC.call` | Linked assembler file, optional assembly, metadata and execution. |

## Where to start reading

For an unexpected include, start with the platform and parser inputs. For a wrong value, inspect [the ICL](icl.html) around the first pass that changes it. For a correct per-file listing and a wrong linked program, trace the [object and linker](link.html) path. The [worked loop](trace.html) follows one source through all three views.
"""

chapters = [
("configuration", "Targets, options and entry paths", """
An invocation combines a target platform with a CPU, compilation switches and one or more files. A platform can supply memory layout, assembler startup code, reserved zero page, character encoding, interrupt defaults and preprocessor definitions. A CPU supplies machine capabilities.

## Configure the program

1. [[KickC]] constructs [[Program]], collects include, library and target search paths, and folds in files and definitions from the optional [[Make]] input. That reader accepts a small list format with blank lines, comments, `-D` entries and C or object paths.
2. [[CParser]] loads the initial platform. The CLI installs it, configures whether source target pragmas are ignored, and can replace its link script. Compare the [platform files](../compiler/src/main/kc/target/) with [[TargetPlatform]] and [[TargetCpu]].
3. The compiler receives a fragment directory. [[TmpDirManager]] and the fragment synthesizer are initialized. The standalone `-fragment` path can request a template without compiling a translation unit.
4. For a normal build, the driver selects the primary file, applies CPU, output, optimization, warning, variable-model, struct-model and calling-convention options. [[VariableBuilderConfig]] interprets the variable-model settings. Invalid conventions produce a diagnostic before compilation.
5. The driver seeds definitions with the build-file settings, writes `__KICKC__`, adds explicit defines and then adds platform defines. Later puts replace earlier entries with the same name at this point. It also registers platform zero-page reservations. Follow [Pass 0](pass0.html) for directives encountered in the source.

## Short paths and errors

`-E` preprocesses the first input and exits without building an object. `-g` enables assembly and asks the build to annotate the program with debugging information. `-a` requests assembly of the linked text. Command-line setup and the build path catch [[CompileError]] and report configuration or compilation failures. Errors from the external assembly stage have their own reporting path.

## When compilation begins

`Compiler.initializeParser` establishes the source and object timestamp context, loads source tokens and appends them to the parser. `Compiler.compile` obtains the parse tree and gates generation on `isCFilesModified()`. [[Build]] removes a pre-existing object at its resolved output path before invoking the compiler. Consequently this timestamp gate alone is insufficient evidence of an incremental build cache.

When generation runs, the fallback calling convention is `PHI_CALL`. The compiler uses the platform encoding or `SCREENCODE_MIXED`, reads the interrupt type, and invokes [[Pass0GenerateStatementSequence]]. The [diagnostic guide](reference-diagnostics.html) explains when timers start.
"""),
("units", "File order, shared state and outputs", """
A build containing `main.c` followed by `calc-lib.c` compiles the library first. This makes its interface available when the compiler processes the caller. The link starts with the entry object because that object determines the startup assembly.

## Data flow for two files

```
input order        main.c            calc-lib.c
compile order      calc-lib.c   →    main.c
interface          calc-lib.i   →    prototype in caller
bindings           calc-lib.o   →    ABI registry
link order         main.o       →    calc-lib.o
```

See the [library reuse fixture](../compiler/src/test/kc/library/test5-library-reuse/) for declarations and calls. `Build.run` reverses the input list, runs `initAotRegistry`, compiles C files and reverses the resulting object list. This is a reversal of caller-supplied order. There is no dependency sort in that method.

One detail matters for clients passing existing objects. `initAotRegistry` can read prebuilt interfaces. `compileAll` filters for filenames ending in `.c` and returns the object paths from those compilations. `run` passes that returned list to `link`. Supplying an ABI for a prototype and including its implementation in the link are separate operations. Check the actual list given to `Linker.link` when an export is missing.

## Per-file lifetime

[[OutputFileManager]] tracks the primary source. The build obtains paths through an `ArtifactResolver` so the CLI and test harness can use different output directories. For a compiled unit the order is significant.

1. Optionally annotate debug information and serialize `program.getAsm()` into the object.
2. Read back the object's exported bindings into the shared registry. If this is a library, write plain prototypes to the `.i` file.
3. Invoke `onFileCompiled` while the program still has per-unit state. The CLI writes intermediate assembly with the `.a` extension and copies referenced resources.
4. Clean the program. A consumer that needs the current procedure graphs must inspect or copy them before that cleanup.

## From the first object to the output

`Build.link` sets the first object's path as primary, adds its directory to the library search path when present and configures a linker. After the link, the CLI prints the combined assembly separately. The [object guide](link.html) explains why that assembly can differ from a concatenation of the `.a` files.

| File | Consumer |
| --- | --- |
| `.i` | Source parser for a client of an exported library |
| `.o` | ABI registry and AOT linker |
| `.a` | Reader inspecting intermediate per-source assembly |
| `.asm` | Kick Assembler or a reader inspecting linked code |
| Target binary | Emulator, debugger or machine selected for the program |
""")]
