# KickC runtimes

The shared Java sources live in `rt/src/main/java/dk/camelot64/kickc/runtime`. The root Maven project compiles them alongside KickC because the metadata emitters use the compiler model. The normal runner and KickCIQ keep their existing package names and build commands. Normal RT uses flat RAM, optional [host KERNAL services](../manual/rt-kernal.md) and test-friendly BRK and RTS stops.

The [C64](c64) module extends the same CPU execution, tracing, PRG loading and cycle-budget APIs. Its 6510, peripherals and motherboard live outside the compiler source roots. The runtime reactor in `rt/pom.xml` builds the compiler and each machine module in dependency order. A future machine can add its own module here.

## Build from the repository root

Use JDK 17 or newer and Maven. To build both standalone runners without the KickC distribution archives, run

```sh
mvn -f rt/pom.xml "-Dkickc.assembly.phase=none" "-Djacoco.skip=true" -DskipTests package
java -jar target/mos6502runner.jar --help
java -jar rt/c64/target/c64.jar --help
```

The normal `mvn package` at the repository root still produces `target/mos6502runner.jar`. The compiler and [KickCIQ](../kickciq/README.md) can build without any C64 firmware.

## Boot the C64

Use your own raw ROM images with `--rom-dir DIR` or `C64_ROM_DIR`. The loader accepts `basic.rom` and `kernal.rom` (8 KiB each) and `chargen.rom` (4 KiB), or the VICE filenames below. It also checks `rt/c64/roms` and directories near `x64sc` on PATH. The ROMs are local files excluded from Git and the JAR.

If you have permission to use the [VICE C64 ROM set](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/C64), this helper retrieves `basic-901226-01.bin`, `kernal-901227-03.bin` and `chargen-901225-01.bin` and checks their sizes and SHA-256 digests. Use `--verify` to check installed files offline.

```sh
java rt/c64/FetchRoms.java
java rt/c64/FetchRoms.java --verify
java -jar rt/c64/target/c64.jar
```

The window boots to BASIC. Escape is RUN/STOP, F12 is RESTORE and Alt is Commodore. Close the window to stop.

Live windows play the SID through Java Sound by default. Use `--volume 40` for 40% playback volume or `--no-audio` to disable output. Volume ranges from 0 to 100 and defaults to 100. Headless `--frames` runs stay silent unless given `--audio`, which paces execution to the 44.1 kHz mono stream. If the device is unavailable the runner warns and continues silently.

```sh
java -jar rt/c64/target/c64.jar --volume 40 game.prg
java -jar rt/c64/target/c64.jar --frames 250 --audio game.prg
java -jar rt/c64/target/c64.jar --frames 180 --screen --png boot.png
java -jar rt/c64/target/c64.jar --frames 50 --start c000 --png program.png program.prg
```

Compile C64 PRGs with KickC's existing `-target c64`. Autostart waits for the standard KERNAL editor loop at `$E5CD`, loads RAM and queues RUN for a BASIC program at `$0801` or SYS for a machine-code program. `--start` forces SYS to a hexadecimal address. Replacement firmware with a different editor loop can boot without autostart. Frame limits count VIC frame boundaries after reset or injection. `--screen` prints text at `$0400`, while PNG and the live window use the VIC raster output.

## Verification

```sh
mvn -f rt/pom.xml "-Dkickc.assembly.phase=none" "-Djacoco.skip=true" "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestC64*,TestInProcessC64Runtime,TestInProcess6502Runtime,TestCbmKernal,TestCbmScreenEditor,TestCbmIo,TestMos6502Json" test
```

Synthetic ROMs exercise the bus and interrupt paths on a fresh checkout. Stock firmware tests run when the VICE images are installed in `rt/c64/roms`.

## Emulation scope

The machine models a PAL C64 with a 6510, PLA banking, 64 KiB of RAM, separate four-bit color RAM, VIC-II graphics and DMA, SID synthesis, two 6526 CIAs, keyboard matrix and joystick inputs. The VIC reads its own CIA2-selected 16 KiB bank. IRQ is level-sensitive and NMI is edge-triggered. Use `read` and `write` for CPU bus access, `peek` for inspection without register side effects, and `getMemory()` for underlying RAM.

Device clocks advance for every machine cycle, including DMA stalls. CPU bus activity is grouped by instruction. VIC rendering advances in eight-dot groups. DMA timing, unstable opcodes, CIA timing, floating bus values and analog SID behavior are approximate. JAM reports an unsupported opcode. The model omits cartridges, a disk drive, tape transport, external IEC devices and NTSC timing.
