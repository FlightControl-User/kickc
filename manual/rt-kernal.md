# CBM KERNAL calls in RT

The `rt` and `rtx` targets share the same KERNAL interface in the normal runner and [KickC-Debug](../debugger/README.md#rt-display-and-keyboard). All entry points are in page `$FF`. RT handles each service at its address and returns through the caller's stack. No ROM image, KERNAL vectors, zero-page workspace or memory-mapped status bytes are installed. Bare Java CPU instances opt in with `enableCbmKernal()`.

## C interface

`-target rt` defines only `__RT__` as its platform symbol. The `rtx` variant also defines `__RTX__`. Neither defines `__C64__`. Use `#ifdef __RT__` for RT-only calls.

[cbm.h](../compiler/src/main/kc/include/cbm.h) selects [cbm-rt.h](../compiler/src/main/kc/include/cbm-rt.h) and [conio.h](../compiler/src/main/kc/include/conio.h) selects [conio-rt.h](../compiler/src/main/kc/include/conio-rt.h). See [CBM KERNAL compatibility](cbm-kernal.md) for the shared APIs and native targets.

Include [cbm.h](../compiler/src/main/kc/include/cbm.h) on both native and RT targets. `cbm_k_open()` returns zero on success or a KERNAL error code. `cbm_k_load(flag, address)` returns a pointer just beyond the loaded or verified bytes, or null on error. Use flag 0 to load and 1 to verify.

When migrating from the former `kernal.h`, change the include to `<cbm.h>`, put the flag first and check the returned pointer for null. A successful load used to return the status byte `$FF`.

Use PETSCII for file names, for example with `#pragma encoding(petscii_mixed)`. KickC screen codes encode letters differently.

Use `<conio.h>` for `kbhit()` and `clrscr()`. The normal RT screen and colour buffers begin at `$0400` and `$D800`. Direct `conio` output maintains its own cursor. Use `cbm_k_plot_set(x, y)` to position KERNAL output. On the standard display, `clrscr()` homes both cursors.

## Entry points

| Address | Service | Calling convention in RT |
|---|---|---|
| `$FF7B` | CLRSCR (RT) | A contains the colour. Clear the display and home the KERNAL cursor. |
| `$FF7E` | KBHIT (RT) | Return A = 1 if the keyboard queue has input, otherwise 0. Leave the key queued. |
| `$FF90` | SETMSG | Accept the message mask. RT emits no firmware messages. |
| `$FFB7` | READST | Return the I/O status in A. Bit 6 signals end of input, bit 4 a verify mismatch. |
| `$FFBA` | SETLFS | A = logical file, X = device, Y = secondary address. |
| `$FFBD` | SETNAM | A = length, X/Y = low/high bytes of the name pointer. |
| `$FFC0` | OPEN | Open the file specified by SETLFS and SETNAM. |
| `$FFC3` | CLOSE | A = logical file. Commit any buffered writes. |
| `$FFC6` | CHKIN | X = logical input file. |
| `$FFC9` | CHKOUT | X = logical output file. |
| `$FFCC` | CLRCHN | Restore keyboard and screen, keeping files open. |
| `$FFCF` | CHRIN | Read a byte into A. Keyboard input waits for a complete line ending in RETURN. |
| `$FFD2` | CHROUT | Write A to the selected channel. Screen output interprets PETSCII and common control codes. |
| `$FFD5` | LOAD | A = 0 to load or nonzero to verify. Secondary address zero selects X/Y as the destination, otherwise use the PRG header. X/Y return the exclusive end. |
| `$FFD8` | SAVE | A points to the caller's two-byte start pointer in zero page. X/Y give the exclusive end. Save a PRG including the start address. |
| `$FFDB` | SETTIM | Set the clock using A/X/Y from least to most significant byte. |
| `$FFDE` | RDTIM | Read the clock into A/X/Y in the same order. RT counts 60 jiffies per million CPU cycles and wraps daily. |
| `$FFE1` | STOP | Z is set while Escape is held. A detected STOP clears queued input and restores default channels. |
| `$FFE4` | GETIN | Read a byte into A. Return zero when no key is queued. |
| `$FFE7` | CLALL | Close all files and restore the default channels. |
| `$FFED` | SCREEN | Return X = 40 columns and Y = 25 rows. |
| `$FFF0` | PLOT | Clear carry to set or set carry to read the cursor. X = row, Y = column. |

File operations signal errors with carry set and the error code in A. The keyboard queue accepts PETSCII via `enqueueKey(int)` in Java or through the focused display in KickC-Debug and the runner's `--show-screen` window. A headless run waiting at CHRIN returns `WAITING_FOR_INPUT` and can resume after the caller queues a line ending in `$0D`.

## Virtual devices

| Device | Behaviour |
|---|---|
| 0 | Keyboard |
| 1 | In-memory tape files. An unnamed read accepts the first file. Secondary addresses 1 and 2 select writing. |
| 2 | RS-232 loopback |
| 3 | Text display. Reading returns screen contents as PETSCII. |
| 4–5 | Printers with independent byte output |
| 6–7 | Plotters with independent byte output |
| 8–30 | Independent in-memory disks. Use `,R`, `,W` or `,A` for read, write or append. |

These assignments are RT defaults. On a real [IEC bus](https://www.pagetable.com/?p=1031), address 31 is reserved for UNLISTEN and UNTALK. A reset clears the virtual devices. Seed a file in Java with `mountFile(device, name, bytes)` and retrieve printer or plotter bytes with `deviceOutput(device)`. Guest programs can populate files with SAVE or by writing to an open channel. See the [C example](../compiler/src/test/kc/compiler/kernal/kernal-io.c). No host filesystem, IEC bus, drive command interpreter or physical device timing is involved.
