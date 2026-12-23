# KickC – Optimizing C compiler for the 6502 family

**[Jesper Gravgaard](https://gitlab.com/jespergravgaard) created [KickC](https://gitlab.com/camelot/kickc).** This repository is a repackaged and extended version of his compiler. KickC translates C into readable, optimized assembly for the 6502 family and uses [Kick Assembler](http://theweb.dk/KickAssembler) to produce binaries.

> I’m honoured to have learned so much from Jesper Gravgaard. His expertise shines through in the way he built KickC’s compiler around static single assignment (SSA). Studying that foundation and all the other modules he created has shaped the way I approach compiler development. All credit for the original KickC compiler and its architecture belongs to Jesper.
>
> Over the past several years, I’ve built on Jesper’s work to improve the code KickC generates and bring the compiler and its tools closer to production readiness. Thank you, Jesper, for sharing your work and making mine possible.
>
> — Sven

## What this edition adds

### Compiler optimization and fragment generation

The [fragment generator](compiler/src/main/java/kickc/fragment/) searches for instruction sequences that implement an operation. It takes account of the target CPU, the registers available and the values that must survive the operation.

The [interactive design reference](design/README.md) shows the alternatives the generator considered, their sizes and cycle counts, and why it chose a particular sequence. In the [A* walkthrough](design/fragment-generator.html#walkthrough), step through a copy from register Y to X, then enable **Protect A** to see how preserving the accumulator changes the search.

### Memory banking

On a machine with banked memory, different banks can occupy the same range of CPU addresses. KickC uses the bank of the caller and the bank of the function being called to determine when a call needs to switch banks.

In the [Commander X16 example](compiler/src/test/kc/examples/cx16/banking/cx16-banking.c), `#pragma bank(cx16_ram, 1)` assigns the functions that follow to RAM bank 1. You can also use `__bank(area, number)` to specify the bank of a single function. The [MEGA65 music example](compiler/src/test/kc/examples/mega65/banked-music.c) shows how a raster interrupt plays SID music stored in another bank.

### Linker and reusable libraries

The [KickC linker](compiler/src/main/java/kickc/linker/) is based on the **C++ modules** model. A library explicitly exports its public interface and keeps its implementation details private. Programs can use that interface and link against the separately compiled library. KickC implements this model with its own C directives, generated declarations and object files.

In the [library reuse example](compiler/src/test/kc/library/test5-library-reuse/), [`calc-lib.c`](compiler/src/test/kc/library/test5-library-reuse/calc-lib.c) uses `#pragma lib_export(plus, min)` to expose two functions. Both use a helper called `multiply` that stays internal to the library. The [calling program](compiler/src/test/kc/library/test5-library-reuse/test5-reuse1.c) includes the generated `calc-lib.i` file to get the public declarations.

The [linker](compiler/src/main/java/kickc/Linker.java) checks that each external function resolves to exactly one export. It reports missing or ambiguous definitions and coordinates zero-page allocation across the linked program.

### Additional CPUs

The [CPU definitions](cpu/src/main/java/kickc/cpu/cpus/) cover the MOS 6502, including undocumented instructions, the WDC 65C02, CSG 65CE02, MEGA65 45GS02 and Hudson HuC6280. The compiler, runtimes and debugger share instruction and addressing-mode definitions. See [TargetCpu](compiler/src/main/java/kickc/model/TargetCpu.java) for the compiler’s target names and features.

### KickC-Runtime

[KickC-Runtime](runtime/README.md) lets you run programs in either of two environments. Use **RT** for a flat 6502 memory model, tracing and automated tests. Use the **PAL C64 emulator** when your program depends on the 6510, bank switching, VIC-II video, SID sound or CIA peripherals.

### KickC-Debug and IDE support

[KickC-IQ](ide/README.md) is the KickC desktop IDE. Open a source folder, edit C and header files with completion and signature help, then build with **Ctrl+B** or launch KickC-Debug with **F5**.

[KickC-Debug](debugger/README.md) brings project browsing, C source, disassembly, breakpoints, watches and memory inspection into one workbench. The compiler emits the source and allocation information that connects the running program to your C code. The C64 debugger adds views of the machine’s memory banks and devices.

For work on KickC itself, open the root Maven project in IntelliJ IDEA. The repository also includes a [VS Code workspace for the compiler tests](compiler/src/test/vs.code/kickc-test.code-workspace).

### Manuals and references

Start with the [KickC manual](manual/kickc.md) or its [PDF edition](manual/kickc.pdf). The [CBM KERNAL reference](manual/cbm-kernal.md) and [RT guide](manual/rt-kernal.md) explain machine-specific calls and virtual devices.

## Build this edition

Use JDK 25 and Maven. Run the following command at the repository root to build all modules and package the distribution without running the tests.

```sh
mvn -DskipTests package
```

Extract `build/target/kickc-release.zip` or `build/target/kickc-release.tgz` and run the launcher in `kickc/bin/`. The standalone applications are `runtime/core/target/KickC-Runtime-Core.jar`, `runtime/c64/target/KickC-Runtime-C64.jar` and `debugger/c64/target/KickC-Debug.jar`.

**Project status.** This edition is still in beta. Check the generated code and test your program on the intended target before release. Compiler changes can affect code generation, syntax and semantics.

## Source layout

Open the [root POM](pom.xml) in IntelliJ IDEA to import the Maven modules under `KickC-Parent`. The compiler command remains `kickc`.

| Directory | Maven module | Java package | Responsibility |
| --- | --- | --- | --- |
| [Root](pom.xml) | `KickC-Parent` | Parent POM | Shared build settings and module list |
| [cpu](cpu/) | `KickC-CPU` | `kickc.cpu` | Instruction sets, opcodes and addressing modes |
| [compiler](compiler/) | `KickC-Compiler` | `kickc` | C compilation, SSA optimization, fragment generation, linking and metadata |
| [runtime](runtime/pom.xml) | `KickC-Runtime` | Parent POM | Groups the shared runtime and C64 emulator |
| [runtime/core](runtime/core/) | `KickC-Runtime-Core` | `kickc.runtime` | Shared 6502 execution and RT runner |
| [runtime/c64](runtime/c64/) | `KickC-Runtime-C64` | `kickc.runtime.c64` | PAL C64 emulation and devices |
| [debugger](debugger/pom.xml) | `KickC-Debug` | Parent POM | Groups the shared debugger and C64 integration |
| [debugger/core](debugger/core/) | `KickC-Debug-Core` | `kickc.debugger` | KickC-Debug workbench and RT debugging |
| [debugger/c64](debugger/c64/) | `KickC-Debug-C64` | `kickc.debugger.c64` | C64 debugging, chip inspectors and packaged KickC-Debug application |
| [build](build/) | `KickC-Distribution` | Assembly only | Launchers and release archives |

See the [build instructions](CONTRIBUTING.md#building-kickc) and [package guide](CONTRIBUTING.md#source-tree-and-java-packages) for the full source tree, module dependencies, IntelliJ setup and generated sources.

## Target platforms

KickC supports much of C99, with some limitations and extensions for 6502 programming. It includes headers, libraries, linker scripts and [examples](compiler/src/test/kc/examples/) for a range of 6502-based platforms.

- Commodore VIC 20
- Commodore 64 and 128
- Commodore PET and SuperPET
- Commodore Plus/4 and Commodore 16
- Atari 2600
- Atari XL/XE
- Nintendo NES
- MEGA65
- Commander X16

## Original KickC project and community

The downloads below come from the original KickC project. Build this checkout to use the enhancements described above.

* [Original releases](https://gitlab.com/camelot/kickc/-/releases) and [nightly build](https://s3.sto3.safedc.net/kickc-nightly/kickc-release.zip)
* [Original reference manual](https://docs.google.com/document/d/1JE-Lt5apM-g4tZN3LS4TDbPKYgXuBz294enS9Oc4HXM/edit?usp=sharing) and [C standard library](https://camelot.gitlab.io/kickc/files.html)
* [Source code](https://gitlab.com/camelot/kickc/tree/master), [issue tracker](https://gitlab.com/camelot/kickc/issues) and [contribution guide](https://gitlab.com/camelot/kickc/blob/master/CONTRIBUTING.md)
* [Facebook group](https://www.facebook.com/groups/302286200587943/) and [Discord](https://discord.gg/q6TFMZvfg5)

See [LICENSE.txt](LICENSE.txt) for the KickC licence and [NOTICE.txt](NOTICE.txt) for third-party credits.
