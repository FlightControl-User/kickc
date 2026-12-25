# KickC Runtime for the Commodore CBM-II

The runner uses the machine's BASIC and KERNAL ROMs. The 6509 clocks every bus access, including interrupt entry and reset. The P500 has a PAL VIC-II. The business boards use a 6845-compatible text display.

| Target | Alias | RAM banks | Program bank | Display |
| --- | --- | --- | --- | --- |
| `cbm510` | P500 | 0 and 1 | 0 | 40 columns, color |
| `cbm610` | B128 | 1 and 2 | 1 | 80 columns, low profile |
| `cbm620` | B256 | 1 to 4 | 1 | 80 columns, low profile |
| `cbm710` | B128-80HP | 1 and 2 | 1 | 80 columns, high profile |
| `cbm720` | B256-80HP | 1 to 4 | 1 | 80 columns, high profile |

## Boot

Run these commands from the repository root. Supply your own firmware in `runtime/cbm2/roms` or pass `--rom-dir DIR` pointing to the [VICE CBM-II directory](https://github.com/VICE-Team/svn-mirror/tree/main/vice/data/CBM-II). The environment variable `CBM2_ROM_DIR` and Java system property `kickc.cbm2.roms` are also supported. If authorized to use the VICE firmware, `java runtime/cbm2/FetchRoms.java` installs the images locally. Append `--verify` to check the local set offline. ROMs stay outside Git and the runtime JAR.

```sh
mvn -pl :KickC-Runtime-CBM2 -am package
java -jar runtime/cbm2/target/KickC-Runtime-CBM2.jar --list-models
java -jar runtime/cbm2/target/KickC-Runtime-CBM2.jar --model cbm610
java -jar runtime/cbm2/target/KickC-Runtime-CBM2.jar --model 510 --frames 500 --screen --png p500.png
java -jar runtime/cbm2/target/KickC-Runtime-CBM2.jar --model 720 demo.prg
```

Keep the generated `ic/` directory beside the JAR. A single-model directory can also use `basic.rom` (16 KiB), `kernal.rom` (8 KiB) and `chargen.rom` (4 KiB). The high-profile boards use a different character generator. The 256 KiB boards require their own BASIC revision.

Allow time for the original ROM RAM test. A 500-frame run reaches READY on all five stock models. The launcher waits for the editor input loop before loading a PRG. For a BASIC file at $0003, it updates the end pointer and queues `RUN`. Other PRGs start directly in the program bank with interrupts disabled. Use `--start 0400` for an explicit hexadecimal entry point. The firmware wait locations correspond to the listed VICE KERNAL revisions.

The live window supports US and Belgian layouts via `--keyboard us` or `--keyboard be`. F1 to F10, Tab, Escape, cursor keys and the number pad have dedicated matrix switches. F11 is π, F12 is RUN/STOP, Alt is Commodore, Page Up is RVS and Page Down is GRAPH.

## IEEE-488 drives

```sh
java -jar runtime/cbm2/target/KickC-Runtime-CBM2.jar --model 610 --disk8 work.d80 --disk8-unit1 backup.d80
java -jar runtime/cbm2/target/KickC-Runtime-CBM2.jar --model 510 --drive8 2031 --disk8 demo.d64 --disk9 data.d82
```

At the BASIC prompt enter `DIRECTORY` to inspect device 8. Options are available for devices 8 through 11. Each drive has an independent address and DOS state. Select the model explicitly with `--drive8` or let the runner infer it from `--disk8`. Images are read-only by default. With `--writable`, changed images are flushed on exit.

| Drive module | Units | Automatic selection |
| --- | --- | --- |
| [2031](../c2031/) | 1 | Use `--drive8 2031` |
| [4040](../c4040/) | 2 | D64 |
| [8050](../c8050/) | 2 | D80 |
| [8250](../c8250/) | 2 | D82 |
| [SFD-1001](../c1001/) | 1 | Use `--drive8 1001` |

The [shared IEEE-488 bus](../diskdrive-common/src/main/java/kickc/runtime/diskdrive/ieee/) connects TPI1 control and CIA data pins to DOS-level drive endpoints. The host firmware performs the handshakes. Drive-side machine code, mechanical timing and raw flux access are outside the DOS model.

## Memory and inspection

The [6509](../../ic/mos6509/) always exposes execution bank $00 and indirect bank $01. Only the data cycle of `LDA (zp),Y` and `STA (zp),Y` uses the indirect bank. ROMs and I/O reside in bank 15. The [VICE CBM-II description](https://vice-emu.sourceforge.io/vice_1.html) covers the banking scheme.

| Address in bank 15 | Device |
| --- | --- |
| $0002–$07FF | System RAM |
| $8000–$BFFF | BASIC |
| $C000–$CFFF | Character ROM on the P500 |
| $D000–$D7FF | Screen RAM, with color RAM at $D400–$D7FF on the P500 |
| $D800 | VIC-II or CRTC |
| $DA00 | SID |
| $DC00 | 6526 CIA |
| $DD00 | 6551 ACIA |
| $DE00 | 6525 TPI1, IEEE control and interrupt arbitration |
| $DF00 | 6525 TPI2, keyboard and model selection |
| $E000–$FFFF | KERNAL |

Use `peekBank(bank, address)` to inspect a bank without acknowledging interrupts. `getMemory()` exposes physical program RAM. `fork()` and `restore()` include all RAM banks, chips, keyboard switches, mounted media and unfinished bus transfers. Host audio and serial sinks stay attached to the live board.

The current profiles model European timing and standard memory configurations. The CRTC renders whole text frames. On the P500, TPI1 selects the matrix and character sources independently. TPI2 selects the 16 KiB block when the VIC-II reads from RAM bank 0. No 8088 coprocessor, cassette transport or expansion cartridge is attached.
