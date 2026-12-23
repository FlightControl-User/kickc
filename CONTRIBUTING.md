# Contributing

When contributing to this repository, please first discuss the change you wish to make via issue,
facebook, or any other method with the owner of this repository before making a change. 

## Building KickC

The prerequisites for locally building KickC are the following

*  [JDK 25 or newer](https://openjdk.org/)
*  [Apache Maven 3.6.3 or newer](https://maven.apache.org/)

Run `mvn -version` to check that Maven is using JDK 25 or newer. If you use an IDE, select the same JDK for the project and Maven.

Run Maven from the repository root. Use `mvn package` to build all modules and run their tests, or `mvn verify` for the full verification lifecycle. To build without running the tests, use `mvn -DskipTests package`.

Maven generates the ANTLR parsers in `compiler/gen/main` and `compiler/gen/test`. Edit the grammars in `compiler/src/main/antlr4` or `compiler/src/test/antlr4`. Run `mvn -pl :KickC-Compiler -am generate-sources` to regenerate the parsers. Maven removes `compiler/gen` during `clean`.

`KickC-Distribution` writes `build/target/kickc-release.zip` and `build/target/kickc-release.tgz`. Extract either archive and run KickC using the launcher in its `bin` directory. The compiler JAR in `compiler/target` needs the dependencies and support files supplied by the distribution.

### Building individual modules

Select a module with `-pl` and include its dependencies with `-am`. Run `mvn -pl :KickC-CPU -am package` for the CPU library, `mvn -pl :KickC-Compiler -am package` for the compiler or `mvn -pl :KickC-Runtime-C64 -am package` for the C64 runner. Use `mvn -pl :KickC-Distribution -am package` to assemble the compiler archives.

## Source tree and Java packages

The [root POM](pom.xml), `KickC-Parent`, sets Java 25 and the group ID `kickc`. It groups the Java modules, product parents and `KickC-Distribution`. The Java modules use `src/main/java` for production code and `src/test/java` for tests.

```text
kickc/
├── pom.xml                              KickC-Parent
├── cpu/
│   └── src/main/java/kickc/cpu/         Instruction sets and addressing modes
├── compiler/
│   ├── src/main/java/kickc/             Compiler entry points and orchestration
│   │   ├── asm/
│   │   ├── fragment/
│   │   ├── linker/
│   │   ├── metadata/
│   │   ├── model/
│   │   ├── parser/
│   │   ├── passes/
│   │   └── preprocessor/
│   ├── src/main/antlr4/                 Parser grammars
│   ├── src/main/fragment/               Assembly fragments by CPU
│   ├── src/main/kc/                     C headers, libraries and target definitions
│   ├── src/test/                        Java tests, C programs, examples and reference output
│   └── gen/                             Generated ANTLR sources under main/ and test/
├── runtime/
│   ├── pom.xml                          KickC-Runtime parent
│   ├── core/src/main/java/kickc/runtime/
│   └── c64/src/main/java/kickc/runtime/c64/
├── ide/
│   ├── pom.xml                          KickC-IDE parent
│   ├── core/src/main/java/kickc/ide/    Shared UI and debugger service interface
│   └── app/src/main/java/kickc/ide/     KickC-IQ application
├── debugger/
│   ├── pom.xml                          KickC-Debug parent
│   ├── core/src/main/java/kickc/debugger/
│   ├── c64/src/main/java/kickc/debugger/c64/
│   └── examples/
├── design/                              Interactive fragment generator reference
├── manual/                              Compiler manual and platform guides
└── build/
    ├── pom.xml                          KickC-Distribution
    ├── assembly.xml                     Release archive contents
    ├── repo/                            Bundled Maven dependencies
    └── script/                          Launchers and dependency installation scripts
```

### Module boundaries

In the IntelliJ Maven view, expand `KickC-Parent` to see the modules. `KickC-CPU`, `KickC-Compiler` and `KickC-Distribution` correspond to `cpu/`, `compiler/` and `build/`. Expand `KickC-Runtime` or `KickC-Debug` to find its `Core` and `C64` modules. Each product parent has `pom` packaging and groups its two children. To build a runnable product, select the C64 child with `-am`, for example `mvn -pl :KickC-Debug-C64 -am package`.

The core modules use `kickc.runtime` and `kickc.debugger` as their Java packages. For example, [Mos6502Runner.java](runtime/core/src/main/java/kickc/runtime/Mos6502Runner.java) belongs to `kickc.runtime`.

| Directory | Maven selector | Java package | Direct dependencies in this repository |
| --- | --- | --- | --- |
| [Root](pom.xml) | `:KickC-Parent` | Parent POM | None |
| [cpu](cpu/pom.xml) | `:KickC-CPU` | `kickc.cpu` | None |
| [compiler](compiler/pom.xml) | `:KickC-Compiler` | `kickc` | `KickC-CPU`, `KickC-Runtime-Core` |
| [runtime](runtime/pom.xml) | `:KickC-Runtime` | Parent POM | None |
| [runtime/core](runtime/core/pom.xml) | `:KickC-Runtime-Core` | `kickc.runtime` | `KickC-CPU` |
| [runtime/c64](runtime/c64/pom.xml) | `:KickC-Runtime-C64` | `kickc.runtime.c64` | `KickC-Runtime-Core` |
| [ide](ide/pom.xml) | `:KickC-IDE` | Parent POM | None |
| [ide/core](ide/core/pom.xml) | `:KickC-IQ-Core` | `kickc.ide`, `kickc.ide.ui` | None |
| [ide/app](ide/app/pom.xml) | `:KickC-IQ-App` | `kickc.ide` | `KickC-IQ-Core`, `KickC-Compiler`, `KickC-Debug-C64` at runtime |
| [debugger](debugger/pom.xml) | `:KickC-Debug` | Parent POM | None |
| [debugger/core](debugger/core/pom.xml) | `:KickC-Debug-Core` | `kickc.debugger` | `KickC-IQ-Core`, `KickC-CPU`, `KickC-Runtime-Core` |
| [debugger/c64](debugger/c64/pom.xml) | `:KickC-Debug-C64` | `kickc.debugger.c64` | `KickC-Debug-Core`, `KickC-Runtime-Core`, `KickC-Runtime-C64` |
| [build](build/pom.xml) | `:KickC-Distribution` | Assembly only | `KickC-Compiler` |

### Where compiler changes belong

[KickC.java](compiler/src/main/java/kickc/KickC.java) handles the command line. [Compiler.java](compiler/src/main/java/kickc/Compiler.java) coordinates compilation. The compiler packages divide the rest of the work as follows.

| Java package | What to change here |
| --- | --- |
| [`kickc.preprocessor`](compiler/src/main/java/kickc/preprocessor/) | C preprocessing, including macro expansion and includes |
| [`kickc.parser`](compiler/src/main/java/kickc/parser/) | C, expression, target and assembly parsing. Edit the [ANTLR grammars](compiler/src/main/antlr4/) to change syntax |
| [`kickc.model`](compiler/src/main/java/kickc/model/) | Program representation, control flow, types, symbols, statements, values and operators |
| [`kickc.passes`](compiler/src/main/java/kickc/passes/) | Compiler passes, including construction and optimization of static single assignment (SSA) form |
| [`kickc.fragment`](compiler/src/main/java/kickc/fragment/) | Fragment signatures, micro-operations, synthesis rules and instruction selection |
| [`kickc.asm`](compiler/src/main/java/kickc/asm/) | Assembly instructions, directives, chunks and formatting |
| [`kickc.linker`](compiler/src/main/java/kickc/linker/) | Object files, libraries, procedure calls, calling conventions and zero-page allocation |
| [`kickc.metadata`](compiler/src/main/java/kickc/metadata/) | `DebugInfoEmitter` and `RuntimeMetaEmitter`, which turn compiler data into debugger and runtime files |

For an instruction-set change, start in [`kickc.cpu.cpus`](cpu/src/main/java/kickc/cpu/cpus/). [TargetCpu](compiler/src/main/java/kickc/model/TargetCpu.java) maps compiler targets to CPU definitions and features. For a code generation change, start with [AsmFragmentTemplateSynthesizer](compiler/src/main/java/kickc/fragment/synthesis/AsmFragmentTemplateSynthesizer.java). The [design guide](design/README.md) explains how the graph search selects an instruction sequence. Assembly templates live in [compiler/src/main/fragment](compiler/src/main/fragment/).

### KickC-IQ, KickC-Runtime and KickC-Debug

* **[KickC-IQ](ide/README.md)** uses the compiler lexer to index sources. Build it with `mvn -pl :KickC-IQ-App -am package`. Shared Swing controls, themes and docking belong in [ide/core](ide/core/src/main/java/kickc/ide/ui/). The debugger consumes this module and registers a service that the IDE loads at runtime.

* **Shared runtime** — [`kickc.runtime`](runtime/core/src/main/java/kickc/runtime/) provides instruction execution, PRG loading, runtime metadata formats, reporting and shared screen utilities. The compiler uses these metadata formats when it writes program information. The runtime can run independently of the compiler.
* **C64 runtime** — [`kickc.runtime.c64`](runtime/c64/src/main/java/kickc/runtime/c64/) implements the 6510 and machine devices such as the VIC-II, CIA and SID. Put chip behaviour here. The [runtime guide](runtime/README.md) covers ROM setup and both runners.
* **Debugger workbench** — [`kickc.debugger`](debugger/core/src/main/java/kickc/debugger/) contains `KickCIQ`, the Swing workbench, breakpoints, source views, sessions and the RT backend. Core can open an RT session on its own.
* **C64 debugger** — [`kickc.debugger.c64`](debugger/c64/src/main/java/kickc/debugger/c64/) connects the workbench to the C64 runtime. Put a new chip inspector here. [C64ProfileProvider](debugger/c64/src/main/java/kickc/debugger/c64/C64ProfileProvider.java) registers the profile through a [Java service provider file](debugger/c64/src/main/resources/META-INF/services/kickc.debugger.RuntimeProfile$Provider). The [debugger guide](debugger/README.md) covers running and testing the workbench.

### Entry points and build outputs

| Tool | Java entry point | Output relative to the repository root |
| --- | --- | --- |
| KickC-CPU | Library | `cpu/target/KickC-CPU-release.jar` |
| KickC-Compiler | `kickc.KickC` | `compiler/target/KickC-Compiler-release.jar`, launched through the distribution scripts |
| KickC-Runtime Core (RT) | `kickc.runtime.Mos6502Runner` | `runtime/core/target/KickC-Runtime-Core.jar` |
| KickC-Runtime C64 | `kickc.runtime.c64.C64Runner` | `runtime/c64/target/KickC-Runtime-C64.jar` |
| KickC-Debug with RT and C64 | `kickc.debugger.KickCIQ` | `debugger/c64/target/KickC-Debug.jar` |
| KickC-IQ | `kickc.ide.KickCIQ` | `ide/app/target/KickC-IQ.jar` alongside `kc/` and `fragment/` |

The [distribution descriptor](build/assembly.xml) places `KickC-Compiler-release.jar`, `KickC-CPU-release.jar` and the other dependencies in `kickc/jar/`. The archives also include the RT runner, launchers, headers, libraries, target files, fragments and examples. The C64 runner and KickC-Debug are separate applications.

### IntelliJ and generated files

Open the root `pom.xml` as a Maven project in IntelliJ IDEA. Select JDK 25 for the project and Maven. Reload the Maven project after a POM change. For an individual JUnit configuration, use the directory containing the test module's POM as its working directory. For compiler tests, that is `$PROJECT_DIR$/compiler`.

| Location | Purpose |
| --- | --- |
| `compiler/gen/main` and `compiler/gen/test` | ANTLR output. The compiler POM registers both source roots and removes them on `mvn -pl :KickC-Compiler clean` |
| `<module>/target/surefire-reports` | Maven test reports for each module |
| `compiler/target/test-output/output-file-manager` | Directories created by `TestOutputFileManager` to test `-o` and `-odir` precedence |
| `compiler/src/test/.target` | Program output from the compiler test harness |
| [compiler/src/test/ref](compiler/src/test/ref/) | Versioned reference files used by compiler tests |
| [compiler/src/main/kc/target](compiler/src/main/kc/target/) | Versioned target definitions and linker scripts. Keep these files when cleaning build output |

Run the output path tests alone from the repository root with

```sh
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestOutputFileManager" test
```
