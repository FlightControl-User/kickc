# KickC-Debug

KickC-Debug is a standalone Swing debugger for [KickC-Runtime](../runtime/README.md), VIC-20, PAL C64, native PAL C128, Plus/4, C16 and all 12 PET models. All use the compiler's source and allocation information when present. Build KickC-Debug with JDK 25 or newer and Maven. The packaged JAR requires a Java 25 or newer desktop runtime.

## Debug a CBM-II program

Select **Runtime → CBM-II** or start the debugger with `--runtime cbm610`. The available IDs are `cbm510`, `cbm610`, `cbm620`, `cbm710` and `cbm720`. Boot firmware directly or open a matching KickC PRG. The [runtime guide](../runtime/cbm2/README.md) lists ROM filenames. The 6509 execution bank controls the memory inspector. **CBM-II hardware** also shows the indirect bank and the I/O registers in bank 15.

Use **IEEE-488 disks on next boot** to set devices 8 through 11. Auto selects 4040 for D64, 8050 for D80 and 8250 for D82. Select 2031 or SFD-1001 explicitly for a single drive. Images in the debugger are read-only. To save disk changes, use the runtime's `--writable` option.

## Build and run

Run from the root of the KickC checkout.

```sh
mvn -pl :KickC-Debug-C64 -am -DskipTests package
java -jar debugger/c64/target/KickC-Debug.jar
```

The [KickC-Debug parent POM](pom.xml) groups `KickC-Debug-Core`, `KickC-Debug-PAL`, `KickC-Debug-C128`, `KickC-Debug-Plus4`, `KickC-Debug-VIC20`, `KickC-Debug-PET` and `KickC-Debug-C64`. The C64 module packages the desktop application with the shared workbench and all runtime profiles. Build the compiler separately or run `mvn package` at the repository root for the complete distribution.

Keep the generated `ic/` directory beside `KickC-Debug.jar`. It holds the [individual chip JARs](../ic/README.md). To use another set, pass `-Dkickc.ic.path=path/to/chips` before `-jar`.

Use the `kickc` launcher from the extracted [KickC distribution](../CONTRIBUTING.md#building-kickc) to produce source debugging information.

```sh
kickc -g -target rt -odir debugger/c64/target/example debugger/examples/counter.c
java -jar debugger/c64/target/KickC-Debug.jar debugger/c64/target/example/counter.prg
```

Use **File → Open PRG** or pass the PRG as the first argument. With a matching debug build, Open and Restart run the startup code and pause **before the first executable C line in `main()`**. This preserves initialized RAM, the call stack and recent instruction history. Rebuild older PRGs with the current `-g` option to include source locations for calls and their argument setup.

The RT starts at the load address or a recognized BASIC SYS destination at $0801. If no C entry is mapped, or startup terminates or reaches one million cycles before reaching it, the debugger stays at the original entry. To debug startup explicitly, supply a second argument with a hexadecimal entry address, for example `0801`.

Keep the matching `.asm`, `.dbg`, `.vs` and original C files alongside or accessible to the PRG. The compiler option `-g` enables assembly and carries C file locations and variable bindings through the linker as `// @kickc` comments. The `.dbg` dump maps addresses back to those assembly lines, and the symbol table resolves relocated addresses. Existing `.runtime.meta` files are optional. A plain PRG still supports disassembly, stepping, raw watches and reverse execution.

## Choose a runtime

Select **RT**, **VIC-20**, **C64 · 6510**, a **C128** profile, **Plus/4**, **C16** or a PET model in the toolbar. The **Runtime** menu groups PET models under **PET**. For RT, select the CPU under **Runtime → RT CPU** or pass `--cpu` with the same CPU name you used to compile the PRG. RT defaults to `mos6502` when installed, otherwise to the first available CPU. C64 uses the 6510, PLA, VIC-II, CIA and SID modules.

Use **Runtime → RT CPU → Load CPU JAR…** to [add a trusted CPU module](../runtime/README.md#load-a-cpu-module) while paused. A single-CPU JAR selects the new processor and resets the flat RT session. Workspaces store the CPU ID. Load the provider before opening a workspace that uses it.

Use **Runtime → Keyboard layout** to choose US QWERTY or Belgian AZERTY for the active screen. This [setting](../runtime/README.md#keyboard) is shared with the standalone runtime windows. With VIC-20, C64, C128, Plus/4 or C16 selected, **Runtime → Joysticks** assigns [USB sticks or keyboard controls](../runtime/README.md#joysticks) to each port and swaps them. Focus the display to play.

Pause before switching runtimes or CPUs. Switching reloads the same PRG from disk, retains its breakpoints, conditions and watches, and starts a fresh execution history. A failed switch leaves the existing session attached. Saved `.kiq` workspaces include the runtime and selected RT CPU. The command line defaults to RT.

```sh
java -jar debugger/c64/target/KickC-Debug.jar --runtime rt program.prg
java -jar debugger/c64/target/KickC-Debug.jar --cpu mega45gs02 program.prg
java -jar debugger/c64/target/KickC-Debug.jar --runtime c64 program.prg
```

Choose the matching compiler target. Programs built for RT can depend on virtual KERNAL services. Use `-target c64` for programs that access C64 hardware. RT disassembly and instruction stepping follow the selected CPU. The 65CE02 and 45GS02 expose the Z register in Registers, history, watches and conditions (`%Z`).

## Debug a VIC-20 program

Install the [VIC-20 ROMs](../runtime/README.md#boot-the-vic-20) and choose **Runtime → VIC-20**. The menu offers the common expansions directly and groups custom block combinations by video standard and the 3 KiB expansion. Each selection uses the same [board](../runtime/vic20/) as the standalone runner. Without a PRG, the debugger starts at reset. With a PRG, choose the [matching BASIC layout](../runtime/README.md#vic-20-memory-expansions).

```sh
java -jar debugger/c64/target/KickC-Debug.jar --runtime vic20
java -jar debugger/c64/target/KickC-Debug.jar --runtime vic20_3k hello.prg
java -jar debugger/c64/target/KickC-Debug.jar --runtime vic20_35k_ntsc expanded.prg
java -jar debugger/c64/target/KickC-Debug.jar --runtime vic20_b015
```

Append `_ntsc` for the 6560. PAL uses the 6561. Custom IDs use `b` followed by the installed block numbers in ascending order. The **VIC-I hardware** view shows raster position, screen and character addresses, VIA timers, ports and interrupt flags. **Memory banks** shows which blocks respond to CPU reads and writes. **VIC-I sound** shows the three tone generators, noise, volume and sampled waveform. Stepping back restores the CPU, RAM, color RAM, both VIAs, raster and sound together. The IntelliJ preset is [KickC-Debug-VIC20](../.run/KickC-Debug-VIC20.run.xml).

## Debug a Plus/4 or C16 program

Install the [PAL ROMs](../runtime/README.md#boot-the-plus4-or-c16) once for both machines. To use a different installation, choose **Runtime → Plus/4 and C16 → PLUS4 ROM directory…**. Select **Plus/4 · 64 KiB** or **C16 · 16 KiB** in that menu or the toolbar.

```sh
java runtime/plus4/FetchRoms.java
java -jar debugger/c64/target/KickC-Debug.jar --runtime plus4
java -jar debugger/c64/target/KickC-Debug.jar --runtime c16 build/main.prg
```

Omit the PRG or choose **File → Boot firmware** to pause at the 7501 reset vector. Choose **Continue** to reach BASIC 3.5. Click the TED display for keyboard input. Tab or Pause sends RUN/STOP, Escape sends ESC and F8 sends HELP.

Open a PRG to enter through BASIC. The debugger recognizes the $1001 BASIC SYS stub used by both KickC targets. With source information it stops in `main()`. A plain PRG opens at the SYS destination or load address. A hexadecimal address after the PRG overrides the entry point.

The **Window** menu includes three machine views.

* **TED hardware** shows raster position, timers, interrupts, display modes and keyboard latches.
* **Memory banks** shows the CPU read and write mappings, including C16 RAM mirrors and RAM beneath ROM.
* **TED sound** shows both channels and the waveform. Mute and volume affect host playback only.

Use **Step back** to rewind the processor, TED and memory mapping together. **Restart** restores the original entry state. The IntelliJ presets **KickC-Debug-Plus4** and **KickC-Debug-C16** launch the matching firmware.

## Debug a C128 program

Install the [native C128 ROMs](../runtime/README.md#boot-the-c128) or select **Runtime → C128 → C128 ROM directory…**. All C128 profiles use this directory. The [example](../runtime/c128/examples/hello.c) uses KERNAL CHROUT, so the same PRG works on both monitors.

```sh
kickc -g -target c128 -odir debugger/c128/target/example runtime/c128/examples/hello.c
java -jar debugger/c64/target/KickC-Debug.jar --runtime c128 debugger/c128/target/example/hello.prg
java -jar debugger/c64/target/KickC-Debug.jar --runtime c128-80 debugger/c128/target/example/hello.prg
```

Choose **C128 · 40 columns** (`c128`) or **C128 · 80 columns** (`c128-80`) to set the 40/80 DISPLAY key at boot. Changing profiles reloads the program. To inspect the other video output **without restarting**, open **Window → C128 VIC-IIe (40 columns)** or **Window → C128 VDC (80 columns)**. Detach one tab to see both at once. A display shows the raster at the current clock, so a recent write can appear in memory before the beam reaches that character. Click either display for keyboard and joystick input. Page Up followed by X sends ESC X to the BASIC editor.

Omit the PRG or choose **File → Boot firmware** to pause at the 8502 reset vector after the Z80 handoff. The IntelliJ configurations **KickC-Debug-C128** and **KickC-Debug-C128-80** do this. Open a KickC PRG to enter through BASIC 7.0 at $1C01 and stop at the first mapped statement in `main()`. A plain PRG stops at the SYS destination or load address. Supply a hexadecimal entry after the filename to force SYS. Restart restores the original machine checkpoint.

* **Memory banks** shows the CPU read and write mappings, MMU registers and both physical 64 KiB banks. Watches and conditions such as `changed($ff00)` use the current CPU mapping.
* **VDC monitor** shows display timing, cursor, transfer status, register values and 16 KiB VRAM. Jump to the screen, attributes, font or update address. Inspecting $D601 leaves the VDC pointer intact.
* **Sprites**, **Bitmap** and **Character map** use the VIC-IIe bus. **Sound monitor** and **Interrupt monitor** share the C64 debugger controls. Step back to restore the CPU, RAM banks, VDC, VIC-IIe, SID, CIAs and input state. History labels physical changes with `RAM0`, `RAM1` or `VDC`.

### Debug C64 compatibility mode

Install [both ROM sets](../runtime/README.md#c64-compatibility-mode) or choose the C128 and C64 ROM directories in **Runtime**. Select **C128 · C64 mode** (`c128-c64`) or use [KickC-Debug-C128-C64](../.run/KickC-Debug-C128-C64.run.xml). Compile C sources with the C64 target.

```sh
kickc -g -target c64 -odir debugger/c128/target/example debugger/c64/examples/monitors.c
java -jar debugger/c64/target/KickC-Debug.jar --runtime c128-c64 debugger/c128/target/example/monitors.prg
```

Omit the PRG to pause at the C64 reset vector on the 8502. Press **F5** to boot BASIC 2.0. A PRG at $0801 uses the C64 BASIC startup path. You can also boot a native 40- or 80-column profile, run to BASIC and enter `GO64` followed by `Y`. The debugger selects the VIC-IIe screen and **Memory banks** follows the C64 PLA. Both physical RAM banks and the VDC remain inspectable. Stepping back across the switch restores the native MMU map.

### Debug Z80 and CP/M software

Choose **C128 Z80 · CP/M · 80 columns** (`c128-cpm`) or **C128 Z80 · CP/M · 40 columns** (`c128-cpm-40`). Both use [RT-C128 and its system disk adapter](../runtime/README.md#z80-and-cpm-plus). Both monitors remain available under **Window**.

```sh
java -jar debugger/c64/target/KickC-Debug.jar --runtime c128-cpm system.d64
java -jar debugger/c64/target/KickC-Debug.jar --runtime c128-cpm-40 demo.bin 0100
java -jar debugger/c64/target/KickC-Debug.jar --runtime c128-cpm hello.com
```

* **Open native program** accepts a CP/M system D64, raw Z80 BIN or CP/M COM. A D64 pauses at the first Z80 BIOS instruction. Press F5 to boot. **Boot firmware** starts the same BIOS without a disk and continues into BASIC.
* For a COM, first choose **Runtime → C128 → CP/M system disk for COM files…** or set `C128_CPM_DISK` to the system D64 path. Open pauses at $0100 with CP/M initialized. Set a breakpoint at $0005 to inspect BDOS calls. Watch `%C` for the function number and `%DE` for its argument.
* A BIN loads directly into RAM bank 1. Supply its hexadecimal load and entry address. The command line defaults to $0100.
* Registers, flags, disassembly, stepping and the memory map follow the processor selected by the MMU. Address breakpoints apply to both processors. The Z80 supports watches such as `%HL`, `%IX`, `%AF2` and `%IFF1`. **Memory banks → Z80 ports** shows the I/O map and the value addressed by BC without acknowledging devices. Step back restores both processors and the in-memory drive.

## Debug a PET program

Install the [PET firmware](../runtime/README.md#boot-a-pet) or choose **Runtime → PET → PET ROM directory…**. The directory is shared by the PET profiles. A full VICE PET set supports switching between models. With individual ROM dumps, choose the directory for the machine you plan to open. Open or reload the PRG after changing directories.

Use the compiler target name as the runtime ID. For example, to debug the [PET greeting](../runtime/pet/examples/hello.c) on a 4032, run

```sh
kickc -g -target pet4032 -odir debugger/pet/target/example runtime/pet/examples/hello.c
java -jar debugger/c64/target/KickC-Debug.jar --runtime pet4032 debugger/pet/target/example/hello.prg
```

The [PET extension](pet/src/main/java/kickc/debugger/pet) boots the selected ROMs, runs the BASIC SYS stub and pauses at the first mapped statement of `main()`. A plain PRG stops at the SYS destination or its load address. An explicit hexadecimal entry uses SYS directly. Restart restores the state at program entry and repeats startup. The `superpet` target uses the 6502.

* **Window → PET display** shows the 40- or 80-column screen. Click it to send keys through the graphics or business keyboard matrix. Escape presses STOP. **Runtime → PET → Play PET speaker on Continue** controls sound during continuous execution.
  Continue follows the video frame boundaries of the active 6502 or 6809. The shared runtime audio worker opens the speaker on the first complete block of samples. Pausing discards queued audio. Stepping and replaying history remain silent.
* **Window → PET hardware** shows interrupt vectors and sources, keyboard state, both PIAs, VIA ports and timers, frame timing and CRTC information where present.
* **Window → Memory banks** shows the active read and write mappings, including protected expansion RAM. Watches and break conditions use the current CPU mapping. Try `changed($8000)` to stop when the first screen cell changes. Inspection leaves interrupt flags intact.

### Debug the SuperPET 6809

Install the [Waterloo firmware](../runtime/README.md#superpet-6809). Select **Runtime → PET → SuperPET 6809** and **File → Boot firmware** to pause at the reset vector. Press **F5** to reach the menu. The IntelliJ preset **KickC-Debug-SuperPET-6809** opens at reset.

```sh
java -jar debugger/c64/target/KickC-Debug.jar --runtime superpet-6809
java -jar debugger/c64/target/KickC-Debug.jar --runtime superpet-6809 runtime/pet/examples/superpet-6809.s19
```

Use **File → Open native program…** to load a 6809 S-record, PRG or raw binary. The debugger uses instruction-level disassembly, breakpoints, call stepping, memory watches and reverse execution. The example starts at $1000. Set a breakpoint at $1019 and continue to inspect the screen writes. Register expressions include `%A`, `%B`, `%D`, `%X`, `%Y`, `%U`, `%S`, `%DP`, `%CC` and `%PC`. The PET hardware inspector shows the 6809 IRQ, FIRQ and NMI vectors. Switching processors closes the incompatible program.

Use **F10** to step, **Shift+F10** to step back or **F5** to continue to a breakpoint. History restores bank selection, expansion RAM, keyboard switches and peripheral state. Saved workspaces retain the exact model.

## Debug a C64 program

Install the [BASIC, KERNAL and character ROMs](../runtime/README.md#boot-the-c64) or choose **Runtime → C64 ROM directory…** before opening a PRG. The ROMs are separate from the debugger JAR. The 6510 boots through the reset vector, enters the program through BASIC SYS and stops at the mapped `main()` or the machine-code entry. An explicit hexadecimal entry bypasses the stop at main. Restart restores the machine at SYS and replays startup.

```sh
kickc -g -target c64 -odir debugger/c64/target/monitors debugger/c64/examples/monitors.c
java -jar debugger/c64/target/KickC-Debug.jar --runtime c64 debugger/c64/target/monitors/monitors.prg
```

Press **F5** to run, then **F6** to pause. Open the following dockable views from **Window**. Double-click a tab to give a wide table or image its own window.

| View | What to inspect |
|---|---|
| C64 display | Live VIC-II raster output, including mid-frame changes. Click for keyboard input. Escape is RUN/STOP and F12 is RESTORE. |
| Sprites | All eight pointers, patterns, coordinates, enable bits, expansion, colours and priority. |
| Bitmap | The current VIC bank decoded with the selected bitmap and screen addresses. Choose VIC mode, hi-res or multicolour. |
| Character map | Glyphs or the decoded screen, with address, ink, mode and zoom controls. |
| Sound monitor | Mute and volume controls, SID sample history, three oscillators, envelopes, ADSR, waveform, pitch, pulse width, routing and filter settings. |
| Interrupt monitor | Raster position and compare line, IRQ and NMI vectors and counts, pending and enabled sources, and both CIA timer pairs. |
| Memory banks | The 6510 port, active ROM and I/O mappings, VIC bank, character, bitmap and screen addresses. |

**SID playback** starts automatically on **Continue** (F5) and **Run to Cursor**, even with the sound monitor hidden. Pausing or reaching a breakpoint stops playback. Stepping and reviewing history stay silent. Open **Window → Sound monitor** to mute, unmute or adjust playback from 0 to 100%. The controls leave the emulated volume register (`$D418`) and waveform unchanged. You can adjust the volume while muted. If the monitor shows **Audio unavailable**, hover over the message for details. The next run retries the audio device.

Use **Breakpoints → Break conditions** with `$D012 == 200` to stop when the low raster byte reaches 200, or `changed($D019)` to inspect VIC interrupt flags. Watches and the Memory view read the current CPU mapping without clearing collision or interrupt latches. Hardware inspectors read the chips even when software banks them out. Step into an interrupt to stop before its first handler instruction. Back and Restore recover the CPU, RAM, banking, keyboard matrix, chip clocks, framebuffer and SID sample history together.

The shared workbench is in [debugger/core](core/src/main/java/kickc/debugger). The [C64 extension](c64/src/main/java/kickc/debugger/c64) adds the machine adapter, detached device data and Swing views. Source and variable inspectors show the last stop. The display and C64 chip views also update during execution.

## RT display and keyboard

Click **RT display** to send keys to the program. The frame highlights while the display has keyboard focus. Letters arrive as uppercase PETSCII. Enter, cursor keys, Home, Shift+Home (clear), Insert and Backspace/Delete are supported. Hold **Escape** for RUN/STOP. You can also type while paused and then step through a call.

The normal RT supports `CHROUT`, `PLOT`, `SCREEN`, `GETIN`, `STOP`, `RDTIM` and `SETTIM`. The RT-specific `kbhit()` at $FF7E checks the keyboard queue without consuming input. `CLRSCR` at $FF7B clears the screen with the colour in A. In the disassembly each service appears by name and executes as one step returning to its caller. You can set a breakpoint on the entry address.

Keyboard `CHRIN` waits for Enter, then returns one character per call through the final carriage return. Backspace edits the queued line. Use `GETIN` to poll for individual keys.

The RT writes characters and colours to the display at $0400 and $D800. It keeps the keyboard queue, cursor, STOP state and clock private. There are no KERNAL status bytes or vectors in RAM. Programs using other ROM routines, chip timing or hardware I/O need a different backend.

## Virtual devices

| Device | RT behaviour |
|---|---|
| 0 | Keyboard |
| 1 | Virtual tape |
| 2 | RS-232 loopback |
| 3 | Display |
| 4–5 | Capture printer output as bytes |
| 6–7 | Capture plotter output as bytes |
| 8–30 | Separate virtual disks |

Devices keep their data in memory and never access host files. Rewinding restores the virtual files, open channels and file positions. Restarting clears the devices.

Populate a disk with `SAVE` or open a file for writing. For example, use `SETLFS`, `SETNAM`, `OPEN` and `CHKOUT` to redirect `CHROUT` to `ECHO,S,W` on device 8. After `CLRCHN` and `CLOSE`, reopen it as `ECHO,S,R` and use `CHKIN` and `CHRIN` to read it. `CLRCHN` restores keyboard input and screen output.

## Open and close a project

Select **File → Open project folder** or pass a folder as the first argument to the JAR. KickC-Debug scans for existing PRGs, including those under `target` and `.target`. It opens a single result automatically. When there are several, choose a relative path in **Window → Project** and press Enter or double-click it. Programs with a matching `.dbg` file appear first. Use **Rescan** after building new outputs. **File → Reload** reads the current program and its sidecars from disk again.

**Debug → Stop debugging** ends the session and leaves the project browser open. **File → Close project** ends execution and clears the project, watches, conditions, breakpoints and history. Both keep your dock layout. Save settings beforehand to reuse the watches and breakpoints.

## Try the counter

1. Open `counter.prg`. The first stop is line 9. Press **F10** to reach the loop on line 11. Click the gutter on `screen[i] = code;` in the C pane and press **F5**.
2. The **Locals** toggle adds `main.i` automatically. Add `letter` and `code` to Watches and compare their storage locations. Hover over a variable or double-click it to watch it. Use **Window → Variables** to browse declarations.
3. Press **F10** twice to write the first character and its color. Press **Shift+F10** to undo the color change. In **View → Execution history**, selecting a row previews the watch values before that instruction. **Restore** rewinds the machine and discards later history.
4. Clear breakpoints with **Ctrl+Shift+F9**. Add `changed(letter) && letter == 10` in **Breakpoints → Break conditions**. Restart and run to the tenth letter.
5. In **Memory map**, click the screen page $04 to inspect its contents. A red underline marks pages changed since the previous stop. Double-click a stack frame or breakpoint to navigate to its code.

| Action | Key |
| --- | --- |
| Open, reload | Ctrl+O, Ctrl+R |
| Open folder, close project | Ctrl+K, Ctrl+Shift+W |
| Stop debugging | Shift+F5 |
| Continue, pause, restart | F5, F6, Ctrl+Shift+F5 |
| Step over, into, out | F10, F11, Shift+F11 |
| One instruction, reverse one instruction | F7, Shift+F7 |
| Reverse a C line or instruction in the active view | Shift+F10 |
| Toggle breakpoint, run to cursor | F9, Ctrl+F10 |
| Add watch, edit conditions | Ctrl+W, Ctrl+B |
| History, memory map | Ctrl+H, Ctrl+M |

Click **C source** to step by line. Click **Assembly** or select **Disassembly** to step by machine instruction. The status bar shows the current mode, which stays active while you inspect watches and use the toolbar. **F10** steps over calls and **F11** enters them. **Shift+F11** returns to the caller. C steps skip generated instructions without source locations. Breakpoints still interrupt a step. **F7** and **Shift+F7** always move by one instruction. Plain PRGs start in instruction mode.

The stack follows JSR and RTS. Inlined calls and unconventional stack manipulation may have no corresponding frame. The listings and inspector values use the bundled JetBrains Mono font under the [SIL Open Font License](core/src/main/resources/fonts/OFL.txt).

## Watches and conditions

**Locals** and **Parameters** are enabled by default in **Window → Watches**. They show live variables in the current procedure and its active inline call. Each toggle works independently. Rebuild with the current `-g` option to preserve original C names, inline parameters and caller variables during argument setup. Older debug files may lack this information.

Enter an expression or double-click an identifier to pin it across calls. Pinning an automatic row keeps one copy. Remove the pin to return to automatic display. Saving settings records the pins and both toggles. Automatic rows are rebuilt from the paused program. **Location** shows the current register or address and **Storage** distinguishes registers, zero page, other memory and constants. Changed values and addresses appear in gold. Hover to see the previous value.

Watches accept C names, qualified names such as `main.i`, constant indexes such as `items[2]`, byte addresses such as `$0400`, and `%A`, `%X`, `%Y`, `%P`, `%SP` or `%PC`. The compiler supplies statement input locations. A variable can be unavailable after a register is overwritten, on ambiguous control-flow edges, or when optimization eliminated it. A bare C name resolves first in the active inline call, then in the enclosing procedure, then among globals. Qualify it to choose a specific procedure. Two loops declaring `i` in the same function share a watch name. Each instruction supplies the location for the active declaration.

Each condition is an independent reason to stop. Use parentheses, `&&`, `||`, numeric comparisons, `changed(watch)` and `call(symbol)`. For example, `call(draw) && %X == 2` stops on arrival at the address of the symbol `draw` with X equal to 2. A comparison stops when it becomes true. Change detection compares successive available values at instruction boundaries. It does not fire on a write of an identical value. After a restart or rewind, monitoring starts with a new baseline.

The RT retains up to 4,096 recent instructions in blocks of up to 1,024. External input starts a new block. At most 16 blocks are retained, so frequent input can shorten the history. Checkpoints include the complete RAM image, registers, cycle count, call sites and private KERNAL state. Preview and rewind replay at most one block.

On PAL machines, **Continue** follows the video clock even when audio is muted or unavailable. The display updates once per frame when the desktop can keep up, including both C128 displays. Live device inspectors refresh up to 10 times a second and at every stop. Source and watches show the last stop. Break conditions still run at every instruction boundary.

## Layout and preferences

Drag a tab to another pane, double-click to detach, or right-click for docking and close commands. The **Window** menu opens any pane and resets the layout.

Open **View → Appearance…** to change the fonts, panel padding and colors shared with KickC-IQ and the standalone runtime windows. The debugger font controls C source, assembly and inspector values. The information font controls menus, labels and table headings. Customize dark and light colors separately and switch with **View → Light** or **Dark**. Emulated screen pixels keep their original colors.

**File → Save settings** and **Load settings** use `.kiq` files containing the selected light or dark mode, window placement, pane layout, watches, addresses and conditions. Fonts, colors and padding remain personal preferences. Settings exclude program images and execution history. Load the settings for the intended build because breakpoints are saved as absolute addresses.

## Backend and tests

The application entry point is [`kickc.debugger.KickCIQ`](core/src/main/java/kickc/debugger/KickCIQ.java) in `debugger/core`. It starts with the RT profile and discovers additional profiles through Java's `ServiceLoader`. The [C64 provider](c64/src/main/java/kickc/debugger/c64/C64ProfileProvider.java) registers one profile. The [C128 provider](c128/src/main/java/kickc/debugger/c128/C128ProfileProvider.java) registers the native 8502 and Z80/CP/M profiles for both displays and the C64 compatibility profile. The [PAL module](pal/src/main/java/kickc/debugger/c64/) shares the SYS target, audio and chip inspectors across the C64 and C128. The [VIC-20 provider](vic20/src/main/java/kickc/debugger/vic20/Vic20ProfileProvider.java) supplies all PAL and NTSC expansion combinations. The [PET provider](pet/src/main/java/kickc/debugger/pet/PetProfileProvider.java) registers one per model. The `debugger/c64` build packages all profiles in `KickC-Debug.jar`.

Keep shared workbench tests in `debugger/core` and machine-specific tests in `debugger/c64`, `debugger/c128`, `debugger/vic20` and `debugger/pet`. [C64WorkbenchTest](c64/src/test/java/kickc/debugger/C64WorkbenchTest.java) and [PetWorkbenchTest](pet/src/test/java/kickc/debugger/PetWorkbenchTest.java) use the package `kickc.debugger` to access package-private workbench controls.

`KickCIQ.open(DebugBackend.Factory, Path, Integer)` accepts another backend on the Swing event thread. The UI sends run requests to a worker and consumes detached stop snapshots and frame updates. `RtBackend` adapts the existing RT via `DebugSession` and `DebugTarget`. A future VICE adapter can implement the coarser `DebugBackend` contract using its monitor. History is optional.

```sh
mvn -pl ":KickC-Compiler,:KickC-Debug-C64" -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestDebugInfo,TestInProcess6502Runtime,TestC64*,TestInProcessC64Runtime,TestPet*,TestInProcessPetRuntime,TestWaterlooRoms,TestMc6809*,TestSuperPet*,kickc.debugger.*Test,kickc.debugger.c64.*Test,kickc.debugger.c128.*Test,kickc.debugger.pet.*Test" test
```

Add `"-Dkickciq.desktop=true"` on a desktop to exercise live Swing window docking. Pass `"-Dkickciq.sample=/absolute/path/to/counter.prg"` to run the example through the toolbar and write dark and light PNGs under `debugger/core/target`.

### Eight Queens desktop tests

Compile the RT fixture with the current KickC executable. Run these commands from the repository root in a desktop session.

```sh
kickc -g -target rt -Oliverangecallpath -Onouplift -Onocoalesce -odir debugger/core/target/queens-ui/none compiler/src/test/kc/compiler/algorithms/eightqueens.c
kickc -g -target rt -Oliverangecallpath -Onouplift -odir debugger/core/target/queens-ui/normal compiler/src/test/kc/compiler/algorithms/eightqueens.c
kickc -g -target rt -Oliverangecallpath -Onouplift -Ocoalesce -odir debugger/core/target/queens-ui/coalesced compiler/src/test/kc/compiler/algorithms/eightqueens.c
kickc -g -target rt -Oliverangecallpath -Ocoalesce -odir debugger/core/target/queens-ui/uplifted compiler/src/test/kc/compiler/algorithms/eightqueens.c
mvn -pl ":KickC-Compiler,:KickC-Debug-Core" -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestDebugInfo,kickc.debugger.EightQueensTest" "-Dkickciq.queens=target/queens-ui" test
```

Each test opens a project in a Swing window, drives the controls, checks the C functions including the inlined `diff()`, and compares the RT screen after all 92 solutions with the matching reference image. Each build directory gets `eightqueens-legal.png` at the inline comparison, `eightqueens-print.png` in the second loop and `eightqueens-ui.png` after completion.

To try this yourself, open the uplifted build, pin `board[1]` and `board[2]`, and click the C gutter beside the diagonal check on line 76 of `eightqueens.c`. Press **F5**. The first hit has `row = 2` and `column = 2` in zero page, `i = 1` in X and the board entries in memory. Press **F10** with the C pane active to enter the inlined comparison. At line 86, `diff.a` reads the accumulator and `diff.b` reads `legal.column`. Step through the return and into the next comparison. The same parameter names now read `legal.i` in X and `legal.row` in zero page. In `print()`, pin `i` at line 97 and keep stepping into the second loop. At line 101, both `i` and `j` refer to the current board position. **Shift+F11** returns to the caller, where the automatic rows switch back to `queens()`.
