# KickC – Optimizing C compiler for the 6502 family

**[Jesper Gravgaard](https://gitlab.com/jespergravgaard) created [KickC](https://gitlab.com/camelot/kickc).** This repository is a repackaged and extended version of his compiler. KickC translates C into readable, optimized assembly for the 6502 family and uses [Kick Assembler](http://theweb.dk/KickAssembler) to produce binaries.

> I’m honoured to have learned so much from Jesper Gravgaard. His expertise shines through in the way he built KickC’s compiler around static single assignment (SSA). Studying that foundation and all the other modules he created has shaped the way I approach compiler development. All credit for the original KickC compiler and its architecture belongs to Jesper.
>
> Over the past several years, I’ve built on Jesper’s work to improve the code KickC generates and bring the compiler and its tools closer to production readiness. Thank you, Jesper, for sharing your work and making mine possible.
>
> — Sven

## What this edition adds

### Compiler optimization and fragment generation

The [compiler design guide](design/index.html) follows a C file through the six compiler passes and the linker. The [worked loop](design/trace.html) connects the original C to KickC's intermediate language, register allocation and final assembly.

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

The [CBM-II runtime](runtime/cbm2/) supports the 510 (P500), 610, 620, 710 and 720. Each model has its own compiler target, firmware profile and KickC-Debug and IQ launch configuration. The [IEEE-488 drives](runtime/diskdrive-common/) share bus and disk image handling. The 2031, 4040, 8050, 8250 and SFD-1001 are separate modules.

[KickC-Runtime](runtime/README.md) provides seven environments built on RT-Core, including RT-CBM2 described above. **RT** supports all KickC CPU types with flat memory, tracing and automated tests. [Select the CPU](runtime/README.md#choose-the-rt-cpu) with `--cpu` or the live window’s **CPU** menu. **RT-C64** wires a 6510, a PLA, a VIC-II, a SID and two CIAs into a PAL C64. [**RT-C128**](runtime/README.md#boot-the-c128) runs BASIC 7.0, native PRGs, [C64 software](runtime/README.md#c64-compatibility-mode) and [Z80 CP/M Plus](runtime/README.md#z80-and-cpm-plus) with VIC-IIe and 80-column VDC output. [**RT-PET**](runtime/README.md#boot-a-pet) boots all 12 PET targets with their own firmware, keyboards and 40- or 80-column displays. [**RT-Plus4**](runtime/README.md#boot-the-plus4-or-c16) runs the PAL Plus/4 and C16 with BASIC 3.5 and TED video and audio. [**RT-VIC20**](runtime/README.md#boot-the-vic-20) runs the PAL and NTSC VIC-20 with up to 35 KiB of expansion RAM. Each chip model comes in its own [KickC-IC module](ic/README.md).

### KickC-Debug and IDE support

[KickC-IQ](ide/README.md) is the KickC desktop IDE. Open a source folder, edit C and header files with completion and signature help, then build with **Ctrl+B** or launch KickC-Debug with **F5**.

[KickC-Debug](debugger/README.md) brings project browsing, C source, disassembly, breakpoints, watches and memory inspection into one workbench. The compiler emits the source and allocation information that connects the running program to your C code. The [VIC-20](debugger/README.md#debug-a-vic-20-program), C64, [C128](debugger/README.md#debug-a-c128-program), [Plus/4, C16](debugger/README.md#debug-a-plus4-or-c16-program) and PET debuggers add views of each machine’s memory banks and devices. All 12 PET targets are available in KickC-Debug and KickC-IQ.

For work on KickC itself, open the root Maven project in IntelliJ IDEA. The repository also includes a [VS Code workspace for the compiler tests](compiler/src/test/vs.code/kickc-test.code-workspace).

### Manuals and references

Start with the [KickC manual](manual/kickc.md) or its [PDF edition](manual/kickc.pdf). The [CBM KERNAL reference](manual/cbm-kernal.md) and [RT guide](manual/rt-kernal.md) explain machine-specific calls and virtual devices.

## Build this edition

Use JDK 25 and Maven. Run the following command at the repository root to build all modules and package the distribution without running the tests.

```sh
mvn -DskipTests package
```

Extract `build/target/kickc-release.zip` or `build/target/kickc-release.tgz` and run the launcher in `kickc/bin/`. The standalone applications are `runtime/core/target/KickC-Runtime-Core.jar`, `runtime/c64/target/KickC-Runtime-C64.jar`, `runtime/c128/target/KickC-Runtime-C128.jar`, `runtime/pet/target/KickC-Runtime-PET.jar`, `runtime/plus4/target/KickC-Runtime-Plus4.jar` `runtime/vic20/target/KickC-Runtime-VIC20.jar` and `debugger/c64/target/KickC-Debug.jar`. Keep the generated `ic/` directory beside each application JAR when moving it.

**Project status.** This edition is still in beta. Check the generated code and test your program on the intended target before release. Compiler changes can affect code generation, syntax and semantics.

## Source layout

Open the [root POM](pom.xml) in IntelliJ IDEA to import the Maven modules under `KickC-Parent`. The compiler command remains `kickc`.

| Directory | Maven module | Java package | Responsibility |
| --- | --- | --- | --- |
| [Root](pom.xml) | `KickC-Parent` | Parent POM | Shared build settings and module list |
| [cpu](cpu/) | `KickC-CPU` | `kickc.cpu` | Instruction sets, opcodes and addressing modes |
| [compiler](compiler/) | `KickC-Compiler` | `kickc` | C compilation, SSA optimization, fragment generation, linking and metadata |
| [ic](ic/README.md) | `KickC-IC` | Parent POM | CPU, address decoding, video, I/O and sound modules |
| [ic/api](ic/api/) | `KickC-IC-Api` | `kickc.ic` | Chip interfaces, CPU bus and module discovery |
| [runtime](runtime/pom.xml) | `KickC-Runtime` | Parent POM | Groups RT-Core, RT-C64, RT-C128, RT-PET and RT-Plus4 |
| [runtime/core](runtime/core/) | `KickC-Runtime-Core` | `kickc.runtime` | CPU discovery, machine services and RT runner |
| [runtime/c64](runtime/c64/) | `KickC-Runtime-C64` | `kickc.runtime.c64` | PAL C64 motherboard, memory map and launcher |
| [runtime/cbm2](runtime/cbm2/) | `KickC-Runtime-CBM2` | `kickc.runtime.cbm2` | 6509, VIC-II or CRTC, IEEE-488 and CBM-II firmware |
| [debugger/cbm2](debugger/cbm2/) | `KickC-Debug-CBM2` | `kickc.debugger.cbm2` | CBM-II firmware and program debugging with bank and chip views |
| [runtime/c128](runtime/c128/) | `KickC-Runtime-C128` | `kickc.runtime.c128` | PAL C128 with native, C64 and Z80 modes and 40/80-column output |
| [runtime/plus4](runtime/plus4/) | `KickC-Runtime-Plus4` | `kickc.runtime.plus4` | PAL Plus/4 and C16 motherboard and launcher |
| [runtime/vic20](runtime/vic20/) | `KickC-Runtime-VIC20` | `kickc.runtime.vic20` | PAL and NTSC VIC-20, IEC drives and all five RAM expansion blocks |
| [runtime/pet](runtime/pet/) | `KickC-Runtime-PET` | `kickc.runtime.pet` | PET motherboards, SuperPET 6502 and [Waterloo 6809](runtime/README.md#superpet-6809) modes, firmware and launcher |
| [debugger](debugger/pom.xml) | `KickC-Debug` | Parent POM | Groups the shared debugger, PAL support and C64, C128, Plus/4, C16 and PET integrations |
| [debugger/core](debugger/core/) | `KickC-Debug-Core` | `kickc.debugger` | KickC-Debug workbench and RT debugging |
| [debugger/pal](debugger/pal/) | `KickC-Debug-PAL` | `kickc.debugger.c64` | Shared PAL target and VIC-II, SID and CIA inspectors |
| [debugger/c128](debugger/c128/) | `KickC-Debug-C128` | `kickc.debugger.c128` | 8502, [C64 compatibility](debugger/README.md#debug-c64-compatibility-mode) and [Z80/CP/M debugging](debugger/README.md#debug-z80-and-cpm-software), both monitors, MMU and VDC inspectors |
| [debugger/c64](debugger/c64/) | `KickC-Debug-C64` | `kickc.debugger.c64` | C64 debugging, chip inspectors and packaged KickC-Debug application |
| [debugger/plus4](debugger/plus4/) | `KickC-Debug-Plus4` | `kickc.debugger.plus4` | Plus/4 and C16 debugging, TED hardware, audio and memory inspectors |
| [debugger/vic20](debugger/vic20/) | `KickC-Debug-VIC20` | `kickc.debugger.vic20` | VIC-20 debugging, VIA and VIC-I registers, audio and memory inspectors |
| [debugger/pet](debugger/pet/) | `KickC-Debug-PET` | `kickc.debugger.pet` | PET debugging, model selection, memory banks and device inspectors |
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
