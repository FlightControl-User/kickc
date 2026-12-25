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
├── ic/
│   ├── api/src/main/java/kickc/ic/      Chip interfaces and discovery
│   ├── engines/                         Shared CPU and VIC-II implementations
│   ├── mos6502/, mos6510/, …            One module per CPU
│   ├── pla/, vic-ii/, vic-iie/, mmu/, vdc/, cia/, sid/
│   └── stock/                           Test and packaging dependencies
├── runtime/
│   ├── pom.xml                          KickC-Runtime parent
│   ├── core/src/main/java/kickc/runtime/
│   ├── pet/src/main/java/kickc/runtime/pet/
│   └── c64/src/main/java/kickc/runtime/c64/
├── ide/
│   ├── pom.xml                          KickC-IDE parent
│   ├── core/src/main/java/kickc/ide/    Shared UI and debugger service interface
│   └── app/src/main/java/kickc/ide/     KickC-IQ application
├── debugger/
│   ├── pom.xml                          KickC-Debug parent
│   ├── core/src/main/java/kickc/debugger/
│   ├── pal/src/main/java/kickc/debugger/c64/
│   ├── c128/src/main/java/kickc/debugger/c128/
│   ├── c64/src/main/java/kickc/debugger/c64/
│   ├── pet/src/main/java/kickc/debugger/pet/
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

In the IntelliJ Maven view, expand `KickC-Parent` to see the modules. `KickC-CPU`, `KickC-Compiler` and `KickC-Distribution` correspond to `cpu/`, `compiler/` and `build/`. Expand `KickC-IC` for the [chip API and individual providers](ic/README.md). Expand `KickC-Runtime` or `KickC-Debug` to find its `Core`, `C64`, `C128` and `PET` modules. To build the complete debugger, run `mvn -pl :KickC-Debug-C64 -am package`.

The core modules use `kickc.runtime` and `kickc.debugger` as their Java packages. For example, [Mos6502Runner.java](runtime/core/src/main/java/kickc/runtime/Mos6502Runner.java) belongs to `kickc.runtime`.

| Directory | Maven selector | Java package | Direct dependencies in this repository |
| --- | --- | --- | --- |
| [Root](pom.xml) | `:KickC-Parent` | Parent POM | None |
| [cpu](cpu/pom.xml) | `:KickC-CPU` | `kickc.cpu` | None |
| [compiler](compiler/pom.xml) | `:KickC-Compiler` | `kickc` | `KickC-CPU`, `KickC-Runtime-Core` |
| [ic](ic/pom.xml) | `:KickC-IC` | Parent POM | None |
| [ic/api](ic/api/pom.xml) | `:KickC-IC-Api` | `kickc.ic` | `KickC-CPU` |
| [ic/mos6510](ic/mos6510/pom.xml) | `:KickC-IC-Mos6510` | `kickc.ic.mos6510` | `KickC-IC-Engine-6510` |
| [ic/mos8502](ic/mos8502/pom.xml) | `:KickC-IC-Mos8502` | `kickc.ic.mos8502` | `KickC-IC-Engine-6510` |
| [ic/z80](ic/z80/pom.xml) | `:KickC-IC-Z80` | `kickc.ic.z80` | `Z80.Module` with memory and I/O buses |
| [ic/stock](ic/stock/pom.xml) | `:KickC-IC-Stock` | Dependency POM | Stock chip providers for tests and packaging |
| [runtime](runtime/pom.xml) | `:KickC-Runtime` | Parent POM | None |
| [runtime/core](runtime/core/pom.xml) | `:KickC-Runtime-Core` | `kickc.runtime` | `KickC-IC-Api`, `KickC-IQ-Core` |
| [runtime/c64](runtime/c64/pom.xml) | `:KickC-Runtime-C64` | `kickc.runtime.c64` | `KickC-Runtime-Core` |
| [runtime/c128](runtime/c128/pom.xml) | `:KickC-Runtime-C128` | `kickc.runtime.c128` | `KickC-Runtime-Core` |
| [runtime/pet](runtime/pet/pom.xml) | `:KickC-Runtime-PET` | `kickc.runtime.pet` | `KickC-Runtime-Core` |
| [ide](ide/pom.xml) | `:KickC-IDE` | Parent POM | None |
| [ide/core](ide/core/pom.xml) | `:KickC-IQ-Core` | `kickc.ide`, `kickc.ide.ui` | None |
| [ide/app](ide/app/pom.xml) | `:KickC-IQ-App` | `kickc.ide` | `KickC-IQ-Core`, `KickC-Compiler`, `KickC-Debug-C64` at runtime |
| [debugger](debugger/pom.xml) | `:KickC-Debug` | Parent POM | None |
| [debugger/core](debugger/core/pom.xml) | `:KickC-Debug-Core` | `kickc.debugger` | `KickC-IQ-Core`, `KickC-CPU`, `KickC-Runtime-Core` |
| [debugger/pal](debugger/pal/pom.xml) | `:KickC-Debug-PAL` | `kickc.debugger.c64` | `KickC-Debug-Core` |
| [debugger/c128](debugger/c128/pom.xml) | `:KickC-Debug-C128` | `kickc.debugger.c128` | `KickC-Debug-PAL`, `KickC-Runtime-C128` |
| [debugger/c64](debugger/c64/pom.xml) | `:KickC-Debug-C64` | `kickc.debugger.c64` | `KickC-Debug-PAL`, `KickC-Runtime-Core`, `KickC-Runtime-C64`, `KickC-Debug-C128` and `KickC-Debug-PET` at runtime |
| [debugger/pet](debugger/pet/pom.xml) | `:KickC-Debug-PET` | `kickc.debugger.pet` | `KickC-Debug-Core`, `KickC-Runtime-PET` |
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

* **Shared runtime** — [`kickc.runtime`](runtime/core/src/main/java/kickc/runtime/) loads CPU modules and provides the machine bus, PRG loading, runtime metadata formats, reporting and shared screen utilities. The CPU engine executes instructions. The compiler uses the metadata formats when it writes program information. The runtime can run independently of the compiler.
* **C64 runtime** — [`kickc.runtime.c64`](runtime/c64/src/main/java/kickc/runtime/c64/) connects the 6510 to machine devices such as the VIC-II, CIA and SID.
* **C128 runtime** — [`kickc.runtime.c128`](runtime/c128/src/main/java/kickc/runtime/c128/) wires the MMU, two RAM banks and VDC to the shared [C64Board](runtime/core/src/main/java/kickc/runtime/c64/C64Board.java) in RT-Core. Both PAL runtimes use [C64Roms](runtime/core/src/main/java/kickc/runtime/c64/C64Roms.java) for C64 firmware. See [Boot the C128](runtime/README.md#boot-the-c128).
* **PET runtime** — [`kickc.runtime.pet`](runtime/pet/src/main/java/kickc/runtime/pet/) defines the PET models, memory maps and peripherals. The [runtime guide](runtime/README.md) covers ROM setup and launch options.
* **Debugger workbench** — [`kickc.debugger`](debugger/core/src/main/java/kickc/debugger/) contains `KickCIQ`, the Swing workbench, breakpoints, source views, sessions and the RT backend. Core can open an RT session on its own.
* **PET debugger** — [`kickc.debugger.pet`](debugger/pet/src/main/java/kickc/debugger/pet/) registers one profile per PET model through [PetProfileProvider](debugger/pet/src/main/java/kickc/debugger/pet/PetProfileProvider.java). The profiles share the PET display, device inspectors and ROM directory.
* **C128 debugger** — [C128ProfileProvider](debugger/c128/src/main/java/kickc/debugger/c128/C128ProfileProvider.java) registers both 40/80 DISPLAY settings, Z80 and C64 mode. The shared [C64Banks](debugger/pal/src/main/java/kickc/debugger/c64/C64Banks.java) inspector follows the installed PLA. The [PAL debugger module](debugger/pal/src/main/java/kickc/debugger/c64/) shares the SYS target, keyboard routing, SID playback and VIC-II, SID and CIA views with the C64.
* **C64 debugger** — [`kickc.debugger.c64`](debugger/c64/src/main/java/kickc/debugger/c64/) connects the workbench to the C64 runtime. Keep C64-only inspectors here. [C64ProfileProvider](debugger/c64/src/main/java/kickc/debugger/c64/C64ProfileProvider.java) registers the profile through a [Java service provider file](debugger/c64/src/main/resources/META-INF/services/kickc.debugger.RuntimeProfile$Provider). The [debugger guide](debugger/README.md) covers running and testing the workbench.

### Entry points and build outputs

| Tool | Java entry point | Output relative to the repository root |
| --- | --- | --- |
| KickC-CPU | Library | `cpu/target/KickC-CPU-release.jar` |
| KickC-Compiler | `kickc.KickC` | `compiler/target/KickC-Compiler-release.jar`, launched through the distribution scripts |
| KickC-Runtime Core (RT) | `kickc.runtime.Mos6502Runner` | `runtime/core/target/KickC-Runtime-Core.jar` |
| KickC-Runtime C64 | `kickc.runtime.c64.C64Runner` | `runtime/c64/target/KickC-Runtime-C64.jar` |
| KickC-Runtime C128 | `kickc.runtime.c128.C128Runner` | `runtime/c128/target/KickC-Runtime-C128.jar` |
| KickC-Runtime PET | `kickc.runtime.pet.PetRunner` | `runtime/pet/target/KickC-Runtime-PET.jar` |
| KickC-Debug with RT, C64, C128 and PET | `kickc.debugger.KickCIQ` | `debugger/c64/target/KickC-Debug.jar` |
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
