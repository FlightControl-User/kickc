# KickC-IC

[KickC-IC](pom.xml) builds a separate JAR for each chip model. [RT-Core](../runtime/core/) hosts the selected CPU. [RT-C64](../runtime/c64/), [RT-C128](../runtime/c128/), [RT-PET](../runtime/pet/), [RT-VIC20](../runtime/vic20/) and [RT-Plus4 / C16](../runtime/plus4/) extend that host and connect the chips to the motherboard.

## Run a single CPU

From the repository root, build RT and RT-C64 and restrict RT to the 6510 JAR.

```sh
mvn -pl :KickC-Runtime-C64 -am package
java "-Dkickc.ic.path=runtime/core/target/ic/KickC-IC-Mos6510.jar" -jar runtime/core/target/KickC-Runtime-Core.jar --help
java ic/VerifyModules.java
```

The help output should list only `mos6510`. The [verification program](VerifyModules.java) runs each CPU independently and checks the C64 assembly with synthetic ROMs. To build just the 6510 provider and its dependencies, run `mvn -pl :KickC-IC-Mos6510 -am package`.

## Install chips

Keep trusted chip JARs in `ic/` beside the application JAR. [IcModules](api/src/main/java/kickc/ic/IcModules.java) discovers providers on the classpath and in that directory. To replace the directory search, pass `-Dkickc.ic.path` before `-jar` with a list of directories or JARs separated by `;` on Windows or `:` on Unix. Each external JAR has its own class loader and runs with the application’s permissions.

RT can [load another CPU from the menu](../runtime/README.md#load-a-cpu-module) while running. The stock [C64Chips](../runtime/c64/src/main/java/kickc/runtime/c64/C64Chips.java) selection requires five JARs when the board is created.

| Model | JAR in the application’s `ic/` directory | C64 connection |
| --- | --- | --- |
| [mos6510](mos6510/) | `KickC-IC-Mos6510.jar` | CPU and built-in port at `$00` and `$01` |
| [mos906114](pla/) | `KickC-IC-Pla.jar` | PLA address decoding for CPU and VIC-II accesses without a cartridge |
| [mos6569](vic-ii/) | `KickC-IC-VicII.jar` | PAL VIC-II video bus, bus arbitration and IRQ |
| [mos6526](cia/) | `KickC-IC-Cia.jar` | CIA1 for keyboard and IRQ, CIA2 for video bank selection and NMI |
| [mos6581](sid/) | `KickC-IC-Sid.jar` | SID registers and audio output |

The CIA module creates two chips with independent state. Each debugger fork creates fresh chips and restores their state while retaining its own wiring. See [emulation scope](../runtime/README.md#emulation-scope) for timing and analog limitations.

[C128Chips](../runtime/c128/src/main/java/kickc/runtime/c128/C128Chips.java) selects eight providers for [RT-C128](../runtime/README.md#boot-the-c128). The board reuses the 6526, 6581 and 906114 PLA above and adds five models. The PLA decodes memory for [C64 compatibility mode](../runtime/README.md#c64-compatibility-mode).

| Model | JAR | C128 connection |
| --- | --- | --- |
| [mos8502](mos8502/) | `KickC-IC-Mos8502.jar` | 8502 with seven processor port pins, sharing the 6510 execution engine |
| [z80](z80/) | `KickC-IC-Z80.jar` | Z80 with separate memory and 16-bit I/O buses, interrupt inputs and T-state accounting |
| [mos8566](vic-iie/) | `KickC-IC-VicIIe.jar` | PAL VIC-IIe with keyboard scan and clock registers, sharing the VIC-II raster engine |
| [mos8722](mmu/) | `KickC-IC-Mmu.jar` | CPU selection, 8502 and Z80 address decoding, RAM relocation, banks, display key and the C64 mode latch |
| [mos8563](vdc/) | `KickC-IC-Vdc.jar` | RGBI display and private 16 KiB VRAM accessed through $D600/$D601 |

The [Z80 socket](api/src/main/java/kickc/ic/Z80.java) uses `Z80.Module`. Its bus callbacks keep C128 mapping, firmware and disk services on the board. Build the provider alone with `mvn -pl :KickC-IC-Z80 -am package`. Run `java ic/VerifyModules.java --c128` after packaging RT-C128 to test both outputs with synthetic firmware and check missing-chip reporting.

[PetChips](../runtime/pet/src/main/java/kickc/runtime/pet/PetChips.java) selects the following providers for [RT-PET](../runtime/README.md#boot-a-pet).

Run `mvn -pl :KickC-Runtime-PET -am package` followed by `java ic/VerifyModules.java --pet` to check the packaged runner with synthetic firmware for both board types.

| Model | JAR | PET connection |
| --- | --- | --- |
| [mos6502x](mos6502x/) | `KickC-IC-Mos6502X.jar` | NMOS CPU with RAM at $00 and $01 |
| [mos6520](pia/) | `KickC-IC-Pia.jar` | Two PIAs for the keyboard matrix, retrace IRQ and IEEE-488 lines |
| [mos6522](via/) | `KickC-IC-Via.jar` | Timers, character selection, retrace status and CB2 audio |
| [mc6845](crtc/) | `KickC-IC-Crtc.jar` | Character timing and display addressing on BASIC 4 boards |

[Vic20Chips](../runtime/vic20/src/main/java/kickc/runtime/vic20/Vic20Chips.java) reuses the clocked 6502X and two independent 6522 instances for [RT-VIC20](../runtime/README.md#boot-the-vic-20). VIA 1 drives NMI and VIA 2 drives IRQ. The separate [VIC-I module](vic-i/) supplies `mos6561` (PAL) and `mos6560` (NTSC) in `KickC-IC-VicI.jar`. Each [VicI](api/src/main/java/kickc/ic/VicI.java) tick advances four dots and the sound generators. The board supplies video and color memory reads. See [VIC-I timing and registers](https://www.vic-20.it/wp-content/uploads/2021/05/6561-6560.pdf). Run `java ic/VerifyModules.java --vic20` after packaging RT-VIC20 to check both providers with synthetic firmware.

### CBM-II

The [CBM-II motherboard](../runtime/cbm2/) shares the 6526 CIA and 6581 SID with the C64. The CBM 510 (P500) uses the 6569 VIC-II. The 610, 620, 710 and 720 use the 6845 CRTC. All five machines use three additional providers.

| Model | JAR | Connection |
| --- | --- | --- |
| [mos6509](mos6509/) | `KickC-IC-Mos6509.jar` | Banked NMOS processor with four extra address pins |
| [mos6525](tpi/) | `KickC-IC-Tpi.jar` | Two tri-port interfaces for interrupt arbitration, IEEE-488 lines, video control and keyboard scanning |
| [mos6551](acia/) | `KickC-IC-Acia.jar` | ACIA with a byte-level serial peer, modem inputs, receive errors and timed transmit frames |

The [6509](api/src/main/java/kickc/ic/BankedCpu.java) selects the execution bank at `$00` and the indirect bank at `$01`. Both registers read as 15 after reset. Only the data access of `LDA (zp),Y` and `STA (zp),Y` uses the indirect bank. The board samples `currentBank()` on each transfer. Flat RT exposes the same registers but has one physical 64 KiB address space.

Build with `mvn -pl :KickC-Runtime-CBM2 -am package` and run `java ic/VerifyModules.java --cbm2` to check the packaged providers using synthetic firmware.

### Plus/4 and C16

The [Plus/4 and C16 runtime](../runtime/plus4/) shares two providers across both machines.

| Model | JAR | Plus/4 and C16 connection |
| --- | --- | --- |
| [mos7501](mos7501/) | `KickC-IC-Mos7501.jar` | NMOS CPU and processor port |
| [mos7360](ted/) | `KickC-IC-Ted.jar` | PAL TED video, CPU clock, ROM selection, keyboard latch, timers, IRQ and sound |

One [TED](api/src/main/java/kickc/ic/Ted.java) tick advances eight dots. Call `cpuCycles()` before each tick to find out whether video DMA stalls the CPU or it can perform one or two bus transfers. Timing follows the [Plus/4 System Hardware Manual](https://retro-bobbel.de/zimmers/cbm/plus4/programming/manual/plus4hardwareManual.pdf) and the [TED register reference](https://plus4world.com/plus4encyclopedia/500024). The model approximates DMA timing, raster tricks, PAL color and audio synthesis.

An embedded application can supply its own catalog for a board. Given a `C64Roms` instance named `roms`, keep the catalog open while the machine runs.

```java
try (var modules = IcModules.load(Path.of("runtime/c64/target/ic"))) {
   var machine = new InProcessC64Runtime(roms, C64Chips.pal(modules));
   machine.step();
}
```

## Write a provider

1. Depend on [KickC-IC-Api](api/). Implement the appropriate `kickc.ic` service interface in a public class with a no-argument constructor. Give the model a stable ID. Create a fresh instance of each stateful chip for each socket. The stateless PLA implements `C64Pla` directly.
2. Register the factory’s fully qualified class name in `META-INF/services/` under the interface’s binary name. The CPU descriptor is `META-INF/services/kickc.ic.CpuModule`. The CIA descriptor is `META-INF/services/kickc.ic.C64Cia$Module`.
3. Package the provider, service descriptor and any private implementation dependencies. The host supplies the API. Install the JAR and use `modules.require(type, id)` to select the provider when wiring the machine.

A single-CPU JAR can include [`META-INF/kickc/cpu`](mos6502/src/main/resources/META-INF/kickc/cpu). The first word is the CPU ID and subsequent words are its aliases in declaration order. RT uses this index to display the installed CPUs without loading their classes. It checks the ID and aliases against the service provider when the CPU is selected. Legacy JARs without an index are discovered through the service provider at startup.

For a 65xx CPU, [CpuModule](api/src/main/java/kickc/ic/CpuModule.java) supplies a `Cpu65xx` instruction table, optional aliases and a [CpuEngine](api/src/main/java/kickc/ic/CpuEngine.java). Flat RT advances past the opcode and charges its base cycles before calling `execute`. Use [CpuBus](api/src/main/java/kickc/ic/CpuBus.java) for memory, stack operations and additional cycles. Include extra registers in `reset` and `copyStateFrom`. [TestCpuPlugin](../runtime/core/src/test/java/kickc/runtime/TestCpuPlugin.java) builds a small external CPU. Adding a compiler target is a separate step.

Processors used by RT-PET, RT-VIC20, RT-C64, RT-C128 and RT-Plus4 must implement [ClockedCpu](api/src/main/java/kickc/ic/ClockedCpu.java). The C64, C128, Plus/4 and C16 also require [ProcessorPort](api/src/main/java/kickc/ic/ProcessorPort.java). The clocked path fetches its own opcode and performs one bus cycle per tick. The board owns the clock, so the CPU must never call `advance` on this path. [Mos6502XCycles](engines/6502x/src/main/java/kickc/ic/cpu/Mos6502XCycles.java) sequences addressing, stack operations, interrupts and read-modify-write instructions, reusing the NMOS ALU with latched operands. See [single-cycle bus tables](https://xotmatrix.com/6502/6502-single-cycle-execution.html), [reset traces](https://www.pagetable.com/94) and [the RT-C64 stepping API](../runtime/README.md#step-the-pal-machine).

The [shared engines](engines/) contain CPU and video implementations without service registrations. Each stock CPU JAR embeds its inherited engines, so installing the 6510 never requires installing the 6502 or 6502X providers. [KickC-IC-Stock](stock/pom.xml) is a dependency POM for tests and packaging. The [assembly](assembly.xml) copies individual provider JARs into each application’s `ic/` directory.
