# KickC-Runtime

The [KickC-Runtime parent POM](pom.xml) groups [RT-Core](core/), [RT-C64](c64/), [RT-C128](c128/), [RT-PET](pet/), [RT-Plus4](plus4/), [RT-VIC20](vic20/), [RT-CBM2](cbm2/), the IEEE-488 drives and the [IEC drive modules](#choose-a-drive-model). They load individual chips from [KickC-IC](../ic/README.md).

The [shared runtime](core/src/main/java/kickc/runtime) uses the CPU definitions in [cpu](../cpu/). The [compiler](../compiler/src/main/java/kickc/metadata) emits runtime metadata and source debugging information. Normal RT uses flat RAM, optional [host KERNAL services](../manual/rt-kernal.md) and test-friendly BRK and RTS stops.

[RT-C64](c64/src/main/java/kickc/runtime/c64) builds on RT-Core’s CPU execution, tracing, PRG loading and cycle-budget APIs. It connects a 6510, a PLA, a VIC-II, a SID and two independent CIA instances to the C64 buses, clock and interrupt lines. [C64Chips](c64/src/main/java/kickc/runtime/c64/C64Chips.java) selects the chip models for the board.

[RT-C128](c128/src/main/java/kickc/runtime/c128) runs native 8502 programs, [C64 software](#c64-compatibility-mode) and [Z80 and CP/M software](#z80-and-cpm-plus) with separate VIC-IIe and VDC displays. [PalCommodoreRuntime](core/src/main/java/kickc/runtime/PalCommodoreRuntime.java) shares clocking, CIA wiring, keyboard and joystick switches, interrupts and bus observation with RT-C64.

[RT-PET](pet/src/main/java/kickc/runtime/pet) runs the PET and SuperPET 6502 firmware with a 6502X, two PIAs, a VIA and either discrete video timing or a 6845 CRT controller. The [SuperPET 6809](#superpet-6809) mode runs the Waterloo firmware on a Motorola MC6809.

[RT-Plus4](plus4/src/main/java/kickc/runtime/plus4) runs the [Commodore Plus/4 and C16](#boot-the-plus4-or-c16) with a 7501 CPU and a PAL 7360 TED. All runners build independently of the compiler.

## Build from the repository root

Use JDK 25 or newer and Maven. To build the standalone runners without the KickC distribution archives, run

```sh
mvn -pl :KickC-Runtime-C64,:KickC-Runtime-C128,:KickC-Runtime-PET,:KickC-Runtime-Plus4,:KickC-Runtime-VIC20,:KickC-Runtime-C1541 -am -DskipTests package
java -jar runtime/core/target/KickC-Runtime-Core.jar --help
java -jar runtime/c64/target/KickC-Runtime-C64.jar --help
java -jar runtime/c128/target/KickC-Runtime-C128.jar --help
java -jar runtime/pet/target/KickC-Runtime-PET.jar --help
java -jar runtime/plus4/target/KickC-Runtime-Plus4.jar --help
java -jar runtime/vic20/target/KickC-Runtime-VIC20.jar --help
java -jar runtime/c1541/target/KickC-Runtime-C1541.jar --help
```

Run `mvn -pl :KickC-Runtime-Core -am package` for just the shared runtime and its dependencies. Keep the generated `ic/` directory beside each runner JAR. RT can run with a single CPU JAR. RT-C64 needs its five motherboard chips and [C64 ROMs](#boot-the-c64). The C64 and C128 builds also install the MOS 6502X and VIA modules for the [optional IEC drive](#read-the-1541-status-from-basic).

## Boot the 1541

The [drive board](c1541/src/main/java/kickc/runtime/diskdrive/c1541/C1541.java) clocks a MOS 6502X and two MOS 6522 VIAs at 1 MHz. It starts at the ROM reset vector with 2 KiB of RAM. The standalone runner uses device 8, waits for Commodore DOS 2.6 to finish its self-test, enter its idle loop and switch off the motor and activity LED. It prints the power-on message from drive RAM and exits.

Supply a 16 KiB `dos1541.rom` or the two 8 KiB files `325302-01.bin` and `901229-05.bin` in `runtime/c1541/roms`. The loader also accepts the [VICE DRIVES](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/DRIVES) filename `dos1541-325302-01+901229-05.bin`. To use another directory, set `C1541_ROM_DIR` or pass `--rom-dir DIR` to the runner. Firmware stays out of Git and the JAR.

If you have permission to use the VICE image, `java runtime/diskdrive-common/FetchRoms.java c1541` installs it locally. Append `--verify` to check the installed image offline.

```sh
mvn -pl :KickC-Runtime-C1541 -am package
java -jar runtime/c1541/target/KickC-Runtime-C1541.jar
```

Keep the generated `ic/` directory beside the JAR. The [KickC-Runtime-C1541](../.run/KickC-Runtime-C1541.run.xml) IntelliJ configuration builds and runs the same check. Synthetic firmware tests always run. The stock ROM test runs when the loader finds the image and checks the DOS message, device number, recurring interrupts and a second boot after reset.

### Choose a drive model

The VIC-20, C64 and C128 can mix drive models on one [IEC bus](diskdrive-common/src/main/java/kickc/runtime/diskdrive/iec/IecBus.java). The runners choose the drive from the disk extension unless you select a model explicitly.

| Module | Drive | Media | Firmware |
|---|---|---|---|
| [C1541](c1541/) | 1541 | D64, G64 | 16 KiB, DOS 2.6 |
| [C1571](c1571/) | 1571 | D71, D64, G64, [raw MFM](#1571-mfm-data-disks-for-cpm) | 32 KiB, DOS 3.0 |
| [C1581](c1581/) | 1581 | D81 | 32 KiB, DOS 10 |

Each board is an independent Maven module. All three depend on [DiskDrive-Common](diskdrive-common/). Its [IecDrive](diskdrive-common/src/main/java/kickc/runtime/diskdrive/iec/IecDrive.java) base class manages device numbers, bus connections, disk changes, write protection and safe write-back. Each board supplies its own memory map, chips, clocking, firmware and supported media. The 1541 and 1571 share the [GCR mechanism](diskdrive-common/src/main/java/kickc/runtime/diskdrive/gcr/GcrMechanism.java) and D64/G64 formats. The 1571 and 1581 share the [WD1770 controller](diskdrive-common/src/main/java/kickc/runtime/diskdrive/mfm/Wd1770.java). The 1571 module owns the D71 and 40-cylinder MFM layouts. The 1581 module owns the D81 format.

Use `--drive8-model 1571` to read a D64 on the 1571. The same option works for drives 9 through 11 with the corresponding number. In the live window, mount a disk compatible with the attached board. Choose the board when starting the runner.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --disk8 system.d71 --new-disk9 data.d81
java -jar runtime/c64/target/KickC-Runtime-C64.jar --drive8-model 1571 --disk8 games.d64 --disk9 archive.d81
```

Install `dos1571-310654-05.bin` in `runtime/c1571/roms` and `dos1581-318045-02.bin` in `runtime/c1581/roms`. You can also use `C1571_ROM_DIR`, `C1581_ROM_DIR` or a shared `--drive-rom-dir`. If authorized to use the [VICE firmware](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/DRIVES), run `java runtime/diskdrive-common/FetchRoms.java --all` from the repository root. Replace `--all` with `c1541`, `c1571` or `c1581` to install one model. Each module records its own firmware filename, size and digest in `dos.properties`. Add `--verify` to check the local files offline. Firmware is excluded from Git and the JARs.

The 1571 models two heads, 1 and 2 MHz operation and the serial CIA. Its 70 logical D71 tracks map to 35 cylinders on two sides. The WD1770 at $2000 shares the motor, VIA stepper and head selection with the GCR circuitry. In native C128 mode the [fast serial interface](https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=453) connects CIA1 to DATA and SRQ. The ROMs negotiate the transfer. The 1581 uses a separate CIA and a WD1770-family controller at $6000 with direct stepper control for 80-cylinder D81 disks.

### Mount a D64 or G64 on the C64 or C128

Install the computer and [1541 ROMs](#boot-the-1541). Use `--disk8` to attach the drive and insert a disk before the computer boots. The optional `--drive-rom-dir DIR` selects the drive firmware independently of the computer's `--rom-dir`.

```sh
mvn -pl :KickC-Runtime-C64,:KickC-Runtime-C128 -am package
java -jar runtime/c64/target/KickC-Runtime-C64.jar --disk8 "games.d64"
java -jar runtime/c128/target/KickC-Runtime-C128.jar --disk8 "games.g64"
```

The default mount is read-only. In the live window, use **Drive 8 → Mount disk read-only…**, **Mount disk read/write…** or **Eject** to change disks. Start with `--drive8` for an empty drive. Wait for the current disk operation to finish before swapping disks. The C128 probes track 1 for a boot sector during startup.

On the C64, enter `LOAD"$",8` and then `LIST` to see the directory. This replaces any BASIC program in memory. Use `LOAD"HELLO",8` and `RUN` for a BASIC program named HELLO. On the C128, use `DIRECTORY` to list files and `DLOAD"HELLO"` to load a BASIC program.

### Use several drives

Attach any combination of devices 8 through 11. Each has its own CPU, DOS RAM, disk controller and head position. The [IEC bus](diskdrive-common/src/main/java/kickc/runtime/diskdrive/iec/IecBus.java) connects every drive to the same CLK, DATA, ATN and SRQ lines. The ROM reads the [hardware device number](https://www.opweb.de/pdf/commodore--1541--service--ID9152.pdf#page=23) at reset. Checkpoints preserve each drive and the shared bus timing.

```sh
java -jar runtime/c64/target/KickC-Runtime-C64.jar --disk8 source.g64 --new-disk9 work.d64
java -jar runtime/c128/target/KickC-Runtime-C128.jar --disk8 source.g64 --disk9 work.d64 --writable9 --drive10 --drive11
```

In the first example, load a BASIC program with `LOAD"HELLO",8` and save a copy with `SAVE"HELLO",9`. On the C128, use `DIRECTORY U9` to see the second disk. Each attached unit gets a **Drive** menu with its own mount, eject, save and reset actions. The window shows head position and an activity LED for each drive. With audio enabled you can hear motor and head movement. Use the individual drive sound controls or start with `--no-drive-sound` to silence all drives independently of the SID. Resetting one unit leaves the other drives running.

| Action | Device 8 | Device 9 | Device 10 | Device 11 |
|---|---|---|---|---|
| Attach empty | `--drive8` | `--drive9` | `--drive10` | `--drive11` |
| Mount a file | `--disk8` | `--disk9` | `--disk10` | `--disk11` |
| Allow write-back | `--writable` or `--writable8` | `--writable9` | `--writable10` | `--writable11` |
| Create a writable file | `--new-disk8` | `--new-disk9` | `--new-disk10` | `--new-disk11` |

Only one drive can write to a given file. Other drives can mount read-only snapshots. Remount to see changes saved by another drive. All units can share the ROM directory specified by `--drive-rom-dir`. Specifying that directory alone attaches an empty drive 8. The separate C128 `--cpm` disk adapter cannot be combined with these drives.

### Extended D64 images and sector errors

The [D64 loader](diskdrive-common/src/main/java/kickc/runtime/diskdrive/image/D64Image.java) accepts 35 through 42 complete tracks, with or without a one-byte error entry for every sector. A standard disk has 683 sectors and occupies 174,848 bytes without the table. The stock DOS filesystem uses 35 tracks. Custom drive code can access recorded tracks beyond 35. Creating a new D64 still gives you a standard disk.

The [GCR codec](diskdrive-common/src/main/java/kickc/runtime/diskdrive/image/GcrCodec.java) turns [D64 error entries](https://vice-emu.sourceforge.io/vice_17.html) into faults that DOS encounters on the rotating track. It models missing header and data identifiers, missing sync marks, bad data and header checksums, and mismatched disk IDs. DOS determines the status after retries. Write-only, controller-state and unknown codes are preserved as metadata. A successful sector write clears that sector's error entry. Unrelated entries and extra tracks survive write-back.

### Read custom layouts and copy-protected disks

Use a G64 image to retain the original track layout. For example, start the C64 with `--disk8 game.g64` and enter `LOAD"*",8,1` followed by `RUN` for a disk that starts from its first BASIC program. Follow the software's own boot instructions for custom loaders.

The [G64 loader](diskdrive-common/src/main/java/kickc/runtime/diskdrive/image/G64Image.java) accepts single-sided [G64 version 0](https://vice-emu.sourceforge.io/vice_17.html) images up to 8 MiB. The drive reads the supplied bits directly, preserving custom sync marks, sector order, nonstandard headers and bad checksums. It supports half-tracks from 1.0 through 42.5 and uses the constant or per-byte speed zones recorded in the image.

The read head approximates weak bits in long runs without magnetic transitions. Checkpoints reproduce the same noise sequence. Protections that depend on precise analog behavior or flux timing may fail. Converting a sector-only D64 to G64 cannot recover missing protection data.

### Run a custom fastloader

Mount the disk with `--disk8 demo.d64` or `--disk8 game.g64` and follow the program's usual boot instructions. Both PAL runners use the same emulated 1541. No fastloader switch is required. Software can upload code to drive RAM through the original DOS `M-W` and `M-E` commands, read raw GCR and exchange timed signals over IEC CLK and DATA.

The drive CPU runs at 1 MHz independently of the computer. In C128 FAST mode, the drive can sample the bus between the two 8502 cycles. The [read clock](diskdrive-common/src/main/java/kickc/runtime/diskdrive/gcr/GcrDataSeparator.java) models the [1541 divider and counter](https://www.zimmers.net/anonftp/pub/cbm/schematics/drives/new/1541/service/Page_11.html) in 16 MHz steps. The drive's density setting controls how it samples the recorded bits. Loader code can poll SYNC, wait for BYTE READY through the CPU overflow flag, or [read the shifting data at $1C0F](https://www.xentax.org/index.php/21-1c0f-operation-on-the-1541-disk-drive) with VIA input latching disabled. Full tracks rotate at 300 RPM. G64 tracks shorter than 6,250 bytes or longer than 10,000 bytes use the image's nominal zone timings.

The [test loader](c1541/src/test/resources/fastloader.asm) uses the disks prepared by the [C64 G64 test](c64/src/test/java/kickc/runtime/c64/TestC64Iec.java) and [C128 D64 test](c128/src/test/java/kickc/runtime/c128/TestC128Iec.java). It transfers two bits at a time, decodes GCR on the computer and runs a seven-byte program from track 18, sector 3.

For a second protocol, build the [Krill example](../compiler/src/test/kc/examples/c64/krillload/krillload.c) and set `C64_KRILL_DISK` to the absolute path of its `krillload.d64`. The test starts the first program and checks that the loader transfers the second file into sprite memory and enables the sprite. It exercises CIA2 direction changes and timing NOPs in drive RAM. Compatibility with other loaders and protections may vary. With the computer and drive ROMs installed, run this from the repository root.

```sh
mvn -pl :KickC-Runtime-C64,:KickC-Runtime-C128 -am "-Dtest=TestC64Iec#*Fastloader*+krillLoader*,TestC128Iec#*Fastloader*" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

### Save a program to a D64 or G64

Both runners accept the same disk options. To create a blank, formatted disk and mount it read/write, use `--new-disk8`. Use `.g64` for a 35-track G64, `.d71` for a double-sided 1571 GCR disk, `.img` or `.mfm` for a 1571 MFM data disk, or `.d81` for a 1581 disk. The default is a 35-track D64. This command refuses to replace an existing file.

```sh
java -jar runtime/c64/target/KickC-Runtime-C64.jar --new-disk8 programs.d64
java -jar runtime/c128/target/KickC-Runtime-C128.jar --new-disk8 programs.g64
```

At the BASIC prompt, enter the following lines and wait for `READY.` before closing the window.

```basic
10 PRINT "HELLO"
SAVE"HELLO",8
```

To keep saving to an existing image, add `--writable` to `--disk8`. For example, reopen the same disk on the C128 and enter `LOAD"HELLO",8` followed by `RUN`.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --disk8 programs.d64 --writable
java -jar runtime/c64/target/KickC-Runtime-C64.jar --disk8 programs.g64 --writable
```

The live window saves changes when the motor stops, before replacing or ejecting the disk and on close. **Drive 8 → Save changes** writes pending changes manually. If another program changed the file, use **Save changes to new file…** to keep your version in a separate file of the same format. Headless runs flush on exit. Allow enough frames for DOS to close the file, since interrupting `SAVE` can leave an incomplete program on disk.

**Use a copy when writing to a protected disk.** The [G64 writer](diskdrive-common/src/main/java/kickc/runtime/diskdrive/gcr/G64Writer.java) records the drive's outgoing bytes at the current bit position, even across the end of a track. It keeps existing track lengths and speed maps and leaves bits outside the write untouched. If two half-tracks share data, the edited recording gets a separate copy. Writing to an empty slot adds a track at the selected density. New recordings require a slot in the original table and enough room within the 8 MiB limit.

The drive can write arbitrary GCR, including invalid checksums. A program that overwrites its own protection marker or formats a track can erase it. Keep the original mounted read-only unless you intend to change it.

### Format a D64 with the 1541 DOS ROM

**Formatting erases files on the mounted disk.** Use a disposable image or a copy. Both machines accept `--new-disk8 scratch.d64` for a new writable disk or `--disk8 scratch.d64 --writable` for an existing one.

Enter this command at the C64 or C128 BASIC prompt to format drive 8 with the name `WORK` and disk ID `W1`.

```basic
OPEN15,8,15,"N0:WORK,W1":CLOSE15
```

Include the two-character ID to request a full format. Omitting it requests a quick directory and allocation map reset. A full format takes about 80 seconds of emulated time. Wait for `READY.` before saving, ejecting or closing. Interrupting a format can leave a partly erased image. A fresh directory shows 664 blocks free.

To check the result, use the [status channel program](#read-the-1541-status-from-basic) below with `10 OPEN15,8,15,"N0:WORK,W1"` as its first line. This reads the status before closing the channel. The tested DOS 2.6 ROM returned `00,OK,00,00` on success and `21,READ ERROR` when asked to format a write-protected disk.

The original drive firmware measures, writes and verifies each track, then creates the allocation map and directory. The drive keeps the raw track spacing in memory. D64 files store the sector contents, so remounting reconstructs the physical headers and gaps.

### Read the 1541 status from BASIC

Start either machine with an empty 1541 attached. Without any drive options, the machine starts with no IEC drive. The example uses device 8. Change the device number in `OPEN` to read another unit's status.

```sh
mvn -pl :KickC-Runtime-C64,:KickC-Runtime-C128 -am package
java -jar runtime/c64/target/KickC-Runtime-C64.jar --drive8
java -jar runtime/c128/target/KickC-Runtime-C128.jar --drive8
```

The C128 probes device 8 for a boot sector. With an empty drive, allow about 10 seconds of emulated time for the firmware to finish its retries. At the BASIC prompt, enter this program to read the four DOS status fields from channel 15.

```basic
10 OPEN15,8,15
20 INPUT#15,E$,M$,T$,S$
30 CLOSE15
40 PRINT E$;",";M$;",";T$;",";S$
RUN
```

The first read after a fresh start prints `73,CBM DOS V2.6 1541,00,00`. Reading the channel consumes the message. A second run normally prints `00,OK,00,00`.

The [IEC bus](diskdrive-common/src/main/java/kickc/runtime/diskdrive/iec/IecBus.java) connects CIA2 to the drive's serial VIA. The computer KERNAL and drive DOS exchange bytes over ATN, CLK and DATA. Drive time follows PAL clocks even in C128 FAST mode. Checkpoints include the drive, bus lines and fractional clock phase. The C128 `--cpm` adapter uses device 8 separately and cannot be combined with these options.

## Launch from IntelliJ IDEA

Import the root `pom.xml` with JDK 25 for the project and Maven. Open **Run → Edit Configurations → KickC Runtime**.

* [KickC-Runtime-RT](../.run/KickC-Runtime-RT.run.xml) uses IntelliJ’s incremental build and opens an idle RT window with a blank screen. The [RunRT launcher](core/src/test/java/kickc/runtime/RunRT.java) loads the stock CPUs from the test classpath, so Play needs no Maven packaging step. To run a program, append its PRG path to **Program arguments**. Reports go to `runtime/core/target/rt`. Add `--cpu wdc65c02` to start with another CPU.
* [KickC-Runtime-C64](../.run/KickC-Runtime-C64.run.xml) runs Maven’s package phase to assemble the chips in `runtime/c64/target/ic`, then boots the [installed ROMs](#boot-the-c64) to BASIC. Supply a PRG path in the program arguments to autostart it.
* [KickC-Runtime-C128](../.run/KickC-Runtime-C128.run.xml) and [KickC-Runtime-C128-80](../.run/KickC-Runtime-C128-80.run.xml) package the C128 chips and boot in 40 or 80 columns.
* [KickC-Runtime-PET](../.run/KickC-Runtime-PET.run.xml) packages the PET chips and boots the 8032. Use program arguments such as `--model pet4032 hello.prg` to change models and autostart a program.

The **KickC Runtime CPUs** folder has a preset for each of the eleven stock RT processors. **KickC Runtime PET** has one preset for each of the 12 PET models. Append a PRG path to **Program arguments** to run it with the preset. The **KickC-Debug** and **KickC-IQ** configurations package their chip JARs before launch. Select a machine in the [debugger](../debugger/README.md#choose-a-runtime) or use [F5 in KickC-IQ](../ide/README.md#debug-configuration).

## Boot a CBM-II

See [RT-CBM2](cbm2/README.md) for the ROM files, bank assignments and IEEE-488 options. From the repository root, build and launch the 610 with an 8250 at device 8.

```sh
mvn -pl :KickC-Runtime-CBM2 -am -DskipTests package
java -jar runtime/cbm2/target/KickC-Runtime-CBM2.jar --model cbm610 --drive8 8250 --disk8 work.d82
```

The [2031](c2031/), [4040](c4040/), [8050](c8050/), [8250](c8250/) and [SFD-1001](c1001/) are separate modules. They share [IEEE-488 handshakes and DOS channels](diskdrive-common/src/main/java/kickc/runtime/diskdrive/ieee/) and [D64, D80 and D82 disk access](diskdrive-common/src/main/java/kickc/runtime/diskdrive/image/DosDisk.java). These modules process DOS commands at the bus interface. They do not execute drive firmware or uploaded drive code.

## Boot the VIC-20

[RT-VIC20](vic20/) boots the unmodified BASIC 2.0 and KERNAL ROMs on a clocked MOS 6502X, two separate MOS 6522 VIAs and a [VIC-I](../ic/vic-i/). The 6561 runs at PAL timing and the 6560 at NTSC timing. Both use the shared runtime window, pacing, keyboard, [IEC drives](#choose-a-drive-model) and asynchronous audio output.

Use the [VICE VIC20 firmware names](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/VIC20) or supply raw dumps in `runtime/vic20/roms`, `VIC20_ROM_DIR` or `--rom-dir DIR`. The BASIC ROM is 8 KiB (`basic.rom`, 901486-01) and the character ROM is 4 KiB (`chargen.rom`, 901460-03). Supply an 8 KiB `kernal-pal.rom` (901486-07) or `kernal-ntsc.rom` (901486-06) for each standard you use. A single `kernal.rom` also works if you use only its matching video standard.

If you have permission to use the VICE images, the following commands install and verify both sets locally. ROMs stay outside Git and the JARs.

```sh
java runtime/vic20/FetchRoms.java
java runtime/vic20/FetchRoms.java --verify
mvn -pl :KickC-Runtime-VIC20 -am package
java ic/VerifyModules.java --vic20
java -jar runtime/vic20/target/KickC-Runtime-VIC20.jar
java -jar runtime/vic20/target/KickC-Runtime-VIC20.jar --model ntsc --memory 3k hello.prg
java -jar runtime/vic20/target/KickC-Runtime-VIC20.jar --memory 35k --frames 150 --screen --png vic20.png
```

In IntelliJ choose [KickC-Runtime-VIC20](../.run/KickC-Runtime-VIC20.run.xml). The default is an unexpanded PAL machine. Keep `KickC-IC-Mos6502X.jar`, `KickC-IC-Via.jar` and `KickC-IC-VicI.jar` in the runner's `ic/` directory.

### VIC-20 memory expansions

`--memory` gives the **extra** RAM above the built-in 5 KiB. The [five expansion blocks](https://vice-emu.sourceforge.io/vice_7.html) can be selected independently. Block 0 fills $0400–$0FFF. Blocks 1, 2, 3 and 5 are 8 KiB each, starting at $2000, $4000, $6000 and $A000. Select any combination by number, such as `--memory 0,1,5`. The VIC-I sees only the onboard RAM, character ROM and its separate color RAM.

| Extra RAM | Blocks | Total RAM | BASIC start | Screen / color | KickC target |
|---|---|---|---|---|---|
| `none` | — | 5 KiB | $1001 | $1E00 / $9600 | `vic20` |
| `3k` | 0 | 8 KiB | $0401 | $1E00 / $9600 | `vic20_3k` |
| `8k` | 1 | 13 KiB | $1201 | $1000 / $9400 | `vic20_8k` |
| `16k` | 1,2 | 21 KiB | $1201 | $1000 / $9400 | `vic20_8k` |
| `24k` | 1,2,3 | 29 KiB | $1201 | $1000 / $9400 | `vic20_8k` |
| `32k` | 1,2,3,5 | 37 KiB | $1201 | $1000 / $9400 | `vic20_8k` |
| `35k` or `all` | 0,1,2,3,5 | 40 KiB | $1201 | $1000 / $9400 | `vic20_8k` |

With block 1 fitted, BASIC moves the screen to $1000 and uses contiguous RAM above it. Block 5 and any blocks beyond a gap are available to machine code. A PRG must fit entirely in installed RAM. The runner waits for the editor and enters RUN for a PRG at the configured BASIC start, or SYS for a machine-code image. Use `--start HEX` to specify another SYS entry.

Use Escape for RUN/STOP and F12 for RESTORE. Both host joystick assignments feed the single VIC-20 joystick port. Use `--disk8 game.d64` for a 1541 with its own firmware. The emulation approximates RGB colors, analog sound and floating bus reads. NTSC interlaced fields display individually. The expansion options model static RAM, without cartridge-specific bank switching, tape playback or an IEEE-488 adapter.

## Boot the Plus/4 or C16

Both machines use the same runner. The default Plus/4 has 64 KiB of RAM and optional 3-plus-1 software. The C16 has 16 KiB mirrored throughout the address space and no function ROMs.

From the repository root, install the [VICE firmware](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/PLUS4) locally and build the runner. [FetchRoms.java](plus4/FetchRoms.java) checks the file sizes and SHA-256 digests. Append `--verify` to check an existing installation offline. ROMs stay in the ignored `runtime/plus4/roms/` directory.

```sh
java runtime/plus4/FetchRoms.java
mvn -pl :KickC-Runtime-Plus4 -am package
java -jar runtime/plus4/target/KickC-Runtime-Plus4.jar
java -jar runtime/plus4/target/KickC-Runtime-Plus4.jar --model c16
```

Alternatively use `--rom-dir DIR` or `PLUS4_ROM_DIR` with 16 KiB files `basic.rom` (318006-01) and `kernal.rom` (PAL 318004-05). The KERNAL contains the character sets. The Plus/4 also accepts `function-low.rom` (317053-01) and `function-high.rom` (317054-01). The VICE filenames work directly.

In IntelliJ, choose [KickC-Runtime-Plus4](../.run/KickC-Runtime-Plus4.run.xml) or [KickC-Runtime-C16](../.run/KickC-Runtime-C16.run.xml). Use Tab or Pause for RUN/STOP, Escape for ESC, Alt or Meta for Commodore and F8 for HELP. Choose joystick assignments under Settings.

Compile with `-t plus4` or `-t c16`. The latter limits code and data to $3FFF. Append a PRG path to either launch command. The runner waits for the PAL BASIC 3.5 editor, loads the PRG into RAM and enters RUN for a $1001 image or SYS for other load addresses. Use `--start HEX` to override the entry point.

```sh
java -jar runtime/plus4/target/KickC-Runtime-Plus4.jar --model c16 --frames 150 --screen --png c16.png
java -jar runtime/plus4/target/KickC-Runtime-Plus4.jar --frames 50 --png program.png hello.prg
```

Keep `KickC-IC-Mos7501.jar` and `KickC-IC-Ted.jar` in the runner's `ic/` directory. Frame budgets use elapsed PAL time even if a program stops the raster. TED timing and sound are approximate. The board models unconnected serial and cassette lines and does not emulate drives, tape playback, RS-232 transfers or external cartridges.

## Choose the RT CPU

Use `--cpu` or `-cpu` to select an installed CPU. The stock modules provide `mos6502`, `mos6502x`, `rom6502`, `rom6502x`, `wdc65c02`, `csg65ce02`, `huc6280`, `mega45gs02`, `mos6509` (also `6509`), `mos6510`, `mos7501` (also `mos8501`) and `mos8502`. RT prefers `mos6502` and falls back to the first available CPU. Run `--help` to list the installed models.

```sh
java -jar runtime/core/target/KickC-Runtime-Core.jar --cpu wdc65c02 --show-screen program.prg
```

Flat RT fills the 1,000 screen cells at `$0400–$07E7` with spaces before loading the PRG. In the live RT window, choose a different processor from **CPU** to restart the program with its original memory and entry point. This works even after execution stops. The separate C64 runner always uses its 6510.

The `rt` and `rtx` compiler targets default to `mos6502` and `mos6502x` respectively. A raw PRG carries no CPU identifier. When launching the JAR directly, match the CPU to the one used to compile the program. The ROM names use the corresponding MOS instruction sets. Their restrictions on self-modifying code apply during compilation.

RT uses the [KickC instruction definitions](../cpu/src/main/java/kickc/cpu/cpus/) and approximate cycle counts. The flat machine supplies 64 KiB of RAM and an optional host KERNAL. Long addresses wrap to 16 bits. The 6510 module handles its own port at `$00` and `$01`. Use RT-C64 for C64 banking and peripherals. HuC6280 mapper registers retain values for readback, but RT omits address mapping, video ports and clock switching.

## Load a CPU module

Open **CPU → Load CPU JAR…** in the live RT window, or **Runtime → RT CPU → Load CPU JAR…** in the paused debugger. Loading a single CPU selects it and resets flat RT to the original program image and entry point. For a JAR with several providers, choose one from the menu to restart. Only load trusted JARs because their Java code runs inside the application.

RT discovers providers on the classpath and in the `ic/` directory beside the executable JAR. Set `-Dkickc.ic.path` before `-jar` to replace the directory search with specific directories or JARs. This example starts RT with only the 6510 installed.

```sh
java "-Dkickc.ic.path=runtime/core/target/ic/KickC-IC-Mos6510.jar" -jar runtime/core/target/KickC-Runtime-Core.jar --help
```

In Java, `RuntimeCpu.load(path)` adds providers to the current process. Use `RuntimeCpu.available()` to list them and `new InProcess6502Runtime(RuntimeCpu.parse("example"))` to run one. IDs and aliases must be unique ignoring case. A name conflict rejects the whole JAR. Loaded modules stay available until exit. Restart to replace one.

See [Write a provider](../ic/README.md#write-a-provider) for the chip interfaces, service descriptors and an example CPU.

## Keyboard

Choose **Settings → Keyboard layout** in any live window or **Runtime → Keyboard layout** in the debugger. The choice takes effect immediately, releases held keys and is saved for future sessions. The default is Belgian AZERTY for a Belgian locale and US QWERTY elsewhere. Use `--keyboard us` or `--keyboard be` for one run.

[KeyboardBridge](core/src/main/java/kickc/runtime/KeyboardBridge.java) uses the character supplied by the host and the selected layout for key events without a character. AWT already supplies layout-aware letters. The bridge preserves them to avoid swapping A/Q and Z/W twice. RT sends PETSCII to the host KERNAL. RT-C64 presses the corresponding CIA1 matrix switches, including the C64 Shift key where necessary.

| Character | US QWERTY | Belgian AZERTY |
| --- | --- | --- |
| `1` | 1 | Shift+1 |
| `&` | Shift+7 | 1 |
| `"` | Shift+quote | 3 |
| `@` | Shift+2 | AltGr+2 |
| `?` | Shift+slash | Shift+comma |

Characters without an equivalent on the emulated keyboard are ignored. Escape is RUN/STOP. RT-C64 also supports Alt for Commodore and F12 for RESTORE.

## Joysticks

Open **Settings → Joysticks** in RT-C64 or **Runtime → Joysticks** in the C64 debugger. Choose a source for each port. **Swap ports** exchanges both assignments immediately. The next session remembers these choices.

On Windows, the first USB stick controls port 2 by default and the second controls port 1. Connect the sticks as Windows game controllers, then focus the display. RT-Core checks for connections while a USB source is assigned and the display has focus. It accepts X/Y axes or an eight-way hat and maps buttons 1–4 to the Commodore fire line. No additional JAR or controller utility is required.

| Keyboard source | Directions | Fire |
| --- | --- | --- |
| Arrows | Cursor keys | Space |
| Letters | W/A/S/D on US QWERTY or Z/Q/S/D on Belgian AZERTY | F |
| Numpad | 8/4/2/6 and 7/9/1/3 for diagonals with Num Lock on | 0 |

Keyboard controls work on all platforms. Only assigned keys are captured. Choose **None** or a USB stick to return those keys to normal typing. Losing focus releases both joysticks. RT-C64 connects port 1 to CIA1 port B (`$DC01`) and port 2 to port A (`$DC00`). Bits 0 to 4 are active low for up, down, left, right and fire. Flat RT keeps its RAM at these addresses.

## Window appearance

In either live runtime window, open **Settings → Appearance** to change the dark or light theme, fonts, panel colors and padding shared with KickC-IQ and KickC-Debug. Padding surrounds the emulated display. The machine keeps its own character set, colors and pixel scale, including in PNG captures.

## Boot a PET

Build RT-PET and list the supported models from the repository root.

```sh
mvn -pl :KickC-Runtime-PET -am package
java -jar runtime/pet/target/KickC-Runtime-PET.jar --list-models
```

Keep the four JARs in `runtime/pet/target/ic/` beside the runner. Supply a VICE PET ROM directory with `--rom-dir DIR` or `PET_ROM_DIR`. For one machine, you can also supply `basic.rom` (8 KiB for BASIC 1 or 2, 12 KiB for BASIC 4), `editor.rom` (2 KiB), `kernal.rom` (4 KiB) and `chargen.rom` (2 KiB, or 4 KiB for the full SuperPET character set). The loader also checks `runtime/pet/roms`, `roms` and directories near `xpet` on PATH.

If you have permission to use the [VICE PET ROM set](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/PET), run `java runtime/pet/FetchRoms.java` to install the shared set locally. Add `--verify` to check lengths and SHA-256 digests offline. The ROMs are excluded from Git and the runtime JAR.

| KickC target and `--model` | Main RAM in KiB | BASIC | Display | Keyboard |
| --- | --- | --- | --- | --- |
| `pet2001` | 8 | 1 | 40×25 | Graphics |
| `pet3008`, `pet3016`, `pet3032` | 8, 16, 32 | 2 | 40×25 | Graphics |
| `pet3032b` | 32 | 2 | 40×25 | Business |
| `pet4016`, `pet4032` | 16, 32 | 4 | 40×25 | Graphics |
| `pet4032b` | 32 | 4 | 40×25 | Business |
| `pet8032`, `pet8096`, `pet8296`, `superpet` | 32 | 4 | 80×25 | Business |

Use the same model for compilation and execution. The default is `pet8032`. Numeric VICE names such as `4032B` also work.

```sh
java -jar runtime/pet/target/KickC-Runtime-PET.jar --model pet2001
kickc -target pet4032 -a -odir build runtime/pet/examples/hello.c
java -jar runtime/pet/target/KickC-Runtime-PET.jar --model pet4032 build/hello.prg
java -jar runtime/pet/target/KickC-Runtime-PET.jar --model superpet --frames 180 --screen --png boot.png
```

The [board](pet/src/main/java/kickc/runtime/pet/InProcessPetRuntime.java) boots from the hardware reset vector. With a PRG, it waits for the stock editor’s input loop, loads main RAM and queues RUN for BASIC at $0401 (including the 2001 prefix at $0400). Other load addresses use SYS. Use `--start 1000` to force SYS to hexadecimal $1000. Replacement editor ROMs can boot but may have different input loops.

`--frames N` runs headlessly for N frames after reset or loading. Add `--show-screen` for a live display. The screen at $8000 uses the character ROM, including reverse video. `--screen` prints a text approximation. Escape presses STOP, Control presses RVS and F1/F2 press ESC/RPT on business keyboards. The editor ROM scans the physical key matrix. Live BASIC 4 models play VIA CB2 sound. Use `--no-audio`, `--audio` or `--volume 40` to override playback.

The 6502 PETs and both SuperPET processors use the shared [frame pacer](core/src/main/java/kickc/runtime/FramePacer.java). It uses the actual number of 1 MHz clocks since the previous frame, including timing changes programmed through the CRTC. The board renders a complete raster at the frame boundary. Swing scales the latest changed frame independently. A late repaint can skip a pending image while all emulated cycles still run.

[PetSpeaker](pet/src/main/java/kickc/runtime/pet/PetSpeaker.java) integrates and filters CB2 on the board clock. It sends its 44.1 kHz samples to the same [PCM worker](core/src/main/java/kickc/runtime/PcmOutput.java) as the SID and TED. Live playback starts during window setup. Headless playback with `--audio` paces the run by sample count. Embedded callers can use `PetSpeaker.droppedBlocks()` to count queue overruns and `PetSpeaker.silenceBlocks()` to count extra silent blocks inserted to keep the mixer running, excluding initial priming.

On the 6502, each `tick()` advances one 1 MHz clock. `step()` finishes an instruction and `fork()` preserves in-flight bus operations and chip state. The 8096 and 8296 support $FFF0 expansion banking, screen and I/O access and write protection. Both SuperPET modes support the $9000 bank window. The display samples character memory once per frame. Interlacing, raster effects, 8296 jumper configurations, serial devices, tape and external IEEE-488 devices are outside this model.

### SuperPET 6809

The processor switch defaults to 6502 for KickC's `superpet` target. Use `--model superpet --cpu 6809` or `--model superpet-6809` to hold the 6502 idle and boot the [6809](pet/src/main/java/kickc/runtime/pet/SuperPet6809.java) from its big-endian reset vector. The two modes are selected at launch. Install the six Waterloo ROMs alongside the SuperPET ROMs and 4 KiB character generator using the [ROM setup](#boot-a-pet) above. Re-run the fetch helper if you already have the 6502 set.

```sh
java -jar runtime/pet/target/KickC-Runtime-PET.jar --model superpet --cpu 6809
java -jar runtime/pet/target/KickC-Runtime-PET.jar --model superpet-6809 --frames 180 --screen
java -jar runtime/pet/target/KickC-Runtime-PET.jar --model superpet-6809 runtime/pet/examples/superpet-6809.s19
```

In IntelliJ, choose **KickC Runtime PET → KickC-Runtime-PET-SuperPET-6809**. At the Waterloo menu type **m** and press **Return** to open the monitor. The language systems require separate program disks. The runner has no disk drive or external serial connection. The ACIA reports an idle transmitter. The MC6809 implements documented opcodes and advances the shared peripheral clock at instruction boundaries.

For native code, the loader accepts 16-bit Motorola S-record files (`.s19`, `.srec`, `.mot`), a PRG with a two-byte little-endian load address, or a raw `.bin` with `--start HEX`. Supply 6809 machine code in all three cases. Loading a file enters the program directly with S at $8000 and the board in reset state. Data must fit in $0000–$7FFF. S9 sets the entry point, with the first S1 address as fallback. An explicit `--start` overrides the entry point. The [example](pet/examples/superpet-6809.s19) ([assembly source](pet/examples/superpet-6809.asm)) clears the screen, writes `6809` to the screen and loops at $1019. See [debugging the 6809](../debugger/README.md#debug-the-superpet-6809).

## Boot the C128

Build the native PAL machine with JDK 25 and Maven. Keep the six provider JARs in `runtime/c128/target/ic/` beside the runner.

```sh
mvn -pl :KickC-Runtime-C128 -am package
java ic/VerifyModules.java --c128
```

Supply your own ROM directory with `--rom-dir DIR` or `C128_ROM_DIR`. The loader accepts `basiclo.rom`, `basichi.rom`, `kernal.rom` (16 KiB each, including the screen editor in the KERNAL image) and `chargen.rom` (8 KiB). It also recognizes the VICE filenames in [FetchRoms.java](c128/FetchRoms.java) and checks `runtime/c128/roms`, `roms` and locations near `x128` on PATH. If you have permission to use the [VICE C128 set](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/C128), install and verify it locally with the following commands. Firmware stays out of Git and the JAR.

```sh
java runtime/c128/FetchRoms.java
java runtime/c128/FetchRoms.java --verify
java -jar runtime/c128/target/KickC-Runtime-C128.jar
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80
```

The default is 40 columns. `--columns 80` presses the 40/80 DISPLAY key at reset and selects the RGBI monitor. Both outputs run simultaneously. The live **Display** menu changes which monitor you see without resetting the machine or changing the running program. To switch the BASIC editor itself, press Page Up (C128 ESC) followed by X, then select the other monitor. Escape is RUN/STOP, F9 is HELP, F11 is C128 ALT, F12 is RESTORE and Page Down is LINE FEED. Tab, Caps Lock, Scroll Lock, cursor keys and the numeric keypad use C128 inputs.

The [example](c128/examples/hello.c) uses KERNAL CHROUT so the same PRG prints on either display. A direct write to $0400 only changes the VIC screen. Use the VDC register selector/status at $D600 and data port at $D601 for direct 80-column output.

```sh
kickc -target c128 -a -odir build runtime/c128/examples/hello.c
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80 build/hello.prg
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80 --frames 45 --screen --png hello.png build/hello.prg
```

Autostart waits for the stock editor at $C25E, loads bank 0 and queues RUN at $1C01 or SYS for other load addresses. `--start` forces a hexadecimal SYS address. Frame limits count PAL boundaries after reset or injection. The live 80-column monitor doubles pixel height. PNGs preserve the raw 640×200 VDC or 384×270 VIC raster. `--screen` prints the VDC text page or the default $0400 VIC screen.

[InProcessC128Runtime](c128/src/main/java/kickc/runtime/c128/InProcessC128Runtime.java) defaults to the native ROM reset vector after the [Z80 handoff](https://c128lib.github.io/Reference/StartupSequence). Use `bank(0)` and `bank(1)` for physical RAM, `read`, `write` and `peek` for the 8502 bus, and `fork()` for an independent checkpoint. FAST runs two 8502 cycles per PAL clock. I/O wait states and invalid VIC video during FAST are approximate. The 8563 samples non-interlaced scanlines with 16 KiB of private RAM and approximates block transfer timing. Cartridges and NTSC remain outside this model.

### C64 compatibility mode

Install the native C128 ROMs above and the [C64 ROMs](c64/FetchRoms.java). Use `--rom-dir DIR` or `C128_ROM_DIR` for the C128 and `--c64-rom-dir DIR` or `C64_ROM_DIR` for the C64. A combined x128 directory can also supply `basic64-901226-01.bin` and `kernal64-901227-03.bin` alongside the native images. In that case the C64 uses the first 4 KiB of the C128 character ROM. Native BASIC and CP/M can run without C64 firmware.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --c64
java -jar runtime/c128/target/KickC-Runtime-C128.jar --c64 build/hello.prg
java -jar runtime/c128/target/KickC-Runtime-C128.jar --c64 --frames 250 --no-audio --screen
```

`--c64` and [KickC-Runtime-C128-C64](../.run/KickC-Runtime-C128-C64.run.xml) hold the Commodore key through the Z80 startup check. The 8502 starts the C64 KERNAL and BASIC 2.0. Use a C64 PRG compiled with `-target c64`. To switch a running C128 from either monitor, enter `GO64` at the BASIC 7.0 prompt and confirm with `Y`. The window selects the 40-column VIC-IIe output. The VDC remains available under **Display**. Reset the machine to return to native mode.

In an embedded runtime call `bootC64()` for a cold boot and inspect `c64Mode()` for the current state. The 8722 latches bit 6 of $D505 until reset. [C64Board](core/src/main/java/kickc/runtime/c64/C64Board.java) shares the C64 PLA, CPU and video memory mapping and BASIC autostart with RT-C64. The running C128 keeps its CPU, both RAM banks and its peripherals.

### Z80 and CP/M Plus

The same C128 KERNAL image contains the Z80 BIOS. Use `--z80` for a cold boot through the Z80 at $0000 into BASIC. To boot [CP/M Plus](https://www.commodore.ca/manuals/128_system_guide/sect-11.htm), supply a single-sided Commodore 128 system disk as a 174848-byte D64. The [Commodore disk archive](https://www.zimmers.net/anonftp/pub/cbm/demodisks/c128/) lists the May 1987 release used for testing. Decompress a .gz file first. The disk is external to the build. The IntelliJ configurations **KickC-Runtime-C128-CPM** and **KickC-Debug-C128-CPM** use the ignored path `runtime/c128/disks/system.d64` and select the 80-column display.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --z80
java -jar runtime/c128/target/KickC-Runtime-C128.jar --cpm system.d64 --columns 80
java -jar runtime/c128/target/KickC-Runtime-C128.jar --cpm system.d64 --columns 40 --frames 750 --screen
java -jar runtime/c128/target/KickC-Runtime-C128.jar --cpm system.d64 --columns 80 --com hello.com
java -jar runtime/c128/target/KickC-Runtime-C128.jar --binary demo.bin --address 0100
```

* `--cpm` runs the disk's boot sector, BIOS, BDOS and command processor. Click the display and type `DIR` at the `A>` prompt. The 40-column console shows half of the 80-column line.
* `--com` starts a transient at $0100 after CP/M initialization with an empty command tail and default file control blocks. Returning through $0000 performs a warm boot. To add a file to drive A for the command processor instead, use `--install hello.com` with `--cpm`. Use a free 8.3 name and a disk with enough space.
* `--binary` starts standalone Z80 code in RAM bank 1 at the supplied hexadecimal address (default $0100). The MMU window at $FF00–$FF04 remains mapped. CP/M services require a booted system.

For a hardware boot, use `--cpm-native` with a bootable system disk. This starts the Z80, runs the C128 ROM boot sequence and lets the guest BIOS talk to the drive through IEC. The disk is read-only unless you specify `--writable`. Use a working copy to retain guest changes. Use `--com` to start a transient once the guest initializes BDOS. The `--install` image-editing option belongs to the accelerated adapter.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80 --cpm-native runtime/c128/disks/system.d64
```

With the original `--cpm` option, the [drive adapter](c128/src/main/java/kickc/runtime/c128/CpmDrive.java) supplies the initial sector when the editor is ready and implements device 8 direct-access channels at the 8502 KERNAL boundary. Disk writes stay in memory and participate in checkpoint and rewind. The original D64 stays unchanged. This adapter implements only the single-sided 1541-style CP/M sector protocol and bypasses IEC timing.

`powerOn()`, `boot(CpmDisk)`, `loadCom(CpmDisk, byte[])`, `bootNative()`, `loadComNative(byte[])` and `loadZ80(byte[], int)` select the corresponding entry points. The MMU selects the processor at $D505. Use `z80Active()`, `z80()`, `peekZ80(address)` and `peekPort(port)` to inspect it. The [Z80 IC](../ic/z80/) retires a whole instruction or block iteration and reports its T states. The board charges two T states per available PAL clock, so individual bus transfers have approximate timing.

Set `C128_CPM_DISK` to an absolute system D64 path and install the ROMs to enable the real-disk runtime and [debugger tests](../debugger/README.md#debug-z80-and-cpm-software).

#### Boot CP/M from a single 1581 D81 disk

Install the C128 and 1581 ROMs. Launch with the bootable D81 as the only disk. The `.d81` extension selects a 1581 on device 8 (A). Omit `--writable` for read-only access.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80 --cpm-native runtime/c128/disks/system.d81 --writable
```

If you need to create a system D81, supply your May 1987 C128 CP/M Plus D64 once. This command creates a new 800 KiB D81 and boots it. It refuses to overwrite an existing image. The source D64 remains unchanged and is never attached to the emulated computer.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80 --create-cpm-d81 runtime/c128/disks/system.d64 --cpm-native runtime/c128/disks/system.d81
```

The [converter](c128/src/main/java/kickc/runtime/c128/CpmD81Files.java) preserves CP/M files and their user areas. It uses 397 blocks of 2 KiB, with 4 KiB for the directory. CP/M skips track 40 sectors 0–19 for CBM DOS and boot code. Use `DIR` at the `A>` prompt to see the CP/M files. A blank D81 created with `--new-disk8` has no operating system.

The image follows the [1581 CP/M boot convention](https://www.commodore.ca/wp-content/uploads/2015/12/the_transactor_vol09_06_1989_aug-www-commodore-ca.pdf#page=23). The 1581 DOS runs a [USR program](c128/src/main/asm/cpm-d81-usr.asm) that redirects the initial track 1 sector 0 read to track 40 sector 5. Subsequent reads see the CP/M directory normally. The [8502 boot sector](c128/src/main/asm/cpm-d81.asm) loads the remaining code and `CPM+.SYS` over burst IEC. The generated loader uses the 318020-05 Z80 BIOS and was tested with 1581 DOS 318045-02. Keep `CPM+.SYS` in its original contiguous allocation and `CCP.COM` available for warm boots.

#### Boot CP/M from a single 1571 MFM disk

Use the C128 ROMs with the 318020-05 Z80 BIOS and the 1571 DOS ROM. To make a bootable 400 KiB Kaypro IV image from your own May 1987 Commodore CP/M Plus system disk, run the conversion once. The command creates a new file, refuses to overwrite an existing one and boots the result on device 8.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80 --create-cpm-mfm runtime/c128/disks/system.d64 --cpm-native runtime/c128/disks/system.img
```

For subsequent boots, only the MFM image is needed. The extension selects a 1571 automatically. Omit `--writable` to protect the disk. Use `DIR` at the `A>` prompt to list the transferred files.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80 --cpm-native runtime/c128/disks/system.img --writable
```

The [converter](c128/src/main/java/kickc/runtime/c128/CpmMfmFiles.java) copies CP/M files into a new filesystem, with `CPM+.SYS` contiguous in the first data blocks and `CCP.COM` available for warm boot. The first MFM sector holds the second stage of the [boot program](c128/src/main/asm/cpm-mfm.asm). The source D64 stays unchanged and is never mounted. Keep the system files in place. Rebuild the image when replacing the operating system.

The stock C128 boot probe uses GCR. After that probe returns to the editor, the runner starts a small 8502 program with SYS. It asks device 8 to read the MFM boot sector using the [1571 burst protocol](https://www.devili.iki.fi/Computers/Commodore/C1571/firmware/fastutl.html). The boot sector loads the system through the same drive, then hands control to the Z80. The runner presses Return once at the BIOS KayPro IV prompt. The ROMs remain unchanged. This startup requires the runner's first stage and a C128 system image created with the command above. Blank data disks and operating systems for other CP/M computers cannot boot this way.

#### 1571 MFM data disks for CP/M

Boot a Commodore system disk on device 8 (A) and create a writable Kaypro IV disk on device 9 (B). This example uses two 1571s and the native C128 BIOS.

```sh
java -jar runtime/c128/target/KickC-Runtime-C128.jar --columns 80 --drive8-model 1571 --cpm-native runtime/c128/disks/system.d64 --new-disk9 work.img
```

At the CP/M prompt, type `DIR B:`. At the [format prompt](https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=505), press **Return** for KayPro IV or use **Space** to select the matching format first. The new image contains empty directory entries and no boot files. To reopen it, replace `--new-disk9 work.img` with `--disk9 work.img --writable9`. Omit `--writable9` for read-only access.

With the 310654-05 ROM, a successful MFM byte comparison can still return verify error 7. When a writable MFM image is present at native CP/M startup, the runner sends the [DOS command `U0>V1`](https://www.devili.iki.fi/Computers/Commodore/C1571/firmware/fastutl.html) over IEC to that drive before booting. This disables the drive's extra verification pass until reset or `U0>V0`, including for later media in that drive. Start with the writable disk mounted to get this setup. The ROM and guest BIOS perform the disk transfers.

[Raw MFM images](c1571/src/main/java/kickc/runtime/diskdrive/image/MfmImage.java) use `.img` or `.mfm` with bytes ordered by cylinder, head, then ascending sector ID. The loader infers the geometry from the length. For ambiguous sizes include a format tag before the extension, as in `work.osborne.img`. All layouts have 40 cylinders. The [C128 BIOS format table](https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=716) describes the guest formats.

| Tag | Heads | Sectors per side per cylinder | Bytes in image |
|---|---:|---|---:|
| `kaypro2` | 1 | 10 × 512 | 204800 |
| `kaypro4` (new disk default) | 2 | 10 × 512 | 409600 |
| `ibm8ss`, `ibm8` | 1, 2 | 8 × 512 | 163840, 327680 |
| `ibm9ss`, `ibm9` | 1, 2 | 9 × 512 | 184320, 368640 |
| `osborne` | 1 | 5 × 1024 | 204800 |
| `epson16` | 2 | 16 × 256 | 327680 |
| `epson` | 2 | 10 × 512 | 409600 |
| `epsonmix` | 2 | 16 × 256 on cylinder 0 head 0, then 10 × 512 | 408576 |

Untagged files favor Kaypro or IBM for shared sizes. The IBM 9-sector layouts require software that supports them. These images store sector contents only. They cannot preserve custom gaps, weak bits, flux transitions or mixed GCR and MFM tracks.

The [native regression test](c128/src/test/java/kickc/runtime/c128/TestC128Mfm.java) uses the May 1987 system disk to create a file through BDOS, close and flush it, boot again and read it from a protected Kaypro IV image.

## Boot the C64

Use your own raw ROM images with `--rom-dir DIR` or `C64_ROM_DIR`. The loader accepts `basic.rom` and `kernal.rom` (8 KiB each) and `chargen.rom` (4 KiB), or the VICE filenames below. It also checks `runtime/c64/roms` and directories near `x64sc` on PATH. The ROMs are local files excluded from Git and the JAR.

If you have permission to use the [VICE C64 ROM set](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/C64), this helper retrieves `basic-901226-01.bin`, `kernal-901227-03.bin` and `chargen-901225-01.bin` and checks their sizes and SHA-256 digests. Use `--verify` to check installed files offline.

```sh
java runtime/c64/FetchRoms.java
java runtime/c64/FetchRoms.java --verify
java -jar runtime/c64/target/KickC-Runtime-C64.jar
```

The window boots to BASIC. Escape is RUN/STOP, F12 is RESTORE and Alt is Commodore. Close the window to stop.

Live windows play the SID through Java Sound by default. Use `--volume 40` for 40% playback volume or `--no-audio` to disable output. Volume ranges from 0 to 100 and defaults to 100. Headless `--frames` runs stay silent unless given `--audio`, which paces execution to the 44.1 kHz mono stream. If the device is unavailable the runner warns and continues silently.

The shared [PAL window](core/src/main/java/kickc/runtime/PalWindow.java) paces the C64, C128, Plus/4 and C16 by video clocks. The CPU and ICs advance together. Swing paints a separate frame buffer and Java Sound writes on a dedicated worker. When the host falls behind, Swing displays the latest complete frame and the playback queue drops the oldest pending samples to bound latency. The machine continues to execute every cycle. Embedded callers can check `C64Audio.Controls.droppedBlocks()` for skipped blocks of 256 mono samples.

Live windows open the mixer during window setup and prime it with about 64 ms of silence. The frame clock waits up to one second for the mixer. The debugger defers opening the device until the first full block of samples. If a host stall leaves the device close to empty, the worker supplies silence until more samples arrive. The drop counter measures queue overflow only. Use `C64Audio.Controls.silenceBlocks()` to count extra silent blocks after priming.

For a live C128 timing check, use `--columns 80 --screen-scale 2 --show-screen --frames 600 --audio`. At PAL speed the C128 runs 600 frames in about 12 seconds, plus JVM startup, window setup and shutdown. Repeat with a scrolling program to exercise repainting since unchanged frames need no redraw. Without `--show-screen` or `--audio` a bounded run measures the speed of emulation alone.

```sh
java -jar runtime/c64/target/KickC-Runtime-C64.jar --volume 40 game.prg
java -jar runtime/c64/target/KickC-Runtime-C64.jar --frames 250 --audio game.prg
java -jar runtime/c64/target/KickC-Runtime-C64.jar --frames 180 --screen --png boot.png
java -jar runtime/c64/target/KickC-Runtime-C64.jar --frames 50 --start c000 --png program.png program.prg
```

Compile C64 PRGs with KickC's existing `-target c64`. Autostart waits for the standard KERNAL editor loop at `$E5CD`, loads RAM and queues RUN for a BASIC program at `$0801` or SYS for a machine-code program. `--start` forces SYS to a hexadecimal address. Replacement firmware with a different editor loop can boot without autostart. Frame limits count VIC frame boundaries after reset or injection. `--screen` prints text at `$0400`, while PNG and the live window use the VIC raster output.

## Step the PAL machine

Each call to `InProcessC64Runtime.tick()` advances one machine clock. The VIC-II performs its video accesses and drives BA and AEC. Both CIAs and the SID advance on that clock, including when video DMA stops the CPU. The 6510 samples the interrupt lines and performs its bus transfer if AEC permits. A low BA holds reads while allowing pending writes to finish. See [Bauer’s VIC-II timing diagrams](https://www.cebix.net/VIC-Article.txt) and [the PLA timing analysis](https://www.skoe.de/docs/c64-dissected/pla/c64_pla_dissected_a4ds.pdf).

```java
var board = new InProcessC64Runtime(roms);
long frameEnd = (board.vic().frames() + 1) * C64VicII.CYCLES_PER_FRAME;
while (board.getCycles() < frameEnd) {
   var event = board.tick();
   if (board.cpuBusWrite() && board.cpuBusAddress() == 0xd019)
      System.out.printf("%d  VIC IRQ write $%02X%n", board.getCycles(), board.cpuBusData());
}
```

`cpuBusAddress()` returns -1 while the VIC owns the bus. A held CPU read can still appear on the bus during the BA warning. `step()` finishes one instruction, including any preceding hardware interrupt entry. `runUntilStopOrCycles` can stop inside an instruction at an exact absolute clock count. Use `atInstructionBoundary()` before editing the next instruction. A checkpoint made with `fork()` preserves intermediate CPU registers, outstanding bus operations and chip timing state.

## Verification

After packaging RT-Core and RT-C64, use `java ic/VerifyModules.java` to test their installed JARs independently. For RT-PET, `mvn -pl :KickC-Runtime-PET -am package` runs synthetic hardware tests and, with the local VICE set installed, boots every model, executes a BASIC SYS program and checks keyboard input on both layouts. To run focused C64 unit tests, use

```sh
mvn -pl :KickC-Runtime-C64 -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestC64*,TestInProcessC64Runtime,TestInProcess6502Runtime,TestCbmKernal,TestCbmScreenEditor,TestCbmIo,TestMos6502Json" test
```

Synthetic ROMs exercise the bus and interrupt paths on a fresh checkout. Stock firmware tests run when the VICE images are installed in `runtime/c64/roms`.

## Emulation scope

The machine models a PAL C64 with a 6510, PLA banking, 64 KiB of RAM, separate four-bit color RAM, VIC-II graphics and DMA, SID synthesis, two 6526 CIAs, keyboard matrix and joystick inputs. The VIC reads its own CIA2-selected 16 KiB bank. IRQ is level-sensitive and NMI is edge-triggered. Use `read` and `write` for CPU bus access, `peek` for inspection without register side effects, and `getMemory()` for underlying RAM.

[Bus trace tests](../ic/mos6510/src/test/java/kickc/ic/cpu/TestMos6510Cycles.java) check individual transfers and compare instruction results against the instruction engine. [Motherboard tests](c64/src/test/java/kickc/runtime/c64/TestC64CycleClock.java) cover stalls, I/O side effects and mid-instruction replay. The CIA timer tests target original NMOS 6526 timing using [Lorenz’s measurements](https://ist.uwaterloo.ca/~schepers/MJK/cia6526.html).

The shared clock does not guarantee exact behavior on every silicon revision. VIC rendering advances in eight-dot groups. Subcycle effects, unstable opcodes, external CIA pin timing, floating bus values and analog SID behavior remain approximate. JAM reports an unsupported opcode. The model omits cartridges, tape transport, IEC peripherals other than the three disk drives and NTSC timing.
